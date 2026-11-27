# iTamas Samsung Android Control App

2026-11-05: [Apps v0.9.8.23](../../docs/releases/0.9.8.23.md), Android Standalone／AVF Bridge `0.9.8.23（128）`.Contains cross-mode early media for compatible devices and iPhone Cloud speaker recovery;AVF Linux Agent Not updated, can't just be updated by Bridge Access to new media capabilities. Release and real-time verification are described; legacy records below remain retroactive.

2026-10-31 Release Preparation:[Apps v0.9.8.20](../../docs/releases/0.9.8.20.md), Android `0.9.8.20 (125)`, Matching iPhone build 152Fix the authentication gateway Push POST Allowed rules; new install recommended Standalone, This is not posted Linux Agent.Formal package with original signature, see release notes.

2026-10-20 Release:[Apps v0.9.8.8](../../docs/releases/0.9.8.8.md)Share the APK `0.9.8.8 (102)`.Standalone is recommended for new installations; AVF Bridge is not equal to Linux Agent updates. This edition contains paired clock correction, dual card SMS/card slots, KernelSU Root channel, private network segment with configurable port, VoBLE mute repair; actual OEM audio still needs to be verified.

0.9.8.1 New app update entry: First install/upgrade launch in-package version description; Settings → About can rewatch and check new versions of Standalone/AVF Bridge APK. Daily automatic checks are bounded, completely separate from the Debian updates ”Check and Install Latest Agent”, and do not download, install or uninstall apps automatically.[Behavior and Maintenance Pact](../../docs/app-updates.md). 

No Android Candidate Released `0.9.8.1(94)`:Shared PCM bridge releases created endpoints in time when startup fails, original failure stage/error code crosses Shizuku snapshot to Watchdog TXT; retains the beautiful branch of 93 without changing other vendors’ mute strategy. Huawei Android 10’s true audio capabilities are still to be verified.[Based and Limitations](../../docs/android-pcm-startup-failures.md). 

No Android Candidate Released `0.9.8.1(93)`:Shared Shizuku output strategy increases the lowest non-zero volume compatible branch of Zhenqing to avoid the observed muted downlink PCM near full zero. Watchdog also checks the unmute and target volume, and returns to its original state after the end.[Validate boundaries based on](../../docs/zhenqing-android13-call-audio.md). 

This round of app versions:[0.9.8(92)](../../docs/releases/0.9.8.md), Priority Use  Standalone, Recommended  Android 10–13 User upgrade. Shared source code includes two-channel protocol and pair repair;Linux Agent Still not released new binary, old  AVF Need to have `canonical_call_ids` You can use the new attribution VoWLAN dial. The ”unpublished” description is development trace, not a full scene on-device validation.

No dual channel development released:`/v1/health` Increases `identity_proof`use the nonce of this request and `agent_id` Generates HMAC; new multi-device directory must verify this certificate before merging VoWLAN/VoBLE identities. Old iOS ignores new fields; old Android does not have new multi-device authentication capability and needs to upgrade APK. Original request signature, timestamp, and anti-replay check are reserved.

Dual channel calls are required. `canonical_call_ids` Ability: Standalone is directly supported; AVF Bridge is only enabled when the Linux Agent declares ability. New Linux status remains original `id`and export to Telecom. `android_id`.iOS Belonging Dial Carry `operation_id`The gateway returns the HMAC callback for binding requests nonce, action ID, Telecom ID and backend ID; different transfers do not guess by number or device name. The old client keeps the original protocol when the old AVF does not declare capability.

