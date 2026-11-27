# Local Dual-Link and Multi-Android Implementation Plan

> **For agentic workers:**REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.**Goal:**Connect multiple Android devices simultaneously with the same iOS iTamas, support local VoWLAN+VoBLE dual standby, specified device dial-out, call-up source, and call-only alerts from other devices in the call.**Architecture:**Shared Discovery Portal manages multiple isolated device sessions; device coordination layer unifies authenticated VoWLAN/BLE identity, call registry and unique media lease independent of default dial selection. Follow existing Android Telecom, encryption control and PCM protocol, no cross-transmission migration during calls; locks all commands by source device.**Tech Stack:**Swift/SwiftUI/Combine, CoreBluetooth, Network, CallKit, UserNotifications, ActivityKit; Existing Java Android Bridge; XCTest, JVM/Real Local TCP testing. Minimum iOS 16.3, Android API 29, targetSdk 35, no third-party dependencies introduced.**Spec:** `docs/superpowers/specs/2026-10-17-local-dual-link-multi-android-design.md`(The user replies ”Start” to approve the design and replies ”Do” to select the recommended Native way).

## Global Constraints

- Retain single VoWLAN, single Bluetooth, cloud, auto mode, new ”local dual channel”; default preferences are not changed silently.
- Multi-Android is really connected/standby at the same time, accept at least two, do not replace the connection with save pair list.
- Specifies that the device is offline not borrowing another dial-out; answer/reject/hang-up only operates the source device.
- When A calls B only alerts, does not interrupt A, does not automatically answer, reject, hang up or start PCM/down volume for B.
- Hold all audio at a time. Keep devices and transmission locked during calls; no dark redial or migration links.
- Dual channel does not force Relay/PushKit, no increase in Relay polling; CallKit native integration is separated from cloud switch.
- Retain HMAC, nonce, timestamp, BLE authentication/encryption with replay windows; restoring connection does not equal restoring authentication online.
- Keep old credentials, SMS and device records; do not erase user data or override keys for new pairings.
- Not to fall back fixed pair IPv6, SMS Navigation, Bluetooth UI Catton and Samsung Lowest Volume Policy.
- All old work tree changes are reserved; /push/release/production deployment is not submitted in this round. Device installation is clearly authorized and cannot be used with previous bugfix installation permissions.

## Review Focus

1. A, B the  callID/Same number: must be isolated; double transmissions report the same phone but must go heavy (Task 1, 4). 
2. Default dialing device change, B disconnect, A late asynchronous reply: Cannot rewrite the device being spoken or release another audio (Task 1, 2, 4).
3. iOS restore multiple peripherals, system Bluetooth switch, cancel one pairing: You can’t just restore the first, card main thread or cancel all devices (Task 2, 6).
4. Old Global  VoWLAN Credentials, new pairings are still in progress, manual address change: HTTP 200 When the certification is successful (Task 3). 
5. Backstage B caller/notification click/cloud real VoIP Push: You can’t cover A’s CallKit/Simpression Island, and you can’t miss the PushKit reports that must be completed (Task 4, 5, 6).

## Document Structure and Responsibility

