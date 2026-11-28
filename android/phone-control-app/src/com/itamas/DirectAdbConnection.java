package com.itamas;

import android.content.Context;
import android.os.Build;
import android.util.AtomicFile;
import java.io.*;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Date;
import java.util.concurrent.TimeUnit;
import javax.security.auth.x500.X500Principal;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.x509.X509V3CertificateGenerator;

/** Per-installation ADB identity, stored only in no-backup app-private storage. */
final class DirectAdbConnection extends AbsAdbConnectionManager {
    private final PrivateKey key;
    private final Certificate certificate;
    DirectAdbConnection(Context context) throws Exception {
        setApi(Build.VERSION.SDK_INT);
        setTimeout(15, TimeUnit.SECONDS);
        AtomicFile file = new AtomicFile(new File(context.getNoBackupFilesDir(), "direct-adb-identity"));
        PrivateKey loadedKey;
        Certificate loadedCertificate;
        if (file.getBaseFile().exists()) {
            try (DataInputStream in = new DataInputStream(file.openRead())) {
                int length = in.readInt();
                if (length < 1 || length > 16384) throw new IOException("Invalid ADB identity");
                byte[] bytes = new byte[length]; in.readFully(bytes);
                loadedKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(bytes));
                loadedCertificate = CertificateFactory.getInstance("X.509").generateCertificate(in);
            }
        } else {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            loadedKey = pair.getPrivate();
            X509V3CertificateGenerator cert = new X509V3CertificateGenerator();
            cert.setSerialNumber(new BigInteger(128, new SecureRandom()).add(BigInteger.ONE));
            cert.setIssuerDN(new X500Principal("CN=iTamas"));
            cert.setSubjectDN(new X500Principal("CN=iTamas"));
            cert.setNotBefore(new Date(System.currentTimeMillis() - 86400000L));
            cert.setNotAfter(new Date(System.currentTimeMillis() + 315360000000L));
            cert.setPublicKey(pair.getPublic()); cert.setSignatureAlgorithm("SHA256withRSA");
            loadedCertificate = cert.generate(loadedKey);
            FileOutputStream out = file.startWrite();
            try {
                DataOutputStream data = new DataOutputStream(out);
                byte[] bytes = loadedKey.getEncoded(); data.writeInt(bytes.length); data.write(bytes);
                data.write(loadedCertificate.getEncoded()); data.flush(); file.finishWrite(out);
            } catch (Exception error) { file.failWrite(out); throw error; }
        }
        key = loadedKey; certificate = loadedCertificate;
    }
    @Override protected PrivateKey getPrivateKey() { return key; }
    @Override protected Certificate getCertificate() { return certificate; }
    @Override protected String getDeviceName() { return "iTamas"; }

    /** Keep adbd alive when Android turns off wireless debugging with Wi-Fi. */
    boolean enableUsbDebuggingIfNeeded() throws Exception {
        String state;
        try (io.github.muntashirakon.adb.AdbStream query = openStream("shell:settings get global adb_enabled");
             BufferedReader input = new BufferedReader(new InputStreamReader(query.openInputStream()))) {
            state = input.readLine();
        }
        if ("1".equals(state == null ? "" : state.trim())) return false;
        if (!"0".equals(state == null ? "" : state.trim()))
            throw new IOException("usb_debugging_state_unavailable");
        // This setting can restart adbd and close this very ADB socket. The
        // caller must rediscover and reconnect before launching the bridge.
        try (io.github.muntashirakon.adb.AdbStream command = openStream(
                "shell:settings put global adb_enabled 1")) {
            try (InputStream response = command.openInputStream()) {
                while (response.read() != -1) { /* wait for shell command */ }
            }
        } catch (IOException disconnectedByRestart) {
            // The next connection checks the setting again before proceeding.
        }
        return true;
    }

    /** Optional user-enabled mode: open ADB TCP/IP port 5555 until next reboot for Wi-Fi-less restarts. */
    boolean enableTcpip5555IfNeeded() {
        try {
            String prop;
            try (io.github.muntashirakon.adb.AdbStream query = openStream("shell:getprop service.adb.tcp.port");
                 BufferedReader input = new BufferedReader(new InputStreamReader(query.openInputStream()))) {
                prop = input.readLine();
            }
            if ("5555".equals(prop == null ? "" : prop.trim())) return false;
            try (io.github.muntashirakon.adb.AdbStream cmd = openStream("tcpip:5555")) {
                try (InputStream response = cmd.openInputStream()) {
                    while (response.read() != -1) { /* wait for tcpip switch */ }
                }
            } catch (IOException ignoredRestart) {
                // Switching adbd to tcpip:5555 may restart adbd and close the current socket.
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

}
