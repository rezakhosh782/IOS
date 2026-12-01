package com.itamas;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class PairingServer implements Closeable {
    public interface Listener {
        void onStarted(String code, String address, long expiresAtMillis);
        void onSucceeded(String agentResponse);
        void onFailed(String message);
    }

    private static final int MAX_HEADERS = 8_192;
    private static final int MAX_BODY = 32_768;
    private final Context context;
    private final Listener listener;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private volatile ServerSocket socket;
    private volatile PairingSession session;
    private volatile NsdManager.RegistrationListener registration;

    public PairingServer(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    public void start() {
        executor.execute(() -> {
            try {
                PairingSession created = PairingSession.create(System.currentTimeMillis());
                ServerSocket server = bindPreferred(context);
                server.setReuseAddress(true);
                socket = server;
                session = created;
                try { advertise(server.getLocalPort(), created); }
                catch (RuntimeException error) { BridgeLog.error("pairing_advertisement_failed_manual_available", error); }
                String address = manualAddresses(server.getLocalPort());
                listener.onStarted(created.code(), address, created.expiresAtMillis());
                timer.schedule(() -> {
                    listener.onFailed("The pairing window has expired");
                    closeQuietly();
                }, PairingSession.LIFETIME_MILLIS, TimeUnit.MILLISECONDS);
                while (!server.isClosed() && System.currentTimeMillis() <= created.expiresAtMillis()) {
                    try (Socket peer = server.accept()) {
                        if (handle(peer, created)) break;
                    } catch (Exception error) {
                        if (server.isClosed()) break;
                        BridgeLog.info("pairing_peer_failed reason=" + error.getClass().getSimpleName());
                    }
                }
            } catch (Exception error) {
                if (socket != null && !socket.isClosed()) {
                    BridgeLog.info("pairing_server_failed reason=" + safeMessage(error));
                    listener.onFailed(safeMessage(error));
                }
            } finally {
                closeQuietly();
            }
        });
    }

    private boolean handle(Socket peer, PairingSession created) throws Exception {
        peer.setSoTimeout(8_000);
        InetAddress remote = peer.getInetAddress();
        NetworkInterface localNetwork = NetworkInterface.getByInetAddress(peer.getLocalAddress());
        if (!VoWLANNetworkPolicy.permitsPairingPeer(remote, peer.getLocalAddress(),
                localNetwork == null ? null : localNetwork.getName())) {
            BridgeLog.info("pairing_claim_rejected reason=non_private_peer"
                    + " remote_family=" + (remote instanceof java.net.Inet6Address ? "ipv6" : "ipv4")
                    + " remote_link_local=" + remote.isLinkLocalAddress()
                    + " local_link_local=" + peer.getLocalAddress().isLinkLocalAddress()
                    + " interface=" + (localNetwork == null ? "unknown" : localNetwork.getName()));
            respond(peer, 403, "{\"error\":\"private_network_required\"}");
            return false;
        }
        BufferedInputStream input = new BufferedInputStream(peer.getInputStream());
        byte[] headers = readHeaders(input);
        String headerText = new String(headers, StandardCharsets.US_ASCII);
        String[] lines = headerText.split("\\r\\n");
        if (System.currentTimeMillis() > created.expiresAtMillis()) {
            respond(peer, 410, "{\"error\":\"pairing_expired\"}");
            return true;
        }
        if (lines.length > 0 && "GET /pair/v1/info HTTP/1.1".equals(lines[0])) {
            // Same public, short-lived material as Bonjour TXT. Never reveal code or credentials.
            JSONObject info = new JSONObject().put("product", "airsim-pair").put("version", 1)
                    .put("session_id", created.id()).put("server_public_key", PairingCrypto.base64URL(created.publicKey()))
                    .put("expires_at", created.expiresAtMillis())
                    .put("server_time", System.currentTimeMillis());
            // Only the Standalone Agent keeps an E2E SMS key; the AVF Linux Agent cannot (issue #24).
            if (RuntimeMode.isStandalone(context)) info.put("capabilities", E2EPairingKey.capabilities());
            respond(peer, 200, info.toString());
            return false;
        }
        if (lines.length == 0 || !"POST /pair/v1/claim HTTP/1.1".equals(lines[0])) {
            BridgeLog.info("pairing_claim_rejected reason=route");
            respond(peer, 404, "{\"error\":\"not_found\"}");
            return false;
        }
        int length = contentLength(lines);
        byte[] body = readExactly(input, length);
        JSONObject claim = new JSONObject(new String(body, StandardCharsets.UTF_8));
        if (claim.optInt("version") != 1 || !created.id().equals(claim.optString("session_id"))) {
            BridgeLog.info("pairing_claim_rejected reason=session");
            respond(peer, 400, "{\"error\":\"invalid_session\"}");
            return false;
        }
        byte[] plaintext;
        try {
            plaintext = created.claim(
                    PairingCrypto.decodeBase64URL(claim.getString("client_public_key")),
                    PairingCrypto.decodeBase64URL(claim.getString("sealed_registration")),
                    System.currentTimeMillis());
        } catch (GeneralSecurityException | IllegalArgumentException error) {
            BridgeLog.info("pairing_claim_rejected reason=authentication type="
                    + error.getClass().getSimpleName() + " expired="
                    + (System.currentTimeMillis() > created.expiresAtMillis()));
            respond(peer, 401, "{\"error\":\"pairing_auth_failed\"}");
            return false;
        }
        try {
            String registrationJSON = new String(plaintext, StandardCharsets.UTF_8);
            JSONObject registration = new JSONObject(registrationJSON);
            String vowlanSecret = registration.optString("vowlan_secret", "");
            if (vowlanSecret.isEmpty()) throw new GeneralSecurityException("VoWLAN secret missing");
            // Removed in every mode before registerPairing: neither store nor the Relay may see it.
            byte[] e2eKey = E2EPairingKey.take(registration, RuntimeMode.isStandalone(context));
            registration.put("android_agent_id", AndroidAgentIdentity.agentID(context));
            registration.put("android_device_name", AndroidAgentIdentity.deviceName(context));
            registration.put("android_manufacturer", android.os.Build.MANUFACTURER);
            registration.put("android_model", android.os.Build.MODEL);
            registration.put("android_phone_number", AndroidAgentIdentity.phoneNumber(context));
            registration.put("android_agent_kind", RuntimeMode.isStandalone(context) ? "standalone" : "avf");
            // VoWLAN HMAC keys belong to Android Hotspot Gateway only. Push by Linux Agent
            // Registration structures are decoded using strict JSON without touching the key, so they must be removed before forwarding.
            registration.remove("vowlan_secret");
            String iphoneDeviceName = registration.optString("iphone_device_name", "");
            registration.remove("iphone_device_name");
            if (e2eKey != null && !registration.optBoolean("local_mode", false)) {
                StandaloneAgentStore.validateRegistration(registration);
                E2EKeyStore.prepareEncryptedPairing(context, registration.optString("device_id"), registration.optString("relay_url"));
            }
            String agentResponse = new AgentClient(context).registerPairing(registration.toString());
            JSONObject response = new JSONObject(agentResponse)
                    .put("agent_id", AndroidAgentIdentity.agentID(context));
            String pairedPeer = VoWLANPairingStore.saveEncoded(context, vowlanSecret);
            BridgeConnectionState.rememberName(context, pairedPeer, iphoneDeviceName);
            if (!registration.optBoolean("local_mode", false)) {
                String deviceID = registration.optString("device_id", "");
                String relayURL = registration.optString("relay_url", "");
                if (e2eKey != null) {
                    E2EKeyStore.save(context, deviceID, relayURL, e2eKey);
                    BridgeLog.info("e2e_sms_key_saved");
                } else if (E2EKeyStore.remove(context, deviceID, relayURL)) {
                    // Each pairing replaces the key; a pairing without one turns encryption off.
                    BridgeLog.info("e2e_sms_key_cleared");
                }
            }
            BridgeLog.info("vowlan_pairing_client_saved clients="
                    + VoWLANPairingStore.records(context).size());
            VoWLANGatewayService.start(context);
            if (claim.optBoolean("want_direct_route", false)) {
                // Return the live gateway on this exact pairing interface, never guessed ports.
                DirectGatewayRoutes.Ports ports = awaitDirectRoute(peer.getLocalAddress().getHostAddress());
                if (ports == null) {
                    // Registration/key persistence succeeded, but manual pairing is not
                    // usable without authenticated control + PCM ports. Keep the 200
                    // registration response for existing iOS clients, which already
                    // reject missing route proofs as directGatewayUnavailable. Do not
                    // tell Android's user that end-to-end pairing completed.
                    BridgeLog.info("pairing_direct_gateway_unavailable state="
                            + VoWLANGatewayService.currentDiagnosticState());
                    respond(peer, 200, response.toString());
                    listener.onFailed("Keys were saved, but the direct gateway is not ready. Manual pairing is incomplete."
                            + "Please check the Agent and Audio Bridge, then reopen the pairing window when the gateway is ready.\n"
                            + VoWLANGatewayService.currentDiagnosticState());
                    return true;
                }
                if (ports != null) {
                    byte[] secret = PairingCrypto.decodeBase64URL(vowlanSecret);
                    try {
                        String agentID = AndroidAgentIdentity.agentID(context);
                        response.put("control_port", ports.controlPort()).put("pcm_port", ports.pcmPort());
                        response.put("route_proof", DirectGatewayRoutes.proof(secret, created.id(),
                                claim.getString("client_public_key"), agentID, ports.controlPort(), ports.pcmPort()));
                    } finally { java.util.Arrays.fill(secret, (byte) 0); }
                }
            }
            respond(peer, 200, response.toString());
            listener.onSucceeded(response.toString());
            return true;
        } finally {
            java.util.Arrays.fill(plaintext, (byte) 0);
        }
    }

    /**
     * Preferred pairing port is user-configurable; a busy or restricted port
     * falls back to an ephemeral one because Bonjour/manual text advertises it.
     */
    private static ServerSocket bindPreferred(Context context) throws IOException {
        int preferred = NetworkSettings.pairingPort(context);
        if (preferred > 0) {
            try {
                ServerSocket socket = new ServerSocket();
                socket.setReuseAddress(true);
                socket.bind(new InetSocketAddress(preferred));
                BridgeLog.info("pairing_preferred_port port=" + preferred);
                return socket;
            } catch (IOException error) {
                BridgeLog.info("pairing_preferred_port_busy port=" + preferred
                        + " reason=" + error.getClass().getSimpleName());
            }
        }
        return new ServerSocket(0);
    }

    private void advertise(int port, PairingSession created) {
        NsdManager manager = context.getSystemService(NsdManager.class);
        NsdServiceInfo info = new NsdServiceInfo();
        // Android NSD log-off is asynchronous; fixed service names may still be fixed when users reopen windows quickly
        // The system takes up and returns ALREADY_ACTIVE. Session Short IDs are guaranteed unique to each one-time window.
        info.setServiceName("iTamas-Samsung-" + created.id().substring(0, 8));
        info.setServiceType("_airsim-pair._tcp.");
        info.setPort(port);
        info.setAttribute("v", "1");
        info.setAttribute("session", created.id());
        info.setAttribute("key", PairingCrypto.base64URL(created.publicKey()));
        info.setAttribute("expires", Long.toString(created.expiresAtMillis()));
        if (RuntimeMode.isStandalone(context)) info.setAttribute("e2e", "1");
        registration = new NsdManager.RegistrationListener() {
            @Override public void onServiceRegistered(NsdServiceInfo ignored) {}
            @Override public void onRegistrationFailed(NsdServiceInfo ignored, int code) {
                BridgeLog.info("pairing_advertisement_failed code=" + code);
                // Keep manual TCP pairing available even if multicast/NSD fails.
            }
            @Override public void onServiceUnregistered(NsdServiceInfo ignored) {}
            @Override public void onUnregistrationFailed(NsdServiceInfo ignored, int code) {}
        };
        manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, registration);
    }

    private static byte[] readHeaders(BufferedInputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int state = 0;
        while (output.size() < MAX_HEADERS) {
            int value = input.read();
            if (value < 0) throw new IOException("Request header incomplete");
            output.write(value);
            state = (state == 0 && value == '\r') ? 1
                    : (state == 1 && value == '\n') ? 2
                    : (state == 2 && value == '\r') ? 3
                    : (state == 3 && value == '\n') ? 4 : 0;
            if (state == 4) return output.toByteArray();
        }
        throw new IOException("Request Head Over Large");
    }

    private static int contentLength(String[] lines) throws IOException {
        for (String line : lines) {
            if (line.regionMatches(true, 0, "Content-Length:", 0, 15)) {
                int value;
                try { value = Integer.parseInt(line.substring(15).trim()); }
                catch (NumberFormatException error) { throw new IOException("Content - Length is not valid", error); }
                if (value < 1 || value > MAX_BODY) throw new IOException("Request body size is invalid");
                return value;
            }
        }
        throw new IOException("Lack of Content - Length");
    }

    private static byte[] readExactly(BufferedInputStream input, int length) throws IOException {
        byte[] output = new byte[length];
        int offset = 0;
        while (offset < length) {
            int count = input.read(output, offset, length - offset);
            if (count < 0) throw new IOException("Request body incomplete");
            offset += count;
        }
        return output;
    }

    private static void respond(Socket peer, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        String reason = status == 200 ? "OK" : "Error";
        byte[] headers = ("HTTP/1.1 " + status + " " + reason + "\r\nContent-Type: application/json\r\n" +
                "Content-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        OutputStream output = peer.getOutputStream();
        output.write(headers);
        output.write(body);
        output.flush();
    }

    static String preferredPrivateIPv4() throws IOException {
        List<NetworkInterface> interfaces = new ArrayList<>();
        Enumeration<NetworkInterface> enumeration = NetworkInterface.getNetworkInterfaces();
        while (enumeration.hasMoreElements()) interfaces.add(enumeration.nextElement());
        interfaces.sort(Comparator.comparingInt(item -> interfacePriority(item.getName())));
        for (NetworkInterface item : interfaces) {
            if (!item.isUp() || item.isLoopback()) continue;
            Enumeration<InetAddress> addresses = item.getInetAddresses();
            while (addresses.hasMoreElements()) {
                InetAddress address = addresses.nextElement();
                String host = address.getHostAddress();
                if (address instanceof Inet4Address && address.isSiteLocalAddress() && !host.startsWith("10.185.5.")) return host;
            }
        }
        throw new IOException("The VoWLAN IPv4 address is not found, connect Wi-Fi or turn on mobile hotspot");
    }

    private static DirectGatewayRoutes.Ports awaitDirectRoute(String localHost) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        do {
            DirectGatewayRoutes.Ports ports = VoWLANGatewayService.DIRECT_ROUTES.forHost(localHost);
            if (ports != null) return ports;
            Thread.sleep(100);
        } while (System.nanoTime() < deadline);
        return null;
    }

    private static String manualAddresses(int port) throws IOException {
        List<String> values = new ArrayList<>();
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        while (interfaces.hasMoreElements()) {
            NetworkInterface item = interfaces.nextElement();
            if (!item.isUp() || item.isLoopback()) continue;
            Enumeration<InetAddress> addresses = item.getInetAddresses();
            while (addresses.hasMoreElements()) {
                InetAddress value = addresses.nextElement();
                if (!(value instanceof Inet4Address)) continue;
                String host = value.getHostAddress();
                if (VoWLANNetworkPolicy.isVoWLANInterface(item.getName(), host)) values.add("Local Area Network " + host + ":" + port);
                else if (VoWLANNetworkPolicy.isCustomPrivate(host)) values.add("Custom network segment " + host + ":" + port);
                else if (VoWLANNetworkPolicy.isOverlayInterface(item.getName(), host)) values.add("VPN " + host + ":" + port);
            }
        }
        values.add("Tailscale: Fill in IPv4 natively in Tailscale; pair port " + port);
        return String.join("\n", values);
    }

    private static int interfacePriority(String name) {
        if (name.startsWith("swlan") || name.startsWith("ap")) return 0;
        if (name.startsWith("wlan")) return 1;
        return 2;
    }

    private static String safeMessage(Exception error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }

    private void closeQuietly() {
        try { close(); } catch (IOException ignored) {}
    }

    @Override public void close() throws IOException {
        NsdManager.RegistrationListener active = registration;
        registration = null;
        if (active != null) {
            try { context.getSystemService(NsdManager.class).unregisterService(active); }
            catch (IllegalArgumentException ignored) {}
        }
        ServerSocket activeSocket = socket;
        if (activeSocket != null && !activeSocket.isClosed()) activeSocket.close();
        timer.shutdownNow();
        executor.shutdown();
    }
}