| File | Liability |
| --- | --- |
| New `iOS/iTamas/DeviceCallRegistry.swift` | Device Domain Call Key, Event De-Regulation, Final and Master Call/Reminder Policy, No Network or UIKit operation |
| New `iOS/iTamas/VoBLERadioController.swift` | Unique CBCentralManager, Scanning, Peripheral Callback Distribution and System Multi-Peripheral Recovery |
| New `iOS/iTamas/VoBLEDeviceHub.swift` | Life cycle of each BLE control/call/media session and certified directory |
| Modifications `iOS/iTamas/VoBLECentralController.swift` | Retain as a single peripheral authentication control session, move out of ownership of global scan/default device |
| New `iOS/iTamas/LocalDeviceDirectory.swift` | Multi-device routing and authentication capability confluence, device-level VoWLAN sessions, and local event subscriptions |
| Modifications `iOS/iTamas/VoWLANAuth.swift`, `SamsungPairingClient.swift`, `SamsungPairingView.swift`, `VoWLANController.swift` | Device-level credentials, pairing transactions, shared discovery and legacy compatibility |
| New `iOS/iTamas/DeviceCallActionRouter.swift` | Binding non-drift operation of source device/transmission/system UUID with unique media lease |
| New `iOS/iTamas/OtherDeviceCallReminder.swift` | De-heavy, revocation, and source-clear local notification of secondary caller prompts |
| Modifications `iOS/iTamas/AppModel.swift`, `CallKitController.swift`, `VoBLECallCoordinator.swift` | Replace single global source assumptions; access registry, action routing and media authorization |
| Modifications `iOS/iTamas/ConnectionModePreference.swift`, `VoBLEModeController.swift`, `iTamasSetupView.swift`, `PhoneViews.swift`, `VoBLEPairingView.swift` | New mode, dial-up device selection, device status and paired operation target |
| Modifications `iOS/iTamas/BackgroundStandbyController.swift`, `LiveActivityController.swift`, `RootView.swift`, `WatchCallCoordinator.swift`, `iOS/Shared/WatchCallPayload.swift`, `iOS/Shared/iTamasLiveActivityShared.swift` | Source protection for secondary reminders, deep chain and existing Master Call Display/Watch actions; no new Watch Direct connection |
| Add device domain XCTest file, modify `iOS/iTamasTests/iTamasTests.swift` and `iOS/iTamas.xcodeproj/project.pbxproj` | Units and Producer/Consumer integration regression, all new files must be targeted |

Nomenclature is a planned interface convention, not an existing implementation. Task 1–3 preserves existing single-machine functionality through adapters, Task 4 connects full multi-machine behavior, Task 5 opens the entry mode; you must not mark unfinished capabilities online in intermediate tasks.

## Validate command convention

By The `xcrun simctl list devices booted` Select a test simulator that has been launched, fill in the actual ID `SIM_ID`,cannot misuse physical Air UDID; test does not use production Bundle configuration. Run the new test observation fail each stage first, then run the entire iOS test target; do not consider compile success or 0 tests as pass.

```sh
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -destination "platform=iOS Simulator,id=$SIM_ID" \
  -derivedDataPath /tmp/iTamas-multi-device-tests -jobs 2 \
  CODE_SIGNING_ALLOWED=NO test
```

New Test First Round `-only-testing:iTamasTests/<TestClass>`,eventually you must remove the filter execution full set. Use real local TCP/Authorization fixtures with controlled response; only CoreBluetooth and system notification delivery boundaries need to be replaced, not mock registry or action routing itself.

---

### Task 1: Device Domain Call Registry with Unique Owner

**Files:**Create `iOS/iTamas/DeviceCallRegistry.swift`, `iOS/iTamasTests/DeviceCallRegistryTests.swift`; modify `iOS/iTamas/AppModel.swift`, `iOS/iTamas.xcodeproj/project.pbxproj`.**Interfaces:**
- Produces `DeviceCallKey: Hashable, Sendable { agentID: String, callID: String, generation: UInt64 }`. 
- Produces `DeviceCallEvent: Sendable { agentID: String, callID: String, replacesCallID: String?, state: CallLifecycleState, transport: CallTransport, transportEpoch: UInt64, backendGeneration: UInt64?, number: String?, direction: String }`. 
- Produces `DeviceCallEffect` cases `present(DeviceCallKey)`, `remind(DeviceCallKey)`, `update(DeviceCallKey)`, `dismiss(DeviceCallKey)`, `ended(DeviceCallKey)`. 
- Produces `DeviceCallRegistry.apply(_ event: DeviceCallEvent) -> [DeviceCallEffect]`, `activate(_ key: DeviceCallKey) -> Bool`, `finish(_ key: DeviceCallKey)`, `latestEvent(for key: DeviceCallKey) -> DeviceCallEvent?`, read-only `active: DeviceCallKey?`, `ringing: [DeviceCallKey]`. 
- Registry generates a unified call generation; BLE/VoWLAN transportEpoch is an independent input and cannot be compared to each other to decide who is new. alias only accepts the provisional→authority ID corresponding to the authentication operation of the same device, and does not guess by number or time.

