# VoBLE Real Machine Test Matrix

Record of this article `VoBLE` Reproducible validation evidence of the branch. status indicates only items that have been explicitly executed in the table; unconnected devices and real calls that did not occur are not credited as passed.

## 2026-10-17 Local Dual Channel/Multi-Android Candidate (Unreleased)

| Project | This Round of Evidence |
| --- | --- |
| Two devices real coordination chain | Automation uses two independent TCP/HMAC test terminals to enter production Directory, API, Router, AppModel; A dial, B call/end, A hang up, and then select B dial through. Not two physical Android acceptance. |
| Device and Call Isolation | Same number / original ID, double transfer de-heavy, asynchronous lateness, UUID, media lease, notification revocation/click, idle caller reelection has automated coverage. |
| Recovery with credentials | Multi-peripheral recovery, deletion of single device, address change, expired authentication, command cancellation, permission/authentication isolation have automated coverage; real lock screen and RF recovery are not performed. |
| iOS XCTest | After reviewing the fix fresh run 239 items, 0 failed, command exit 0,`TEST EXECUTE SUCCEEDED`Overwrite mode exit, targeted SMS, source break, native late callback, Watch occupancy, history and source ACK, restore authentication, scan and cursor reset. Early end-of-end stuck runs are not considered successful; final run shuts down optional test diagnostics/coverage and does not restart service. |
| Android/AVF | Standalone and shared test passed; two APK builds and v3 check passed. Go full test passed; Linux Agent has not been deployed yet. There are still existing compile warnings. |
| iOS Archive / Installation | Complete unsigned Release archive after review, full/sideload IPA packaging, real-time Release build and deep/strict signature check. Main App `com.eric3u.airsim` Data override installed to iPhone Air; not TestFlight upload. |
| Single Pair Device Installation/Startup | Air main app survives with real-time active extension process; Flip7 SM-F766U Standalone retains data overwrites installation successfully, first install time unchanged, Activity starts successfully, VoWLAN/VoBLE foreground service running. Real pairing, dialing or texting was not removed. |
| Dual Android | Users are not sure that the second Android is not tested; two simultaneous connections, A calls, B calls, etc. Joint on-device validation is not performed. Two-way voice, controlled volume, lock screen recovery cannot be credited as this candidate has passed. |

The native emulator crashed at the CoreAudio RPC initialization. The existing service and emulator are kept, no restart, no modification of persistence preferences; XCTest process turns off background standby audio with temporary startup parameters. The background audio map was created when it was used; the audio stream complement frame case still uses real AVAudioEngine offline rendering (offline mode is enabled before connecting the audio map).

Flip7 Standalone logs are still Relay HTTP 500 after installation; the old AVF Bridge is running and retrying unreachable Linux interfaces. This round does not modify production Relay, deploy Linux, or stop user legacy components. The cloud/old AVF error is not credited to dual-channel acceptance success or failure; the selected device and channel must be confirmed before real phone testing.

There are no commits, push, release, TestFlight or production Relay updates for this round. Historical success feedback from earlier versions is not equal to the acceptance of the new multi-device candidate described above.

### 2026-10-18 VoWLAN Offline vs Dual Channel Call Identity Regression

- User feedback: VoWLAN pairing is offline, hang up the local / cloud not reachable; local dual channel call page flash back to dial interface, phone has been dialed out on Android but iPhone no sound. Flip7 logs confirm that Telecom is connected, PCM no client, bidirectional bytes are 0, can not be called voice success.
- The migration code does not read the existing global key when the old installation has no explicit default device; it still requires fresh nonce/identity HMAC proof to verify successful migration, and does not fall back when explicitly binding another device. Device directory, online status, dial button, channel label, current device, and audio address are uniformly used.
- Late old WLAN polling creates a second original call identity, interferes with Bluetooth ownership and system interface; only accepts the normal authentication call entry when belonging calls. Bluetooth ACK retains bounded event buffer when still a temporary operation ID.
- Four new regression and supplementary button/label assertions have failed re-pass evidence; latest set **243 items, 0 failed, command exit 0**. History ACK use cases are changed to wait for actual saving with two source ACKs, retain failed assertions, no longer assume native TCP is completed within a fixed 500 ms. No restart of test service or emulator.
- Fixed Air Release build, signature verification, data retention override installation and startup success; main app and live active extensions survive. Samsung log received from 00:29:21 `/api/calls/events`, It has been restored after one connection reset and multiple consecutive rounds of press approx  25 seconds to wait to return (00:30:16 To  00:31:58); This is evidence of actual subscription, not audio success. Two modes of real two-way speech and hang-up are still to be reviewed. Android No source code changes, not reinstalled; previously unsigned archive/IPA This section fix is not included and cannot be distributed as the latest repair package.

