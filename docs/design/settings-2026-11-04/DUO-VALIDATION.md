# Duo Set Up Revamp Verification

2026-11-04 · VoBLE The Work Tree

## Environment and Scope

- Xcode 27.2（27B52）, Duo Dedicated iOS 27.2（24B91016s）.
- Use an existing isolation simulator iTamas-Duo-Clean-Verify, No device data cleared or redownloaded runtime.
- Latest working tree emulator build; version field for emulator development configuration is still 0.9.8（162）, No. TestFlight 162 Source code snapshot. Signature device products are 164.
- The test data is UI fixture; No real calls, SMS, feedback uploads or cloud self-tests.

## Start and Test Tool Fix

Install and start up successfully after reboot,iTamas return to the valid process and Device Hub Show interactive pages. Historical Data Migration Failed Cannot be used directly as a basis for this startup failure; no claims Apple The root cause of the runtime migration alert has been fixed.

Duo The system navigation is located on the side.original UI Test in Content Width 85% Position scrolling, will touch the sidebar tab bar and miscut to the dial page; the test now scrolls from the middle and calculates the clickable area based on the actual lateral/longitudinal position of the system bar. no system bar is hidden, nor business assertions are removed.

After changing the screen/keyboard causes the window size change, test through the element itself `tap()` Parsing click location to avoid old absolute coordinate mispoints. under short window scroll to the inert loaded match button first, then verify that empty form is not submitable; there is no relaxation of that business assertion.

## Automate the results

Five different set-up journeys have all been passed, and the evidence comes from the two round results package that cannot be described as the first round all-green:

| Journey | Result Pack | The results |
| --- | --- | --- |
| Bluetooth mode allows manual cloud self-test entry (no requests) | settings-closed-fixed.xcresult | By |
| Classified navigation, manual pairing and return | settings-closed-fixed.xcresult | By |
| Feedback input, upload scope preview, return to reserved draft | settings-retest.xcresult | By |
| Cross screen maximum auxiliary word number six | settings-retest.xcresult | By |
| Vertical screen maximum auxiliary word | settings-retest.xcresult | By |

The second round for 3 the item0 Failure. Three other positioning failures in the first round are retained in the result packet, whose review has been covered by the second round.XCTest The display attitude may be changed, so these results do not represent that all five journeys are performed on the closed outer screen.

Catalog of Evidence:`~/Library/Caches/iTamas/DuoSettings20261104/`. Includes build logs, result packages, screenshots and source summaries; emulator validation is not equal to real-computer network, audio or call acceptance.

## This look fine-tuned

- Native five Tab Use small line sex symbols and default on the trumpet 17 pt Zoom on Baseline 10%.Header, corner mark, system click area and switch behavior retention.
- Set top of form adoption `scrollEdgeEffectStyle(.soft, for: .top)`; Let the system handle blur, fade, dark and assistive functions. The public interface from iOS 26 Available, current iOS 27.2 Use the same path, no private filters.
- Old systems retain native default scrolling effects.

## Verifying the Boundaries

Duo Install, start and automate operations resumed.Device Hub A timeout occurs during manual operation and the window is changed by other operations, and cannot claim that the complete folding draft continuity has been received. Finally read/operate again still has a timeout or window change prompt; this stop the unreliable manual control path, complete“Unroll → Half fold → Outside screen → Unroll”Continuity is still to be accepted.

This is not real installed iPhone, No requests for real calls, texts, feedback, or self-tests have been initiated.


## Icon with top transition append regression

- `tabs-soft-edge-final.xcresult`: Categories, manual pairing, empty form disabled, return, widget tutorial, appearance page full journey through (1 the item0 failed) to build and `git diff --check` Through.
- The previous round `tabs-soft-edge.xcresult` Passed after correction test because unrolled to inert loaded match button failed; not matchmaking business failed.
- The last time XCTest The main screen is black, not as a visual basis.New `.soft` Styles have been compiled and participated in the navigation tests described above, but the final manual checks for progressive blur dynamic look, dark color/reduce transparency are still to be completed.
- Screenshots and Screenshots from previous icons and edge effects are fine-tuned, only the layout is shown.

### Screenshot of checked settings layout (before fine tuning)

- [Expand Screen Feedback Form](duo-feedback-layout.png)
- [Expand screen size classification](duo-large-type-layout.png)
