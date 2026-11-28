# Root / The auto mode of PCM Repeated restart repair

2026-11-03, VoBLE Work tree unchanged. Keep it in the same tree Agent Automatic detection feature.

## Causes confirmed

Redmi 9 The read-only process and log check found two `RootBridgeMain` Services survive at the same time, each maintain PCM child process. about each 1.3 Seconds appear `stopping stale PCM bridge` → Each other `PCM bridge exited code=137 restart=true` → Restart. Not just the page flashing, can't be determined that MediaTek The audio interface is not compatible.

There are four problems with the old implementation stacking on top of each other:

1. Close Root transmission only ends to start it `su` process and cannot guarantee its shell / `app_process` The child process exits.
2. Root The service is not bound App the life cycle,App The old service restarts automatically. PCM.
3. From the Shizuku Switch Root Clear only client references, old Shizuku daemon It can still maintain its own bridge.
4. “Clean up the old PCM”There is no cross-process ownership protection; both services clear each other's bridges as old processes.

## Modifying behavior

- Root Increase the band existing token Certified shutdown, Stop your own before request completes PCM Subprocess. Apply private lease file to close exit signal when request fails.
- Root Surveillance Belongs App the PID **Start time with process**, Prevent PID to be multiplexed;App Stop service after exit or lease removal. lease is located in directory where private, non-participating backup is applied, avoid cache cleanup causing unexpected exit of channel; normal exit cleanup files.
- New Root Migrate old versions of same package name, same user cache path, exact old parameter format at startup Root supervisorFirst stop supervisor, and get it PCM Service of Ownership Cleans Up Remains PCM; Not choosing a new deal helpertheShizuku Or other applications.
- Root With Shizuku In clean up or start up PCM Must get abstract local for same application socket Ownership; fails when occupied, doesn't kill another holder's bridge.
- Exit Sets Irreversible Stop State to Stop Late Processes From Exiting Callback Restart PCM.Subprocess stops and volume resumes before release ownership.
- Root Do not restart when connected or starting up. Auto mode start-up phase preferred Root, Falling back after failure Shizuku; Only Root Not silent to fall back.
- Permission option in registration Shizuku sticky initialize before callback; connection result and channel switching in the same worker Serial processing and rejecting late results of old choices by algebra.
- Switch Root Will really remove this app Shizuku User Services; Switching Shizuku Will close first RootDuring the short release of ownership Root Launch for bounded retry.

No change this time. PCM sample format, dial, pair key, or Relay configuration and also not claiming to fix Redmi 9 Two-way voice compatibility.

## Verify

Added automated testing:

- Root Life Cycle & Selection Strategy: Exact Old helper Identify, other users / Application exclusion, new protocol helper not migrated, process startup time and PID Multiplexing, Repeat Start,Root-onlytheAuto Fallback with late results.
- Direct testing `ShizukuBridgeUserService` Ownership and Closure: The Second supervisor Unable to access PCM Clean up / start up; close only end own child process once; allow new after release owner; Late exit callbacks can't resurrect old bridge. using simulation OS socket / process, without making phone calls or recordings.
- Complete `sh android-standalone/test.sh` Includes original audio, permissions, SMS, pure local mode and Standalone APK Compile; reserved deprecated API Warning.

Actual Results: Complete Standalone The return to pass;Root Identify / Choose a strategy 26 Claims passed; ownership of final supplement and queue to restart the race 9 Item Assertion Passed.Finally Constructed Again Standalone Debug APK Through the`git diff --check` Pass. The test package is not officially signed release package, not covered in the phone Release Installation.

This round has not installed the repair package or changed the current permission selection of the phone.

1. When idle from only Shizuku Cut to only Root, Observe at least 60 seconds and only keep one PCM supervisor / Bridge process, log no alternation kill / restart.
2. Cut to automatic,Root Do not repeat creation when normal;Root Drop back when unavailable Shizuku.
3. Quickly switch between the three options and the final channel is consistent with the last selection.
4. End and reopen App, Old Root Service exits, new service stably takes over; first upgrade of legacy legacy service can be cleaned up by restricted migration.
5. Users manually test calls, hang ups, and volume recovery; not pass mock tests as real-time calls have been fixed.


## 2026-11-04 Real machine supplement with Debug 128

Debug 127 Installed after uninstalling the original package as authorized by user. Root Successful launch after authorization PCM, Two old Root supervisor Removed by migration. User then selects only Shizuku, Root With normal withdrawal,PCM Withdrawal recorded as `restart=false`; It should not continue to show at this time Root Connected and also no two permission channels are required to be online simultaneously.

Shizuku The main service is online (v13theUID 0）, But its iTamas The User Services in 30 No callbacks were received in seconds. The original interface was started because there was no waiting period. There is no evidence that the underlying startup failed.

Debug 128 Increases 35 Second binding period, clear failure prompt and manual retry; timeout does not cycle to create service. Shizuku SDK Client connection cache, avoid retrying old callbacks; channel switching, old timer, late connection is isolated from channel algebra by try numbering. Root / Shizuku Connections display and settings page refreshes continuously.

Complete `sh android-standalone/test.sh` Passed, added binding term test 12 The item asserts through,`git diff --check` Through.Debug 128 Passed `adb install -r --no-incremental` Coverage 127, Retain data; check version `0.9.8.21-redmi9-debug (128)`, Cold start successful. Real machine new process record `shizuku_user_service_bind_timeout`, proof that the waiting period is in effect, but Shizuku User service is still not started. This time only user selected Shizuku, No change to Root.

Recommend this machine temporarily use only Root; Manual verification required MTK Two-way call. No dialing, answering or recording this time, not released Release.


## Subsequent Root Cause Confirmation

2026-11-04 It is confirmed native Shizuku 13.6.0 the `LoadedApk.makeApplication` The null pointer occurs iTamas Before service construction. Downgrade official by user authorization in situ 13.5.4 and restarted after the actual Shizuku Connect and PCM Successful start-up; no switching required Root.Debug 129 Covered installation. Previously“The underlying cause is unknown / Shizuku Still not booted”The records are updated by this result, see more [Redmi 9 Real Machine Record](android-redmi9-pcm-adaptation.md#2026-11-04-shizuku-Initiate root cause and-debug-129)Two-way calls still require manual acceptance.
