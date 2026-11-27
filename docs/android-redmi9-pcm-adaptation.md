# Redmi 9 Calls PCM Experimental fit

2026-11-03, VoBLE Work tree.User feedback: call sound only stays in Redmi 9, iPhone No audio transmission was received.

## Evidence and Limitations

- Still official version. 0.9.8.21 / 126, Audio diagnostics for this work tree are not included yet with Root Life cycle repair.
- This round still has two logs. Root supervisor Alternate kill and restart PCM child processes, and therefore cannot be asserted from the current log“Stable media session VOICE_DOWNLINK Must be all zero”Or“iPhone There must be a problem with playback”.[Root Life cycle problem](android-root-pcm-lifecycle.md) A new baseline must be established after repair.
- Redmi 9 / lancelot / mt6768 / MIUI 13 Enumerated ports support call downlink 8 kHz mono PCM16, Upside support 44.1 / 48 kHz stereo PCM16.[Original Read Only Check Record](android-redmi9-mtk-pcm-plan.md).Port presence, creation success is not equal to actual audible.

## This realization

Match only Xiaomi / Redmithelancelotthemt6768 The combination of the three, as an experimental fit, is not extended to all MediaTek models.

1. Continue to use `VOICE_DOWNLINK` / 8 kHz mono PCM16, Downline explicit binding enumeration to the `TYPE_TELEPHONY` source.No match port, format or system refuse to bind when clean resources and report phase, do not return phone microphone or `VOICE_CALL` Remix.
2. uplink preferred to adopt port clearly stated 48 kHz stereo PCM16of the network 8 kHz mono PCM16 Stated by 6 Linear interpolation, left and right channel replication AudioTrack. Cross-packages keep a history of input samples, no extra packet queues; this is only format fit, not improve the original narrowband sound quality. 44.1 kHz Fail explicitly when format is not implemented.
3. iPhone / VoWLAN / VoBLE / Relay The line format remains the same:8 kHzthemonothePCM16, Each 20 ms For 320 bytes. Statistics still count network bytes, not extended HAL Byte miscounts as link throughput.
4. Redmi 9 Observe per second in session AudioRecord The actual route is muted with the system acquisition. The audio session is stopped when the input falls to the non-talking device; the uplink also stops writing to known error routes.null / No permission read diagnostics remain unknown and do not impersonate route verification.
5. Home PageAgent Automatic detection shows downlink routing abnormalities, system mute, and unconfirmed routes; the peak of silent audio is zero, and cannot be automatically replaced.
6. Samsung and other unmatched devices retain the original acquisition, routing and buffering policies. Certified handshake, call status, timing are unchanged from earlier media semantics; no automatic dialing, answering or recording for tests.

Log Added `audio_profile`the`capture_route_observed`. Only output fixed ability labels, formats, routing categories and mute states, no audio saved or written numbers in diagnostics / Pair the key.

## Verify

- Pure JVM: Model range, port format selection, unsupportable encoding / 44.1k profile Deny, conversion output length, arbitrary subcontract continuity, stereo equivalence, plus or minus full, mute, incomplete sample, and output capacity boundaries.
- Use Android Boundary Test Pile Performs Real `streamCallAudio` Initialization Path: Verify Redmi 9 The downside source Still for 3 / 8kBinding call input,AudioTrack Request 48k stereo; READY Write failure and Rx Missing / Release all recording resources when refused.
- Core state test validation system acquisition mute, downlink error routing and Redmi 9 Unconfirmed routing will not show two-way normal.
- Full order:`sh android-standalone/test.sh`.These tests only deal with synthesis PCM, Not equal to real machine sound acceptance.

Actual Results: Complete Standalone Regression Passed; Final Core Test Re-Passed, Detection Strategy 43 Item Assertion Through; Bridge Unit 71 Assertion of the term,Redmi profile / Synth PCM Conversion 15 The assertion and the real initialization path test passed.“8k mono Output buffer queries are not supported, but 48k stereo Available”Avoid failure before selecting the native format.

Final Development Package:`android-standalone/build/redmi9/iTamas-Standalone-Redmi9-127-debug.apk`, Bag name `com.itamas.standalone`, Version `0.9.8.21-redmi9-debug (127)`, SHA-256 `f911e2c700c893e3969283bbf6214d10d814c31eac403fbb8e532e2513d27bab`Use of temporary manifest Incremental testing build, Repository official release version unchanged; checked final compiled bytecode contains native format query correction.

## Debug Installation and real acceptance

Mobile phone existing formal package with native Debug Certificates are different and cannot `install -r` Overwrite. Requires original signature, or explicit permission from the user to uninstall the original app (cleared) iTamas Pairing / Set up / Local Cache) after installation Debug; Cannot silently uninstall, falsify same certificates or claim to retain data.

After installation, the user authorizes selected Root / Shizuku channel, observe first PCM process at least 60 Seconds stable and no alternate restarts, local VoWLAN Pair with Manual Calls:

1. Each other speaks → iPhone Whether it is heard; record the downline bytes, peaks, actual routes, system mute state of the corresponding session.
2. iPhone Speak → whether the other party hears; confirm upside actual Telephony Tx, You can't just look at non-zero bytes.
3. If the data is non-zero and the input route is correct,iPhone Still mute and align again iPhone the PCM Receive / Audio session log; if the system is muted or full zero, continue to locate ROM Capture strategy, not by increasing volume, off SELinux Or modify the unknown mixer Parameter guess fix.
4. Call out, answer, mute, hang up, and dial again for acceptance. Disable from masking the drop with the expanded cache.

No new wrapper bi-directional audible evidence containing this change yet, status is“Experimental path to install acceptance”.