- [ ] **Step 1:** Write `testSameRawCallIDOnTwoAgentsDoesNotCollide`(B ringing after A active gets B reminder, active remains A);`testTwoTransportsForSameBackendCallRemindOnce`(Different transportEpoch does not generate a second reminder);`testEndedTombstoneRejectsLateRinging`; `testProvisionalAliasCannotAdoptAnotherAgentsCall`. 
- [ ] **Step 2:** Register source file and test target, only run as agreed `DeviceCallRegistryTests`Identifying lack of action leads to failure.
- [ ] **Step 3:** Implement the pure state machine above; final state anti-reflow and same key processing must be idempotent. The existing AppModel single call/end entry is packaged with an authenticated agentID event; existing users dial/receive intent to call activate, fail/end call finish, and not get remote ownership due to receiving Android native active.
- [ ] **Step 4:** Increase consumer testing `testLegacyIngressDoesNotEndAnotherSourceOnLateResult`Inject A/Late B from the actual entrance of AppModel, not only the new helper.
- [ ] **Step 5:** Run new and entire iOS suite; check diff, no commit, record the range of changes that can be independently reviewed.

### Task 2: One Bluetooth Radio, Multiple Isolated Sessions

**Files:**Create `iOS/iTamas/VoBLERadioController.swift`, `iOS/iTamas/VoBLEDeviceHub.swift`, `iOS/iTamasTests/VoBLEMultiDeviceTests.swift`; modify `VoBLECentralController.swift`, `VoBLECallCoordinator.swift`, `VoBLEPairingView.swift`, `AppModel.swift`, project target entries.**Interfaces:**
the Consumes Task 1 `DeviceCallEvent` With the registry.
- Produces `@MainActor VoBLERadioController`, `start()`, `stop()`, `connect(peripheralID: UUID)`, `cancel(peripheralID: UUID)`; published `discoveredPeers: [VoBLEDiscoveredPeer]`A single CBCentralManager retains an existing restoration identifier.
- Single peripheral `VoBLECentralController` By `init(radio: VoBLERadioController, peripheralID: UUID, pairingStore: any VoBLEPairingStoring)` use of shared radio; its existing `send(...)`The authentication and media writer APIs remain adaptable. Canceling one session cannot call shared stopScan/cancel other sessions.
- Produces `@MainActor VoBLEDeviceHub`, `start()`, `stop(except agentID: String?)`, `session(for agentID: String) -> VoBLECentralController?`, `forget(agentID: String) async throws`and the `onCallEvent: ((DeviceCallEvent) -> Void)?`. The directory is based on the authentication key only. Use the peripheral ID temporary slot before authentication, and do not use cache peripheral UUID to determine the pairing online.
- Default dial-up session adapts existing stand-alone entry via independent selection; unchecked devices maintain connection/event reception, but status cannot override default session or current call.

- [ ] **Step 1:** Write `testTwoAuthenticatedSessionsStayConnectedWhenDefaultChanges`, `testDisconnectBDoesNotFailAPendingCommand`, `testRevokeBDoesNotStopSharedScanOrDisconnectA`, `testRestoreAdoptsEveryEligibleOSPeripheralAndRequiresFreshAuth`Drive the real hub/session with a specific two peripheral identity and a separate response Bluetooth boundary.
- [ ] **Step 2:** Run only `VoBLEMultiDeviceTests`Observing the original hypothesis leads to failure.
- [ ] **Step 3:** Move Scan, Recovery and Central Callback Distribution into Radio, route to the respective session by peripheralID; each unit retains separate shards, replay windows, commands, and cancels. Known devices shake hands in turn, handshakes complete control sessions are standby in parallel; unfamiliar devices enter one-time pairing only after user selection.
- [ ] **Step 4:** Hub keeps VoBLECCallCoordinator for each, but media engine starts late; increases `mediaPermission: (VoBLECallIdentity) -> Bool` Authorized entry, not received when Task 1 active ownership is not available `active` Start the media. Default session old features are adapted by the same code, without keeping two sets of BLE controls.
- [ ] **Step 5:** Increases `testPairingWorkAndCredentialIOStayOffMainThreadForBothPeers`, `testBluetoothToggleDoesNotRestoreOnlyFirstPeer`, `testStandbyPeersNeverRequestPCM`Run the full iOS suite, keeping the existing 3-second short break chain recovery policy for the same callID/generation.

### Task 3: Multi-Device VoWLAN Credentials, Authentication Routes, and Event Subscriptions

