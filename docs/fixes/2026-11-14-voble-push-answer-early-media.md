# VoBLE: PushKit Answer Routing with Early Audio Recovery

## User Reports and Scope of Evidence

Bluetooth mode received CallKit Tip when calling“Local link not available, cloud voice relay is off”; No pre-connect audio is heard when dialing out. Screenshots prove error prompt and selected mode, not proof that it has been executed via the cloud. No faulty phone sync log is obtained and no real dialing is done.

The source code confirms the following path gaps:

- PushKit First to come,BLE When the call identity has not been restored,AppModel The old access only probes VoWLAN, Then use WLAN/Relay Strategy Selection. The Strategy Pair Bluetooth Back nil, There is no Bluetooth-related cloud error.
- SwiftUI Cold start when not already established CallKit handler Turns out according to the cloud switch and push media URL Answered without first respect Bluetooth Patterns.
- After Bluetooth Recertification `device_info` If you miss the initial event, you lack a safe call identity.
- VoBLE Early media only tried once. iOS Media attribution is not complete, or Android is still in CONNECTING / Card selection stage, will not resume after first request failed.Android TelecomStateMapper Put CONNECTING, pick cards and DIALING All mapped as dialing, while event de-heavy may inhibit subsequent homonymous states; therefore cannot rely on another dialing The incident resumes.

The last is one of the reasons source and controllable regression can reproduce, so it cannot be assumed that all models have no early audio.

## Fixing behaviour

1. Explicit Bluetooth In mode,PushKit Can still be responsible for wake/CallKit Showcase, but answer control with audio use BLENot to VoWLAN Or Relay Drop back to answer.
2. Wait for paired Android Recovery Certification and read current incoming calls; only accept authentication Agent IDAnd precise Telecom call IDtheBLE generation and transport epoch Matching events that are still ringing. No guessing by phone number, time or currently selected device.
3. Retain the push when taking over CallKit UUID, show call ID and generation; BLE generation Independent check, can not put Relay generation As BLE generation.
4. BLE First-come callers are also multiplexed Telecom UUID, with existing Android APNs UUID Alignment; another device's UUID The conflict remains unrepeated.
5. Android in the certified `device_info` Replay still in request RINGING Call events that have been reserved generationNo calls, no calls, no calls, no calls.
6. Early audio only on“Media attribution not ready yet”Or to make clear `early_media_not_ready` Make a limited retry:250 ms Interval, at most 24 The error is only PCM Not open yet, same un-connected callout is still returned when ready. unavailable, no support, timeout, etc. do not automatically retry.
7. Retry not calling dial, Not faked active, not timed in advance; the receiving link is still recvonly. Hanging up, connecting, or identity replacement will invalidate late responses. Stop local waits when first carrier audio arrives and share audio sessions.
8. Tips for Bluetooth service when Bluetooth is not restored/Link problem, get rid of misleading Samsung/Cloud answer prompts.

## Protocol and Compatibility

- This time VoBLE Fix not modified HTTP POST APItheWorker Or AVF Agreement.
- Android Standalone the BLE `start_early_media` Increasing failure code `early_media_not_ready`Success must still be `early_media_ready_v1`, Audio still uses existing nonce derived key and recvonly PCM Shake hands.
- `device_info` Will complement find a format `call_state`, Old iOS Can be ignored or handled in original format.
- Needed iOS With Android Standalone Updated to fully cover cold boot recovery and prep retry. Older Androids are still compatible, but not guaranteed after reconnection.
- Not guarantee all ROM/Basebands provide operator downlink acquisition and also do not guarantee that the operator will play announcements for each rejection.AVF The backend still requires its own early media capabilities; this time there is no pretence that it is supported.
- The tree is independent. Relay SIM Select card repair, this reservation; see table of contents relay-sim-selection Documentation.

## Verify

