# Set Rolling Performance Optimization

2026-11-04 · VoBLE The Work Tree

## Evidence and Scope

User Report iPhone Scroll card on the settings page. Source code confirmation `iTamasSettingsView` Observe the whole `AppModel`, The model also forwards changes to local devices, Bluetooth, and audio objects; these events do not all affect the setting home page, but the original home page is located directly in the observer's page constructor. The home page also repeats device history and connection status. Instruments The only reason to drop frames has been located.

## Modifications

- Home Content Extraction as None `AppModel` Dependent independent view, updated with comparable value snapshots. device ID, name, connection instructions, mode, version, pure local switch/busy/error, call lock and language all participate in the comparison; skip home page content recalculation when unrelated diagnostics or history updates and snapshots are not changed; outer owner still receives model events and calculates input snapshots.Form Placed inside the comparison boundary, preserving native Section Line Identity and Navigation Behavior.
- Device history and connection status are read once per construct home page input; no long-life cache is added, so device switching and real-time status are not displayed by expired caches.
- The Home Slider is executed by the original setup owner by binding the operation intent, and still reads the latest call and busy status before execution.
- Retain the settings owner, navigation stack, and draft lifecycle. Details page, self-test, and network processing did not decrease frequency or pause; this focus is on the front page scrolling content.
- Glass track cancels the entire track of interactive Effect and frame-by-frame discoloration, retaining only the interactive glass, position animation and original sliding threshold. Soft scroll edges on top, white arrows and system aids.
- Five Tab the SF Symbols Image change to multiplex immutable image, avoid each time RootView Update recreated; icon size kept 20.57 pt.

| Project | Before Modification | Amended |
| --- | --- | --- |
| Home Content Dependency | Overall model page construction | Comparable front page value input |
| HomeEquipment History Reading | Up to two times/construct | Once / Construct |
| HomeConnectionsShow Computing | Twice/construction with equipment | Once / Construct |
| Tab Image creation | Up to five per root view | First five, then multiplexed |
| Glass track touch effect | Track and slide interactive | Slider only interactive |
| Frame time/fall frame improvement | Uncollected | Standby comparison, no percentage declared |

## Acceptance

- iOS Simulator Build through,`git diff --check` Through.
- iPhone Duo / iOS 27.2 Two UI Regression All By: Classification → Connect → Manual pairing → Back → Small component tutorials/preferences; feedback input → Upload Range Preview → Return to reserve drafts.
- The results:`/Users/kyle/Library/Caches/iTamas/DuoSettings20261104/settings-perf-form.xcresult`, 2 tests / 0 failures.
- The first edition will be multiple Section Pack in Form Navigational regression failed in comparison view internally; adjusted to front page Form The whole possesses comparative boundaries, and subsequently the above two regressions pass.
- No real dialing, upload feedback, or cloud self-testing.

Requires continuous scrolling up and down over the same device, the same pairing state, and the same build configuration; emulator navigation regression is not representative iPhone True frame rate up to standard. Instruments Frame time, can not confirm this is the whole cardton reason. 0.9.8（165）Covering the installation to iPhone Air, retention of application data;`devicectl device info apps` The reviewed version is 0.9.8 / 165, `device process launch` Confirmed startup success.Not posted Release Or TestFlight.
