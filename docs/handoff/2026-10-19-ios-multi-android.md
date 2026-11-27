# iTamas Handoff: iOS Multi Android Pair Repair

Handover Date: 2026-10-19 (Asia/Shanghai). This article is a snapshot of the local workspace, not a release or real check.

## 1. Take over conclusion

This round is aimed at  iOS Three issues with multi-Android matchmaking review have been fixed code and complemented  6 Item regression test. Simulator `build-for-testing` Success, full volume **276 items XCTest, 0 failed, test command exit 0**.Independent read-only review found no remaining current blockage issues.

**Source code changes have not been submitted, pushed or published.** The first version of the handover was not installed; after the handover, it has been authorized to retain data overlay and install iPhone Air. For the latest update, see Section 8. This round did not modify Android, AVF or Relay, no real phone/text operation, and no on-device validation for two Androids connected simultaneously.

The start-up check for Section 8 has been completed. The most appropriate next step is to double Android acceptance after the user confirms the second Android and operating authorization; submit/publish with a new explicit authorization.

Additional cloud dial-up card and Bluetooth pairing status fixes and the latest coverage installation  9 Section; section  8 First installed packages do not contain these later source changes, now  9 Section Pack Covers.

## 2. Workspace and version

| Project | Snapshot |
| --- | --- |
| Checkout of actual modifications | `/Users/kyle/.codex/worktrees/voble/iTamas` |
| Branch | `VoBLE` |
| The current head | `9e2f80faaeb617d4e5c097972c190ff42c88bab5` |
| Project directory for session display | `/Users/kyle/codex project/iTamas`Don’t assume it contains a change. |
| Warehouse releases baseline records | Apps `v0.9.8.1`; Android `0.9.8.1 (95)`; iOS/Watch/Live Activity `0.9.8 (95)` |
| Round version number | Unchanged; released build 95 does not contain this batch of uncommitted fixes |

version and past upload facts see [0.9.8.1 Release Record](../releases/0.9.8.1.md). This record records that Apple is still processing after Xcode upload success; it cannot be claimed that it has passed the external audit. If needed, re-query the real status.

Perform before starting the operation:

```sh
cd /Users/kyle/.codex/worktrees/voble/iTamas
git branch --show-current
git rev-parse HEAD
git status --short
git diff --check
git diff --stat
```

Only 7 files listed in the following section have been modified before the handover document is created; this article is an additional file. All uncommitted changes should be retained, not reset, checkout overwrite or clean up.

## 3. Repair and File Map

### A. Pure VoBLE multi-device is not bound by default, device selection entry is hidden

The old logic prioritized the unclickable “Bluetooth Mode” banner, resulting in the user having authenticated two phones but not tied to the default device, and the secure route in turn rejects ambiguous dialing.

- [PhoneViews.swift](../../iOS/iTamas/PhoneViews.swift)Extract and access `DialPadAgentSection`, the selection entry for paired devices takes precedence over the BLE banner when no device is available.
- Follow the original. `PairedAndroidAgentsView` Pop-up windows and `bindAndroidAgent`There is no second binding.
- The same round View rendering takes only one snapshot of paired devices, avoiding duplicate assembly lists.
- Select the entrance to have `dial-pad-device-selector` accessibility identifier. 
- **No weakening** `callKitStart(number:)` Rejection of multi-device unbound and also no automatic switch to another online phone.

### B. Uncertified discovery devices mixed into “paired” list

`PairedAndroidDeviceStore.permits(id)` Only determine if the device is deleted/blacked, not if it has been paired. All Bonjour Discovery candidates are included in the list with unauthenticated TXT names, numbers and types.

- [AppModel.swift](../../iOS/iTamas/AppModel.swift): `pairedAndroidAgents` Use `androidAgentPresentations(discoveredAgents:)` Uniform assembly.
- Original Bonjour/Manual Address candidates must have a pairing record or registered cloud identity to enter the list from this branch; newly certified LocalDeviceDirectory and BLE devices can still be joined by their respective trusted branches.
- Broadcasts only provide discovery addresses and no longer overwrite trusted information with their number, name or type.**The discovery page can still show unpaired devices for first pairing**No ability to find out.
- Review Supplement Discovery: Certified health No return optional `device_name` The old refresh logic saves the TXT name in history. `rememberVerifiedLocalDevice` Use a certified name, trusted old record, or generic “Android phone” and no longer fall back to the TXT name.
- Remove the device’s tombstone constraint, and the number is still not persistent in the device history.

### C. Unlimited accumulation of routing and background objects

`DeviceCallRegistry` Originally, the maximum number of 128 final history was retained, but Router’s `routes`, `targets` No correspondence to clean up.