- `sh iOS/scripts/test-voble-recovery.sh`: Run real VoBLECallCoordinator and identity matching strategies,Bluetooth,audio equipment and diagnostics are replaced with test piles. Covering success after preparation failure, late media attribution, old end rejection, timeout no retry, retry cap, late response after end, late response when connected; each dial only once.
- `sh android-standalone/test.sh` Full Return Pass (Exit Yards) 0）, Contains the actual gateway Preparation stage rejection, ringing replay, early media TCP, dial-up attribution, pure local export and APK Checklist check; does not operate real phone. Log `/tmp/airsim-voble-android-all.log`.
- XCTest New BLE Push Identity isolation, display UUID Reserve and select only BLE backend, And early media retry assertions.
- iOS arm64 simulator build-for-testing Passed with new additions XCTest Compilation; not finished the simulator. XCTest execution, not to mark compilation success as execution success.
- Production Coordinator 7 Group No Emulator Regression with Identity Isolation Check Passed, Logs `/tmp/airsim-voble-recovery-tests.log`.Gateway Orientation Test Passed, Log `/tmp/airsim-voble-gateway-tests.log`.

## Real Time for Acceptance

1. Upgrade, select Bluetooth, turn off cloud voice relay, but keep the incoming call notifications. Dial in, lock screen CallKit Pick up should go BLE, No cloud error occurs.
2. When the Bluetooth is temporarily disconnected, the call should be able to match the original call answer while still ringing; another mobile phone, old call or ended call cannot be answered.
3. Disable or wait for the operator announcement after dialing out: can be heard when the announcement is collected, do not time, do not upload the microphone before dialing in.
4. Pairs really answer during announcements, switch two-way calls; user hangs up, dock hangs up, and speakers/Headphone routing does not return.
5. Older or unsupported media devices are still connected and cannot retry unlimited, auto-retial or fake carrier cues.

2026-11-14 Covered installation Android Standalone Debug To Redmi 9（M2004J19C）, Keep app data, started after installation. Version still 0.9.8.24 / 135; Equipment base.apk New Pack with Local SHA-256 Consistent:`ce6a3c5762e64385567f9f9c4384420ac262b608a57f30e9c4ecc332b7680312`.

2026-11-14 This fix will be included. iOS Debug Covering the installation to iPhone Air, The version is still 0.9.8 / 175, Bundle ID For `com.eric3u.airsim`, Keep application data. Real machine build and signature check pass,devicectl Return to install successfully.

Not deployed or released. Repair packages are installed on both ends; real sound and lock screen reception still require user acceptance.


## Addition:CallKit Cold Start Recovery (2026-11-14）

Real machine persistence log confirms:15:33:42 Start to answer,15:33:49 Original 6 seconds to wait for failure;
15:33:51 Bluetooth connection tried timeout after retrying,15:33:55 Bluetooth connection is successful,
15:33:57 Only after receiving the certification ringing state. The reason cannot be simple.“No mute playing in the background”; 
The original waiting budget is indeed shorter than the actual connection, certification, and call recovery process.

This time iOS Adjustments:

- retaining the selected pairing target during initialization of the Bluetooth controller;poweredOn Callbacks immediately attempt recovery,
  Not in unknown/off state creates a connection request that is not actually sent connecting Sessions.
- Remove ensureConnected Repeated connection calls, unified warp Hub Reconnect the entrance to perform.
- Answer recovery with monotone clock, up to 35 Second budget, cover connection retry and certification; ready to continue, not fixed waiting 35 Seconds.
- Only on certified devices, calls IDtheBLE generation/epoch With the current PushKit Send a pick-up after showing a match.
  Stop after hang-up, final, display is replaced, push expires or task cancels, no fallback Relay, Not marking in advance active/Start the time trial.
- device_info Query asynchronous execution for each certification epoch Once; the query itself does not block cancellation with the total term.
- Display during recovery“Bluetooth connection is being restored, please wait…”, Record recovery is time-consuming to facilitate the next real determination of bits.

Verification: Production resume waiting code for 5 A return to action (16 Second cold recovery, timeout, identity failure,
Ready and Canceled), Original 7 One Production BLE Coordinator scenario with identity isolation regression through.
New XCTest Coverage unknown→poweredOn Immediate recovery of designated equipment and stopped Not to be resurrected.
Full simulator XCTest The run is still not accepted and cannot treat the above pure logistic regression as true Bluetooth/CallKit Acceptance.

Retest:App Dial in manually by user after shutdown, wait for bluetooth recovery after system answer; confirm no longer in the 6 Second report wrong,
Only answer incoming calls, two-way sound normal; no auto answer when Bluetooth is ready after hang-up in recovery; Android Bluetooth is off
The test does not automatically initiate calls. Android Or Worker Agreement change.

