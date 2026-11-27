# PR #33: Consolidation in three batches by demand

Baseline:develop 4a6cc37; Source:PR #33 a19a2ea（Front #30 It is incorporated).

## First batch: Caller notification

- Retention number with SIM Information;Android call-owner Incremental fields are compatible to older clients.
- Only clear incoming + ended + missed No notice was given; observed active Priority, late active No return to finality.
- Worker De-heavy isolation devicetheagenttheUUIDthegeneration; iOS Cleanup notices don't put missing agent As a cross-device wildcard.
- Local History Finds Newly Unpicked After Waiting 2 Second, query has been sent to the bottom, not swallow old due to cloud switch on Agent The reminder.
- Late APNs the Notification Service Extension Clean local reminders for same calls; keep SMS end-to-end decryption.
- Unreceived reminders do not ring. History imports do not fill old reminders.

Limitations:APNs Dropshipping is asynchronous with system extension execution; cannot commit to two notifications pending on all systems/Timeout scenes never overlap briefly.Old Agent Missing agent_id When conservative not cross device cleanup. Android call_id For non-reuse UUID; History of no generations to clear devices only + Native call ID Associated.

## Batch 2: Early Media Experience

- Set up → Calls and SMS Increase“Voice before operator switch-on”, It is on by default, not changeable during calls.
- VoWLAN/VoBLE/Cloud snapshot preferences when call identity is established. Use local wait tone after shutdown, no two-way media is opened.
- Existing EARLY_MEDIA The lease,AIRSIMRX01 Internal handshake, cloud U30Air early_media Compatibility remains the same.
- VoWLAN Increase in consultation/Not supported/No prompts available to change calls, connect or clean up at the end;BLE/Reuse existing capability feedback in the cloud.
- Stop waiting until the first downlink audio arrives. active Or start the time trial.


## Third Batch: Android Isolation

- Absorption PR the“Avoid short bursts during hang-up”And route changes after reaffirming output policy needs.
- Native Telecom It's confirmed DISCONNECTING/DISCONNECTED, and previously only this authentication remote call holds output policy, 2 seconds;onCallRemoved/Service Destruction is released immediately.
- Ordinary PCM/VPN A disconnect is not considered hung up, immediately restore Android takeover; another native call appears to cancel continuation; repeat finality does not extend timeout.
- Route Change only reaffirms established strategies, walk share Root/Shizuku coordinator.Reserve preserve_volume / minimum_nonzero_volume and manual volume without changing PCM gain Or a global microphone.
- Absorbs unverified global microphone mute Force physical output with all devices index=0. There is no hardware evidence that they are independent of call acquisition; UI It will explain the trade-off between the volume and the native leakage.

Boundaries: if the remote side closes the media first and hangs up the command and Telecom The final state has not arrived, and that window still presses“Link lost”Restores native sound. No network disconnects can be muted continuously, and it can not be claimed that all models are completely silent. It can then be optimized based on hangup intent and model capability evidence.


## Unfit

Only VoWLAN Restrictions, second set of early media leases/Internal handshake, author build number, old setup page, not overwrite existing multimode, pure local mode,E2E SMS with volume retention strategy.

## Agreement and synergy go live

Interface and authentication unchanged.`/v2/events/call` Increases `slot_index`; `/v1/events/call-owner` Optional increase `agent_id`the`direction`the`number`the`slot_index`the`timestamp`the`missed`, The original call_id/call_uuid/generation/owner/phase Hold.

- `missed=true` must be from device end-of-terminal and cannot be by Relay According to the“No. active Request”Speculation; new Android Standalone Forward native event facts.
- Worker Right. iOS Forwarding `notification_status`（answered/ended/missed）and source device identity.SMS payload/Encryption/The certification remains as it is.
- U30Air No need to upgrade for compatible interfaces; SIM Information, the device thread should fill the above optional fields.iOS Local bottoms can be synchronized to unambiguous history with sources.
- Worker Note that the storage downgrade capability is not distributed across requests;/Cannot commit when concurrent retry APNs exactly once. device facts with iOS/Extend common protection.
- Recommend subsequent first deployment compatible Worker, Reinstall client; no production deployment, equipment installation,Release/TestFlight, No task sent to other threads.

## Automate Verification

- Worker: `node --test push-relay-worker/test/*.test.mjs`, 80 Item passed, including old field compatible, generation/Device isolation, repeat finality, lateness activeThe incoming call is not answered.
- iOS: iOS 27.2 Duo Simulator iTamasTests Full 582 The term is adopted (0 Failed); then notify asynchronous submission and call out exclusive status copy ending, final rerun notice/Preferences/All transmission directed 19 Item passed.
- Orientation Combination Contains Notification Identity, Preferences, Real BLE The coordinator disables early media, all channel early media, leases,Relay Export control,29 Item passed.
- Android: phone-control-app/test.sh A full set of passes, including both Root/Shizuku Volume strategy,E2EEarly Media TCP Integration; Added Tail Segment State Machine Coverage 3 Timeouts of transmissions, duplicate events, network disconnects, multiple calls, identity replacement and destruction.
- Final Audio Oriented Regression: Real InCallService + The controller's 21 A simulated scenario passes, including route reassertion.
- Standalone Debug Complete build through;iOS App With Notification Service Extension Pass with the test build;git diff --check Through.

## To be accepted by user

