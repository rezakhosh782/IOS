package com.airsim.bridge;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;

/** Exercise partial allocation failures and capability rejection at the platform boundary. */
public final class PstnAudioEndpointsTests {
    public static final class Service {
        boolean supported = true, failTrack;
        int mode = 2, recordCalls, trackCalls;
        public int getMode() { return mode; }
        public boolean isPstnCallAudioInterceptable() { return supported; }
        public AudioRecord getCallDownlinkExtractionAudioRecord(AudioFormat format) {
            recordCalls++;
            return new AudioRecord(3, 8000, 16, 2, 3200);
        }
        public AudioTrack getCallUplinkInjectionAudioTrack(AudioFormat format) {
            trackCalls++;
            if (failTrack) throw new SecurityException("platform denied injection");
            return new AudioTrack.Builder().build();
        }
    }

    public static void main(String[] args) throws Exception {
        Service service = new Service();
        service.supported = false;
        expect(UnsupportedOperationException.class, () -> PstnAudioEndpoints.open(service));
        check(service.recordCalls == 0, "unsupported device allocated capture");
        service.supported = true;
        service.mode = 3;
        expect(IllegalStateException.class, () -> PstnAudioEndpoints.open(service));
        check(service.recordCalls == 0, "VoIP mode allocated PSTN capture");
        service.mode = 2;
        service.failTrack = true;
        expect(SecurityException.class, () -> PstnAudioEndpoints.open(service));
        check(AudioRecord.live == 0 && AudioTrack.live == 0, "failed uplink leaked downlink");
        service.failTrack = false;
        PstnAudioEndpoints endpoints = PstnAudioEndpoints.open(service);
        check(AudioRecord.live == 1 && AudioTrack.live == 1, "missing paired endpoints");
        endpoints.record.startRecording(); endpoints.track.play();
        endpoints.close(); endpoints.close();
        check(AudioRecord.live == 0 && AudioTrack.live == 0, "close leaked or double-released endpoints");
        check(AudioRecord.released == 2 && AudioTrack.released == 1, "unexpected release count");
        System.out.println("PstnAudioEndpointsTests: PASS (capability, call mode, partial failure, idempotent cleanup)");
    }

    interface Operation { void run() throws Exception; }
    static void expect(Class<? extends Exception> type, Operation operation) throws Exception {
        try { operation.run(); }
        catch (Exception error) { if (type.isInstance(error)) return; throw error; }
        throw new AssertionError("Expected " + type.getSimpleName());
    }
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