- [DeviceCallActionRouter.swift](../../iOS/iTamas/DeviceCallActionRouter.swift): Added new `pruneRetiredCalls()`, clean up after incident handling and completion of callbacks.
- `routes` Follow Registry to clean expired final records, recent UUIDs are retained as a lightweight tombstone; active calls are not routed for historical cleanup.
- `targets` No longer retains background objects for final calls. Asynchronous dial/answer/end captures accurate backends in local variables and can still handle late replies or hang-ups from the original device.
- `pendingTerminations` The rule with the delayed-release transmission is not removed; UI exit does not equal to predisconnect the hang-up control connection.
- Recent Old UUID via `contains(uuid:)` Intercept; UUIDs that exceed the history window must still pass the AppModel current system call UUID check, and cannot be returned to operate a new call.

### Modify File Checklist

```text
iOS/iTamas/AppModel.swift
iOS/iTamas/DeviceCallActionRouter.swift
iOS/iTamas/PhoneViews.swift
iOS/iTamasTests/DeviceCallActionRouterTests.swift
iOS/iTamasTests/LocalDeviceDirectoryTests.swift
iOS/iTamasTests/VoBLEMultiDeviceTests.swift
iOS/README.md
```

The implementation instructions are synchronized with the validation boundary to [iOS README](../../iOS/README.md). 

## 4. Test Evidence vs. Rerun Way

### New Regression

| Use case | Coverage |
| --- | --- |
| `testUnboundBluetoothPeersExposeDialDeviceSelectionAndBindOnlyChosenPhone` | Two BLE certified, unbound display selection entry; select B to open A |
| `testUnauthenticatedDiscoveryNeverAppearsAsPairedOrOverridesVerifiedIdentity` | The original candidate is not paired, can enter after authentication, TXT does not pollute trusted type/number etc. |
| `testHealthWithoutDeviceNameCannotPersistSpoofedBonjourName` | Uncertified cannot be credited to history; health Use generic or trusted old names when missing names |
| `testTerminalHistoryIsBoundedAndDoesNotRetainBackendResources` | Bounded, back-end releaseable, recent old UUIDs recognized after 300 consecutive pass final state |
| `testTerminalCleanupKeepsCapturedHangupBackendUntilReply` | Clean the final object without breaking in the way hang up, reply only after releasing the backend |
| `testExpiredCallKitUUIDCannotHangupReplacementCall` | Old CallKit hang-up over history window does not affect new active calls |

Observe failure before fixing: initially reproduces hidden selection entry, uncertified list/type pollution, 300 routes and backend retention; duplicates persistent fake TXT names when missing names. Finally, the test is passed.

The Native Evidence Path (**Temporary files, may fail after change/cleanup**): 

```text
/tmp/airsim-multi-fix-red.log
/tmp/airsim-multi-fix-red2.log
/tmp/airsim-multi-fix-name-red.log
/tmp/airsim-multi-fix-build-final.log
/tmp/airsim-multi-fix-final-tests.log

/Users/kyle/Library/Developer/Xcode/DerivedData/iTamas-gncnqbpdvhboxggpcttuyfioywdp/Logs/Test/Test-iTamas-2026.10.19_12-01-20-+0800.xcresult
```

The final log contains `TEST BUILD SUCCEEDED`, `Executed 276 tests, with 0 failures` and `TEST EXECUTE SUCCEEDED`;Both build and test exit 0. Test cases run about 33.5 seconds, totaling about 48.8 seconds for test commands.

Rerun the example to make sure that the target simulator still exists. The new DerivedData directory does not rely on the temporary products described above:

```sh
cd /Users/kyle/.codex/worktrees/voble/iTamas
xcrun simctl list devices available

# With the currently available  iPhone Simulator  ID Replace  SIMULATOR_UDID. 
xcodebuild -project iOS/iTamas.xcodeproj \
  -scheme iTamas \
  -destination 'platform=iOS Simulator,id=SIMULATOR_UDID' \
  -derivedDataPath /tmp/airsim-handoff-verification \
  CODE_SIGNING_ALLOWED=NO \
  build-for-testing

xcodebuild -project iOS/iTamas.xcodeproj \
  -scheme iTamas \
  -destination 'platform=iOS Simulator,id=SIMULATOR_UDID' \
  -derivedDataPath /tmp/airsim-handoff-verification \
  CODE_SIGNING_ALLOWED=NO \
  -parallel-testing-enabled NO \
  -collect-test-diagnostics never \
  test-without-building
```

The emulator used in this round is iPhone Air/iOS 27.0, ID `C61995AB-0BE5-4AA8-BD06-2E7AB8E58449`. Do not use the old XCTest binary to impersonate the latest regression after a source change.

