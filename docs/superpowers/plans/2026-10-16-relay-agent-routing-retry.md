# Relay Agent Routing and Retry Implementation Plan

> **For agentic workers:**REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`This task is implemented by default in the order of the current session, not automatically delegated.**Goal:**Multi-Android pairing without kick connection, no string command; limit short connection and bottom request amplification, preserve the old client’s safe path.**Architecture:**Keep each Apple `device_id` A COMMANDS Durable Object within which Android `agent_id` Isolate connection and command attribution. New client uses versioned action entry and fixed target, call action is determined by persistent call attribution. Android reconnection shares cooling with HTTP pull-up, stabilizing the connection before resetting the failure count.**Tech Stack:**Cloudflare Workers ESM / Durable Objects, Node test runner, Java 17 / Android API 29+, Swift / iOS 16.3+ / watchOS 10+, Go AVF Agent.**Spec:** `docs/superpowers/specs/2026-10-15-relay-agent-routing-retry-design.md`(2026-10-16 has been confirmed).

## Global Constraints

- No production deployment, real-time installation, submit push, Release, TestFlight or account package adjustments.
- Existing uncommitted build 82–85 changes retained; used `/Users/kyle/.codex/worktrees/voble/iTamas`Do not modify the main checkout.
- Keep VoWLAN, VoBLE independent of the current connection mode; no change to default SIM, media codec, normal heartbeat interval, no new iOS Relay status query timer.
- Connection is at least stable  60 Seconds to clear; common failure  3, 6, 12, 24, 48, 60 seconds and attach the most  25% Jitters;429/5xx 15 Seconds up and top  300 seconds that cannot be shortened effectively  Retry-After; 4001 Cool at least  60 Seconds.
- Agent ID is a bounded, non-empty identity without control characters, not an authentication credential; device Secret, call UUID, generation, owner checks are maintained.
- No need to empty paired data, no change to the storage namespace, no exposure of Linux 8575/8576 or Shell 7580.
- Logs do not contain Secret, Full Device ID, Number, SMS, Push token, Media Key, Credential URL, or PCM.
- Each task sees expected regression failure before writing product code. Do file scope and test review after completion; git commit is not automatically executed according to this task constraint.

## Review Focus

1. Goals  A The broken line,B Online:A command rather wait/fail, not by  B Perform (task) 2). 
2. B Complete the receipt with A’s command ID, or the old A close event is late: No new connection or result of A may be changed (task 1, 2).
3. Agent ID Contains  URI Special characters,Unicode, Extra long  UTF-8 or control character: encoded round-trip consistent, reject ambiguous input, none  legacy Name Collision (Mission) 1, 4, 5). 
4. Client cached over new capabilities but  Relay Backed: Action entrance must still be  404 Failed security, not sent to unknown Android (task) 3, 6). 
5. Close frame truncation, illegal UTF-8, 429 long Retry-After, service stop and swap pairing: must not lose cause, retry early, leak sockets, or revive old tasks (Task 4, 5).

## Document Duties and Agreement Index

Create a pure policy file to avoid heaping large files with parsing and routing logic:

| File | Duties |
| --- | --- |
| `push-relay-worker/src/command-routing.mjs` | Agent ID verification, scope key, default target determination, attribution comparison |
| `push-relay-worker/test/helpers/command-fixtures.mjs` | Networkless storage / socket / Response 101 test boundaries |
| `android/phone-control-app/src/com/itamas/RelayCommandRetryState.java` | Stateful retreat, shared cooling and epoch failure |
| `android/phone-control-app/src/com/itamas/WebSocketPeerClose.java` | There are types of closing codes and allow list reasons classified |
| `iOS/iTamas/CloudAgentRouting.swift` | Target Snapshots, Capability Requirements, Result Queries Evasion Policy |

New action entrance (old entrance reserved):

| New entrance | Must Route Field | Source of attribution |
| --- | --- | --- |
| `GET /v2/devices/:deviceID/commands/connect?agent_id=...` | `agent_id` | Android connected by device |
| `POST /v2/commands/enqueue` | `target_agent_id` | Snapshot when iOS initiates action |
| `POST /v2/commands/pull`, `/complete` | `agent_id` | Current Android Identity |
| `POST /v2/commands/result` | `target_agent_id` | Command snapshot initially, not reading current settings |
| `POST /v2/events/call`, `/call-state` | `agent_id` | Android Source for New Caller/Lifecycle |
| `POST /v2/calls/:uuid/actions`, `GET /v2/calls/:uuid/actions/:id` | Existing Call Identity | Server call records fixed agent |

`/healthz` and `/v1/devices/status` Increases `capabilities.agent_command_routing = 1`New Android Heartbeat Report `command_routing_version = 1`. This is an explicit ability declaration, no state poll added. Old Relay doesn’t recognize `/v2`Unknown POST returns 404, Unknown GET returns 405 by existing implementation, so an action that ignores the target field is not performed.

Internal Command Records Uniform Use `target_agent_id: string | null`;The old record lacks fields are treated as legacy(null) and are never automatically redirected. The connection attachment is `{role:"agent", agent_id:string|null, connection_id:string}`. The command ID in the same device is globally unique, the target change is conflicted and no second actual action is generated.

---

### Task 1: Connect Identity and Replacement Isolation

**Files:**Create `push-relay-worker/src/command-routing.mjs`, `test/helpers/command-fixtures.mjs`, `test/command-routing.test.mjs`; modify `push-relay-worker/src/index.mjs` the Connect and Handler `DeviceCommandSession`.**Interfaces:**

```typescript
// Just for  ESM Exported signature instructions; run implementation still in use .mjs. 
export declare function parseAgentID(value: unknown, options?: {optional?:boolean}): string|null;
export declare function agentSocketKey(agentID: string|null): string;
export declare function matchesTarget(recordAgentID: string|null|undefined, callerAgentID: string|null): boolean;
export declare function resolveTarget(requested: string|undefined, activeAgentIDs: Array<string|null>): string|null;
export declare class RoutingError extends Error { status:number; code:string; }
```

parseAgentID does not change case, does not remove internal characters of the identity; throws RoutingError illegally. legacy scope is `agent:legacy`The scope is `agent:id:` Add ID. Missing target only allows unique candidates; old record missing field matches null only.

- [ ] **1. Write a failure test.** Test Fixture Export `makeCommandHarness()`Back to real `DeviceCommandSession`the memory storage and `connect(agentID)`Only replaces Cloudflare socket/101 Response and does not falsify routing results.

```js
test("B connection does not replace A", async () => {
  const h = makeCommandHarness();
  const a = await h.connect("android-A");
  const b = await h.connect("android-B");
  assert.equal(a.closed, false);
  assert.equal(b.closed, false);
});
test("named legacy text does not collide with the legacy slot", () => {
  assert.notEqual(agentSocketKey(null), agentSocketKey("legacy"));
});
```

And write again:A2 Replace  A1, B It is not affected;A1 Late  close/error No closure  A2; null value, control character, more than  128 UTF-8 Byte Refusal; Legal Non  ASCII/URI Character round trip consistent;CLOSING socket does not count as available;legacy Second connection received  429 and `Retry-After: 60`. 

- [ ] **2. Observe  RED. ** `cd push-relay-worker && node --test test/command-routing.test.mjs`;Should fail due to current code kick or lack of policy export,cannot fail due to fixture syntax error.
- [ ] **3. Minimum implementation.** ID deletion is only allowed in the old entry; first device authentication, then copy and override internal Agent header. Reserved `agent` Total tag, attach scope tag, identify old connections with attachment. Replace only OPEN sockets of the same scope:

```js
for (const old of this.state.getWebSockets("agent")) {
  const attached = old.deserializeAttachment();
  if (matchesTarget(attached?.agent_id, callerAgentID) && old.readyState === 1) {
    if (callerAgentID === null) return busyLegacyResponse();
    old.close(4001, "replaced");
  }
}
```

`busyLegacyResponse()` Defined in index.mjs, return fixed JSON `legacy_agent_busy`State 429, Retry-After 60. Close callbacks only handle incoming sockets, do not delete later connections by ID. Complete ID is not recorded.

- [ ] **4. GREEN With the review.** Run target test and `npm test && npm run check`Verify that the namespace, media service, or paired storage has not been changed.

### Task 2: Command Belonging, Complementing and Receiving Isolation

**Files:**Modify `push-relay-worker/src/index.mjs` the enqueue / pending / complete / flush / alarm / rescue and `sameCommandIntent`; extend `test/command-routing.test.mjs`, `test/relay.test.mjs`.**Interfaces:** Consumes Task 1 helpers. New record `target_agent_id`; `completeCommand(value, callerAgentID)` perform idempotent completion after verifying attribution;`flushPending(socket)` Get the caller from attachment. The internal HTTP caller identity is written only by an authenticated external handler.

- [ ] **1. Write a failure test.** Fixture is provided again `enqueue(command)`, `pull(agentID)`, `complete(agentID,value)`All are called via real session.fetch.

```js
test("offline A command cannot be pulled or completed by B", async () => {
  const h = makeCommandHarness();
  await h.connect("android-B");
  const id = "c87f982a-1750-4f03-9a96-6553e454f522";
  await h.enqueue({ command_id:id, type:"dtmf", number:"1",
    target_agent_id:"android-A", expires_at:new Date(Date.now()+60000).toISOString() });
  assert.deepEqual((await h.pull("android-B")).commands, []);
  assert.equal((await h.complete("android-B", {command_id:id,status:"completed"})).status, 403);
});
```

Complementing WebSocket, alarm, rescue, and reconnect all hit only A; with ID swap target/intent conflict; old untargeted records only give legacy; WS completion must use socket attachment, no self-report identity within message; empty target multiple online candidates 409. Completed records are also included in the ”Error Agent Receiving Failed” test, and cannot return completed directly before attribution check.

- [ ] **2. RED. ** `node --test test/command-routing.test.mjs`The current logic should show that B fails to obtain the A command.
- [ ] **3. to achieve.** `resolveTarget()` Execute and save on reception only once; explicit legitimate targets can be queued even if offline. Named queues do not deliver to legacy. Multiplex the same target judgment over all send entry:

```js
if (!matchesTarget(record.target_agent_id, callerAgentID)) continue;
// completeCommand Go back first  forbidden, No modification  record Or  linked command. 
```

`sameCommandIntent` Compare target and original action fields, without seeing server timestamp as new intent. Rescue command inherits parent command target; associated completion still checks target.

- [ ] **4. GREEN With the review.** Full Relay test passes; check each `getWebSockets("agent")`Do not leave full command broadcasts or leave new records of unspecified targets for later selection.

### Task 3: Versioning HTTP Boundaries and Call Target Fixed

**Files:**Modify `push-relay-worker/src/index.mjs`, `src/status-store.mjs`(Heartbeat Ability Field Transmitting),`test/relay.test.mjs`; extend routing tests.**Interfaces:** New `/v2` The path is shown in the table above; call status added `agent_id`The request `target_agent_id`Persistence `target_agent_id`, call `agent_id` For the same Android, it cannot be overridden with active heartbeat.

- [ ] **1. Write  HTTP The integration fails the test.** Use the existing `testEnvironment()` of the mock registration and `worker.fetch()`Assertion: v2 enqueue 400 without target; valid A command only goes to A; old v1 single connection resolves, two candidates 409; receipt device does not match 403; bad ID 400 instead of 500.

```js
const response = await worker.fetch(post("/v2/commands/enqueue", {
  device_id: registration.device_id, device_secret: registration.device_secret,
  command_id: "c87f982a-1750-4f03-9a96-6553e454f522", type:"dtmf", number:"1"
}), env);
assert.equal(response.status, 400);
```

Retest: After A call is established, B latest heartbeat or iOS select B does not change hang up/DTMF target; v2 rejects new call without source agent; legacy call remains legacy; concurrent command ID does not produce double execution; repeated requests from different targets cannot generate calls that can be picked up by another Android.

- [ ] **2. RED. ** `npm test`The new path should now be 404, verify the test request and authentication are valid.
- [ ] **3. to achieve.** Explicit routing table sends old and new entries to the same certified handler, passing route version parameters; do not modify the original Request body after repeated consumption of the stream. v2 ID missing reject; v1 Press Task 2 unique candidate rule. All APIs respond with fixed declaration of routing capability.

```js
// New action vs old  Relay Unknown path security failure, not relying on cache ability.
const version = url.pathname.startsWith("/v2/") ? 2 : 1;
// call_control With  dtmf: Read  call.agent_id, Refusing requests to try to switch targets.
command.target_agent_id = call.agent_id ?? null;
```

v2 enqueue for DTMF simultaneous requirements `call_uuid` With `generation`,Read and verify the device, expiration date and fixed agent, not as a generic command that can independently change the target. Call push/call-state response retains agent_id, virtual call does not trigger Android commands. There are no target calls without guessing identity.

- [ ] **4. GREEN. ** Full Relay Testing and Syntax Check; Confirmed by Old Worker Fixture `/v2` Action 404, does not trigger old `/v1` Interfaces.

### Task 4: Standalone Reconnect Cooling, Close Frames and Protocol Identity

**Files:**Create `RelayCommandRetryState.java`, `WebSocketPeerClose.java` under `android/phone-control-app/src/com/itamas/`; create matching `RelayCommandRetryTests.java` and `WebSocketPeerCloseTests.java` under shared test package; modify `StandaloneAgentService.java`, `StandaloneWebSocket.java`, `StandaloneRelayClient.java`, `RelayHTTPException.java`, `StandaloneCloudMediaManager.java`, `CommandPollingPolicy.java`, shared `test.sh`.**Interfaces:**

```text
package: com.itamas
record RetryDecision(long delayMillis, int failures, String reason)
RelayCommandRetryState.failed(long nowMillis, long connectedDurationMillis, Throwable error, double jitterUnit): RetryDecision
RelayCommandRetryState.remainingMillis(long nowMillis): long
RelayCommandRetryState.reset(): void
WebSocketPeerClose extends IOException
WebSocketPeerClose.code(): int
WebSocketPeerClose.category(): String
WebSocketPeerClose.decode(byte[] payload): WebSocketPeerClose throws IOException
```

The first three state methods are synchronized. The caller passes monotonous time, without reading wall-clock. Closing the classification only allows replaced / normal / protocol / remote_error. The interface is listed above, not compileable product code; write test first, then actual method.

- [ ] **1. write pure strategy failure test.** `failed(0,1000,new EOFException(),0)` First time  3000ms, After the short connection in turn  6000/12000/24000/48000/60000; Connect  60000ms Post disconnect back to first gear.4001 Consecutive failure at least  60000ms; 429/5xx not less than existing strategies;Retry-After 600 Seconds cannot be  300 seconds  cap Cut short.jitter=0/1 the interval,NaN Safe handling, clock back/overflow boundaries to be asserted.

```java
var retry = new RelayCommandRetryState();
var first = retry.failed(0, 1000, new java.io.EOFException(), 0);
var second = retry.failed(4000, 1000, new java.io.EOFException(), 0);
check(first.delayMillis() == 3000 && second.delayMillis() == 6000, "short successes must not reset");
check(retry.remainingMillis(5000) > 0, "HTTP pull shares WebSocket cooldown");
```

Closed frame parsed with actual bytes: empty payload=stateless; length 1 rejected; illegal reserved closing code rejected; illegal UTF-8 rejected; legal 4001 map replaced, diagnosis does not contain original cause body.

- [ ] **2. RED. ** Share the new test with test.sh, run `./android-standalone/test.sh`Confirm that lack of strategy/old behavior failed, real text or phone calls were not triggered.
- [ ] **3. Implement analysis and strategy.** `RelayHTTPException` Added retryAfterMillis (retaining the old constructor); HTTP responses and WSS handshakes resolve Retry-After seconds/HTTP-date to duration. The handshake resource is finally closed on all failed paths; socket ownership is transferred after successful return. The core of the policy is as follows, with all inputs taking test incoming values:

```java
if (connectedDurationMillis >= 60_000) failures = 0;
failures = Math.min(failures + 1, 31);
long base = Math.min(60_000L, 3_000L << Math.min(failures - 1, 5));
double unit = Double.isFinite(jitterUnit) ? Math.max(0, Math.min(1, jitterUnit)) : 0;
long delay = base + (long) (base * .25 * unit);
// error the 429/5xx Use 15 In seconds,300 independent branch of the second cap;4001 Use 60 Separate branch from seconds.
// Both branches are computed after jitter with resolved retryAfterMillis Take max, No shortening of server requirements.
```
- [ ] **4. Access to the Service.** Command connection `/v2/.../commands/connect?agent_id=`Pull / Complete with `/v2` and carry the current Agent ID. Handshake successfully records only monotonous connectedAt, not zero; call policy when disconnected. HTTP pull is also subject to `commandChannelConnected`15 second intervals and shared cooling constraints. HTTP/WSS failures of 429/5xx extend the same cutoff time; heartbeats maintain original intervals and existing error handling.
- [ ] **5. Cancel and log test after implementation.** Test the service lifecycle with a socket factory that can be turned off: shutting down the cloud, changing device/relay/secret/agent or stopping service will close the old socket, and cannot reconnect after epoch fails; metadata/number changes cannot be reconnected without reason. New callers and call-state use `/v2/events` With source ID, heartbeat declaration command_routing_version. Logs only output generations, duration of survival, cause category, failure stall, wait value, and bottom switch.
- [ ] **6. GREEN With the build.** `./android-standalone/test.sh` and `./android/phone-control-app/build.sh`;Check the Android API 29–35 compatibility check. Do not run the installation script and do not override candidate85 verified install packages.

### Task 5: AVF Agent Identity, Shutdown Cause, and Old Configuration Security Failure

**Files:**Modify `module/module-agent/cloud_command.go`, `cloud_command_test.go`, `cloud_websocket.go`and the websocket tests,`push.go`, `push_test.go`.**Interfaces:** `cloudDeviceCommand.TargetAgentID string`, `cloudCommandCall.AgentID string`; `cloudCommandURL(registration)` Use `url.Values` The v2 agent_id query is generated.`pushManager.pullCommands()`, `completeCommand()` Carrying from the same registration snapshot `agent_id`.Keep command results cached with `cloudCommandExecMu`. 

- [ ] **1) Failure of the test.**

```go
func TestCloudCommandURLPinsAgentID(t *testing.T) {
  endpoint, err := cloudCommandURL(pushRegistration{
    RelayURL:"https://relay.example", DeviceID:"apple-test", DeviceSecret:"test-only-secret",
    AndroidAgentID:"android-A:slot/1",
  })
  if err != nil { t.Fatal(err) }
  u, err := url.Parse(endpoint); if err != nil { t.Fatal(err) }
  if u.Path != "/v2/devices/apple-test/commands/connect" || u.Query().Get("agent_id") != "android-A:slot/1" {
    t.Fatalf("agent identity was not pinned")
  }
}
```

The old configuration of the emptying agent ID does not create a new identity for itself, does not access Relay dead loop; HTTP pull/complete uses the same ID; target mismatch fails before executing AT/Android command; old Relay 404/405 does not fall back v1; shutdown code 4001 retains reason but does not output arbitrary server body; zero test after existing one minute stable connection.

- [ ] **2. RED. ** `(cd module/module-agent && go test ./...)`; Confirm that the assertion of URL path, identity, or target check failed.
- [ ] **3. to achieve.** Update URL/payload/event path and source agent field, check target and call existing reexecutor. Register without AndroidAgentID to complete the original pairing configuration, do not delete data, generate ID without number; wait for local configuration changes before retrying / bounded hibernation.

```go
relay.Path = "/v2/devices/" + url.PathEscape(registration.DeviceID) + "/commands/connect"
query := url.Values{}
query.Set("agent_id", registration.AndroidAgentID)
relay.RawQuery = query.Encode()
```
- [ ] **4. GREEN. ** Full Go Test with Necessary `go test -race ./...`Build only, no Debian packages are issued, no installerd, or current network agents are touched.

### Task 6: iOS Target Snapshot, Ability and Results Query

**Files:**Create `iOS/iTamas/CloudAgentRouting.swift`; modify `VoIPPushController.swift`, `APIModels.swift`, `AppModel.swift`, `IPhoneCloudCallSession.swift`, `iOS/iTamas.xcodeproj/project.pbxproj`; extend `iOS/iTamasTests/iTamasTests.swift`.**Interfaces:**

```swift
struct CloudCommandTarget: Equatable, Sendable {
    let agentID: String
    let routingVersion: Int
}
enum CloudAgentRouting {
    static func select(boundAgentID: String?, agents: [CloudAndroidAgent],
                       relayRoutingVersion: Int?) throws -> CloudCommandTarget
    static func resultDelay(attempt: Int) -> TimeInterval
}
// The new parameter does not repeatedly read settings from inside the function.
// startCloudOutgoingCall(number:target:mediaTransport:timeout:)
// sendCloudSMS(to:message:target:)
// sendCloudDTMF(_:call:) -- call It’s locked in. IncomingVoIPCall. 
```

`CloudAgentStatus.commandRoutingVersion: Int?`, `CloudAndroidAgent.commandRoutingVersion: Int?` Backward compatibility with missing fields.`IncomingVoIPCall.agentID: String?` Pass from push/enqueue result; bluetooth, virtual caller constructor default nil, does not affect local mode.

- [ ] **1.Select and Coding Failure Test.** B’s latest heartbeat does not change the target when binding A; A cannot select B to impersonate A offline; unbound and multiple online named Agents are ambiguous; no new protocol ability can create new cloud actions. JSON encoding must contain target_agent_id, resulting query continues with the same target without generating a new command ID.

```swift
func testShortResultPollingRemainsBounded() {
    XCTAssertEqual(CloudAgentRouting.resultDelay(attempt: 0), 0.5)
    XCTAssertEqual(CloudAgentRouting.resultDelay(attempt: 10), 2)
}
```

Retest: New ability cache is still on, server only supports v1, new action only requests `/v2` And because 404 explicitly failed, do not call v1; enter final state or stop query after task cancellation; old agent push press legacy to display, do not fill false source ID according to current binding.

- [ ] **2. RED. ** Execute iTamasTests with the original emulator test command, the new policy/encoding assertion should fail; run two Xcode builds sharing DerivedData at different times.
- [ ] **3. to achieve.** AppModel initiates snapshot targets before cloud action;`boundCloudReady` No longer requires that the target happens to be the ”last heartbeat agent”, but that agent itself is online and supports orientation. Adopt v2 path; request failure must not automatically fall back to v1. Result in 0.5, 1, 2 second cap, no new permanent loop; each request and sleep check cancel and timeout, final state exits immediately.

```swift
body["target_agent_id"] = target.agentID
// waitForCloudCommand Each request continues with the same  target and  commandID. 
try Task.checkCancellation()
try await Task.sleep(for: .seconds(CloudAgentRouting.resultDelay(attempt: attempt)))
try Task.checkCancellation()
```
- [ ] **4. Action of the call.** CloudCallControlClient uses v2 call actions; DTMF uses agentID, UUID, generation of locked calls and cannot read the current selection. Keep existing end tombstone and asynchronous generation protected, do not revive the page after hang up.
- [ ] **5. GREEN. ** Complete iOS 130 baselines plus new regression pass; new files add to main target and test visible source list, not add extensions that do not require UIKit. Unsigned iOS/Watch builds pass, no installation/uploading.

### Task 7: Watch and Caller Full Link Belonging

**Files:**Modify `iOS/iTamas/WatchCallCoordinator.swift`, `iOS/Shared/WatchCallPayload.swift`, `iOS/iTamasWatchApp/WatchCallSession.swift`, `iOS/Shared/iTamasLiveActivityShared.swift` The part that actually generates actions in the cloud; extend iOS tests.**Interfaces:** `WatchVoIPCall.agentID: String?`WatchConnectivity reply/call payload `agent_id`;legacy field missing is still decodeable. New Watch callouts are unique when initiated by iPhone `CloudCommandTarget`Save the snapshot with subsequent actions.

- [ ] **1) Failure of the test.** In synthetic push agent A decoded and passed into Watch; iPhone chooses to change B, Watch hangs up A/Rejects A call still requested A; Delayed undialing will not end the new call of B. The old payload without agent is not strongly filled with the current selection; local Watch PCM behavior is maintained.

```swift
func testWatchPushKeepsSourceAgent() throws {
    let payload: [AnyHashable: Any] = [
        "event":"incoming_call", "call_id":"synthetic-call-A",
        "call_uuid":"c87f982a-1750-4f03-9a96-6553e454f522", "agent_id":"android-A",
        "call_secret":String(repeating:"x", count:32),
        "media_url":"wss://relay.example/v1/calls/c87f982a-1750-4f03-9a96-6553e454f522/connect"
    ]
    XCTAssertEqual(try WatchVoIPCall(userInfo: payload).agentID, "android-A")
}
```

All parameters are simulation data, no APNs are sent, no media URL access. Continue to override outgoingReply and usingLocalMedia copy models without losing agentID.

- [ ] **2. RED. ** iOS tests fail due to model lack of field/action error targets, not due to lack of required test media fields.
- [ ] **3. to achieve.** Cloud call reply append target, Watch call snapshot retain source; Call UUID/generation and Agent are always transmitted together. Call call attribution is preferred, local/Bluetooth action does not require cloud agent ID.

```swift
// WatchCallCoordinator Build an existing cloud dial  reply When it comes to dictionary:
if let agentID = outgoing.agentID { reply["agent_id"] = agentID }
// WatchVoIPCall the  userInfo In the initializer, save the optional source field after verification:
self.agentID = userInfo["agent_id"] as? String
```
- [ ] **4. GREEN. ** iOS Full Regression, Watch target and Live Activity target are unsigned builds; real Watch answer/stop ringing is still marked as unaccepted.

### Task 8: Hybrid Version, Full Validation and Document Delivery

**Files:**Update `push-relay-worker/README.md`, `android-standalone/README.md`, `android/phone-control-app/README.md`, `iOS/README.md`, `docs/AVF_INSTALL_GUIDE.md`, `README.md`, `LLM.txt`, `codex.md`, `claude.md`; create `docs/relay-agent-routing.md`.**Interfaces:** External protocol fields and error codes are based on tasks 1–7; tests must not call maintainer production Relay; and do not write current source status as published.

- [ ] **1. Added mixed version failure test.** Node test scene matrix: old iOS + single legacy available; old iOS + A/B returns 409; new iOS + old Relay returns 404 and zero action; new Agent + old Relay does not fall silent; legacy queue is not picked up by A; ID is stable after A change card; different devices and agent names are still completely isolated.
- [ ] **2. RED→GREEN. ** If the matrix fails, only fix the matrix’s routing boundary, not extend to all Night 500, network media, or other known to-dos.
- [ ] **3. Run full verification sequentially.**

```sh
(cd push-relay-worker && npm test && npm run check)
./android-standalone/test.sh
(cd module/module-agent && go test ./... && go test -race ./...)
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -destination 'platform=iOS Simulator,id=C61995AB-0BE5-4AA8-BD06-2E7AB8E58449' \
  -derivedDataPath /tmp/iTamas-VoBLE-derived CODE_SIGNING_ALLOWED=NO \
  -parallel-testing-enabled NO test
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -configuration Release -destination 'generic/platform=iOS' \
  -derivedDataPath /tmp/iTamas-VoBLE-derived CODE_SIGNING_ALLOWED=NO build
