# Repetitive Activity Repair

## Problem and Border

The same device may display an online card, an offline card on the lock screen, or if the App is online and Spirit Island is offline. The following paths exist in the code:

- Controller only claim `Activity.activities.first`No longer checks for duplicate, ended or removed activities after a handle.
- Updates only compare local `lastState`After the remote push changes the actual content, the same local online snapshot will not be rewritten.
- Multiple `@MainActor` The update is in `await` The period can still be staggered and the main thread is not equal to asynchronous operation serial.
The status page already shows the status of multiple devices, but Relay may still be a caller push-to-start or replace an existing card with an old call without a list of devices.
- LocalDeviceDirectory, device information and some cloud status changes do not directly trigger status card refresh.

## Realize

Each app retains a summary activity that lists paired devices internally; preserves the active activity and immediately ends the rest of the activity and residual end cards. Each sync re-reads system content, expired handles no longer prevents the foreground from creating alternative activities.

ActivityKit operations run serially and merge pending requests. Turning off or stopping the activity invalidates the old request in progress; the old offline write must continue to apply the latest online snapshot after completion. New activity triggers a de-reload without relying on the next poll.

When there is a clear snapshot of the device, the VoWLAN / VoBLE / Relay status of the device is determined online or not, avoiding conflicting global status and device lists. Status changes only update content, no additional polling for Relay.

New iOS Registration Carry `live_activity_presentation: agent_status`. Worker stops creating or rewriting real-time activities through incoming calls, call attribution and call final events; VoIP PushKit, CallKit, and normal notifications are still delivered normally. Old clients retain old behaviors when they do not have this capability field, and old Agent re-registration does not clear the declared ability. Pure local registration does not carry this cloud field.

## Validation and Deployment

2026-11-01: Merge PR #After 19, iOS test build was successful; 30 targeted XCTest passed (9 new activity coordination tests, pure local/Relay export tests, and existing activity showcase regression); 68 worker complete unit tests passed;`git diff --check` Passed by log `/tmp/airsim-liveactivity-build.log`, `/tmp/airsim-liveactivity-tests.log` and `/tmp/airsim-liveactivity-worker-tests.log`. No physical device installed and no worker deployed.

- XCTest override restart de-reloading, end handle replacement, correction after remote content overwrite, update out of order, on-the-go updates when shut down, new remote activity, device online status and registration field isolation.
- Worker test coverage no longer push-to-start when there is no update token, does not overwrite status cards when there are old tokens, while still sending VoIP and attribution notifications; old client behavior continues to return.
- Complete fix requires new iOS and new Worker. Deploying only Worker does not automatically fix duplicate cards that already exist on the old client; the client needs to run it once for cleanup.
- This is not a permanent iOS background execution: When the app is suspended and no new observations, the status card can only retain the recently synchronized device status. Real lock screen, system activity recovery and push still require real-time acceptance.

Real machine check: Open the app only one device summary card left; switch Wi-Fi / Tailscale / Bluetooth, App and card status match; call and hang up do not add cards; close and open real-time activity without duplicates; reopen after kill can still claim and update the original activity.

The ActivityKit lifecycle and activity recovery interface is based on:[Apple — Displaying live data with Live Activities](https://developer.apple.com/documentation/ActivityKit/displaying-live-data-with-live-activities). System non-enumerable history or activity of another Bundle ID is not within the scope of this App cleanup and cannot equate unit test results with all system lock screen exceptions resolved.
