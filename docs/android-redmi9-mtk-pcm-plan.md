# Redmi 9 MediaT PCM Bridge: Installation Record and Fit

Follow-up progress:2026-11-03 It is already VoBLE Work tree to limit Redmi 9 experimental call port binding and 48k stereo Uplink format suitable, yet to be accepted by the new package [Implementation and Acceptance Instructions](android-redmi9-pcm-adaptation.md).Maintain the initial installation below / Read only the records of the inspection phase.

Dates:2026-11-03The working tree:VoBLE, Submit `1f35376`.User request to install the latest version Android Standalone, and verify MediaTek PCM Adapt, give scheme; this round does not modify call audio implementation, audio policyNo dialing, no recording of audio.

## Installation results

- Equipment:Redmi 9, Models M2004J19C / lancelot, Manufacturer Xiaomi, Platform and hardware All of them `mt6768`, arm64.
- System:Android 12 / API 31, MIUI `V13.0.5.0.SJCCNXM`, Security patch 2022-09-01.
- Original installation:Standalone `0.9.7.1 (81)`.
- Passed `adb install -r` Covered as **`0.9.8.21 (126)`**, Bag name `com.itamas.standalone`; Uninstalled, uncleared data,firstInstallTime It remains unchanged.
- Installation package from native both Release Assets,SHA-256 With [GitHub v0.9.8.21](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.21) Consistent:`2c7dff44a660c4a1433a84bc11c4b7f9f548a69083bb1753a61fc6e52401e537`.Installation on the device base.apk The summary also matches again.
- Old and new signatures SHA-256 Same:`cde660af4c3e053615a4967e5188ca29eee084e50958ead1fd5cc80837b0965b`.
- MainActivity Launch Back Status ok, Subsequent process is still on; check window AndroidRuntime No crash output. here only proves the installation/Start, not call acceptance.
- GitHub the latest Pointer still points to older v0.9.8.16; Check the release list and specify tag, Confirm that the latest non-draft, non-pre-release app releases are v0.9.8.21This round is not modified. Release the latest Marks.

## Conclusion

**There is no way to use MediaTek, but there is a common Android Telephony The bridge does not yet Redmi 9 Full fit and two-way acceptance evidence.** Current source code is not MediaTek Dedicated backend or according to port profile Select Sampling Rate/The logic of the channel.“MediaTek”The decision is not supported or supported by the port.

`PhoneAudioBridge.java` Current:

- Downside fixation `VOICE_DOWNLINK`（source 3）, 8 kHz / Mono / PCM16.
- Upside try Samsung first `semAddAudioTag(VOICE_TX)`; Enumerate when no method `TYPE_TELEPHONY` sink, and call `AudioTrack.setPreferredDevice()`.
- AudioTrack Same as fixed 8 kHz Mono,usage For VOICE_COMMUNICATION.
- Already have `getRoutedDevice()` On the upside observations and `voice_tx_route_unverified` Logs, but only verifies after starting write. Continues downgrade run when route is not verified to be compatible with some Samsung hidden routes; this cannot be represented equivalently by all vendors“Two-way normal”.
- No downside practical routed device equal full evidence, and no HAL profile Decoupled from the bridge protocol format.

Source Code Location:[PhoneAudioBridge.java](../android/phone-audio-bridge/src/com/airsim/bridge/PhoneAudioBridge.java); Call Mute Strategy See [LocalOutputMuteController.java](../android/phone-control-app/src/com/itamas/LocalOutputMuteController.java).Current policy uniform keeps call flow minimum non-zero and no mute, Avoid contiguous downtake; this round does not change this strategy.

## Read only real machine evidence

Read `/vendor/etc/audio_policy_configuration.xml`the`dumpsys media.audio_policy`, Take another temp. shell Java program runs the same as bridge `AudioManager.getDevicesStatic()` Query. Program was not created AudioRecord/AudioTrack, No microphone, playback, or acquisition; stop and remove device-side temps when finished JAR.

| Directions | Query Results | Native profile |
| --- | --- | --- |
| The upside | TYPE_TELEPHONY sink, Runtime id 10 | 48000 / 44100 Hz, 2 Soundtrack; contains PCM16 |
| The downside | TYPE_TELEPHONY source, Runtime id 16 | 8000 / 16000 / 32000 / 48000 / 44100 Hz, 1 / 2 The vocal channel,PCM16 |

Ports ID It will change,**Can't write dead 10/16**.Static configuration is consistent with runtime enum result;`Telephony Tx` It may be by `incall_music_uplink` input, the latter band `AUDIO_OUTPUT_FLAG_INCALL_MUSIC`; `Voice Call In` Route to `voice tx` Enter.

Therefore,“Can't find Telephony Tx”Not the current problem of read-only detection.**8 kHz Mono vs Uplink Native 44.1/48 kHz Dual channel differences are priority items, not proven causes of failure**: System may resample/Rebuilding Track, The actual output must be checked in real calls,flags And to the end hearing.

Shizuku Installed 13.6.0, Service to root UID Run, after upgrade App The log has `shizuku_binder_received uid=0 version=13`.binder Up to not equal UserService/PCM Audio initialization has been authorized and completed. native is MIUI 13, Can't apply directly HyperOS 3 the Shizuku 13.6.0 Return to conclusions and no unauthorised demotion Shizuku.

## Path to Fit: Evidence, Then Select Backend by Ability

### Stages 0: Create a call baseline with an installed version

Manually Initiated by User/Take test calls. First test local VoWLAN, Exclusions Relay With VPN Jitter; only metadata is recorded during calls, not saved PCM.

Gather evidence of the following:

