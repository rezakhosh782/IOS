package com.itamas;

import android.content.Context;
import android.os.Build;

/** User-selected privileged transport. ADB runs the bundled shell bridge without Shizuku Manager. */
final class PrivilegeChannelPreference {
    enum Channel { ADB, AUTO, SHIZUKU, ROOT }

    private static final String FILE = "privilege_channel";
    private static final String KEY = "channel";

    private PrivilegeChannelPreference() {}

    static Channel get(Context context) {
        String value = context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getString(KEY, Channel.ADB.name());
        try {
            Channel selected = Channel.valueOf(value == null ? Channel.ADB.name() : value);
            // Older installations could retain an external-manager mode. On
            // Android 11+ the bundled ADB shell bridge is the primary route.
            if (Build.VERSION.SDK_INT >= 30
                    && (selected == Channel.SHIZUKU || selected == Channel.AUTO)) {
                set(context, Channel.ADB);
                return Channel.ADB;
            }
            return selected;
        } catch (IllegalArgumentException ignored) {
            return Channel.ADB;
        }
    }

    static void set(Context context, Channel channel) {
        context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putString(KEY, (channel == null ? Channel.ADB : channel).name()).apply();
    }

    static String label(Channel channel) {
        if (channel == Channel.ADB) return "Direct connection";
        if (channel == Channel.SHIZUKU) return "Shizuku only";
        if (channel == Channel.ROOT) return "Root only (KernelSU)";
        return "Automatic (Root takes priority, fails back to Shizuku)";
    }
}
