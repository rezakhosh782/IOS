# VoBLE Interface Blocking and Lock Screen Recovery (iOS Candidate 88)

## Code evidence

- CoreBluetooth callback queue was originally the main queue. Scanning the callback in the main queue alone is not enough to explain the cardton; previously pairing also performed Curve25519/HKDF and synchronized Keychain operations directly, media layer by serial codec queue `sync` Wait.
- After cutting from HTTP mode to Bluetooth,`eventStreamSupported` It may still be true. The BLE branch does not have the actual wait for HTTP long polling, but it continues a 100ms loop, writing the Published status each time and requesting a refresh of the real-time activity.
- The CBPeripheral returned by the system was dropped; the connection did not turn on iOS 17+ autoreconnect. Native reconnection still applies an 8 second foreground timeout, and after hibernation may cancel the connection that is still waiting for.

These are gaps in the proof of code and regression tests, not the full Instruments comparison.

## Fixing the border

- CoreBluetooth objects continue to be managed by MainActor, avoiding cross-queue access and isolation assertions from existing main threads. Pairing key negotiation and Keychain read/write are performed by independent actors; pairing messages are ordered and up to 16 pending, connection revision prevents late-to-result modification of new connections. Deleting uses the same actor as save, avoiding old save overwriting deletion.
- Codec and decryption no longer block the main thread synchronously; Diagnose read cache, play up to 3 frames prefetch. Up to 8 frames for uplink encoding and pending release, up to 64 pending shards on the downside, all kinds of work remain single-task and discard old completion callbacks by session epoch.
- Explicit Bluetooth mode no longer runs HTTP Agent polling, shown by Bluetooth event update; discards old HTTP polling flag when walking BLE in automatic mode, avoids waiting high frequency loop. Repeated status assignment de-heavy.
- iOS 17+ requests automatic system reconnection; background and native reconnection do not trigger the front-end connection timeout. Recover objects sent back by the system, rediscover services, subscribe, authenticate, read current device information, and do not use historical SIM information or old online cache as verification.
- Authorized background startup can recreate the same restoration identifier’s central manager, not triggering first authorization in the background. No mute audio preservation, Relay dependency or modification of BLE protocol and key format were added.

## Validation and Limitation

Full iOS test 156/156 with 5 real media codec regressions, background timeouts, explicit BLE event driver and pairing credentials I/O not in the main thread test.
- Media Regression reproduces the old implementation blocking main thread, infinite encoding queue, old session audio into new session, and then validates the fix.
- Credentials Save/Remove Bid found by independent code review were fixed and reviewed.
- iOS 0.9.7(88) signed Release was built successfully, data is retained to the user’s iPhone Air. The device app list confirms build 88, the main app and real-time active extension are present after startup processes; this only proves that installation and startup are not equivalent to lock screen Bluetooth acceptance.
- Lock screen long-time connection and switching page fluency still need to be tested on the same physical device. System forced exit, Bluetooth shutdown, and out of wireless range is not background recovery guarantee.
- Android Reconnect protocol has a potential out-of-step window for ”Android commits new key first, iOS has not received ready confirmation”; this round does not change the protocol and requires a separate design for compatible commit/recovery mechanism.
- Samsung VoWLAN audio still has the issue of sounding yet to be solved, see [Independent Acceptance Record](samsung-cellular-output-mute.md).This round does not treat strategy readback success as a physical mute success.

Reference:[Apple Bluetooth Background and Status Recovery](https://developer.apple.com/library/archive/documentation/NetworkingInternetWeb/Conceptual/CoreBluetooth_concepts/CoreBluetoothBackgroundProcessingForIOSApps/PerformingTasksWhileYourAppIsInTheBackground.html), [System Reconnect Option](https://developer.apple.com/documentation/corebluetooth/cbconnectperipheraloptionenableautoreconnect). 
