# U30 Air R18 / iTamas iOS Call Final and Dial Safe Handover

> Latest Live Feedback: iPhone still timed after device final arrival, acceptance FAIL, R18 suspended release. Client terminal entrance defect recurrence and candidate fix see [Final Entrance Survey](2026-11-03-r18-terminal-ingress.md)It cannot be interpreted as the actual machine has been fixed.

> Latest Status (2026-11-03): U30Air has been removed after the user asked to remove the two-minute limit `ce198d0` Remove same number cooling. Device thread’s `out/r18-no-cooldown-installed-status.json` Record `installed=true`, `released=false`, `manual_acceptance=pending`. This thread only reads check code, installation record and device thread progress, and does not operate USB separately. After the original call confirmation is over and the baseband is idle, a new manual dial intent can be immediately redialed; the original operation ID persists. The description below relates to the old candidate ”Reserve Two Minutes Protected / Not Installed” is from the previous stage.

This round is modified only `/Users/kyle/.codex/worktrees/voble/iTamas` The iOS client, testing and this document. Keep existing uncommitted changes. No modifications to the U30Air work tree, no real dialing, SMS, recording, device installation, reboot, Worker deployment or Release/TestFlight release. R18 is still suspended.

## Baseline vs. Evidence Boundaries

The user’s phone is iTamas 0.9.8 (158),`docs/widgets.md` The current dirty work tree is not a full reproducible snapshot of installed binary: this document records the current source path and the current round validation, cannot prove that each line of 158 is installed.

Read only reference: U30Air `/Users/kyle/codex project/U30Air/out/openwrt-sms/docs/R18_REDIAL.md`Provides a HEAD `45ec46c`the Fixed Agent Base Line `cc2ade3124ac34bec7d8c441f4b66a57a6dfec62`. No client/baseband sampling that syncs with the dock rejection moment cannot be attributed to iOS.

## Current Path and Repair

- App Dial:`AppModel.dial` → `CallKitController.startOutgoingCall` → `callKitStart`. Pure local mode calls the latter directly. Standard local dual channel `DeviceCallActionRouter`,lock the agent/call identity and submit a dial. The cloud only allows selection before sending local dials.
- Generic `OutgoingCallRouteCoordinator` The original test even required the behavior after allowing non-API type errors (including timeouts) to dial the cloud. Remove this fallback: Once called local `dial`No mistake can lead the other way. `dial`This is a clear code risk, not equal to the on-site repeated dialing source caught.
- Old `iTamasAPI.dial` Also with operation ID; cancel the no-identity recovery of ”the same number is dialing as this request was successful”. Backend CallKit and Watch requests to retain their original UUID/request IDs.
- One app click on UUID as CallKit UUID, local `operation_id` / BLE operation ID, or cloud command ID. CallKit repeats callbacks and concurrent calls pass intent access before any await. Failed/unknown results do not release the same ID’s execution eligibility; only new explicit click/system call actions generate new intent. Confirmed finality can be released in transit, defers to old requests will not release new requests.
- Old deal `LegacyAgentPoller` No longer wait for SMS status to deliver call finals. AppModel applies finals before history merge/ACK; directory subscriptions also publish call event re-store history first. Once history await, check lifetime snapshots again to prevent operation of old snapshots from overwriting new calls.
- `ended_at` Or to make clear `state=ended/failed` The end state can be represented; trusted final state of the same UUID/ID/generation can still end when the device clock lags in the app’s optimistic state. Non-final old snapshots are still rejected. Final state of different calls cannot terminate the current call.
- Accept the final state to immediately cancel the audio start task, stop PCM/waiting sound, stop display timing, clean up media occupancy and end matching CallKit/UI. The multi-device path clears presentation key and notifies CallKit to avoid its sync callback reentry into Router.
- The unconnected callout receives a trusted final only once, with the text **”Call is not connected, call is over.”**.Active cancel, already connected, repeat end, replace the old event after the phone call is not broadcast; `ended` Inferred rejection/busy/no answer.

## Back-end two-minute protection with alternative protocol requirements

Two-minute protection for existing R18. Clients do not change numbers, transform parameters, retry loops or auto-replace ID bypass protection. Immediate manual redial can still be rejected by backend.

To remove the coarse-grained time limit, the following semantics must first be accepted in concert with the client:

1. `(Matchmaking Identity/Client Identity, operation_id)` Durable de-heavy; in the execution of ATDs **Before**A crash or a loss of response cannot allow the same intent to re-execute ATD.
2. Returns the same callback/final status with ID, same parameter; returns conflict with ID, different number or SIM, not executed. Timeout is ”result unknown” and cannot be automatically considered ”not executed”.
3. WLAN, BLE, Relay routes must use the same intent semantics; this client does not change routes after commit. Old clients and other entrances must still be handled safely.
4. Rebound at least  operation ID, Agent ID, backend call ID, canonical/Telecom ID; Retention of existing `AIRSIM-DIAL1` Signature binding. End events must point to the original call; no phone number, slot, or “current call” can be substituted.
5. The new ID itself is not a proof of manual clicks. You need to combine client entry code/count tracking, backend persistent deweighting and two-time sequence evidence acceptance before deciding whether to remove the protection; don’t just use the new ID.
6. To restore unknown results, add read-only status query by operation ID, return the same signed receipt; cannot be attributed by ”currently present call with same number”, let alone resend dial to detect.

## early media v1: client integrated, backend not accepted

This is a new consultation agreement, not a declaration that existing  U30 Supported. Paired, authorized, dialed back only  canonical WLAN call out enable detection;BLE, Cloud, identityless old  PCM Stay as it is. Endpoints not provided/Continues local wait tone when valid authorization. Probe does not block dial or final; 202 Pending renewal with lease, full current deed see [Early Media Linkage Notes](2026-11-03-early-media.md). 

### Control Side Consultation

The client sends a read-only request with an existing VoWLAN HMAC request signature:

```
GET /api/calls/early-media?call_id=<URL encoded backend call ID>
```

Control address of the same paired agent, 3 seconds request timeout; no media URL/host/port specified in response will be accepted. Missing ability returns 404/409/501. Supporter returns JSON:

```json
{
  "version": 1,
  "agent_id": "paired-agent-id",
  "call_id": "exact-backend-call-id",
  "session_id": "unique-per-call-media-session",
  "expires_at": 1793664000,
  "state": "early_media",
  "direction": "recvonly",
  "format": "s16le-8000-mono",
  "proof": "base64url-hmac-sha256"
}
```

`expires_at` For backend epoch seconds, the example needs to be changed to a real-time value; when the client uses paired clockOffset, the authorization must be valid in the future and not exceed 30 seconds. Identity and fields are not allowed to include newlines; session ID is not longer than 128 bytes. proof uses pairing keys, signed as UTF-8 (separated by LF, no LF):

```
AIRSIM-EARLY-MEDIA1
<This time  GET the  X-iTamas-VoWLAN-Nonce>
<agent_id>
<call_id>
<session_id>
<expires_at Dec.>
early_media
recvonly
s16le-8000-mono
```

The backend must only be issued for the same call that is still a match, not connected and has real downlink audio. It cannot be redialed, answered or changed to active because of detection. The client verifies proof, nonce, agent, call, expiration date and all fixed parameters; it does not open audio if it does not pass.

### Independent PCM Handshake and Permissions

Original PCM port with paired endpoint, but handshake version is independent and prohibits downgrading to old bidirectional `AIRSIMVWL1`: 

```
AIRSIMEM1 <timestamp> <nonce> <signature> <base64(binding)>\n
```

binding original (LF separated, last without LF):`agent_id / call_id / session_id / expires_at / recvonly / s16le-8000-mono`. The above slash indicates the field branch, not the original byte. signature uses existing `VoWLANRequestSigner`, method=`PCM`, path=`/v1/pcm/early-media`,body=binding UTF-8, new timestamp/nonce. The backend needs to verify the clock window, prevent nonce replay, authorization is still valid, session attribution and current call ID, then return existing `AIRSIMREADY` ACK with S16LE/8kHz/mono downlink PCM.

- This handshake is not allowed to enable microphones or receive uplink audio; the backend must also reject unanticipated uplink data.
- Client does not request recording permissions, does not create input node/tap, network transfer object is rejected directly `sendPCM`.Start player output only.
- Lifecycle maintains connection, does not report CallKit connected, and does not initiate connection timing.
- Expired/Final/Replacement calls off downside. Close early session after receiving real active, then go with original microphone authorization, two-way audio registration and handshake; old authorization cannot be brought to new calls.
- Up to 30 seconds per license; subsequent client support valid renewal with session, independent expiration stop, and return to local waiting for voice if no valid renewal. Operator announcements cannot be promised for each rejection.
- Until U30Air implements this endpoint, signature authorization, receive-only PCM session and baseband real early audio source, then do sound acceptance alone. Only modifying the backend of the current active-only is not enough.