## Verify the baseline

- Date: 2026-10-13 (Asia/Shanghai)
- Baseline submission:`45ef904`,Document submission shall prevail.
- Xcode: 27.0(27A266a)
- iPhone Air: iPhone18,4, iOS 27.0 (24A437), Developer mode enabled, connected via LAN
- Android: Check this round `adb devices -l` For empty, neither Samsung nor Xiaomi is connected
Apple Watch: Both known devices are unavailable
Privacy: The record does not contain a phone number, text message content, pairing key, nonce, authentication tag, Push token or PCM

## Automation and Build

| Range | Command | The results | Product or Description |
| --- | --- | --- | --- |
| Android Bridge JVM | `./android/phone-control-app/test.sh` | By | core, NotificationUpdateGate, call repository all passed; overlay VoBLE protocol, authentication and PCM queue |
| Android Standalone integration | `./android-standalone/test.sh` | By | `BridgeUnitTests checks=47`,Subsequent completion of Standalone Bridge build/signature check |
| Android AVF Bridge APK | `./android/phone-control-app/build.sh` | By | `android/phone-control-app/build/android/iTamas-debug.apk`Apk v3 signature verification pass |
| Android Standalone APK | `./android-standalone/build.sh` | By | `android-standalone/build/android/iTamas-Android-Standalone-debug.apk`Apk v3 signature verification pass |
| iOS Compilation Test | `xcodebuild build-for-testing ... generic/platform=iOS Simulator CODE_SIGNING_ALLOWED=NO` | By | Both App and XCTest bundle successfully compiled |
| XCTest on iOS Runtime | `xcodebuild test ... iPhone Air,OS=27.0` | No complete end result formed | New lifecycle use cases passed in the run;CoreSimulator runner Then disappear/Restart, can’t claim the whole set passed. Previously  Task 6 Baseline was done  58 Item Passed |
| iPhoneOS unsigned build | `xcodebuild build ... generic/platform=iOS CODE_SIGNING_ALLOWED=NO` | By | The arm64 App, Live Activity, and Watch targets compiled successfully; this is local re-sign input, not equivalent to formal signature acceptance |

## Real Machine Installation and Function Matrix

| Equipment/Scenario | Status | Evidence or obstruction cause |
| --- | --- | --- |
| iPhone Air Override Installation (Retain Data) | By | Resign and override using the development description file `iTamas Diag`; `devicectl` Installed, started successfully, main process and Live Activity extension survive; no app data cleared |
| Samsung Standalone Cover Installation | Blocking | This Round `adb devices -l` No equipment, no installation performed or real phone calls |
| Samsung AVF Bridge + AVF PCM | Blocking | Samsung not connected; not verified Next session resolution after AVF address change |
| Xiaomi HyperOS Standalone | Blocking | Xiaomi is not connected |
| Apple Watch mirror incoming calls/stop ringing | Blocking | Watch unavailable |
| VoBLE dial-out/call-in with Wi-Fi off | Not executed | Requires Android and iPhone simultaneously online and real carrier calls occur |
| Two-way first pack audio, mute, speakers, DTMF | Not executed | Ditto |
| Same in three seconds. generation Recovery | Automation passed, physical device not executed | reducer/coordinator coverage; true BLE RF environment validation is still required |
| More than three seconds to terminate, error key, undo pairing | Automation passed, physical device not executed | Real UI and System Behavior Acceptance Still Required |
| 30 minute queue / memory stability | Not executed | Requires continuous real calls, prohibit replacing with analog results |

## Real Machine Acceptance Step

### Standalone

1. Use of `adb install -r android-standalone/build/android/iTamas-Android-Standalone-debug.apk` Overwrite installation and prohibits clearing of data.
2. Confirm default phone roles, nearby devices, notifications,Shizuku and  PCM The bridge is normal.
3. iPhone select ”Bluetooth Direct Connect”, both ends core the short code and confirm.
4. Close both ends  Wi-Fi, Relay Remain unavailable; perform dial-out and call-in respectively.
5. Record dial-up response, receive first audio frame, bidirectional audio, mute, speaker,DTMF, Android/iPhone The ends hang up, and  Watch Does it stop ringing.
6. Short break Bluetooth in calls less than three seconds, only the same is allowed `call_id`/generation resumes; disconnect for more than three seconds, should end the media and clean CallKit/live activity.
7. Running continuously  30 Minutes, Observe  GATT To send queue, drop packet,jitter, Memory and power; logs must not appear number or key.

