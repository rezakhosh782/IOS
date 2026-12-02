package com.itamas;

import android.app.Activity;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.util.function.BooleanSupplier;

/** Local version display helper; updates are installed manually by the user. */
final class AppUpdatePresenter {
    static boolean configured() { return false; }

    private final WeakReference<Activity> owner;

    AppUpdatePresenter(Activity activity, BooleanSupplier idle) {
        owner = new WeakReference<>(activity);
    }

    String status() { return "Manual updates"; }

    boolean showStartupNotes(Runnable after) { return false; }

    void foreground() {}

    void check(boolean manual) {
        Activity activity = liveOwner();
        if (activity == null || !manual) return;
        Toast.makeText(activity, AppLocalization.isPersian()
                ? "شما از آخرین نسخه نصب‌شده استفاده می‌کنید"
                : "You are on the installed version", Toast.LENGTH_SHORT).show();
    }

    void pause() {}

    void destroy() {}

    private Activity liveOwner() {
        Activity activity = owner.get();
        return activity == null || activity.isFinishing() || activity.isDestroyed() ? null : activity;
    }
}
