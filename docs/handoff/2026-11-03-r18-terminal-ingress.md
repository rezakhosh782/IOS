# R18 Client Final Entry Survey and Candidate Fixes

## Evidence and Conclusion Boundaries

User report: The device has returned ended and the iPhone continues to time. Desensitize files provided by the U30Air thread:

- `out/r18-iphone-terminal-trace-safe.json`: 2026-11-02 17:22:24.629857Z `/api/events`, 17:22:24.648918Z `/api/calls/events` I have completed HTTP 200.
- `out/r18-refusal-identity-evidence.json`: In the final state of device 17:22:24.557532919Z, the backend/canonical ID matches the 17:21:49.236310063Z dialback receipt, and state=ended, ended_at is complete.

These records prove that the final interface network response arrived in time, excluding phone decoding, registry acceptance, and UI cleanup events,**Can’t independently prove that the phone has ended consumption, nor can the following defects be the sole cause of this physical device failure**. The user confirms rejection of baseband release with about 23 seconds delay, continued investigation by the U30Air thread; EARLYMEDIA does not equal denial or announcement content evidence.

## Reproducible client defect

After the call has been dialed via canonical WLAN and saved clear receipt,`LocalDeviceDirectory.metadata` nil may be returned during the revalidation of health information.

1. Main polling `poll` Because of `ownsLocalCallPresentation` into the local belonging branch, but `canonicalSource == nil`No end of call.
2. Even if submitted directly to `applyAgentCallRecord`This method also returns false for the same discovery information check.
3. Clearly belong to the current call  ended Discarded, Life Cycle Still  connecting, interface with the media lease is retained, subsequently manual dialing is  busy Rejection.

Added XCTest `testAuthenticatedTerminalSurvivesUnavailableDiscoveryMetadata` Executed and failed before modifying production code: final state not accepted, interface not closed, Registry/media not released, manual dial busy again. Logs before repair `/tmp/airsim-terminal-regression-before2.log`. This is a failed entry defect, not a guess on the device’s unrecorded state.

## Fixing the border

- WLAN finals that have received receipts take precedence over the attribution saved by Router: matching Agent, Canonical ID, backend ID, locking WLAN channel; not inferred with the same number, empty active list, or discovery record of another device.
- Long polling starts prioritizing capture source from locked call, must match the full API route (containing pairing credentials), not IP alone or discovery list pushback device.
- Continue to close bound calls without relying on temporary health metadata. Primary poll submits final state before processing non-final state; old active cannot resurrect closed records.
- Do not use this entry for BLE locked calls, do not accept no return or dial confirmation.
- Follow Registry / onFinish / CallKit / UI normal cleanup and one-time prompt policy without launching a second dial or additional hangup.
- Added native Verbose diagnostics: decoded_terminal, decoded_failed, router_terminal, receipt_terminal, lifecycle_terminal, presentation_cleared. Record only if endpoint path, status, quantity, epoch and identity match; no number, actual call ID, Agent ID, key or audio recorded. No automatic feedback upload added.

## Validation and To-Do

Verify the results:

- Added XCTest before fix actually failed, preserving interface, media, and busy reproduction evidence.
- DeviceCallActionRouterTests after the first round of fixes: 32 items passed.
- After locking the source, the final iOS 27 emulator executes DeviceCallActionRouterTests, DeviceCallRegistryTests, DialOperationRecoveryTests, a total of **47 passes and 0 fails**; log `/tmp/airsim-terminal-regression-final.log`. This actual execution to XCTest, not just compile or native host adapter.
- `python3 scripts/tests/r18-call-safety/run.py`: **50 Productive Call Strategies Asserted via**. 
- `git diff --check` Through.

Added regression coverage health information not available, duplicate final states, replacement calls, faulty device/canonical ID/backend ID, BLE channel isolation, no fail-cast at end after turn-on, and different pairing credentials under the same IP are not recognized as the same polling source. True two-way transmission of normal audio is not covered by these mock tests.

This round has no installation, real dialing, recording or device operation, and no change to the U30Air work tree. The user’s phone is still not considered a candidate. R18 on-device validation remains FAIL, and the release is suspended; after subsequent installation, check decoding → Registry → lifetime → presentation by both parties, and accept immediate manual redial and normal bidirectional voice.

## 2026-11-03 User Authorization Coverage Installation

This section replaces the stage status above for ”This round is not installed”. After users explicitly asked for ”Install”, iPhone Air has been updated from 0.9.8 (158) coverage to **0.9.8(159)**,No data was uninstalled or purged. devicectl Confirms the installation was successful, the phone version is 159, and successfully launches the main app.

Build 159 for the main app, widget, and embedded Watch package; this does not mean that the watch has been installed or accepted independently. Includes final entry repair, original request read-only results query and new version feature introduction. Keep work tree changed. Build log `/tmp/airsim-terminal-build159.log` Show BUILD SUCCEEDED, codesign deep signature check passed. Installation parameter is CURRENT_PROJECT_VERSION=159, no Release was created. Master executable UUID:21F53D93-0CF7-3325-8B28-32F054C12DBC.

Users still need to manually test rejection after closing, one prompt, clear manual redial, normal two-way voice and active hang-up. Delay before baseband release must be recorded separately; operator early media still not accepted.R18 Continue to pause posting.
