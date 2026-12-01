package com.itamas;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.telephony.TelephonyManager;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Limited phone-state events when the system Phone app owns the call UI. */
public final class PhoneStateRelayReceiver extends BroadcastReceiver {
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private static final String PREFS = "phone_state_relay";

    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return;
        RoleManager roles = context.getSystemService(RoleManager.class);
        if (roles != null && roles.isRoleHeld(RoleManager.ROLE_DIALER)) return;
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (state == null) return;
        Context app = context.getApplicationContext();
        var prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String previous = prefs.getString("state", TelephonyManager.EXTRA_STATE_IDLE);
        if (state.equals(previous)) return;
        String callID = prefs.getString("call_id", "");
        String direction = prefs.getString("direction", "outgoing");
        String number = prefs.getString("number", "");
        boolean idle = TelephonyManager.EXTRA_STATE_IDLE.equals(state);
        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
            callID = UUID.randomUUID().toString();
            direction = "incoming";
            number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
            if (number == null) number = "";
        } else if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(state)
                && TelephonyManager.EXTRA_STATE_IDLE.equals(previous)) {
            callID = UUID.randomUUID().toString();
            direction = "outgoing";
            number = "";
        }
        if (callID.isEmpty()) return;
        String wireState = idle ? "ended" : TelephonyManager.EXTRA_STATE_RINGING.equals(state)
                ? "ringing" : "active";
        boolean missed = idle && TelephonyManager.EXTRA_STATE_RINGING.equals(previous);
        prefs.edit().putString("state", state).putString("call_id", idle ? "" : callID)
                .putString("direction", direction).putString("number", number).apply();
        com.itamas.voble.VoBLEGatewayService.publishCallState(
                app, callID, direction, wireState, number, -1);
        String event = WireJson.callEvent(UUID.randomUUID().toString(), callID, direction,
                wireState, number, AppConfig.mode(app), -1, missed);
        PendingResult pending = goAsync();
        NETWORK.execute(() -> {
            try {
                new AgentClient(app).sendEvent(event);
                BridgeLog.info("phone_state_relay state=" + wireState);
            } catch (Exception error) {
                BridgeLog.error("phone_state_relay_failed", error);
            } finally { pending.finish(); }
        });
    }
}