Unreleased Matchmaking Regression Fix: One-Time Pairing Recovery  Wi-Fi/Dual-End Link Local on Hot Spot  IPv6 Connect and avoid  Bonjour Select  IPv6 After the manual address  IPv4 Source Check False Rejection. Sources must still be identified  Wi-Fi/Hot spot interface, six-bit code encryption and time-limited check unchanged; PCM The gateway’s  IPv4 Strategy unchanged. See more[Matchmaking security perimeter](../../docs/manual-ip-pairing.md#protocol-and-security)This round has not yet been completed.

Workspace candidate build as `0.9.7.1 (86)`,Not yet released. Standalone shares Settings → About with AVF Bridge: Read version number and versionCode from the actual installation APK, open GitHub repository and release page; do not rely on Agent, Relay or network query versions.

Native call mute in build 86 is triggered only by confirmed remote calls and ready media, no longer just by default `remote_silent` Sets to mute all native calls. Link failure or hang-up restores previous state, Bluetooth PCM interrupts actively release the session, mute and recovery results are recorded to VERBOSE TXT.[Behaviour and Acceptance Boundaries](../../docs/remote-call-local-output-mute.md). 

build 85 On VoWLAN Front Desk Service via Normal Permissions `ACCESS_NETWORK_STATE` Listen for Wi-Fi network and address changes, reissue NSD broadcasts and isolate expired registration callbacks, do not turn off existing control/PCM sockets due to retransmitting only broadcasts. Do not require Wi-Fi to be verified for internet access, do not change Linux Agent or Relay.[Mechanism and Acceptance Boundaries](../../docs/vowlan-network-return.md). 

build 84 Provides audio Watchdog, Shizuku controlled mute review and true TXT export for binding remote call identities; legacy AVF clouds that cannot be confirmed are not automatically repaired, and the system mute flag is not used as silent evidence of physical speakers.[Use and Boundaries](../../docs/sms-deletion-audio-watchdog.md). 

the build 83[Pair by Address](../../docs/manual-ip-pairing.md)Multiplex existing encrypted claim, add limited-time public session metadata reading and authenticated actual gateway port backhaul. Pairing page displays current address/random pairing port; Tailscale user fills in Tailscale IPv4. Call gateways bind Wi-Fi, specify VPN IPv4 or loopback proxy entry, do not bind public/wildcard address; loopback entry still requires HMAC and PCM authentication, do not proxy Linux `8575/8576` or the shell `7580` Open to the outer net.

This directory contains the shared implementation of iTamas Android and the old AVF compatible Manifest. New installations are recommended to use the root directory [Android Standalone APK](../../android-standalone/README.md)Agent built-in from the same APK; only use AVF version here to build the entry when compatible with older deployments.

The current version is [`v0.9.7.2`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.7.2)(Android `versionCode 91`), Contains  Android 10–13 Compatibility repair and subsequent stability changes, recommended upgrade; new installation preferred  Standalone. Samsung minimum volume strategy does not guarantee full mute, actual effect to be reviewed, see[Release Notes](../../docs/releases/0.9.7.2.md). Support Linux AVF Agent to keep [`v0.4.6`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.6).Maintenance Cloud Mode `https://airsim-push.remotepilot.site`You can’t change to DJOneHub. `https://push.remotepilot.site`Self-signed Apple clients need to deploy a separate Relay matching their Bundle ID, APNs credentials.

## Key Duties

- Apply and maintain the Default Phone App role.
- Listen for incoming calls, dial out, on, hang up and DTMF status.
- Send the call and SMS event to the AVF Agent.
- Execute dial, answer, reject, hang up and text commands from Agent.
- Provides a limited time pairing window with six digit confirmation code.
- Publish certified VoWLAN control with PCM service on Samsung Hotspot Interface.
- VoWLAN Priority Use `7592/7593`,Auto select available ports when port occupied and publish actual ports through service discovery, avoid DJOneHub `7590/7591` Conflict.
- Maintain foreground guard service, Shizuku status and fault diagnosis.
- Check, install and rollback signed Debian packages with independent AVF installerd.
- Detect AVF, AOSP Linux Terminal and AVF private network status at startup and provide replicable one-click installation commands.
- The status home page clearly shows current use of VoWLAN, Cloud Mode, Cloud Anomalies or Offline; only the Relay configuration will not be falsely reported as already online.

## Default Calling SIM

Android iTamas Settings → Default Calling Card supports selecting an enabled SIM/eSIM or keeping Follow System Default. Locally saved options are used for BLE, VoWLAN, Relay and Android native dialing without changing the system default calling and SMS cards, no Relay registration or network connection is required.

The existing phone status permission is required to read the optional card. The number display permission is optional. `PhoneAccountHandle` and recheck if it is still enabled; return clear error when specified card is not available, do not silently switch other cards. system emergency call routing is not guaranteed by this option.

## Running requirements

- Samsung Android test phone with target SDK 35.
- Users set iTamas as the default phone app.
- The user confirms that the iTamas has been granted ”Send SMS” permission and specifies a default SMS SIM on the dual SIM device; different Android systems may grant this permission with the phone role or may require separate authorization.
- On Android 11+, enable Wireless debugging, open its pairing-code dialog, then enter the six-digit code in the iTamas pairing notification. The direct ADB channel launches iTamas's own shell bridge with `app_process`; a separate Shizuku Manager installation is not required. Android may require Wireless debugging to be enabled again after reboot. KernelSU Root remains an optional channel in Settings.
- Android 11+ upgrades migrate the older Shizuku/Automatic channel preference to the built-in ADB channel. The old external-manager UI is hidden on these devices; Root remains selectable. Android 10 cannot use system Wireless debugging and retains its legacy transport options. The local PCM ownership socket uses an iTamas namespace so an orphaned older Shizuku service cannot block the new helper before same-package PCM cleanup.
- Android AVF Agent can be accessed via the device’s intra-device private network.
- Agent controls that the token is written to App Private Storage.

## Build and Test

Run in the repository root:

```sh
./android/phone-control-app/test.sh
./android/phone-control-app/build.sh
sh ./android/phone-control-app/verify-apk.sh
```

The debug APK is output to:

```text
android/phone-control-app/build/android/iTamas-debug.apk
```

Official release using long-term signature libraries outside the repository; do not release them with debug keystore, otherwise subsequent versions cannot be safely upgraded:

```sh
AIRSIM_ANDROID_BUILD_VARIANT=release \
AIRSIM_ANDROID_KEYSTORE=/absolute/path/to/airsim-android-release.jks \
AIRSIM_ANDROID_KEY_ALIAS=airsim-release \
AIRSIM_ANDROID_KEYSTORE_PASSWORD='From the  Secret Store Inject' \
AIRSIM_ANDROID_KEY_PASSWORD='From the  Secret Store Inject' \
./android/phone-control-app/build.sh
```

Release APK output to `android/phone-control-app/build/android/iTamas-release.apk`. Signature libraries and passwords must not be submitted to Git; Public Release must reuse the same signature certificate to overwrite an upgraded installed version.

## Samsung phone configuration

App checks Shizuku automatically after first permission request: Uninstalled popup contains official address `https://shizuku.rikka.app/zh-hans/download/` and download entry; no boot prompts are installed to open manager, not authorized prompt authorization. No pop-up when ready; this startup is up to once, click ”later”. Start boot and permissions, AVF environment and flashback report prompts are presented in order, and will not automatically install Shizuku or bypass user authorization.

1. Installation  APK And launch  iTamas. 
2. If the startup prompt is displayed  AVF Linux Not running yet, point ”Start  Linux Terminal”; If  Terminal Not enabled, click ”Open Developer Options” and enable  Linux Develop the environment.
3. After Linux is first started, copy and execute the v0.4.6 first install command in Terminal; already `0.4.4-1` Please press the device[One Time Key Migration](../../docs/AVF_INSTALL_GUIDE.md)Upgrade to v0.4.5, then upgrade via installer, you can’t skip key migration directly through the old installer:

   ```sh
   bash -o pipefail -c 'curl -fsSL --connect-timeout 10 --max-time 90 --retry 2 --proto =https --proto-redir =https --tlsv1.2 https://github.com/kai-wu-cortex/iTamas/releases/download/v0.4.6/install-avf.sh | sudo sh'
   ```

4. Select iTamas as the default phone app in system settings.
   If you have two SIMs, specify the default SMS SIM in your system SIM card settings. When sending permissions or default SMS SIMs are missing, the Agent returns a clear error and does not execute SMS commands as call commands.
5. Launch Shizuku and complete authorization in the Shizuku area of iTamas.
6. In the  Terminal Run `sudo airsim-avf-pair`, from the current AVF private network, determine the agent address, save the output control token to the App. Do not paste the token into a log, screenshot or repository.
7. Confirm  Agent, The audio bridge and  VoWLAN The state is ready.
8. Open the two-minute pairing window and let iPhone enter the six-digit pairing code displayed on Samsung.

The installation command is also fixedly displayed in the App’s Settings → AVF Linux First Install and can be copied at any time;**Replication does not run automatically**Paste in Debian Terminal and press Enter. App will only show a startup prompt if AVF is not started, or if AVF is started but the Agent has not been configured.`Agent Reach · Not paired yet` It only indicates `8575` No credential health check is passed, does not mean installation management or call control is ready;`installerd` It also needs to be `8576` Service and control token. Fix the layout boot script encountered `current.deb` Service will be restored rather than rejected;[AVF Installation and Lossless Drainage Guide](../../docs/AVF_INSTALL_GUIDE.md)Manually check the systemd service and do not clear Linux Terminal data.

The Terminal News `udev` Newer needed `libudev1`, `unmet dependencies`,It belongs to AVF Debian package status issue. Run it in Terminal first `apt-cache policy udev libudev1` and `sudo apt-get -s -f install`Check the simulation plan; don’t let apps or scripts run automatically `apt --fix-broken install`. 

## System Compatibility Boundaries

This edition fix increases  URL UTF-8 codec,Shizuku command output and  PCM Failing to clean up the old  API Alternative; SMS Factory Press  API 31 Branching, keeping the default SMS  SIM. Old  AVF The pattern in  Android 10–13 Change to clickable notification prompts user to resume  Terminal, There is only  API 34+ Just call the new background startup option.Shizuku daemon Version raised to  8, not reuse old mute implementations after overwriting upgrades; use  shell Pack of Identity `AudioManager` Operate and read back the mute result, hang up the mute/volume before recovery, fail to keep the recovery snapshot for retry, do not falsely report the mute success.

Android 11/12 was a physical device at boot time. `ByteArrayOutputStream.toString(Charset)` and `Collection.toArray(IntFunction)` Missing and flashed back. Shared implementations replace compatible UTF-8/ASCII decoding and array conversion; VoWLAN, Relay, PCM and flashed reporting paths synchronized replacement `InputStream.readNBytes`. `test.sh` Builds with APKs check compiled method references to prevent these known incompatible calls from regression; this is a directed regression check, not a full Android API lint, and still requires target system on-device validation.

iTamas identifies manufacturers such as Xiaomi, Redmi, Oppo, OnePlus, realme, vivo, iQOO and Honor, and distinguishes between “Terminal installed but disabled”, “Terminal not installed” and “System not disclosed AVF”. Apps can launch installed AOSP Linux Terminal or jump to developer options, but ordinary third-party apps cannot force the firmware deleted Terminal, open undisclosed AVF system features, or bypass system signature permissions.

## Call and Audio Strategy

Caller Notification Presents Default Use `remote_silent`. Local call sounds are muted only when the only confirmed remote call has a PCM owner and is dialing/talking/hold; no blind mute, regular, or multi-calls. Restore volume and mute state when media outages, call ends, or service is destroyed. Old AVF Cloud does not automatically mute when precise media attribution is not available.

iTamas also offers a separate lock screen call interface and notification answer/reject/hang-up entry; it does not display SMS or settings. Call notifications use new high priority channels to avoid problems with existing low priority front service channels that cannot be upgraded.

## Text Message Send

After the iPhone has submitted a sending request via VoWLAN or Cloud Relay, AVF Agent will `send_sms` The command is delivered to the Android Bridge. Android Bridge uses the system SMS service and default SMS SIM segmentation; each segment receives the system’s ”Send” receipt before returning the successful response to the agent. This receipt indicates that the SMS message has been sent to the carrier network, not the recipient has received it.

Shizuku sends a message to clear the incoming Binder call identity within UserService and in `finally` recovery. shell processes are derived from the system `com.android.shell` Context; API 30+ complement `app_process` Missing Phone Service Registry, API 31+ Creates Specified SIM with Context `SmsManager`. Specifies that SIM initialization fails to return an error, without downgrading to the default card. Shizuku returns `ok` Only the API accepts the request, not the carrier sends a receipt or recipient delivers it.

2026-10-21, the path validates lock screen, shut-down message on a Redmi (private Android build 103), no confirmation popup, no root, shutdown system optimization, or replace default SMS apps. Other ROM, dual card switching, long SMS and restart recovery have not yet been verified. This change does not involve 5G messaging/RCS reception.`sh android/phone-control-app/test-privileged-sms.sh` JVM regression tests for identity, SIM selection, and failure paths can be run separately; these tests are not substituted for vendor system testing.

Shizuku Read Inbox Without Going `ContentResolver`The User Service is `app_process` From the shell/root process, there is no activityManager app record, the context call package name does not belong to the uid. `ContentResolver` The query is necessarily thrown `SecurityException`Now with AOSP `content` Order the same: use `getContentProviderExternal` Take SMS provider and query as shell (Shizuku runs as root) `root`I use API 31+. `AttributionSource`,API 29–30 with the call package name), used up `removeContentProviderExternalAsUser` Release. Return to Row Band `sub_id`,For card slot annotation. The root channel that comes with iTamas still does not implement inbox reading, only local view.