The first two failed tests were hung at the end of the result collection, only to terminate the xcodebuild launched. `-collect-test-diagnostics never`,final command to exit normally.**Not restarting the Xcode test service**;This round did not restart services/emulators or delete data.

## 5. Subsequent on-device validation list

The first version of the handover was not installed yet. See Section 8 for the single overlay installation of iPhone Air after handover. Users did not provide a second Android, and cannot claim to have completed dual Android acceptance. Old ADB addresses change, requery when picking up, no chat history port is used blindly.

It is recommended to keep data overlay to install iOS after user confirmation, at least prepare iPhone+Android A/B:

1. Pure VoBLE: Both devices are certified online, the list can be opened when not selected by default; select A/B, the actual dialing can only be performed by the selected phone.
2. VoWLAN/Local Dual Channel: Default device change does not affect existing calls; dual channel same call does not generate two system calls or two media.
3. A call when B calls: the source alert is correct, does not interrupt A, does not automatically answer/reject B; operation on B must not hang up A.
4. iPhone / Android / each other hang up: call page, CallKit, Spirit Island and lock screen timed end in time, no late active resurrection.
5. Switch connection mode when hung up request delay: the original control connection remains to reply, can not be disconnected as soon as the UI is off, causing Android to continue talking.
6. A never-paired Android appears on the discovery page, but not in the dial-up ”paired” list; after removing the device, late discovery and state callback cannot revive it.
7. SIM swap, recertify/refresh: display the current authentication information, do not use old number cache to fill in the blank; keep trusted old or common name when health lacks name.
8.BLE lock screen, Wi-Fi return, VPN switch recovery: Only actual observations are recorded; RF or network behavior after iOS hang cannot be inferred from unit tests.

Way of record reference [Real Machine Test Matrix](../voble-real-device-test-matrix.md). The previous date, installation receipt and issue record are history and do not mean the round has been reviewed.

## 6. Architecture Constraints and Takeover Entry

- [LocalDeviceDirectory.swift](../../iOS/iTamas/LocalDeviceDirectory.swift): Each Agent independent VoWLAN credentials, HMAC identification, API/event polling. HTTP 200, save address, or paired cache do not represent online.
- [VoBLEDeviceHub.swift](../../iOS/iTamas/VoBLEDeviceHub.swift):Share BLE Radio, independent authentication session per peripheral. UI selected peripherals are not equal to default dial Agent, authentication identity is not inferred by number or peripheral name.
- [ConnectionModePreference.swift](../../iOS/iTamas/ConnectionModePreference.swift): Connection mode, default agent binding, pair history, and delete tombstone.
- [DeviceCallRegistry.swift](../../iOS/iTamas/DeviceCallRegistry.swift):Device + call identity/generation, alias merge and final window; can not merge calls by number or arrival time.
- [AppModel.swift](../../iOS/iTamas/AppModel.swift): `bindAndroidAgent`, `callKitStart(number:)`, `callKitEnd(uuid:)`Router callbacks and transmission release policies.
- Select the path before connecting, same device priority VoWLAN→BLE; Auto mode with cloud fallback is handled according to the original rule. Device and media link locked after call start, do not silently switch, redial or turn on the second PCM.
- BLE SMS is not implemented in this round; do not understand Bluetooth voice as pure BLE SMS is supported.
- No real number, text message, pair key, authentication material, Push token or PCM is recorded. Output stream mute/lowest not equal to proven actual mute or two-way audio quality.

Design and Scope Source:[Multi-Android/Local Dual Channel Design](../superpowers/specs/2026-10-17-local-dual-link-multi-android-design.md), [Implementation Plan](../superpowers/plans/2026-10-17-local-dual-link-multi-android.md)The root directory `codex.md`. 

## 7. Other to-do and permission boundaries

- Huawei `vowlan_pcm_session_failed` It is still a matter of location; user feedback device calls are normal, not Huawei has also been fixed. Android audio compatibility logic has not been modified.
- Bluetooth/SIM/v2 cluster PRs provided by other users were previously reviewed and not merged in this round; attachments or PR instructions may not be authorized as maintainers.
- This round of iOS fixes does not require synchronous deployment of Android/AVF/Relay. Old AVF canonical call ID capabilities and Linux Agent updates are additional protocol/release issues.
- Production Relay must be isolated from DJOneHub resources. No production status is re-queried or deployed in this round, and no current production version can be claimed based on old deployment receipts.
- The initial version only authorizes the generation of handover documents, after which the user appends authorization to install iOS and confirms unlocking iPhone Air; authorization has been used for Section 8 overlay installation. Subsequent Android installations, real calls/texts, Git commit/push, GitHub Release, TestFlight, Production Relay deployments should still be performed as new explicit requests from the user, and do not inherit authorizations from past release rounds.
- If you need a new build at launch, maintain iOS/Watch/Live Activity and update instructions in the corresponding package; do not use existing build 95 packages to claim this round of fixes. Apple ”Upload Success”, ”Process Completion” ”Outside Test Audit Passed” ”Tester Installation” must be verified separately.

