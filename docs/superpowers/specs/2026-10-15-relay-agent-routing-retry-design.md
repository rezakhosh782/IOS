# Relay Repetitive Connections and Multi-Agent Orientation Optimization

Date: 2026-10-15. Status: User responded ”Execution” on 2026-10-16, confirmed written design; implementation plan pending review, product code, deployment or release has not been modified.

## Goals and Scope

Users ask to optimize the relay duplicate request problem. The result should be: one iPhone is paired with multiple Androids, dial, SMS and call controls are only given to the target Android; short connection failures do not clear and avoid; repeated delivery does not increase the actual number of dials or texts.

Keep VoWLAN, VoBLE independent of the current connection mode; no default SIM, media codec, normal heartbeat intervals, no new iOS Relay status query timer. This round does not handle all HTTP 500 overnight that have not yet obtained error logs, nor do they attribute them to duplicate connections.

No production deployment, real-time installation, commit push, Release, TestFlight or account package adjustments. Existing uncommitted build 82–85 changes are retained.

## Confirmed basis

- `connectDeviceCommands()` Press Apple only `device_id` Get the COMMANDS object.
- `DeviceCommandSession` Mark all Android connections as `agent`, the new connection closes all the old `agent` Connection. The corresponding behavior of the production source code is read confirmed.
- Local simulation of two Androids alternately connected 6 times, appeared 5 times 4001 replacement turned off. This simulation does not send real calls, SMS or production commands.
- Standalone orders for each handshake `failures = 0`;After disconnecting immediately, normal retry back about a second. WebSocket read loop discards the closing code and why.
- The original HTTP command pull-up triggers every 15 seconds during a disconnect, amplifying the number of frequently disconnected requests.
- Standalone Gateway and old AVF actuators are serially re-heavy by command ID; must be reserved, duplicate network delivery cannot be equated directly with repeated text messages.

The current network statistics support repeated connections, but the lack of closing code logs can not prove that each disconnect is caused by mutual replacement.

## Program choice

1. Only increase retry wait: change small, but cannot solve connection kick and command error Android, not as the final solution.
2. Each Android creates a new one. COMMANDS Objects: Isolated directly, but increases migration complexity for old queues, result queries, call references.
3. **Recommended: Keep the COMMANDS object for each Apple device and isolate connections and command attribution by Android Agent ID within the object.** No new namespaces or migration of existing storage structures; added fields with explicit versioning capabilities and security compatibility rules.

## Identity and Orientation Contract

`device_id` Continue to be the Relay domain for Apple clients,`agent_id` It is an instance of the Android Agent in that domain. No number or latest heartbeat can be replaced by Android ID.

- New Android/AVF command connections are carried outside of existing HTTPS/WSS authentication `agent_id`. Fields are bounded, non-empty identifiers without control characters, consistent encoding and validation; not new authentication credentials.
- The new command connection can coexist with other Agent IDs; only the old connection of the same Agent ID is replaced. Connection attachment retains the Agent ID and connection generations, and a shutdown/error callback must not clear another new connection.
- The old request entered a segregated legacy identity without an Agent ID. You cannot guess which Android it belongs to from the last registration record, nor can you top off the new type named connection.
- Dial and SMS request carry `target_agent_id`. iOS snapshots the ID after the user selects a device or automatically selects a unique device; wait for results or toggle settings do not change the target of the submitted command.
- COMMANDS records persistence targets. WebSocket push, HTTP pull, reconnect resend, alarm resend, complete receipt check targets; no command issued to A will be given to B, nor can B complete A’s command.
- The same command ID, different target or intent return conflict, cannot be changed by retrying the original command target. Repeated completion keeps existing idempotent semantics.
- Fixed the Agent ID to the call record after the call is created. Answer, reject, hang up, rescue hang up and DTMF follow the agent ID of the call instead of the device selected in the settings page at this time. Keep the call UUID, generation, owner, and device ownership checks.
- New incoming calls reported on Android and its subsequent lifecycle carry the source Agent ID. Watch calls are targeted by existing call records; Watch does not guess the latest online Android.

### Older Version Compatible with Security Failed

