# PR #32 Batch Consolidation Records

Source:PR https://github.com/kai-wu-cortex/iTamas/pull/32 , head `2788797`.
Baseline:develop `d472d54`（Contains Watch SMS function). implement branch independently `codex/pr32-batched-integration`.

## First batch: Proper production of identity

Submit `82bd5f6` Incorporated and pushed develop.

- AVF `incoming_sms` Increases `agent_id`, Homologous to the paired identity; the old value is retained when auto-registration omits the field.
- Inheritance occurs in the master configuration and `.last-good` Before the drop; explicit new identities still allow replacement.
- iOS Two polls this time. producer Passing to inbox, Full Certified Routing Priority Matching.
- Same delivery reserved non-empty SIM Labels; original delivery_id Keep used to ACK.
- Not used original PR Emptying sourceAgentID Old record compatible code.

Verify:Go Complete race Test Passed (New Re-Registered)/Damage Restoration/Explicit replacement coverage);Worker 80 Pass and grammar check;15 Item Production SMS Model/Real storage check passed;iOS/watchOS and test objectives build-for-testing Through.

## Batch 2: Unified Persistence and Old Record Migration

- APNstheVoWLAN inboxtheVoBLE Receive Unified Calls `LocalHistoryStore.ingestMessages`, Merge under the same lock and atom fall disk. Cross-device identity is not inferred based on body, number or time.
- Only if the current pairing directory confirms the unique producer, has not forgotten the device record, delivery_id A certified copy/When aliases have been recorded, raise the old entry to scoped Identity. conservative isolation when another source has emerged in history.
- Empty is certified sourceAgentID, Retention Watch Display by Device/In reply to,SIM Source and widget count.
- inbox Wait before and after to compare directory snapshots and matchmaking revision; Add, Remove, Repair and A→B→A No old unique conclusions are used for changes. Hold paired locks to perform storage transactions and avoid directory changes after checking.
- Received when source is unknown, multi-device legacy Delivery record persistence ambiguity tag; later catalog shrink to single device also does not automatically belong.
- Proven aliases, read keys after migration and delete keys are written atomically in the same file with the message. No red dots repeated after reboot, late after deletion legacy/APNs The copy is not resurrected.
- Old UI Entries perform read after background migration/When deleted, follow the proven alias; if it is still independent unknown entry or has marked ambiguity, not operating another device scoped For the record.
- Inbound only submit this batch for delivery, no longer put the old UI the array is repeatedly incorporated into storage;ACK Other receptions or deletions during waiting period are subject to subsequent disk snapshots. read corruption returns nil, Distinguish from a legitimate empty inbox.
- ACK Contains only original delivery that was successfully persistent or consumed by the persistent delete mark ID.Save fail not to ACK; the same delivery_id The different devices remain independent.

## Automated Acceptance

- `sh iOS/scripts/test-sms-identity.sh`: 62 Item check passed. Compile real model, store, pair directory and Watch policy; cover two order of arrival, concurrent storage, directory change, restart, delete/read, source isolation, old UI Operation and save failed.
- `sh iOS/scripts/test-sms-history-xctest.sh`: Existing HistoryAttentionTests / SMSDeletionTests Total 10 the item XCTest In the macOS Core test package runs. Production storage source and test assertions are extracted as is.
- Two AppModel Integration Regression is added LocalDeviceDirectoryTests: Retaining the source makes Watch visible; added during pull B After A/legacy Keep two of them.iOS Test target build passed, but not achieved this round iOS Simulator XCTest The last simulator card is on test launch, not compile as run pass.
- Unchanged E2E decryption, anti-forgery, call media, early media and PushKit/CallKit path; unclaimed simulated boundary verification is equivalent to true APNs Link test.

## U30Air Sync

Noticed as authorized“Fix Plugin Call No Sound”thread.The thread reported in `codex/pr36-watch-support` Submit `9f5c5eecc00f966d7930ea26ed0e5ae7a18caec1`, Retention Watch v2 Parent Submission `c7bdc00`.

U30 The gateway was used persistently. deviceID; Fixed Agent Same identity lost, now synced sendSMS/Registered inheritance. its report fixed Agent and plugin full race/vetthe30 the item NodetheARM64 Dual Binary and Watch/early/cloud/SMS Return to Pass. See more U30Air `docs/reviews/PR32_SMS_PRODUCER_IDENTITY.md`.

U30 Submissions are not yet push,install or post.This thread also has no equipment installed, deployment WorkerRelease version or send real text messages.Worker This test only, no deployment required;AVF/U30 Production repairs need to be updated Agent Only to take effect.

## Still need user testing

1. The same SMS first push, pull, pull, push: a record, the correct device and SIMOne unread count.
2. Old AVF Re-registration and push after reboot agent_id Not lost; both devices are displayed independently.
3. Read Before Migration/Deleted old text messages: no red dots, no resurrection after migration.
4. Watch session of the corresponding device visible,SIM Reply normal; still ambiguous old text messages remain independent and do not automatically specify sources.