### AVF PCM

1. Covering the installation  AVF Bridge, Confirm it with  Standalone Not holding the default phone role at the same time.
2. Complete a pass  VoBLE Two-way phone and record  AVF PCM Endpoints.
3. Restart AVF after the call, change the private address; the next call must resolve the new address.
4. Endpoints must not be switched in situ during active calls; address changes only apply to the next media session.

### Xiaomi and the Failure Scene

On HyperOS, itemize background restrictions, lock screen, error key, undo pairing, Relay not available, VPN on/off, Wi-Fi off, prompts after iOS forced exit, and Bluetooth permissions revoked. VoBLE mode must not deny local pairing or dialing because Relay/PushKit tokens are unavailable.

## 2026-10-13 Evening Bluetooth audio reproduction and repair

- Samsung SM-F766U has passed wireless ADB `<samsung-lan>:38137` Access, Standalone foreground service is normal; iPhone Air uses data retention `iTamas Diag`. 
- Fix the real Bluetooth callout before it arrived on Android Telecom’s `active`.PCM The downside continues to grow, with the upside appearing only briefly muted frames; this evidence cannot be counted as a two-way speech pass.
- Android `STREAM_VOICE_CALL` For mute, audio HAL is received `setVoiceVolume(0.0)` and `l_volume_voice=0.0`Therefore, you can’t judge actual listening by the app’s mute request log alone.
- iOS temporary call-out IDs no longer bind CallKit backend identities, only syncs once the Android authoritative call ID arrives. No more writing back temporary IDs or dropping connected calls back to a connection when dialing up later than a Telecom event.
- BLE audio sessions now differentiate CallKit from App self-activated, which is enabled after microphone authorization `playAndRecord/voiceChat`;Re-read CallKit’s actual activation status when the permission popup returns.
- 76 items of iOS XCTest passed, iPhoneOS built successfully; the repair version is covered, main process and live active extension survive. New engine run status, sound/play/drop count, no numbers, keys or audio content are recorded in debug log.
- Fixed two-way hearing, Samsung actual mute, real call in and lock screen scene still need physical device review, not yet credited as pass.

## 2026-10-13 Strong interference review after two-way audio

- The user real callout confirms that there is sound on both ends, but the interference is huge and cannot be credited as audio acceptance passes.
- iPhone Logs prove that the sound picking and playback engine is continuously running; approx. 36 Collect in seconds  1820 Frame, Schedule Play  1650 Frame, discard  1639 Frames. play count contains compensated frames and is not equal to receiving normal voice.
- New regression cases reproduce empty buffer continuous advance serial number, full buffer reject new speech, long notch repeat old speech; all three failed in old implementations.
- Playback to Audio Buffer to complete callback fill-up frame, up to 60 ms pre-set; Timing task only resumes after start or absence of frames, no longer as 20 ms audio clock. Disable old finish callback when stopped/new calls.
- Empty buffer stops advancing serial number and rebuffers; overflow retains last eight frames, longer notches skip out of date speech, replay detection collection bounded. 79 items iOS XCTest all through.
- Diagnosis records received, replayed, late, invalid, skipped, compensated frame count respectively; Android increases AudioTrack actual output device type log. Samsung VOICE_TX tag available still cannot separately prove that sound is fed to cellular uplink only.
- iPhoneOS compilation, re-sign verification, iPhone Air retention data coverage installation and launch through; main app and real-time active extension process survive. Samsung Standalone coverage install passed, Shizuku User Service and PCM bridge have been changed to new process and listen to localhost.
- Android Core, Notifications, Call Warehouse, 47 PCM bridge checks and Standalone tests passed; first parallel build interrupted due to native temporary disk shortage, serial rerun after iPhone build (existing SDK/JDK deprecation warning is still on).
- New version of listening, actual output routing and Samsung native mute still require real phone review; not replaced by unit testing.

## Subsequent Catton, Status and Repair Review

