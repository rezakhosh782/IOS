# iTamas Android Standalone

2026-11-08: [Apps v0.9.8.24](../docs/releases/0.9.8.24.md), Android Standalone `0.9.8.24（135）`.Includes cloud audio buffer, compatible SMS encryption,SIM with missed notifications and carrier voice switches;AVF Linux Agent Not updated, can't just be updated by Bridge Access to new media capabilities. Release and real-time verification are described; legacy records below remain retroactive.

## Universal Android App and Model Fit

iTamas It is a unified Android app, not different from Samsung,Redmi or other manufacturer versions.Standalone Use Uniform Package Names `com.itamas.standalone`, Version sequence and release package, built-in models adapt; Runtime selects audio path according to device capability, system version and verified model conditions. APK.

Application name, external version name and release APK The file name is not added to the phone brand or model. Model name is only used for internal fit, compatibility tips and test records;Debug / Release Indicates build and signature use, not vendor version. `redmi9-debug` The suffix and device test directory are historical debug names, not independent products or update channels.

New models adapt to be delivered with existing ones; unverified capabilities do not claim full model support due to uniform packaging, should be in Agent Accurately state the limits in the detection.

No experimental adaptation was published:Redmi 9（lancelot / mt6768）Explicitly select call downlink port, match uplink native PCM format, and diagnostic system acquisition mute. Debug 129 + Shizuku 13.5.4 on confirm two-way audible;Debug 130 New carrier early media remains pending real acceptance.[Fit and Test Instructions](../docs/android-redmi9-pcm-adaptation.md).

No changes: Added to the front page pairing buttonAgent Automatic detection', display audio bridge capability, up and down PCM, Routing and fault corresponding formula direction. Idle, missing permissions, mute will not be directly judged as device incompatible; process online does not represent two-way call available. See [Inspection Rules and Real Acceptance Checklist](../docs/android-agent-audio-detection.md).

2026-10-31 Release Preparation:[Apps v0.9.8.20](../docs/releases/0.9.8.20.md), Android `0.9.8.20 (125)`, Matching iPhone build 152.Includes authentication gateway Push POST Allow rule correction; formal package with original signature, background reception and OEM Audio still needs to be authenticated. The old candidate notes below retain history.

iTamas is a unified Android app, not different from Samsung, Redmi or other vendor versions. Standalone uses a unified package name `com.itamas.standalone`, Version sequence and release package, built-in models adapt; Runtime selects audio path according to device capability, system version and verified model conditions. Users do not need to choose APK based on phone brand.

Application name, external version name and release APK file name do not include phone brand or model. Model name is only for internal fit, compatibility hints and test records; Debug/Release means build and sign use, not manufacturer version. `redmi9-debug` The suffix and device test directory are historical debug names, not independent products or update channels.

Additional model adaptations are delivered with existing ones; unverified capabilities do not claim full-model support for unified packaging, and restrictions should be accurately stated in Agent detection.

No experimental adaptations released: Redmi 9 (lancelot / mt6768) explicitly selects call downlink ports, matches uplink native PCM format, and diagnoses system acquisition mute. Users have confirmed two-way audible on Debug 129 + Shizuku 13.5.4; operator early media for Debug 130 is still pending on-device validation.[Fit and Test Instructions](../docs/android-redmi9-pcm-adaptation.md). 

No changes posted: ”Agent Auto Detection” was added to the front page pairing button, showing audio bridge capability, up and down PCM, routing and faulty recipe direction. Idle, permissions missing, mute will not be directly judged as device incompatible; process online does not represent two-way call available. See [Inspection Rules and Real Acceptance Checklist](../docs/android-agent-audio-detection.md). 

2026-10-31 Release Preparation:[Apps v0.9.8.20](../docs/releases/0.9.8.20.md), Android `0.9.8.20 (125)`,Support iPhone build 152. Includes authentication gateway Push POST to allow for rule correction; official package with original signature, background reception and OEM audio still need physical device verification. The old candidate notes below retain history.

Feedback is only supported by users who actively click uploads on the settings page, not automatic uploads. Client rejects non-manual triggers before collecting logs and entering the upload queue; Relay receiver also rejects non-manual feedback.[Manual feedback strategy](../docs/manual-feedback-policy.md). 

