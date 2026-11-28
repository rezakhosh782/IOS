package com.itamas;

import android.os.Looper;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** ADB shell entry point. The private token is supplied over encrypted ADB stdin, never argv. */
public final class DirectBridgeMain {
    public static void main(String[] args) {
        ShizukuBridgeUserService service = null;
        try {
            if (android.os.Process.myUid() != 2000) throw new SecurityException("Shell identity required");
            if (args.length != 3) throw new IllegalArgumentException("package port owner required");
            int ownerPid = Integer.parseInt(args[2]);
            if (ownerPid < 0) throw new SecurityException("Invalid owner");
            File ownerProc = ownerPid > 0 ? new File("/proc/" + ownerPid) : null;
            String ownerStart = ownerPid > 0 ? readProcessStart(ownerPid) : "";
            if (Looper.myLooper() == null) Looper.prepareMainLooper();
            BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            String token = input.readLine();
            if (token == null || !token.matches("[0-9a-f]{48}")) throw new SecurityException("Invalid token");
            retirePreviousDirectOwner(args[0]);
            try {
                new ProcessBuilder("cmd", "appops", "set", args[0], "ACCESS_RESTRICTED_SETTINGS", "allow")
                        .redirectErrorStream(true).start().waitFor();
            } catch (Throwable ignored) { }
            System.setProperty("itamas.direct.audio", "true");
            service = new ShizukuBridgeUserService(RootBridgeMain.appContext(args[0]));
            ShizukuBridgeUserService active = service;
            Thread serverThread = new Thread(() -> {
            try (ServerSocket server = new ServerSocket(Integer.parseInt(args[1]), 8, InetAddress.getByAddress(new byte[]{127, 0, 0, 1}))) {
                if (ownerProc != null) {
                    Thread lifetime = new Thread(() -> {
                        // ADB closes when Wi-Fi is disabled; the authenticated localhost
                        // bridge must continue serving the same app process offline.
                        while (!server.isClosed()) {
                            if (!ownerProc.exists()) break;
                            if (!ownerStart.isEmpty()) {
                                String current = readProcessStart(ownerPid);
                                if (!current.isEmpty() && !ownerStart.equals(current)) break;
                            }
                            try { Thread.sleep(1000); }
                            catch (InterruptedException interrupted) {
                                Thread.currentThread().interrupt(); break;
                            }
                        }
                        try { server.close(); } catch (Exception ignored) {}
                        active.shutdown();
                        System.exit(0);
                    }, "itamas-direct-owner");
                    lifetime.setDaemon(true);
                    lifetime.start();
                }
                java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newCachedThreadPool();
                try {
                    while (!server.isClosed()) {
                        final Socket client;
                        try {
                            client = server.accept();
                        } catch (Exception acceptErr) {
                            if (server.isClosed()) break;
                            continue;
                        }
                        pool.execute(() -> {
                            try (Socket s = client) {
                                s.setSoTimeout(25_000);
                                if (!RootBridgeMain.handle(s, active, token)) {
                                    try { server.close(); } catch (Exception ignored) {}
                                }
                            } catch (Exception ignored) { /* isolated, authenticated request */ }
                        });
                    }
                } finally {
                    pool.shutdownNow();
                }
            }
            catch (Throwable error) { System.err.println("direct_server_failed " + BridgeFailure.describe(error)); }
            finally { active.shutdown(); System.exit(0); }
            }, "itamas-direct-server");
            serverThread.start();
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Looper.loop();
                } catch (Throwable loopError) {
                    System.err.println("direct_looper_recovered " + BridgeFailure.describe(loopError));
                }
            }
        } catch (Throwable error) {
            System.err.println("Direct service failed: " + BridgeFailure.describe(error));
        } finally {
            if (service != null) service.shutdown();
        }
        System.exit(0);
    }

    /** Shell may be unable to read an app's /proc stat on some Android builds. */
    private static String readProcessStart(int pid) {
        try {
            return RootHelperIdentity.startTime(new String(
                    Files.readAllBytes(new File("/proc/" + pid + "/stat").toPath()), StandardCharsets.UTF_8));
        } catch (Exception ignored) { return ""; }
    }

    /** Recover only orphaned iTamas DirectBridgeMain shell processes before claiming PCM. */
    private static void retirePreviousDirectOwner(String packageName) throws Exception {
        int self = android.os.Process.myPid();
        File[] entries = new File("/proc").listFiles();
        if (entries == null) return;
        java.util.ArrayList<Integer> stale = new java.util.ArrayList<>();
        for (File entry : entries) {
            int pid;
            try { pid = Integer.parseInt(entry.getName()); }
            catch (NumberFormatException ignored) { continue; }
            if (pid == self) continue;
            try {
                String status = new String(Files.readAllBytes(new File(entry, "status").toPath()),
                        StandardCharsets.UTF_8);
                if (!status.matches("(?s).*\\nUid:\\s+2000\\s+.*")) continue;
                String command = new String(Files.readAllBytes(new File(entry, "cmdline").toPath()),
                        StandardCharsets.UTF_8);
                String[] parts = command.split("\\0", -1);
                for (int i = 0; i + 1 < parts.length; i++) {
                    if ("com.itamas.DirectBridgeMain".equals(parts[i])
                            && packageName.equals(parts[i + 1])) {
                        stale.add(pid);
                        break;
                    }
                }
            } catch (Exception ignored) { /* /proc hides processes outside shell visibility */ }
        }
        for (int pid : stale) {
            System.err.println("direct_stale_owner_retired pid=" + pid);
            android.os.Process.killProcess(pid);
        }
        long deadline = System.nanoTime() + 2_000_000_000L;
        while (!stale.isEmpty() && System.nanoTime() < deadline) {
            stale.removeIf(pid -> !new File("/proc/" + pid).exists());
            if (!stale.isEmpty()) Thread.sleep(40);
        }
        if (!stale.isEmpty()) throw new java.io.IOException("stale_direct_owner_did_not_exit");
    }
}
