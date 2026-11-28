# Pure Local Mode Implementation Plan

> **For agentic workers:**REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.**Goal:**Set the top slide to open pure local; multiplex VoWLAN+VoBLE, confirm that the full link iTamas Relay request is banned after Android/AVF emptying, support secure exit recovery.**Architecture:**Independent persistent policies take precedence over media/push preferences; dual ends synchronize with revision number and idempotent operations, negotiated by certified local link. all Relay I/Os use a uncancellable, intergenerational isolated unified outlet; UI is derived from state machines and cannot write false ends to take effect.**Tech Stack:**Swift/SwiftUI/CryptoKit, Java/Android Existing encryption dependencies, Go standard library; XCTest, Android JVM tests, Go tests.**Spec:** `docs/superpowers/specs/2026-10-29-pure-local-mode-design.md`

## Global Constraints

- The user has requested to implement the design. This document is not a functional completion receipt.
- Multiplex `localDual`Show Name Hold `VoWLAN+VoBLE`,does not change saved enum value. First time enter save snapshot, repeat entry/restart is not overwritten.
- ”Lock screen call alerts may be limited after cloud push is turned off.” Must be resident; VoiceOver available; active calls do not switch.
- Both ends are confirmed until they are active; old Android/AVF, mismatched identities, unknown abilities cannot be considered a success.
- Tailscale does not query Relay, but local matchmaking authentication, signature, anti-replay and control/PCM port proof do not decrease.
- The original working directory and isolated copy have unsubmitted manual feedback/tunnel recovery candidates and display name modifications must be retained; these must not be misincorporated into this task submission.
- No pushing, merging, deploying, posting, installing or changing device permissions, no uploading real feedback, no making real calls/texting.
GitHub update preferences unchanged; no external communication is claimed by the system, VPN or carrier.

## Review Focus

1. Concurrently created, retried or redirected when turned on  HTTP/WebSocket No strategy should be crossed, nor should old results be applied after exit (Tasks 2–4). 
2. BLE With  WLAN Matchmaking identities are different, but the same  iPhone Should be able to control their own affairs across links; other paired devices cannot fake exits (Tasks 1–3). 
3. After the Android native exit, tie, reload lost identity or old ACK arrives, you must not automatically restart the dock or false positive completion (Tasks 1, 5).
4. Android reachable and AVF not reachable/old version cannot claim that the entire link has been stopped; persistence failure must not ACK(Tasks 2–3).
5. Quit expired call/sms cloud events and repeat SMS commands in pure local time; late PushKit callbacks still comply with platform requirements (Tasks 2–4, 6).

## Document Organization and Submission Boundaries

- Create a small policy/protocol/I/O gate unit, keep existing AppModel and Service only wiring, no refactoring.
- New Swift file join `iOS/iTamas.xcodeproj/project.pbxproj` Corresponds to the main App/test target; Watch uses shared policy snapshots, not bringing the iOS-only controller into the watch target.
- The new Android class is located `android/phone-control-app/src/com/itamas/`The test is located in `test/com/itamas/`Go to Go `module/module-agent/` Inside the sub-file.
- Save the current diff manifest/patch to a scratch ignored by this task before first execution, record HEAD `a68bf44` Differences from all existing candidates; share files to hunks distinguish task changes, cannot `git add .`. 

## Synchronous Interface (Tasks 1–5 Common Contract)

Added only authenticated local access `GET /api/local-mode`, `POST /api/local-mode`Use of BLE `local_mode_status`, `local_mode_set`,body is the same. Do not call via cloud command entry.

Request field:`version=1, agent_id, operation_id(UUID), enabled, expected_revision(UInt64), owner_public_key(base64 Ed25519), signature(base64)`. Exit the same owner when entering, the snapshot is left on the server side instead of the request arbitrary injection. Server check method, field, length, current agent, current revision, authentication source, and then change status. `401/403`, `409 revision_conflict/active_call/owner_mismatch`, `501 unsupported`, `503 agent_pending/draining`;No error clears persistent disable policies.

