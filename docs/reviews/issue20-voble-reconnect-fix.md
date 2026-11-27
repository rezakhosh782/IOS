# VoBLE Break Line Recovery Repair with iPhone Headphone hang-up analysis

Dates:2026-11-05The Development Branch:`develop`; Modification based on `ead7bf8`.

This record undertakes [Issue #20 Judging](issue20-voble-reconnect-review.md).Repair only involves iOS/Android Client internal state without modification Relay HTTPtheU30Air Or AVF Agreement.

## Achieved

1. **P1 / Handshake Queue Release**: Notification release via synced handshake end Hub Occupancy, no longer dependent on possible mergers/Skipping asynchronous UI Status. Next device delay scheduling to avoid re-entry within a broken line callback. First scan does not end handshake; late events on other devices cannot release current device occupancy.
2. **P1 / Stage Timeout Recovery**: Front desk common connection 8 Seconds, Service Discovery and Certification 20 Second, the system automatically reconnects front desk 30 Second. Timeout, cancel the old connection, wait for the real disconnect. revisiontheperipheral With the stage, the old task cannot cancel the new connection. background does not force timed, pauses when waiting for the user to confirm the security code; re-timed after submitting the confirmation.ready Calls are not controlled by this timeout.
3. **P1 / GATT Life cycle cleanup**: Android close Proactively clean up all certified owners, subscriptions, queues, and notify the service to release the session with media. close exceptions do not skip cleanup; repeat close No duplication of notice.Old callbacks by generation Isolation, queuing certification by channel epoch Isolated and cannot restore old owner after closing. no line cleanup is submitted to terminated thread pool when service has been destroyed.
4. **P2 / Broadcast failure resumes**: openGattServer Return to empty/Throw an exception,addService Back false, Service add callback failure and broadcast start exception are all notified of the original limited number of withdrawal scheduling. 

## Automate Verification

- iOS All unit tests:506 Item Passed, Log `/tmp/airsim-issue20-full-ios.log`.
- Remount after restarting timeout, then run directional regression 78 Item, all pass, log `/tmp/airsim-issue20-final-ios.log`.
- New Hub The test to **B It is already A Queues during handshake** To reproduce the condition, verify the error-free disconnect,failed Tight scanning Can all advance B, And verify A Late events not released B. Compared to the interim test at the time of review, avoid“Rediscovery A Preceding B, Legally turn on a new handshake”The ambiguity.
- Android `phone-control-app/test.sh` By including GATT Life cycle test of real class with bluetooth pile.
- Android `test-gateway-lifecycle.sh` By, including failure PCM Handshake, late handshake after destruction, and disconnected callback after destruction.
- Android Standalone Debug Build and pre-33 Java API Checked through. No device installed, no real calls initiated, no posted.

These are analog states, synthesis PCM and build validation that does not equal real RF Link long time stability acceptance.

## iPhone Bluetooth Headsets: What to confirm at the moment

The user has confirmed that the headset is connected at iPhone.Not confirmed if the system Bluetooth settings are displayed after hanging up“Not connected”, or just call audio routing quits. so system failure cannot be asserted nor ruled out App The effect of audio session switching on the headset.

Source code path:

- `VoBLEAudioEngine.stop()` Stop the audio engine, empty the media state; only App Active session by yourself setActive(false).CallKit Managed sessions are deactivated by the system.
- `VoBLEGATTMediaTransport.stop(identity:)` Only end the current call media, no request to disconnect the headset, and no stop the entire Bluetooth manager.
- VoBLE Use of call HFP Enter/Output. After end of call HFP Routing quits disconnected from the headset device is not the same thing.
- If background mute audio is enabled, hang up `BackgroundStandbyController.resumeAfterCall()` Cut to playback/mixWithOthers. This additional category switch is a factor that requires real-time control, and there is no evidence that it causes physical disconnection.
- Undiscovered VoBLE The hang-up path calls codes for headphones to unpair, turn off system Bluetooth, or disconnect by earphone identity.

Apple Documentation notes [allowBluetoothHFP](https://developer.apple.com/documentation/avfaudio/avaudiosession/categoryoptions-swift.struct/allowbluetoothhfp) Make HFP The device is available as an audio input;[Audio Routing Change Notification](https://developer.apple.com/documentation/avfaudio/responding-to-audio-route-changes) Provides change cause with prior routing.Route notification itself is not system bluetooth ACL Full evidence of connection status.

## Diagnosis that has been supplemented

Only in the existing Verbose Save when switch is on; no auto uploads or audio recordings are added.

- `audio-route / route_changed`: Output port type, input type, cause code, before and after snapshot when system notification arrives,categorythemodetheoptions, Avoid switching asynchronously after reading another route.
- `voble / audio_release`: On release App/CallKit Audio session attribution and output port type.
- `bluetooth / handshake_timeout`: Timeout Phase and Connection revision.
- No new headset name, device identity,MAC Or audio content acquisition.

## Real Machine Acceptance List

1. Idle, lock screen, back to front desk after pairing is done; confirm VoBLE It can be restored without long periods of time in certification.
2. Discover at the Service/Leave Android out of range and come back, or turn Android Bluetooth enabled; confirm recovery and no clear pairing required.
3. Known devices A The device when the handshake fails B still able to connect;A Late events cannot affect B.
4. iPhone Manually after connecting the headset VoBLE call, hung up by native and opposite end respectively; record hang up time, and check iOS Headset connection status in settings. Then play music manually to check if media still walks the headset.
5. Contrast Close/Open backstage silent maintenance, front desk/Lock screen hangs up. Export the same window Verbose Log, associate CallKit deactivatedtheaudio_releasetheroute_changed.
6. If the setting does change“Not connected”, Get further headphone model,iOS Version and system Bluetooth diagnosis;App End of oldDeviceUnavailable Physical disconnection cannot be determined.

Current Conclusion:4 Item source bug fixed and automated verification completed; Headset problem is located to session that needs to be distinguished/Route boundary, not yet real-time recurrence or confirmed root cause.