git diff --check
```

Emulator UUIDs must be confirmed by the local device list first; if changes replace only validated UUIDs in commands, do not create/delete user devices. Android tests will rebuild ignored debug build directory without overwriting`iOS/build/candidate85`No product requirements for this round.

- [ ] **4. Documentation and Privacy Review.** Description v2/v1, unique target/ambiguation rejection, old configuration need patching, heartbeat change, deployment order and fallback limit. Retrieve new log in this round to confirm no raw body, query URL, any reason or private field of server. Diff reserved; no staging, no automatic commit.
- [ ] **5. Review before completion.** Check the actual command exit code and the number of old and new tests according to the verification-before-completion process, and record the physical device/production steps that are not executed. Final review is performed; if independent read-only review is used, limit changes to this round, do not authorize modifications or deployment.

## Self-Trial and Execution

The design of connection isolation corresponds to task 1; all command delivery/complete path corresponds to task 2; call fixing and version security corresponds to task 3; Standalone evasive/cancel corresponds to task 4; Old AVF corresponds to task 5; Apple target selection/polling corresponds to task 6; Watch corresponds to task 7; Compatibility matrix and document corresponds to task 8.

The user has confirmed that the current session is implemented in the execution-plans order; itemized testing and deviation decisions are recorded on the local ledger corresponding to this plan. Additional implementation tasks are not created in this round, and do not automatically deploy, install, submit or publish.
