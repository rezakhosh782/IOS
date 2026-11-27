package com.itamas;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.os.Environment;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

/** Activity-owned dialogs, process-wide single-flight networking on a worker thread. */
final class AppUpdatePresenter {
    // Set this to the official GitHub repository (owner/repository) once supplied.
    private static final String GITHUB_REPOSITORY = "";
    static boolean configured() { return GITHUB_REPOSITORY.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"); }
    private static volatile String pendingDownloadUrl;
    private static final AppUpdateSession SESSION = new AppUpdateSession();
    private static WeakReference<AppUpdatePresenter> foregroundOwner = new WeakReference<>(null);
    private static final java.util.concurrent.ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final String NOTES_SEEN = "notes_seen", ATTEMPT = "attempt", NOTIFIED = "notified";
    private final WeakReference<Activity> owner;
    private final SharedPreferences preferences;
    private final BooleanSupplier idle;
    private final String version;
    private final long build;
    private final boolean standalone;
    private AlertDialog dialog;

    AppUpdatePresenter(Activity activity, BooleanSupplier idle) {
        owner = new WeakReference<>(activity);
        preferences = activity.getSharedPreferences("airsim-app-updates", Activity.MODE_PRIVATE);
        this.idle = idle;
        String name = ""; long code = 0;
        try {
            var info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            name = info.versionName == null ? "" : info.versionName; code = info.getLongVersionCode();
        } catch (Exception ignored) { /* Unknown versions must not offer upgrades. */ }
        version = name; build = code; standalone = RuntimeMode.isStandalone(activity);
    }

    String status() { return SESSION.status(); }

    boolean showStartupNotes(Runnable after) {
        return false;
    }

    void showNotes(Runnable after) {
        Activity activity = liveOwner();
        if (activity == null || dialog != null) return;
        String notes = AppLocalization.t("• Optimisation VoBLE Call recovery and carrier on-off audio transmission; new version required iPhone, Do not time or turn on the microphone before switching on.\n\n")
                + AppLocalization.t("• Fix Bluetooth power display, some Android SMS SIM Mapping and Shizuku Send a receipt back; results not automatically reissued without confirmation.\n\n")
                + AppLocalization.t("• After the system confirms that the SMS is sent successfully,iPhone Keep a record of sending messages; sending success is not equal to the other party has received.\n\n")
                + AppLocalization.t("• Cloud model complement SIM Select, need to be compatible Relay; Watch Calls are synced with SMS by device identity.\n\n")
                + AppLocalization.t("• Keep cloud audio buffering, SMS encryption and manual feedback; APK Not updating U30Air Firmware or standalone AVF Linux Agent.");
        AlertDialog next = new AlertDialog.Builder(activity).setTitle(AppLocalization.t("Current version update · ") + version + "（" + build + "）")
                .setMessage(notes).setPositiveButton(AppLocalization.t("Got It"), (ignored, which) -> {
                    preferences.edit().putString(NOTES_SEEN, version + "#" + build).apply();
                }).create();
        next.setCancelable(false);
        next.setOnDismissListener(ignored -> { dialog = null; if (liveOwner() != null) after.run(); });
        dialog = next; next.show();
    }

    void foreground() {
        foregroundOwner = new WeakReference<>(this);
        presentPending();
        check(false);
    }

    void check(boolean manual) {
        Activity activity = liveOwner();
        if (activity == null) return;
        if (!configured()) {
            if (manual) Toast.makeText(activity, AppLocalization.isPersian()
                    ? "منبع انتشار هنوز تنظیم نشده است" : "Update source is not configured yet", Toast.LENGTH_SHORT).show();
            return;
        }
        long now = System.currentTimeMillis();
        if (!SESSION.begin(preferences.getLong(ATTEMPT, 0), now, manual)) return;
        preferences.edit().putLong(ATTEMPT, now).apply();
        WORKER.execute(() -> {
            AppUpdatePolicy.Candidate candidate = null;
            String assetUrl = null;
            String message;
            try {
                URL endpoint = new URL("https://api.github.com/repos/" + GITHUB_REPOSITORY + "/releases/latest");
                HttpURLConnection connection = (HttpURLConnection) endpoint.openConnection();
                connection.setConnectTimeout(8000); connection.setReadTimeout(8000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "iTamas-Android");
                try {
                    if (connection.getResponseCode() != 200) throw new java.io.IOException("release_status");
                    try (InputStream input = connection.getInputStream(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                        byte[] buffer = new byte[4096]; int length;
                        while ((length = input.read(buffer)) != -1) {
                            if (bytes.size() + length > 512_000) throw new java.io.IOException("release_too_large");
                            bytes.write(buffer, 0, length);
                        }
                        JSONObject release = new JSONObject(bytes.toString("UTF-8"));
                        if (!release.optBoolean("draft") && !release.optBoolean("prerelease")) {
                            String tag = release.optString("tag_name", "");
                            JSONArray assets = release.optJSONArray("assets");
                            java.util.List<AppUpdatePolicy.Asset> found = new java.util.ArrayList<>();
                            if (assets != null) for (int i = 0; i < assets.length(); i++) {
                                JSONObject asset = assets.optJSONObject(i);
                                if (asset != null) found.add(new AppUpdatePolicy.Asset(asset.optString("name"), asset.optString("browser_download_url")));
                            }
                            candidate = AppUpdatePolicy.select(java.util.Collections.singletonList(
                                    new AppUpdatePolicy.Release(tag, false, false, found, release.optString("body"))), version, build, standalone, GITHUB_REPOSITORY);
                            if (candidate != null) for (AppUpdatePolicy.Asset asset : found) {
                                if (asset.name().contains("-" + candidate.version()) && asset.name().endsWith(".apk")
                                        && asset.name().contains(standalone ? "-Standalone-" : "-AVF-")) {
                                    assetUrl = asset.url(); break;
                                }
                            }
                        }
                    }
                } finally { connection.disconnect(); }
                message = candidate == null ? "Current version is up to date" : "Update available: " + candidate.version();
            } catch (Exception error) {
                message = "Update check failed";
                BridgeLog.info("app_update_check_failed type=" + error.getClass().getSimpleName());
            }
            AppUpdatePolicy.Candidate resultCandidate = candidate;
            String download = assetUrl;
            pendingDownloadUrl = download;
            SESSION.finish(new AppUpdateSession.Result(resultCandidate, message, manual));
            Activity current = liveOwner();
            if (current != null) current.runOnUiThread(() -> presentPending(download));
        });
    }

    private void presentPending() { presentPending(null); }

    private void presentPending(String currentDownload) {
        Activity activity = liveOwner();
        if (activity == null || !idle.getAsBoolean() || dialog != null) return;
        AppUpdateSession.Result result = SESSION.pending(preferences.getString(NOTIFIED, ""));
        if (result == null) return;
        SESSION.consumed(result);
        if (result.candidate() == null) {
            if (result.manual()) Toast.makeText(activity, AppLocalization.isPersian()
                    ? ("Current version is up to date".equals(result.message()) ? "نسخه برنامه به‌روز است" : "بررسی به‌روزرسانی ناموفق بود")
                    : result.message(), Toast.LENGTH_LONG).show();
            return;
        }
        AppUpdatePolicy.Candidate candidate = result.candidate();
        preferences.edit().putString(NOTIFIED, candidate.identity()).apply();
        String download = currentDownload == null ? pendingDownloadUrl : currentDownload;
        AlertDialog next = new AlertDialog.Builder(activity)
                .setTitle(AppLocalization.isPersian() ? "به‌روزرسانی iTamas" : "iTamas update")
                .setMessage((AppLocalization.isPersian() ? "نسخه جدید: " : "New version: ") + candidate.version()
                        + (candidate.notes().isEmpty() ? "" : "\n\n" + candidate.notes()))
                .setPositiveButton(AppLocalization.isPersian() ? "دانلود به‌روزرسانی" : "Download update", (d, which) -> {
                    if (download != null && download.startsWith("https://github.com/" + GITHUB_REPOSITORY + "/releases/download/")) {
                        try {
                            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(download));
                            request.setTitle("iTamas " + candidate.version());
                            request.setMimeType("application/vnd.android.package-archive");
                            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                            request.setDestinationInExternalFilesDir(activity, Environment.DIRECTORY_DOWNLOADS, "iTamas-update.apk");
                            ((DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(request);
                            Toast.makeText(activity, AppLocalization.isPersian() ? "دانلود آغاز شد؛ پس از پایان از اعلان دانلود نصب کنید" : "Download started; open its notification to install", Toast.LENGTH_LONG).show();
                        } catch (RuntimeException error) { BridgeLog.info("app_update_download_failed"); }
                    } else Toast.makeText(activity, AppLocalization.isPersian() ? "لینک دانلود معتبر نیست؛ دوباره بررسی کنید" : "Download link unavailable; check again", Toast.LENGTH_LONG).show();
                }).setNegativeButton(AppLocalization.t("Cancel"), null).create();
        dialog = next;
        next.setOnDismissListener(ignored -> dialog = null);
        next.show();
    }

    void pause() {
        if (foregroundOwner.get() == this) foregroundOwner.clear();
        if (dialog != null) dialog.dismiss();
    }

    void destroy() {
        if (foregroundOwner.get() == this) foregroundOwner.clear();
        owner.clear();
        if (dialog != null) { dialog.setOnDismissListener(null); dialog.dismiss(); dialog = null; }
    }

    private Activity liveOwner() {
        Activity activity = owner.get();
        return activity == null || activity.isFinishing() || activity.isDestroyed() ? null : activity;
    }
}