Designer implementation choice: The existing WLAN record ID is a secret fingerprint, BLE uses a separate peer identity and cannot be directly equated. iPhone generates and persistently saves a dedicated Ed25519 ownership key in Keychain, the original private key is never transferred. Signature content fixed UTF-8:`airsim-pure-local-v1\n<agent_id>\n<operation_id>\n<0 Or 1>\n<expected_revision>`.owner is the public key SHA-256. The first opening must also pass the original pair authentication, and cannot enter with a self-signed public key; subsequent exits match the save owner. This allows two paired local links to use the same proof of ownership without adding weak management ports.

Response field:`version, agent_id, enabled, revision, last_operation_id, owner_fingerprint, source(remote|android_local), drained, avf_required, avf_confirmed`.WLAN ACK uses the current request pairing key to complete state and request nonce for HMAC proof, but accepts it after client validation; BLE uses existing session authentication encryption. You cannot use any 200/JSON plaintext HTTP as valid proof. AVF can execute the same signature request with an existing Android→Agent channel, restrict callable sources; you must not trust the fake owner header of the client.

Status commit order: Write Disk Disable Policy/Snapshot → Incremental Generation Ban New I/O → Cancel/Wait for Old I/O to Complete → Discard Cloud Upload Backlog but Keep Local Records → Necessary AVF Confirmation → ACK. If mid-way fails, remain disabled and provide pending status; exit recovery must also be continued after process crashes.

### Task 1: Pure Strategy, Ownership and Agreement Contracts

**Files:**Create `iOS/iTamas/PureLocalModePolicy.swift`, `iOS/iTamas/PureLocalModeProtocol.swift`, `iOS/iTamasTests/PureLocalModeTests.swift`; create `android/phone-control-app/src/com/itamas/PureLocalModePolicy.java`, `PureLocalModeProof.java`, corresponding tests and `test-pure-local.sh`; create `module/module-agent/local_mode_protocol.go`, `local_mode_protocol_test.go`.**Interfaces:** `PureLocalSnapshot` Save native pre-entry mode/notification and transactions grouped by agent;`PureLocalCommand/Status` Corresponds to the above wire.Swift `PureLocalModePolicy.reduce(state:event:) -> State`, Java `PureLocalModePolicy.apply(State, Command, AuthenticatedPeer, boolean callActive) -> Transition`;Go check function `verifyLocalModeCommand(cmd localModeCommand, agentID string) error`Pure model does not start the network.

- [ ] Write test: First save/repeat retention, offline pending, expired ACK, retrace A snapshot, Android native exit to disable auto-reentry, owner error, revision error, invalid signature, active call rejection, snapshot corruption conservative disabled. Use the same fixed key/message/signature vector across languages, no true key.
- [ ] Run a new test to confirm failure due to lack of behavior; implement minimum state machine, encoding/verification and Keychain adapter; fail to load private key can not generate new identity pretending to be the original owner.
- [ ] Verify:`sh android/phone-control-app/test-pure-local.sh`; `cd module/module-agent && go test ./...`; XCTest `PureLocalModeTests`.Expected: All pass, signature vectors are consistent, replay reject.
- [ ] Submit only new model/test/target configuration hunks for this task.

### Task 2: Android Persistence Strategy and Exit Downtime

**Files:**Create `PureLocalModeStore.java`, `RelayEgressGate.java`, `PureLocalModeCoordinator.java`, corresponding tests; modify `StandaloneAgentStore.java`, `StandaloneAgentService.java`, `StandaloneRelayClient.java`, `StandaloneWebSocket.java`, `StandaloneCloudMediaManager.java`, `StandaloneSMSStore.java`, `NotificationForwarder.java`, `FeedbackUploader.java`, `MainActivity.java`.**Interfaces:** `PureLocalModeStore.read()/commit(State)` Must confirm persistence results synchronously;`RelayEgressGate.acquire(Closeable cancellation) -> Lease`, `disableAndDrain(timeoutMillis) -> boolean`, `Lease.isCurrent()/close()`; `PureLocalModeCoordinator.status()/apply(command, authenticatedPeer)` Return to contract status, Android native exit walk separate local entrance.

