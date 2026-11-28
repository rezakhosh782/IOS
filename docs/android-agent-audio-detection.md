# Android Agent Audio Auto Detection

Status:2026-11-03, VoBLE Unpublished changes in the working tree. For sharing Android Bridge The interface of Standalone / AVF Bridge; Detect object is a privilege for Android PCM The audio bridge that is not Linux Agent The state of online.

## User Entry

Add the button above the home page.Agent Automatic detection. Read the bridge status every second after opening the home page, or click 'Redetect'.PCM Audio Bridge status changed to 'Process Run' to avoid process survival as two-way call available.

| Test results | Page Feedback and Handling |
| --- | --- |
| Privileged queries are explicitly missing the ones supported by existing bridge Telephony Tx / Samsung VOICE_TX Interface | “Current device is not compatible iTamas · Need to fit”, Pointed out call uplink injection backend missing; pairing and SMS not disabled as a result |
| Permissions not ready, user service not available, port query failed | Prompts authorization, service or query, and cannot determine processor incompatibility |
| Downside Acquisition / Uplink playback initialization or read-write failure | List acquisition sources, permissions,AudioRecordtheAudioTrackUplink route or sample format direction |
| Audio port format with bridge of 8 kHz Mono PCM16 Different | Tips for Sampling Rate / Sound conversion to be verified; system may automatically convert, not directly determine incompatibility |
| Uplink actual routing falls to other devices on call | Tips for uplink routing exception; Samsung hides route retention“To be verified”, No end of call accordingly |
| Both ways PCM Stop Advancing or Stat Expiration | Tips for up and down and network / Audio thread chopping directions, not directly attributed to chip |
| Idle, not yet connected, only one way early media, mute | To be verified, no fake calls, no automatic dialing or picking |
| Observed up and down data advance, non-zero amplitude and call sending routing | Show“Two-way has been observed PCM Link”, Both parties still need to listen to |

Here only describe the current system with the existing PCM compatibility of the bridge without pressing“MediaT / Qualcomm / Orion”One size fits all.Redmi 9 Evidence and recommendations see [Redmi 9 MTK PCM Programs](android-redmi9-mtk-pcm-plan.md).

## Realization and Boundaries

- Helper Read-only enumeration audio ports and interfaces at startup `audio_capabilities` whitelist events. Enumeration failure is marked as unknown, Not as missing hardware; will not create AudioRecord / AudioTrack Or change the route.
- Continue when existing certified media sessions are up and running `client_ready`the`pcm_stats`,start errors and actual routing events. Route changes undo old verified status. Detection does not change PCM Protocol, authorization, session gating, or call routing policies.
- Statistics retains bytes, amplitudes, error categories, and fixed ability labels, and does not store audio, phone numbers,token Or arbitrary raw error content. data is only for local display; feedback will not be actively uploaded.
- The main page uses the most 5 The latest state of seconds, and binds privileged service connection algebras; do not reuse the previous connection when disconnecting, connection switching, or state reading fails“Normal”Conclusion.
- Judgment Stalls, Demands Telecom connected, and the media session is established at least 10 seconds. Statistics over 4 Seconds not updated prompt expired; still statistics but a certain direction 8 This direction is abnormal when second byte advance. Mute frames advance byte, not equivalent to broken flow.
- Non-zero spikes are only non-silent data observed in the session, not speech comprehensibleness, actual peer-to-peer, or end-to-end quality proof. Network packet loss, route jitter, and system mute still need to be verified.
- Re-detect re-reads service status without restarting the bridge or interrupting the call. When booting port ability enumeration fails, fix authorization and reconnect permission service again.
- Old helper The detection information is incomplete without a new field and cannot be considered suitable. APK versionCode, Let Existing Press Install build Number management of Shizuku User Services Update; Current Development Build Unmodified Release Number.

## Validation and Real Machine Checklist

Distinguishing between missing and query failure of automation coverage, format mismatch, permission failure, audio initialization failure, idle / Not connected / Mute, two-way data advancement, up and down line stagnation, stat expiration, routing changes and recovery, connection switching, old session evidence cleanup, and privacy whitelisting.

Execute `sh android-standalone/test.sh`: Includes core test, audio bridge unit and startup failure test,Standalone APK Compile and direct PCM Return to cloud queues. No real calls, no text messages, no recordings.

2026-11-03 Actual result: The above full script passed, new test test 39 Assertion, Audio Bridge Unit Test 71 The item assertion is adopted;`git diff --check` By.Development test packages generated from `android-standalone/build/android/iTamas-Android-Standalone-debug.apk`, Not officially signed release. Compile reserved deprecated API Warning.

Real machine pending acceptance (manual test by user):

1. Only prompt permissions when not authorized / Service to be checked, not reported hardware incompatibility.
2. After authorization the front page shows ability results, idle stays two-way pending verification.
3. Redmi 9 / Samsung is paired together to dial, receive, both sides take turns talking, check the line up and down and route; format prompts can not substitute for actual listening.
4. Calls disconnected iPhone Media connection, confirm prompt break or stat expiration; new session after recovery does not inherit old normal or old abnormalities.
5. Users mute, wait to be on, early media, hang up to return to idle, do not falsely indicate hardware incompatibility.
6. Restart access service, from Root Switch Shizuku Or replace the connection to confirm that the old assay results have failed.

This feature is diagnostic with fit tips and does not contain new MediaTek Audio backend implementation. Packages containing this feature are not currently installed to Redmi 9, Neither did two-way calls.
