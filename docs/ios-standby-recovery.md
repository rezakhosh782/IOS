# iOS Standby Recovery Boundaries with Diagnostics

Date: 2026-10-21. Applies to iOS App 0.9.8 (build 113 observed, build 120/121 fixed in validation). Android version is Standalone 0.9.8.8 (102) and later local merges.

## Recovery mechanism in place

- **Wi-Fi path changes**: `VoWLANController` the `NWPathMonitor(requiredInterfaceType: .wifi)` Listen for availability; increments upon change `revision`, cancel old probes, rebuild Bonjour browser, and do bounded probes in 0/2/5 seconds. The asynchronous result of the old network `identityEpoch`, `probeGeneration`, `browserLifecycle` and `LocalDeviceDirectory.verification` Discard.
- **The new IPv4 port**After the rediscovery of Bonjour,`LocalDeviceDirectory.verifyPairing` Redo nonce/proof authentication with the original Keychain pairing key, replace endpoint and `transportEpoch`;No re-pairing is required. Failure to authenticate will not delete Keychain or pair records.
- **Back to foreground**: `AppModel.didBecomeActive()` Rebuild the VoWLAN browser at idle and probe; polling fails when `nextAgentEvent()` Call `recoverIfNeeded()`The recovery time limit is 10 seconds, and then continue to poll to avoid retry.
- **On Call**:recovery task wait for the end of the call, do not do media switching; foreground resume only **No active calls** Reconstruction of Bonjour (for this repair).
- **On-premises and in the cloud**: Local VoWLAN is not reachable and still query Relay heartbeat; Cloud is online and Local Unreach does not mark the entire Android as completely offline. Automatic only selects the path to pass verification before establishing a call.
- **the Android side**: Built-in Agent for Front Desk Service (START_STICKY), with BootReceiver and Cycle Retry; OEM Battery Policy may still kill the process.

## System boundaries (parts that cannot be committed)

1. **iOS hangs up**:After the app is suspended, Bonjour, NWPathMonitor and normal timers may be suspended. The next opportunity to run (background, PushKit/BLE event, system background wake up) will be reviewed; real-time recovery is not guaranteed during the pending period.
2. **User forced to quit iOS app**: The system does not automatically pull up, and APNs/PushKit will not restore old CallKit after forced exit; it must be reopened by the user.
3. **Android App Killed by OEM Strong Shutdown/Power Saving Strategy**: iOS cannot restart Android processes remotely. Android START_STICKY/BootReceiver only overrides normal system reboot and boot; some OEMs need to turn off battery optimization/allow self-start, or manually open the app. Cannot attribute ”recover after opening Android App” to iOS recovery failure.
4. **Network switching on calls**:Current policy is to wait for the call to end and resume, do not do seamless media switching; cannot commit to Wi-Fi change without interruption.
5. **APNs do not guarantee instant delivery**: The background call_owner/call_state may be delayed, merged or discarded; the client still has to clean the old caller idempotent when it gets a chance to run.

## Diagnostic Record

Fields that already exist in Verbose and do not contain the number/key/sms content:

- `vowlan / network_changed`Wi-Fi Availability and Revision
- `vowlan / browser_restarted`, `browser_failed`
- `vowlan / verified`, `failed`: Certification / Health Check Results
- `vowlan / network_recovered`, `network_recovery_pending`
- `vowlan / fallback`:LAN → Tailscale/ Saved Direct Link
- `lifecycle / foreground`, `background`:call_active, mode, VoWLAN status, whether or not it has started discovery
- Android: `vowlan_ready`, `vowlan_control_failed`, `vowlan_control_forwarded`, Agent Heartbeat / Retry Log

These records contain only host/port/state/algebra and do not contain pairing keys, numbers, or message body.

## Validate Suggestions

1. two phones enter new common Wi-Fi, confirm no need to repair, log appears new `DISCOVERED` and `VERIFIED`. 
2. Lock screen 10–30 minutes back to foreground and confirm `lifecycle / foreground`, `network_changed`, `verified` The old endpoint is not reused.
3. Hold  Cloud Online but off  Wi-Fi, Confirm  UI Display cloud online instead of offline,Automatic Still can go before establishing a call  Cloud. 
4. Go back to the foreground during the call and confirm that no Bonjour will be rebuilt or replaced.
5. Forced Exit  App Open it later and confirm  Keychain/The pairing is still on, but the recovery must be triggered by this boot.