**Files:**Create `iOS/iTamas/LocalDeviceDirectory.swift`, `iOS/iTamasTests/LocalDeviceDirectoryTests.swift`; modify `VoWLANAuth.swift`, `VoWLANController.swift`, `SamsungPairingClient.swift`, `SamsungPairingView.swift`, `AppModel.swift`, project entries.**Interfaces:**
- Produces `LocalDeviceRoutes { agentID: String, vowlan: VoWLANEndpoint?, bluetoothReady: Bool }`VoWLAN can only represent the certified endpoint, not bear the credentials clearly displayed.
- Produces `@MainActor LocalDeviceDirectory`, `routes(for agentID: String) -> LocalDeviceRoutes?`, `api(for agentID: String) -> iTamasAPI?`, `verify(agentID: String, endpoint: VoWLANEndpoint) async throws`, `forget(agentID: String) async throws`, `onCallEvent: ((DeviceCallEvent) -> Void)?`Consume Task 2’s certified BLE directory without rebuilding CBCentralManager.
- Produces `VoWLANCredentialStore.load(agentID: String) -> VoWLANCredential?`, `save(_ credential: VoWLANCredential, agentID: String) throws`, `remove(agentID: String)`Keep the old no-reference API for old single calls that have not been migrated, and all new multi-machine routes must explicitly specify the agentID.
- Matchmaking Transaction Generation Temporary  credential, No replacement of the global key in use. claim After that key  HMAC Health Check Confirms Source  agentID Only submit associations; cancellation or failure does not affect old associations.Bonjour claim Can continue to use link local  IPv6, Control endpoints are still in use  IPv4 Broadcast/manual routing, can’t get stuck in non-existent due to want to get port proof  IPv6 PCM Routing.

- [ ] **Step 1:** Write `testPairingBDoesNotOverwriteACredentialOrRoute`, `testWrongHealthIdentityCannotJoinTwoTransports`, `testLegacyCredentialMigratesOnlyAfterAuthenticatedBinding`, `testHTTP200WithoutHMACNeverMakesDeviceReady`. 
- [ ] **Step 2:** Run with a controlled dual TCP Agent fixture `LocalDeviceDirectoryTests` And confirm failure; follow real HMAC calculation/nonce check, not mock authentication conclusion.
- [ ] **Step 3:** Separate VoWLAN share discovery from ”availability of current default devices”; keep separate APIs, validation generations, and event revisions for each certified device. Task 2 BLE identities are the same as VoWLAN identities to merge, and device names and numbers are not identity keys.
- [ ] **Step 4:** Subscribe to existing certified, approved connected devices `waitForCallEvent(after:timeout:)`At most one time poll per device, timeout 25 seconds; multiplex existing local polling avoidance policies when the old end does not support. All tasks bind the device/endpoint generation, forget that the device cancels immediately. Do not send the task to Relay or commit to continuous execution when the app hangs.
- [ ] **Step 5:** Test `testDefaultDialBindingDoesNotFilterBIncomingEvents`, `testEndpointReplacementDropsOldPollResponse`, `testManualRouteAndBonjourMergeKeepTheVerifiedAgent`, `testDeletedDeviceCannotReappearFromSavedRoute`;Run iOS suite, and run Android Standalone suite to protect manual/auto pairing with gateway authentication.

### Task 4: Source locked call action, CallKit and unique media lease

**Files:**Create `iOS/iTamas/DeviceCallActionRouter.swift`, `iOS/iTamasTests/DeviceCallActionRouterTests.swift`; modify `AppModel.swift`, `CallKitController.swift`, `VoBLECallCoordinator.swift`, `CallLifecycleStore.swift`, `WatchCallCoordinator.swift`, `iOS/Shared/WatchCallPayload.swift`, project entries.**Interfaces:**
- Consumes `DeviceCallKey`, `DeviceCallRegistry`Task 2 Hub and Task 3 Directory.
- Produces `LockedDeviceCallRoute { key: DeviceCallKey, transport: CallTransport, systemUUID: UUID }`. 
- Produces `@MainActor DeviceCallActionRouter`: `dial(agentID: String, number: String, mode: iTamasConnectionMode) async throws -> LockedDeviceCallRoute`, `answer(_ key: DeviceCallKey) async throws`, `end(_ key: DeviceCallKey, rejectIfRinging: Bool) async throws`, `sendDTMF(_ digits: String, for key: DeviceCallKey) async throws`;The internal pair keeps the target snapshot for each dialing, not re-parsing with the current UI selection.
- Produces `DeviceMediaLease.acquire(_ key: DeviceCallKey) -> Bool`, `release(_ key: DeviceCallKey)`The release of different keys must have no side effects.
- The answer/end/mute/DTMF path from CallKit delegate to handler must pass to action.callUUID and be resolved by a clear UUID→LockedDeviceCallRoute map; the old call can be adapted, but cannot borrow global currentCall when the map is missing. Watch actions also check UUID/agentID; older loads missing sources only allow matching of unique current calls.