- [ ] Write count transfer and controlled blocking I/O test: request count is zero after disable; cancel, unempty not ACK; old service restart/registration can not be lifted; disabled SMS still in local inbox but not into cloud queue; exit no reissue; Android natively quit revision better than old retry.
- [ ] Observe RED; implement persistent policies and cancel gates. Check all `openConnection`/Socket/Relay call, prevent auto-redirect leaks; connections can only be sent after registration in the gate, and all finally release leases. Network is allowed after initialization from disk.
- [ ] Display current mode and native confirmation exit entry on Android page; disable cloud switch/feedback upload instead of hiding; do not stop local gateways and Shizuku/Telecom.
- [ ] Validation `sh android/phone-control-app/test-pure-local.sh && ./android-standalone/test.sh`.Expected: New Test and #12/#13 Regressions are all passed; submit only this task change.

### Task 3: Local negotiation and AVF full confirmation

**Files:**Modify `VoWLANControlPolicy.java`, `VoWLANControlGateway.java`, `AgentClient.java`, `StandaloneAgentGateway.java`, `PairingServer.java`, `voble/VoBLEGatewayService.java`; create Go `local_mode.go`, `local_mode_test.go`, `relay_egress.go`, tests; modify Go `main.go`, `push.go` and the actual cloud command/media sending entry (I/O list first).**Interfaces:** Use of WLAN `matched` Paired record construction `AuthenticatedPeer`,BLE uses the authenticated session after decryption; authentication facts cannot be derived from the request field. Android coordinator calls AgentClient `localModeStatus()/setLocalMode(Command)`; Go handler `(*agent).localMode(http.ResponseWriter,*http.Request)`Protected by original certification/access middleware.

- [ ] Write test: unauthenticated / signed error / replay rejection, WLAN↔BLE same owner exit, different owner reject; ACK state is modified / nonce rejected; AVF is not online / legacy can only be pending; Relay/APNs are not required for first pure local pairing; AVF process restart does not resume cloud tasks.
- [ ] Observe RED; Access Policy API with BLE control commands without polluting the call session. AVF persistence covers all Relay requests as well as gate, and application layer cloud switches cannot be overridden.
- [ ] Validation `./android-standalone/test.sh`, `cd module/module-agent && go test ./...` and `go test -race ./...`.Expected: By, Agent No network side effects; submitted.

### Task 4: iOS Full Relay Export Constraint and Security Cancellation

**Files:**Create `iOS/iTamas/RelayEgressGate.swift`, `iOS/iTamasTests/RelayEgressGateTests.swift`; modify `ConnectionModePreference.swift`, `VoIPPushController.swift`, `BackgroundStandbyController.swift`, `IPhoneCloudCallSession.swift`, `WatchCallCoordinator.swift`, `LiveActivityController.swift`, `AgentVerboseTrace.swift` And retrieve the other direct Relay sent entrance found.**Interfaces:** `RelayEgressGate.shared` Use a persistent policy to decide whether to disable it at initialization;`send(_ request: URLRequest) async throws -> (Data, URLResponse)`The Controlled WebSocket Factory`disableAndDrain() async -> Bool`, `enableAfterRestore()`All of the missions are epoch.`CloudSignalingPreference.isEnabled` and routing policies return valid values subject to pure local constraints, retaining raw preferences for recovery.

- [ ] Write the URLProtocol/controlled socket test, overwrite registration, token, cloud self-test, cloud control, polling, feedback, Watch/Live activity; actual send count 0 after each entry is disabled, local API is not affected. Cancel/redirect/old responses cannot be resurrected after exit.
- [ ] Observe RED; converge direct URLSession/Socket to gate. Log off relevant subscriptions upon entry, cancel tasks, do not send logout Relay requests; handle legacy PushKit platform callbacks with existing legitimate CallKit paths, do not access Relay, do not execute old commands.
- [ ] Validation of XCTest `RelayEgressGateTests`, There are already PushKit/CallKit/routing tests and iOS full test; Expected: Pass, no new sensitive logs. Commit.

