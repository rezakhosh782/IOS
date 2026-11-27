package com.itamas;
import java.util.*;
import java.nio.charset.StandardCharsets;
public final class AutomaticPairingTests {
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        check("123456".equals(PairingCode.normalize("۱۲۳۴۵۶")));
        check("123456".equals(PairingCode.normalize("١٢٣٤٥٦")));
        check("123456".equals(PairingCode.normalize("123 456")));
        check(PairingCode.normalize("12345") == null && PairingCode.normalize("1234567") == null);
        check(PairingCode.normalize("1234a6") == null);
        byte[] secret = new byte[32]; Arrays.fill(secret, (byte) 7);
        String canonical = VoWLANAuth.canonicalRequest("GET", "/api/status", new byte[0], 100, "nonce");
        String signature = VoWLANAuth.sign(secret, canonical);
        for (String prefix : new String[]{"x-airsim-vowlan-", "x-itamas-vowlan-"}) {
            Map<String,String> headers = VoWLANHeaderCompatibility.normalize(Map.of(prefix+"version", "1",
                    prefix+"timestamp", "100", prefix+"nonce", "nonce", prefix+"signature", signature));
            check(headers.get("x-airsim-vowlan-version").equals("1"));
            check(VoWLANAuth.verify(secret, headers.get("x-airsim-vowlan-signature"), canonical, 100, 100));
            check(!VoWLANAuth.verify(secret, headers.get("x-airsim-vowlan-signature"), canonical+"tamper", 100, 100));
            check(!VoWLANAuth.verify(secret, headers.get("x-airsim-vowlan-signature"), canonical, 100, 131));
        }
        check(VoWLANHeaderCompatibility.normalize(Map.of("x-airsim-vowlan-version", "bad", "x-itamas-vowlan-version", "1"))
                .get("x-airsim-vowlan-version").equals("bad"));
        for (boolean legacy : new boolean[]{false,true}) {
            PairingSession session = PairingSession.create(100);
            PairingCrypto.KeyMaterial peer = PairingCrypto.generateKeyMaterial();
            byte[] shared = PairingCrypto.sharedSecret(peer.privateRaw, session.publicKey());
            byte[] key = legacy ? PairingCrypto.deriveLegacyRenamedKey(shared,session.id(),session.code())
                    : PairingCrypto.deriveKey(shared,session.id(),session.code());
            byte[] body = "registration".getBytes(StandardCharsets.UTF_8);
            byte[] sealed = PairingCrypto.seal(body,key,session.id());
            byte[] tampered = sealed.clone();tampered[tampered.length-1] ^= 1;
            boolean rejected = false;
            try { session.claim(peer.publicRaw,tampered,101); } catch(java.security.GeneralSecurityException expected) { rejected=true; }
            check(rejected);
            check(Arrays.equals(body,session.claim(peer.publicRaw,sealed,102)));
            rejected=false;
            try {session.claim(peer.publicRaw,sealed,103);} catch(java.security.GeneralSecurityException expected){rejected=true;}
            check(rejected);
        }
        check(!VoWLANNetworkPolicy.shouldAdvertise(true,true,true,true,false));
        check(VoWLANNetworkPolicy.shouldAdvertise(true,true,true,true,true));
        System.out.println("PASS: code normalization, signed header aliases, tamper/stale rejection, stable+legacy encrypted pairing, replay rejection, Phone role gate");
    }
}