2026-11-02, the path is verified on a single Xiaomi 13 Pro (HyperOS 3.0 / Android 16):`shizuku_sms_inbox_failed` No more appearing,`sms_inbox_scan source=shizuku` It succeeds every 30 seconds. The machine has never crossed this path before, returning the app’s own filtered inbox view. The actual message forwarded and API 29–30 interface shape has not been verified on the machine.`sh android/phone-control-app/test-privileged-sms.sh` Run a JVM regression test for that path at the same time.

## VoBLE Broadcast Life Cycle (Unreleased, 2026-10-19)

Sharing `VoBLEGatewayService` Now listen to the system Bluetooth status: restart GATT server/broadcast when turned on, release failure server when turned off; broadcast failure will close the failed server and press 2/4/8 seconds bounded to try again 3 times. Previously, service before Bluetooth boot will not automatically resume, iPhone will stop at ”Discovering”. Diagnostic log only records the number of attempts, error codes and status, not record device address, number or key.

## Network and Security

- Agent Configuration is Accepted Only AVF private network address;AVF The net segment is dynamically assigned by the system and cannot be fixed as `10.185.5.0/24`.App Priority according to `avf_tap_fixed` Inferred guest address on the network segment still needs to be verified on the current device.
- bearer token Only saved in Android In Private Preferences, no logs are written.
- VoWLAN Bind only valid Samsung hotspot addresses and do not listen to the common network interface.
- All control requests perform route whitelisting, message size, timestamp, random number and HMAC Check-in.
- The original PCM,paired plaintext and certified materials shall not enter the diagnostic log.
- Agent API Use AVF Ports `8575`, Rescue Installation Service Use `8576`; Both multiplex first boot generated control token.
- Old iTamas Saved `:7575` Address will migrate to `:8575`; `7575` It may belong to the same machine DJOneHub, No longer seen as iTamas Online evidence. No port migration release Agent Can't do co-existence install with the old online package.
- Android The admin side only submits signatures `airsim-avf-agent_*_arm64.deb`, Chip manufacturer differences by App Ability to probe processing without choosing different Debian Bags.
- “Check and install the latest Agent”From the `kai-wu-cortex/iTamas` The Latest GitHub Release Choose the only `airsim-avf-agent_*_arm64.deb` and namesake `.sig`; Release Absent Pack, Absent Signature, Multipack or Non HTTPS Downloads will be rejected.

