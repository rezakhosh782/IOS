# R18 Client Read-Only Dial Recovery (2026-11-03)

> Latest Live Feedback: iPhone still timed after device final arrival, acceptance FAIL, R18 suspended release. Client terminal entrance defect recurrence and candidate fix see [Final Entrance Survey](2026-11-03-r18-terminal-ingress.md)It cannot be interpreted as the actual machine has been fixed.

> Latest Status (2026-11-03): U30Air has been removed after the user asked to remove the two-minute limit `ce198d0` Remove same number cooling. Device thread’s `out/r18-no-cooldown-installed-status.json` Record `installed=true`, `released=false`, `manual_acceptance=pending`. This thread only reads check code, installation record and device thread progress, and does not operate USB separately. After the original call confirmation is over and the baseband is idle, a new manual dial intent can be immediately redialed; the original operation ID persists. The description below relates to the old candidate ”Reserve Two Minutes Protected / Not Installed” is from the previous stage.

Undertake U30Air Local Candidate Submission `8041906` the `docs/handoff/2026-11-03-r18-device-call-safety.md`And just read the check. `internal/gateway/operations.go` The actual signature code. This time only changes the iTamas VoBLE working tree for iOS clients and tests, keeping the original changes.

## Deployment status must be stated separately

Previously iTamas’s final/anti-auto redial fix has been installed to iPhone Air as per this thread user authorization override. `0.9.8 (158)`. **This new operation query recovery code has not been installed.** U30Air Handover Instruction Device is still `45ec46c` Candidates, Added Persistent Receipt Candidates `8041906` Not installed yet; client has not verified or operated the device separately. No commit, push, Release/TestFlight, real dial, SMS, recording, or device reboot.

R18 is still suspended. Two-minute protection with same number remains; Relay/WLAN pairing identity is not reliably unified and cannot claim that the cross-route persistent deduplication has been completed. early media is still not implemented in U30, 404 and rejected `AIRSIMEM1` It should be safely regressed and cannot claim that the operator announcement has been audible.

## Client Entry

`AppModel` Certified Directory → With Fixed Agent ID `WLANDeviceCallBackend` → `iTamasAPI.dialOwnedCall`. 

When the result of the original POST is unknown (network exception, HTTP 5xx, corrupted/untrusted receipt):

1. Query once on the original address, the original credentials only when you have the original paired Agent ID:`GET /api/calls/operation?operation_id=<Original operation  ID>`The request timeout is 3 seconds, using the new nonce and the original VoWLAN HMAC.
2. No reissue of POST, no operation ID replacement, no modification of number/SIM, no switching of Relay, and no call claim results based on the same active number. Cancel request and clear 4xx denial do not trigger recovery queries.
3. Failing to query 404/timeout/401/503, etc. does not prove that the original dial was not executed; the error result is maintained and does not trigger a redial. Retry the 401 of the status query without a new nonce, because the response proof must bind the specific nonce issued.
4. The old interface, the old interface and the old watch route without trusted agent ID still do not automatically claim unknown results. The stable operation ID is retained, but cannot be fictionalized.

## Response Validation

`DialOperationStatus` precisely parse the device document field;`VoWLANHealthProof.verifyOperationStatus` Execute before returning the caller:

- `version=1`The Agent ID must be equal to the pairing agent at the time the original request was made, and the operation ID must be equal to the original intent.
- Status only accepted `confirmed / unknown / rejected`;call_state only accepts `unknown / dialing / alerting / active / held / ended`. 
- ID length up to 128 UTF-8 bytes, non-empty and no CR/LF/NUL; end time up to 64 bytes, no CR/LF/NUL,`ended` There must be a parseable ISO8601 time, and no end time for other states.
- unknown/rejected Can’t bring call identity or old dial proof, call_state must be unknown.
- First verify the complete `status_proof`(pairing key HMAC-SHA256, base64url), the original text press LF to stitch these nine fields:`AIRSIM-OPERATION1`, this GET nonce, agent_id, operation_id, status, android_id or empty, backend_id or empty, call_state, ended_at or empty. No additional LF is appended; the final field is empty when the delimiter naturally becomes the end LF.
- confirmed must also verify the original under the same nonce `AIRSIM-DIAL1` operation_proof. Only the old dial proof is not enough to trust the present state.

## Contribution Act

Confirmed + dialing/alerting: restores connection of the same receipt identity without executing a new dial.
Confirmed + active/held: Restore the original call by authenticated true state; old final/replacement status cannot be reopened.
- confirmed + ended: terminate accurate original routes, release media and UI, up to one generic missed call; do not create a new ”connected” phone, and do not send excess hang-ups.
- confirmed + unknown or status=unknown: prompts ”Dial result is not confirmed. Please check the device call status first if it is not automatically redialed.” Do not start media or fake call ID.
- status=rejected: prompts device to confirm it is not executed; does not automatically redial, and does not bypass protection.
Router clearly distinguishes device confirmation finality from client error cleanup: the latter is app source and does not play the ”distant end” prompt; temporary intent that has not been confirmed is not written as backend end call logs.
- Replay the existing event. Late-to-final cannot end replacement calls; no more hang-ups are sent to the device when the receipt is late.

## Automated Validation Scope

Added HTTP fixture overlay: GET query only after original POST timeout; restores original identity of dialing/active/ended; unknown, rejected, confirmed+unknown, old endpoint 404, query timeout and 401; missing status_proof, modified call_state, error nonce, error agent/operation, bad dial proof, unknown carry ID, ended missing date, unknown enumeration, new line injection, unknown version; explicitly denied/no paired identities without query. Tested with analog transfer, no access to real numbers or devices.

Added Router Regression Overlay: Certified ended receipt ends immediately without additional commands; unknown commits clean only local interface, do not falsify remote end/history. Continue to start/unregress the original Router and audio.

Native policy script extracts production Foundation/CryptoKit declaration runs directly, adding assertions consistent with gateway nine-field format, end empty field, double proof, identity/nonce binding. It does not replace AVAudioSession, CallKit, or baseband coupling.

The new candidates have not yet been jointly installed and accepted; users need to arrange real rejection, normal call, request lost reply/restart recovery and immediate manual redial verification. Fixture cannot be removed by two minutes protection.

## Results of this round

- `python3 scripts/tests/r18-call-safety/run.py`:50 Item Production Status/Signature Policy Assertion Passed, contains the line format of the new nine field proof with the empty field at the end.
- `python3 scripts/tests/r18-call-safety/run_operation.py`:4 HTTP fixtures, 22 response cases passed. Directly choose production `dialOwnedCall`, `queryDialOperation`, field check and proof check code, and the same XCTest fixture method body; replace URL/transport/trace wiring and fail-fast assertion runner with native host adapter only. It does not execute iOS XCTest, it does not validate Network.framework request signature send, CallKit or AVAudioSession.
- iOS test target successfully completed compilation; both simulator test hosts did not enter the test case, this round of pending tasks has ended.**This new UIKit/Router integration run is not counted as a pass**The previous version of 56 entries cannot be replaced by this execution. `/tmp/airsim-operation-recovery-v2.log`, `/tmp/airsim-operation-recovery-retry.log`. 
- Final iPhone/arm64 Debug target build passed (includes cancellation check after late reply):`/tmp/airsim-operation-recovery-final-build.log`; `git diff --check` Through.
- Client added recovery version not installed; U30Air `8041906` Uninstalled status is from device thread handover, this thread has not operated or re-detected USB devices. No commits, pushes, or releases.
