# Split repair for three audio logs: Candidate 0.9.8.1(94)

> See also:[Shizuku 13.6.0 PCM Launch Regression on HyperOS 3](shizuku-13.6.0-pcm-regression.md).This is a Shizuku upstream issue, not an audio bridge defect with iTamas 0.9.8.9.

This is an unreleased Android Standalone/AVF Bridge candidate that does not automatically install, submit push, or deploy Relay. Keep build 93’s compatible fixes and complement PCM boot failure handling. The 0.9.8(92) audiogram initialization order fix already available for iOS will not be repeated this round.

## Two categories of issues that must be distinguished

Two readable original attachments from the same channel Zhenqing/TYH123U Android 13 VoWLAN Phone: PCM has bytes after muted, but the peak is always 1, the cumulative peak after unmuteing is significantly increased. See[Lowest Non-Zero Volume Candidate Strategy and Acoustic Validation Limits](zhenqing-android13-call-audio.md). 94 Keep the policy, not generalize to all vendors.

Another text supplemented by the user is actually from HUAWEI BLA-L29, Android 10, App 0.9.8 (92). VoBLE boot media failed and then VoWLAN duplicated `Connection reset`,transceiver byte is always 0; did not successfully enter remote PCM takeover, can not be attributed to this software mute. Default telephone role query command was rejected by the system, but subsequent `dialer_role=true` Telecom calls are active, so it is not direct evidence that there is no audio in this log.

`pcm=running` Only the privileged bridge process survives/listening, does not mean recording, cellular uplink and PCM READY success. The original TXT is not sufficient to confirm whether Huawei’s system refuses acquisition permissions, lacks Telephony Tx device, rejects routing or endpoint initialization failure.

## Confirmed Code Defects and Fixes

1. The original capture end was created first, but the scope of resource protection starts after the playback end was created successfully. Failing to play property/route probe/AudioTrack build leaks the created AudioRecord and repeated retrying may run out of resources. Now each endpoint is managed by a separate lease immediately after creation; subsequent failures release existing endpoints, stop throws errors still perform release, cleanup errors are retained as suppressed evidence, not overwrite original startup exceptions.
2. the original TXT keeps only the last event, following closely `session_error` the `client_closed` Overwrite errors. Now keep recent failed events, stages, stable error codes, exception categories and bounded failure counts; retry and Endpoint Created do not clear failures, only actual audio `client_ready` or bridge process re-initialized to clear. New `audio_initializing` Will clean up old call audio stats but keep pending failures.
3. The startup process distinguishes buffer query, acquisition creation, playback properties, cellular uplink routing, playback creation, routing binding, endpoint check, handshake, acquisition start, playback start and send READY. Device query denial/interface not available is no longer considered an ”empty device list”, retaining the original exception type at a finite level. `handshake_write_failed`TXT does not collect any OEM exception body, address, number or PCM; outputs whitelist labels and exception categories. Original error objects remain in memory cause/suppressed chain and are not exported as unredacted text.

The following fields pass through Shizuku state snapshots reserved to the exported TXT:

```text
pcm_failure=session_error
pcm_error_phase=create_capture
pcm_error_code=permission_denied
pcm_error_class=SecurityException
pcm_failure_count=1
```

This is just a format example, not an extrapolation of Huawei’s actual anomaly.`telephony_tx_unavailable`/`telephony_tx_rejected` means missing/denied cellular uplink routes;`capture_*`/`playback_*` Indicates that corresponding endpoint creation, initialization or startup failure.

No cloud requests or retry loops were added; Audio READY still had to wait for the actual endpoint to start, and couldn’t take TCP connections as two-way calls. Version 94 was upgraded to ensure that Shizuku helper was implemented in this round.

## Return to Real Machine Boundaries

The new failure test observed two expected assertion failures under the old implementation: the actual production start path leaking the acquisition resource and the shutdown event missing the original failure. Subsequently, in the failure injection, the permission query was mislabeled as an empty route, and READY write failure was mislabeled as an acquisition failure, both of which were patched after testing. `PhoneAudioBridge.streamCallAudio`,All four attribute/route initialization failures check for acquisition release; then the valid HELLO, capture and playback successfully start, inject READY output failed, check for two endpoint releases, misclassification, and unpublished client_ready. Other use cases cover cleanup exceptions without masking the original exception, release order, repeat release protection, fail-retry retention, real READY post-clearance, privacy field filtering, and finally Watchdog TXT field passing.

Build and JVM regression do not prove that the problem Huawei device already has two-way sound. Keep data overwrite official signature candidate package, make a call on the problem device, and export audio Watchdog TXT. If it still fails, the new field should generalize `Connection reset` Convergence to specific permissions/routing/initialization phase. Unable to commit to open cellular audio capability with existing logs.

Final verification:`sh android-standalone/test.sh` Completely rerun after the last READY stage correction, exit code 0. Contains 64 PCM bridge checks, four attribute/route failures and READY write failure injections, 18 groups of call audio lifecycle, API 29–35 compatibility, mute policy and recovery, VoBLE gateway lifecycle, and vest dial test. First full volume was stopped by a new permission query misclassification regression, corrected and reruned; subsequent review noted READY stage misclassification failed first, fixed and incorporated into final full volume.

Standalone candidate packs that have built formal certificate signatures (not officially released):`android-standalone/build/candidate-0.9.8.1-94/iTamas-Android-Standalone-0.9.8.1-94-release.apk`the Manifest for `0.9.8.1 (94)`Minimum API 29 and Target API 35.`debuggable=false`;APK v3 signature check, certificate is consistent with existing official package, can override the same certificate installation and retain data. File SHA-256:`9bb6a7f5af2a7aaeec31c0609a25ced181e9a6659f40ded361e393911ac80f89`No installation, no push commit, no release, no Relay deployment; existing iOS background state repair work is not repeated in this round.
