# Restore VoWLAN after returning to the same LAN(Issue) #2, Candidates  build 85)

Target: In Auto mode, cloud or Bluetooth is available when you leave home. Go back to Android Wi-Fi and rediscover and authenticate VoWLAN. No need to manually open the Android interface. Paired and normal background operation is required. Current local candidate, not installed, published or uploaded TestFlight; Code modification cannot be considered as user model experience.

## Mode and call constraints

- ”Automatic” to select VoWLAN → VoBLE → Cloud; fixed ”Cloud” will not change the cost without the cost.
- Wi-Fi connection does not mean VoWLAN is available: service must still be found and checked by existing health checks with HMAC to check the current binding device and ready status.
- Maintain a locked link after this call is established. Calls are awaited for network recovery tasks; Cloud/Bluetooth calls are not switched to LAN polling status due to local success.
- No user mode changes, no new Relay status query timer, no repairing or writing to cloud parameters.

## Android Recovery

VoWLAN Front Desk Service via Normal Permissions `ACCESS_NETWORK_STATE` Check Wi-Fi NetworkCallback without relying on whether the default network is cellular/VPN, and without requiring Wi-Fi to be verified as Internet-enabled. The same IP retake also triggers recovery using a new snapshot of the network handle/interface/IPv4.

Restart old NSD listener status before re-enrolling `_airsim-vowlan._tcp`;late old registration success cannot override the new state. Just rebuild discovery broadcast, do not close running control/PCM socket for this purpose, do not restart system audio or media. Address does disappear when still handle path failure according to the existing policy, do not change link quietly during call. `vowlan_network_recovery`. 

## iOS Recovery

Wi-Fi path observation is enabled only when VoWLAN is allowed. Initial monitoring snapshots do not act as network switching, avoiding invalidating ongoing pairing/VPN detection; actual changes expire authentication results on the previous network and cancel old recovery tasks.

Back to  Wi-Fi Rebuild after merge for a second while left without call  Bonjour Browse, and at  0, 2, 5 Limited authentication check in seconds; stop and refresh local status loop, fail to retain other available links and original recovery evasive. Auto mode connected  BLE No longer depends on the return of the original state loop to determine whether to check  VoWLAN. Changing the net again, switching to a fixed cloud/Bluetooth, clearing pairing or stopping browsing can invalidate old tasks.

The Verbose event is `network_changed`, `network_recovered`, `network_recovery_pending`,Do not record SSID/pairing key/sms/PCM. Do not display Wi-Fi connection directly as VoWLAN online when there is no authentication.

## System Boundaries and Acceptance

When iOS is suspended, the path callback cannot be guaranteed immediately; it must continue checking before getting a background run, return to the foreground or dial-up. Android cannot be guaranteed only by app code if it is forced to stop by OEMs, restricted background services, or isolated/blocked mDNS by routers.

Regression includes: new network recovery with IP, duplicate notification merge, delayed event failure, fixed mode failure, no recovery on call, no pairing and no VoWLAN status polling for cloud/Bluetooth calls. Mock test and build are not a substitute for the following physical device steps:

1. Select “Auto” and keep the Android interface off; make sure VoWLAN is authenticated on the same network.
2. iPhone Turn off Wi-Fi, confirm use of another available link; Re-connect to the original Wi-Fi, check authentication restore, no need to turn on Android.
3. Android disconnect and reconnect Wi-Fi (including getting the same IP), repeat the previous step.
4. Re-enter Wi-Fi when you keep the cloud call, confirm that this pass audio is not switched; select VoWLAN again after the end.
5. Check BLE is connected, lock screen gets run chance, fixed cloud mode, and no false positives when routers do not allow inter-visit.

Production Relay, AVF Agent and release baseline unchanged; GitHub Issue is not automatically commented or closed in this round.

## Local Verification Record (2026-10-15)

- Complete 130 tests for iOS; Release unsigned archive successfully, build 85 full and sideloaded IPA.
- `./android-standalone/test.sh` Through, including shared Android, new network recovery with IP, NSD old callback isolation, SMS compatibility and PCM integration regression.
- Standalone and AVF Bridge build 85 Release APK built, certificate continuation signed; version of actual APK,`ACCESS_NETWORK_STATE` Integration with Shizuku check through.
- Unsigned IPA packaged integration test passed, both in-package versions are 85, live active extension retention; full package retention Watch, sideload removal Watch, unsigned/provisioning or macOS miscellaneous metadata. Both IPAs need to be re-signed by themselves.
- Installation package is located in Ignore directory `iOS/build/candidate85/`,Not installed to mobile phone,No push submitted,No release or upload TestFlight. The above physical device steps have not been performed.
