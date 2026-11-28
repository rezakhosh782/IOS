# Android 13 Call Downline Near Mute: Candidate Fix

Android Standalone/Bridge Release Candidate `0.9.8.1 (93)`Not released yet, not accepted on the devices reporting issues. iOS, Relay, PCM format, sample rate and microphone policy are unchanged.

## Log Evidence and Judgment Boundaries

Two logs that can be read from the same VoWLAN phone:`manufacturer=Zhenqing`, `model=TYH123U`, API 33, App `0.9.8 (92)`. Another attachment is limited by native access and has not yet been read.

After the audio takes over, the old version performs `policy=mute`System read back `muted=true volume=0`. After several samplings, the cumulative bytes of the downlink continued to increase, but PCM16 peak only `1`;On the upside, there is still data. On the end of the muted record, the cumulative peak of the downside increases `6280`. 

This strongly suggests that the phone’s call output is muted. `VOICE_DOWNLINK` Capture, but not the proven conclusion of the manufacturer’s HAL principle: there is no silent A/B recording for this physical device, and no iOS playback log.`pcm_route=verified` Only the cellular uplink routing verification is stated, does not prove that the downlink sound is audible; byte growth does not equal valid speech.

## Fixing strategies

- Only for `Build.MANUFACTURER=Zhenqing`(ignore case and front and back white space) to use `minimum_nonzero_volume`It does not generalize to all Violet or Android 13 devices.
- Reserved call flow unmuteed and volume taken under existing unique remote call/ready PCM attribution conditions `max(1, Lowest gear in system)`,Do not modify PCM gain, do not use ambient microphone instead of cellular audio.
- Save the original volume and mute bit first, read back the volume and unmute state at the same time after operation. Failed to roll back, hang up, restore the original state when disconnected, try to restore the service when destroyed.
- Watchdog validates non-zero minimum and unmute for this policy, and can’t fix unmute to mute. The original 3 budgets, 15 second cooldowns and call attribution checks are unchanged. No automatic restart or change of policy due to quiet snippets.
- Samsung retains the original system’s lowest-grade policy, other manufacturers retain the original behavior. The minimum non-zero may still have native sound.
- TXT will accumulate PCM16 peak `0` Marked as `all_zero`, `1` Marked as `near_zero`.Larger peaks are marked only as `observed`, does not claim iOS playback or two-way voice verified.

The version number was raised to 93, enabling the authorized Shizuku UserService to adopt a new implementation after the override upgrade, rather than reuse the resident services of build 92. Formal signature candidate APKs can retain data overwrites; different certificate debug packages cannot be mixed overwrites and do not uninstall clear data.

## Acceptance

JVM regression covers zero/non-zero system minimums, muted, repeat takeovers, volume and mute drift, OEM ignored writes, failed rollbacks, resume retry, Samsung and other vendor behavior unchanged, and Watchdog fixes with actual controller involvement. Build/analog boundary testing is not a substitute for acoustic acceptance.

Local is running `sh android-standalone/test.sh`,Exit code 0, contains API 29–35 SMS compatibility, legacy API check, 18-group call mute lifecycle, PCM integration, gateway lifecycle, and dial attribution tests. New regression first fails with 3 expected assertions under old behavior and passed after correction. Built with existing Android API deprecation and JDK toolchain prompts, no compile errors. Read-only review no Critical/Important issues; supplemented service destruction recovery instructions.

Standalone Candidate Pack (informal release), version that has built a formal certificate signature `0.9.8.1 (93)`, `debuggable=false`,signature verification is approved and consistent with the existing formal package certificate SHA-256. `android-standalone/build/candidate-0.9.8.1-93/iTamas-Android-Standalone-0.9.8.1-93-release.apk`In the file SHA-256:`6bee2e64150e77e0ce06c274a2efbb4af535f39dfc94efaa8e8c47d419aefedf`. Not installed, not committed push, not released Release, not deployed Relay.

Need problem device overwrite installation before actually calling: Confirm iPhone bidirectional voice, native minimum volume, hang-up recovery after answer; review VoWLAN and other modes in use, respectively. Exported new TXTs should appear `output_policy=minimum_nonzero_volume`, `minimum_volume>=1`, `muted=false`If it lasts `near_zero`/Soundless, continue to collect logs without volume read back success as problem solving evidence.

Android Official [the AudioManager interface](https://developer.android.com/reference/android/media/AudioManager)Distinguish call flow volume from silent operation;[Audio HAL Documentation](https://source.android.com/docs/core/audio/implement)Note that the vendor is responsible for the underlying implementation, but does not commit to all downlink acquisition and volume control.