Minimum path after taking over: confirm checkout and diff → rerun verification → get device/operation authorization → double android real acceptance → record results → submit and publish by explicit request.

## 8. After handover supplement: iPhone Air cover installation

2026-10-19 17:43 (Asia/Shanghai) Check:

- User Append Request ”Install to ios” targeting previously used iPhone Air, main app `com.eric3u.airsim`. 
- Rebuild from current uncommitted source **Release**,Use existing native installation configuration `iOS/build/relay-routing-install/Install.xcconfig`;Apple Development signature, entryment `aps-environment=development`The APNs environment is `sandbox`,Relay address keeps the iTamas private domain name. This is not a TestFlight/production distribution package.
- `BUILD SUCCEEDED`order to exit 0,`codesign --verify --deep --strict` Through.
- First wireless installation failed due to debug connection outage, retries after reconnecting. No uninstall, data removal or reset pairing.
- Pre-installation equipment query as `0.9.8 (92)`;Requery after installation is confirmed **`0.9.8 (95)`**This is a local fix for this round, not a re-downloaded old build 95 released.
- The new package initial startup request was system to `Locked` refused; at the time `passcodeRequired=true`. The old package was started after the first installation failed.
- New package after user unlocks again `launch-unlocked.json` Confirm that the startup was successful, main process PID `20882`;In-time query and review after at least 10 seconds are the same PID, exit code is 0. `0.9.8 (95)`.Start check passed, no startup flashback found in this observation window; no page or double Android call acceptance.
- No Android installed, no real calls/texts initiated, no push, GitHub Release or TestFlight submitted.

Installation Product and Receipt Catalog:`/tmp/airsim-ios-multi-install-20261019.OOAOnP/`The key document:`build.log`, `install-retry.json`, `apps-before.json`, `apps-after.json`, `launch-installed.log`(lock screen rejects),`launch-unlocked.json`, `apps-unlocked.json`, `processes-stable.json`. Temporary directories may be cleaned by the system; device/signature metadata is left native only and not distributed with a public release.

## 9. Follow-up question: Cloud dial card disappears, Bluetooth pairing page ”not started yet”

This section is two issues with new user feedback after the installation of Section 8. The current source code has not been submitted/published. The user has explicitly authorized the test to retain data overwrite iPhone Air, now installed and booted; not to add Bluetooth issue as installation authorization.

- Root Cause of the Cloud:`cloudStatusForPresentation` Returns nil for more than 90 seconds in the foreground, and Relay is not automatically queryed by time lapse. Pair list becomes empty.`DialPadAgentSection` Back `.none`Set to trigger a new query.
- Fixed: Front/Background Idle keeps a snapshot of the most recent confirmation; Cloud Online Capsule says ”Last Online”, not real-time continuous detection. Actual dialing is still queryed first, new offline/fail results or off cloud to replace/clear old results; no timer or Relay polls added.
- Bluetooth root cause:`VoBLEDeviceHub.start()` Start shared Radio, but before the first peripheral is selected `model.voble` Yes `.stopped` Placement controller. The page therefore shows normal findings as ”not started yet”. Radio’s scan tag does not release changes.
- Fix: The Hub’s `pairingState` Pairing pages, settings, and diagnostics only; follow the session when there is a real selected session, not when Hub Enabled and Radio Power Status Display found/unavailable. Publish scan and enable status changes; Command Routing, Authentication, and Media Authorization are still based on each device’s real session.
- Tested with injection clock advance of 600 seconds with controllable Radio IO, no production relay access, no real cellular commands. 4 expected failures for cloud cards, 4 expected failures for BLE display/notification; also checked dial-up queries failed cache cleanup, and re-entered notification boundaries when Bluetooth is off.
- Provisional evidence of failure:`/tmp/airsim-cloud-card-red.log`, `/tmp/airsim-ble-pairing-red.log`, `/tmp/airsim-cloud-ble-edge-red.log`The boundary supplement also reproduces old snapshots uncleaned and no UI notifications when enabled.
- Eventually `build-for-testing` Success, full volume **280 items XCTest, 0 failed, exit 0**, the evidence for `/tmp/airsim-cloud-ble-final-build.log` and `/tmp/airsim-cloud-ble-final-tests.log`.Independent read-only review found no remaining current blockage issues.
- Native Release re-build with deep signature verification;`com.eric3u.airsim` Retention Data Override Installation Successfully, Still for `0.9.8 (95)`,Apple Development/sandbox, did not change Relay configuration. Successful PID started `20971`, At least  10 The actual install/start path corresponds to the current package, not the previous  8 Festival of the Pack.
- Installation directory `/tmp/airsim-cloud-ble-install-20261019.8WOsxG/`, contains `build.log`, `install.json`, `launch.json`, `apps-after.json`No Android, no real calls/texts, no deployment or release. Real page stay and Bluetooth pairing are still pending.

