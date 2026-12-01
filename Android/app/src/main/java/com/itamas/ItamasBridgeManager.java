package com.itamas;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import rikka.shizuku.Shizuku;

public final class ItamasBridgeManager {
    interface DialerRoleCallback {
        void onResult(boolean success, String detail);
    }

    static final int PERMISSION_REQUEST = 7301;
    static final String MANAGER_PACKAGE = "moe.shizuku.privileged.api";
    static final String DOWNLOAD_URL = "https://shizuku.rikka.app/zh-hans/download/";
    record StartupSnapshot(boolean installed, boolean running, boolean authorized) {}
    private static volatile ItamasBridgeManager instance;

    private final Context app;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ExecutorService rootWorker = Executors.newSingleThreadExecutor();
    private final AtomicBoolean rootStartInFlight = new AtomicBoolean();
    private final java.util.concurrent.atomic.AtomicLong privilegeGeneration = new java.util.concurrent.atomic.AtomicLong();
    private final PrivilegedBridgeCoordinator coordinator = new PrivilegedBridgeCoordinator();
    private final MuteRequestRetrier muteRetrier;
    private final AtomicBoolean statusRefreshInFlight = new AtomicBoolean();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object roleLock = new Object();
    private final Shizuku.UserServiceArgs serviceArgs;
    private volatile String status = "Wait for permission channel";
    private volatile boolean binding;
    private final ServiceBindAttempt bindAttempt = new ServiceBindAttempt();
    private volatile ServiceConnection connection;
    private volatile PrivilegedBridgeClient privilegedClient;
    private volatile RootBridgeTransport rootTransport;
    private DirectAdbConnection directAdb;
    private final AtomicBoolean directStarting = new AtomicBoolean();
    private volatile long lastDirectAutoRecoverAt;
    private volatile long directAutoRecoverBackoffMs = 15_000L;
    private volatile boolean cachedHotspotKnown;
    private volatile boolean cachedHotspotEnabled;
    private volatile long cachedHotspotAt;
    private final java.util.concurrent.ScheduledExecutorService directKeepalive =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "itamas-direct-keepalive");
                t.setDaemon(true);
                return t;
            });

    private final java.util.concurrent.atomic.AtomicLong pairingGeneration = new java.util.concurrent.atomic.AtomicLong();
    private volatile boolean directSettingsSuspended;
    void cancelDirectPairing() { pairingGeneration.incrementAndGet(); }

    void pauseDirectChannelForWirelessSettings() {
        directSettingsSuspended = true;
        privilegeGeneration.incrementAndGet();
        directStarting.set(false);
        rootWorker.execute(() -> {
            RootBridgeTransport active = rootTransport;
            rootTransport = null;
            if (active != null) active.close();
            if (directAdb != null) try { directAdb.disconnect(); } catch (Exception ignored) { }
            coordinator.disconnect();
        });
    }

    void resumeDirectChannelAfterWirelessSettings() {
        if (!directSettingsSuspended) return;
        directSettingsSuspended = false;
        if (channel == PrivilegeChannelPreference.Channel.ADB) startDirectChannel();
    }

    void pairDirectCode(String rawCode, java.util.function.Consumer<String> result) {
        String code = PairingCode.normalize(rawCode);
        if (code == null) { result.accept("Enter the six-digit pairing code"); return; }
        long attempt = pairingGeneration.incrementAndGet();
        directSettingsSuspended = false;
        rootWorker.execute(() -> {
            try {
                LocalAdbDiscovery.Endpoint endpoint = LocalAdbDiscovery.find(app, true, 25000);
                if (attempt != pairingGeneration.get()) return;
                if (directAdb == null) directAdb = new DirectAdbConnection(app);
                if (!directAdb.pair(endpoint.host(), endpoint.port(), code))
                    throw new java.io.IOException("pairing_rejected");
                if (attempt != pairingGeneration.get()) return;
                android.content.SharedPreferences prefs = app.getSharedPreferences("direct_adb", 0);
                prefs.edit()
                        .putBoolean("paired", true)
                        .remove("bridge_port")
                        .remove("bridge_token")
                        .apply();
                BridgeLog.info("direct_adb_pair_succeeded");
                mainHandler.post(() -> {
                    if (attempt == pairingGeneration.get()) result.accept("Paired. Connecting automatically…");
                });
                // Give adbd ~450ms to persist the newly paired key before TLS connect.
                try { Thread.sleep(450); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
                if (attempt != pairingGeneration.get()) return;
                channel = PrivilegeChannelPreference.Channel.ADB;
                PrivilegeChannelPreference.set(app, PrivilegeChannelPreference.Channel.ADB);
                directSettingsSuspended = false;
                long gen = privilegeGeneration.incrementAndGet();
                detachRootChannel();
                disconnectItamas();
                directStarting.set(true);
                RootBridgeTransport freshTransport = null;
                try {
                    if (connectDirectAdbWithRetry(gen)) {
                        freshTransport = RootBridgeTransport.startAdb(app, directAdb);
                        RootBridgeTransport ready = freshTransport;
                        worker.execute(() -> {
                            try {
                                if (gen == privilegeGeneration.get()
                                        && channel == PrivilegeChannelPreference.Channel.ADB) connectRoot(ready);
                                else ready.close();
                            } finally { directStarting.set(false); }
                        });
                    } else {
                        directStarting.set(false);
                    }
                } catch (Exception connErr) {
                    if (freshTransport != null) freshTransport.close();
                    directStarting.set(false);
                    String reason = connErr.getMessage() != null ? connErr.getMessage() : connErr.getClass().getSimpleName();
                    if (gen == privilegeGeneration.get())
                        status = "Direct connection failed: " + reason;
                    BridgeLog.info("direct_adb_post_pair_connect_failed type=" + connErr.getClass().getSimpleName()
                            + " reason=" + BridgeFailure.describe(connErr));
                }
            } catch (Exception error) {
                String failMsg = "Pairing failed. Keep the pairing-code window open and enter its current code again.";
                BridgeLog.info("direct_adb_pair_failed type=" + error.getClass().getSimpleName()
                        + " reason=" + BridgeFailure.describe(error));
                mainHandler.post(() -> { if (attempt == pairingGeneration.get()) result.accept(failMsg); });
            }
        });
    }

    void reconnectDirect() {
        if (channel == PrivilegeChannelPreference.Channel.ADB)
            worker.execute(this::handoffToDirectChannel);
        else setPrivilegeChannel(PrivilegeChannelPreference.Channel.ADB);
    }

    void applyOfflineTcpip5555Now() {
        rootWorker.execute(() -> {
            try {
                if (directAdb == null) directAdb = new DirectAdbConnection(app);
                LocalAdbDiscovery.Endpoint endpoint = LocalAdbDiscovery.find(app, false, 3000L);
                if (endpoint != null && directAdb.connect(endpoint.host(), endpoint.port())) {
                    if (directAdb.enableTcpip5555IfNeeded()) {
                        BridgeLog.info("direct_adb_tcpip_5555_applied_live");
                        Thread.sleep(800);
                        RootBridgeTransport current = rootTransport;
                        boolean alive = false;
                        if (current != null) {
                            try { current.status(); alive = true; } catch (Exception ignored2) { }
                        }
                        if (!alive && channel == PrivilegeChannelPreference.Channel.ADB && !directSettingsSuspended) {
                            detachRootChannel();
                            startDirectChannel();
                        }
                    }
                }
            } catch (Exception ignored) { }
        });
    }

    /** Stop the previous privileged PCM owner before the ADB shell claims port 17580. */
    private void handoffToDirectChannel() {
        if (directSettingsSuspended || channel != PrivilegeChannelPreference.Channel.ADB) return;
        if (rootTransport != null && bridgeRunning()) return;
        if (directStarting.get()) return;
        detachRootChannel();
        disconnectItamas();
        startDirectChannel();
    }

    /** Wireless-debugging pairing and the separate connect service are published asynchronously. */
    private boolean connectDirectAdbWithRetry(long generation) throws Exception {
        long deadline = android.os.SystemClock.elapsedRealtime() + 28_000;
        int attempts = 0;
        boolean usbDebugTried = false;
        boolean tcpip5555Tried = false;
        java.util.HashSet<String> failedEndpoints = new java.util.HashSet<>();
        Exception lastFailure = null;
        boolean stabilityApplied = false;
        boolean offlineTcpipEnabled = app.getSharedPreferences("direct_adb", 0)
                .getBoolean("offline_tcpip_5555", true);
        if (offlineTcpipEnabled) {
            try {
                directAdb.disconnect();
                directAdb.setTimeout(1, java.util.concurrent.TimeUnit.SECONDS);
                if (directAdb.connect("127.0.0.1", 5555)) {
                    directAdb.setTimeout(5, java.util.concurrent.TimeUnit.SECONDS);
                    if (directAdb.applyStabilitySettings(app.getPackageName())) {
                        BridgeLog.info("direct_adb_stability_settings_applied via=tcpip_5555");
                    }
                    BridgeLog.info("direct_adb_connect_succeeded via=tcpip_5555");
                    return true;
                }
            } catch (Exception ignored) {
                // Port 5555 not open yet; proceed directly to wireless debugging discovery.
            } finally {
                directAdb.setTimeout(15, java.util.concurrent.TimeUnit.SECONDS);
            }
        }
        while (android.os.SystemClock.elapsedRealtime() < deadline
                && generation == privilegeGeneration.get()
                && channel == PrivilegeChannelPreference.Channel.ADB) {
            attempts++;
            long remaining = deadline - android.os.SystemClock.elapsedRealtime();
            LocalAdbDiscovery.Endpoint endpoint = null;
            if (attempts % 3 == 1) failedEndpoints.clear();
            try {
                endpoint = LocalAdbDiscovery.find(app, false, Math.min(3000L, remaining), failedEndpoints);
            } catch (Exception error) {
                if (error instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                    throw error;
                }
                lastFailure = error;
            }
            if (generation != privilegeGeneration.get()
                    || channel != PrivilegeChannelPreference.Channel.ADB) return false;
            if (endpoint != null) {
                try {
                    directAdb.disconnect();
                    directAdb.setTimeout(3, java.util.concurrent.TimeUnit.SECONDS);
                    boolean connected = false;
                    try {
                        connected = directAdb.connect(endpoint.host(), endpoint.port());
                    } catch (io.github.muntashirakon.adb.AdbPairingRequiredException pairingErr) {
                        throw pairingErr;
                    } catch (Exception primaryErr) {
                        lastFailure = primaryErr;
                        if (!"127.0.0.1".equals(endpoint.host())) {
                            try {
                                directAdb.disconnect();
                                connected = directAdb.connect("127.0.0.1", endpoint.port());
                            } catch (io.github.muntashirakon.adb.AdbPairingRequiredException pairingErr) {
                                throw pairingErr;
                            } catch (Exception ignoredLoopback) {
                                try { directAdb.disconnect(); } catch (Exception ignored) { }
                            }
                        }
                    }
                    if (connected) {
                        if (!usbDebugTried) {
                            usbDebugTried = true;
                            if (directAdb.enableUsbDebuggingIfNeeded()) {
                                BridgeLog.info("direct_adb_usb_debugging_enabled reconnecting=true");
                                directAdb.disconnect();
                                failedEndpoints.clear();
                                Thread.sleep(600);
                                continue;
                            }
                        }
                        if (!stabilityApplied) {
                            stabilityApplied = true;
                            if (directAdb.applyStabilitySettings(app.getPackageName())) {
                                BridgeLog.info("direct_adb_stability_settings_applied via=wireless");
                            }
                        }
                        if (offlineTcpipEnabled && !tcpip5555Tried) {
                            tcpip5555Tried = true;
                            if (directAdb.enableTcpip5555IfNeeded()) {
                                BridgeLog.info("direct_adb_tcpip_5555_enabled_pre_launch reconnecting=true");
                                directAdb.disconnect();
                                failedEndpoints.clear();
                                Thread.sleep(750);
                                try {
                                    directAdb.setTimeout(2, java.util.concurrent.TimeUnit.SECONDS);
                                    if (directAdb.connect("127.0.0.1", 5555)) {
                                        BridgeLog.info("direct_adb_connect_succeeded via=tcpip_5555_post_enable");
                                        return true;
                                    }
                                } catch (Exception ignoredTcp) {
                                    try { directAdb.disconnect(); } catch (Exception ignored2) { }
                                } finally {
                                    directAdb.setTimeout(15, java.util.concurrent.TimeUnit.SECONDS);
                                }
                                continue;
                            }
                        }
                        BridgeLog.info("direct_adb_connect_succeeded attempts=" + attempts + " port=" + endpoint.port());
                        return true;
                    }
                    failedEndpoints.add(endpoint.host() + ":" + endpoint.port());
                    lastFailure = new java.io.IOException("adb_connect_rejected:" + endpoint.port());
                } catch (io.github.muntashirakon.adb.AdbPairingRequiredException error) {
                    lastFailure = error;
                    // Right after pairing, adbd may take a moment to commit the new key; retry a few times.
                    if (attempts >= 5) throw error;
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw interrupted;
                } catch (java.io.IOException error) {
                    failedEndpoints.add(endpoint.host() + ":" + endpoint.port());
                    lastFailure = error;
                } finally {
                    directAdb.setTimeout(15, java.util.concurrent.TimeUnit.SECONDS);
                }
            }
            if (attempts == 1 || attempts % 5 == 0) {
                BridgeLog.info("direct_adb_connect_retry attempt=" + attempts
                        + " phase=" + (endpoint == null ? "discover" : "connect")
                        + " reason=" + (lastFailure == null ? "endpoint_unavailable"
                            : lastFailure.getClass().getSimpleName()));
            }
            long pause = Math.min(350L, deadline - android.os.SystemClock.elapsedRealtime());
            if (pause > 0) Thread.sleep(pause);
        }
        if (generation != privilegeGeneration.get()
                || channel != PrivilegeChannelPreference.Channel.ADB) return false;
        BridgeLog.info("direct_adb_connect_exhausted attempts=" + attempts
                + " reason=" + (lastFailure == null ? "connection_service_not_found"
                    : lastFailure.getClass().getSimpleName()));
        if (lastFailure != null) throw lastFailure;
        throw new java.io.IOException("connection_service_not_found");
    }

    private static boolean isLocalAdbHost(String host) throws Exception {
        java.net.InetAddress address = java.net.InetAddress.getByName(host);
        return address.isLoopbackAddress() || java.net.NetworkInterface.getByInetAddress(address) != null;
    }

    private void startDirectChannel() {
        if (directSettingsSuspended || channel != PrivilegeChannelPreference.Channel.ADB || rootTransport != null
                || !directStarting.compareAndSet(false, true)) return;
        long generation = privilegeGeneration.get();
        status = "Connecting directly…";
        rootWorker.execute(() -> {
            RootBridgeTransport transport = null;
            try {
                transport = RootBridgeTransport.reconnectExisting(app);
                if (transport == null) {
                    android.content.SharedPreferences prefs = app.getSharedPreferences("direct_adb", 0);
                    if (!prefs.getBoolean("paired", false) && prefs.getString("host", "").isEmpty())
                        throw new IllegalStateException("pairing_required");
                    if (directAdb == null) directAdb = new DirectAdbConnection(app);
                    if (!connectDirectAdbWithRetry(generation)) return;
                    transport = RootBridgeTransport.startAdb(app, directAdb);
                }
                RootBridgeTransport ready = transport;
                worker.execute(() -> {
                    try {
                        if (generation == privilegeGeneration.get()
                                && channel == PrivilegeChannelPreference.Channel.ADB) connectRoot(ready);
                        else ready.close();
                    } finally { directStarting.set(false); }
                });
                return;
            } catch (Exception error) {
                if (transport != null) transport.close();
                directAutoRecoverBackoffMs = Math.min(directAutoRecoverBackoffMs * 2L, 120_000L);
                if (generation == privilegeGeneration.get())
                    status = "Direct connection unavailable. Open direct setup and check Wireless debugging.";
                BridgeLog.info("direct_adb_start_failed type=" + error.getClass().getSimpleName() + " reason=" + BridgeFailure.describe(error));
            } finally {
                if (transport == null) directStarting.set(false);
            }
        });
    }

    private volatile PrivilegeChannelPreference.Channel channel;
    private final java.util.concurrent.atomic.AtomicLong audioWatchdogGeneration = new java.util.concurrent.atomic.AtomicLong();
    private volatile boolean audioWatchdogActive;
    private String audioWatchdogKey = "";
    private final ExecutorService audioProbeWorker = Executors.newSingleThreadExecutor();
    private final AtomicBoolean audioProbeInFlight = new AtomicBoolean();
    private volatile String lastPCMHealthReport = "";
    private final AudioHealthReportCache audioHealthReport = new AudioHealthReportCache();
    private volatile long lastPCMHealthLogAt;
    private DialerRoleCallback pendingRoleCallback;
    private boolean roleRequestInFlight;

    private final Shizuku.OnBinderReceivedListener binderReceived = this::onBinderReceived;
    private final Shizuku.OnBinderDeadListener binderDead = this::onBinderDead;
    private final Shizuku.OnRequestPermissionResultListener permissionResult = (requestCode, grantResult) -> {
        if (channel == PrivilegeChannelPreference.Channel.ADB
                || channel == PrivilegeChannelPreference.Channel.ROOT || rootTransport != null) return;
        if (requestCode != PERMISSION_REQUEST) return;
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            BridgeLog.info("itamas_permission_granted");
            bindPrivilegedService();
        } else {
            status = "iTamas Authorization Denied";
            BridgeLog.info("itamas_permission_denied");
            finishDialerRoleRequest(false, "iTamas Authorization Denied");
        }
    };

    private ServiceConnection newConnection(long attempt, long generation) { return new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            worker.execute(() -> {
                if (connection != this || !bindAttempt.connected(attempt)) return;
                binding = false;
                if (!PrivilegeChannelGate.accepts(generation, privilegeGeneration.get()) || !itamasAllowed()) return;
                try {
                    PrivilegedBridgeClient client = new PrivilegedBridgeClient(binder);
                    privilegedClient = client;
                    coordinator.connect(client);
                    status = "iTamas is connected · " + client.status();
                    BridgeLog.info("itamas_user_service_connected " + status);
                    runPendingDialerRoleRequest(client);
                } catch (Exception error) {
                    status = "iTamas Service Launch Failed";
                    privilegedClient = null;
                    coordinator.disconnect();
                    BridgeLog.error("itamas_user_service_connect_failed", error);
                    finishDialerRoleRequest(false, "iTamas Service Launch Failed");
                }
            });
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            worker.execute(() -> {
                if (connection != this) return;
                bindAttempt.cancel();
                binding = false;
                if (generation != privilegeGeneration.get() || channel == PrivilegeChannelPreference.Channel.ADB || channel == PrivilegeChannelPreference.Channel.ROOT || rootTransport != null) return;
                privilegedClient = null;
                coordinator.disconnect();
                status = "iTamas Service is disconnected";
                BridgeLog.info("itamas_user_service_disconnected");
                finishDialerRoleRequest(false, "iTamas Service is disconnected");
            });
        }
    }; }

    private ItamasBridgeManager(Context context) {
        app = context.getApplicationContext();
        try { coordinator.setOutputPolicy(AppConfig.callAudioVolumePolicy(app)); }
        catch (Exception error) { throw new IllegalStateException(error); }
        muteRetrier = new MuteRequestRetrier(new MuteRequestRetrier.Scheduler() {
            @Override public void execute(Runnable task) { worker.execute(task); }
            @Override public void schedule(Runnable task, long delayMillis) {
                mainHandler.postDelayed(() -> worker.execute(task), delayMillis);
            }
        }, coordinator::setLocalOutputMuted, (muted, error) -> {

            if (error != null) {
                status = "Native call volume control failed";
                BridgeLog.error("itamas_local_output_failed target_muted=" + muted, error);
            } else if (coordinator.connected()) {
                String channel = rootTransport != null ? (this.channel == PrivilegeChannelPreference.Channel.ADB ? "Direct ADB" : "Root") : "iTamas";
                status = channel + " It is connected · " + coordinator.lastResult();
                BridgeLog.info((rootTransport != null ? "root" : "itamas")
                        + "_local_output target_muted=" + muted
                        + " result=" + coordinator.lastResult());
            } else {
                BridgeLog.info("privileged_local_output_queued target_muted=" + muted);
            }
            // Persist both mute and restore outcomes even when ordinary Debug logging
            // is disabled. A queued intent is not a verified privileged operation.
            BridgeLog.watchdog("audio_watchdog phase=" + (muted ? "mute" : "restore")
                    + " success=" + (error == null && coordinator.connected())
                    + " result=" + coordinator.lastResult()
                    + " error=" + (error == null ? "none" : error.getClass().getSimpleName())
                    + " acoustic_check=unavailable");
        });
        serviceArgs = new Shizuku.UserServiceArgs(new ComponentName(
                app.getPackageName(), ItamasBridgeUserService.class.getName()))
                .daemon(true)
                .processNameSuffix("pcm_shell")
                .debuggable((app.getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0)
                .tag("airsim-pcm-v1")
                // Bump when the embedded bridge or its lifecycle changes so an
                // APK update cannot keep Vivo/Samsung running an old daemon.
                .version(AppInformation.privilegedServiceVersion(app));
        channel = PrivilegeChannelPreference.get(app);
        if (channel == PrivilegeChannelPreference.Channel.ADB) {
            handoffToDirectChannel();
        } else {
            startRootChannel();
            Shizuku.addBinderReceivedListenerSticky(binderReceived);
            Shizuku.addBinderDeadListener(binderDead);
            Shizuku.addRequestPermissionResultListener(permissionResult);
        }
        SMSCommandExecutor.setPrivilegedSender(this::sendSms);
        DefaultCallAccount.setSubscriptionResolver(this::resolveSmsSubscription);
        directKeepalive.scheduleWithFixedDelay(() -> {
            try {
                if (channel == PrivilegeChannelPreference.Channel.ADB && !directSettingsSuspended) {
                    refreshBridgeStatus();
                }
            } catch (Throwable ignored) { }
        }, 45L, 45L, java.util.concurrent.TimeUnit.SECONDS);
        registerDirectWifiCallback();
    }

    private void registerDirectWifiCallback() {
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            android.net.NetworkRequest request = new android.net.NetworkRequest.Builder()
                    .addTransportType(android.net.NetworkCapabilities.TRANSPORT_WIFI)
                    .build();
            cm.registerNetworkCallback(request, new android.net.ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(android.net.Network network) {
                    directAutoRecoverBackoffMs = 15_000L;
                    lastDirectAutoRecoverAt = 0L;
                    if (channel == PrivilegeChannelPreference.Channel.ADB
                            && !directSettingsSuspended
                            && !coordinator.connected()
                            && !directStarting.get()) {
                        android.content.SharedPreferences prefs = app.getSharedPreferences("direct_adb", 0);
                        if (prefs.getBoolean("paired", false) || !prefs.getString("host", "").isEmpty()) {
                            BridgeLog.info("direct_adb_wifi_available_recover");
                            mainHandler.postDelayed(() -> {
                                if (channel == PrivilegeChannelPreference.Channel.ADB
                                        && !directSettingsSuspended
                                        && !coordinator.connected()
                                        && !directStarting.get()) {
                                    startDirectChannel();
                                }
                            }, 1_500L);
                        }
                    }
                }
            });
        } catch (Throwable ignored) { }
    }

    private boolean isWifiConnected() {
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            android.net.Network active = cm.getActiveNetwork();
            if (active == null) return false;
            android.net.NetworkCapabilities caps = cm.getNetworkCapabilities(active);
            return caps != null && caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI);
        } catch (Throwable ignored) {
            return false;
        }
    }

    static ItamasBridgeManager initialize(Context context) {
        return get(context);
    }

    static ItamasBridgeManager get(Context context) {
        ItamasBridgeManager value = instance;
        if (value != null) return value;
        synchronized (ItamasBridgeManager.class) {
            if (instance == null) instance = new ItamasBridgeManager(context);
            return instance;
        }
    }

    private void startRootChannel() {
        if (!PrivilegeChannelGate.canStartRoot(channel.name(), rootTransport != null, rootStartInFlight.get())) return;
        if (!rootStartInFlight.compareAndSet(false, true)) return;
        long generation = privilegeGeneration.get();
        rootWorker.execute(() -> {
            try {
                RootBridgeTransport root = RootBridgeTransport.start(app);
                worker.execute(() -> {
                    try {
                        if (!PrivilegeChannelGate.accepts(generation, privilegeGeneration.get())) root.close();
                        else connectRoot(root);
                    } finally {
                        rootStartInFlight.set(false);
                        resumeSelectedChannel(generation);
                    }
                });
            } catch (Throwable error) {
                // Root is optional: a missing su, SELinux denial or class-loading
                // error must degrade to iTamas instead of killing the app.
                BridgeLog.info("root_bridge_unavailable " + error.getClass().getSimpleName());
                worker.execute(() -> {
                    rootStartInFlight.set(false);
                    if (generation == privilegeGeneration.get()) status = channel == PrivilegeChannelPreference.Channel.ROOT
                            ? "Root Unauthorized or unavailable" : "Root Not available and waiting iTamas";
                    resumeSelectedChannel(generation);
                });
            }
        });
    }

    private boolean itamasAllowed() {
        return PrivilegeChannelGate.canBindItamas(channel.name(), rootTransport != null, rootStartInFlight.get());
    }

    private void resumeSelectedChannel(long completedGeneration) {
        // A late Root result must not resurrect an older selection. A new explicit
        // Root selection may retry once after the old in-flight attempt drains.
        if (completedGeneration != privilegeGeneration.get()
                && channel != PrivilegeChannelPreference.Channel.ITAMAS) {
            startRootChannel();
        } else if (itamasAllowed()) {
            try {
                if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) bindPrivilegedService();
            } catch (RuntimeException error) { BridgeLog.error("itamas_fallback_failed", error); }
        }
    }

    private void connectRoot(RootBridgeTransport root) {
        synchronized (this) {
            if (channel == PrivilegeChannelPreference.Channel.ITAMAS) {
                root.close();
                return;
            }
            if (rootTransport != null) {
                root.close();
                return;
            }
            try {
                disconnectItamas();
                rootTransport = root;
                coordinator.connect(root);
                directAutoRecoverBackoffMs = 15_000L;
                status = activePrivilegeLabel() + " Connected · " + root.status();
                BridgeLog.info("root_bridge_connected " + status);
                runPendingRootDialerRoleRequest(root);
            } catch (Exception error) {
                rootTransport = null;
                coordinator.disconnect();
                root.close();
                status = "Audio Bridge startup failed: " + error.getMessage();
                BridgeLog.error(channel == PrivilegeChannelPreference.Channel.ADB ? "direct_pcm_connect_failed" : "root_bridge_connect_failed", error);
            }
        }
    }

    void setPrivilegeChannel(PrivilegeChannelPreference.Channel value) {
        if (value == null) return;
        if (value == channel) {
            if (value == PrivilegeChannelPreference.Channel.ADB)
                worker.execute(this::handoffToDirectChannel);
            if (value == PrivilegeChannelPreference.Channel.ROOT && rootTransport == null) {
                startRootChannel();
            }
            return;
        }
        channel = value;
        long generation = privilegeGeneration.incrementAndGet();
        bindAttempt.cancel();
        binding = false;
        PrivilegeChannelPreference.set(app, value);
        status = "Is switching the permission channel...";
        BridgeLog.info("privilege_channel=" + value.name().toLowerCase());
        worker.execute(() -> {
            if (generation != privilegeGeneration.get()) return;
            try {
                if (value == PrivilegeChannelPreference.Channel.ADB) {
                    stopRootChannel();
                    disconnectItamas();
                    startDirectChannel();
                } else if (value == PrivilegeChannelPreference.Channel.ITAMAS) {
                    stopRootChannel();
                    if (Shizuku.pingBinder()
                            && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                        bindPrivilegedService();
                    } else {
                        status = "Waiting for iTamas Authorization";
                    }
                } else if (value == PrivilegeChannelPreference.Channel.ROOT) {
                    stopRootChannel();
                    disconnectItamas();
                    startRootChannel();
                } else {
                    stopRootChannel();
                    if (rootTransport == null && !rootStartInFlight.get()) startRootChannel();
                    if (rootTransport == null && !rootStartInFlight.get()
                            && Shizuku.pingBinder()
                            && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                        bindPrivilegedService();
                    }
                }
            } catch (Throwable error) {
                status = "Permission channel switching failed";
                BridgeLog.error("privilege_channel_switch_failed", error);
            }
        });
    }

    void requestRootPermission() {
        if (channel != PrivilegeChannelPreference.Channel.AUTO
                && channel != PrivilegeChannelPreference.Channel.ROOT) {
            setPrivilegeChannel(PrivilegeChannelPreference.Channel.ROOT);
            return;
        }
        startRootChannel();
    }

    private void detachRootChannel() {
        RootBridgeTransport old;
        synchronized (this) {
            old = rootTransport;
            rootTransport = null;
            if (privilegedClient == null) coordinator.disconnect();
        }
        if (old != null) old.detach();
    }

    private void stopRootChannel() {
        RootBridgeTransport old;
        synchronized (this) {
            old = rootTransport;
            rootTransport = null;
            if (privilegedClient == null) coordinator.disconnect();
        }
        if (old != null) {
            if (channel == PrivilegeChannelPreference.Channel.ADB) old.detach();
            else old.close();
        }
    }

    private void disconnectItamas() {
        bindAttempt.cancel();
        // Merely dropping the Binder leaves the daemon's restart loop running.
        // Removal stops that supervisor before Root can own PCM.
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Shizuku.unbindUserService(serviceArgs, connection, true);
                // Remove the old optional manager service before the embedded
                // ADB helper attempts to claim the PCM endpoint.
                Shizuku.unbindUserService(serviceArgs, connection, false);
            }
        } catch (RuntimeException unavailable) {
            // A missing external manager must never prevent the standalone
            // wireless-debugging route from starting.
            BridgeLog.info("external_itamas_handoff_unavailable type="
                    + unavailable.getClass().getSimpleName());
        }
        connection = null;
        privilegedClient = null;
        binding = false;
        if (rootTransport == null) coordinator.disconnect();
    }

    private void onBinderReceived() {
        if (!itamasAllowed()) return;
        try {
            int uid = Shizuku.getUid();
            int version = Shizuku.getVersion();
            status = "iTamas Online · UID " + uid;
            BridgeLog.info("itamas_binder_received uid=" + uid + " version=" + version);
            if (Shizuku.isPreV11() || version < 13) {
                status = "iTamas version is too low and requires v13+";
                return;
            }
            if (!PrivilegedBridgeProtocol.supportsUid(uid)) {
                status = "iTamas permission identity is invalid";
                return;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                bindPrivilegedService();
            } else {
                status = "iTamas Online, Waiting for Authorization";
            }
        } catch (RuntimeException error) {
            status = "iTamas detection failed";
            BridgeLog.error("itamas_binder_check_failed", error);
        }
    }

    private void onBinderDead() {
        bindAttempt.cancel();
        binding = false;
        long generation = privilegeGeneration.get();
        worker.execute(() -> {
            if (generation != privilegeGeneration.get() || channel == PrivilegeChannelPreference.Channel.ADB || channel == PrivilegeChannelPreference.Channel.ROOT || rootTransport != null) return;
            privilegedClient = null;
            coordinator.disconnect();
            status = "iTamas not running";
            BridgeLog.info("itamas_binder_dead");
            finishDialerRoleRequest(false, "iTamas not running");
        });
    }

    void requestPermission() {
        if (channel == PrivilegeChannelPreference.Channel.ADB) { startDirectChannel(); return; }
        bindAttempt.cancel();
        binding = false;
        if (channel == PrivilegeChannelPreference.Channel.ROOT) {
            startRootChannel();
            return;
        }
        if (rootTransport != null) {
            status = activePrivilegeLabel() + " Connected";
            return;
        }
        try {
            if (!Shizuku.pingBinder()) {
                status = "Please start iTamas";
                return;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                bindPrivilegedService();
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                status = "Please allow iTamas in iTamas";
            } else {
                Shizuku.requestPermission(PERMISSION_REQUEST);
                status = "Waiting for iTamas Authorization";
            }
        } catch (RuntimeException error) {
            status = "iTamas Request Failed";
            BridgeLog.error("itamas_permission_request_failed", error);
        }
    }

    void ensureStarted() {
        if (channel == PrivilegeChannelPreference.Channel.ADB) { startDirectChannel(); return; }
        if (channel == PrivilegeChannelPreference.Channel.ROOT) {
            if (rootTransport == null) startRootChannel();
            return;
        }
        if (rootTransport != null) {
            status = activePrivilegeLabel() + " Connected";
            return;
        }
        if (!Shizuku.pingBinder()) {
            status = "iTamas not running";
            return;
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            status = "iTamas Online, Waiting for Authorization";
            return;
        }
        bindPrivilegedService();
    }

    /** Resolve only an exact enabled account through the existing authorized service. */
    String smsPreflight() {
        PrivilegedBridgeClient client = privilegedClient;
        if (client == null) return "unavailable";
        try { return client.smsPreflight(); }
        catch (Exception error) { return "error:" + error.getClass().getSimpleName(); }
    }

    private int resolveSmsSubscription(String key) {
        // Use only the already-authorized selected privilege channel; never launch
        // root or request new privileges as a side effect of reading SIM metadata.
        if (rootTransport != null || channel == PrivilegeChannelPreference.Channel.ROOT) return -1;
        PrivilegedBridgeClient client = privilegedClient;
        if (client == null) return -1;
        try { return client.resolveSmsSubscription(key); }
        catch (android.os.RemoteException | RuntimeException error) { return -1; }
    }

    private static ItamasBridgeManager requireManager(Context context) {
        if (context != null) return get(context);
        ItamasBridgeManager manager = instance;
        if (manager == null) throw new IllegalStateException("Direct ADB bridge unavailable");
        return manager;
    }

    public static void setMobileData(Context context, boolean enabled) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        RootBridgeTransport root = manager.awaitDirectControlBridge();
        if ("ok".equals(root.setMobileData(enabled))) return;
        throw new IllegalStateException("Android mobile data command failed");
    }

    /** Ensure localhost DirectBridgeMain and its PCM listener (port 17580) are alive before a call. */
    public static boolean ensureAudioBridgeReady(Context context) {
        ItamasBridgeManager manager = instance;
        if (manager == null) return false;
        RootBridgeTransport active = manager.rootTransport;
        if (active == null && manager.channel == PrivilegeChannelPreference.Channel.ADB) {
            active = RootBridgeTransport.reconnectExisting(context);
            if (active != null) {
                manager.connectRoot(active);
            }
        }
        if (active != null) {
            try {
                active.startBridge();
                return true;
            } catch (Exception ignored) {
                if (manager.channel == PrivilegeChannelPreference.Channel.ADB) {
                    RootBridgeTransport retry = RootBridgeTransport.reconnectExisting(context);
                    if (retry != null) {
                        manager.detachRootChannel();
                        manager.connectRoot(retry);
                        try { retry.startBridge(); return true; } catch (Exception ignored2) { }
                    }
                }
            }
        }
        if (manager.channel == PrivilegeChannelPreference.Channel.ADB && !manager.directSettingsSuspended) {
            manager.startDirectChannel();
        }
        return false;
    }

    public static boolean isMobileDataEnabled(Context context) {
        try {
            Context appCtx = context != null ? context.getApplicationContext()
                    : (instance != null ? instance.app : null);
            if (appCtx != null) {
                android.telephony.TelephonyManager tm = appCtx.getSystemService(android.telephony.TelephonyManager.class);
                if (tm != null && android.os.Build.VERSION.SDK_INT >= 26) {
                    try {
                        int dataSub = android.telephony.SubscriptionManager.getDefaultDataSubscriptionId();
                        if (android.telephony.SubscriptionManager.isValidSubscriptionId(dataSub)) {
                            return tm.createForSubscriptionId(dataSub).isDataEnabled();
                        }
                        return tm.isDataEnabled();
                    } catch (SecurityException ignored) { }
                }
                return android.provider.Settings.Global.getInt(
                        appCtx.getContentResolver(), "mobile_data", 1) != 0;
            }
            return true;
        } catch (Exception ignored) {
            return true;
        }
    }

    public static void setAirplaneMode(boolean enabled) throws Exception {
        setAirplaneMode(null, enabled);
    }

    public static void setAirplaneMode(Context context, boolean enabled) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        RootBridgeTransport root = manager.awaitDirectControlBridge();
        if ("ok".equals(root.setAirplaneMode(enabled))) return;
        throw new IllegalStateException("Android airplane mode command failed");
    }

    public static String getHotspotConfig(Context context) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        return manager.awaitDirectControlBridge().getHotspotConfig();
    }

    public static String setHotspotConfig(Context context, String configJson) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        return manager.awaitDirectControlBridge().setHotspotConfig(configJson);
    }

    public static String setHotspot(boolean enabled) throws Exception {
        return setHotspot(null, enabled);
    }

    public static String setHotspot(Context context, boolean enabled) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        manager.cachedHotspotKnown = false;
        RootBridgeTransport root = manager.awaitDirectControlBridge();
        BridgeLog.info("network_hotspot_route=" + (manager.channel == PrivilegeChannelPreference.Channel.ROOT ? "root" : "direct_adb"));
        String result;
        try {
            result = root.setHotspot(enabled);
        } catch (RootBridgeTransport.RemoteCommandException commandErr) {
            // DirectBridgeMain (Audio Bridge) is still alive; never tear it down on a command error.
            Thread.sleep(800);
            try {
                if (isHotspotEnabled(context, true) == enabled) {
                    return new org.json.JSONObject().put("enabled", enabled).put("ssid", "").put("password", "").toString();
                }
            } catch (Exception ignored) { }
            throw commandErr;
        } catch (java.io.IOException transportErr) {
            Thread.sleep(800);
            try {
                if (isHotspotEnabled(context, true) == enabled) {
                    return new org.json.JSONObject().put("enabled", enabled).put("ssid", "").put("password", "").toString();
                }
            } catch (Exception ignored) { }
            // Only invalidate if the local DirectBridgeMain socket itself is truly dead.
            boolean alive = false;
            try { root.status(); alive = true; } catch (Exception ignored) { }
            if (!alive) {
                manager.invalidateStaleDirectTransport(root);
                root = manager.awaitDirectControlBridge();
                result = root.setHotspot(enabled);
            } else {
                throw transportErr;
            }
        }
        if (result == null || (!"ok".equals(result) && !result.startsWith("{"))) {
            throw new IllegalStateException("Android hotspot command failed");
        }
        manager.cachedHotspotEnabled = enabled;
        manager.cachedHotspotAt = android.os.SystemClock.elapsedRealtime();
        manager.cachedHotspotKnown = true;
        return result;
    }

    public static boolean isHotspotEnabled() throws Exception {
        return isHotspotEnabled(null, false);
    }

    public static boolean isHotspotEnabled(Context context) throws Exception {
        return isHotspotEnabled(context, false);
    }

    private static boolean isHotspotEnabled(Context context, boolean forceFresh) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        try {
            android.net.wifi.WifiManager wifi = manager.app.getSystemService(android.net.wifi.WifiManager.class);
            if (wifi != null) {
                Object state = wifi.getClass().getMethod("getWifiApState").invoke(wifi);
                if (state instanceof Integer code) {
                    boolean active = code == 13;
                    manager.cachedHotspotEnabled = active;
                    manager.cachedHotspotAt = android.os.SystemClock.elapsedRealtime();
                    manager.cachedHotspotKnown = true;
                    return active;
                }
            }
        } catch (Exception ignored) { }
        long now = android.os.SystemClock.elapsedRealtime();
        if (!forceFresh && manager.cachedHotspotKnown && now - manager.cachedHotspotAt < 4_000L) {
            return manager.cachedHotspotEnabled;
        }
        RootBridgeTransport root = manager.rootTransport;
        if (root != null) {
            String result = root.hotspotStatus();
            if ("true".equals(result) || "false".equals(result)) {
                boolean active = Boolean.parseBoolean(result);
                manager.cachedHotspotEnabled = active;
                manager.cachedHotspotAt = android.os.SystemClock.elapsedRealtime();
                manager.cachedHotspotKnown = true;
                return active;
            }
        }
        if (!forceFresh && manager.cachedHotspotKnown) {
            return manager.cachedHotspotEnabled;
        }
        throw new IllegalStateException("Android hotspot status unavailable");
    }

    public static String changeNetworkMode(int subscription, String mode) throws Exception {
        return changeNetworkMode(null, subscription, mode);
    }

    public static String changeNetworkMode(Context context, int subscription, String mode) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        RootBridgeTransport root = manager.awaitDirectControlBridge();
        BridgeLog.info("network_mode_route=" + (manager.channel == PrivilegeChannelPreference.Channel.ROOT ? "root" : "direct_adb"));
        try {
            return root.setNetworkMode(subscription, mode);
        } catch (RootBridgeTransport.RemoteCommandException commandErr) {
            throw commandErr;
        } catch (java.io.IOException transportClosed) {
            boolean alive = false;
            try { root.status(); alive = true; } catch (Exception ignored) { }
            if (!alive) {
                manager.invalidateStaleDirectTransport(root);
                return manager.awaitDirectControlBridge().setNetworkMode(subscription, mode);
            }
            throw transportClosed;
        }
    }

    public static String changeApn(int subscription, String value) throws Exception {
        return changeApn(null, subscription, value);
    }

    public static String changeApn(Context context, int subscription, String value) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        RootBridgeTransport root = manager.awaitDirectControlBridge();
        BridgeLog.info("network_apn_route=" + (manager.channel == PrivilegeChannelPreference.Channel.ROOT ? "root" : "direct_adb"));
        try {
            return root.apn(subscription, value);
        } catch (RootBridgeTransport.RemoteCommandException commandErr) {
            throw commandErr;
        } catch (java.net.SocketTimeoutException timeout) {
            // Never tear down the live localhost audio bridge on a slow OEM APN query (e.g. screen off).
            throw timeout;
        } catch (java.io.IOException transportClosed) {
            boolean alive = false;
            try { root.status(); alive = true; } catch (Exception ignored) { }
            if (!alive) {
                manager.invalidateStaleDirectTransport(root);
                return manager.awaitDirectControlBridge().apn(subscription, value);
            }
            throw transportClosed;
        }
    }

    public static String changeDataSIM(int subscription) throws Exception {
        return changeDataSIM(null, subscription);
    }

    public static String changeDataSIM(Context context, int subscription) throws Exception {
        ItamasBridgeManager manager = requireManager(context);
        RootBridgeTransport root = manager.awaitDirectControlBridge();
        return root.setDataSIM(subscription);
    }

    private synchronized void invalidateStaleDirectTransport(RootBridgeTransport stale) {
        if (stale != null && rootTransport == stale) {
            rootTransport = null;
            coordinator.disconnect();
            stale.close();
        }
    }

    /**
     * Ensures the Direct ADB shell bridge (DirectBridgeMain, same as the Audio Bridge)
     * is connected without iTamas. If Direct ADB is not paired yet, launches the
     * Wireless Debugging pairing notification automatically.
     */
    private RootBridgeTransport awaitDirectControlBridge() throws Exception {
        if (channel != PrivilegeChannelPreference.Channel.ROOT
                && channel != PrivilegeChannelPreference.Channel.ADB) {
            channel = PrivilegeChannelPreference.Channel.ADB;
            PrivilegeChannelPreference.set(app, PrivilegeChannelPreference.Channel.ADB);
            disconnectItamas();
        }
        RootBridgeTransport ready = rootTransport;
        if (ready != null) {
            try {
                ready.status();
                return ready;
            } catch (Exception dead) {
                invalidateStaleDirectTransport(ready);
            }
        }
        if (channel == PrivilegeChannelPreference.Channel.ROOT) {
            startRootChannel();
            long rootDeadline = android.os.SystemClock.elapsedRealtime() + 10_000;
            while (android.os.SystemClock.elapsedRealtime() < rootDeadline) {
                ready = rootTransport;
                if (ready != null) return ready;
                Thread.sleep(150);
            }
            throw new IllegalStateException("Root bridge unavailable");
        }
        android.content.SharedPreferences pairing = app.getSharedPreferences("direct_adb", 0);
        if (!pairing.getBoolean("paired", false) && pairing.getString("host", "").isEmpty()) {
            triggerDirectAdbPairingSetup();
            throw new IllegalStateException("Direct ADB not paired yet; Wireless debugging pairing notification started on Android (no iTamas needed)");
        }
        directSettingsSuspended = false;
        startDirectChannel();
        long deadline = android.os.SystemClock.elapsedRealtime() + 15_000;
        while (android.os.SystemClock.elapsedRealtime() < deadline) {
            ready = rootTransport;
            if (ready != null) return ready;
            Thread.sleep(150);
        }
        BridgeLog.info("network_direct_adb_timeout status=" + status);
        throw new IllegalStateException("Direct ADB did not connect; turn on Wireless debugging on Android (no iTamas needed)");
    }

    private void triggerDirectAdbPairingSetup() {
        try {
            android.content.SharedPreferences prefs = app.getSharedPreferences("direct_adb", 0);
            if (!prefs.getBoolean("paired", false)) {
                prefs.edit().putBoolean("pairing_in_progress", true).apply();
                app.startForegroundService(new Intent(app, DirectPairingService.class)
                        .setAction(DirectPairingService.BEGIN));
                BridgeLog.info("direct_adb_auto_pairing_prompt_started");
            }
        } catch (Exception error) {
            BridgeLog.info("direct_adb_auto_pairing_prompt_failed reason=" + error.getClass().getSimpleName());
        }
    }

    String recentSms(long afterId, long cutoffMillis, int limit) {
        if (rootTransport != null) return null; // Root inbox bridge is not implemented.
        if (channel == PrivilegeChannelPreference.Channel.ROOT) return null;
        PrivilegedBridgeClient client = privilegedClient;
        if (client == null) return null;
        try {
            return client.recentSms(afterId, cutoffMillis, limit);
        } catch (android.os.RemoteException error) {
            return null;
        }
    }

    String sendSms(String destination, String body, int subscriptionId) {
        RootBridgeTransport root = rootTransport;
        if (root != null) {
            try {
                return root.sendSms(destination, body, subscriptionId);
            } catch (Exception error) {
                return "error:root";
            }
        }
        if (channel == PrivilegeChannelPreference.Channel.ROOT) return "unavailable";
        PrivilegedBridgeClient client = privilegedClient;
        if (client == null) return "unavailable";
        return PrivilegedSmsConfirmation.send(app, destination, body, subscriptionId,
                callbacks -> client.sendSms(destination, body, subscriptionId, callbacks));
    }

    boolean dialerRoleAutomationAuthorized() {
        if (rootTransport != null) return true;
        if (channel == PrivilegeChannelPreference.Channel.ADB || channel == PrivilegeChannelPreference.Channel.ROOT) return false;
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (RuntimeException error) {
            return false;
        }
    }

    boolean dialerRoleAutomationAvailable() {
        if (rootTransport != null) return true;
        if (channel == PrivilegeChannelPreference.Channel.ADB || channel == PrivilegeChannelPreference.Channel.ROOT) return false;
        try { return Shizuku.pingBinder(); }
        catch (RuntimeException error) { return false; }
    }

    StartupSnapshot startupSnapshot() {
        if (rootTransport != null || rootStartInFlight.get()
                || channel == PrivilegeChannelPreference.Channel.ROOT) {
            return new StartupSnapshot(true, true, true);
        }
        boolean installed = false;
        try {
            app.getPackageManager().getPackageInfo(MANAGER_PACKAGE, 0);
            installed = true;
        } catch (PackageManager.NameNotFoundException ignored) {
            // Both APK manifests declare package visibility for the manager.
        } catch (RuntimeException error) {
            BridgeLog.error("itamas_package_check_failed", error);
        }
        boolean running = dialerRoleAutomationAvailable();
        return new StartupSnapshot(installed || running, running,
                running && dialerRoleAutomationAuthorized());
    }

    void ensureDialerRole(boolean requestPermission, DialerRoleCallback callback) {
        synchronized (roleLock) {
            pendingRoleCallback = callback;
        }
        RootBridgeTransport root = rootTransport;
        if (root != null) {
            runPendingRootDialerRoleRequest(root);
            return;
        }
        if (channel == PrivilegeChannelPreference.Channel.ADB || channel == PrivilegeChannelPreference.Channel.ROOT) {
            finishDialerRoleRequest(false, "Permission channel unavailable");
            return;
        }
        try {
            if (!Shizuku.pingBinder()) {
                finishDialerRoleRequest(false, "iTamas not running");
                return;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                PrivilegedBridgeClient client = privilegedClient;
                if (client != null) runPendingDialerRoleRequest(client);
                else bindPrivilegedService();
                return;
            }
            if (!requestPermission) {
                finishDialerRoleRequest(false, "iTamas Not authorized yet");
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                finishDialerRoleRequest(false, "Please allow iTamas in iTamas");
            } else {
                status = "Waiting for iTamas Authorization";
                Shizuku.requestPermission(PERMISSION_REQUEST);
            }
        } catch (RuntimeException error) {
            BridgeLog.error("itamas_dialer_role_prepare_failed", error);
            finishDialerRoleRequest(false, "iTamas Request Failed");
        }
    }

    private void runPendingRootDialerRoleRequest(RootBridgeTransport root) {
        DialerRoleCallback callback;
        synchronized (roleLock) {
            if (pendingRoleCallback == null || roleRequestInFlight) return;
            roleRequestInFlight = true;
            callback = pendingRoleCallback;
        }
        worker.execute(() -> {
            try {
                String result = root.ensureDialerRole();
                BridgeLog.info("root_dialer_role_applied result=" + result);
                finishDialerRoleRequest(callback, true, result);
            } catch (Exception error) {
                BridgeLog.error("root_dialer_role_failed", error);
                finishDialerRoleRequest(callback, false, "Default Phone Roles Not Accepted by System");
            }
        });
    }

    private void runPendingDialerRoleRequest(PrivilegedBridgeClient client) {
        DialerRoleCallback callback;
        synchronized (roleLock) {
            if (pendingRoleCallback == null || roleRequestInFlight) return;
            roleRequestInFlight = true;
            callback = pendingRoleCallback;
        }
        worker.execute(() -> {
            try {
                String result = client.ensureDialerRole();
                BridgeLog.info("itamas_dialer_role_applied result=" + result);
                finishDialerRoleRequest(callback, true, result);
            } catch (Exception error) {
                BridgeLog.error("itamas_dialer_role_failed", error);
                finishDialerRoleRequest(callback, false, "Default Phone Roles Not Accepted by System");
            }
        });
    }

    private void finishDialerRoleRequest(boolean success, String detail) {
        DialerRoleCallback callback;
        synchronized (roleLock) {
            callback = pendingRoleCallback;
        }
        if (callback != null) finishDialerRoleRequest(callback, success, detail);
    }

    private void finishDialerRoleRequest(
            DialerRoleCallback callback, boolean success, String detail) {
        boolean deliver;
        synchronized (roleLock) {
            deliver = pendingRoleCallback == callback;
            if (deliver) pendingRoleCallback = null;
            roleRequestInFlight = false;
        }
        if (deliver) mainHandler.post(() -> callback.onResult(success, detail));
    }

    void refreshCallAudioVolumePolicy() {
        worker.execute(() -> {
            try {
                coordinator.setOutputPolicy(AppConfig.callAudioVolumePolicy(app));
                status = coordinator.connected() ? "Volume strategy applied · " + coordinator.lastResult() : "Volume policy saved, waiting for permission service connection";
                BridgeLog.info("call_audio_volume_policy=" + AppConfig.callAudioVolumePolicy(app));
            } catch (Exception error) {
                status = "Volume policy application failed, please restart permissions service";
                BridgeLog.error("call_audio_volume_policy_failed", error);
            }
        });
    }

    void setLocalOutputMuted(boolean muted) {
        setLocalOutputMuted(muted, PrivilegedBridgeProtocol.TRANSPORT_VOWLAN);
    }

    /** VoBLE and VoWLAN need different stream policies; other callers default to VoWLAN. */
    void setLocalOutputMuted(boolean muted, String transport) {
        muteRetrier.requestWithTransport(muted, transport);
    }

    void setLocalMicMuted(boolean muted) {
        worker.execute(() -> {
            String result = "local_only";
            try {
                RootBridgeTransport root = rootTransport;
                PrivilegedBridgeClient client = privilegedClient;
                if (root != null) {
                    result = root.setLocalMicMuted(muted);
                } else if (client != null) {
                    result = client.setLocalMicMuted(muted);
                }
            } catch (Throwable error) {
                result = "privileged_error:" + error.getClass().getSimpleName();
            }
            try {
                android.media.AudioManager am = app.getSystemService(android.media.AudioManager.class);
                if (am != null) am.setMicrophoneMute(muted);
            } catch (Throwable ignored) { }
            BridgeLog.info("local_mic_privileged_mute target=" + muted + " result=" + result);
        });
    }

    void sleepScreen() {
        worker.execute(() -> {
            String result = "unavailable";
            try {
                RootBridgeTransport root = rootTransport;
                PrivilegedBridgeClient client = privilegedClient;
                if (root != null) {
                    result = root.sleepScreen();
                } else if (client != null) {
                    result = client.sleepScreen();
                }
            } catch (Throwable error) {
                result = "error:" + error.getClass().getSimpleName();
            }
            BridgeLog.info("remote_call_screen_sleep result=" + result);
        });
    }

    // Invalidate queued checks immediately when the remote owner or native call changes.
    synchronized void updateAudioWatchdog(boolean active, String key, String transports) {
        if (audioWatchdogActive == active && audioWatchdogKey.equals(key)) return;
        audioWatchdogActive = active;
        audioWatchdogKey = key;
        long generation = audioWatchdogGeneration.incrementAndGet();
        if (!active) {
            worker.execute(() -> BridgeLog.watchdog("audio_watchdog phase=stop generation=" + generation));
            return;
        }
        worker.execute(() -> {
            if (!watchdogCurrent(generation)) return;
            BridgeLog.watchdog("audio_watchdog phase=start generation=" + generation + " " + transports
                    + " app=" + AppInformation.version(app) + " sdk=" + android.os.Build.VERSION.SDK_INT
                    + " manufacturer=" + android.os.Build.MANUFACTURER + " model=" + android.os.Build.MODEL);
            RemoteAudioWatchdog monitor = new RemoteAudioWatchdog(new RemoteAudioWatchdog.Backend() {
                public AudioWatchdogSnapshot probe() throws Exception { return boundedAudioProbe(); }
                public void repair(int step) throws Exception {
                    if (!watchdogCurrent(generation)) return;
                    if (step >= 2) iTamasInCallService.refreshAudioPolicy();
                    if (step >= 3 && !coordinator.connected()) recoverWatchdogTransport(generation);
                    if (watchdogCurrent(generation)) coordinator.reassertLocalOutputMuted();
                }
                public void reconnect() { recoverWatchdogTransport(generation); }
            }, value -> BridgeLog.watchdog("generation=" + generation + " " + value));
            runAudioWatchdog(monitor, generation);
        });
    }

    private boolean watchdogCurrent(long generation) {
        return audioWatchdogActive && audioWatchdogGeneration.get() == generation;
    }

    private void runAudioWatchdog(RemoteAudioWatchdog monitor, long generation) {
        if (!watchdogCurrent(generation)) return;
        monitor.tick(android.os.SystemClock.elapsedRealtime(),
                () -> watchdogCurrent(generation) && coordinator.desiredMuted());
        if (watchdogCurrent(generation)) mainHandler.postDelayed(() -> {
            if (watchdogCurrent(generation)) worker.execute(() -> runAudioWatchdog(monitor, generation));
        }, 2_000);
    }

    private void recoverWatchdogTransport(long generation) {
        if (!watchdogCurrent(generation)) return;
        if (rootTransport != null) {
            restartRootChannel();
            return;
        }
        // Rebind, never remove the user service or kill a live PCM bridge.
        mainHandler.post(() -> { if (watchdogCurrent(generation)) ensureStarted(); });
    }

    private void restartRootChannel() {
        if (directSettingsSuspended) return;
        if (channel == PrivilegeChannelPreference.Channel.ITAMAS) return;
        RootBridgeTransport old = rootTransport;
        if (old != null) {
            rootTransport = null;
            coordinator.disconnect();
            old.close();
        }
        if (channel == PrivilegeChannelPreference.Channel.ADB) startDirectChannel();
        else startRootChannel();
    }

    private AudioWatchdogSnapshot boundedAudioProbe() throws Exception {
        if (!audioProbeInFlight.compareAndSet(false, true)) throw new java.io.IOException("previous audio probe still busy");
        java.util.concurrent.Future<AudioWatchdogSnapshot> query = audioProbeWorker.submit(() -> {
            try { return coordinator.audioSnapshot(); }
            finally { audioProbeInFlight.set(false); }
        });
        // Binder cannot safely be interrupted. Keep at most one actual probe alive, never queue more.
        try { return query.get(1, java.util.concurrent.TimeUnit.SECONDS); }
        catch (java.util.concurrent.ExecutionException error) {
            if (error.getCause() instanceof Exception cause) throw cause;
            throw error;
        }
    }

    private void bindPrivilegedService() {
        if (!itamasAllowed()) return;
        if (binding || (privilegedClient != null && coordinator.bridgeRunning())) return;
        long attempt = bindAttempt.begin(android.os.SystemClock.elapsedRealtime());
        if (attempt < 0) return;
        long generation = privilegeGeneration.get();
        ServiceConnection pending = newConnection(attempt, generation);
        connection = pending;
        binding = true;
        status = "It's launching iTamas Audio Bridge Service";
        mainHandler.postDelayed(() -> worker.execute(() -> {
            if (connection != pending || generation != privilegeGeneration.get()
                    || !bindAttempt.expire(attempt, android.os.SystemClock.elapsedRealtime())) return;
            binding = false;
            connection = null;
            status = "iTamas Audio Bridge Start timeout, please click Authorize and start retry, or toggle Root";
            BridgeLog.info("itamas_user_service_bind_timeout");
            try {
                Shizuku.unbindUserService(serviceArgs, pending, true);
                Shizuku.unbindUserService(serviceArgs, pending, false);
            } catch (RuntimeException error) { BridgeLog.error("itamas_timeout_detach_failed", error); }
            finishDialerRoleRequest(false, "iTamas Audio Bridge Startup timeout");
        }), 35_000);
        try {
            Shizuku.bindUserService(serviceArgs, pending);
        } catch (RuntimeException error) {
            bindAttempt.cancel();
            binding = false;
            status = "iTamas Audio Bridge Service Startup Failed";
            BridgeLog.error("itamas_user_service_bind_failed", error);
        }
    }

    String status() {
        return status;
    }

    boolean isDirectConnecting() { return directStarting.get(); }
    boolean privilegeConnected() { return coordinator.connected(); }
    String activePrivilegeLabel() { return rootTransport != null ? (channel == PrivilegeChannelPreference.Channel.ADB ? "Direct ADB" : "Root") : privilegedClient != null ? "iTamas" : "Permission channel"; }

    boolean bridgeRunning() {
        return coordinator.bridgeRunning();
    }

    void refreshBridgeStatus() {
        boolean canAutoRecoverDirect = !coordinator.connected()
                && channel == PrivilegeChannelPreference.Channel.ADB
                && !directSettingsSuspended
                && !directStarting.get();
        if ((!coordinator.connected() && !canAutoRecoverDirect)
                || !statusRefreshInFlight.compareAndSet(false, true)) return;
        worker.execute(() -> {
            try {
                if (!coordinator.connected() && channel == PrivilegeChannelPreference.Channel.ADB
                        && !directSettingsSuspended && !directStarting.get()) {
                    RootBridgeTransport reattached = RootBridgeTransport.reconnectExisting(app);
                    if (reattached != null) {
                        connectRoot(reattached);
                    } else {
                        long now = android.os.SystemClock.elapsedRealtime();
                        if (now - lastDirectAutoRecoverAt >= directAutoRecoverBackoffMs) {
                            android.content.SharedPreferences prefs = app.getSharedPreferences("direct_adb", 0);
                            boolean paired = prefs.getBoolean("paired", false) || !prefs.getString("host", "").isEmpty();
                            boolean canReachAdb = isWifiConnected() || prefs.getBoolean("offline_tcpip_5555", true);
                            if (paired && canReachAdb) {
                                lastDirectAutoRecoverAt = now;
                                BridgeLog.info("direct_adb_auto_recover_triggered backoff_ms=" + directAutoRecoverBackoffMs);
                                startDirectChannel();
                            }
                        }
                    }
                }
                if (coordinator.connected()) {
                    long generation = coordinator.connectionGeneration();
                    String report = coordinator.refreshStatus();
                    audioHealthReport.update(report, generation, android.os.SystemClock.elapsedRealtime());
                    status = (rootTransport != null ? (channel == PrivilegeChannelPreference.Channel.ADB ? "Direct ADB" : "Root") : "iTamas") + " It is connected · " + report;
                    // Idle PCM stays at bridge_listening / initialized=false by design.
                    // Log every probe only during a call (where it is diagnostic); when
                    // idle, log state changes and a 30s heartbeat instead of every second.
                    boolean inCall = !CallRepository.callIDs().isEmpty();
                    long now = android.os.SystemClock.elapsedRealtime();
                    String stableReport = report.replaceAll(" pcm_(session_age|stats_age|down_idle|up_idle)_ms=-?[0-9]+", "");
                    boolean changed = !stableReport.equals(lastPCMHealthReport);
                    boolean heartbeat = now - lastPCMHealthLogAt >= 30_000;
                    if (inCall || changed || heartbeat) {
                        lastPCMHealthReport = stableReport;
                        lastPCMHealthLogAt = now;
                        BridgeLog.watchdog("pcm_health in_call=" + inCall + " " + report);
                    }
                }
            } catch (Exception error) {
                audioHealthReport.clear();
                status = (rootTransport != null ? (channel == PrivilegeChannelPreference.Channel.ADB ? "Direct ADB" : "Root") : "iTamas") + " Audio Bridge Status Check Failed";
                BridgeLog.error("pcm_status_refresh_failed", error);
                if (channel == PrivilegeChannelPreference.Channel.ADB) {
                    RootBridgeTransport current = rootTransport;
                    boolean localAlive = false;
                    if (current != null) {
                        try { current.status(); localAlive = true; } catch (Exception ignored) { }
                    }
                    if (!localAlive) {
                        RootBridgeTransport reattached = RootBridgeTransport.reconnectExisting(app);
                        if (reattached != null) {
                            detachRootChannel();
                            connectRoot(reattached);
                            localAlive = true;
                        }
                    }
                    if (!localAlive) {
                        detachRootChannel();
                        if (!directSettingsSuspended) {
                            lastDirectAutoRecoverAt = android.os.SystemClock.elapsedRealtime();
                            status = "Direct audio bridge disconnected. Reconnecting automatically…";
                            BridgeLog.info("direct_adb_dead_auto_restarting");
                            startDirectChannel();
                        } else {
                            status = "Direct connection unavailable. Open direct setup and check Wireless debugging.";
                        }
                    }
                }
            } finally {
                statusRefreshInFlight.set(false);
            }
        });
    }

    String freshAudioHealthReport() {
        if (!coordinator.connected() && bindAttempt.timedOut()) {
            String version = "";
            try { version = app.getPackageManager().getPackageInfo(MANAGER_PACKAGE, 0).versionName; }
            catch (PackageManager.NameNotFoundException | RuntimeException ignored) {}
            return "privileged_startup=timeout itamas_mtk_startup_risk="
                + AgentAudioCompatibility.knownItamasMtkStartupRisk(android.os.Build.HARDWARE, version);
        }
        return audioHealthReport.current(coordinator.connectionGeneration(), android.os.SystemClock.elapsedRealtime());
    }

    void openItamas() {
        Intent launch = app.getPackageManager().getLaunchIntentForPackage(MANAGER_PACKAGE);
        if (launch == null) {
            status = "Not installed iTamas";
            return;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { app.startActivity(launch); }
        catch (RuntimeException error) {
            status = "Unable to open iTamas";
            BridgeLog.error("itamas_open_failed", error);
        }
    }
}
