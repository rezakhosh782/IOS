package com.itamas;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.content.Context;
import org.json.JSONObject;

public final class PairingQRCode {
    private PairingQRCode() {}
    public static String ble(Context context, String code) throws Exception {
        StringBuilder hint = new StringBuilder();
        for (byte value : AndroidAgentIdentity.discoveryHint(context)) hint.append(String.format(java.util.Locale.ROOT, "%02x", value & 255));
        var trust = com.itamas.voble.VoBLEPairingManager.qrTrust(System.currentTimeMillis());
        return new JSONObject().put("app", "iTamas").put("v", 1).put("mode", "voble")
            .put("hint", hint.toString()).put("agent", AndroidAgentIdentity.agentID(context))
            .put("code", code).put("token", trust.token())
            .put("expires", trust.expiresAtMillis() / 1000).toString();
    }
    public static String wlan(String host, int port, String code, long expires) throws Exception {
        return new JSONObject().put("app", "AirSIM").put("v", 1).put("mode", "vowlan")
            .put("host", host).put("port", port).put("code", code).put("expires", expires / 1000).toString();
    }
    public static Bitmap render(String payload) throws Exception {
        var matrix = new com.google.zxing.qrcode.QRCodeWriter().encode(payload,
            com.google.zxing.BarcodeFormat.QR_CODE, 600, 600);
        int[] pixels = new int[600 * 600];
        for (int y = 0; y < 600; y++) for (int x = 0; x < 600; x++)
            pixels[y * 600 + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
        return Bitmap.createBitmap(pixels, 600, 600, Bitmap.Config.ARGB_8888);
    }
}
