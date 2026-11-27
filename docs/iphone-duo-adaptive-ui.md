# iPhone Duo Fits with Variable Size Window

The SwiftUI interface has been adjusted according to Appllama App Design Skill’s native controls, window security area, status continuity and simulator validation principles. Keep the native TabView, navigation bar, form and system color, and do not select layout by model name or fixed screen resolution.

Reference:
- [Appllama App Design Skill](https://github.com/Appllama/appllama-skills/blob/main/skills/appllama-app-design-skill/SKILL.md)
- [Apple: Prepare your app for iPhone Duo](https://developer.apple.com/iphone-duo/prepare/)
- [Apple: Designing for iPhone Duo](https://developer.apple.com/design/human-interface-guidelines/designing-for-iphone-duo)

## Interface Behavior

- iPhone allows vertical and left-right screens; depends on the current window’s security area, does not read the entire screen size.
- Dial page: narrow window is vertically arranged; wide window is divided into number/device area and key area. Change size does not rebuild number status. Short window can be scrolled, key no less than 44 pt.
- Call page: Wide window to display contacts and call operations side by side; narrow window to display portrait. Layout changes do not change call ID, audio connection or hang up/take action. Large font and short window to scroll.
- Text Messages: iOS 17 and above uses the native NavigationSplitView, displays lists and conversations in a wide window, narrow window uses the system to return navigation. Conversation details keep the same view identity, so that drafts are not reset when windows change. iOS 16 retains the original navigation stack.
- Call keyboard uses scrollable content and medium/large system height to avoid the last row of keys being cut when cross-screen.
- Accessibility wordmarks use single-bar; Settings, Contacts and Recent Calls continue to use the existing native scrollable interface.
- The top other device caller prompts are inserted through the security zone to reserve space for the body; SMS list is laid out according to its own security zone, and recalculate height and restore original message position when the actual width of the set changes.

## Set the revision acceptance (2026-11-04）

The new version is set in Duo Complete five on dedicated runtimes UI Journey verification, including the maximum number of horizontal screen, manual pairing return, feedback draft and cloud self-test entry. See detailed results, limitations and screenshots. [Set a facelift Duo Verify](design/settings-2026-11-04/DUO-VALIDATION.md).

## Call/SMS Adapt to Acceptance (2026-11-02）

The new version is set to verify five UI journeys on the Duo dedicated runtime, including a vertical screen maximum auxiliary font, manual pairing return, feedback draft and cloud self-test entry. See detailed results, limitations and screenshots [Setting Up Revamp Duo Validation](design/settings-2026-11-04/DUO-VALIDATION.md). 

## Call/SMS Adaptable Acceptance (2026-11-02)

Duo emulator application startup and test execution restored, current implementation passed **10 Directional Tests**(Three rounds: 4 layout/text interaction, 5 core UI regression, 1 expansion screen large-word operation). Build and `git diff --check` Pass. Not a full-project test pass, nor does it represent real call acceptance.

| Check | The results |
| --- | --- |
| Dial Number Rotate Retention, Append Number, Empty | UI regression through |
| SMS with keyboard rotation, draft retention | UI regression through |
| SMS repeatedly goes in/back with switching tabs | UI regression through |
| Contact Search, Recent Call Title | UI regression through |
| Call/Call operation clickable, DTMF end reachable | Synthetic Call UI Regression via |
| Scroll down, end button, empty the screen | Added UI Regression via |
| Window Layout Rules, SMS Selection and Reading Anchors | 4 Tests Passed |
| Draft SMS, dial number after folding/half unfolding | Device Hub Hand-Verified Pass |
| Dark color, XL settings page, expand screen SMS bar | Screenshot Check via |
| Real phone calls, audio non-disruption, hardware folding and frame rate | Not verified; Duo physical device required |

This round actually fixed: Duo native navigation container still participates in click determination when call display, causing the answer button to be visible but not clickable. Now hide the underlying TabView display, click and accessibility access, and top the call layer; retain the navigation status without changing media or call status machine.

Test evidence is present `~/Library/Caches/iTamas/DuoValidation/`: 

- `duo-targeted.xcresult`: First round results, including 4 passed layout/text interaction tests and subsequent UI failures that have been fixed.
- `duo-ui-final.xcresult`: 5 core UI tests and 0 failed.
- `duo-large-text.xcresult`: Expand the screen size test, 0 failed. XCTest automatically screenshots as black graph, not as visual evidence; assert and execute records are valid, visual inspection alternative Device Hub.
- `duo-open-incoming.png`, `duo-open-settings-dark-xl.png`: Expand the screen shot.
- `duo-flow-primary-1.mov`:Inside screen recording of folding process;Inside screen black screen when switching to outer screen, not as frame rate measurement.

No commit, push, publish, and no overlay to install real devices.

## Verifying the Boundaries

Toolchain is Xcode 27.2 (27B52) and Duo-specific iOS 27.2 Runtime (24B91016s). Application installation, startup and XCTest execution resumed on 2026-11-02 a.m. `Data Migration Failed` Diagnosis, which cannot be called runtime root cause has been fixed; the latest acceptance results are seen at the end of this article.

Simulator validation does not replace real call link, hinge hardware input, audio continuity and true frame rate measurement. Test data is isolated synthetic SMS/call, no real gateway connection, no real phone calls.

Automated regression entry:`PhoneWindowLayoutTests`, `SMSNavigationUITests`.Tests to isolate data using emulators, do not connect real gateways, do not make real calls.

### History Verification Record (2026-11-01, updated by results above)

- Xcode 27.0 emulator compiled through; window layout rule 2 items tested through.
- Call button/call keyboard on iOS 26.5, Contacts and Recent Call toolbar, SMS recurring entry return, SMS draft rotation test with keyboard passed separately.
- Dial number remains in rotation; instant assertion failed after ”emptying” of the cross screen, added and pending UI update assertions and cross screen digital input checks, has yet to be reviewed and cannot be considered passed.
- After the test run, the result packet collection and subsequent simulator start has been stalled for a long time. Console logs and recordings have been kept, and the process is stopped.
- The round has since been updated to Xcode 27.2, see Toolchain Records below; Widescreen, Dark/XL fonts, Duo folds and True Frame Rate still need to be verified.

### Toolchain Update Progress

2026-11-02, Xcode 27.2 has been installed from the Mac App Store with command line confirmation version 27B52, including the iOS 27.2 SDK. The update was paused due to less than 1 GB of free disk; after user confirmed that older emulator runtimes for iOS 26.5 and watchOS 26.5 have been uninstalled, retain emulator device data, projects, signatures, and release packages, and complete the main program update.

The user has completed native administrator authorization and the shared component installation is complete. Duo dedicated runtime is ready:`com.apple.CoreSimulator.SimRuntime.iOS-27-2-iPhone19-4`Built 24B91016s, the list of supported devices explicitly includes iPhone Duo.

Xcode automatically selected two iOS 27.2 builds: Duo is not included in the list of supported devices for 24B8117; Duo is supported in 24B91016s. `simctl runtime delete` Clean up this new 24B8117, first prompt MobileAsset is not recycled, after the tool recommends rescanning and deleting records, disk space remains unrecovered.

Users are authorized to remove older iOS 27.0, retain device data and watchOS 27.0. Delete also appears `SimDiskImageError code=30`,Runtime registration records removed but MobileAsset is not recycled and cannot claim to have released about 8 GB. Also cleaned up the previously iTamas built renewable intermediate cache, preserving installation packages, archiving and current test products.

I have completed Xcode 27.2 `build-for-testing`(`TEST BUILD SUCCEEDED`);Trying to run directed regression in the original iOS 27.0 emulator, the test boot phase stalled, has not entered the test case, has stopped the round and restarts the emulator service.

### Duo Run Validation Record (2026-11-02)

- New build `iTamas-Duo-UI`The Device ID `73968C4F-F842-42EA-B025-FE93DC266FCF`. 
- Device MobileInstallation Log Confirmation `com.example.airsim`(build 152) The installation was successful; the long wait for the tool cannot be determined to fail.
- First initialization and a clean restart are reported `Data Migration Failed`;Uninteractable iTamas screenshots were not obtained, Fold/Expand, Dial Empty, and Duo regression of SMS drafts was not accepted.
- No clear evidence of ENOSPC or application crash was found, and insufficient disks cannot be asserted as the cause of initialization failure.
- Finally about 2 GB of disk space; the test simulator was turned off and stopped pending requests. Next, save other jobs, restart your Mac and restore enough running space before verifying the same test device; no need to re-pair real devices.

### Review after Mac reboot (2026-11-02)

- Disk free space is restored to approximately 37 GiB after the user completes the restart; Xcode 27.2 and Duo-specific runtime is still Ready. Old iOS 27.0 registration records reappear, not deleting runtime or device data continues.
- Raw `iTamas-Duo-UI` Report again `Data Migration Failed`.Built blank test equipment `iTamas-Duo-Clean-Verify`(`C8A196D1-3DE2-4D56-960F-E244DCC39B53`Keep the original test equipment.
- Blank devices also failed to migrate before installing iTamas. System logs include `Reporting migration failure due to migration progress window incident`, and WebBookmarks Migration Monitor exception; iTamas startup failure cannot be determined accordingly.
- After the system starts up, Device Hub can display the home screen and fold/expand control. iTamas build 152 install log to confirm success. Still need to verify that the app starts properly and interacts.
- Restart cleaned up before. `/tmp` Build and diagnostic files in this round. `~/Library/Caches/iTamas/DuoValidation/`Contains system migration logs, process sampling, screenshots and re-build logs; old round results only retain the recorded conclusions of this article.

- iTamas startup request for blank Duo is finally returned `NSPOSIXErrorDomain Code=3`: `Application launch ... did not return a process handle nor launch error`.No application acceptance is entered.
- Turn off the Duo and run-time controls: iPhone 18 Pro Max (iOS 27.0) has started in about 20 seconds,`bootstatus` Clear return `Finished`. This results only indicate successful system start-up of a normal device and is not a substitute for Duo folding or iTamas application testing.

- New arm64 after reboot `build-for-testing` Passed again (`TEST BUILD SUCCEEDED`), the product is located in the above persistent cache `DerivedData/Build/Products/`.build pass does not represent interaction regression pass.

- Oriented Regression on a regular iPhone has started the test runner and entered `testCallControlsAndKeypadRemainReachableInLandscape`; and then stopped at `Launch com.example.airsim`,The first interface assertion was not reached. Wait about 4 minutes to actively interrupt the round. The result is not counted as test pass and the layout assertion failed.
- This round only updates diagnostic records, no new product code changes, no commit, push, release or overwrite install real devices. You need to restore stable emulator application boot/test link before dial emptying, draft retention, folding, dark and word verification. No need to restart your Mac unconditionally.

### Launch Recovery Interact Retest with Duo (2026-11-02 AM)

- In the `iTamas-Duo-Clean-Verify` Reinstall the build on and start, both system ”Settings” and iTamas return a valid process, the actual page is operable; stop/start iTamas again also succeeded. No original device or user data was deleted.
- `bootstatus` Still reported migration failure, but did not prevent this app from interacting with XCTest. The cause and effect of this diagnosis was not confirmed before, no need to modify the App business logic to hide system diagnostics.
- Enter with real on-screen keyboard after user stops other emulator operations `123`,Verify Expand → Fold → Expand, rotate and semi-expand, SMS drafts remain; Fold will close the keyboard, re-click the input box to continue typing.
- Dial In Input `123` The backfold remains, continue to click the number appendable; expand the caller page to show contacts and answer/reject double bars, fold restore portrait layout.
- First Round Orientation  XCTest Full End:9 the item  5 the adoption of 4 Item failed. Pass item as  2 Item window layout rules,2 Item SMS Select/Read Anchor Point and  1 Item with keyboard draft rotation. Failed item includes old `tabBars` Queries are not compatible with Duo system navigation, and cross-screen call button clickability, subsequent correction/retest records are as follows.
- UI testing has been changed to query native tab button, compatible bottom with side system navigation; first mic prompt clearly select ”not allowed”, layout test does not capture audio.

- Subsequent diagnostics confirm that the mic pop-up is not the only reason the call button failed: Duo native navigation container still participates in the hit test under the call overlay.`RootView` Now maintains TabView status during calls, but hides its display, clicks and accessibility access, with the call layer explicitly topped; no change in answer/hang-up or media business logic.
- Duo’s return button is located in the system side toolbar, test to prioritize system `BackButton`,Old system still uses navigation bar return button. No return or clickability assertions removed for passing tests.

- Finally shut down and start the same Duo again:`bootstatus` Return in about 7 seconds. `Data Migration Failed`Then iTamas startup returns a valid PID 77026 and Device Hub displays the app page. Restored is the available install/start/test path, without removing the Apple runtime migration warning. The default appearance has been restored to light color and font size is restored to Large.