Installation record: This cold start recovery fix has passed iPhone Debug build-for-testing（Includes new additions XCTest The compilation,
not perform pass), signature check pass, and overwrite install to iPhone Air, The version is still 0.9.8 (175).
Installation UUID For FA9746D2-3B8D-44A5-A8EF-63EA6038ED4B, Keep pairing data.
This True Closure App Acceptance of post-receiving, cancellation in recovery remains to be performed manually by the user; not published Release/TestFlight.


## Review again: still“In the module connection”（15:51）

Read iPhone Persistence Log:15:51:14 The Beginning 35 seconds to recover;15:51:23the34the46 Three times.
connecting Timeouts,15:51:49 End of waiting. This window does not connected / authenticated / ringing
BLE Callbacks.35 The seconds cap actually took effect, but the underlying connection failed to resolve. scan found an ad device with existing logs
No proof that it matches the saved peripheral, Android service is not normal or connected.

Added Correction and Diagnosis:
- Call page connection identification of device by current caller BLE Certification status display; no longer just judging VoWLAN/In the cloud,
  Nor take the online status of another selected device impersonate the caller device online.
- BLE Cold start no longer because CallKit Take the answer button. active; Wait for the device to actually call status.
- Record whether the discovery device is known/Current target (boolean value, no key or number recorded), aids in differentiating cache address from broadcast target.

Android Live Still to Read: Old Wireless ADB 192.168.31.64:34047 Back connection refused, mDNS
No device found; new connection port requested. GATT/ad log and complete the actual test,
The cold start answer must not be claimed to have been fixed or simply extended the waiting budget.

This round shows/Diagnostic corrections have been passed build-for-testing Compiled with final real machine build and overlaid installation iPhone Air
0.9.8 (175), Installation UUID C55E13BE-CCE7-4D81-8672-39EF8909D5BA. Addition XCTest For the compilation to pass,
No execution is claimed. The underlying connection failed. ADB Address and site logs, not yet accepted for resolution.


## Address Rotation Survey & Recovery Agreement

Redmi Wireless ADB Actual address 192.168.31.64:46355; Android Persistence Log Display 15:50:07 GATT
disconnected, after which no new connection was successfully called back, in the system iTamas GATT The service is still registered.
iPhone Added diagnostics in 15:57:46the16:00:38the16:08:23the16:15:30the16:23:03the16:30:34
Constantly found unknown / non-selected broadcast objective; original Hub Connect only fixed in record peripheral UUID, 
Unable to restore the device after the privacy address change. RSSI In accordance with the automatic binding.

Achieved:
- Hub Serial detection for currently paired, not ready targets 3 an unknown address; call/Media is not probing when running.
- Android BLE pairing begin Increase optional address_recovery_proof, Pair with the original pairing key
  domain=AirSIM/VoBLE/v1/address-recovery/ + challenge ID + Standard Length Prefix transcript
  Do a truncation as 16 Byte of HMAC-SHA256.transcript the iPhone public/nonce All of them 32 byte zero value,
  Android identity/public/nonce Use the challenge real value.
- iOS Recovery candidate must match specified Agent, and verify with old keys in secure storage proof; Again. reconnect_tag
  With DH ready Confirmation process. No key, no match or no proof of old end. SAS The New Matchmaking Process.
- Only save new after certification success peripheral Map, switch selected sessions and stop old address reconnection. Candidate authentication fails.
  Backstage candidates are also subject to connection/authentication timeout limit. old client ignores new fields; old Android Keep the original address connection compatible,
  Cross-address restoration needs to be upgraded.
- No change HTTP/Relay API, No change U30Air Agent; This is Android BLE Optional extension of handshake.

Validation: Independent Python HMAC Vector simultaneous constraint Java/Swift; Execute Real Swift pairing worker, Coverage
Valid proof, mistaken identity, missing/Proof of forgery,nonce/challenge Changed, missing key is compatible with old explicit pairing.
Android Standalone Full set of tests passed and generated APK; iOS build-for-testing By, including Hub Address Migration
and existing comer circuits compiled by tests, not expressed as XCTest The real machine runs through. 12 Item Production BLE Recovery/Media
Logical scene and identity isolation return.

Mounting ends have been covered, retaining pairing:iPhone 0.9.8 (175), Android Standalone 0.9.8.24 (135).
Connection recovery without repair is being accepted; no real call has been initiated.

### Connect to restore real machine check (16:47–16:50）

