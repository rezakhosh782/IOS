# iTamas Pure Local Mode Design

Date: 2026-10-29 (Asia/Shanghai)

Status: The user has confirmed the core behavior in the chat to interact with the entrance; this file is a complete design to be confirmed, not implemented, published or physical device retracted.

Code Baseline:`VoBLE` / `4a941b7`(Included by PR #12, #13), combined with tunnel recovery, pair status hints and manual feedback candidate changes retained by the current isolated build copy. Uncommitted code from the original working directory must not be overwritten. Worker deployment and device installation are still on hold.

## 1. Recognized objectives

- Restore the ”previous local mode” understood by the user, multiplexing the existing `localDual`No new media stacks.
- The top of the iOS settings page provides ”Swipe to open pure local mode”; exit button and confirmation popup.
- Local dual channel: same Android-first VoWLAN, you can select VoBLE before establishing a call; lock link after calling is established.
- Tailscale connects directly using Android’s VPN address, does not access, detect or verify the iTamas Relay; still verifies paired device identity, request signature, replay protection, and control/PCM ports.
- Stop Relay registration, heartbeat, commands, media, push sync and feedback upload at both ends. Local failure must not automatically fall back to the cloud.
- Maintains local pairing, phone calls, SMS, CallKit, local log export, and authentication reconnection after DHCP address change.
- Reset the settings; after confirmation, the two ends show effect. After exit, restore the previous configuration.
- Resident prompt: ”Lock screen call alerts may be limited after cloud push is turned off.” Provides VoiceOver equivalent action.

## 2. Target and non-target

Zero Relay Request means that the controlled iTamas client and agent no longer initiate any HTTP/WebSocket requests to configure Relay, built-in standby Relay, or redirect relays once the policy is in effect. It is not simply emptying URLs, nor does it just turn off audio relays. Suitable for local direct connection, auto reconnect, front background switching, startup recovery, manual operation, and error retry.

The sent network bytes cannot be withdrawn; during the switchover, disconnect and invalidate old callbacks. “Active” is bounded by native emptying completion and Android/Necessary Agent confirmation. You can’t describe the click slider moment as a two-terminal disconnect.

This feature is not a device firewall and does not promise OS, other apps, carrier phone/SMS, Apple services and VPN software. Tailscale itself may be via the control plane or DERP; it is not an iTamas Relay and cannot claim to be completely free of third-party servers. Strictly no Internet scenarios use local Wi-Fi, hotspots or Bluetooth.

Do not modify Relay backend protocol or deploy Worker, do not modify Tailscale/ACL, do not implement RCS, do not add fake audio maintenance, do not promise that the app will always be able to answer when it is strongly backed down. Do not automatically publish, install, upload TestFlight or push code.

Designer’s Choice: GitHub update check is a standalone feature, does not automatically rewrite its preferences due to ”Zero iTamas Relay”; this time does not extend to all external network zero requests. The interface cannot use ”complete disconnection” and other beyond the scope of copywriting.

## 3. Existing structure and drop points

### iOS

- `ConnectionModePreference.swift`: Already have `vowlan`, `bluetooth`, `cloud`, `automatic`, `localDual`; `CloudSignalingPreference` independent of media mode. so select only `localDual` Cannot be used as proof of zero relay for full application.
- `iTamasSetupView.swift`:Set up page `Form` First put in the entrance, existing run mode area followed; cloud notification and cloud/auto mode control disabled during pure local period and explain why.
- `AppModel.swift`:Concentrate and coordinate entry/exit, save a snapshot before entry, multiplex existing local dual-channel start and call link lock.
- `VoIPPushController.swift`, `BackgroundStandbyController.swift` And all Relay request entry: read the highest priority network policy uniformly; overwrite registration, token update, command, status query, diagnostics, self-test, media, notification forwarding, Watch/Live Activity cloud sync and feedback upload.
- `VoWLANController.swift` and local device directory: multiplex has paired identity and candidate endpoint validation, Relay online status cannot be used as a direct connection.

### Android / Agent

- `StandaloneAgentStore.java` It is understood `local_mode`, `cloud_enabled`But the highest-priority pure local policy requires a standalone, persistent, and cannot be overridden by old registry, old app or boot defaults.
- `StandaloneAgentService.java`, `StandaloneCloudMediaManager.java` Relay client: stop registration/heartbeat/event upload/command pull/media connection when entering, cancel retry and on-the-go tasks; local VoWLAN, VoBLE, Telecom, SMS services continue to run.
- `PairingServer.java`, `StandaloneAgentGateway.java`VoWLAN/VoBLE certified control channel: bearer mode negotiation and query. No cloud credentials or APNs token required for first local pairing.
- `FeedbackUploader.java`:Pure local period rejected before read/prepare upload, interface retains export and does not bypass policy by hiding manual entry.
- AVF Go Agent(`module/module-agent`, existing `push.go` etc.) Integrity judgments must be included. If Android is using AVF, only AVF confirms that it has closed its cloud tasks will show that both ends are in effect; you can’t just stop Android and let virtual Linux upload.

Type names, control routing, and file splitting are left to the implementation plan. Avoid pretending that APIs exist during the design phase. Reusing certified control protocols should be prioritized over adding unauthenticated management ports.

## 4. Operation and Status

| Status | Content that users see | Conditions that must be met |
| --- | --- | --- |
| Not turned on | Swipe open pure local; only VoWLAN/Bluetooth, no iTamas Relay connection | Original Mode Hold |
| Switching in this machine | Stop the cloud connection | Persistent Disable Policy, Undo Old Tasks; Ban New Relay Requests |
| Waiting for Android | This machine is turned on · Waiting for Android sync | This machine is empty; Android not confirmed or unavailable |
| Incompatible | Android/Agent needs to be upgraded | Old end does not support confirmation protocol, can’t lie about full link taking effect |
| It’s in force | Pure local turned on · synced currently bound Android | Current peer, policy version and required agent confirmation are valid |
| Quit | Recovering previous settings/waiting for Android sync | Confirmed by the user that recovery has not been completed |

VoiceOver provides the same explicit actions as swipe, and does not require drag gestures to be completed. The entry position and interaction has been specified by the user, no longer redo the full page layout.

Designer’s Choice: No entry/exit when there is an active call and prompt ”Please end the current call first”, do not hang up or change media link midway.

### Enter

1. Confirm no active calls, save the first pre-entry connection mode, cloud notification preferences and cloud configuration snapshot on affected end; repeat swipe/restart cannot override the original snapshot.
2. Atomic persistence native disable policy and action logo, stop related tasks and push subscriptions, scrap old network tasks generation, switch to `localDual`. 
3. Initiate idempotent switching through the certified VoWLAN or VoBLE channel of the currently paired device. The IP is variable and the target identity must not be changed.
4. Android persists before stopping cloud tasks; if AVF is available, sync to AVF and wait for real confirmation. Return policy, version, device identity and emptying results. Only full confirmation is in effect.
5. Failure, timeout, restart are reserved locally disabled; retry through local channel, do not use Relay to find the device.

### Quit

Users click ”Exit Pure Local Mode” and popup instructions will restore the previous cloud settings. Cancel does not change any status.

Designer’s Choice: After confirming, restore the affected Android/Agent pre-entry configuration via local channel first. Confirm and then restore iPhone snapshots and unlock policy. If the dock is not reached, the machine still disables Relay; cannot display the pending sync status as restored. If it crashes during exit, start the same idempotent transaction next time.

History calls/sms/notifications generated during pure local time are not automatically retransmitted to Relay. After exit, the configuration and new cloud subscriptions are restored; history SMS can still be synchronized locally by existing de-replication mechanism.

## 5. Sync, Old Client and Multi-Device

Designer’s Choice: The iOS switch is a local global network policy; Android’s ban cloud policy is this Android whole machine-level. Card confirmation is only for the current binding Android, and does not claim to control all historical paired devices.

Android records policy revision number and initiate pairing identity, retry carry operation identifier; late reply cannot override newer status. Pattern queries and changes use existing pairing authentication and anti-replay, no dependency on Relay token.

Android shows that this mode affects the entire cloud function; other paired iPhone’s normal registration/cloud switch cannot be lifted. Designer selection: The original originator can press the exit transaction to restore, and Android natively confirm exit can also be lifted.

Designer Choice (recommended after independent review): Before entering snapshots are saved according to Android identity and policy transactions. If you open the binding on A, it is explicitly told that A remains pure local; Renegotiate B on B, you cannot use snapshots of A for B. Exit only restores devices that are currently bound and controlled by the transaction, without modifying unbound A in background.

Designer’s Choice (recommended after independent review): Android native operation takes precedence over the automatic retry of iPhone. iPhone receives the native exit status of the newer revision number, cancel the old switch transaction retry, keep it disabled, show ”local pure local · Android exited”. Do not continue to display both ends and do not automatically switch Android; need users to click ”resynchronize” to explicitly open new transactions, or actively exit iPhone pure local.

Only support for old `local_mode` Fields but no new ability/status confirmation device, not complete support. Allows natively to stop Relay and explicitly require updates for Android/AVF; does not remove security verification for compatibility.

New unpaired iPhone can be turned on first: ”Natively powered on · Waiting for local pairing”. The user opens the local pairing entry on Android; new pairing requests carry policy intent and shows full link completion after the pair confirms pure local policy.

## 6. Network and backend boundaries

- Request creation, sending, retry, redirection and response applications are all required to check policy/generation to avoid blocking only at the UI layer. System recovery tasks, preference reads, legacy caches, cloud self-test buttons cannot bypass.
- Stop existing WebSocket/HTTP and timing tasks; keep necessary local front-office services. No pairing keys removed, no other Android routes borrowed.
- Process DHCP, Hotspot, VPN address changes via device authentication; Control and PCM must be valid separately. Local detection failure is offline, can not be modified with Relay accessibility.
- Do not send additional Relay requests after entry for Log Out Old Cloud Records. Old records may remain on the server and late APNs may appear; zero requests do not equal deletion of historical server data.
- PushKit/Notification callbacks must comply with platform requirements and complete callbacks. Necessary CallKit handles multiplexing existing legitimate logic; it must not restore cloud registration, crawl Relay status, start cloud media, or automate old commands. No simple discard of VoIP callbacks resulting in system penalties.
- Local CallKit UI can be retained, but cloud-free PushKit does not promise the same background wake-up as the cloud. Bluetooth status recovery is limited by system conditions. Wi-Fi and VPN connection is not itself a background wake-up mechanism.

Reference:

- [Apple: Responding to VoIP Notifications from PushKit](https://developer.apple.com/documentation/pushkit/responding-to-voip-notifications-from-pushkit)
- [Apple: Bluetooth State Restoration app relaunch rules](https://developer.apple.com/documentation/technotes/tn3115-bluetooth-state-restoration-app-relaunch-rules)

## 7. Acceptance and Implementation Order

### Automation

1. State machine: enter, repeat trigger, un-drag, exit cancel, snapshot recovery, process restart, offline, old end, mismatch identity, timeout and out of order ACK.
2. Export Interception: Each class of Relay operation uses countable transport boundaries; Start, Front Background, Pair, Call, SMS, Notification, Manual Feedback, Retry and Callback cannot create/send Relay requests. Not only search for a Boolean value in the source code.
3. Straightforward:Relay DNS/When the network is completely unavailable,LAN, Hot spots and  Tailscale Certified Direct Link can still pair and run; identity errors, signature errors, replays, and port proof failures must be rejected.
4. Data: Local messages are not lost, not sent repeatedly; exit old cloud events that do not upload pure local time; unfinished commands are not reexecuted due to switching.
5. Multi-End: Binding Switches, Other iPhone Registrations, Native Android Exit and AVF Unconfirmed shall not falsify the effective status or release policy.
6. Hold  PR #12/#13 SMS, call attribution, limited time retry and existing VoWLAN/VoBLE tests passed.

### Real Machine

Record actual requests for all iTamas Relay addresses on both sides of iPhone and Android/AVF instead of offline Dashboard. Clear switch between emptying time and measurement window. Test front, lock screen, system recovery, user strong withdrawal, and do not promote one of these results to other states.

Cover Samsung hotspot, plain LAN, Tailscale; disconnect/reconnect/DHCP address; dial-out, answer, reject, hang-up, bidirectional audio and SMS. Users manually switch modes, restart both ends, turn off Bluetooth and VPN can not appear cloud fallback.

Suggested implementation sequence: unified policy and state machine → Android/AVF negotiation and export shutdown → iOS coordination with full export constraints → top slider/accessibility → automation and grab bag acceptance. specific submission granularity and test commands develop implementation plan after complete design confirmation.

## 8. Designer’s choice for review by users

1. Block mode switching during active calls, avoid hanging up mid-way.
2. Android device level disabled, but iPhone completion status corresponds only to the current binding Android; other clients can not automatically disarm.
3. Log out while offline, do not restore the native cloud.
4. GitHub Update preferences are not subject to “zero  iTamas Relay”The impact.
5. AVF Must participate in confirmation; old  Agent Clearly show the need for an upgrade, do not claim to have its cloud turned off.
6. Retiring does not automatically restore old Android, snapshots are kept by device; exit only handles the currently bound device.
7. Android native exit priority, iPhone keeps natively banned Relay and prompt inconsistency, does not automatically reopen the opposite end.

These are designed to implement judgmental design choices without impersonating users. Business code is not modified, deployment and device installation remain suspended.

## 9. Document Check Record

A standalone builder check has been completed. Two important undefined scenarios found (retired snapshot/recovery range, Android native exit and iPhone auto-retry priority) have been completed with the designer selection above, pending confirmation from the user with the full design. The check only verifies design boundaries, not code reviews or feature tests.
