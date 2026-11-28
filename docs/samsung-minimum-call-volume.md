# Automatically lower call volume after Samsung is connected (Android Candidate 90)

## Confirmed behaviour

The previous candidate 88’s mute mark and native policy zero volume read-back, did not pass the user’s actual mictal mute test. This round according to the user confirmed alternative, Samsung changed to explicitly set the minimum call volume supported by the system;**Lowest gear does not represent total silent**. 

- Only for Samsung, other vendors follow the original strategy.
- Must have a unique, certified remote call ownership, PCM ready and native call active/held. Pairing, preheating PCM, incoming calls or dialing waiting for an answer do not reduce volume; restore original value when other native calls occur.
- Shizuku shell process read `getStreamMinVolume(STREAM_VOICE_CALL)`Explicit call `setStreamVolume`. Not fixed assuming the lowest gear is  0 Or  1, without changing media volume, mics mute,PCM Gain or routing.
- The lowest-grade branch of this round no longer relies on Samsung’s native zero volume policy that failed previously. Save original call volume and original mute bit when first taken over; repeat settings/Watchdog fixes cannot override original snapshots.
- Hangup, media link failure, service cleanup, etc. Continued recovery and retry process. Restore original volume first, then restore original mute bit; some failed to retain snapshots for retry.

## Diagnosis and Limitation

`local_output=minimum` / `output_policy=minimum_volume` / `minimum_volume=N` The difference is mute.`verified_minimum=true` Only the readback audible volume level meets the target;`verified_muted` Still indicates that the system has the original mute bit, and does not fake the mute success with the lowest level. Save, check and restore volume when it was muted, avoiding the 0 displayed during the mute as the original.

Watchdog checks the actual gear drift on the lowest target, with up to 3 fixes and 15 seconds of cooling. TXT remains `acoustic_check=unavailable`Not just because `muted=false` The normal minimum is a failure and fix it repeatedly.

System Binder call timeout does not mean that the underlying operation has been canceled, original recovery retry must continue; new use cases cover late completion of minimum write, link disconnect recovery and old down volume retry failure. Physical hearing, actual impact on iPhone bidirectional voice, and recovery of device independent volume when the mic/speaker switch still requires on-device verification.

## Validation

- Reproduce the old implementation inconspicuously set the lowest, Watchdog miscalculated the lowest, Samsung failed the volume before answering, and verify the fix.
- `sh android-standalone/test.sh` Complete pass, including minimum level 0/1/2, repeat operations, original muted bits, ignored writes, failed recovery, delayed write-back, Watchdog target check, 15-group call volume life cycle, and original PCM/permissions/paired regression. Built with outdated API/JDK tool alerts, but quit successfully.
- Standalone APK: `android-standalone/build/android/iTamas-Android-Standalone-debug.apk`,0.9.7.1(90). Privileged service revision=11, replace old instance with new build code, do not restart global Shizuku, do not terminate independent AVF bridge.
- No changes to iOS, Relay or pairing credentials; no push, no public release. Final hearing requires users to confirm if Samsung is significantly smaller after iPhone is connected, and the iPhone two-way voice is unchanged.
- Installed to the user Samsung SM-F766U via wireless ADB retention data override, device package information confirmed build 90, main interface started. Persistent log confirmed new service `uid=2000 service_revision=11 pcm=running`; Standby `local_output=normal`No volume is lowered when no remote call is made. The actual call minimum and recovery effect is still to be checked.

Reference:[Android AudioManager Call Volume Interface](https://developer.android.com/reference/android/media/AudioManager#getStreamMinVolume(int)). 

## Candidate 90 Real Machine Failure with Candidate 91 Correction

User Confirmation  90 In the  VoBLE Volume is not automatically lowered on actual calls.2026-10-16 19:24–19:25(GMT+8)Samsung logs show native calls  active, PCM Two-way count keeps increasing, but the whole call stays `local_output=normal output_policy=not_applied`,Watchdog only stops and does not issue volume requests. So it cannot be attributed to Samsung refusing volume write or subsequent up.

Root Cause in Remote Call Belonging Check:`RemoteCallAudioScope` Use `IdentityHashMap` save the call ID by media object; its `containsValue` The VoBLE control message resolves IDs with the same text and objects as Telecom IDs, resulting in failed validation. 91 Keep the object identity of the media owner and unique native call protection, only change the call ID check to text equal; cloud parse ID also benefits.

New lifecycle regression fails in old code first, then validate  BLE/Cloud Independent String  ID Can trigger minimum volume, release  owner Restore in-place gear; different calls can’t take over, release other  owner Can’t undo current policy. Life cycle total  18 A scene. Candidate  91 The minimum level of the device and the actual sound must be confirmed by the machine.

The Complete 91 `sh android-standalone/test.sh` Quit successfully (there are still 53 API/tool alerts), including PCM, Shizuku, SMS compatible, BLE service life cycle regression; this modification review unblocked found.2026-10-16 19:37(GMT+8)Retain data overlay installed to Samsung SM-F766U successfully, device package information confirmed `versionCode=91`,app is started. No iOS/Relay changes, no automatic calls, waiting for users to check physical volume and call two-way voice.