User Unlock Opens App After that, the two end logs have confirmed that no repairing is required to restore:
- iPhone 16:47:35 Finding the Unknown peripheral, 16:47:36 CONNECTED, 16:47:38
  ADDRESS_RECOVERY_AUTHENTICATED; Android Corresponding 08:47:35Z GATT connectedthe
  08:47:37Z beginthe08:47:38Z confirm, No entry prepare/SAS New pairings.
- Final background candidate term fix re-build and override installation, installation UUID
  BAE704BA-48A2-43B1-A2C6-2DE0144F14D7, Database serial number 3520; The launch was successful.
- After the final package restart,16:50:18 Discovery known_peer=true, Android 08:50:21Z
  begin/confirm Done, stating that the new address mapping and pairing credentials are persistent and reusable.

This validates Bluetooth address recovery with post-reboot authentication, not equivalent to shutdown App After CallKit Answering, two way media,
Cancellations in recovery are accepted. Installation window appears ringing record, not as evidence of acceptance of the full call;
Real call, answer and sound results are still required to be checked manually on the final package.

## Early audio staccato:16:57 Real machine log and send queue correction

User Feedback VoBLE Early media is significantly more stuck than voice after voice. Read existing logs at both ends of the same round (no audio captured or saved):
- iPhone 16:57:41 To 16:57:57 the recvonly Stats received From the 37 Increase to 322, 
  concealed From the 0 Increase to 123, invalid/replay/late All of them 0.The number of valid frames received is clearly insufficient
  20 ms Continuous playback of audio frames with sequence gaps; this is not authentication failure or low volume.
- Android The same period PCM The downside continues to grow approximately 16000 bytes/s（8 kHz Mono PCM16）, On the act 0.
  Capture is still working, but not by frame count.
- Use early and after connection G.711 μ-law / 8 kHz, No reduction in early media coding quality alone.

Discovery GATT The audio entry allows only one full frame (including sending) to exist. Next frame depends PCM producer
Each 5 ms Retry the team, send completion callbacks usually do not have the next frame to send immediately. 4 A full frame
（80 ms audio content, non-committal to actual transmission delays), maintain only one platform notification at a time during the trip, by
onNotificationSent Direct recurrence. Count by the end of the frame to avoid low MTU When miscounting fragments as audio frames.
No change media protocol, encryption, microphone permissions, calls active/Timing rules, maintain early links without sending microphone audio.
Increase read-only count log when stopped:receive_only/downlink_frames/uplink_frames/dropped_frames.

Real. GATT Enabled to match platform callback fixture Targeted test has been performed: bounded burst, callback immediate renewal,
Frame order, shard integrity, partial sending without releasing slot bits, send failure propagation and recovery.
This fix eliminates software backup gaps; whether there are wireless connection intervals or device stack bottlenecks
Regression test pass cannot be considered as verified subjective clarity or all early media frame loss resolved.

This Round `android-standalone/test.sh` The full set of executions passed,`git diff --check` Through.
Confirm Redmi Two Cards call/ringing/foreground state All of them 0 Post-overlay installation was successful, paired data retention.
APK SHA-256: 4ee441f89d878d83c952a99e5a164082b4b36458e2696032d85dfdcaf4fe581a.
This round is not iPhone Binary or Deployment Worker, Not submitted/release; pending user manual verification of early announcement continuity,
Two-way sound after connection, stop playing after hang up. If stuck, continue checking wireless throughput based on new count at both ends,
It cannot be expanded only iPhone Buffering to mask persistent frame loss.

## Second Quality Correction: Negotiate Audio Notification Pack, Same Codec/Play Path

17:03–17:04 New user tests confirm that only the queue is insufficient:iPhone Early audio still accumulated 104 Subcompensation,
Android Closing Statistics downlink_frames=413thedropped_frames=126theuplink_frames=0.
The previous round of bounded queue corrections cannot be reported as resolved subjective sound quality.

Added compatibility extension:
- iOS In the certified start_early_media and start_media Request to add in body
  `audio_notification_batch_v1: true`; This field is included within the original control message authentication.
- Android Only on the original call./Enclosures enabled after generation and early state checksums; old clients without the field
  Use the original shard notification./Close Clear Negotiated Status.Old Android Ignore the field and send the original format normally.