User then explicitly allowed to uninstall the official version, install Debug and re-paired.After uninstalling successfully, the first two installs were MIUI Back `INSTALL_FAILED_USER_RESTRICTED`; The user confirms to continue,2026-11-04 00:01 Passed `adb install --no-incremental` Installed successfully. Check the device version `0.9.8.21-redmi9-debug (127)`, Launch Status ok, MainActivity and Agent / VoWLAN / VoBLE Front desk service is running.

First start still needs to be reauthorized: observed `root_bridge_unavailable IOException`, The User Grants Shizuku Permissions. Check window is old Root supervisor Residue, the front page for“Waiting for Audio Bridge Detection”, No new version of privileged service takeover has been confirmed or PCM Stable. The next step is in Root Manager allows new iTamas, Click on the settings“Root Authorization / Retry”, Observe the old supervisor Migration exits, then re-pairs, manually call acceptance by the user. No dialing, answering or recording for the user.

## Android Official basis

- [AudioRecord](https://developer.android.com/reference/android/media/AudioRecord): preferred device is a route request, the actual route needs to be read during recording;`getActiveRecordingConfiguration()` Current acquisition configuration is provided.
- [Sharing audio input](https://developer.android.com/media/platform/sharing-audio-input): the system may mute the acquisition client; by `isClientSilenced()` Distinguish system mute from ordinary silent input.


## 2026-11-04 Subsequent installation status

Root In the Debug 127 Successfully started after authorization PCM, and clear the old supervisor; Subsequent switching only Shizuku When Root Normal stop.Shizuku The processing of user service startup timeouts is detailed [Permission Channel Lifecycle Record](android-root-pcm-lifecycle.md).

Debug 128 Overwritten installation and successful startup, reserved 127 Data.The installation package is `android-standalone/build/redmi9-128/iTamas-Standalone-Redmi9-128-debug.apk`, SHA-256 `81b96be2800737af826604ff4c1920a8a73ca1d4916c97481371ccfaf7830780`. Added access channel status refresh and binding timeout;Shizuku The underlying service start-up and actual two-way audible still have not passed acceptance.“To be installed”Records are substituted by this section, and installation completion cannot be taken as audio compatibility acceptance completion.


## 2026-11-04 Shizuku Initiate root cause and Debug 129

This machine Shizuku `13.6.0.r1086.2650830c` User Service Launcher in Construct iTamas Crash before service:

```text
ShizukuServiceStarter: unable to start service ...ShizukuBridgeUserService
Caused by: java.lang.NullPointerException:
  Attempt to invoke virtual method 'boolean java.lang.String.equals(java.lang.Object)' on a null object reference
  at android.app.LoadedApk.makeApplication(LoadedApk.java:1395)
```

On the same phone, the same iTamas APK Limited time start probe verification:13.6.0 the exception; official 13.5.4 Can perform to service `created uid=0`.Probes use of unregistered diagnostics token, No real session connected, no audio endpoint started, no dialing. [Shizuku #1198](https://github.com/RikkaApps/Shizuku/issues/1198) The upstream loading problem is consistent; not PCM Initialization failed, and this launcher exception cannot be fixed with sample rate.

After explicit authorization by the user, the official `13.5.4.r1049.0e53409` By `adb install -r -d --no-incremental` Downgraded successfully without uninstalling.Official APK From the [v13.5.4 Release](https://github.com/RikkaApps/Shizuku/releases/tag/v13.5.4), Signing SHA-256 Consistent with the original installation:`268b5590e868fb08bae7e0ac413564cd1ff88f5ccff74af9dbd0dc918e30db30`Restart Shizuku After the actual client binding is successful and launched PCM.iTamas Keep Only Shizuku, No switching to Root The channel (Shizuku By itself UID 0 Runs).

And then later Debug **129** Overwrite installation successfully, version `0.9.8.21-redmi9-debug`, Retain application data.Installation package `android-standalone/build/redmi9-129/iTamas-Standalone-Redmi9-129-debug.apk`, SHA-256 `9761756cc0459f3bf1f6c74aebed825ab3dc21213a20dd61ba4ac84581201896`.

- Home can be reported separately“Shizuku User service is not started · Not yet in audio detection”detected by MTK + 13.6.0 Not use version matching or timeout as proof of incompatibility of audio hardware.
- Use real time after real service connection PCM Detect reports, no longer showing old startup failures.
- Reserve the foregoing Redmi 9 the Telephony Rx Binding,48 kHz Dual Tx Format conversion, error routing termination and frame/Route diagnostics.
- The real machine has been observed `shizuku_user_service_connected`the`bridge_listening`the`capability_query=ok`the`tx_route=telephony`the`rx_route=present`the`tx_format=conversion`Idle `pcm_initialized=false` Normal; does not actively open recording for test process status.

Complete `sh android-standalone/test.sh` By means of detection strategy 51 Term of Binding 12 the itemRedmi Format/Conversion 15 Assertion and Bridge Initialization/Release the regression through.`git diff --check` By. Not posted ReleaseNot submitted or pushed.

**Subsequent User Acceptance:** The user is Debug 129 + Official Shizuku 13.5.4 Complete manual call and feedback“It's all got a voice.”, Confirm native iPhone bi-directional audible with cellular. this result does not extend to all MTK ROM; Calls, rejections, hang-up recovery, and continuous redials still need to be verified separately.

Then increase the connection front carrier downlink according to user demand and cover the installation Debug 130.Terms, only downside constraints, hang up prompts after connected, and pending acceptance list [Redmi 9 Early Media](android-redmi9-early-media.md)Can not put 129 Two-way call results as 130 The evidence that the operator announcement has passed.