### Task 5: iOS transaction coordination and first pairing

**Files:**Create `iOS/iTamas/PureLocalModeController.swift`, `iOS/iTamasTests/PureLocalModeControllerTests.swift`; modify `iTamasAPI.swift`, `APIModels.swift`, `VoBLECentralController.swift`, `VoBLEDeviceHub.swift`, `AppModel.swift`, `SamsungPairingView.swift`, `VoBLEPairingView.swift`.**Interfaces:** `@MainActor PureLocalModeController` Exposure Observable `state`, `enter() async`, `requestExit() async`, `resynchronize() async`, `refreshPeerStatus() async`Enter native prefs, current binding identity, local transport, call-active prefix, and Task 4 gate.`iTamasAPI.localModeStatus()/setLocalMode(_:)` Verify ACK, BLE returns the equivalent state.

- [ ] Write test: persist / stop the native machine and sync; disconnect to confirm; restart continue to enter / exit; old end need to upgrade; replace the ACK without taking A to B; cancel automatic re-entry after Android native exit; first unpaired can open and complete local pairing; A→B→exit does not background change A; local API fails do not call cloud fallback.
- [ ] Observe RED; implement coordinator, save snapshot only for the first time. Binding changes invalidate the current ACK. Exit must be confirmed remotely before unblocking the native gate; permission/ownership fails to retain interpretable state.
- [ ] Mode Valid Value Force `localDual`Original selection and notification preferences remain recoverable; matchmaking callbacks must not bypass pure local re-enable the cloud.
- [ ] Validation of XCTest `PureLocalModeControllerTests` Plus existing `VoWLANNetworkRecoveryTests`, `DeviceCallActionRouterTests`, `VoBLEMultiDeviceTests`.Expected: All passed; submitted.

### Task 6: Set top slider and cross-end integration acceptance

**Files:**Create `iOS/iTamas/PureLocalModeSection.swift`, `iOS/iTamasTests/PureLocalModePresentationTests.swift`; modify `iTamasSetupView.swift`, iOS target entries, Android test runner, associated README and design status; new `docs/pure-local-mode-verification.md`.**Interfaces:** `PureLocalModeSection(controller: PureLocalModeController, callActive: Bool)`,only delegate coordinator does not write networking preferences directly; drag to the end of the track triggers once, fallback/cancel zero times; accessibility button walks the same action. Status copywriting mapping from spec.

- [ ] Write UI status/interaction tests: swipe complete once, drag interrupt, VoiceOver, active call disable, exit confirmation cancel, pending/incompatible/effective/pair exit, cloud self-test and upload entry disabled.
- [ ] Observe RED; implement the first Section of the Form, then preserve the original Run Mode Zone and `VoWLAN+VoBLE` Name, not misnomer two endpoints have been online.
- [ ] Final verification:`./android-standalone/test.sh`, `cd module/module-agent && go test ./...`, iOS `xcodebuild ... test` In full measure,`git diff --check`;iOS generic device and Android release-free debug build validation. The emulator will write the exact destination to the verification record after selecting the available device, without installing the physical device.
- [ ] Press spec to do a full branch independent review; important issues are fixed by RED→GREEN, and then fully tested. Record all uncovered device/system conditions and existing baseline failures, not replace the test with physical device grab bag.
- [ ] Documentation records the actual passed commands, code versions, request count test ranges, unfinished physical device checklists; local submission only, not pushed or published.

## Plan a self-test

- Design Chapters 1–2 → Tasks 1, 4, 6; 3–5 → Tasks 1–5; 6 → Tasks 2–5; 7–9 → Task 6 and each task tested.
- All cross-end interfaces share version 1 / agent identity / operation ID / revision / ownership proof; localDual raw value is unchanged.
- ACK requires identity and content integrity in addition to functional status, especially not HTTP 200 as a full link.
- Existing mode owner identity across WLAN/BLE is a constraint of actual code confirmation. New signature proof of ownership is an implementation choice for this plan, and needs to be confirmed in the plan review.
Native: Cross-task state machine and I/O gate coupling is higher, implemented by the same context, and independent overall review.