- Without changing the audio frame:G.711 μ-law / 8 kHz / Mono / 20 ms, and each frame independently AES-GCM
  sequence/timestamp/tag All reserved. Only merged team premier audio shards MTU-3 With 512 Byte double limit.
  MTU 517 Can be in one. ATT Carry two frames in the notification (388 Byte);MTU 247 Automatic is still single frame.
  No waiting for extra frames to pack; control indication Disabling audio, the platform simultaneously allows only one notification on the way.
- iOS Check the length and sharding boundaries of the entire notice.AEAD, go heavy, jitter buffer,
  G.711 Decoding and playback flow. malformed tails within one notification, whole notification rejection; bad independent frame tag
  Independently refused and could not bypass the original right of identification.
- Read Only Before Connecting Telephony Rx, Not creating/Send microphone uplink, not fake activeNo time in advance.
  Switch on toggle to retain original session epoch With Independence early media key Isolation; late early frames cannot be played to a formal call.
- Stats New notifications / batched_notifications, It is easy to separate whether the halal package is actually enabled on the real machine.

Orientation validation that has been performed:
- Real. Swift Media Production Code: Same Test Voice Differently early/active After the key is transferred, decoded PCM
  Frame-by-frame same and without compensation; validation early does not send upside, old single frame format, malformation/Extra long notifications, frame by frame AEADthe
  Late frame isolation after switching on. script iOS/scripts/test-voble-media-parity.sh.
- Real. Android GATT Meet the Platform fixture: Packet, old client fallback, low MTU To fall back,
  Notification failure recovery, reconnect removal ability, control indication Boundaries; certainty 20 ms Audio Production/
  40 ms No lost transmission of completed models 100 Frame and reduce the number of notifications.
- The above is protocol and software scheduling verification and does not represent true BLE Connection intervals, wireless drop packets or carrier source sound quality acceptance.

This extension only affects Android/iOS BLE media encapsulation;HTTP/POSTtheRelay and U30Air Agent The interface is unchanged.

Installation and Full Check Record:
- iOS Ultimately build-for-testing The success,codesign Verification pass; production media parity Script and Original 12 the item
  Recovery/Media coordinated regression and identity isolation were performed through.XCTest For compilation to pass, no emulator to execute pass is declared.
- Android Kit first in Old Gateway Lifecycle fixture Due to Air JSON / Not provided GATT instance while interrupted;
  fixture By real agreement. `{}` The body and GATT Then the item is re-run. The core that was passed/Audio Bridge/
  Cloud Testing and APK Build, plus fill up later through. owned-dialthepure-localthemanifest The check-in,
  Covers the full original checklist. Added GATT Envelope/Swallow/Control boundary tests are also performed to pass.
- After confirming that Android is idle,iPhone Cover installation successfully, installation UUID
  29766ED6-72E1-44BA-88D0-EF89855ACF18, Database serial number 3528.
- Redmi Standalone Debug Cover installation successfully;SHA-256
  409b9bf0d319ea28467ae61560c3499a9d7a4de958159e0460dd744621dd0049.
- Retain original pairing; not posted Release/TestFlight, Not deployed Worker. Next user manual review,
  Nuke batched_notificationstheAndroid dropped_frames With actual announcements listening sense, not automatically initiate phone calls.

## Check the real machine:2026-11-14 17:24:50–17:25:16（UTC+8）

User calls out manually, double-ended synchronization read persistent log; no audio recorded. Call generations 9.
- Android 17:24:51.618: receive_only=true, notification_batch=true.
- iPhone 17:25:14.595 The last media sample:received=474, notifications=412, 
  batched_notifications=62; The agreement and the actual agreement are in effect.
- From the same sample:replay=0, late=0, invalid=0, skipped=6, concealed=133, 
  capture_buffers=0, input_format=recvonly.iPhone By itself dropped_frames=0
  Can't be used as a full link without frames;concealed Indicates that the sequence gap still needs to be compensated.
- Android 17:25:15.284 Ending:downlink_frames=517, uplink_frames=0, 
  dropped_frames=148Here it is. dropped_frames is the frame count not accepted by the application send queue during the term,
  Not a direct measurement of Bluetooth air drop rate.iPhone Last sample before closing, can not be simply subtracted by the total
  Come to claim the remaining frames are lost in the wireless link.
- iPhone Normal ended/release audio; this paragraph does not active, No early access or microphones.