2026-10-20 Release:[Apps v0.9.8.8](../docs/releases/0.9.8.8.md), Android `0.9.8.8 (102)`. Recommended  Android 10–13 User upgrade; includes paired clock correction, dual card SMS/The card slot,KernelSU Root channel, private network segment and configurable port,VoBLE Mute Repair.Double  SIM, Root Two-way sound with the problem device remains to be measured; below the old candidate records are historical.

0.9.8.1 New app update entry: First install/upgrade launch show offline version description; ”Settings → About” can rewatch and check the new version of Standalone APK. Front office automatically checks up to once a day (failed and limited), separate from Linux Agent updates, does not download or install automatically, does not modify pairing or calling.[Illustrating and verifying boundaries](../docs/app-updates.md). 

No Android Candidate Released `0.9.8.1(94)`:Reserve the lowest non-zero volume policy; Fix the failure of acquisition resources when playback initialization failed, and the failure of closing events covered the original PCM, TXT increases the startup stage/error code/Exception category. The actual system failure reason and bidirectional sound of Huawei BLA-L29 Android 10 are still to be verified.[Processing and testing boundaries of three logs](../docs/android-pcm-startup-failures.md). 

No Android Candidate Released `0.9.8.1(93)`:For Zhenqing/TYH123U Android 13, avoid muted call flow when the downlink PCM, change to the lowest non-zero volume and keep the acquisition stream unmute; hang up to restore the original state, Samsung policy is unchanged. The lowest level is not completely silent.[Log basis, test and limit](../docs/zhenqing-android13-call-audio.md). 

This round version is [0.9.8(92)](../docs/releases/0.9.8.md), Recommended  Android 10–13 User Upgrade  Standalone. New device vest, certified Bluetooth call serial number query and repeat dial protection; both ends need to be updated. Official  APK Use existing certificates; do not uninstall clean data. 91 History and earlier versions. See release notes for multi-device, latest audio and background behavior.

Current Release:[0.9.7.2(91)](../docs/releases/0.9.7.2.md),Recommended for Android 10–13 users upgrade. Includes the following candidate changes, VoBLE decoded call ID attribution correction and Samsung minimum volume policy after switching on; the lowest level does not represent mute, 91 actual volume down and two-way voice effect still to be verified. Official APK uses original release certificates, cannot override debug packages for different certificates.

Workspace candidate build as `0.9.7.1 (86)`,Not released yet; build 81 is still the baseline for official release below. Candidates display version number and versionCode of the actual APK installed in Settings → About, and provide GitHub repository and release page entry.

Build 86 Bind Shizuku native call mute to a confirmed only remote call and ready PCM link instead of relying on the Remote Mute setting. VoWLAN/VoBLE/Standalone cloud takes over automatically mutes, returning to its original state when the call ends, link breaks, or service is destroyed; microphone and PCM gain are not modified. Bluetooth PCM interrupts but also releases silence when the control connection is still online.[Behavioral, Logging and Real Machine Acceptance Boundaries](../docs/remote-call-local-output-mute.md). 

build 85 Watch Wi-Fi changes in the background VoWLAN foreground service, merge network notification and re-release the broadcast, do not require Android interface, do not restart existing call socket for broadcast recovery; support to get the same IP after disconnection.[Same-net recovery mechanism and on-device validation boundary](../docs/vowlan-network-return.md). 

build 84 New remote call audio Watchdog: review system mute status every 2 seconds, bind confirmed remote call ID, check after limited fixes; ”Debug Diagnostics → Save Audio Watchdog TXT” saves redacted VERBOSE logs.[Safety Limits and Test Instructions](../docs/sms-deletion-audio-watchdog.md). 

Build 83 New[Manual IP+ Pair Port](../docs/manual-ip-pairing.md), can be paired via LAN or Tailscale IPv4 without relying on broadcast. Call control and PCM are still certified gateways for Android and Linux/Shell internal interfaces are not open. Real Tailscale acceptance has not been performed yet.

iTamas Android Standalone is the recommended Android deployment method: it merges the agent originally running on Android AVF Linux into the Android front office, creating a single APK. After installation, Linux Terminal, Debian, AVF Private Network,`airsim-installerd`No longer listen to the agent/installer. `8575`, `8576` Port.

