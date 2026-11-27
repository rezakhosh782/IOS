# SMS Delete with Audio Watchdog (candidate build 84)

Local candidate version, TestFlight not installed, published or uploaded. Inherited build 83’s manual address pairing, no need to update Relay or Linux Agent.

## iOS Text Message Removal

- Delete the entire session by left-slip; select ”Select Session” in the upper left-hand corner, then delete the selected from the menu.
- Long press bubbles to remove single bar. Confirm before deleting.
- Delete iTamas records that only work on this iPhone, do not delete Android SMS messages, and do not call the module’s clear-module interface.
- Newly received SMS after confirmation window opens does not belong to the Selected Delete Collection.
- `messages.json` Atomic saves SMS and SHA-256 delete tags, compatible with older arrays. Delete tags do not retain numbers/texts. Background push, old sync packets, restarts, and deletions during receipts require reapplying tags.
- Delete there is `delivery_id` When the old agent has no ID, it can only recognize the hash of the number/body/second time/direction. It cannot distinguish the exact same old format from the same old format; the disk/memory merges with the same second precision to avoid duplication, and the background old snapshot cannot be erased.
- Write failure keeps the original UI record and prompts; file corruption does not overwrite existing files or delete tags. Do not overwrite native data with older apps that don’t know the new package format.

## Android Watchdog

Re-use the current InCallService and Authorized Shizuku without adding a standalone foreground service. Check every 2 seconds, detection is not executed in UI or PCM transceiver threads. Fixes are allowed only if the current unique native call ID matches the confirmed remote control identity, ready PCM owner; PCM handshake itself cannot fetch arbitrary calls.

The identity source is DirectCallOwnership lease for VoWLAN, confirmed Android call ID for VoBLE, and androidID for Standalone cloud session. If the old AVF cloud does not have an acknowledgment media identity through APK, no attribution will be assumed and auto-repair will not be enabled.

Probes the silent flag, volume index, audio mode, speaker flag and shell PCM process survival of the voice-call stream while recording the transmission type. It is not microphone listening and does not prove that the physical speaker/speaker is really silent, the log is always marked `acoustic_check=unavailable`. 

Unmuteed and PCM running are found twice in a row to trigger the controlled step:

1.Reapply the original, verifiable and retain the mute control of the initial snapshot.
2. Request  InCallService Reevaluate the remote audio strategy and apply mute again.
3. Apply policy again; request rebind original when privileged connection is unavailable  Shizuku Service, replay current intent.

Each step has a back-up detection; failure is unknown/unresolved, not success. Up to three actions per session generation, intervals of at least 15 seconds, succeeding once without resetting the total budget. Try only budgeted rebinding when detecting exceptions, and do not blindly change volume. Ending, switching owners, or another call immediately invalidates older generations.

No external shell script, no restart system audio service or PCM, no strong cut this call link, no automatic hang-up. The vendor AudioManager operation is executed via a single in-flight bounded worker, no timeout can cancel the operation that has entered the system; no queue pile up when busy, keep snapshots, and retry to resume after system recovery.

## TXT Export

Android ”Debug Diagnostics → Save Audio Watchdog TXT” opens the system save window to generate real UTF-8 `.txt` File. Contains App/Android/Model, Time, Anonymous Generation, Sampling, Fixing Steps, Time-consuming, exception type and review results.

Watchdog’s redaction `VERBOSE` Snapshot auto native record, no need to open normal Debug first. Multiplex two rotation logs of about 512 KiB each; long test will eliminate the oldest part. Normal Debug still controls other detailed logs. Files are not automatically uploaded; log can be emptied before export. Call PCM, SMS body, real number, Push token, pairing, or Relay key must not be logged.

## Acceptance boundaries

Automatic test coverage of old data migration, single bar/batch deletion, anti-reflow, different delivery ID isolation, storage failure, normal call skip, precise media owner, old lease cleanup, silent drift review, cooling/budget, PCM and unknown status, generation failure and vendor interface cardton recovery.

Local iOS 128 regression, Android Standalone full test (including 47 PCM bridge checks), real TCP PCM integration, and real thread cardton/recovery tests passed. Candidate installation packages are in `iOS/build/candidate84/`;IPA is not signed, needs to be re-signed, is not a direct installable TestFlight package. No real installation, Git commit/push, Release or TestFlight release is performed.