- User confirms Bluetooth sound on iPhone, but intermittently, call page still shows established link, clear pairing after need switch system Bluetooth.
- Samsung Actual  AudioTrack The device is  TYPE_TELEPHONY(18), Telephony Tx sink=true; Both ways  PCM Normal growth.iPhone Real machine cumulatively received  1901 Frames, no authentication errors, replay or late packet loss, play skip  83 Frames.
- `dataPlayedBack` Includes downstream Voice Processing I/O and playback device rendering latency; 60 ms bounded streaming queue `dataConsumed` Reframe. True AVAudioEngine Offline Render Regression Proof: Original callbacks cannot be reframed without device rendering, new callbacks can be triggered after data consumption. Data:[Apple Callback Instructions](https://developer.apple.com/documentation/avfaudio/avaudioplayernodecompletioncallbacktype/dataplayedback). 
- Call Status Press Lock Transfer to read the Bluetooth audio engine and subscribe to its status update, no longer representing whether BLE media is running in Wi-Fi Engine/Old Cloud Status.
- iOS waits for an old connection to re-scan or connect after it is cancelled, ignoring the old peripheral callback; native autoreconnect retains target peripheral rediscovery service. Android local clearance authentication closes owner GATT connection and frees up old subscriptions.
- Added iOS regression three old behaviors failed, changed the whole set of 82 items passed; Android revoke credentials shut down transfer regression also failed first, Standalone build and test passed. Actual new audio and rematching process is still pending.
- Data override installation has been retained at both ends: Samsung uses the updated wireless debug connection, iPhone Air resumes online after `devicectl` Installed successfully; no app or pairing data was deleted. The new log has been reattached, users still need to check call fluency and unpair.

## ”Not yet launched” after unpairing

- User’s feedback on subsequent acceptance iPhone Bluetooth Agent page says ”Not booted yet”. The physical device configuration is still bluetooth, Android logging clears pairing; not the user switches back to another connection mode.
- iOS `unpairCurrentPeer` Call only after removing both sides credentials `stop`The page does not appear, so `onAppear` No more scans will be started. Connection resets after unipaired pairing cancellation/clearance: Stop old session and start scanning before closed; new scan still waits for old GATT disconnect callbacks without bypassing previous round of cancellation barrier.
- Added regression capture of ”disconnect only, no scan” failure, after fixing all 83 iOS tests passed and iPhoneOS compiled. DEBUG logs enabled, status and wait cancel flags, not logging keys, security codes or numbers.
- The physical device left stopped after the installation, but stopped in connecting, and did not wait for old cancel callbacks; Android’s GATT service and connectable broadcasts still register normally. Cache peripheral connection no timeout, so added 8 second connection watchdog: connect timeout only cancels old connection, skips cache recovery and rescans after receiving cancellation callbacks; does not interrupt authenticating or ready, also overrides system native reconnection waiting.
- Timeout policy regression failed first, all 84 iOS tests and iPhoneOS builds passed; data coverage is retained to install iTamas Diag. Still need physical device log confirmation scan and security code authentication recovery, no audio cardton or rematch acceptance can be claimed.
- The physical device further captures the disconnection callback after the connection timeout is cancelled and waits for the barrier not to be released. New actual peripheral state observation: only release the barrier when the same old peripheral is disconnected, neither connecting/connected/disconnecting nor unrelated peripherals are released; up to 8 seconds of observation, still not released, shows clear errors rather than forcing an overlap connection.
- Disconnect status barrier regression failed first, all 85 iOS tests, iPhoneOS compilation and signature verification passed; new version retains data to install on iPhone Air again.
- The latest physical device log has been reached in turn connect_timeout → cancellation_finished → scanning → connecting → connected → authenticating; the system Bluetooth is not switched. The first authentication failed, then the in-app connection reset is scanned, connected, authenticated again, and finally entered ready. Verified link recovery and authentication are complete, but cannot be considered as call listening acceptance.
- Then received the real Bluetooth call log: engineRunning=true, accumulated received=1703, played=1676, captured=1685, replay/late/invalid/concealed are 0, skipped=23, dropped=9 in the second half of the period, the media engine stopped normally. Two-way audio data stream and end cleanup have physical device evidence; specific hearing sense and interface ”Bluetooth voice is connected” text still need to be confirmed by users.

## call_mismatch after pure bluetooth call

- When the user confirms that the new version of Bluetooth calls are normal, but when both ends turn off Wi-Fi and mobile data, only BLE is retained, call_mismatch pops up. This error cannot be interpreted as VoWLAN/Relay is not reachable or masked by turning on the network.
- Android’s current call ownership is emptied when the authoritative ended event is passed; the end/reject that arrives thereafter is considered call_mismatch. Now Idempotent confirmation of the same callID+generation final recorded, no Telecom calls, no next call; unknown identity and unauthenticated commands continue to reject.
- iOS may receive an end during the pending reply period. Old logic will still issue an end or pop a late error to the dial page. Ending is now only published when the same identity is still the current call; accepting late hangup is completed only if the identity has a certified final event, not masking the true error of the current call.
- Android regression overrides ended first-come, repeat end/reject, new call isolation, unknown identity and unauthenticated rejection, old implementation failure; iOS uses real call coordinator injection control transmission, reproduce late successful recovery of ending and late failure bounce error, two old implementations failed. Changed all 87 iOS tests with Android phone-control full set. Added DEBUG call status/command log does not record number, call ID or key.
- Standalone complete test and APK build, with retained data overlay installed to Flip7; iPhoneOS compilation, signature verification and iTamas Diag retained data overlay installed to Air successfully. Whether pure BLE hang-up poppers disappears is still pending physical device review after installation, no regression test is considered actual acceptance.

## Android Default Calling Card (Dual / Multi-Card)

- New Default Calling Card in Android settings: Follow system defaults or explicitly select an enabled cellular SIM/eSIM account. Use local private storage retention selection without modifying the system default calling/sms card, no Wi-Fi or Relay is required.
- VoBLE, Standalone VoWLAN/Relay, old AVF command entry and Android native dial-up uniform use selected `PhoneAccountHandle`.Recheck available accounts before dialing, specify card closure, removal or phone status permissions revoked return clear error, do not automatically change cards.
- Added 8 new JVM regressions, first verify that missing card selection failed, then implemented and passed: follow system by default, persistence, invalid card/undo permissions, filter deactivation and VoIP accounts, shared dial entry, optional number and metadata permissions, Android 29 compatibility, three cards and list order changes.
- Standalone full test/build and AVF Bridge APK build pass. Retain data overlay installed to Samsung Flip7 successfully; current lock screen, card selection page, dual card actual dial-out and default SMS card remain intact for on-device validation.

## Pairing Device Cleanup and Number Refresh After Card Change

- New device list and confirmation deletion under iPhone settings ”pair Samsung Phone”. History only stores device identity, name and agent type, no cache number; offline records are not treated as dialable routes.
- Remove native records and bindings that clear the device, and revoke corresponding BLE credentials; Device-level denial flag prevents old broadcasts, cloud status, or late responses from rejoining. Online BLE attempts remote unpair; offline deletion does not claim to have revoked Android/Relay end authorization. Other devices, calls, and SMS remain unchanged.
- BLE changed to from current broadcast connection, not directly restored with cache UUID; read after authentication `device_info`,check identity, the number is empty when the old VoWLAN/Relay number is not provided. VoWLAN current health check empty old empty value, old session late result cannot update deleted or restart found device.
- Standalone Heartbeat no longer uses the first registered number; Android current number corresponds to the app’s selected calling card or system default calling card. Deactivate, change and revoke permissions do not borrow another card number. Cloud heartbeat of old AVF Linux Agent still uses registration metadata and is not in this migration.
- Added 5 new iOS regressions, reproduce empty number retain old value, delete non-persistent, identity mismatch, delete broadcast still automatically reconnect and offline credentials not revoked, then fix; latest set **92 passed**,iPhoneOS compiles and diagnostic package signature verification pass. Offline revocation test retains real BLE controller and replaces only credential storage boundaries; unsigned Simulator has no Keychain entry (-34018), memory test is not called real Keychain acceptance.
- Android’s current SIM identity test failed first due to mis-selecting the first card. After repair, phone-control, Standalone full set and AVF Bridge APK build all passed. New version has reserved data installed into Flip7 and iPhone Air Air iTamas Diag; iPhone lock screen, boot was rejected by system (Locked), new list display, real card change and user device deleted after repairing is still pending real acceptance, not deleted real device record test.

### 2026-10-14 Diagnostic Package Start Flashback Complement Test

- Boot flashback after user unlocks; Air physical device `iTamas-2026-10-14-010451.ips` show DYLD terminates before entering business code because `iTamas.debug.dylib` Unsigned. Same Live Activity extension crashes as `iTamasLiveActivityExtension.debug.dylib` Unsigned, not a list of devices or historical data exception.
- Perform separate Debug dynamic libraries for old packages `codesign --verify --strict` All failed, confirm the root directory `--deep` Validation does not cover this omission. Re-sign all four embedded dynamic libraries (including two previews), verify one by one, then sign extensions and main apps; no business code changes, no data removal.
- Fixed version overwrites the installation successfully, Air console has performed the main app initialization and restore BLE `ready`;Interval review of the main app and real-time activity extension process is still alive. Users confirm that ”can open, list is normal”, device list real-time display accepted; actual card change and real-time deletion are still to be tested. The latest iOS full 92 tests passed (0 failed). See also ActivityKit `SessionCore.PermissionsError Code=3`, not describing startup fixes as real-time activity permissions issue is resolved.

## Shizuku Launch Check Popup

- Standalone shares boot check with AVF Bridge: After the system permissions process, press Uninstalled, Run, Unauthorized to provide official download, Open Manager, Authorization Entry, and Ready to popup. The current activity starts and configuration rebuilds prompts up to one time. External page returns to continue the original startup process, flashback report delays to the end of boot, avoid overlaying permissions or initialization prompts.
- New real start policy regression, initial implementation recurrence first `expected INSTALL but got NONE`;Overwrite three prompts, ready silence, background no consumption check, return no repeat and configuration rebuild no repeat. Complete phone-control, Standalone test and 47 audio bridge checks passed, two Debug APKs built and verified signature pass. Build still has existing Android API deprecation, Java serial and JDK native-access warnings, no compile errors.
- This round only generates APKs, does not override installing, uninstalling Shizuku or revoking Samsung’s authorization. Real-machine vision and operation acceptance of missing installed, unrunning, and unauthorized popups is still pending.

## Known Boundaries

### 2026-10-14 Compatible Risk Review Fix with This Pair Switch (Unreleased)

- Old package of Redmi Android 12 in VoBLE page cause `ByteArrayOutputStream.writeBytes` Missing crash; matchmaking/shard recombination, etc. Nine points changed to compatible write. VoBLE Front Desk Service failed when system limited and waited for foreground to try again. `IllegalStateException` Or permissions to revoke the app. After the signature repair package retains data overwrite installation, users confirm that pairing can be completed.
- Six subsequent review risks fixed: API 35 for Shizuku output `isEmpty`, URL Charset overload, SMS API 31 factory, PCM failed path airflow, AVF API 34 startup option, and old OEM none `cmd audio` Implementation. Official NewApi scans no longer report missing APIs for this round; full scans still retain four access diagnoses and three constant warnings, not claiming full lint full green.
- mute the identity of shell packets `AudioManager`Regression override system ignores mute, originally muted, repeat mute, unmute failed, unmute succeeded, but restore volume failed, the latter is no longer falsely muted. Test replaces platform audio boundary, does not change real phone call volume.
- Android Share and Standalone test pass, including API 29–35 SMS factory branch and empty service fallback (no SMS sent); 47 PCM bridge checks pass. AVF/Standalone Debug build pass; compilation still deprecated warnings.
- Used by Redmi `app_process` Load new build for Bluetooth sharding, encryption, service denial/retry, URL query/PCM failed cleanup/Shizuku output and audio backend read only check; URL decoding of old installed package is reproduced first `NoSuchMethodError`,candidate packets correspond to the path through. Only test packets are loaded here, does not mean that the new candidate APK has overridden the installation or completed real call, SMS acceptance. MIUI shell Context initialization prints the diagnosis of missing theme configuration of the system, but the read-only check finally passes.
- iOS“Pair Android Phones adds local switches that only control this pairing; no global mode.ON No cloud credentials read, only write  VoWLAN; OFF Clear failure when credentials are lacking. matchmaking waits on the way  Agent End of write and block new writes to prevent late cloud  POST Overwrite local configuration. Automatic synchronization recognition of local  Agent, Other Global  Relay token Refresh does not therefore turn off.97 the item  iOS Test Passed; This Round Has Not Covered Installation  iPhone The acceptance interface.
- Release continues to be paused; no commit, push, GitHub Release or TestFlight updates. Android 10/11/13, other OEMs, real mute and volume recovery, real two-way calls, and Apple Watch still require physical device verification.

### 2026-10-14 Android 11/12 Launch Compatibility Fix (No Hot Fix Released)

- Xiaomi M2004J19C (Android API 31) physical device and user-supplied vivo V2111A (API 30, report annotated old version 0.1.0) stack are positioned to `BridgeLog.readFile` the `ByteArrayOutputStream.toString(Charset)`,not paired data corruption.Report content and user ID are not written to the repository.
- Seven log/report/HTTP/WS decoding to compatible constructor; Four VoWLAN/WS/cloud PCM fixed length reading to `DataInputStream.readFully`. Short READY frame still rejected, do not consume subsequent PCMs. Bytecode regression check failed on the old implementation first and passed after change; real diagnostic file UTF-8 read and write, Android share and Standalone full set, 47 audio bridge check passed.
- First fix for the charter boot continues to be exposed `RuntimePermissionPolicy` the `List.toArray(IntFunction)` Not available. Add a new method reference check to reproduce two failures first, then change the `toArray(new String[0])`;Full test with Standalone formal signature build passed.
- With the official release certificate retention data coverage installed to Xiaomi successfully, after cold start PID 11266 survives multiple checks, enter MIUI permission application page; built-in agent and VoWLAN services have been created. After permission selection of front page/pair, vivo physical device, actual call still to be accepted.

### 2026-10-14 Apps v0.9.7 Release Check

- Submit from source code `8bce6ac` Build, Android/iOS version unified to `0.9.7 (80)`The Independent Linux Agent `0.4.6`No new workflow, no main merge.
- iOS 92 XCTest, Android Share/Standalone full set, 47 PCM bridge checks, Go Agent/installer, AVF Debian package tests, Relay 46 and syntax checks all passed.
AVF and Standalone Release APK`debuggable=false`,the certificate SHA-256 is consistent with v0.9.6. Two sets of iPhoneOS Release archive successfully, the official main App, Watch and Live Activity nested signature verification passed; Xcode re-signed when distributed by App Store.
- This public IPA is a release build without signature/descript file, not multiplexed with Debug diagnostics. Official TestFlight upload status is Xcode return, and archive success is not called upload or audited.
- No real carrier calls or user pair data were added in this round; previous results and pending acceptance boundaries remain.

- VoBLE is a standalone mode, not a VoWLAN dependency; no prompt drift between VoBLE, VoWLAN and Relay after one call is established.
- BLE only hosts iTamas control and audio, does not implement Bluetooth PAN network sharing from Android to iPhone.
- Audio is G.711 μ-law 8 kHz mono, controls and media are AES-256-GCM certified; PCM is only processed in memory.
- BLE background wake-up is not guaranteed after iOS users force exit the app. CallKit can be used for local Bluetooth calling, but local mode does not rely on PushKit.
- Apple Watch uses the iPhone’s CallKit/WatchConnectivity status with system audio routing, not a direct BLE audio link from Watch to Android.
- Automated testing is not a substitute for Samsung, Xiaomi, iPhone and Watch combined live phone acceptance.

### 2026-10-19 BLE Discovery Recovery (Unreleased)

- User feedback Bluetooth mode has been stopped at ”Finding” and can’t find Android. Read-only check: iPhone binding `android-d213…3846d9`the local area network mDNS TXT `agent_id` Similarly, Android is online; on the same day VoWLAN multiple ”authentication failures”, indicating that the VoWLAN key saved by iPhone has expired and is a separate credential issue.
- iOS Shared Radio Added `rearmScan()`:Background recovery, re-enter matchmaking or mode switching even when `scanning` True is also re-released `scanForPeripherals`;1 second timestamp limit to avoid repeat starts. Added `voble-radio` Verbose events record number of scans/power/discoveries, do not record device identity.
- Android `VoBLEGatewayService` Listen `ACTION_STATE_CHANGED`, Restart broadcast when Bluetooth is turned on, release failure when closed  GATT server; Broadcast Fail Press  2/4/8 Second bounded retry  3 Second.GATT Lifecycle Regression Adds Success/Failure Callback Assertion.
- Validation: Android `phone-control-app/test.sh` Full size of iOS **281 items, 0 failed and exited 0**. iOS Release build **96** Use the native installation configuration to retain data overlay installed to iPhone Air (Apple Development/sandbox); device lock screen after installation, boot and real discovery did not get a receipt.
- Android only generates debug APK; official package installed `CN=iTamas Release` Certificate, debug package cannot be overwritten. Official Android update requires original release keystore; real BLE discovery, SAS certification, dial-up and bidirectional audio are still pending on two physical devices.
- **19:25 Real Machine Addition**:Samsung has installed the same certificate debug build 95 (overwrite build 94, data retention).Android log appears `voble_gatt_service_ready` / `voble_gatt_advertising_ready`, `dumpsys bluetooth_manager` Display active broadcast; iPhone build 96 same second `PEER_DISCOVERED`(RSSI −42). 19:26 The BLE dial on the device is accepted by Android and entered active, the media engine runs, receives the downlink frame 91→226; output Speaker, input built-in microphone. No acoustic/bidirectional quality acceptance,`dropped_frames` 17→108 Growth, need to review; Bluetooth switch recovery path not triggered in physical device.
- **19:30 Catton Returns to Fix**:The Old Version `connect` The Ex Will `stopScan`,Multi-device sharing Radio continuously scans during calls, crowding BLE throughput. Now any session `audio.running` Scan is paused, call is resumed; re-arm interval changed to 10 seconds. Added `testMediaPauseStopsSharedScanAndResumesWhenAudioEnds`; the full amount **282 and 0 failure**;build 97 has reserved data installed and started.
- **19:31 Retest**: `SCAN_PAUSED_MEDIA` Triggered, but speaker calls `dropped_frames` Still 13→54→95→139 (approx. 7 seconds); Previously only 5 on the speakerphone, 108/139. Frame loss is highly correlated with Speaker routing and scanning is not the only reason.
- Non-debuggable optimized APK built with the same Debug certificate and overwrite installation (data retention) to exclude debug build performance factors; ads and foreground services are fine. Audio/Speaker A/B, Long Calls and Two-Way sound quality are still to be reviewed.
- **User Positioning**: Carton’s analog Bluetooth touchpad running in the background takes up the BLE channel and disappears after shutdown; not the only reason for iTamas scanning or audio pipeline. Pause scan is reserved for restoring old ”Stop After Connection” regression repair; close external BLE device and need to rerun a call to record `dropped_frames` With the sense of hearing.
- **Paired Check Code Delay**: `pendingSAS` Changes are not forwarded from central controller to Hub/AppModel, view changes only on next click `selectedPeripheralID` When redrawing, the six-digit code will be displayed by clicking the device again. Hub now forwards the selected controller `objectWillChange`;New return, full amount **283 and 0 failure**;build 98 installed. Real pairings are still to be checked.
- **Call Path Review Fix**:Filter unverified peer, bound offline device no longer shows another as current; Local caller turns to reminder during cloud call; Answer fails to release media/registry and restore ringing page; Direct dial failed to clear pending; BLE start_media only retry once for disconnected/notReady; Cloud caller no longer starts local browsing unnecessarily. **286 items and 0 failure**; build **100** Data is installed and started. Real machine trace can be seen with BLE scan/discovery (8–9 peers in the same environment); overwrite the installation trace record 21:03:56 ended an outgoing cloud call, probably the installation was terminated, not recorded as acceptance.
- **PCM Probe False Alarm**: `VoWLANGatewayService.portOpen()` Nude TCP Probing is used as a client, bridge build audio endpoints and read handshake →`handshake_failed`, and may preempt audio briefly. Fix to read hello first and build endpoints;`ProbeClosed` Silently closed. Idle health log down to status change/30s, per second on call with `in_call`.Bridge single test 65 items, Android JVM passed; APK installed; no call check.
- **Spirit Island Dual Channel Online**:The original offline judgment only looks at USB local control/cloud; USB disconnection under dual channel, but VoBLE/VoWLAN online will false positives. Now included in the current agent’s `vowlanOnline`/`bluetoothOnline`,Ren all the way up to standby; Offline copy changed to ”Agent Offline”, Standby / Caller / Topper changed to Agent copy. 2 new regressions,**291 and 0 failed**Build 103 is installed.
- **Multiple SIM slot selection**Report on Android `sim_slots`(BLE `device_info` / VoWLAN `/v1/health`), dial carry `sim_account`the iOS in >1 slot on the current device card `simcard.2` menu, show tab with number and remember selection.iOS **289 items and 0 failure**;Android JVM and Standalone build through;build 102 installed. Currently Samsung only has a call-capable account, select button is not displayed in physical device, dual SIM/eSIM acceptance is pending; AVF/Cloud has not passed this field.
- **Bluetooth PCM Status Display**Original call page `vobleAudio.running` Judge, may read a non-call session, causing the engine to run and still show ”Building Bluetooth Voice Link”. Now press call attribution session `audio.running`/`media.isRunning`(and fall back to check all BLE sessions) judgment; connection shows green ”Bluetooth PCM link connected”, unconnected stays orange. Full amount **287 and 0 failed**Build 101 to be installed.
- **21:00 Bluetooth turn off the physical device**: `cmd bluetooth_manager disable/enable` Android Broadcast with a new Advertising ID **21:00:54** Reboot, iPhone in the same second `PEER_DISCOVERED`(RSSI −56), the Samsung notification is followed by ”certified iPhone connected”. Broadcast recovery, iPhone reconnection, and authentication were passed; no calls were made in this window. Answer failed, cloud concurrency and dual Android alerts are still to be verified.