**[Android 10–13 Fixed 0.9.7.1(81), recommended installation](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.7.1)**. Formal signature builds use the original certificate and package name, you can keep data overwrite upgrade; do not uninstall it first. The debug/resign version of other certificates cannot be directly overwritten. This version does not update Linux AVF Agent or Relay; iOS build 81 upload TestFlight via Xcode.

This fix for missing Java I/O and array conversion methods on legacy systems, does not mean that all Android 10–13/OEM audio adaptations have passed. Redmi Android 12 has retained data overlay installation, users confirm VoBLE pairing is normal, and feedback hangs up in this round of cloud calls UI is no longer recreated, sound is more stable; vivo Android 11 has been positioned reported but not reviewed, Android 10, 13, and realme has not been tested. See full range, signature and validation boundaries[Release Notes](../docs/releases/0.9.7.1-android10-13.md). 

Standalone Multiplexing [`android/phone-control-app`](../android/phone-control-app/README.md) the Telecom, SMS, VoWLAN, Matchmaking and Shizuku management code, and [`android/phone-audio-bridge`](../android/phone-audio-bridge/README.md) PCM bridge calls. Independent Manifest Use package name `com.itamas.standalone`So it can be installed side-by-side with the old AVF version; but only one app can hold the default phone role and Shizuku PCM session at the same time.

## Built-in capability

Relay device registration, 30-second heartbeat, WebSocket cloud command and HTTP fill-up;
- Android Telecom dialing, answering, rejecting, hanging up, DTMF and system SMS sending;
- Call Push, call lifecycle and single cloud PCM media orchestration;
- Cloud PCM Jitter Optimization decoupages capture/transmission, limits old voice backlog, and restarts media after WebSocket reconnection; see policy and on-device acceptance boundaries[Cloud PCM Jitter Processing](../docs/cloud-pcm-resilience.md); 
- VoWLAN local control and PCM link;
- VoBLE Bluetooth local control and encryption G.711 μ-law bidirectional audio link;
- Former Agent `/api/health`, `/api/android/status`, in-process compatibility layer of call and audio configuration interface;
- Xiaomi HyperOS default phone role boot, and set the default phone app via authorized Shizuku when the system role interface is not available;
- Non Samsung devices via Android `TYPE_TELEPHONY` The audio device selects the call up and down, and the Samsung device continues to use its voice TX routing.
- The default phone role offers a separate lock screen call interface and answer/reject notification action; you can hang up from the notification return interface during the call.

the VoWLAN `/api/calls/answer`, `/api/calls/reject`, `/api/calls/hangup` Accept the optional JSON `call_id`, the value should be `/api/calls/status` In the current call `id`. Only operate the call when carrying ID; refuse to execute when ID expires or mismatches, and no other call will be selected. Old clients without ID retain the current call compatible path.

## Automatic recovery of Relay device records after deletion

