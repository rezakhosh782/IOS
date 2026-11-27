package com.itamas;

public final class RuntimeMode {
    public static boolean isStandalone(android.content.Context context) { return true; }
    public static String agentLabel(android.content.Context context) { return "Standalone fixture"; }
}
