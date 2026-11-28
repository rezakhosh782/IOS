# Samsung cellular call output muted (Android candidate 88)

## Real Machine Evidence and Scope

2026-10-16 15:36–15:38 (Asia/Shanghai), Samsung SM-F766U / Android 16 / Standalone 87, Dial via iPhone VoWLAN:

- User feedback Samsung can still hear calls; Shizuku is a shell UID 2000, authorized.
- Framework ongoing reporting during calls `muted=true volume=0 mode=2 speaker=false`. 
- Native to AudioPolicy `Telephony Rx -> Earpiece` patch is active; iTamas’s `VOICE_TX` AudioTrack then outputs correctly to `TELEPHONY_TX`I don’t have a regular audio track.
- Shizuku’s PCM daemon is still an old instance started before installation 87, missing the new PCM evidence field.

This proves that the original frame logo is not enough to accept the user’s request for a physical microphone, and does not prove that an untested HAL interface must be available. Do not promote Samsung results to other vendors.

## Fix content

- The version of Shizuku UserService follows the APK build code, no longer fixed to 9. After the build update, Shizuku replaces the old service of the app, does not restart global Shizuku, does not terminate other app services. Status added `service_revision=10`. 
- New calls even if inherited `muted=true`Also resubmit output mute operation, do not use history flag as this hardware state.
- Only Samsung has zero volume on the built-in microphone and speaker requests native call policy within the control range of existing remote call ownership, PCM-ready controls. Save native index and original mute flag before operation, use the original recovery path for hang-ups, media failures, etc. No Telecom patch release, modify mic/global master mute, record audio or adjust iPhone PCM gain.
- Reflection in the privileged process `AudioSystem.setStreamVolumeIndexAS`: Compatible with four-parameter and old three-parameter forms with separate muted parameters. Check return codes and index readbacks; missing, rejecting or readback exceptions are unsuccessful. No Binder transaction, no non-zero volume pulses are used.
- `output_policy=zero_readback` only indicates that the policy request has been accepted and the readback is zero,**Does not indicate acoustic mute verified**.TXT is still in place `acoustic_check=unavailable`. 
- Save last-audible volume during mute, avoid putting `getStreamVolume()` Return zero is misidentified as user original volume. Restore first volume, then mute bit, avoid positive volume write cancel user original mute; partial failure to retain snapshot to try again.
- Time-limited preparation creates only private candidate snapshots and is returned to the current call after successful return. Reads completed late after timeout do not post status or pollute the recovery value of the next call.

Reference:[Shizuku UserService Life Cycle](https://github.com/RikkaApps/Shizuku-API/blob/master/api/src/main/java/rikka/shizuku/Shizuku.java), [AOSP Call Volume Strategy](https://android.googlesource.com/platform/frameworks/av/+/refs/heads/android16-qpr2-release/services/audiopolicy/managerdefault/AudioPolicyManager.cpp). AOSP caches the most recent voice volume, so only querying flags again does not prove that HAL has reapplied mute; this implementation does not treat API readback as physical validation.

## Acceptance

Automatic regression overwrites historical mute bit, new call re-release, original volume and mute recovery, ignored instructions, interface rejection, resume retry, three/four parameter contract and legacy service version upgrade. `sh android-standalone/test.sh`;Real machine acceptance must be done separately:VoWLAN on after Samsung microphone/speaker silent, iPhone two-way voice retention, hang up after ordinary Android phone output and original volume normal.

If the Samsung policy read back to zero is still sound, it should be recorded as an unresolved OEM cellular output issue and cannot continue to report multiple same frame mute requests as ”Automatic Fix Success”.

## Round of execution

- `sh android-standalone/test.sh` Completely passed (`/tmp/airsim-88-final-tests.log`Includes new volume policies, interface contracts, timeout preparation and recovery use cases, native PCM 55 checks, 13 sets of call mute life cycle, etc.
- Standalone with AVF Bridge’s Android 0.9.7.1(88)Debug APK build successfully. No push submitted, no public release, no modified Relay or iOS.
- 2026-10-16 15:56(Asia/Shanghai), Standalone has reserved data overlay installed to user Samsung Flip7. Service PID replaced from 19204 to 24420, PCM bridge replaced from 19262 to 24458; status confirmed `uid=2000 service_revision=10 pcm=running`. Global Shizuku was not restarted, separate bridge of old AVF was not terminated.
- Start did not see this crash. 16:03 Real call still reported `output_policy=zero_readback pcm_capture=observed pcm_route=verified`,but the user confirmed that Samsung still has sound.So candidate 88 **Not muted acceptance by physical output**;This item remains unresolved and cannot be replaced with frame readback for acoustic validation.