1. Shizuku Authorization,UserService Survival and PCM startup The specific phase/Error code.
2. Currently Only Certified call ID, Telecom Status; No active Do not use media initialization as a connection.
3. AudioRecord/AudioTrack Request Format vs. Actual Format, Up and Down routed devicetheaudio policy In actual outputthe`INCALL_MUSIC` Flags, read and write errors and frame counts.
4. A→B With B→A Manually confirmed audible separately; properly routed and non-zero frames are also not sufficient to prove audible to the opposite end alone.
5. Pre-diagnosis if existing version is normal/Compatibility records without forcibly introducing MediaTek-specific data pathways.

### Stages 1: Increased Ability Probe with Honest Ready Status

Suggested Increase in Audio Bridge Levels `AudioRouteCapabilities` / `TelephonyPCMProfile`（New design name, not yet implemented).profiletheAudioRecord source permission and format;SoC/Manufacturer only auxiliary matching, not disassembly APK.

Keep Samsung `SAMSUNG_TAG` Path is unchanged from existing interface; non-Samsung path distinguishes“Port Discovery”“Initialization is successful”“Routing Verification”“Two-way manual acceptance”, Can't show uniformly ready. When idle `bridge_listening` / `pcm_initialized=false` It is normal and does not restart.

### Stages 2: Add if necessary MTK Telephony Format Fit

If the phase 0 substantiate fixed format or routing failure, in generic Telephony Increased Capability Drive within the Back End profile: 

- Bridge Network Protocol Continues 8 kHz / mono / PCM16 / 20 ms, Each frame 320 Byte, keep VoWLANtheVoBLE Compatible with the cloud.
- Redmi 9 Upside candidate preferred 48 kHz / stereo / PCM16, Explicit selection detected by Telephony Tx; If HAL Allow only 44.1 kHz, Resampling with tested continuous fractions or explicitly not supported without simple integer sampling.
- Mono uplinks are continuously resampled and copied to left and right channels; processor retains cross-package status, controls buffer caps, and can not mask cartons by expanding queues. Hardware quantification does not represent source voice quality improvement.
- Downlink prioritizes the use of which it has stated to support 8 kHz mono VOICE_DOWNLINK. If it works only at higher sample rate, add low pass anti-mixing drop sampling;VOICE_CALL Will mix up and down rows, can't act unconditionally as“Fix”Back to avoid echoing.
- Use VOICE_COMMUNICATION + Be clear Telephony Tx Choose and let AudioPolicy Select incall music path; not guessing MTK Private audio parameter, No direct modification mixer/SELinux/vendor XML.
- No automatic acquisition or injection due to detection; session creation, replacement, cancellation and existing authentication call ID Life cycle binding without affecting early media/The timing rule.

### Stages 3: Routing security and resource end

MTK path if the actual route is Speaker/Earpiece, It should immediately stop its upside Track No remote voice playback to the phone; Samsung hides routing to keep the original compatible branch, cannot change the existing policy globally. null When giving bounded validation window and showing“To be verified”, Do not declare verified; known error routes close immediately.

Supplements downlink routed-device Observations; call final, authentication revocation, cut mode, network disconnection, and exception all release recording endpoints and restore original volume.Shizuku By shell/root Run differentials credited to diagnosis, can't rely on off SELinuxAny right or private HAL Parameters as the default scheme.

### Stages 4: Only after the frame path is empirically denied

If permissions, routes, and formats match but are still not up, ROM the MTK HAL Achieve/Public vendor data to assess lack of incall-music Inject ability. root permissions and `/dev/snd` Can't get around the call directly DSP; Direct ALSAVendor services or system patches are another stage and need to be designed and accepted separately.

## Test and Acceptance Matrix

- JVM: Port selection andprofile Matching and no port/Permission Denial/Unknown format, no regression in Samsung path; chunk continuity, frequency of resampling/Amplitude, mono replication, underload mute, backlog lost old frames, errors and cancellations do not leak endpoints.
- Real machine: user call out and call each test; iPhonetheiPhone Hearing to the end; native machine not accidentally put out; mute, speaker/Headphones, hang-up recovery, no auto redial after rejection.
- Pathways:VoWLAN Retest after baseline pass VoBLE And in the cloud PCMDo not accept it yet. iTamas Cloud WebRTC Join the same round of barricades.
- Life cycle: lock screen, return to front desk,Shizuku Restart,Wi-Fi Switching and Continuous 30 Minutes; text messages/Default phone role does not return.

Completion of the judgment is current ROM Repeatable two-way speech with correct ending, not log only appears `AIRSIMREADY`the`route_verified` or process survive. This round is only formal APK Lossless upgrade and read-only device check; audio scheme is not implemented, real call pending manual acceptance by user.

## Official basis

- [Android AudioRouting](https://developer.android.com/reference/android/media/AudioRouting): preferred device No guarantee is the actual equipment,routed device Need to be played/Query during recording.
- [Android VOICE_DOWNLINK](https://developer.android.com/reference/android/media/MediaRecorder.AudioSource#VOICE_DOWNLINK): Call Downlink Acquisition Dependency Privileges CAPTURE_AUDIO_OUTPUT, Common app permissions are not sufficient conditions.
- [AOSP Android 12 AudioPolicyManager](https://android.googlesource.com/platform/frameworks/av/+/refs/tags/android-12.0.0_r1/services/audiopolicy/managerdefault/AudioPolicyManager.cpp): Explicit Telephony TxLinear PCMAccess to call audio and corresponding usage/stream Choose when you are satisfied IN-CALL MUSIC; The full consistency of the millet still needs to be tested.