Real experiment should be observed: Cloud dial-up page stays for at least two minutes without disappearing and requests Relay non-periodic; Check if old results can be overridden only once before dial-up; Spot status visible when Bluetooth is not selected, Correctly prompt when Bluetooth is off, Re-entry/Rescan refreshes, Actual SAS certification is ready.

## 10. 2026-10-19 Addition: BLE has been ”discovering”, cannot find Android

User feedback after installation in Section 9: Bluetooth mode can display discovery status, but it has been stopped in “Discovering” and cannot find Android in the list. This section only records new troubleshooting, code, and validation.

### Checked field evidence

- Installed on the iPhone is `0.9.8 (95)`(Section 9 Build), Connection Mode `bluetooth`And the binding `agent_id` For `android-d213…3846d9`There is a peripheral map.
- LAN mDNS can still resolve to `iTamas-standalone-333846d9`, TXT `agent_id=android-d213d226841fa6f9333846d9`Same with iPhone, Android is online and identity has not changed.
- VoWLAN logs multiple times on the same day `DISCOVERED` After `VoWLAN Discernment failure`Note that the VoWLAN key saved by iPhone is inconsistent with Android; this is a separate credential issue and is not fixed by BLE scan.
- The Verbose trace did not have any VoBLE events on that day; the last BLE record was 10-18 02:51. Trace does not record scans, so it cannot judge scanner status by absence events alone.

### Code Fix

- iOS `VoBLERadioController`: Added new `rearmScan()`In the `start()`(foreground restore, re-enter matchmaking page, mode switch) even when `scanning` True and true again. `scanForPeripherals`,use 1 second timestamp limit to avoid the same render repeatedly starting and stopping. iOS may silently stop scanning without calling back when it hangs, old logic trusts memory markers only, pages will stay in discovery forever.
- iOS Diagnostics: New `voble-radio` the Verbose Event`radio_state`, `scan_started`, `scan_rearmed`, `scan_reset`, `scan_stopped`, `peer_discovered`Record only power, authorization, status code, discovery quantity, and RSSI, not device name, address, number, or key.
- Android `VoBLEGatewayService`:Register `BluetoothAdapter.ACTION_STATE_CHANGED`; `STATE_ON` When to re `gatt.start()`, `STATE_OFF` Turn off the failed GATT server. Bluetooth shutdown when the service starts, then it will not automatically resume broadcasting, only wait for new `startService`. 
- Android `VoBLEGattServer`: Added new `onAdvertisingReady` / `onAdvertisingFailed` Callback; broadcast failure still closes the failed server first, then press 2/4/8 seconds bounded retry 3 times, successfully or service restart reset. `voble_gatt_advertising_gave_up`Wait for Bluetooth status to change or start next time.
- Added Regression:`VoBLEGattLifecycleTests` Asserting success/failure call back service; iOS `testForegroundReArmsSharedScanWhenFlagStillSaysScanning` Assertion that repeat start does not repeat the scan, explicit re-arm is rescanned.

### Validate and install boundaries

- Android `./android/phone-control-app/test.sh`:Pass, contains the addition of broadcast callback assertions.
- iOS Full Volume XCTest:**281 items, 0 failed and exited 0**, `TEST EXECUTE SUCCEEDED`; `VoBLEMultiDeviceTests` Cover the re-arm.
- iOS Release device was built successfully, using `iOS/build/relay-routing-install/Install.xcconfig`(Apple Development, `com.eric3u.airsim`the sandbox APNs) `CURRENT_PROJECT_VERSION=96` Retain data overlays installed to iPhone Air; device locks screen after installation, no new boot/page receipt has been obtained.
Android only builds debug APKs:`android-standalone/build/android/iTamas-Android-Standalone-debug.apk`.Formal package installed use `CN=iTamas Release` Certificate (SHA-256) `cde660…965b`), debug package cannot be covered; this round**No**Generate/install officially signed Android updates that require an existing release keystore and password.
- No real calls/texts were initiated, no Relay was submitted, pushed, posted or deployed.

### The next real decision