- [ ] **Step 1:** Write `testSelectingBAfterADialDoesNotMoveLateDialResult`, `testBHangupAndDisconnectCannotReleaseAMedia`, `testCallKitActionForBDoesNotHangupCurrentA`, `testOfflineSelectedDeviceNeverDialsAnotherReadyDevice`. 
- [ ] **Step 2:** Run `DeviceCallActionRouterTests`The transmission boundary must be checked with precise parameters by the real Router call, not just asserting that an analog component exists.
- [ ] **Step 3:** Access all local dial-up, call-up, answer, and final entry; AppModel updates the main call to active/present effect, leaving A unchanged for remind effect. Answering B returns clear busy when encountering A activity, only prompts, and no commands to end A or answer B are sent.
- [ ] **Step 4:** Media Ready/Minimum Volume Takeover is only performed after the leaseholder has been explicitly dialed or answered. Android natively accepts B, even if it releases active, cannot be created by iOS without creating a remote PCM lease from iOS. Current transmission failure only takes the original path recovery/end logic, not alter alternate paths during calls.
- [ ] **Step 5:** Test `testWLANAndBLEIncomingForSameDeviceYieldSingleSystemCall`, `testRawCallIDCollisionOnTwoPhonesKeepsSeparateUUIDs`, `testIdleIncomingSelectionChangesSystemPresentationWithoutRejectingOtherAndroid`, `testCloudPushReportFailureDoesNotEndLocalA`Run full iOS, Android controls and PCM regression.

### Task 5: Local dual-channel entry, device status and secondary call alerts

**Files:**Create `iOS/iTamas/OtherDeviceCallReminder.swift`, `iOS/iTamasTests/OtherDeviceCallReminderTests.swift`; modify `ConnectionModePreference.swift`, `VoBLEModeController.swift`, `iTamasSetupView.swift`, `PhoneViews.swift`, `VoBLEPairingView.swift`, `BackgroundStandbyController.swift`, `RootView.swift`, `LiveActivityController.swift`, `iOS/Shared/iTamasLiveActivityShared.swift`, project entries.**Interfaces:**
- `iTamasConnectionMode.localDual` The persistence value is `localDual`Title: Local Dual Channel; startsVoWLAN=true, startsBluetooth=true, startsCloud=false, usesCallKit=true.`DialRouteSelector.preferred(...)` This device is only VoWLAN → BLE, not in the cloud.
- Produces `OtherDeviceCallReminder { key: DeviceCallKey, deviceName: String, number: String?, stillRinging: Bool }` With `@MainActor OtherDeviceCallReminderController`: `init(lookup: @escaping (DeviceCallKey) -> OtherDeviceCallReminder?)`, `consume(_ effects: [DeviceCallEffect])`; published `reminders: [OtherDeviceCallReminder]`.lookup Uses the current certified device data in the registry latestEvent and directory, only alerts are returned if it is still ringing and not the primary call; it is verified again before sending a notification. Notification ID is derived from the entire device domain call key stable and contains no number.
- `AppModel.otherDeviceCallReminders` Provide true status; notify userInfo of new events `other_android_incoming` Carry agentID/callID/coordinate layer generation. Click only to open and verify the alert source, do not automatically answer, and do not change the default dialing device.

