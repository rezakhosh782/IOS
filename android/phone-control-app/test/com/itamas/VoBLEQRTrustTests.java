package com.itamas;

import com.itamas.voble.VoBLEPairingManager;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class VoBLEQRTrustTests {
    public static void main(String[] args) throws Exception {
        long now = 1_000_000L;
        var qr = VoBLEPairingManager.qrTrust(now);
        check(qr.token().length() == 64, "256-bit optical token");
        check(qr.expiresAtMillis() == now + 120_000L, "short expiry");
        check(qr.token().equals(VoBLEPairingManager.qrTrust(now + 10_000).token()), "QR refresh preserves trust window");
        byte[] key = new byte[32]; Arrays.fill(key, (byte) 2);
        byte[] secret = new byte[32];
        for (int i = 0; i < 32; i++) secret[i] = (byte) Integer.parseInt(qr.token().substring(i * 2, i * 2 + 2), 16);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        mac.update("AirSIM/VoBLE/v1/qr/challenge-A".getBytes(StandardCharsets.UTF_8));
        mac.update((byte) 0); mac.update(key);
        byte[] expected = Arrays.copyOf(mac.doFinal(), 16);
        check(Arrays.equals(expected, VoBLEPairingManager.qrProof(key, "challenge-A", now)), "iOS wire proof layout");
        check(!Arrays.equals(expected, VoBLEPairingManager.qrProof(key, "challenge-B", now)), "proof cannot cross challenges");
        key[0] = 3;
        check(!Arrays.equals(expected, VoBLEPairingManager.qrProof(key, "challenge-A", now)), "proof binds ECDH transcript");
        check(VoBLEPairingManager.qrProof(key, "challenge-A", qr.expiresAtMillis()) == null, "expired QR cannot authenticate");
        check(!qr.token().equals(VoBLEPairingManager.qrTrust(qr.expiresAtMillis()).token()), "expired token rotates");
        check(!qr.toString().contains(qr.token()), "logs redact token");
        try { VoBLEPairingManager.qrProof(new byte[1], "invalid", qr.expiresAtMillis()); throw new AssertionError("invalid key accepted"); }
        catch (java.security.GeneralSecurityException expectedError) {}
        System.out.println("VoBLEQRTrustTests: 10 checks passed");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