- Relay announces the ability to support the targeting protocol; new client encounters the old Relay and cannot silently ignore the target field. Displays explicit errors that need to be upgraded/unsupported.
- Implementing a new versioned action entry to guarantee the above security failure: Old Relay returns 404/405 for new entries, etc., instead of ignoring it after accepting new fields. Capability cache is only for display and is not a safe basis for allowing actions; does not change the path or codec of media WebSocket.
- Parses and persists the target only once in a unique, unambiguously available Agent scenario when the old iOS lacks a target; multiple candidates return `409 target_agent_required`, not broadcast or randomly selected by heartbeat time.
- Old Android lacks Agent ID and only supports legacy single agent deployment. Multiple old Android shared identities do not commit support, upgrade relevant APK/AVF Agent to secure multi-device use.
- Legacy active connections cannot be repeatedly topped off by a new legacy connection that cannot distinguish the origin; explicitly reject and provide retry cooling. Old HTTP pulls refuse when no secure command attribution is possible, not mixed into named queues.
- Queue records that exist before the upgrade are processed or expired only according to legacy semantics and are not reassigned to new agents. No target calls already exist; avoid calls while on-line, keep fallback instructions.
- No need to empty paired data, no change to the storage namespace, no exposure of Linux 8575/8576 or Shell 7580.

## Reconnect and request control

### Android Standalone

- Separate ”handshake success” and ”connection stability”: Reset failure count after at least 60 seconds; disconnection after short connection success.
- Normal failure uses bounded avoidance of 3, 6, 12, 24, 48, 60 seconds, and up to 25% random jitter. Test with injectable clocks and random sources without real waiting.
- 429/5xx retains existing slower 15 seconds start and up to 300 seconds evasive; adheres to valid Retry-After, cannot be shortened by ordinary evasiveness or jitter.
- 4001 Replace shutdown for independent reasons, cool down for at least 60 seconds; repeat replacements continue to elude. Stop service, turn off cloud or change pairing immediately cancel old connection tasks.
- HTTP pull continues as a lost link, only if the command WebSocket is not available; share stream limiting/failure cooling to avoid WSS and HTTP two loops trying each other at the same 429/5xx. Normal packet loss still has a bounded recovery opportunity.
- Handshake, authentication, short break, replace, stream-limit separate records; keep TLS hostname checks. Check length and UTF-8/valid shutdown code when parsing closed frames; read/write exceptions must not leave sockets.

### AVF and iOS

- AVF retains existing ”zeroing after one minute of stable connection” behavior, complements agent directional field and shutdown reason; does not fall back to unsafe broadcasts according to compatibility rules.
- iOS maintains current on-demand status checks before entering the foreground, pre-dial, and display calls live activity. No timed status polling, no extra reconnection with health probes.
- The command result query only runs when there is a command in the way, with unchecking and bounded evasive, the final state is stopped immediately; failure does not generate new command ID to retransmit actual action.

## Diagnosis and Privacy

Logs in existing VERBOSE logs: desensitizing agent association tag, connection generation, connection duration, shutdown code, cause classification, failure count, next wait, HTTP end enabled, and command repeat delivery/cache hits. Error causes are allowed list classification, not logging server body as they are.

No device secret, full device ID, number, SMS, Push token, media key, URL query credentials, or PCM; no cloud log write timer added. The fact that Cloudflare history log is insufficient permission continues to be noted and does not grant silent account authorization.

## Test and Acceptance Threshold

Write regression and observe failure, then implement minimal fixes, and run full tests:

1. A, B Not closed at the same time. A New Connection Replaces Old  A, No impact  B; Old  A Close callbacks can’t affect new  A. 
2. A’s dial/text message is only sent to A; B’s WebSocket, HTTP pull, alarm, and completion receipt cannot be picked up or completed. Reconnection is still only replenishing the original target.
3. Different target conflict with the same ID; same target replay only once; late message after the call does not resume UI, hang up next pass.
4. After switching the selected device, the old call hang-up, DTMF, Watch action is still issued to the original device; the power agent is not lost.
5. Single  legacy available, multiple candidates with no target explicit failure; old queues do not string to new  Agent; Old  Relay Not disguised to support orientation.
6. The wait for continuous short connections increases progressively, stable  60 seconds to reset;4001, 429, 5xx and discontinuation of service have respective expectations;HTTP/WSS No bypassing shared cooling.
7. Android 10–13 Compatibility test,iOS/Watch Build and Regression,AVF Go Tests,Relay Unit and local multi-connection integration tests passed. All emulation numbers and messages are used only in isolation tests.

After the production deployment is authorized, then compare the number of online devices with the number of connection successes under call load, short break ratio, HTTP pull-up and 5xx; you can’t just see the total request drop to claim the repair success. Dual Android, iPhone/Watch do not close before acceptance.

## Implementation and fallback boundaries

The written design is confirmed and then the implementation plan is formed. By default, the current task is executed gradually, without creating additional threads or automatic delegate implementations.

The new client detects the old Relay and fails securely. Production fallbacks must not allow directed commands to become broadcasts; suspend new multi-agent cloud actions during fallbacks, preserving local pathways. Upline, device installation, and release are not automatic follow-up actions in this design document.
