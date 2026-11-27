# Issue #26: Collect volume and Android native sound strategy

Dates:2026-11-05Branch of Work:develop.

[Original Feedback](https://github.com/kai-wu-cortex/iTamas/issues/26): Pixel 6 After the call volume is up,iPhone The sound is heard and then automatically depressed. The source code confirms that the old policy keeps the call volume at a minimum non-zero level, and Watchdog sees user tuning up as off target;Pixel 6 The Gathering/Volume coupling still requires true electromechanical level verification.

## User Entry

Android iTamas → Set up → **Remote call volume and native sound**.

| Select | Behavior |
| --- | --- |
| Auto Fit | Google Pixel 6 Keep call volume; other devices follow a minimum non-zero volume policy. Only for existing feedback, not inferred from manufacturer or chip. |
| Reserve call volume · Priority Distal Sound | No Android call volume or mute output. Users adjust to the appropriate level in Android call, watchdog does not force down; hangs up and retains adjustment. All models are optional. |
| Decrease native sound · Minimum non-zero volume | Maintains minimum non-zero call volume and restores state when hung up. Suitable for devices that have been verified not to affect distal loudness; complete muteness cannot be guaranteed. |

Settings are saved natively, independent of VoWLAN/VoBLE/Use the same PCM Cloud transmission of the bridge. If the volume is low, the reserved mode will not be selected.“Best volume”, It needs to be manually cranked up.

Hardware output decay independent of the acquisition link is not currently implemented. So the retention mode is clear: Android may sound or leak. iPhone Software gain masks low quality acquisition.

## Achieve

- The output policy is separated from the transmission type, and the setting is App Parsing the incoming permissions service.
- The retention mode of watchdog Snapshot recognizes the current volume of the user, not depressed by change execution/Unmute; original service detection, permission channel recovery remain.
- Change from reduced mode to reserved on call: restore volume before depressing first. Restore failure preserves old snapshot and reports failure for subsequent retry; no depressed gear will be saved as a new benchmark.
- Switch only VoWLAN/VoBLE Avoid ending up only reverting to the lowest gear by not resaving the volume snapshot.
- Shizuku Binder Increase the interior transaction 8; Root Channel increase corresponds `output_policy` Request.Old transaction 3 Retention. New policies that fail to support old permissions will explicitly fail and use old down volume logic silently; restart the permissions service or install subsequent version-added packages.
- Service Diagnostics revision Updated as 12, Snapshots contain `output_policy=preserve_volume` / `minimum_nonzero_volume`; Diagnostic instructions sync updates.
- No modification RelaytheiOStheU30Air Agent Or AVF Network APIBefore that Issue #20 No repair reservations were submitted.

## Verify

- `android/phone-control-app/test.sh` Through.
- Added Pure Logic Test: Auto-adaptation only works on Pixel 6, Any model manual override, continuous volume adjustment and hang-up do not rewrite user selection, mute state hold, invalid policy reject.
- Added watchdog test:3 Minute Synthesis Sample Continuous Change Volume/Mute, retention mode does not trigger volume repair.
- New coordinator test: set not to change volume, call/Watchdog/Reconnect retention policy and transfer tag, reject old fix after hangup, and reject unsupported retention policy.
- New Real Permission Service Logic Test (Simulation) AudioManager）: Switch to Retention, Cross Transfer, Failed Retry Recovery, Manual Adjustment and Hang Up in Retention Mode.
- Standalone Debug Build through;`git diff --check` Through.
- No real call was installed, submitted, posted, or initiated.

## Pixel 6 Real Machine Acceptance

1. Confirmation is set to auto-adapt, page shows current reserved volume; permissions service applies policy normally.
2. Manually make test calls at Pixel 6 Turn up the call volume; hold for at least a minute to confirm that it is no longer automatically back to the lowest gear,iPhone The sound stays clear.
3. Test separately iPhone Listener, speaker, and earphones; confirmed no masking of acquisition volume issues with switching outputs.
4. Check After Hanging Up Pixel 6 Volume is still user adjusted, again dial not back to lowest.
5. Select lower, then reserve, confirm the volume before the call; verify that the actual local level of leakage is acceptable.
6. Export Android Audio Diagnostics, Check `output_policy`Volume and watchdog Fix the event. Real PCM Loudness and acoustic leakage have not been accepted.