1. Unlock iPhone, open build 96; Settings → Bluetooth connection should display the discovery status, point ”Rescan Bluetooth Agent”.
2. Open the ”paired Bluetooth Agent”, if the list appears Samsung, the iOS scan has been restored; if it is still empty, check Android: system Bluetooth enabled, ”nearby device” permission, ”iTamas Bluetooth call” foreground notification exists.
3. pull `agent-verbose-trace.json` the `voble-radio` Incidents: There are `peer_discovered` Note that Android is broadcasting; only `scan_started` And without peer for a long time, Android has no broadcast or RF environment abnormal.
4. Android official updates must be rebuilt with the original release keystore; cannot be overwritten or uninstalled with debug packages (pair data will be cleared).

### The result is added (2026-10-19 19:25–19:26)

- Candidates for the Samsung installation are **Same certificate iTamas Debug**(Before installation `0.9.8.1 (94)`) and therefore `adb install -r` debug build 95 succeeded, data retention; versionCode 95 after installation.
- Android log appeared at 19:25:16 `voble_gatt_service_ready characteristics=7` With `voble_gatt_advertising_ready`; `dumpsys bluetooth_manager` Show `com.itamas.standalone` Active Advertising ID, starting at 19:25:16, high-speed broadcast parameters.
iPhone build 96 records in the same second `PEER_DISCOVERED`(RSSI -42, peers=1), indicating that the shared scan was re-released to find Android; the previous build 95 page remained in the discovery state.
- 19:26:03–19:26:05 A BLE dial appears on the device:`DIAL_REPLY success=true`Call to enter `active`Media engine started; statistics received 91/162/226 frames, output Speaker, input built-in microphone.**This is not acoustic or two-way sound quality acceptance**the same window `dropped_frames` The increase from 17 to 108 is still required to review stability.
- Android is now launched by the App directly broadcast,**No**Trigger the recovery path of ”turn off Bluetooth first and turn on” in the physical device; `ACTION_STATE_CHANGED` Code and JVM regression coverage, still need to be tested on non-call.
- No Relay has been submitted, pushed, released or deployed.

### Bluetooth Voice Cardon Return (Added Same Day)

- User feedback BLE voice than previous versions of the card. Compare `v0.9.7.2`:The Old `VoBLECentralController.connect` Call before connection `central.stopScan()`;Share after multi-device refactoring `VoBLERadioController` Continuous scanning during connections and calls.
- Real Machine Statistics Before Repair: About Once  9 Second Call `dropped_frames` From 17 to 108,`media` The replay/late/invalid are 0; another call of about 2 seconds is only 5, with large fluctuations. Frame drop and uplink send queue(`enqueueCapturedPCM` The 8-frame threshold) backlog or encoding fails consistently; scan occupancy RF decreases GATT throughput, in line with the difference in older first stop scans.
- Fix:`VoBLERadioController` New `pauseScanForMedia()` / `resumeScanAfterMedia()`; `VoBLEDeviceHub` Listen to any session. `audio.running`,Pause sharing scan during media run and end recovery.`scanIfNeeded`, `rearmScan`, `rescan`, `restartDiscoveryAfterDisconnect` All pauses are observed; the foreground re-arm interval changed from 1 to 10 seconds, reducing scan start and stop in normal use.
- Added Regression `testMediaPauseStopsSharedScanAndResumesWhenAudioEnds`; the full amount **282 XCTest and 0 failed**; Release build **97** Data is retained to install and boot into iPhone Air.
- Build 97 Real Machine Review:`SCAN_PAUSED_MEDIA` Triggered, but one speaker call `dropped_frames` Still from 13 → 54 → 95 → 139 (about 7 seconds), indicating that scanning is not the only reason. Fixing another phone call just 5 frames lost; two speaker calls were 108/139,**Frame drop is highly correlated with the output route (Speaker)**. 
- Built with the same Debug certificate to exclude debug build performance factors **Non-debugable** the Optimization APK (`android-standalone/build/android/iTamas-Android-Standalone-release.apk`VersionCode 95 and certificate SHA-256 `a0d90a…`), covering installation success, data retention; advertising and front-office services are normal.
- 2026-10-19 User Positioning: An analog Bluetooth touchpad is running in the background, taking up BLE channel; Carton disappears after closing. Previously `dropped_frames` The correlation with Speaker routing falls under the external BLE traffic overlay,**Can’t take a pause scan or audio line as the only fix**The pause scan remains because it restores the old “stop scanning after connection” behavior, avoiding iTamas’s own scans and media connections from scrambling RF.
- Subsequent review: Rerun a microphone/speaker call after turning off the external BLE device to confirm `dropped_frames` With hearing; if still stuck, check the uplink acquisition main thread switch, send queue back pressure and GATT MTU/connect interval, do not overlay scan logic.

### Pairing code requires two clicks