1. Each device/Each of each SIM: No, no, no, no, no, no.SIM,old caller alert cleanup and notification quantity. Test local first APNsFirst APNs Post Sync, Off Grid and Old U30Air.
2. Three modes: on/Turn off the voice before the operator is on; confirm the real audio, wait to switch, no time before the on, do not upload the microphone, two-way talk with the speaker after the on.
3. Local audio in three modes: remote hang-up, normal disconnect, Android manual take-over, native call not removed, second call; check 2 Second cap and volume recovery.
4. Root/ShizukuKeep the volume/minimum non-zero volume checks separately, especially Pixel 6 and acquisition of devices affected by volume. unverified independent physical output/Global microphone mute is not open.

Simulator/JVM/The build pass is not equal to the above real-time acceptance has been completed. No real calls, texts or recordings were initiated.

## 2026-11-08 iPhone Install locally

- User decides to keep the minimum iOS 16.3, Ask to install real machine test first. develop `10cdd49` Building a Local Development Signature for Baseline 0.9.8（173）, Version number is only outside the repository xcconfig Coverage.
- Binary check finds new missed alerts before installation Date `>=` Comparison introduced again 162 Runtime notation involved in crash; has changed to equivalent timestamp comparison, retaining equal boundaries. final build, deep signature,12 a Mach-O the Date The import check goes through.
- iPhone Air Retention Data Override Installation Successfully, Device Query Confirmed As `com.eric3u.airsim / 0.9.8 / 173`, The start command was successful.APNs For the development environment sandbox.
- This one is not updated AndroidtheU30Air Or production Worker, Unreleased Release/TestFlightFull notice and Android The output tail section still needs to be updated after the link test; the real phone is manually accepted by the user.

## 2026-11-08 Progress in the deployment

- User then authorizes the update Android Standalone and Worker, Android target for redmi wireless debugging.
- Worker 80 The test isdry-run, the need Secret Name check passed, pre-deployment version `b7820f4f-831b-411c-b433-f2c6a5c19270`.
- `airsim-push.remotepilot.site` Deployed develop `10cdd49` the Worker, Version `02b98446-59ff-4d25-ba3d-b24a732116b4`, Deployment List Confirmation 100% Traffic, public network `/healthz` Back `ok:true`The existing KV/DO Binding and Secrets Reservations.
- Latest Source Rebuild Standalone Debug Success, package name `com.itamas.standalone`; Along 0.9.8.23（128）Version field, so it cannot be distinguished from the previous product by version number alone.APK SHA-256: `94e958ccd61e6cf27843f716a798ae7b2a760a3bf3fb16fc28b027e8940f1687`.
- Confirm the old one after Redmi wireless debug connection is restored Debug Pack build number 132Certificate and Local Debug Keys consistent. To avoid downgrading, use out-of-repository Manifest Build 0.9.8.23（133）; Bags SHA-256: `ad2f2b831b9ea3f2c8e04cfc8d6c6daeb5c68287f34b4251a505a5c932655356`.
- Passed `adb install -r` In the Redmi 9（M2004J19C）Retain data overwrite installation was successful, package version query confirmed as 133, MainActivity Successful start, application process exists. Uninstalled or cleared, real two-way calls and notifications are still checked.
- Not updated U30Air,Independence AVF Agent Or Aliyun Relay; No real calls, texts or recordings initiated, not released Release/TestFlight.

## 2026-11-08 Aliyun Relay Sync

The user then authorizes Alibaba Cloud to sync updates. Instance `i-bp1gixcvkyfkg57m95w1`（of Hangzhou) iTamas Relay Updated to the same develop `10cdd49` Business source code, public address is still `https://118.178.109.247`.

- New Run Directory:`/opt/airsim-relay/releases/20261108-pr33-10cdd49`; `current` Switched. Keep old directory `20261103-2` But regressible.
- Native workerdtheNode,self-hosted running adapter, configuration, data directory and DO namespace Keep the original version/Path. Sync all 7 One business module and one by one SHA-256, Another update smoke Script; source code transfer package SHA-256: `8603cec0a1d9a40c64ef393c07f715e41a6e7a935353b3b90f1d1f422c1e8525`.
- Stop Only/Launch `airsim-relay.service`.Old process exit triggers existing 15 Seconds TimeoutStopSec After being systemd terminating, the backup is executed after the process has completely stopped, containing the full SQLite/WAL Directory and Configuration, Permissions 0600: `/opt/airsim-relay/backups/20261108-pr33/state-and-config.tar.gz`.Public return briefly during switch 502, It was subsequently restored.
- Profiles SHA The check is unchanged;iTamas APNstheHTTPS With iTamas Cloud Relay/APNs/HTTPS/TURN the PID None changed, the final state is active.
- Self Hosting 5 Tests passed; on the server and Mac Public HTTPS/WSS Synthetic tests are all passed: health,Dashboard Unauthorized Denial, Registration, Heartbeat, Device Authorization, Dialing Command De-Weight, Bidirectional Binary PCM.Both synthetic registrations have been cleaned, not dialed or pushed to real devices.
- Apple production/sandbox TLS Verify and HTTP/2 Negotiated Passed (No Certification Request Return As Expected 405）; This does not represent true APNs Delivery accepted.Public IP Certificate is valid normally and expires 2026-11-14 23:18:49（time in Beijing).
- Both Notion Credentials are still missing, manual feedback uploads are still subject to this restriction; no secret is printed or altered. Real calls, lock screen push,SIM Notifications and audio quality to be tested by users Relay.