Conclusion: The package actually took effect, but did not address the persistent lack of frames in the early media.
Next step needs to be tested Android Notification of completion cadence, queue/callback state and only downlink connection parameters; simply expand
iPhone Buffering cannot refill Android discarded samples. This window has no official media samples.
Early days/Quantitative contrast of connexion quality.
Desensitization Event Record:/tmp/airsim-voble-livecheck/20261114-172308/events.jsonl.

## Send bottleneck sub-division diagnosis (follow-up optimization, new test yet)

The first two quality changes have not eliminated persistent frame loss. 100 ms The entry period is unchanged,
Increase read-only boundary statistics and avoid continuing to expand buffers when evidence is lacking:
- attempts/accepted/queue_full/not_subscribed/previous_failure/send_rejected Distinguish Denial Positions.
- callbacks/callback_errors/last_statusReturn to Average/Maximum time consuming and over 40 ms Number of times distinguish platform
  Failure with slow callbacks; logs about each 2 Once a second, the end has a final snapshot, no key, number, audio content.
- GATT Directed test validation queue full with callback error is not confused; gateway lifecycle regression passes,Standalone
  The build passed, confirming that the redmi has covered installation after idle and booted up.iPhone Unchanged.
- New round of grabs:/tmp/airsim-voble-livecheck/20261114-181613/events.jsonl.

The realization continues to follow Android Official onNotificationSent Constraint: Received the last notification and sent
Next notice, can not cover up the swallowing bottleneck with unbounded concurrent notice.
Reference:https://developer.android.com/reference/android/bluetooth/BluetoothGattServerCallback#onNotificationSent(android.bluetooth.BluetoothDevice,int)
No new root cause conclusions or claims improvement in hearing; user manual reproduction on diagnostic version is required.

## Diagnostic Tests:18:16:56–18:17:19（UTC+8）with the next round of directional experiments

User manual testing, call generation 11; On the section“Still to be tested”Status updated in this section.
- Android Consultation receive_only=truethenotification_batch=true.
- Ultimately attempts=2271theaccepted=382thequeue_full=1889; not_subscribedthe
  previous_failurethesend_rejectedthecallback_errors All of them 0.
- callbacks=336, Average 39 ms, Longest 519 ms, More than 40 ms Total 26 second; in the process
  Recurring about 500 ms Pause. End downlink_frames=382thedropped_frames=97theuplink_frames=0.
- iPhone Last sample received=292thenotifications=258thebatched_notifications=34the
  concealed=70theskipped=1, replay/late/invalid All of them 0, capture_buffers=0.
  This sample is pre-ordered and cannot be deduced by the total of both ends.
- Evidence Locating to Notification Complete Callback Pause/Queue blocking, no platform rejection observed.
  Wireless environment or system power saving mechanism; let alone the log to determine a vendor implementation problem.

Next round only verify“Missing bidirectional activity on pure downside causes scheduling pauses”Assumption without expanding audio buffering:
- Certified start_early_media Requests can be brought early_media_keepalive_v1=true; Android via
  Original Call Identity/Subsequent,DIALINGReturn after early ability check. early_media_ready_keepalive_v1.
- iPhone Enabled only under that response 20 ms No-load encryption preservation, using existing AUDIO_UPLINK Features,
  streamID=2theAES-GCMThe early days nonce Derived call key, monotone sequence/timestamp.
  Empty plaintext + 16 Byte authentication tag, It does not contain audio, nor PCM Mute frames.
- Android is only negotiated receive-only session only accepts the stream; call identity a priori, capture permission,
  AEAD And replay, reconfirm streamID=2 And plaintext Empty. Will not decode, join PCM Queue or
  Write to Audio Bridge without increasing uplink_framesStatistics alone early_keepalives.
- iPhone Retention pre-connection prohibition enqueueCapturedPCM; Encryption is executed in serial media work queues.
  Skipping when flow control is not ready; up to one in processing/Pending package.Old task subject to session epoch
  Isolate, hang up/Connect/Replacement session cancellation, up to 120 seconds (does not extend original early media permissions).
- New iPhone + Old Android: Received early_media_ready_v1, Continue the original act of receiving without bonding.
  Old iPhone + New Android: No negotiation field, continue original response, do not accept early upside.
- Keep audio coding, batch notifications, queue capacity, on-off status and timing rules unchanged; no HTTP/POSTthe
  Worker Or U30Air Interface changes.

