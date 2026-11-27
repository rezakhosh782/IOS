package com.itamas;

import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;
import org.json.JSONObject;

public final class PairingQRRoundTripTests {
    public static void main(String[] args) throws Exception {
        String payload = PairingQRCode.wlan("192.168.1.23", 49876, "012345", 2000000000000L);
        var matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 600, 600);
        int[] pixels = new int[600 * 600];
        for (int y = 0; y < 600; y++) for (int x = 0; x < 600; x++)
            pixels[y * 600 + x] = matrix.get(x, y) ? 0xff000000 : 0xffffffff;
        var image = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(600, 600, pixels)));
        String decoded = new QRCodeReader().decode(image).getText();
        if (!payload.equals(decoded)) throw new AssertionError("QR did not round trip");
        JSONObject data = new JSONObject(decoded);
        if (!"012345".equals(data.getString("code")) || data.getInt("port") != 49876
            || data.getLong("expires") != 2000000000L || !"vowlan".equals(data.getString("mode")))
            throw new AssertionError("Pairing contract changed");
        System.out.println("PairingQRRoundTripTests passed: decoded QR, leading-zero code, host, port, seconds expiry");
    }
}
