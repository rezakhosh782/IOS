# iOS Baseline Test Fix Record (2026-10-29)

Branch of Work:`codex/device-test-20261029`, based on `6c01709` Add workspace changes. User asked to fix baseline failure first, pure local mode to pause; no push, install, publish or deploy Worker.

## Original Results and Causes

On the record of the initial failed run,198 items  iOS Unit testing has  5 A use case  13 Strip failure assertion. Directed rerun reproduces the same failure.

| Scenes | Cause and Treatment |
| --- | --- |
| Cloud Pre-Dial Status Query | `f83c3a7` Retention optimization; injection of controllable implementation in real send boundary, verify target identity, number of requests, error propagation and active retry by user without access to real Relay. |
| Cloud self-test failed to clear directory | The same optimization retains the last valid observation. Tests instead require failure to return nil, display detection errors, and reserve targets; do not treat cache as a new detection success. |
| VoWLAN Ringtone | The submitted CallKit path suppresses duplicate App ringing. Isolate the fallback ringing test from the emulator’s native CallKit asynchronous callback, and still verify that the main device rings, other devices don’t grab the bell, and stops after answering. |
| Dual Device End Event Timeout | Use cases rely on shared mode, CallKit, and default history data, and previously cloud use cases misinformed the real send path. Isolated mode, controller, and temporary history directories, retain true authentication HTTP, B calls in A calls, end calls, and target non-string assertions. |
| SMS Navigation | Screenshot shows buttons and session lines are normal, but SwiftUI accessibility enumeration is empty in process. Move to `iTamasUITests`Automatically click real controls by the system UI; no private accessibility APIs are used. |

## UI Test Isolation

`SMSNavigationFixture` Only in `DEBUG && targetEnvironment(simulator)` Compile. Explicit test startup parameters select synthetic SMS, use temporary history directories, independent UI preferences, and process-level networking preferences overwrite; skip normal device connection lifecycle. Real machine and Release do not include this fixture.

UI test coverage: three rounds of setup/SMS tab switching, opening and canceling new SMS, opening session, session masking bottom tab bar, return and open again. Original in-process navigation tests are removed after alternative tests pass, not skip regression checks.

## Completed verification

- iOS 27.0 Emulator `iTamas-Relay-Policy-Repro`:Cloud 5 items, ringing fallback, dual device link directional verification passed.
- New SMS XCUITest: Three round trip passes, 0 failed.
- `./android-standalone/test.sh`, `sh android/phone-control-app/test-pure-local.sh`, AVF `go test ./...` Through.
- `Release / generic iOS / CODE_SIGNING_ALLOWED=NO` Build through; not found in formal binary `AIRSIM_UI_FIXTURE`, `SMSNavigationFixture` Or synthetic text message identification.
- Serial Full iOS Validation Passed: 354 Unit Tests, 1 UI Test, all 0 Fail;`xcodebuild` Return to 0 and `TEST SUCCEEDED`. 9 tests with pure local base protocols/strategies do not mean pure local functionality has been completed.
- Unit test host for the first combined run receives a termination signal at the start-up stage, no use case is executed and cannot be counted through; after ending legacy test run, to `-parallel-testing-enabled NO` Complete rerun to get above results. Result package:`/tmp/airsim-baseline-repaired-serial.xcresult`. 

Key commands:

```sh
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -destination 'platform=iOS Simulator,id=9E3C93A6-0972-4AFE-952B-AFC414F598AC' \
  -derivedDataPath /tmp/airsim-pure-local-derived -parallel-testing-enabled NO \
  CODE_SIGNING_ALLOWED=NO test

xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas -configuration Release \
  -destination 'generic/platform=iOS' -derivedDataPath /tmp/airsim-baseline-release \
  CODE_SIGNING_ALLOWED=NO build
```

Emulator results do not represent real cellular calls, Bluetooth audio, lock screen PushKit or Tailscale on-device validation; pure local mode has not yet completed wiring and full link verification.
