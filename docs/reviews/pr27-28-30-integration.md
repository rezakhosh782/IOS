# PR #27 / #28 / #30 Integration Review (2026-11-05）

Objective: On the independent branch `codex/pr27-28-30-integration` Dealing with Conflict and Integrating `develop`, No modification `main`, No production services are installed, released or deployed.

## Fixed input with existing jobs

| PR | When judging head | Original goal | Content |
| --- | --- | --- | --- |
| #27 | b36ed01059e3d2e26a648c1f0d4195e62bdf2957 | develop | Standalone Cloud Receive SMS Encryption, Registration Fields Whitelist |
| #28 | ec45fdaf81d9052be95c1a22e1e3b9ecd0e57908 | develop | iOS Matchmaking consultation, decryption and Notification Service Extension |
| #30 | fddc1fc0d1c6a2612069db75c37a8353f37200b6 | main（Draft） | Dual card information, call history, push identity, SMS and recent call interaction |

Remote develop The starting point is `ead7bf8`The original develop The working tree Issue #20 / #26 Audio and VoBLE Life cycle modifications are saved first as `518a8e4`, Unsubmitted changes to the original work tree were unchanged.

#30 Based on the older main, Partial API / Call attribution logic followed #29 Enter develop, Can't take the whole PR diff Overwrite as a new feature. Keep the current settings page layering, removed redundant entry, fixed expansion Tab,words, scroll optimization and audio recovery logic. Keep current version number, no contributor local 184 / 133 The build number and historical acceptance statement.`docs-pr184.md` It is the contribution branch original record, not representative of the real machine result of this integration.

## Acts amended in the review

1. **Pick up ACK Not equal to connect**: The integration review found that the routing of the device would go directly after the request was received activeChange to Reserve connecting; Only certified call event confirmed active Time and start the audio.PushKit→VoWLAN The answering branch is likewise dealt with.
2. **Late Final Isolation**: Standalone Gateways only correspond with android_id the ended End the current call. the final state of the old call cannot end the new call or repeat the write history.
3. **Double card with history no lost field**: The final show,owned recordEnd of Record and Life Cycle Retention slot_index / slot_id / connected_at; Old records of missing connection times do not falsify call lengths.
4. **Repeat PushKit Report**: Reuse the current CallKit UUID Handle duplicate push of same session, still executed to the system reportNewIncomingCall, Not already UUID Refill ended. Unit test verification report number, identity and unmistakable hang up; actual background APNs/CallKit Real machine verification is still required. [Apple PushKit Demands](https://developer.apple.com/documentation/PushKit/responding-to-voip-notifications-from-pushkit).
5. **Crypto Fail Bans Downgrade**: Android has saved key corruption, suspend cloud SMS upload; first encrypted pairing persists to finish mark, then publishes registration, avoid background threads sending plaintext between registration and save key.iOS Key write failed to pass upward error, retained staging key for retry, can not show encryption pairing success; damaged/Unreadable keys are handled separately from older builds with no shared groups.
6. **Test clash**: Retain the current complete call_id / call_uuid / generation Verify, delete #30 With #29 Repeated test classes, update simulations Telecom Call Registration and Real active Event fixtures, do not relax production identity checks to move on to the test.

## Functionality and compatibility borders after incorporation

- Android and iOS All updated andRelay `/healthz` Statements `e2e_sms:1`,share keychain can be written, and re-complete the cloud SMS sender, body, captcha, and SIM Field Entry AES-GCM Envelopes.AAD Binding the device,Agent and delivery_id; Relay Forward only envelopes.
- This Phase Coverage **Android → iPhone Receive SMS in the Cloud**; No representation iPhone Sending text messages, call media, full metadata or old pairings has been encrypted end-to-end.
- New Notification Service Extension; Official signature must be created `.notificationservice` App ID, Master Program and Extension Sharing `$(AppIdentifierPrefix)airsim.e2e-sms` Keychain Sharing.See the configuration steps `iOS/README.md`.This unsigned emulator build is not a substitute for formal provisioning / APNs Acceptance.
- Old Agent / Unnegotiated encrypted pairings remain plaintext compatible; encrypted pairing exceptions do not actively de-escalate. Re-pairing changes keys, and notifications of old keys encrypted but not yet served may be required in App Complement with local history.
- Recent calls are grouped by number, keep each source record, support unfiltered, group details/Delete; dial back support dual card selection and recheck device,SIM With call status. Text message support body search, captcha highlighting/Copy and Compact menus.
- Number attribution only do offline segment estimation, do not change dialed number or press Apple ID Inferred country code for local area. Source, hash, and license.ls0f/phone the README/classifier Statements MIT, But setup.py The Independence license The field is BSD; This upstream metadata difference is clearly recorded in THIRD_PARTY_NOTICES, Subsequent pre-publication recommendations are verified with the data maintainer.
- Current Worker Source code already E2E Envelope with mutable-content Forwarding ability, not modified this time Worker Achieve.`POST /api/calls/resolve`History Confirmed Interface develop the #29 In, not the new destructive interface added. connected_at etc. are optional fields;U30/Other Other Agent When missing, show unknown or not, do not falsify information. U30 Synchronous implementation Standalone Dedicated crypto pairing.

## Automate Verification

- iOS Full Volume Unit Regression:575 The item is passed,0 Failed (contains encryption protocol vector, push classification, dual card/History/The final state,VoBLE and have audio tests.)
- Subsequent supplementary key writing failed retry test;LocalDeviceDirectory / E2ESMS Directed regression 58 The item is passed,0 Failure.
- `sh android-standalone/test.sh` All through, containing Android The core test,PCM Bridge build andStandalone Debug build, cloud calling, gateway lifecycle, dial-up attribution, pure local export and E2E Test. Last full test contains new treatment completion marks with late ended Protection.
- Worker `npm test`: 79 The item is passed,0 Failure.
- iOS 27.2 Duo Simulator UI Return:8 All the items passed. First round 6 The adoption of2 Item failed due to old setting entry positioning; change to current `settings.link.preferences` After scrolling to the entrance, two review passes. Cover recent call screening/Details/Group deletion, SMS search, captcha highlighting/Long press menu, SMS SIM selection, theme settings; not claimed to complete all Duo Folding attitude test.
- Notification Service Extension the Debug / Release build No. from PR the 152 Align the main App the 172; Retest build success.
- offline number data is regenerated from a fixed upstream source,`cmp` With PR Binary is exactly consistent;SHA-256: `53759e33d8c3787a89a922b2d1c145bcfebd509c895f7c3d5cf6c40761378131`.
- `git diff --check` Pass, no remaining conflict marks.

## Manual acceptance is still required

1. Update both ends and re-cloud pairing; background/Lock screen to receive real dual card SMS, check content, card slot, unread and deweight, check Relay No body appears/Number; first unlock after restart, key mismatch also accepted separately.
2. Dual cards dialed in separately; check CallKitIn-app and call details SIM, Once unattached, one pass connected, check the record and time; confirm that no second caller interface is generated after simulated network jitter.
3. VoWLANtheVoBLEThe cloud is listening./Hang up;ACK No early timing during the waiting period; early media, speakers/Headphone Switching and Raw Issue #20/#26 The volume is measured separately.
4. Multi-device callback, switch device after card selection, receive a call from another device in the call, confirm can not be stringed; history search/Bulk deletion and large font layout review.

Emulator and JVM Test pass is not equal to the above real-time scenario has been fixed. No real calls, texts or recordings initiated, not released Release / TestFlight, Not installed or deployed.
