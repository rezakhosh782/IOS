package com.itamas;

public final class BridgeConnectionPreferenceTests {
    private static void check(boolean actual, boolean expected) {
        if (actual != expected) throw new AssertionError("transport migration: " + actual);
    }

    public static void main(String[] args) {
        check(BridgeTransportPolicy.migrateAllowed(true, true), true);
        check(BridgeTransportPolicy.migrateAllowed(false, true), true);
        check(BridgeTransportPolicy.migrateAllowed(true, false), true);
        check(BridgeTransportPolicy.migrateAllowed(false, false), false);
        System.out.println("BridgeConnectionPreferenceTests passed");
    }
}
