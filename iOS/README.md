# iTamas iOS with watchOS

To build an IPA without a local Mac, add this source tree to a GitHub repository and run `.github/workflows/ios-ipa.yml` from Actions, or publish a version tag through GitHub Releases. See the Persian guide at `../راهنمای-بیلد.md`. The workflow packages an unsigned IPA; installing or distributing it requires a valid Apple signing identity and provisioning profiles for the app and embedded extensions.

2026-11-08: [Apps v0.9.8.24](../docs/releases/0.9.8.24.md), iOS／Watch／Widget `0.9.8（175）`.Includes cloud audio buffer, compatible SMS encryption,SIM with missed notifications and carrier voice switches;AVF Linux Agent Not updated, can't just be updated by Bridge Access to new media capabilities. Release and real-time verification are described; legacy records below remain retroactive.

2026-10-31 Release Preparation:[Apps v0.9.8.21](../docs/releases/0.9.8.21.md), iOS／Watch／Live Activity `0.9.8 (162)`.Include PR #18Backstage VoWLAN Recovery and CallKit No area code number is displayed as is;TestFlight Use production APNs, Please refer to the release notes for uploading, processing and outtesting available status.

2026-10-30 No fix released:[Local Audio Starts Race After APNs Answer](../docs/vowlan-first-call-startup.md).Compatible call audio tasks are independent of polling; front background refresh no longer closes the handshake PCM due to polling generation or caller cancellation. Hang up, stop, CallKit deactivate/reset still cancel start-up while roll back fixed cause code, do not record call identity or PCM.

2026-10-29 No Candidates Released:[Feedback only allows manual upload](../docs/manual-feedback-policy.md). Set page manual button is reserved, non-manual triggers are rejected before acquisition and networking; Verbose local records are not affected.

2026-10-29 No Candidates Released:[Tailscale / Other VPN Recovery Repair](../docs/handoff/2026-10-29-tunnel-recovery-review.md). Keep paired non-CGNAT private network candidates, cellular revalidation, limit offline endpoint loop switching; do not change signature authentication or media path in calls. TestFlight 147 is not yet tested.

2026-10-20 Release:[Apps v0.9.8.8](../docs/releases/0.9.8.8.md), iOS/Watch/Live Activity `0.9.8 (113)`. Includes pairing clock correction, dual SMS and call slot, private network segment, VoBLE mute repair; only Agent status is reserved for CallKit. GitHub unsigned IPA still needs to be re-signed. TestFlight upload/processing status is based on App Store Connect actual receipt. Candidates and old version records are retained retroactively below.

0.9.8.1 New app update entry: First install/upgrade launch in-show package version description; ”Settings → About” can be rewatched and manually checked for new version. Front office automatically checks up to once a day (failed and limited), does not download/install IPA automatically, does not access Relay; TestFlight availability is separate from GitHub release prompt.[Behaviour, Maintain and Validate Boundaries](../docs/app-updates.md). 

This round application version is [0.9.8(92)](../docs/releases/0.9.8.md): Local dual channel/multi-Android attribution, pairing and Verbose improvements, cloud Android hangup receipt compatibility, and set the derived local mode switch at the top. Public full/sideload IPA is re-signed; TestFlight upload status is checked separately. Posts 91 and earlier are history. Latest live machine acceptance has not yet been completed, see release notes for details.

## Unreleased Feature: End-to-End Encrypted Cloud SMS