## End-to-end encrypted cloud text messaging (Standalone, issue #24）

- Pairings:Standalone In the `GET /pair/v1/info` Back `capabilities.e2e_sms: 1`, Bonjour TXT Strap `e2e=1`New version iPhone Only on Android and Relay When all support is declared. 32 Byte of `e2e_key`（base64url,no padding) put in encrypted pairing package; each cloud pairing will replace the key, cloud pairing without key will delete the old key, local mode pairing will not keep the key.Relay Roll back to not recognize `e2e` At version, encrypted text messages are left waiting in the queue and are not discarded. Android will be in any mode `registerPairing` before deleting it; only Standalone will press 'iPhone Equipment number+Relay Address' Save it in a separate preference file `e2e_sms_keys`By the `/api/push/register` Other ways to bring `e2e_key` Discard all at once.AVF Mode is not declared, not saved.
- Upload: When the cloud register has a key,`/v1/events/sms` Only with `event`the`delivery_id`the`timestamp` and `e2e` The envelope (AES-256-GCM, Additional data binding devices,Agent and go renumbering), without sender, body and receiving card slot. JSON In turn it is `sender`the`content`the`timestamp`the`truncated`, Add when known to receive card slots `sim_slot`（If `SIM 1`, when plaintext is uploaded it is on the outer layer). plaintext is more than 2,400 Byte-time truncated by code point, and marked `truncated`.Unencrypted text messages stay in the queue, never reinvent text.Relay Back `{"error":"invalid encrypted SMS"}` Or `{"error":"encrypted SMS too large"}` See as final rejection.
- Go to Renumber: Change when there is a key `HMAC-SHA256(delivery-id Sub key, Sender\0Time\0Body)`, Relay There is no way to compare common captchas. Broadcast, Inbox Scan and Notification read three paths using the same algorithm. Both copies of Cloud and LAN are numbered the same.
- Register Upload: Encrypted or not,`/v1/devices/register` All upload only Relay The read 14 a field;VoWLAN and E2E key, notification forwarding configuration,Relay Address and Android ID no longer leave the phone.
- Dependence Relay Support (`/healthz` the `capabilities.e2e_sms`）And the new edition iPhone AppNo update on either end.iPhone No key will be sent, SMS will be uploaded as usual.`sh android/phone-control-app/test-e2e-sms.sh` Run encryption, pair keys, register whitelists and upload body JVM testing, encryption results with Node Vectors computed independently byte controls.

# Not posted:Relay Command Route

Shared source code adds directional commands, tight off frame resolution and cancelable reconnection; SIM/name/token updates do not replace command connections.[Compatibility and Acceptance Boundaries](../../docs/relay-agent-routing.md).This round is not installed or posted.

## Shizuku Inbox first ever tie (2026-11-02)

The first time you successfully read the privileged inbox, a 15-minute window is fixed, only forwards the text messages received in the window; old lines only push persistent cursor. Each batch is up to 100 rows, full batch continues to be leveled, less than one batch is logged.

Reflection calls explicitly allow access to public methods of non-public proxy classes, overriding the test shape of API 29/30/31/36; see [AOSP ContentProviderProxy](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-11.0.0_r25/core/java/android/content/ContentProviderNative.java).JVM regression is not a substitute for on-device validation for Android versions.