Return:Swift Real Media Code First“negotiated early keepalive never sent”Passed after failure;
Java CoreTests Failed to maintain effective maintenance after consultation. Cover missing consultation, mistaken identity,
Bad tagReplay and not empty/PCM Pack rejection, bridgeless uplink, hang-up stop, flow control bounded and formal call isolation.
Coordinaters verify old at the same time v1 New negotiation response. This still requires a new round of real machine test/Compensation Count
And subjective listening sense; automation by not equal to has eliminated carton.

The test is installed (18:26 UTC+8）: 
- Android Standalone Complete test.sh Withdrawal success, including CoretheGATT, audio bridge, cloud call,
  Gateway Lifecycle, Pure Local and Final APK manifest; Presence JDK The original native/final-field Warning.
- iOS Real Media paritythe8 The coordinator scene,5 Caller recovery and identity isolation;
  build-for-testing and codesign Validation was successful, not executed complete XCTest/Interface testing.
- Confirm Android Telecom After idle, both ends cover mounts successfully and starts, retaining pairing.
  iOS Installation UUID 6272C8A1-0DB8-4AEC-9DE5-39B8A93F0B3F, Database serial number 3536.
  APK SHA-256 a9d358587f3e04e68cd16f6df1e7d84fd79d7c9bce48093973b0f404cf6b1f97.
- New crawl directory /tmp/airsim-voble-livecheck/20261114-182616; Wait for the user to test manually.

## The fidelity machine results:18:28:11–18:29:37（UTC+8）

User Reply“ok”; Collected call times 13 Full Media Launch/Ending window, subjective hearing sensation is yet to be confirmed.
- Android: receive_only=truethenotification_batch=truetheearly_keepalive=true; 
  Final acceptance early_keepalives=3911, Proof that both end consultation and certification reception are in effect.
- Audio about 18:29:02 It started; before received=0 It should not be used as a network.
- Ultimately downlink_frames=1625thedropped_frames=77theuplink_frames=0.
  Application sender discard accounts for approximately processed frames 4.52%（77 / (1625+77)）, Up round about 20.25%
  （97 / (382+97)）This is a different time./Observation of call samples, non-controlled A/B Proof of cause and effect.
- Pullback average 15 msThe biggest 367 ms, More than 40 ms Total 65 times; platform rejection and error callbacks for 0.
  Initial approx 6 Callbacks for seconds audio are maximum 13 ms, It still comes after 193–367 ms Pause.
- iPhone Last Media Sample received=1619thenotifications=1442thebatched_notifications=177the
  concealed=76theskipped=6thereplay/late/invalid=0thecapture_buffers=0theinput_format=recvonly.
  Android Final sampling with iPhone The final sampling time is different and the wireless loss cannot be reduced.
- No. active; 18:29:36 Release audio normally. Leave microphone unplugged.

Conclusion: There is a clear improvement in this observation, but no pause is eliminated, and no formal voice quality can be claimed.
The first three rounds of queues, enveloping and preservation changes are not sufficient to complete acceptance, subsequent should shift to the live path/Scheduling Boundary Analysis,
No more guessing to continue expanding buffering or sending concurrency.
Code review finds GATT onCharacteristicWriteRequest In the GATT monitor Inside each upside package
Call BridgeLog.info; On debug Get log locks and turn on/Write/Close the file.
This poses a verifiable risk of obstruction, but current statistics in onNotificationSent Get monitor And then the timer,
Unable to distinguish platform late callback from application lock waiting. Next should be separated first callback entrythemonitor Wait and
notify API Time consuming before deciding whether to remove from the live lock/Aggregate Diagnostics I/OIt cannot be identified only as source code.
This Round 367 ms The root cause of the pause.

### User Audible Acceptance Supplement

2026-11-14, User feedback for the above-mentioned maintenance lab:“It already sounds smooth”.
So this round Redmi 9 ↔ iPhone Air the VoBLE Outcall operator early voice, subjective fluency acceptance passes.
Keep objective boundaries: this log is still discarded/Play compensation with the longest 367 ms Callback pauses, can't report
Zero frame loss; not proven all models, background/Lock screen, long call or weak signal scenarios are passed, and no use for
Early Media Window Replacement Regression Acceptance for Officially Connected Two-Way Calls. This confirmation does not trigger release or additional installation.