Device records on Relay may be deleted (Dashboard Delete Device Records, Bulk Cleanup or Daily Cleanup Offline Devices). After a heartbeat, command pull, or command channel receive HTTP 401, the built-in Agent will resubmit the same registration in the next round (`/v1/devices/register`No need to restart the app or re-pair:

- Only HTTP 401 triggers; 429, 5xx and disconnected retry.
- Re-register immediately for the first time; at least 1, 2, 4... minutes between the next two times, capped at 60 minutes; reset after any heartbeat. Re-registration requests fail not every round, but wait for the next window.
- Log events for `standalone_relay_reregister reason=unauthorized`Then came success. `standalone_relay_registration_synced`. 
- View the state, or simulate a 401 on a physical device (only adb/shell with DUMP permissions can call):

```sh
adb shell dumpsys activity service com.itamas.standalone/com.itamas.StandaloneAgentService
adb shell dumpsys activity service com.itamas.standalone/com.itamas.StandaloneAgentService simulate-unauthorized
```

Output as a line `relay_recovery pending=… resyncs=… delay_ms=… next_allowed_in_ms=…`. 

## Cloud call event rejected by Relay

Built-in Agent submits call status to Relay in sequence. When an event fails:

Relay returns 4xx (except 401, 408, 429) to indicate that it will not accept the event (call is over or expired, life cycle order is illegal, etc.), discard it immediately and continue processing later events.
- Off-grid, Timeout, 5xx, 401, 408, 429 Continue to try again, but the same event takes up to 60 seconds of the team’s first time, then discard, avoid blocking the hang-up and next call.
- When dropped, the cloud media session corresponding to the same Android call will still be closed (matched by Android call ID, no other pass will be turned off).
- Cloud sessions only accept events from their own Android phone. Outcalls start recording new Telecom calls before dialing, only new, matching numbers and unique calls are tied; even if it has ended or removed before the event queue is processed, create identity to clean up the session properly. `outgoing` Event claim ID. The observation window is 15 seconds, and records up to 64 calls, no guessing when over-limits or matches are ambiguous. A second call in a call waiting, or an event that was late to the previous call, does not submit to Relay, and does not end the current call. Repeated cloud dial commands still in cache return cache results, do not redial or rebuild an ended media session; this cache does not restart persistence across processes.
- Cloud Media Handshake Encounter  401 Keep the same descriptor and key, as per existing retries, each session from the first  401 Up to  60 Seconds, compatible  KV Deployment is temporarily invisible; successful handshake reset window. 5xx No extended window.410 And other  4xx(401, 408, 429 Except) Stop immediately. Retry not new  VoIP Push; after failure  Android Retain the session location while the call is still in place and released after the call ends. KV Delays can all be restored within the window.

Automation overwrites the actual media manager’s old event isolation, independent call attribution, duplicate dial cache, discard hang-up cleanup,401 Retry/Exhausted/A successful reset.Standalone Test Build Simultaneously  APK Run these tests; it does not mean that real caller, bidirectional audio, weak network or vendor system has been accepted. Relay Or post  APK. 

Log events:`standalone_call_event_retry`, `standalone_call_event_dropped`, `standalone_call_event_drop_failed`, `standalone_call_event_other_call`, `standalone_cloud_call_closed_unconfirmed`, `standalone_cloud_media_abandoned`. Retry, discard, and abandon reasons for return with exception type, HTTP status, and Relay (only letters, no numbers, etc.); local shutdown and abandon also `call_uuid`,easy to determine which cloud call is on.Close the call that was dropped event error. `standalone_call_event_drop_failed`The queue continues as usual.

## Cloud SMS is rejected by Relay

The built-in agent submits the SMS to Relay(`/v1/events/sms`), prioritize unfailing SMS. Queues are not actively discarded due to network disconnection, but local up to 512, no guarantee of unlimited backlog will be lost:

- Only Relay returns 400 and the body is clear. `invalid incoming SMS` In JSON error, this text message is marked as `cloud_rejected`(Not delivered), exit the cloud queue and continue to commit later in the same round. Unknown/Agent 400 is still retrying. SMS messages that are not locally confirmed are reserved for local reading, but are limited by storage capacity.
- Any other failures (5xx, 401, 409 ”iPhone not notified token yet”, 429, Cloudflare’s 403/404, network disconnection, timeout) do not give up: this round stops immediately, the entire queue is on command channel with the same set of cooling pauses (no response 3 seconds, up to 60 seconds; 429/5xx 15 seconds, up to 300 seconds; comply `Retry-After`The one that fails to back off for 5 seconds, double, up to 5 minutes; after the pause, submit an SMS that has never failed, so a bad text will not starve the back.
- SMS messages use a standalone serial task, commit up to 10 per round, not taking up heartbeat or HTTP command polling threads. Cooling starts when the request fails, not before sending.
- Shutting down the cloud, switching device identities or stopping service cancels SMS requests; old configurations can not continue to process subsequent SMS or tag delivery. Uncommitted pure local feature integrations must retain process-level Relay exit access, and cannot be replaced with this configuration check.
- When SMS center time is faster than native machine, change the current time before uploading (Relay rejects more than 5 minutes before time); de-numbering is not affected.
- SMS submission failure no longer puts the agent main loop in ”reconnecting”: heartbeat, command pull, and 401 will still trigger device record re-registration. Retry status is only in memory. App restarts from scratch.

Log events:`standalone_sms_upload_retry verdict=retry|stop attempt=… pause_ms=…`(`retry` The response to the response,`stop` not to mention) and `standalone_sms_upload_dropped`, all with exception type, HTTP status, and reason for Relay return, without sender, body, or SMS number.

## Run architecture

```text
iPhone / Apple Watch
        │  VoWLAN, VoBLE Or  Cloudflare Relay
        ▼
iTamas Android Standalone APK
        ├─ Built-in  Agent: Identity, heartbeat, command and media orchestration
        ├─ Telecom / SMS: Carrier Calls and SMS
        └─ Shizuku UserService: Calls  PCM Bridge
```

Shizuku remains the permission bridge needed to capture and inject system call audio. Standalone does not bypass Android/OEM security perimeters, nor is it a substitute for system emergency call capability.

Check Shizuku after system permission request ends when startup: No installation shows official download installation address (`https://shizuku.rikka.app/zh-hans/download/`) and the Download Shizuku button; Installed but not running provides “Open Shizuku”; Run but not authorized provides “Authorization.” Ready without prompting, up to one time per startup, return from the download page or Shizuku without repeating pop-ups; Optionally “later” continue into the app, but the unready audio bridge still doesn’t work. No silent download install or bypass system authorization.

## Build and Test

Compatible fixes also include:Remove `StringBuilder.isEmpty()`The code of URL `Charset` Heavy duty with `InputStream.nullInputStream()`;Android 10/11 Keep the selected SMS SIM through the old version of SMS factory, there is a fallback when the service is empty. Shizuku mutes the shell identity `AudioManager` Capability detection, read-back verification, and state recovery without relying on OEMs that may not be realized `cmd audio`The system fails explicitly when it refuses to mute, and cannot accept mute capability or JVM testing as a true two-way call.

The shared test and APK build includes the Android 11/12 Java API compatibility regression check, preventing log reads, permission lists, VoWLAN and Relay paths from referring to stream reads and array conversion overloads that did not exist on older systems. This check is for known issues and does not replace real-time startup and call acceptance for different Android versions.

Requires JDK 17, Android SDK Platform 35, Build Tools 35, and Python 3. Build scripts read by default `ANDROID_SDK_ROOT`;Use the Homebrew Android command-line tools path when not set.

```sh
./android-standalone/test.sh
./android-standalone/build.sh
```

The debug APK is output to:

```text
android-standalone/build/android/iTamas-Android-Standalone-debug.apk
```

Build a non-debugable formal signature APK:

```sh
AIRSIM_ANDROID_BUILD_VARIANT=release \
AIRSIM_ANDROID_KEYSTORE=/absolute/path/to/airsim-android-release.jks \
AIRSIM_ANDROID_KEY_ALIAS=airsim \
AIRSIM_ANDROID_KEYSTORE_PASSWORD='From the  Secret Store Inject' \
AIRSIM_ANDROID_KEY_PASSWORD='From the  Secret Store Inject' \
./android-standalone/build.sh
```

Formal APK output as `android-standalone/build/android/iTamas-Android-Standalone-release.apk`. Publish signature private keys and passwords must not be written to a repository, script, release or log; the previous version of the signature must be used when overwriting upgrades.

## Installation and First Configuration

1. Install the APK and start Shizuku; you usually need to restart Shizuku after wireless debugging restart.
2. Open iTamas Standalone, grant phone, SMS and notification permissions, and set it as the default phone app by page prompt. Select Authorize “Read SMS” as the bottom of your inbox: First authorization only records the current inbox location, then scan only new text messages; still receive via SMS broadcast when denied. Some install sources may not grant this permission due to Android Restricted Permissions policy.
   `Read phone status/No.` Permissions are used to display the SIM number in the iPhone’s paired agent list; iPhone displays ”No Number Not Provided” when the carrier does not write the native number or deny the number permission. Phone status permission is required to specify the default calling card.
3. When Xiaomi HyperOS cannot pop up the default phone selection page, first authorize iTamas in Shizuku and then let the app automatically execute system role settings; no need to manually run ADB commands.
4. **Shizuku 13.6.0 Exists PCM Launch Regression on HyperOS 3**:PCM child process starts repeatedly and exits, must use Shizuku 13.5.4 or wait for upstream repair. See more [Shizuku 13.6.0 PCM is back](../docs/shizuku-13.6.0-pcm-regression.md). 
5. Fill in your Relay address, device identification and pairing data on the Android page; when using your own Apple Bundle ID, Relay `ALLOWED_BUNDLE_ID` The APNs topic must be consistent.
6. iPhone and Android prioritize VoWLAN verification when they are on the same hotspot or LAN; then verify Relay remote mode.

### Default Calling Card (Dual / Multi-Card)

Select “Follow System Default” or an enabled SIM/eSIM in the Android iTamas Settings → Default Calling Card. The slot and carrier are provided by the system; the number is displayed only when authorized and provided by the carrier. Options are saved locally, retained after restarting or overwriting installation. BLE, VoWLAN, Relay and Android native dials use this setting, so there is no need for network card selection.

the iTamas system for use with Telecom `EXTRA_PHONE_ACCOUNT_HANDLE` This option is not automatically changed when the specified card is deactivated, removed, or phone status permissions are revoked. Emergency calls are still determined by the system’s secure routing and are not guaranteed.

### Configure VoBLE Bluetooth Mode

Device name and number after certification `device_info` The new iPhone settings page deletes the native record of a pairing device; online Bluetooth removal attempts to undo both credentials. If the old authentication is still saved, you can reset the pair in this APK’s VoBLE Authentication Configuration.

VoBLE is a standalone mode in the settings, and does not require VoWLAN to be created first, nor does it change existing VoWLAN/Relay configurations:

1. Android keeps iTamas Standalone as the default phone app, grants nearby devices/Bluetooth and notifications permissions, and confirms that Shizuku PCM audio bridge display is in operation.
2. Enable VoBLE on the Android status page; select Bluetooth Direct in iPhone iTamas settings, scan and select the target Android.
3. Confirm the pairing after checking the same shortcode on both ends. Long-term keys are only stored in Android Keystore and iOS Keychain, and should not be screenshotted, logged or written to logs.
4. After pairing, do one dial-out and one call-in, check answer, reject, hang-up, mute, speaker and DTMF respectively, then check bidirectional audio.

Bluetooth mode is controlled with G.711 μ-law 8 kHz mono audio via BLE GATT transfer control. Frames are encrypted using AES-256-GCM authentication. It does not use Relay, PushKit or cloud registration parameters, and does not provide Bluetooth PAN network sharing; iPhone Internet connection needs to be configured separately. Android PCM bridge, default phone role, and system Telecom are still required. `call_id`/generation, more than three seconds will end this media session, preventing the old package from entering the next call.

VoBLE dials up temps created by iPhone `call_id` Authority with Android Telecom Subsequent Release `call_id` Belongs to the same generation; Android only replaces ID, does not advance generation. This way media startup, DTMF and hang-up will not be misjudged as previous phone call `call_mismatch`. 

The ”VoBLE Authentication Configuration” on the settings page displays Bluetooth permissions, credentials and current session status. Normal unpairing is initiated by the iPhone through a certified control channel, and both ends are deleted; if one end is reloaded `already paired`, `peer is not paired` Or fail to reconnect authentication, you can clear old credentials locally on the Android page, then clear native credentials on iPhone and recheck six-digit security codes. Clearing does not modify VoWLAN or Relay configurations.

iOS is forced to exit the user does not guarantee background BLE call wake up; reopen iTamas will resume scanning. Apple Watch by iPhone CallKit/WatchConnectivity mirrors incoming calls and control status, does not directly connect to Android BLE, whether audio can cut to watch depends on iPhone/watchOS system routing.

Lock screen calls use a separate high-priority “iTamas Caller” notification channel; Android 14 and above may only display actionable banner notifications if the app’s full-screen incoming permission is turned off. This permission is controlled by system/user and cannot be bypassed by the App.

### Flashback Report

Standalone and AVF Bridge both save the most recent Java stack to the app’s private directory when an exception occurs unprocessed. Reports include App version, Android SDK, device model, thread, and exception stack, and desensitize phone numbers, tokens, passwords, and pair codes before writing and sharing; up to one report is limited to 48 KiB.

The next time you open the app, you will be prompted to “Last Flashback detected.” Users can choose to send, go to the “Debug” page to view the sending entry, or process it later. Send Flashback Report uses the Android system share panel and comes with up to 12 KiB of recent Redacted Debug logs; the app does not upload automatically.

Wireless debugging installation example:

```sh
adb connect DEVICE_IP:WIRELESS_ADB_PORT
adb install -r android-standalone/build/android/iTamas-Android-Standalone-debug.apk
```

The wireless debug address and port may change each time it is paired. Example values cannot be configured as fixed devices.

## Migrate from AVF Edition

Standalone uses a separate package name and does not automatically read local data from older AVF apps; relay, device ID, and pairing data are recorded before migration.
- Once you install and verify Standalone, make it the default phone app; don’t let two iTamas packages control the same call at the same time.
- Standalone stops the AVF Agent once it works properly. Deleting Debian/AVF data is a separate, destructive action and is not part of the APK installation process.
- When you need to go back, re-set the old app as the default phone app and restore the corresponding AVF Agent; both versions can be reserved on the device for fallback.

## Real Machine Acceptance

- Page shows that the built-in Agent, Relay and VoWLAN status is normal and does not depend on `8575/8576`; 
- Front desk service can be restored after Android reboot, Shizuku failed page gives clear prompts;
- iPhone can dial, answer, reject, hang up and send DTMF;
- Both Android and iPhone call audio are output from the intended device, not back to the Xiaomi native speaker;
- SMS sent results are based on the Android system receipt and confirmed by the recipient;
- Test the same-network VoWLAN and off-network Relay separately, without switching transmission paths during calls.
- Turn off Wi-Fi after selecting VoBLE separately, confirm dial-up, incall and two-way audio do not access Relay; verify same call recovery and timeout termination within three seconds.

Full project-level results, unconnected devices and failure scenarios are recorded in [VoBLE Real Machine Test Matrix](../docs/voble-real-device-test-matrix.md). 

## Not Released: VoBLE Broadcast Resumes (2026-10-19)

Bluetooth is turned off when the service starts, and the old implementation will not automatically restore GATT broadcast. `startService`; radio `onStartFailure` It also shuts down the server permanently. Now `VoBLEGatewayService` Listen `BluetoothAdapter.ACTION_STATE_CHANGED`: `STATE_ON` Re `gatt.start()`, `STATE_OFF` Shut down invalid server. Broadcast failure still closes the invalid server first, then press 2/4/8 seconds bounded retry 3 times, successfully or service restart reset; more than the number of records `voble_gatt_advertising_gave_up`. Log added `voble_bluetooth_on_restart_advertising`, `voble_gatt_advertising_retry_scheduled` With `voble_gatt_advertising_confirmed`No device name, address or key. The JVM GATT lifecycle regression passed; the official APK needs to be rebuilt with the original release keystore, this round is not installed, cannot be overwritten or uninstalled with debug package (pair data will be cleared).

## Secure borders

- Call PCM is only handled in memory and network, not down.
- The log must not contain a full text message, phone number, push token, pairing key or relay key;
- APK does not contain APNs private key, Cloudflare token, Android release private key, or Apple signature identity;
- This item is limited to [PolyForm Noncommercial License 1.0.0](../LICENSE) Allowed non-commercial use.
## Not Released: PCM Probe with Idle Log Repair (2026-10-19)

At idle `pcm_health ... bridge_listening pcm_initialized=false` It is the normal state of the bridge waiting for a call.Before `VoWLANGatewayService.portOpen()` TCP Probe will cause the bridge to create an AudioRecord/AudioTrack and read handshake, which is generated when the probe is closed `session_error/handshake_failed`,and may briefly occupy audio.Now bridge priori `AIRSIMPCM1` hello Rebuild endpoints; pure search to `ProbeClosed` Silently off. Idle health log down to status change/30s heartbeat, held per second on call with band `in_call`. The bridge test 65 items, the Android JVM passed. Note that with versionCode override installation may reuse old Shizuku daemon, the official upgrade should increment versionCode.

## Unreleased: Multiple SIM slot selection (2026-10-19)

Pair iPhone Available on Dial-up Page**This call**The SIM/PhoneAccount used:BLE `device_info` the VoWLAN `/v1/health` New `sim_slots`(id/label/number/default), BLE `dial` the VoWLAN `/api/calls/dial` Accept `sim_account`Android is through `DefaultCallAccount.dialExtras(context, simAccount)` Cover only this time `placeCall`,Do not modify the app’s global default calling card; card slot ID is only used to match Telecom handle, number is not written to log. iPhone only displays select button if more than one call-capable account. Currently Samsung only has one SIM account, the physical device does not display this button; AVF Go Agent and Cloud Relay commands have not been passed `sim_account`Will return the default card.

# Unpublished: Relay command routing

Added Agent-directed cloud commands in the workspace, evasive reset only after stable connection, and WSS/HTTP shared cooling; no change to normal heartbeat or local pathways.[Agreement and Upgrade Order](../docs/relay-agent-routing.md).Not installed or released this round build.
