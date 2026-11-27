# Tailscale / Other VPN Tunnel Feedback Review

Baseline:`VoBLE` / `6f3ec6f`,Apps Android 123 / iOS 147. The following is a source code fix candidate, not a release or physical device retraction application.

## Log Evidence and Limitations

- [Android Feedback](https://app.notion.com/p/408f8285a7fd81038c0dff5d63916ca1):Nothing A059, Android SDK 36, 0.9.8.18 (123). 04:35:56 UTC Cleared the log and after that until 04:38:23 `/v1/health`, events, status Forwarding records; there is no dial/receive POST or PCM connection record.
- [iOS Feedback](https://app.notion.com/p/408f8285a7fd81c8b7efe8442da34632):0.9.8 (147), exported at 04:37:22 UTC. There are only 33 base audio stage events at 01:03–02:14 UTC; no current endpoints, network switching, or HTTP failure details. 02:12:19 Only answer_observed, and it is not possible to judge the cause of subsequent failures on this basis alone.
- Android logs included in iOS feedback overlap with standalone Android feedback. Full attachments are consistent with page content, no hidden failure windows.
- PCM not_connected/zero bytes at idle does not equal audio failure; earlier first_downlink does not prove that the current tunnel is normal. There is no evidence of port filling error, VPN ACL rejection, or this failure is from Relay.
- User confirms use of Tailscale and other VPNs; specific VPN products, failure stages, and error text are still to be added.

## Source Code Confirmation and Modification

1. Manual routing filtering after network changes only retains 100.64/10, which excludes RFC1918 addresses for other VPNs.**No candidate verified**Re-do signature health/identity checks after network changes; new Bonjour can still replace old, unverified DHCP addresses.
2. Wi-Fi becomes unavailable when the original recovery task returns directly. Now Idle State Recovery has saved candidates and probed once, so that cellular + VPN doesn’t have to rely on Bonjour. Existing recovery logic continues to take charge of subsequent retryings without adding a cycle timer.
3. Recursive fallback may switch back and forth when LAN and manual VPN endpoints are offline at the same time. Each endpoint is now accessed up to once in the same round, and the expected agent ID is retained across candidates, and failure remains a failure; subsequent independent recovery can be retried.
4. Check cancellation/generation after detection is completed and log await, active calls do not automatically switch candidates.
5. Verbose export annotation verbose_enabled; when detailed acquisition is enabled, the health probe fails to record control/PCM ports and errors, does not record credentials or request body.

This resolves a code-confirming recovery defect and is not a substitute for reviewing the failure on the user’s device. No changes to Android port allocation, VPN configuration, ACL, Relay or APNs were made; no changes to main work tree.

## Step by step

1. Open Verbose Mode in Verbose Log Debugging on iPhone. Keep existing logs and record the time to reproduce; do not empty your Android log after reproducing.
2. Manual pairing is done using the actual pairing port shown in the Android pairing window; the control/PCM port is automatically obtained by encrypted pairing and cannot be filled as a wireless ADB port.
3. Test Tailscale 100.64/10, other VPNs 10/172.16–31/192.168 Address: Wi-Fi → Cellular, VPN Disconnect, App Back to Front Desk, Confirm that signature health verification was successful.
4. Same round let LAN/VPN not reach, confirm that there will be no unlimited fallback between the two endpoints; verify again after recovery.
5. Dial, answer and check bi-directional audio separately; active calls should not be swapped to the other endpoint by background health probe.
6. Upload both end feedback immediately after failure, with Beijing time, VPN product, failure stage and error report. If the control is normal and PCM is not working, then check the actual PCM port/forwarding rules, do not guess based on idle snapshots.

## Verify the results

### Samsung Hotspot + Tailscale Manual Pairing Supplement

User further feedback Android shows that the pairing is successful, but VoWLAN is offline. Source code confirmed `PairingServer` Wait 12 seconds for control/PCM gateway of same inbound interface after saving key; original implementation triggers even if no port is obtained `onSucceeded`Now display this branch as “Key saved, but Direct Gateway is not ready” and record the existing gateway diagnostic status; keep the existing 200 registration response for older iOS to identify missing route proofs, do not falsify ports, do not close identity check, do not clear pair configuration.

This fix eliminates Android errors and does not mean that Samsung gateway cannot start. `vowlan_state` / `vowlan_lifecycle_failed` / `pcm_probe_failed` Log confirmation when fault occurs. The previous accessory model is Nothing A059, which cannot replace this Samsung field evidence. The current ADB has no device and has not operated the user Samsung.

This increment has been passed `android/phone-control-app/test.sh`Complete build of Standalone debug APK (includes new source code anti-regression check) and Standalone debug APK. No real PairingServer double-ended timeout scenario is executed, no debug APK is installed; debug signature cannot be considered as a release package that overrides the official signed installation.

- iPhone Air **Simulator**(iOS 26.5): Xcode compiles and runs 19 directional tests, 19 passes and 0 fails. Includes 5 new regressions, 5 existing VoWLAN network recovery tests, and 9 routing/pairing/identity and port proof tests.
- Added test coverage: Reserved Non-CGNAT Private Network Candidates, Candidates Not Equal Online, Invalid Route Filtering, New Bonjour with Call Routing Priorities, Bounded Endpoint Attempts, Verbose Switch Identification. Not Full Controller Timing/Real VPN Integration Acceptance.
- `git diff --check` Passed. Full-project test was not run; existing XCTest link deployment version and Swift concurrent warnings are still present.
- Nothing A059 and iPhone were not installed or reviewed in feedback, nor verified VPN/ACL/actual ports of both; cannot claim that this user failure is gone.
- Uncommitted, unpushed, unpublished or installed; perform the above-mentioned physical device review after the next candidate build.
