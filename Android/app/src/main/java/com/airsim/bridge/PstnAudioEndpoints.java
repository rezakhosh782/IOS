package com.airsim.bridge;

import android.content.AttributionSource;
import android.content.Context;
import android.content.ContextWrapper;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Process;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** System call-redirection endpoints, created with the shell attribution used by iTell. */
final class PstnAudioEndpoints implements AutoCloseable {
    private static final int CALL_REDIRECT_PSTN = 1;
    private static final int MODE_CALL_REDIRECT = 5;
    private static final int VOICE_DOWNLINK = 3;
    private static final int USAGE_CALL_ASSISTANT = 17;
    private static final long EARLY_HANDOFF_GRACE_MS = 750L;
    private static final AtomicLong MODE_GENERATION = new AtomicLong();
    private static final ScheduledExecutorService MODE_RELEASER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "itamas-pstn-mode-release");
                t.setDaemon(true);
                return t;
            });
    private static volatile AudioManager shellManager;
    private static volatile Context shellContext;
    final AudioRecord record;
    final AudioTrack track;
    final int initialMode;
    final int effectiveMode;
    final boolean modeRedirectApplied;
    final String modeRedirectError;
    final String apiKind;
    private final AudioManager modeManager;
    private final long modeGeneration;
    private final boolean deferModeRelease;
    private boolean closed;

    private PstnAudioEndpoints(AudioRecord record, AudioTrack track) {
        this(record, track, null, 0L, false, -1, -1, false, "none", "helper");
    }

    private PstnAudioEndpoints(
            AudioRecord record,
            AudioTrack track,
            AudioManager modeManager,
            long modeGeneration,
            boolean deferModeRelease,
            int initialMode,
            int effectiveMode,
            boolean modeRedirectApplied,
            String modeRedirectError,
            String apiKind) {
        this.record = record;
        this.track = track;
        this.modeManager = modeManager;
        this.modeGeneration = modeGeneration;
        this.deferModeRelease = deferModeRelease;
        this.initialMode = initialMode;
        this.effectiveMode = effectiveMode;
        this.modeRedirectApplied = modeRedirectApplied;
        this.modeRedirectError = modeRedirectError == null ? "none" : modeRedirectError;
        this.apiKind = apiKind == null ? "builder" : apiKind;
    }

    static Map<String, Object> probeFields() {
        Map<String, Object> fields = new LinkedHashMap<>();
        AudioManager manager = shellManager;
        if (Build.VERSION.SDK_INT < 33 || Process.myUid() != 2000 || manager == null) {
            fields.put("pstn_interceptable", "unsupported");
            fields.put("audio_mode", -1);
            return fields;
        }
        int mode = -1;
        try { mode = manager.getMode(); }
        catch (Exception | LinkageError ignored) { }
        fields.put("audio_mode", mode);
        try {
            boolean interceptable = Boolean.TRUE.equals(invoke(manager, "isPstnCallAudioInterceptable"));
            fields.put("pstn_interceptable", interceptable ? "yes" : "no");
        } catch (Exception | LinkageError error) {
            fields.put("pstn_interceptable", "error");
            fields.put("pstn_probe_error", error.getClass().getSimpleName());
        }
        return fields;
    }

    static PstnAudioEndpoints open() throws Exception {
        return open(false);
    }

    static PstnAudioEndpoints open(boolean receiveOnly) throws Exception {
        if (Build.VERSION.SDK_INT < 33 || Process.myUid() != 2000)
            throw new UnsupportedOperationException("PSTN redirection requires Android 13+ shell");
        AudioManager manager = shellManager;
        Context context = shellContext;
        if (manager == null || context == null)
            throw new IllegalStateException("Shell audio context unavailable");
        return openWithShellAttribution(manager, context, receiveOnly);
    }

    /** Prepare this before accepting PCM clients so the framework mode listener has a looper. */
    static void prepareShellManager() throws Exception {
        if (Build.VERSION.SDK_INT < 33 || Process.myUid() != 2000) return;
        Class<?> activityThread = Class.forName("android.app.ActivityThread");
        Object thread = activityThread.getMethod("currentActivityThread").invoke(null);
        if (thread == null) thread = activityThread.getMethod("systemMain").invoke(null);
        Context system = (Context) activityThread.getMethod("getSystemContext").invoke(thread);
        Context shell = new ShellAudioContext(system.createPackageContext("com.android.shell", 0));
        Constructor<AudioManager> constructor = AudioManager.class.getDeclaredConstructor(Context.class);
        constructor.setAccessible(true);
        AudioManager manager = constructor.newInstance(shell);
        shellContext = shell;
        shellManager = manager;
    }

    /**
     * iTell sets the Builder context and redirection mode explicitly. The AudioManager convenience
     * methods create AudioRecord.Builder internally without this shell Context in app_process.
     */
    private static PstnAudioEndpoints openWithShellAttribution(
            AudioManager manager, Context context, boolean receiveOnly) throws Exception {
        // Cancel any pending delayed MODE_NORMAL release from a just-ended early-media session.
        long myGeneration = MODE_GENERATION.incrementAndGet();
        int initialMode = manager.getMode();
        long modeWaitDeadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(600L);
        while (initialMode != 2 && initialMode != 4 && initialMode != 5
                && System.nanoTime() < modeWaitDeadline) {
            try { Thread.sleep(50L); }
            catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                break;
            }
            initialMode = manager.getMode();
        }
        if (initialMode != 2 && initialMode != 4 && initialMode != 5) // IN_CALL, CALL_SCREENING, CALL_REDIRECT
            throw new IllegalStateException("No active PSTN audio mode: " + initialMode);
        if (!Boolean.TRUE.equals(invoke(manager, "isPstnCallAudioInterceptable")))
            throw new UnsupportedOperationException("PSTN redirection not supported by device");

        boolean ownsModeLock = false;
        boolean modeRedirectApplied = false;
        String modeRedirectError = "none";
        try {
            manager.setMode(MODE_CALL_REDIRECT);
            ownsModeLock = true;
            modeRedirectApplied = manager.getMode() == MODE_CALL_REDIRECT;
        } catch (Exception | LinkageError modeErr) {
            modeRedirectError = modeErr.getClass().getSimpleName();
            modeRedirectApplied = manager.getMode() == MODE_CALL_REDIRECT;
            if (modeRedirectApplied) ownsModeLock = true;
        }
        int effectiveMode = initialMode;
        try { effectiveMode = manager.getMode(); }
        catch (Exception | LinkageError ignored) { }

        AudioRecord record = null;
        AudioTrack track = null;
        String apiKind = "builder";
        try {
            AudioFormat inputFormat = format(AudioFormat.CHANNEL_IN_MONO);
            AudioFormat outputFormat = format(AudioFormat.CHANNEL_OUT_MONO);

            // Always use explicit Builders with ShellAudioContext + CALL_REDIRECT_PSTN (iTell openRedirection).
            // AudioManager's convenience getCallDownlinkExtractionAudioRecord() lacks this shell Context in
            // app_process and can return an initialized AudioRecord that fails at startRecording().
            int recordBuffer = recommendedRecordBuffer(
                    AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT));
            int trackBuffer = recommendedTrackBuffer(
                    AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT));

            AudioAttributes.Builder captureAttributes = new AudioAttributes.Builder();
            invoke(captureAttributes, "setInternalCapturePreset",
                    new Class<?>[] {int.class}, VOICE_DOWNLINK);
            AudioRecord.Builder recordBuilder = new AudioRecord.Builder();
            invoke(recordBuilder, "setAudioAttributes",
                    new Class<?>[] {AudioAttributes.class}, captureAttributes.build());
            recordBuilder.setAudioFormat(inputFormat).setBufferSizeInBytes(recordBuffer);
            setBuilderContext(recordBuilder, context);
            invoke(recordBuilder, "setCallRedirectionMode",
                    new Class<?>[] {int.class}, CALL_REDIRECT_PSTN);
            record = recordBuilder.build();
            if (record == null || record.getState() != AudioRecord.STATE_INITIALIZED)
                throw new IllegalStateException("PSTN downlink initialization failed");

            AudioAttributes.Builder injectionAttributes = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH);
            invoke(injectionAttributes, "setSystemUsage",
                    new Class<?>[] {int.class}, USAGE_CALL_ASSISTANT);
            AudioTrack.Builder trackBuilder = new AudioTrack.Builder()
                    .setAudioAttributes(injectionAttributes.build())
                    .setAudioFormat(outputFormat)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(trackBuffer);
            if (Build.VERSION.SDK_INT >= 26) {
                try { trackBuilder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY); }
                catch (RuntimeException ignored) { }
            }
            setBuilderContext(trackBuilder, context);
            invoke(trackBuilder, "setCallRedirectionMode",
                    new Class<?>[] {int.class}, CALL_REDIRECT_PSTN);
            track = trackBuilder.build();
            if (track == null || track.getState() != AudioTrack.STATE_INITIALIZED)
                throw new IllegalStateException("PSTN uplink initialization failed");
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    int cap = track.getBufferCapacityInFrames();
                    if (cap > 0) {
                        track.setStartThresholdInFrames(Math.min(cap, 160));
                        track.setBufferSizeInFrames(Math.min(cap, 320));
                    }
                } catch (RuntimeException ignored) { }
            }
            return new PstnAudioEndpoints(
                    record,
                    track,
                    ownsModeLock ? manager : null,
                    myGeneration,
                    receiveOnly,
                    initialMode,
                    effectiveMode,
                    modeRedirectApplied,
                    modeRedirectError,
                    apiKind);
        } catch (Exception | LinkageError error) {
            try {
                new PstnAudioEndpoints(
                        record,
                        track,
                        ownsModeLock ? manager : null,
                        myGeneration,
                        false,
                        initialMode,
                        effectiveMode,
                        modeRedirectApplied,
                        modeRedirectError,
                        apiKind).close();
            } catch (RuntimeException secondary) { error.addSuppressed(secondary); }
            throw error;
        }
    }

    private static final int SAMPLE_RATE = 8000;

    /** Test seam for the public AudioManager API boundary. Production uses the explicit builders. */
    static PstnAudioEndpoints open(Object manager) throws Exception {
        int mode = ((Number) invoke(manager, "getMode")).intValue();
        if (mode != 2 && mode != 4 && mode != 5)
            throw new IllegalStateException("No active PSTN audio mode");
        if (!Boolean.TRUE.equals(invoke(manager, "isPstnCallAudioInterceptable")))
            throw new UnsupportedOperationException("PSTN redirection not supported by device");
        AudioRecord record = null;
        AudioTrack track = null;
        AudioFormat input = format(AudioFormat.CHANNEL_IN_MONO);
        AudioFormat output = format(AudioFormat.CHANNEL_OUT_MONO);
        try {
            record = (AudioRecord) invoke(manager, "getCallDownlinkExtractionAudioRecord",
                    new Class<?>[] {AudioFormat.class}, input);
            if (record == null || record.getState() != AudioRecord.STATE_INITIALIZED)
                throw new IllegalStateException("PSTN downlink initialization failed");
            track = (AudioTrack) invoke(manager, "getCallUplinkInjectionAudioTrack",
                    new Class<?>[] {AudioFormat.class}, output);
            if (track == null || track.getState() != AudioTrack.STATE_INITIALIZED)
                throw new IllegalStateException("PSTN uplink initialization failed");
            return new PstnAudioEndpoints(record, track);
        } catch (Exception | LinkageError error) {
            try { new PstnAudioEndpoints(record, track).close(); }
            catch (RuntimeException secondary) { error.addSuppressed(secondary); }
            throw error;
        }
    }

    private static void setBuilderContext(Object builder, Context context) throws Exception {
        invoke(builder, "setContext", new Class<?>[] {Context.class}, context);
    }

    private static int recommendedBuffer(int minBuffer, int sampleRate) {
        return Math.max(minBuffer, Math.max(BridgeProtocol.FRAME_BYTES * 10, sampleRate / 50 * 8));
    }

    /** Low-latency downlink capture buffer (~80 ms or HAL minimum) to cut peer->iPhone delay. */
    private static int recommendedRecordBuffer(int minBuffer) {
        return Math.max(minBuffer, BridgeProtocol.FRAME_BYTES * 4);
    }

    /** Low-latency uplink injection buffer (~40 ms or HAL minimum) to keep iPhone->peer voice snappy. */
    private static int recommendedTrackBuffer(int minBuffer) {
        return Math.max(minBuffer, BridgeProtocol.FRAME_BYTES * 2);
    }

    private static AudioFormat format(int channels) {
        return new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE).setChannelMask(channels).build();
    }

    private static Object invoke(Object target, String method, Class<?>[] parameterTypes,
            Object... args) throws Exception {
        try {
            Method declared = target.getClass().getMethod(method, parameterTypes);
            return declared.invoke(target, args);
        } catch (InvocationTargetException error) {
            Throwable cause = error.getCause();
            if (cause instanceof Exception exception) throw exception;
            if (cause instanceof Error fatal) throw fatal;
            throw error;
        }
    }

    private static Object invoke(Object target, String method) throws Exception {
        return invoke(target, method, new Class<?>[0]);
    }

    private static final class ShellAudioContext extends ContextWrapper {
        private final AttributionSource source;

        ShellAudioContext(Context base) {
            super(base);
            source = new AttributionSource.Builder(Process.myUid())
                    .setPackageName("com.android.shell")
                    .build();
        }

        @Override public Context getApplicationContext() { return this; }
        @Override public AttributionSource getAttributionSource() { return source; }
        @Override public String getPackageName() { return "com.android.shell"; }
        @Override public String getOpPackageName() { return "com.android.shell"; }
        // Present on newer releases; kept without @Override so Android 13 can load this class.
        public int getDeviceId() { return 0; }
    }

    @Override public synchronized void close() {
        if (closed) return;
        closed = true;
        try {
            try {
                if (track != null) {
                    try { if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) track.stop(); }
                    finally { track.release(); }
                }
            } finally {
                if (record != null) {
                    try { if (record.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) record.stop(); }
                    finally { record.release(); }
                }
            }
        } finally {
            if (modeManager != null && modeGeneration > 0L) {
                if (deferModeRelease) {
                    // Hold MODE_CALL_REDIRECT briefly across the outgoing dialing -> active
                    // media handoff so Android's speaker never wakes up between sessions.
                    final AudioManager targetManager = modeManager;
                    final long expectedGeneration = modeGeneration;
                    try {
                        MODE_RELEASER.schedule(() -> {
                            if (MODE_GENERATION.get() == expectedGeneration) {
                                try { targetManager.setMode(AudioManager.MODE_NORMAL); }
                                catch (RuntimeException ignored) { }
                            }
                        }, EARLY_HANDOFF_GRACE_MS, TimeUnit.MILLISECONDS);
                    } catch (RuntimeException rejected) {
                        if (MODE_GENERATION.get() == expectedGeneration) {
                            try { targetManager.setMode(AudioManager.MODE_NORMAL); }
                            catch (RuntimeException ignored) { }
                        }
                    }
                } else if (MODE_GENERATION.get() == modeGeneration) {
                    try { modeManager.setMode(AudioManager.MODE_NORMAL); }
                    catch (RuntimeException ignored) { }
                }
            }
        }
    }
}
