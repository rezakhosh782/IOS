# PR #36: Selective integration of records

Source:[PR #36](https://github.com/kai-wu-cortex/iTamas/pull/36), 
`a5a85b71e016003b43b920539848b97e046d5961`.
Consolidate the baseline:develop `2ec974d`Not directly in the original. 117 A file.

## Adopt content

1. **Watch Call Status Sync**: Reserve the call UUID Identity constraints, ending tombstones, late media callback isolation, stop after other devices answer Watch Ring the bell; answer ACK With the real active Separate. hang up to show“Submitted”With“Android confirmed”Two kinds of results.
2. **Secure Direct VoWLAN**: Rewrite PR Design and use Watch v2 Limit control key, precise agent/call/UUID/generation, independent per telephone media authorization. Ordinary PCM No acceptance Watch Derived keys; Expired, Replay, Misidentified, Unpaired, and Final rejected/Turn off media. Do not repeat across channels when answer results are uncertain.
3. **Watch Text messages**: Multiplex iPhone Existing message storage, decrypt results and send API; Organize sessions by device and number, see details/Mark read and select SIM Reply. Send intent persist de-heavy; timeout shows uncertain results, not automatically re-send. Call priority. Response requires authentication of the device VoWLAN API, Not currently added Watch Independent cloud text messaging.
4. **Overlapping Content Check**: Retention develop Already have a text E2ENotification extension, early media, cloud buffering, Android audio isolation, model adaptation,#34 Service start gating and #35 HONOR Fixed. not introduced PR the global microphone mute,PCM Permanently retain mute after loss, system ringtone takes over; not covered iPhone Settings and widgets. Remove forced shutdown in drafts Watch Media in the Cloud plist Switch, retain the existing cloud path.

Protocols and fixed cross-language test vectors see:
[Watch direct v2](../protocols/watch-direct-v2.md)the
[Signature Vector](../protocols/watch-direct-v2-vectors.json).

## Compatible Boundaries

- New entrance only allows private net HTTP（Contains Tailscale IPv4）, Original iPhone APItheAIRSIMVWL1In the cloud,BLEtheTLS and early media Unchanged.
- Old gateway not supported v2, Or no trusted call tuple when going back before listening to write at any straight connection iPhone Collaborative.
- Current Standalone/U30Air The full tuple Coming from Call push descriptorPure local no such tuple When still dependent iPhone Collaborative, can not promise to answer independently under lock screen. tuple An independent agreement is required.
- Initiated direct answer After a failure/Timeout must not be re-answered.
- grant the 60 Seconds are attached windows, not normal call length; longest established stream 4 Hours. After the attached window disconnected reconnection requires a clear new handover, this time is not quietly renewed.
- Device end parent pair removal/Reset Revocable Active Authorization. only from iPhone Removing the device is not equal to having notified the gateway to delete the parent key; unpairing across UI Not in this scope.
- Query failure cannot be construed as hung up, nor can the status of another call be used to end the current call.

## Automate Verification

- iOS With watchOS Simulator Build through;iOS Unit/Interface Test Objectives `build-for-testing` By (not) XCTest run the results).
- Watch Strategies/Text messages/Identity/Cross Language Vectors:335 Item Assertion Passed.
- Actual Watch PCM transport The Native Ring:155 Item Assertion Passed, Contains v1/v2 Shake hands and be late/Invalid/Segmentation ACKCancellation and production retry budget. Delay data only represent local mock.
- Android Standalone Full Test with Debug APK Build through, containing regression of old dial-up, cloud, SMS encryption, pure local, service startup, and more.
- New Watch Gateway:68 pass the item check, override the use key,tuple, replay, idempotent authorization, expiration, parent matchmaking revocation, and late hang-ups.
- Actual Android PCM TCP Entrance:18 Item check passed, overwrite bi-directional bytes, repeat handshake, mutex, undo/Final/tuple Change Off, New Call Multiplex, and Common PCM Rejection Watch Control the key.
- `git diff --check` Through.

Not Installed, Deployed, Initiated Real Call/SMS or release version. build version number remains the same.

## U30Air Synergy

The user has been notified“Fix Plugin Call No Sound”Thread sync support.
This thread is in U30Air the `codex/pr36-watch-support` Branch completes local submission `c7bdc00`, 
No push/Installation/Release. Its report: Plugin and Fixed Agent Baseline race/vetthe30 the item Nodethe
the same set of cross-language vectors,Linux ARM64 Build through. See the repository.
`docs/WATCH_DIRECT_V2.md` and `docs/reviews/PR36_WATCH_V2_ASSESSMENT.md`.
Device side AT/Baseband state sampling delay must still be measured by real machine, without equalizing polling interval end-to-end undo delay.

