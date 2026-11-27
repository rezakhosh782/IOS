# VoBLE With main The integration record (2026-11-04）

The user explicitly asks VoBLE Changes not yet submitted are checked and collated together mainNot modified `/Users/kyle/codex project/iTamas` Uncommitted work in another branch.

## Source and Retention Scope

- VoBLE Baseline has been submitted:`1f353767faaf26d764f2e359b962e5104d8b693c`.
- main Integration Baseline:`5e32b602aad3e7440549b0d1968b30ab8a7711ef`, Contains reviewed mergers PR #29.
- `c5d4db8`: Generic Android ability detection within the application,Root/Shizuku Life cycle, device audio adaptation, audio only before connection and SIM Number compatible to handle.
- `f7a3fa4`: iOS Set up layering and navigation lean and fixed Tab, SMS search, widget the last five calls/sms per device,Duo Layout and Date Runtime compatible processing.
- `7db0cb5`: Multiplex Worker Self Hosting of Source Code RelaytheHTTP/2 APNs Bridges, deployment configuration templates and instructions.

The user has installed 166 Interface changes are included in the source package. The build version is not automatically incremented by merge; this source code is more than the previous install package. PR #29, It can’t be said that existing devices have acquired this integration content.

## Integrated handling

- The only text conflict is located `iTamasTests.swift` end; retain settings/notification forwarding tests and PR #29 Text and hang up the test.
- Retention Android Audio Before Connecting GET route, and PR #29 the POST resolvethehistory/ack routed and not overwrite each other.
- PR #29 Added endpoint cooling check five, push registration avoidance check one used Date `<=` / `>=`. Change to equivalent numerical timestamp comparison, keep equal bounds and the original evasive time, avoid import again 162 The runtime symbol involved in the crash.
- Configuration template only has place value; scan of change file did not find actual PEM Private key or common GitHub/AWS token.Self-hosted private configuration, generation configuration, data directory and dependency directory are not included in the commit.

## Verify

- iOS Simulator Build and All 483 Item Unit/Integration Test Passed:`/tmp/airsim-voble-main-tests.xcresult`.
- The Merge Build App Inside 10 a Mach-O By `check-date-runtime-imports.py`, No. Date `>=` / `<=` Import.
- Android Master test passed, covering the permission channel,PCM life cycle, early media authorization and revocation,API 29/30/35 SIM Listening, SMS, Network Recovery, etc.
- Android Standalone Debug Build and sign verification; actual Gateway/CloudCallManagertheOutgoingObservation The orientation test passed.
- Standalone audio bridge build and unit/start test pass, including reception, denial of microphone uplink, resource cleanup and device routing fixture.
- Worker 78/78 By; self hosting Relay 5/5 By including real local workerd Control, heartbeat, command to weight, two-way simulation PCMRestart and maintain inlet isolation.
- UI Navigation regression final four passes: set classification/manual pairing, feedback draft return, contact with recent tab switching, SMS session repeatedly entering. See the first three `/tmp/airsim-voble-main-ui-tests.xcresult`, SMS session review see `/tmp/airsim-voble-main-split-ui-final.xcresult`.
- First SMS session test failure stems from old assertion requiring all devices to be hidden Tab; Duo Keep double bars and Tab.Test changed to verify the list row is in a different column from the reply input box and keep the single column hidden Tab Assertions; no navigation was produced for passing the test. In the middle, the navigation bar was used to cover the entire window, and the actual reply control boundary was changed.
- Duo The test finally passed, but the simulator run severely slow, this time did not continue to rerun ordinary iPhone Single bar UI Test.Retaining single-bar assertions cannot be described as validation has been performed in this round.
- `git diff --check` Through.

Local Log Prefix:`/tmp/airsim-voble-main-`; Temporary logs are not a build product that a warehouse can retain for a long time.

## Release Order and Acceptance Boundaries

PR #29 Cross-end protocol and deployment order see [API Compatible Records](pr29-api-compatibility.md): Compatible devices Agent → Worker → iOS.Worker SMS card slots and send line passovers also require deployment updates, not just client updates.

U30Air Collaboration Thread Replies: Final protocol checked, source code tested and ARM64 Compiled through; device-side real phone calls, SMS and joint acceptance are still to be completed, not installed or published. This conclusion comes from the report of this thread, no operation of its source code or USB Equipment.

Only submit, merge, and push code this time. Not installed to phone, deploy server, publish Release Or upload TestFlight. Simulation test is not substitute for real two-way calls,VPN/Wi-Fi Switching, SMS picks, and early carrier audio acceptance.