## Automation and Actual Acceptance

- `python3 scripts/tests/r18-call-safety/run.py`:From the production source file select Foundation/CryptoKit declaration directly compile run, 41 assertions passed. Cover clock deviation final state, duplicate/late/replace event, normal active→ending→ended, consent chart single submission, independent artificial intent, timeout no change, cancel no longer commit after preheating, early delivery of old protocol final state, early media’s signature/nonce/ identity/ expiration/direction limitation.
- iOS Debug device target build pass (build only, install not covered), log `/tmp/airsim-r18-client-build-2.log`.See the final build record below.
- Added iOS integration regression:`DeviceCallActionRouterTests.testR18RemotePreconnectEndStopsPresentationAndCuesOnlyOnce` and `testR18LocalCancelDoesNotPlayFailureCue`;The original ”timeout to cloud success” test was replaced with ”timeout not redial”. The simulator execution results are recorded separately.

To be tested real by the user (can’t replace it with mock assertion):

1. Synchronize record the end rejection time, Agent ended/revision arrival time, iPhone end time, check one prompt, no second pass.
2. Manual redial immediately after final state:`ce198d0` Removed 2 minutes of cooling, confirm that the device is idle and the original request will not be dialed again.
3. Normal answer, two-way sound, timing, active hang-up; local/cloud test, can not be stringed to the next pass.
4. Network timeout/switch when confirming device only once ATD, client does not automatically change path; late response does not reopen interface.
5. early media individually test real announcements, no microphone uplink, no active, no timing, the final state stop; the old device is unable to wait and connect normally.

### Integrated Run Record

- The first round of 3 targeted iOS tests actually ran through:`/tmp/airsim-r18-client-regression.xcresult`. 
- Extended return for first round  55 Item Emergence  1 Failure: Final cancellation is marked  callChanged And not  callNotActive; Fixed check priority, not easing test assertions. subsequently  56 Item (Call Routing, Late Response, Media Registration)/Cancel, normal  BLE call out, etc.) all run through, results `/tmp/airsim-r18-client-final-regression.xcresult`. 
- The simulator tests above use fixture only, not real cellular dials. They verify client state merge/action number and cannot prove that R18 hardware has implemented announcements or lifted manual redial restrictions.
- The last addition of the old interface stable operation ID / Not guessing success with same number, cloud failure to retain target, end sound / active cancellation 4 tests all run through:`/tmp/airsim-r18-client-legacy-and-tone.xcresult`.Limited tone has 650ms automatic session cleaning and cancels old sound cleaning tasks at the start of a new call.
- Final native strategy regression: 41 assertions passed;`git diff --check` Passed. The source code is still in the VoBLE working tree, not committed or pushed; the build product is not declared as 158 installed by the user.
- Final iPhone/arm64 Debug target build success (including the last addition above):`/tmp/airsim-r18-client-complete-build.log`Compiled and signed, not installed.

## Subsequent Authorization Installation: 2026-11-03

After the source code repair is completed, the user explicitly asked ”Install to iPhone”. The final Debug-iphoneos/iTamas.app overlay was installed to ”Kai’s iPhoneair”, did not uninstall the app, and successfully started. The devicectl installation and boot both returned successfully, device query shows `com.eric3u.airsim`The version `0.9.8`, build `158`. Local test package is used 158, can not distinguish the previous installation package only by version number; this source is the repair product corresponding to the final build log above. U30Air is not operated, not released, real call acceptance is still to be performed.

## Subsequent Read-Only Operation Recovery

The U30Air Candidate `8041906` After providing full state signature protocol, the client continues to access read-only recovery of the original operation. [2026-11-03-r18-client-operation-recovery.md](2026-11-03-r18-client-operation-recovery.md). Both the subsequent client code and the device’s new persistent receipt candidate have not yet been co-installed and are not part of the 158 covered above. Two-minute protection and early media blocking status are unchanged.