## User Follow-up Real Machine Acceptance

- the same private network,iPhone the lock screen,Watch Pick-up: Both sides take turns talking, and timing only starts after confirmation of the pick-up.
- iPhone Pick up first:Watch Put away the electricity,iPhone Calls are not hung up; retest repeat/Late notice.
- Watch Hang up, hang up, two different calls in a row: no old tips/Audio skewers into new calls.
- Old Android/Old U30AirPure Local No push tuple: Retain the collaboration path with an accurate account of the reasons for the unavailable.
- Call interrupt network, device side unpairing: old media off; normal native answer/Audio recovery does not return.
- iPhone VoWLANtheVoBLECloud and carrier early voice return.
- Watch Text message session,SIM Select, unread mark, lock screen iPhone Reply; does not automatically resend when sent uncertain.

## 2026-11-12: 220／142 Source Code Incremental Integration

Review PR Latest head `4a772b3951b88d6d011fce4e95c674d331dc0f85`.
Reviewed relative to previous `a5a85b7`, Add only one commit,6 This round is based on
`develop c9ab403` In the `codex/pr36-watch-integration` Processing, Retention PR32 Two batches of SMS repair.

### Adoption and Adjustment

- **Same Caller Identity**: Standalone The Caller descriptor Effective for Telecom UUID Reuse the same UUID; 
  iPhone VoWLAN Route to use the UUID, PushKit Do not end the same system session separately due to different local display aliases.
  The old non UUID Backend ID Retain compatible; multi-device original ID Collision remains isolated route, conflict push Does not cover current sources.
- **VoWLAN Bluetooth rattle isolation**: Pure VoWLAN Connection preference ignores Bluetooth rattle events;VoBLE Not affected with dual channels.
- **Mirror comes first /push Back to**: Retention of existing none push When the iPhone collaborative entry to allow the same UUID the push
  Complement before direct write operation pendingLocal identity, waiting at most when answering 500 ms.
  Not copying drafts of VoWLAN-only Compile switch to avoid disabling existing Watch Cloud / Pure Local Collaboration.
- **Hang up to confirm**: Continue to use v2 Limitation Certification and Complete agent/call/UUID/generation; Up to three rounds of queries with hang-ups,
  ACK Loss does not equal failure or end, only signed and identity-matched finals succeed.
  Retention system hangs up action Wait for confirmation, stop native audio immediately; system timeout without another cross-channel hang-up.
  New calls replace, cancel, and unknown states do not continue writing; failure retains explicit prompts.
- **Remedial drafts still flag unresolved sync issues**: iPhone Because of Watch／Other equipment picks up the page,
  Toward Watch Posting for real active, Not native UI the ended; Watch Only turn off the native ringer when the ownership message comes first,
  Does not trigger global ended callback; associated by device and call retention,
  Follow-up matching Android final only released ended.Old call final does not replace a mirror snapshot of another current call.

No draft test version number, original 117 Cover and Old Version Watch Authorization.
This round is not added HTTP field or API The path;Watch v2 Media Authorization, SMS E2EthePR32 Identity migration,
Carrier early media with audio buffer configurations remain current implementation.

### Acceptance Boundaries

- `android-standalone/test.sh` Full access (including cloud calls,68 the item Watch Limit gateway check,18 the item PCM Ring back, text message E2EPure local and so on).
- `iOS/scripts/test-watch-reliability.sh`: 341 Item assertion passed, containing production hang-up confirmation algorithm of ACK Lost, duplicate final, unknown, call change and delayed end.
- `iOS/scripts/test-watch-transport.sh`: 155 The term loop asserts through.
- iOS `build-for-testing` With watchOS Simulator Build through; new additions 5 the item XCTest Compiled through.
- iOS Full set run first through 15 Stop by now `testLocalFirstCallKeepsIdentityWhenPushArrivesBeforeAnswer`.
  After stopping that round, independent retry encounters CoreSimulator `launchd failed to respond`, Restart the test service and the new validation simulator still do not start the test process.
  **New 5 the item iOS XCTest No running results, not passed**; This does not affect the completed native test, but is still a simulator acceptance gap.
- `iOS/scripts/test-watch-mirror.sh`: Extraction production Coordinator The method runs,8 Item Check Passed; Only CallKit／AppModel／WC Boundaries are replaced with test piles, overwrite direct answer not sending global end, cross call identity, late finality, and duplicate sync.
- `git diff --check` Through.

Real. Watch Lock screen, double-ended simultaneous ringing, Android status after hang-up, new and old devices mixed still need to be confirmed by the user.
This round does not install, deploy WorkerUpgrade or release version.
PR It's the author explicitly used to pick Draft, Demand and increments are not combined directly.