- Phenomenon: The pairing page already says ”Application layer authentication is underway”, but the six-digit code needs to click the same device again.
- Root Cause:`pendingSAS` Yes `VoBLECentralController` the `@Published` The field,`VoBLEDeviceHub.prepare` Just forwarded. `$state` With `$deviceInformation`. `pendingSAS`/`errorMessage` Change does not trigger Hub→AppModel→View Refresh; click device again to change `selectedPeripheralID`This time, we will redraw and display the existing code.
- Fix: Hub subscribes to the selected central controller’s `objectWillChange` and forwarded; added `testPairingSheetObservesVerificationCodeWithoutAnotherTap`. 
- Validation: Full Amount **283 XCTest and 0 failed**; Release build **98** Data is installed and started. The real six-digit display and confirmation process still needs to be paired.

## 11. Call Path Review and Repair (2026-10-19)

For VoWLAN/VoBLE/Cloud/Automatic/LocalDual × Incall/Outcall review, the following questions have been fixed:

- **P1-1 Offline peer misreject dial**: `callKitStart` the `known` Stats only `localDevices.api(for:) != nil` Verified device; the bound offline device no longer lets the UI display another device as ”current device” (`currentID` return nil, prompts reselect); unbound multi-device refashion `.noSelection`. 
- **P1-2 / P2-5 Local call loss when cloud calls are occupied**: `receiveOwnedCallEvent` Local ringing only goes to the ”other device call” reminder when the cloud lifecycle rep is in progress, no longer set `presentedDeviceCall`; `presentOwnedCall` Return Bool instead, and clear the failed key.
- **P1-3 / P2-6 Answer fail stuck in connecting**:Remove `answer`/`callKitAnswer`/`reject`/`hangup`/`callKitEnd` Optimistic life cycle progress;`DeviceCallActionRouter.answer` Failed to release only media and registry active (new) `deactivate`), keep ringing; direct path within the app through `CallLifecycleStore.restore` With `answerSnapshot` Restore the ringing page; CallKit path remains by `callKitDidFail` Ending.
- **P2-4 Direct Dial Fail Residue Pending**: `callKitStart` Clean up when it fails `pendingOutgoingCall` With the unshown `callPresentationSurface`. 
- **P2-9 BLE start_media failed**: Just for `disconnected`/`notReady` Do a 700ms retry; protocol rejects or timeouts without retrying, avoid repeat startup media.
- **P3-10 Cloud Caller Starts Local Browse**:Only `startsVoWLAN` when starting up;`.cloud` Pattern no longer detects.
- **P3-11 Recoverable Identity**: BLE `onState` Allow only `ending`Final use of `recoverableIdentity`Avoid backend ringing/active events.
- Added Regression:`testFailedAnswerReleasesOwnershipAndAllowsRetry`, `testDeactivateReleasesOnlyOptimisticAnswer`, `testLocalIncomingDuringCloudCallStaysReminder`; the full amount **286 XCTest and 0 failed**. 

**Bluetooth PCM Status Display (Added same day)**:The user screenshot shows that the call is connected, the time is going, but still shows orange ”building Bluetooth voice link”. `vobleAudio.running`(Can read the engine for non-call sessions). Now change to call attribution sessions `audio.running` Or `media.isRunning` Judge, and check all BLE sessions when no clear attribution is given; display green after connection **“Bluetooth PCM link connected”**,Unconnected shows orange “Building Bluetooth Voice Link”. The dots of the status capsule turn green in sync with the base color. Full amount **287 XCTest and 0 failed**Build 101 to be installed.

**Unrepaired/Pending Decision**: 

- **P2-7** No CallKit transaction was created when answering B from ”other device”. You need to complete the CallKit process by using B’s report/answer, involving dual Android physical devices, not changed in this round.
- **P2-8** Old AVF No `canonical_call_ids` There is no VoWLAN callback; it is product decision (compatible with old AVF or explicitly no longer supported), and no unauthorized restoration of legacy dialing.
- **P3-13**`callKitStart` the Legacy of BLE`vobleCalls.startOutgoing`Router/media ownership is still bypassed, but is currently largely unavailable; it is recommended to delete or replace Router later.**Real Machine Status**: build **100**Retained data installed and booted; iPhone trace visible `RADIO_STATE`, `SCAN_STARTED`, `PEER_DISCOVERED`(There are 8–9 BLE peers in the environment, including the external touchpad that previously led to Carton). Supplemental transtransmission boundaries:`callKitStart` Deny new dialing when local ringing/active or cloud calls are available; Disable ”other device answering” in cloud call progress; Cloud PushKit master display is not accepted during local call presentation. Full volume**286 XCTest and 0 failed**. 
This Round**No active call to real number**;Receiving/hangup failed rollback, cloud and local concurrency, dual Android alerts require user dial-up or second Android check-up, has not yet been recorded as a physical device. When build 100 was installed, the trace was recorded at 21:03:56 and ended an outgoing cloud call (`cloud-call-control end → ANDROID_CONFIRMED`), it may be that the overlay installation terminated a call that was in progress at the time; it was not credited as call acceptance.