See you [issue #24](https://github.com/kai-wu-cortex/iTamas/issues/24) Phase I:Standalone Text Message Received Relay Push to give iPhone When theRelay and APNs See only the ciphertext. Need Relay（[#25](https://github.com/kai-wu-cortex/iTamas/pull/25), Merged, effective after deployment) with Android Standalone（[#27](https://github.com/kai-wu-cortex/iTamas/pull/27)）Also supported; either end is the old version when the plaintext.

- **When to enable**: When cloud (not 'local mode pairing') pairing,Relay the `/healthz` Statements `capabilities.e2e_sms: 1`Android is in Bonjour TXT（`e2e=1`）Or `/pair/v1/info` and the shared keychain can be written,iPhone Only for this match. 32 byte key, only put in a six-digit code encrypted pairing package (`e2e_key`）. Registration information itself and after `/api/push/register` and Relay Registration does not include it. Users already in the cloud need to be on the same Wi-Fi Repair once; prompt with 'Cloud SMS encrypted'.
- **Keys kept**: Paired return receipt uncertified, key with VoWLAN Keys are staged together, Android is authenticated (manual address or HTTPS Proof of port for domain pairing, or signature health check) only after pressing agentID Write Keychain Group `$(AppIdentifierPrefix)airsim.e2e-sms`, Readable after first unlock, out of sync, and not moved to another device with backup. Each cloud pairing changes a new key; Cloud pairing without key removes old key; Local mode pairing does not change; Delete paired devices without removing key (next cloud pairing replaces or deletes it).
- **Notice of Notice**: Relay Push Placement Copy 'iTamas／New text message' `mutable-content`.`iTamasNotificationService` After decryption, change to real sender, body, and session grouping. Subheadings appear as plaintext push 'Received in SIM nOr 'SIM Unknown; when unable to decrypt it displays 'received an encrypted text message but could not decrypt, please same Wi-Fi Re-pair, display 'Unlock' before the first unlock after reboot iPhone After the iTamas Check out this text.”
- **History and Counterfeit**: App Write history when you receive push, truncate mark and plaintext push `content_truncated` the same. receive card slot(`sim_slot`, Please select the card when replying) only take the value in the ciphertext, not use the plaintext text message. For Android with existing keys, the plaintext SMS push does not write history; if the push is extended, the notification is changed to 'receive an unencrypted SMS push, ignored'.

Known limitations:

- Anti-counterfeiting by Android device:Relay Can still push plaintext with a keyless (or non-existent) Android number; without `mutable-content` The push is not extended, banner display Relay Original text (but not written in history).
- Keys to follow Relay: In the iPhone Upper Replacement Relay Address will clear SMS key, cloud SMS back to plaintext, need new Relay Re-pair to encrypt again. Android is in Standalone With AVF Switching between, too; until then, plaintext text messages from Android won’t be written to history (notifications will still appear).
- Autodiscover pairing only holds the key in memory before the call gateway authentication is completed; exit iTamas, After the cloud text message will not be decrypted and need to re-pair. Relay Unreachable (tried three times) or unsupported, the original encryption will be turned off.
- Text messages pushed in the cloud will not automatically copy the captcha, the same as before encryption; only the LAN and Bluetooth path will copy.
- Signature build must be for main App Open the same extension. Keychain Sharing Group. Missing when not turned on (including unsigned builds and re-signs) entitlements）App No key will be sent, cloud text message remains clear.
- Only in GitHub Actions the Xcode 27 Unsigned build done on the emulator and XCTest; Keychain sharing has not been verified on real machine,APNs, notification extension and Apple Watch The mirror notice on.

## Unreleased Fix: SMS Session with Tab Bar Turn Field

The UIKit transition coordinator synchronizes the transparency of the entire tab bar and restores it to its original state when interactive return cancels; no fixed delay, lateral mask or session page security zone compensation is used. The normal line button for SMS lists updates directly to the outer navigation path, no implicit NavigationLink activation status across Tab containers; Edit mode still uses native list selection, and SMS notifications enter the same outer navigation path.

In subsequent session interaction modification, navigation bar visibility is managed by SwiftUI. UIKit bridge only changes tab bar transparency, avoid side slip return cancellation after navigation controller is still parked in session, navigation bar item is stopped in list inconsistency.

Path comparison fix: SMS details changed to single page `isPresented` Present state, no longer writes SMS session values to the fixed element type navigation path. `NavigationStack`/`TabView` View hierarchy, Tab style, and security zone layout, without introducing a global UIKit host.

The title of the SMS list, the left session action menu, and the right compose button are mounted directly on the Tab root content of the outer navigation stack, to avoid blanking the list in the tab by not providing the outer navigation bar items.

Top bar regression actually opens and cancels compose, three consecutive entry sessions, check title and action button resume after return; original simulator real-time screenshot has confirmed title, menu, compose button display, native Tab bar remains at the bottom. front touch check for native menu items is blocked by native lock screen; test menu accessibility activation is not a substitute for touch acceptance.

Simulator Build and `SMSDeletionTests` 7 Items Passed, Navigate Regression Covers Real `RootView` Session level in the session; user manually confirms that this round is normal. No TestFlight has been published or uploaded.
Repeated entry fix: Navigation regression performs three consecutive open and return through real accessibility line operation, check session hierarchy and navigation bar item attribution, overwrite the same session return to open again.

## Unreleased Fix: Sync Watch Unbell After Phone Answer

iPhone enters the CallKit life cycle `active` Or when the state is terminated, WatchConnectivity publishes the status of the same APNs call; local display ID as an alias, Watch matches the ID with the UUID at the same time. WatchConnectivity activates the latest pending sending status, Watch records the end ID/UUID, late `incoming` No ringing will be pulled back. Emulator orientation XCTest passes; iPhone/Apple Watch physical devices, lock screen APNs and different order of arrival still need acceptance.

## Unreleased Features: Native Style SMS Session

The UIKit multiplex unit and read-only native text view: receive messages left aligned, send messages using system green, preserve SIM origin and true sent status. Localized date time is displayed on the first, cross natural day, and adjacent intervals of at least five minutes; consecutive same-direction messages are compactly arranged, group tails show bubble tails.

Date labels are reserved in Chinese and English: relative dates are displayed at the beginning of sentences `Today`/`Yesterday`,Chinese is still ”today/yesterday”; does not change the system time zone with 12/24 hour settings.

Long press bubble to provide Copy/Copy, Select/Select text, More.../More. Text selection uses system selection handle and edit menu, not allowed to modify SMS; More default ticks current message, the whole line can continue ticking. Multiple selection is closed during multi-selection, left side delete, right side system share; unmulti-select resume draft without actively playing keyboard.

Batch deletion still only deletes iTamas records on this iPhone, along with persistent delete markers to prevent old sync backflow; write failure retains message and selection. Share contains only selected body, in session order as a separate text item to the system share panel, no default add-on number or device identity, and leave selection after closing panel.

## No fix released: Cloud background standby

Cloud query scheduling and result reception time are recorded separately, cut background to allow event trigger query, no longer consider received cloud online results expired. Local  HTTP Link unreachable does not cover the recently confirmed cloud standby; idle background/lock screen retains the last query result, no increase  Relay Timed requests are not constant real-time detection. Back to foreground, pre-dial and pre-existing call event queries are still checked in new status; new results are offline, self-test refresh failure or cloud mode is turned off. iPhone Air And to boot,270 the item  XCTest The fix has not been submitted, pushed or released.

2026-10-19 Subsequent fixes: Front desk idles and no longer discards display snapshots with 90 seconds to avoid the device card disappear after the cloud dial page stays. Cloud online capsule labeled ”Last Online”, indicates recent confirmation results, not continuous real-time detection; No new Relay polling, true cloud dial still requeries first. New offline results, clear refresh failure (including pre-dial queries) or turn off cloud continue to replace/clear online snapshots. Bluetooth pairing pages, settings and diagnostics use Hub’s match display status: Displays scan/unavailable status of shared radio when not selected, no more uninitiated place session as a scanner; Scan and start-up change notification UI, only device actual authentication can show readiness or get dial/audio permissions. Simulator builds with 280 XCTest pass; native Release build and signature verification pass, install with physical device [Handoff Section 9](../docs/handoff/2026-10-19-ios-multi-android.md#9-follow-up-question-cloud-dial-card-disappears-bluetooth-pairing-page-not-started-yet), not equal to real stay or matchmaking acceptance has been completed.

2026-10-19 BLE Discovery Recovery (unreleased, native build 96/97): Shared Radio’s `start()` Now I’ll post again. `scanForPeripherals`Even in memory. `scanning` Still true; use a 10-second timestamp limit to avoid repeated starts and stops. iOS may silently stop scanning without calling back when it hangs, old logic trusts only markers and pages will stay “found” all the time. Added `voble-radio` Verbose events record power/authorization status, scan start/rebuild, number of discoveries, and RSSI. No device name, address, number or key. Full volume **282 XCTest and 0 failed**;Release device build has retained data installed to iPhone Air(`0.9.8 (97)`,Apple Development/sandbox).See Android broadcast recovery [Handoff Section 10](../docs/handoff/2026-10-19-ios-multi-android.md#10-2026-10-19-addition-ble-has-been-discovering-cannot-find-android). 

2026-10-19 BLE Call Cardon Regression Fix (unreleased, native build 97): Shared Radio scans continuously during connection and call after multi-device refactoring; legacy single-device controllers in `connect` When first `stopScan`. Scan and BLE media connection scramble RF time, uplink code queue (8 frames) backlog and lose frame, sound like Carton. Now any device `audio.running` When sharing scan is paused, call is resumed; foreground re-arm and re-scan in the call are no longer preempted. Fix the first two live stats `dropped_frames` 108 (about 9 seconds) and 5 (about 2 seconds), respectively, are volatile.**2026-10-19 User Orientation: Analog Bluetooth Touchpad running in the background takes up BLE channel, carton disappears after shutdown**;So, pause scanning or audio lines cannot be considered as Catton’s only fix. Pause scanning remains to restore legacy ”stop after connection” behavior. Hearing, long call loss and bidirectional sound quality after shutting off external BLE devices still need to be reviewed. Not submitted, pushed, or published.

2026-10-19 Paired Check Code Delay Fix (unreleased, native build 98):`pendingSAS`/`errorMessage` It was chosen. `VoBLECentralController` the `@Published` field, Hub originally only forwarded `$state` With `$deviceInformation`,So the page has ”Application layer authentication underway”, the six-digit code still needs to point the device again. Hub now forwards the selected controller `objectWillChange`; the full amount **283 XCTest and 0 failed**,build 98 Data is installed. Real pair code display and confirmation still need to be checked.

2026-10-19 Bluetooth PCM status display (not released, native build 101): call page used `vobleAudio.running` judgment, may read about non-call sessions, resulting in `ENGINE_READY`/Media is running still showing ”Building Bluetooth Voice Link”. Now press call attribution session `audio.running` Or `media.isRunning` Judge, and check all BLE sessions when no clear attribution is given; display green after connection **“Bluetooth PCM link connected”**,unconnected keep orange ”is building bluetooth voice link”, state capsule undertone sync.Full amount **287 XCTest and 0 failed**. 

2026-10-19 Spirit Island Dual Channel Online with  Agent Copywriting (not published, native  build 103): Offline judging turned out to be just looking  USB/VoWLAN Local control or cloud heartbeat, local dual channel  USB Disconnected but  VoBLE/VoWLAN ”Module Offline” will be false when still online. Now put the current  Agent the `vowlanOnline`/`bluetoothOnline` Incorporate judgment, any way to the standby mode and display `VoWLAN the Online · VoBLE Online`Offline copy is changed to **Agent is offline**,standby/caller/bottom sync changed to Agent copy. 2 new regressions, full amount **291 XCTest and 0 failed**Build 103 is already installed.

2026-10-19 Multiple SIM slot selection (unreleased, native build 102): Dial page current device card display when paired with more than one call-capable SIM/PhoneAccount `simcard.2` Small button; expand selectable**This Dial**Use the card slot, menu display the card slot tag and number, select the agent memory, do not modify Android global default calling card. Data from BLE `device_info` or VoWLAN `/v1/health` the `sim_slots`The Dial `sim_account` Down Hair. Full Amount **289 XCTest and 0 failed**;build 102 is installed. Currently Samsung only has one call-capable account, the button is not displayed on the physical device; Dual SIM/eSIM and AVF/Cloud passthrough are still to be verified.

2026-10-19 Call path fix (unreleased, native build 100): Only authenticated local peer counts to dial target; no longer shows another as the current device when bound devices are offline; Local call is reserved for ”Other Device” reminder when cloud calls occupy main display, and the answer button for that reminder is disabled in cloud call; Failed to answer media/registry active and restore rattle page; Direct dial failed to clean pending; BLE `start_media` Yeah. `disconnected`/`notReady` Do a retry; cloud call only `startsVoWLAN` Local browsing is started; local ringing/active or cloud calls are refused, cloud PushKit main display will not be received during local call display. New regression, full volume **286 XCTest and 0 failed**;build 100 installed. Failed reception, cloud and local concurrency, dual Android ”other devices” still need real-time verification (CallKit transaction for P2-7 has not been implemented yet).

## Local Dual Channel with Multi-Android (0.9.8)

No fix has been posted (2026-10-19): Pure  VoBLE When Android is authenticated but not specified, the dial-up page keeps a list of clickable devices, select target and dial.Bonjour/Manual address candidates themselves are not paired; the list only uses recorded pairing, registered cloud or certified local/Bluetooth identity, broadcast  TXT No trusted device information is overwritten. Registry Retain the most  128 Bar light history, release background objects; hang up/dial task still holds the original device backend, old  CallKit Operation cannot control new calls. This fix does not change protocol or version number, is not installed/released, dual Android on-device validation still to be done.

This Round Simulator `build-for-testing` With 276 XCTest passes (0 failed), including new unbound multi-Bluetooth device selection, unauthenticated broadcast isolation, missing device name, 300-pass end record cleanup, hang-up backend life cycle and expired CallKit UUID regression; not equal to two Android live phone calls or audio accepted.

`VoBLE` The branch is verifying ”local dual channel”: the same Android keeps VoWLAN and VoBLE control connection, first priority VoWLAN before answering/dial out, second VoBLE; only one audio is enabled, no automatic changeover during calls. No Relay access, no registration PushKit; native CallKit is still available.

You can add Wi-Fi and Bluetooth pairing independently in Settings, without requiring another link first. One iPhone keeps multiple Androids on standby; the Dial-Up device list selects the next default device, which does not change the device being called. Other Android callers only show source alerts, background notifications do not play second ringtones; click to re-validate if it still rings.

Added device-level VoWLAN credentials and health certificates. Dual-channel dependency on Android original Telecom ID: Standalone requires a new APK; AVF requires both Bridge APK and Linux Agent updates. The old AVF interface is still compatible with the old client, but no `canonical_call_ids` Ability when no new device attribution VoWLAN dialing is provided, no identity guess by number/time.

Currently still in on-device validation, no release, no AVF/Relay deployed. After 239 XCTest passes, Release candidate has retained data coverage installed to iPhone Air, Standalone candidate has retained data coverage installed to Flip7; user is not testing second Android. Build and real phone acceptance are recorded separately[Test Matrix](../docs/voble-real-device-test-matrix.md)The emulator result cannot be considered as two Android dual standby, RF recovery or two-way call accepted.

No issue fix: The SMS list only enables multi-select when selecting session. Normal tap continue to open session, preserve swipe delete and SMS notification jump. VoWLAN pair scan isolates old callbacks, fails to rebuild the scan instance; Autodiscover page provides ”rescan”, return to foreground rescan, leave page/go to background stop scanning, manual address mode does not start Bonjour.

The current application is published as `0.9.7 (91)`See you [Apps v0.9.7.2](../docs/releases/0.9.7.2.md). Includes the following candidates and Bluetooth  UI/Hang up real-time campaign fix; public  full unsigned IPA Contains  Watch, sideload unsigned IPA No  Watch, Retention  Live Activity, Both must be re-signed. Xcode Upload  production Push environment version to  TestFlight, It cannot be  GitHub IPA or native installation is considered upload/audit success. below the old candidates and  build 81 For the historical baseline.

Another unreleased [Relay Multi-Android Orientation Command](../docs/relay-agent-routing.md)Adaptable: Snapshot target at start of operation, call control does not change with selection, result query evasive and cancel; need Relay and target Android to explicitly support v2, do not automatically return v1. No resident status query added.

Workspace candidate build as `0.9.7 (85)`TestFlight has not been published or uploaded; build 81 below is a published baseline. Candidates read this installation package version number and build in Settings → About, and provide GitHub repository and release page entry. Contacts read given / middle / family name according to system full name format; old format cache update automatically after first obtaining address book permissions.

Build 85 is for the [Issue #2 of the same network recovery](../docs/vowlan-network-return.md):Rediscover and authenticate VoWLAN after Wi-Fi path change; auto mode is idle to return to priority link, fixed cloud, no switching during calls, no new Relay time query. System hangs and lock screen behavior still requires on-device validation.

build 84 Added SMS single, session and multiple-select deletion, only deleted iOS iTamas native records, not Android SMS operation; Atomic save redaction delete mark prevents old sync backflow.[Use and Acceptance Boundaries](../docs/sms-deletion-audio-watchdog.md). 

Build 83 New[Manual IP+ Pair Port](../docs/manual-ip-pairing.md)Supports local area network IPv4 and Tailscale `100.64.0.0/10`. Both end apps need to be updated; no Linux Agent or Relay required. Real Tailscale pairing, SMS, call audio are still pending for real acceptance.

The catalog includes iPhone, Apple Watch, Live Activity and Shared Models for Samsung Android phones. Clients can connect to Samsung phones directly via VoWLAN or VoBLE, as well as remote calling and texting via the standalone Cloudflare Relay.

The current app is built as `0.9.7 (81)`And with [Apps v0.9.7.1](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.7.1) Provides unsigned IPA; maintainer builds to TestFlight by uploading production via Xcode, upload/processing/audit statuses need to be checked separately. The supporting AVF Agent is [`v0.4.6`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.6)The maintainer `com.eric3u.airsim` Build Use `https://airsim-push.remotepilot.site`After replacing the Bundle ID, you must use your own Relay and APNs credentials.

## Xcode Engineering

Open:

```text
iOS/iTamas.xcodeproj
```

The main target:

- `iTamas`: iPhone / iPad Lord of lords App
- `iTamasWatchApp`: Apple Watch App
- `iTamasLiveActivityExtension`: Lock Screen and Lingang Island Live Activity
- `iTamasNotificationService`: Decrypt end-to-end encrypted cloud SMS notifications
- `iTamasTests`: Transmission Selection and Protocol Boundary Testing

## Client Capability

- One Time Encryption Pairing for Samsung Devices
VoWLAN Service Discovery, HMAC Authorization and Health Checks
- CallKit Dial, Call, Answer, Hang Up, Mute and DTMF
PushKit, Notification APNs and ActivityKit
- First access to foreground priority request microphone permission; local discovery and notification authorization will be activated after completion of microphone authorization decision.
Apple Watch Dial, Answer and Call Media
- SMS list, sending, notification and contact integration
- VoWLAN, VoBLE, and Cloud Relay transfer selection; automatic mode only selects according to the actual available dial routing, priority fixed to VoWLAN → VoBLE → Cloud
- Dial-up availability for VoBLE is judged by certified Bluetooth sessions and media channels and does not rely on Relay, VoWLAN health checks or HTTP 200
- Dial-up page, list of paired devices, lock screen real-time activity syncs with Spirit Island VoBLE online status and current transmission
- Echo Island answering, rejecting, and hanging up of VoBLE calls evokes iTamas, executed by a certified CoreBluetooth session of the main app; no VoWLAN fixed address or Relay is requested incorrectly
- VoBLE pairing page supports authenticated double-ended unpairing; Android local clear path is given when key misalignment and allows rescanning after clearing old credentials in iPhone Keychain
- Cloud PCM uses bounded adaptive buffering, short-time frame compensation and 20ms transceiver cadence; suppresses old state recovery call interface after hangup. Users have completed this round of cloud live calls, feedback is no longer reproduced, sound is more stable; see policy and TCP restrictions[Cloud PCM Jitter Processing](../docs/cloud-pcm-resilience.md). 
- The settings page shows the current VoWLAN / Cloud mode and Agent heartbeat status in real time
- Cloud mode queries the Relay status once when the app enters the foreground; check it again when you need to go to the cloud dial, and then waits for a status query before calling (backstage call is also applicable). Local mode does not query Relay, VoWLAN out of connection and background standby updates will not start timed cloud queries.
- Four-stage cloud self-test: native Push credentials, Relay identity, device registration, Agent heartbeat
- Local call logs, single swipe delete, details delete, diagnostics and media health status

VoWLAN answering, rejecting and hanging up requests when the current call is known will `/api/calls/status` The return `active.id` Fill in the request `call_id` Field. Standalone verifies the number with the new AVF Agent to avoid the old call notification misoperation of subsequent calls. When operating Android Telecom, the agent parses the corresponding `android_id`. Empty requests compatible with older Agents can still be sent when call ID is not obtained.

### Distal hang-ups of APNs callers (not published)

When APNs establish the primary call first and then receive it via VoWLAN, local final state is mapped to the original CallKit identity by authenticating device and backend call ID. Registry serial, BLE generation, and Relay generation are independent counters that do not compare across namespaces; local events are verified by epoch/generation water level of their respective channel.

When AppModel takes over the cold start handler, the claim still matches the current ID/UUID/device/generation push call and retains the answered status; ended or replaced UUIDs are not played back. Identity is retained to authoritative final state, which supports native end of system interface before receiving receipt of receipt.

Original  fork On the baseline  65 Item Related  XCTest It was passed, both  reviewer No new issues found for repair logic review. Ported to upstream  VoBLE then retain the upstream new regression and adapt its audio failure check  API, 44 Tests passed again, covering cross-channel finality, cold start takeover,APNs-first, Cancel on call, local-first, Final state after system callback is isolated from cross device. upstream release notes recorded dual device link timeouts and  Watch admission Two exceptions did not rerun this round. No full regression was claimed. Upstream built simulator  App Process is actually implemented  push First come/model after-built identity claim, and real  TCP Authorization,EOF Reconnection,BLE End first and expire  VoWLAN Ignore, Legitimate Mapping Final Shutdown Original  CallKit and connection; synthetic incoming calls use controlled  CallKit Boundaries are not true. PushKit/System interface acceptance. Audio engine not revalidated; emulator available  AudioToolbox RPC Timeout limit, lock screen caller, two-way audio and carrier remote hangup still need physical device check. No physical device installed, no release, no change  NekoSIM, Android Or  Relay. 

Standalone’s local Gateway and cloud call descriptions still generate backend IDs separately; the mapping of both end IDs is the existing producer limit. The cross-end protocol has not been modified in this round, and can’t claim to have passed Standalone real push acceptance according to the synthetic map regression above.

### Send and Push

iTamas With DJOneHub Using the same channel division, but using their own separate Relay and APNs topic: iPhone When texting,VoWLAN Ready to call directly Agent; Offline and cloud mode on, Relay submitted by device authentication `send_sms` order, by AVF Agent Execute and call back the results.Agent When you get the text, put the band `delivery_id` The event sent to Relay; Relay Use the Lord App topic The Ordinary APNs `alert` Notice of Notice iPhone, App Save local history and press `delivery_id` With the next Agent Synchronize de-heavy. Tap notifications enter the sender session, and the navigation request is retained on cold boot.Relay Only ciphertext in the push, extended by notifications and App Decrypt them, see 'End-to-End Encrypted Cloud SMS' above.

PushKit VoIP push is only used for real calls and handed to CallKit. It cannot carry text message or wake up sending task. SMS notification requires users to allow ordinary notifications, iPhone has obtained alert token, Relay, Agent registration and heartbeat normal. Normal APNs delivery and background execution are determined by iOS; formal acceptance must be tested separately for front, lock screen, cold start and cloud messaging.

## First Configuration

1. Launch on Samsung Phone  iTamas, And confirm  Agent With  Shizuku The audio bridge is ready.
2. Connect your iPhone to a Samsung hotspot or the same LAN.
3. Open the two-minute pairing window on Samsung end.
4. Select this pairing mode on iPhone ”pair Android phone” and enter the Android six-digit pairing code. ”only this pairing is not written to cloud” when open only write VoWLAN key, do not read/write Relay and push parameters; write cloud configuration when closed, no credentials will prompt, no silent fallback. Initial value follows the current global local mode, but switching only affects this pairing, do not modify global settings;
5. Waiting  VoWLAN The status is displayed as ready.
6. If you want VoBLE, select Bluetooth in ”Connection Mode” and complete the system Bluetooth authorization and iTamas pairing; see ”VoBLE Online” to dial locally, no need to fill in Relay parameters.

Local only mode at the top of the setup is derived directly from the connection mode, with no separate switch: VoWLAN, Bluetooth and local dual channel on, cloud and auto off. Switch local dual channel when from cloud/auto open; switch back to auto when off; select local link will not be changed by repeated on-off operation.
7. For remote mode, fill in a separate Relay address matching the current signature identity in ”Cloud Relay”, click ”Save Relay Address”, then enable ”Remote Calls and SMS”. Maintainer `com.eric3u.airsim` Build Use `https://airsim-push.remotepilot.site`Other Bundle IDs must use self-deployed Relay.
8. Turn on Settings → Cloud Mode Self-Check. All four pass before the cloud control link is available; “Relay Identity” will reject DJOneHub or other services, and “Agent Heartbeat” requires AVF Agent to report within the last 90 seconds. Self-check will not dial or send SMS messages.

### Manage paired Android devices

Sets → Android → Paired Android Phones lists paired devices below. Displays the device name, number and VoWLAN/VoBLE/Cloud status, and supports one-by-one confirmation deletion. Offline history only retains device identity, name, and agent type, and does not save the number.

The device is not automatically re-paired and cannot be automatically re-attached by broadcast or in the cloud. Deleted devices must be explicitly re-paired and cannot be automatically re-attached by broadcast or old cloud status.

Reconnect with current broadcast and authentication checks, no longer connecting with cache peripheral UUIDs. New Android APK supports certified BLE `device_info` Query; history numbers from VoWLAN/Relay are not borrowed when older APKs are not supported. Standalone Cloud Heartbeat and Local Health Check read the current call card, not the number saved by the first pairing. The cloud number heartbeat of the old AVF Linux Agent has not been migrated to this reading process.

## Own Domain Name Direct (Trial)

Supports the first pairing of Android Phone → Public Domains via temporary HTTPS entry in “Settings → Android Connection → Self-built Domain Direct (experimental)” for each Android device to configure DDNS domain name and control, audio TLS port. Close by default; NAS terminates TLS and forwards to existing Android private gateway without modifying the Android protocol. [Own Domain Name TLS Direct Link](../docs/self-hosted-tls-direct.md). 

## Build and Test

```sh
xcodebuild -project iOS/iTamas.xcodeproj \
  -scheme iTamas \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO \
  build-for-testing
```

Run the test in a given simulator:

```sh
xcodebuild -project iOS/iTamas.xcodeproj \
  -scheme iTamas \
  -destination 'platform=iOS Simulator,name=iPhone Air' \
  CODE_SIGNING_ALLOWED=NO \
  test
```

## Sign and Push

Diagnosis package if from `CODE_SIGNING_ALLOWED=NO` Debug build re-signing must first sign all embedded dynamic libraries (including the main app and Live Activity extensions) `*.debug.dylib`, `__preview.dylib`From inside to outside, extend the main app. `.app` Execute `codesign --verify --deep --strict` Not enough to prove that the Debug dynamic library at the root of the package is signed; each `.dylib` Perform signature verification separately and install acceptance with live process after physical device startup. Leaked signature creates DYLD before entering the app code `Library missing / missing code signature` Flash back.

This is a source-visible, non-commercial project only. No Apple Developer Team, App ID, certificate, or provisioning profile from the original author. `com.example.airsim` It is a placeholder and cannot be used directly for publishing. You must reconfigure and sign it with your Apple Developer account before the first live build:

1. In the Xcode For `iTamas` Choose your own Team, will Bundle Identifier change to a unique identity under your own control, e.g. `org.example.airsim`.
2. will Watch App Change to main logo plus `.watchkitapp`, For example, `org.example.airsim.watchkitapp`, and will `WKCompanionAppBundleIdentifier` Set to main App Logos.
3. will Live Activity Extension Change to main logo plus `.liveactivity`, For example, `org.example.airsim.liveactivity`; Test Target Use the main logo plus `.tests`.
4. will Notification Service Extension Change to main logo plus `.notificationservice`, For example, `org.example.airsim.notificationservice`The Lord App With it all to be in Signing & Capabilities On Keychain Sharing, Share `$(AppIdentifierPrefix)airsim.e2e-sms`（The engineering entitlements It has been stated that two Info.plist the `iTamasE2EKeychainGroup` corresponding to it). the extension does not require Push Notifications capability.
5. In the Apple Developer For the four formal Target Create Explicit App ID, Enable required capabilities, and regenerate itself. Team The development of/Distribute provisioning profile.
6. In the Relay the `ALLOWED_BUNDLE_ID` Use the same master App logo;PushKittheWatch and Live Activity the APNs topic will be based on it.

Replacing only signature certificates while keeping others' Bundle ID Will not obtain correspondence App ID/APNs topic The Power of God ApptheWatchtheLive ActivitytheNotification Service Extensiontheprovisioning profile With Relay The same set of identity relationships must be used.

Relay Address via `AIRSIM_PUSH_RELAY_URL` injection, APNs environment through `AIRSIM_APNS_ENVIRONMENT` Configuration. Debug development signature corresponds to APNs `sandbox`Release and TestFlight `production`. 

Don’t take the DJOneHub `https://push.remotepilot.site` Fill in iTamas. This address only allows DJOneHub Bundle ID; iTamas is isolated from DJOneHub’s device registration, command queue, media session and Dashboard. Maintainer iTamas addresses are also accepted only `com.eric3u.airsim`Open source users must replace the Relay when they replace the Bundle ID. `ALLOWED_BUNDLE_ID` and APNs credentials.

New installations require re-complete Samsung Pairing, Notification Authorization, CallKit/PushKit registration and Watch companion installation.

GitHub Release In the `iTamas-iOS-<version>-unsigned.ipa` It's for re-signing. arm64 Build product that does not contain `_CodeSignature` Or `embedded.mobileprovision`, Can't install directly. Can't just sign main App: Must be synchronized to replace and signed Watch ApptheLive Activity Extension With Notification Service Extension the Bundle IDtheentitlements and provisioning profile. If you lose the shared keychain group,App No texting key, cloud texting remains clear. Public Release Should not upload containing development equipment UDID the development/ad hoc IPA.

### Clean pack with sideload candidate packs

From the `CODE_SIGNING_ALLOWED=NO` Built `.xcarchive` Or `.app` Create an unsigned IPA (output directory must already exist, file cannot be overridden):

```sh
sh iOS/scripts/package-unsigned.sh /absolute/path/iTamas.xcarchive /absolute/path/iTamas-full-unsigned.ipa full
sh iOS/scripts/package-unsigned.sh /absolute/path/iTamas.xcarchive /absolute/path/iTamas-sideload-unsigned.ipa sideload
sh iOS/scripts/test-package-unsigned.sh
```

`full` Keep Watch and Live Activity;`sideload` Remove Watch from temporary copies only, and still retain Live Activity without modifying the source archive. Both packages exclude AppleDouble (`._*`), `__MACOSX`The script rejects signed code and does not impersonate development signature packages as unsigned packages. Candidate packages still need sideload tools to re-sign, match Bundle IDs and permissions for primary apps and Live Activity extensions; use full packages or official TestFlight when required for Apple Watch. Removing Watch and cleaning ZIPs is not equivalent to confirming fixes for ”unloading” of a sideload tool.

## Verbose Log Debugging

Enable detailed recording in Settings → Debug → Verbose Log Debugging and then reproduce the issue. Supports VoWLAN, VoBLE, and Cloud Mode; Native logs can also be viewed on Bluetooth or offline. The switch will remain until the next start.

- Call Screening includes Bluetooth media attribution, audio engine, CallKit and cloud call events.
- Use VoWLAN and VoBLE special filter; old AT/USB filter removed. Detailed exceptions include stages, source files/functions/line numbers, NSError domains/codes, causes of failure and up to four levels of underlying errors, and desensitize URLs, tokens, and long numbers in error text. VoWLAN statistics distinguish engine operation, capture callbacks, up and down bytes, and peaks.
- VoBLE dial failure will be in `dial_command` Stage retains detailed reasons for rejection and error prompts after falling back to dialing page. Each time a user dial is reserved before sending, lost receipt or restarting the app will not be reused; it will not be automatically redialed.
- Top right export button saves UTF-8 `.txt` File; check and mask personal information before sharing.
- This page only refreshes local bounded logs on time and does not automatically request Relay or Android. Use Manually Read Android Logs when you need to supplement Android Logs (a verified VoWLAN connection is required).
- Clear button only clears native debug log and read copy of Android log, not delete remote logs, call logs or SMS messages.
- The bounded, unindicated base audio start-up stage remains when detailed recording is not turned on; the call PCM, pair key, and Push token should not be written to the log.

## Security and Privacy

- VoWLAN Secret is saved in Keychain and not written to UserDefaults or logs.
- Pair with X25519, HKDF-SHA256 and AES-256-GCM.
- Control requests with HMAC-SHA256, time window and nonce replay.
- Calls PCM are handled only in memory and network streams, not down.
- The log and error interface must not display device Secret, HMAC, Push token or full media address.

## Current status

Emulator build and test covers major protocols and transfer options. Apple signature, physical iPhone/Apple Watch installation, Samsung live dial-up, two-way voice, SMS and background push acceptance are still required before the official launch.

### Variable Size Window with iPhone Duo

The dial-up and call pages are arranged with window width and height. Text messages use native bar and support iPhone cross-screen. Xcode 27.2 builds and 10 orientation tests, verifying folded/expanded text drafts and dial content retention, dark and large font layout in Duo emulators; also fix call coverage that grabs clicks by native navigation. Live audio, hardware folds, and frame rates have not yet been accepted. [iPhone Duo Fit Instructions](../docs/iphone-duo-adaptive-ui.md). 

### Desktop and Lock Screen widget

The system native plan implements desktop small, medium, large, iPad oversized, and lock screen circular, rectangular, inline widgets. Displays the recently synchronized device status, update time and redacted call logs, and the entry jumps to the App page. No updates for more than 5 minutes show “Status pending refresh”, so that the device is offline.

Real Resigns need to configure the same App Group for the main app and Live Activity/Widget extensions, and build settings `AIRSIM_WIDGET_APP_GROUP` Replace the group logo under your own developer account; default `group.com.example.airsim.widgets` For example only. See more [Small component implementation, signature and acceptance](../docs/widgets.md). 
