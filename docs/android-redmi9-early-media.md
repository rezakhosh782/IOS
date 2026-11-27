# Redmi 9 Operator Downside vs Early Media (Trial)

2026-11-04, VoBLE The working tree,Android Standalone Debug 130.

> This is reserved at the time. Redmi 9 Real machine survey records.2026-11-05 the develop Early media companies have been cancelled/Model whitelist and increase VoBLE Negotiate with the cloud; see latest scope, compatibility boundaries and acceptance [Full Connection Mode Early Media](handoff/2026-11-05-all-transport-early-media.md).The following old limits do not represent the current code.

## Baseline and this range

The user is confirmed Debug 129 + Official Shizuku 13.5.4 Down under,Redmi 9 With iPhone The call has sound both ways. This is feedback from the user's manual call, not all MediaTek devices are compatible.

This multiplex iOS/U30 Air Already have `AIRSIMEM1` agreement, in the Redmi 9 the Standalone VoWLAN Only downlink channels before the gateway increases. Match only Xiaomi/Redmithelancelotthemt6768.Not changed iOStheU30 AirtheAVFThe Cloud Relay Or VoBLE Audio protocol; the old client continues to use the original call path, other Android devices do not open this test interface.

Two user scenarios are handled separately:

- **No access, denial or temporary access:** The certified call is still in Telecom DIALING When receiving real Telephony Rx.Android No verified is provided on this path“Operator announcements are playing”flag, and thus obtaining the channel is not equal to necessarily have announcements; initial signalless frames are not sent to iPhone, Avoid overwriting local wait-tones in advance only due to mute frames.
- **Connect and hang up:** Keep existing call downlink, the system still provides call media; receive DISCONNECTING / DISCONNECTED End immediately. No extended calls, no continued recordings, no forged activeNo synthesis“Can't connect for now”.If the system disconnects the audio first, it is not guaranteed to hear the announcement after the hang-up.“After the media”Evidence of competence.

## Authentication and call identity constraints

1. Only through existing HMAC/nonce The checkered WLAN Dialing back receipt to succeed exact Android call ID With Agent backend call ID Only then register the early media session owned by the pairing client. No more calls are issued for detection.
2. `GET /api/calls/early-media?call_id=<backend ID>` Along have paired request authentication.200 Back versiontheagent_idthecall_idthesession_idtheexpires_atthestate=`early_media`thedirection=`recvonly`theformat=`s16le-8000-mono` and proof; No entry yet DIALING or the bridge has not yet run to return 202; Device does not support return 404; Failure/Non-Owned Session Returns 410.
3. proof For the pairing key HMAC: `AIRSIM-EARLY-MEDIA1`The request noncetheagentthecallthesessiontheexpirestheearly_mediatherecvonlythes16le-8000-mono, Press LF Separated. from existing iOS Validation format is consistent.
4. PCM Foreword Use `AIRSIMEM1`, Binding the above agent/call/session/expires/direction/format, Signature Path `/v1/pcm/early-media`.Reject error signature and replay nonce, mismatch calls, other match owners and duplex Relegation.
5. Each time grant 20 seconds, can be renewed and session Stable; maximum total window after registration 120 seconds (monotonal clock). per 100 ms Check that the current call, expiration date, and pairing still exist. Only single, missed calls qualify; connect, end, unpair, disconnect client, or send an uplink byte all undo the channel.
6. Early channel and normal call share audio exclusive latch. Close early channel release resource, no call hang-up; turn back to original bidirectional PCM Process. No cell phone calls will be ended for media channels.

## Audio Boundaries

Privilege Bridge Adds Local `AIRSIMRX01` Handshakes, created only `VOICE_DOWNLINK` AudioRecord, Binding Telephony Rx, 8 kHz mono PCM16No. AudioTrack, Nor fall back to the mic or VOICE_CALL mix. network side only pass down line;iPhone The existing receiver path does not open the microphone early, does not mark on or start timing.

The first non-silent sample is received, and then the continuous PCM.Thresholds are only used to ignore the initial all-zero/Near zero frames, not speech recognition or“Announcement exists”Proof. Routing exception is still strict Redmi Check processing. Diagnosis only remembers state, route and byte count.

## Automated Verification and Installation

