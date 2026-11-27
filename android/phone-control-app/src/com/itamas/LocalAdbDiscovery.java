package com.itamas;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Bounded mDNS discovery, restricted to addresses owned by this Android phone. */
final class LocalAdbDiscovery {
    record Endpoint(String host, int port) {}
    static Endpoint find(Context context, boolean pairing, long timeoutMillis) throws Exception {
        if (Looper.myLooper() == Looper.getMainLooper()) throw new IllegalStateException("Discovery requires worker");
        NsdManager nsd = context.getSystemService(NsdManager.class);
        if (nsd == null) throw new java.io.IOException("NSD unavailable");
        Handler main = new Handler(Looper.getMainLooper());
        CountDownLatch found = new CountDownLatch(1);
        AtomicReference<Endpoint> result = new AtomicReference<>();
        AtomicReference<String> failure = new AtomicReference<>();
        class Scan implements NsdManager.DiscoveryListener {
            boolean closed, started, resolving;
            final ArrayDeque<NsdServiceInfo> queue = new ArrayDeque<>();
            final HashSet<String> names = new HashSet<>();
            void next() {
                if (closed || resolving || queue.isEmpty()) return;
                NsdServiceInfo item = queue.remove(); resolving = true;
                try { nsd.resolveService(item, new NsdManager.ResolveListener() {
                    public void onResolveFailed(NsdServiceInfo info, int error) {
                        main.post(() -> { resolving = false; names.remove(item.getServiceName()); next(); });
                    }
                    public void onServiceResolved(NsdServiceInfo info) {
                        main.post(() -> {
                            resolving = false;
                            if (closed) return;
                            try {
                                InetAddress host = info.getHost();
                                if (host != null && info.getPort() > 0 && info.getPort() <= 65535
                                        && (host.isLoopbackAddress() || NetworkInterface.getByInetAddress(host) != null)) {
                                    result.compareAndSet(null, new Endpoint(host.getHostAddress(), info.getPort()));
                                    found.countDown();
                                }
                            } catch (Exception ignored) {}
                            next();
                        });
                    }
                }); } catch (RuntimeException error) { resolving = false; next(); }
            }
            public void onDiscoveryStarted(String type) { main.post(() -> { started = true; if (closed) stop(); }); }
            public void onServiceFound(NsdServiceInfo info) { main.post(() -> {
                if (!closed && names.add(info.getServiceName())) { queue.add(info); next(); }
            }); }
            public void onServiceLost(NsdServiceInfo info) { main.post(() -> {
                names.remove(info.getServiceName()); queue.removeIf(i -> i.getServiceName().equals(info.getServiceName()));
            }); }
            public void onDiscoveryStopped(String type) { main.post(() -> started = false); }
            public void onStartDiscoveryFailed(String type, int error) {
                failure.set("discovery_error_" + error); found.countDown();
                main.post(this::stop);
            }
            public void onStopDiscoveryFailed(String type, int error) {}
            void stop() { closed = true; queue.clear(); if (started) {
                started = false; try { nsd.stopServiceDiscovery(this); } catch (RuntimeException ignored) {}
            } }
        }
        Scan scan = new Scan();
        main.post(() -> { try {
            nsd.discoverServices(pairing ? "_adb-tls-pairing._tcp." : "_adb-tls-connect._tcp.",
                    NsdManager.PROTOCOL_DNS_SD, scan);
        } catch (RuntimeException error) { failure.set("discovery_unavailable"); found.countDown(); } });
        try {
            found.await(timeoutMillis, TimeUnit.MILLISECONDS);
            if (result.get() == null) throw new java.io.IOException(failure.get() != null ? failure.get()
                    : pairing ? "pairing_service_not_found" : "connection_service_not_found");
            return result.get();
        } finally { main.post(scan::stop); }
    }
}