**Bluetooth Turn Off Recovery Real Machine Receiving (21:00)**:By `adb shell cmd bluetooth_manager disable/enable` Really turn off then turn on Samsung Bluetooth; Android Broadcast in **21:00:54**Restart with a new Advertising ID (`Start time 21:00:54`iPhone records the same second `PEER_DISCOVERED`(RSSI −56); then the Android notification bar appears**”A certified iPhone is connected”**,Proved that broadcast recovery, iPhone reconnection and application layer authentication were successful. `ACTION_STATE_CHANGED` → `gatt.start()` No phone calls at this window.

## 12. Multiple SIM slot selection (2026-10-19)

- Target: When paired with more than one call-capable SIM/PhoneAccount, the current device card at the top of the iPhone dial page displays a small button; tap to select**This Dial**Use the card slot and display the card slot tag and number in the menu. Select Press Agent Memory without modifying Android Global Default Calling Card.
- Android:`DefaultCallAccount.dialExtras(context, simAccount)` Support for a time-by-time coverage;`AgentCommand`, `VoBLECallController.Request`, `CallRepository.executeRemote` Transmit `sim_account`; `SimSlotJson` Assembly on Android `sim_slots`(id/label/number/default, do not write logs); BLE `device_info` the VoWLAN `/v1/health` Report it up.BLE `dial` the VoWLAN `/api/calls/dial` Read the field.
- iOS: Added new `AndroidSIMSlot`Decoding from BLE metadata/VoWLAN health;`AppModel.simSlots/selectedSIMSlotID/selectSIMSlot` Persistence by agent;`DialPadCurrentAgentCard` In the `simSlots.count > 1` When the display `simcard.2` The menu;`deviceCallRouter.dial`, `VoBLECallCoordinator.startOutgoing`, `iTamasAPI.dialOwnedCall` Carry `sim_account`. 
- Validation: iOS in full volume **289 XCTest and 0 failed**;Android JVM tested with Standalone build pass;build **102** Data is retained to install on iPhone, Android with certificate optimization package covers installation.
- Range/Limit: Current Samsung `dumpsys isub` Only `simSlotIndex=0`, `dumpsys telecom` There is only one call-capable account, so on the device**Will not show**Select button (in line with ”Multiple Only Displays”; True Dual SIM/eSIM acceptance has not been performed. AVF Go Agent and Cloud Relay commands have not been passed `sim_account`These two paths fall back to Android default calling card without changing global settings.

### 12.2 PCM Probe False Alarm and Idle Log (Added Same Day)

in the user log `pcm_health ... pcm_event=bridge_listening pcm_initialized=false ... pcm_down_bytes=0` Yes**Idle PCM bridge waiting for call**Normal state; the bridge creates AudioRecord/AudioTrack only after the real call client is connected. The real problem is `VoWLANGatewayService.portOpen()` TCP Probe: Bridge in Reading Handshake**Before**As soon as you create an audio endpoint, the probe connection closes immediately → `incomplete PCM handshake`, the record `session_error/handshake_failed`, and briefly occupy audio endpoints, polluting `pcm_health`The fix:`PhoneAudioBridge` First `BridgeProtocol.readHello` Create audio endpoints; pure probe connections to `ProbeClosed` Silent shutdown, no audio initialization, no record failure, no posting `client_closed`Idle `pcm_health` Log changed to status change/30 second heartbeat, still logged and added per second on call `in_call=true/false`.Bridge single test 65 items passed,Android JVM passed,APK has covered installation. Note: the same versionCode override installation may reuse old Shizuku daemon; this time has manually restarted standone daemon, officially upgrade should increment versionCode(`privilegedServiceVersion` VersionCode has been taken. No real phone calls have been verified.

### 12.1 Two channel online and Agent copy (additional same day)

User screenshot shows that the local dual channel under the Spirit Island still shows ”module offline”. `moduleOnline`(USB/VoWLAN local control) or `cloudOnline`;USB ECM disconnected but VoBLE/VoWLAN still online will false positive offline. Now `LiveActivityStateBuilder` the current agent `vowlanOnline`/`bluetoothOnline` Incorporate online judgment: any way to the standby mode, bottom line display `VoWLAN the Online · VoBLE Online`.Offline copy from ”Module Offline” to **Agent is offline**;Standby / Caller / Bottom sync changed to ”Agent Standby / Agent Caller / Agent Online”. 2 new regressions (BLE Online does not false positive offline, offline copywriting), full volume **291 XCTest and 0 failed**; build **103** It is installed.