- [ ] **Step 1:** Write `testLocalDualStartsBothLocalTransportsWithoutCloudOrPushKit`, `testLocalDualRouteStaysInsideSelectedAgent`, `testLegacyFourModePreferencesKeepTheirMeaning`;run first and observe the new pattern behavior is missing.
- [ ] **Step 2:** Access new modes and policies to cover all `.bluetooth`/`.vowlan` The pattern switch,`LocalModePreference`/`CloudModePreference` Old Boolean calls; whether or not to access Relay/PushKit always startsCloud, you cannot useCallKit infer that the cloud is open. Avoid new mode online but disable dial-up/CallKit. Start pairing entry can add Wi-Fi and BLE respectively, both independent, do not require users to complete another pairing first.
- [ ] **Step 3:** The dial-up device list displays two real local states for each device. The selection only affects the next dial-up; the original device deletes/forgets semantic hold. For the first time, five modes of setup page use system menu Picker to avoid five long titles crammed into segmented controls; no redoing the entire set of visual designs.
- [ ] **Step 4:** Write and achieve `testBReminderNeverReplacesACallOrActivityTimer`, `testDuplicateRingingCreatesOneNotification`, `testBEndedRemovesOnlyBReminder`, `testAEndsRevalidatesBInsteadOfAutoAnswer`.Front desk gives clear prompts and one tap to the source; background with no call mix local notification, obey system authorization, permission denied not blocking master call.
- [ ] **Step 5:** CallKit/Espresso continues to display the main call A; B does not reset A startedAt in other device reminder collections. B cancels the notification when it is finished, and the ringer cannot be revived. Busy notification operations do not implicitly “end A and answer B”; real VoIP Push still performs the required CallKit reports and completions without disguised cost notifications.
- [ ] **Step 6:** Run all iOS suite, keep the real hosted SwiftUI SMS navigation regression, and add a consumer test for the production event entry of reminders and notification click processing, not just the notification stand-in.

### Task 6: Full Regression, Compatibility and Real Machine Acceptance Preparation

**Files:**Modify `iOS/README.md`, `docs/voble-real-device-test-matrix.md`, `docs/superpowers/specs/2026-10-17-local-dual-link-multi-android-design.md`Sync Android component README and protocol tests only when you actually change the shared Android protocol, and you can’t modify Relay without need.**Interfaces:** Consume real AppModels, Hubs, Directory, Routers, and Reminders for Tasks 1–5; do not write a separate routing implementation in the test.

- [ ] **Step 1:** Cover at least two devices with the full production coordination chain ”connection → specify A dial out → B call alert → B end → A hang up → next pass pick B”; assert that the true issued command target, media start number of all times, A timing is not reset by B.
- [ ] **Step 2:** Added lock screen/restore state fixture: restore two OS peripherals, delete one, same device change address, old authentication result is late, task cancelled, permissions withdrawn. Assertion no current unreadable number with history number, no main thread authentication / continuous scan brush UI.
- [ ] **Step 3:** Run the full iOS XCTest,`sh android-standalone/test.sh`, `sh android/phone-control-app/test.sh`,two APK build/checkout, iOS Release unsigned full archive and `sh iOS/scripts/test-package-unsigned.sh`. Retain diagnostics and reports if infrastructure fails, not run tests with “build pass” instead.
- [ ] **Step 4:** Please confirm the identity of your iPhone, two Androids and the current connection address. After installation, check the connection between two devices simultaneously, specify dial-out, call source, A call B reminder, B is not over/over, Wi-Fi/Bluetooth independent disconnect and next standby link, lock screen recovery, bi-directional voice and Samsung volume; do not call real number, text or delete real device.
- [ ] **Step 5:** Record automation/real feedback/not executed in the test matrix itemizing; deliver after final fresh command validation, entire independent code review and handling important issues. Only confirm implementation does not equal authorization commit/push/Release/TestFlight, delivery clearly lists actions that have not been authorized.

## Plan to self-check

Design Sections 1–3 are implemented by Task 1/4 attribution and Task 5 schema/reminders, respectively; Section 4 connectivity/credentials are implemented by Task 2/3; Section 5 background/system constraints are implemented by Task 4/5; Migration and acceptance are implemented by Task 3/6.
- Review Focus’s five types of faults have named test attribution. Device Session, Transmission Generation, Unified Call Generation, System UUID and Media Lease are not the same status field.
- No cross-talk/cross-Android auto redial, no ”multi-device connection” to ”multi-device pairing cache”, no new Relay request timer.
- The entire plan should be implemented as an interface closely related project sequence; each task has a separate measurable delivery point, not pushing unfinished versions between tasks.

## Execution Handoff

The user has replied ”execute”, as recommended **Native** Implementation: The same executor is implemented and verified, and the entire change is reviewed independently. Progress and evidence are recorded in this program’s exclusive ledger; installation, submission and release still require separate authorization.