- `sh android/phone-control-app/test.sh` By: Early lease 20 Item Assertion (Include Fixed HMAC vector); true TCP Gateway test overwrites missigning, downlink only, uplink reject, on/Ending/Unpairing/Undo, hang-up and latch multiplexing after closing connection; existing dial,PCM And texting regression through.
- `sh android/phone-audio-bridge/build.sh` By: Execute real initialization code Android Boundary testing verifies synthetic downside, no creation AudioTrackto reject and AudioRecord Release; original two-way Redmi Initialization and format conversion tests passed.
- Debug APK Build success,`git diff --check` Passed. Tests only use synthetic PCM, Not equal to carrier real-time acceptance.
- Bags:`android-standalone/build/redmi9-130/iTamas-Standalone-Redmi9-130-debug.apk`.
- SHA-256: `b566efa5ef4fc88918d1a0e91f01de8c428789151c833161c76e5d0c1afbd6cf`.
- It is already Redmi 9 By `install -r --no-incremental` Overwrite installation, not uninstalled or cleared data; device reports `0.9.8.21-redmi9-debug / 130`, The launch was successful,Shizuku User service reconnects and appears `bridge_listening`In my free time `pcm_initialized=false` Normal.
- Official release manifest Unchanged, only temporary build manifest Increased testing build.No submission, push, release Release Or deploy Worker.

## Real acceptance by user

1. iPhone By VoWLAN call out, but if the operator provides an announcement, it should be from iPhone Hear; the announcement period is still open, not timed, and exit immediately after the true end.
2. Outcall waiting more than 20 seconds: verify renewal of lease without interrupting media; two-way sound normal after docking,iPhone The microphone is only enabled on the normal connection path.
3. Hang up after normal connection: the system still provides the downlink audible, stop timing and audio after the system ends./The byte log determines whether the system is provided, and cannot only silently determine the client failure.
4. Users actively hang up, no announcements, disconnect, unpair can release resources; after the end of the new manual dial no string, no automatic redial.
5. Calls answered, normal two-way calls and continuous manual redials do not return.

Operator announcements after installation are pending user feedback. No dialing, answering, texting or recording on behalf of the user.

## Debug 130 Real machine feedback and 131 Fix

User feedback after each other hangs up iPhone No operator announcements have been received.2026-11-04（Beijing time) log alignment results:

- 01:40:44.440, Android Build owned dial receipt; 01:40:44.899 Report again Telecom CONNECTING（9）, Then it becomes DIALING（1）.iPhone 01:40:46.750 Documenting Early Media Consultations `revoked`.
- 01:41:13.270, Build back on again;13.523 / 13.596 / 13.636 Repeat CONNECTING; 13.652 It becomes DIALING.iPhone 01:41:15.623 Same record `revoked`.
- The bridge is listening and uninitialized; the second call is connected PCM normal boot. this does not prove that the operator did not provide early voice because early media was not established.

Root Cause:130 the InCallService Put all the non DIALING callbacks are all treated as revocation conditions, and receipts can be CONNECTING Build. Repeated Connection/Details callbacks thus remove valid authorization,iPhone Received 410 After a halt to consultation.

131 Fix: Unified readiness determination,CONNECTING / SELECT_PHONE_ACCOUNT / DIALING Retain the same receipt and session; Only only only DIALING It can really open only the downlink.ACTIVEtheDISCONNECTINGtheDISCONNECTED Wait status is still revoked; late readiness cannot be restored. Added no calls IDthe number or key detection log (pending / ready / revoked / unsupported）.

Regression Covers True Repeat CONNECTING Sequential, Preparation Phase session Stable and three connections/Not resurrecting after final state and signature after this order TCP downside. new builds use generic naming `iTamas-Android-Standalone`Name of version `0.9.8.21`, No vendor version is available.

This fixes a proven authorization timing flaw; operator voice still needs to be manually reviewed after installation. After the on-off final processing remains unchanged, no delay in playback announcements.

`sh android/phone-control-app/test.sh` All passed, including new state regression and real TCP Tests;APK Build and `git diff --check` Passed. Data Coverage Installation is retained `0.9.8.21 (131)` and launch successfully.Package for `android-standalone/build/candidate-131/iTamas-Android-Standalone-debug.apk`, SHA-256: `f6eb82a332c1cd5d8daa5ece11a6c2a23d77080acd77a33f488e873f9ab97c89`Not updated iPhonePublish or initiate calls for users.

User then manually review and feedback“And there was”, Confirm this carrier audio can be heard. Hang up after unconfirmed connection, all operators and different models are still not expanded to accepted.
