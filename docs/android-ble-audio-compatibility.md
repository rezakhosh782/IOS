# Android pairing and audio compatibility fixes (candidate build 87)

## Scope and Evidence

2026-10-16 (Asia/Shanghai) Feedback involves a variety of issues and cannot be classified as faults of the same model:

- screenshot of Vivo Y53s:`XDH KeyPairGenerator not available`. The old implementation relies on XDH; Android officially lists support from API 33. After removing the XDH Provider for desktop JVM, the real pair code reproduces the same exception.
- One plus 12 screenshots: The Bluetooth feature is not complete after the device is found. Code confirms that Android broadcasts before asynchronous service registration is completed; iOS lacks service failure recovery. But the screenshot itself cannot prove which feature is missing.
- User feedback for Xiaomi 15 Pro/HyperOS 4/Android 17, OnePlus 12/ColorOS 16/Android 16, OnePlus 13/Android 16, and Samsung Fold8, silent or dual-ended sound with iPhone 15 Pro Max/17 Pro Max: Still need corresponding model log and real two-way call confirmation, not marked as live-fit pass.

## Refer to Open Source Implementation

1. [Bouncy Castle X25519 (fixed 1.84)](https://github.com/bcgit/bc-java/blob/r1rv84/core/src/main/java/org/bouncycastle/crypto/params/X25519PrivateKeyParameters.java):In packaged lightweight X25519, does not register or replace the System Provider. Keep old pairings with existing 32-byte original key, HKDF, SAS and AES-GCM formats. Deny all-zero sharing secrets.
2. [Google VR180 GATT server](https://github.com/google/vr180/blob/master/java/com/google/vr180/communication/bluetooth/gatt/BluetoothGattServerHelper.java):Refer to `onServiceAdded` Complete the boundary as asynchronous operation; not copy other examples as-is into the project.
3. [scrcpy AudioDirectCapture](https://github.com/Genymobile/scrcpy/blob/master/server/src/main/java/com/genymobile/scrcpy/audio/AudioDirectCapture.java), [Audio Source](https://github.com/Genymobile/scrcpy/blob/master/server/src/main/java/com/genymobile/scrcpy/audio/AudioSource.java):Reference acquisition initialization checks, source distinctions and failure processing. Normal playback capture is not equivalent to bidirectional cellular audio injection; no copy microphone/REMOTE_SUBMIX fallback, and no scrcpy device compatibility as an iTamas adaptation conclusion.
4. [Android Service Registration Instructions](https://developer.android.com/reference/android/bluetooth/BluetoothGattServer#addService(android.bluetooth.BluetoothGattService)), [Apple Service Failure Callback](https://developer.apple.com/documentation/corebluetooth/cbperipheraldelegate/peripheral(_:didmodifyservices:)), [Android XDH support version](https://developer.android.com/reference/java/security/KeyPairGenerator). 

## Behavioral changes

- Android broadcast only after GATT service registration success; retry after registration/broadcast failure cleanup. Late callback for service sub-isolated shutdown instances. Automatic test run real GATT service class, frame stand-in only replaces Bluetooth hardware boundaries.
- iOS discards old features, old authentication status, and subscription when service lapses, rediscovers and authenticates; check UUIDs and read/notify capabilities for required features. Retry twice at most to show missing specific channels, not ignoring authentication requirements.
- PCM READY maintains the original message, but delays it to AudioRecord/AudioTrack initialization and starts successfully. Initialization fails without READY. Uplink vendor tag no longer automatically counts as actual route verified.
- Reset PCM audio stats per phone call, avoid inheriting non-zero spikes from previous call. Distinguish `not_observed`, `all_zero`, `observed`; the latter only represents over-zero sampling received and cannot prove speech clarity or physical dictum mute.
- PCM Fixed Field Summary via Shizuku Status Query/Call Watchdog into an existing bounded VERBOSE TXT. Whitelist retains only event, initialization, sample byte/peak and route validation status; does not contain audio, number, key or arbitrary exception text. Normal Debug is closed with diagnostics; no Relay queries are added.
- iOS local audio presentation also requires the engine to be ready with PCM transport, failing to show existing audio errors without claiming the link is connected.

## Acceptance boundaries

There is no new cross-model HAL injection capability and no commitment to bypass all system audio restrictions with Shizuku alone. Watchdog still only checks the system mute flag,`acoustic_check=unavailable` Keeps the same. No auto-hanging due to pure zero PCM (possibly normal mute), no transcribing microphone due to unauthenticated routing, no global mute unrelated calls.

Record the app build number, system version, VoWLAN/VoBLE/Cloud mode on each affected device and make a two-way call for about 10 seconds to export VERBOSE TXT from Android status page. Contrast `pcm_initialized`, `pcm_capture`, `pcm_route`, Up and down byte/peak, mute request/restore records, then decide if you need a dedicated route repair. No phone number or voice content required.

Dependency fixed for bcprov-jdk15to18 1.84, download SHA-256 check fixed in `crypto-dependency.sh`;The license is distributed with APK raw resources and supports packaging of all dex. Real-machine installation, production deployment, commit push and public release are not automatically implemented in this code fix.

## This Validation (2026-10-16)

- iOS emulator full test: 148 passes, 0 fails, 0 skips, including re-certification after service failure, isolation from old UUID subscription error. Retry success after early emulator test service exception, whichever is the final result.
- `sh android-standalone/test.sh` Complete Pass: Includes true matchmaking code for systemless XDH, GATT Asynchronous Lifecycle, PCM Evidence and Privacy, Watchdog, Silent Lifecycle, and 55 checks for native PCM.
- Standalone Debug APK: 0.9.7.1(87), minimum API 29, signature verification pass, includes X25519 dependencies and licenses. It is a test candidate, not a public release.
- iOS Signature Release build: 0.9.7(87), deep signature check passed; native development signature/sandbox push configuration, does not mean TestFlight has been uploaded.
- `git diff --check` Pass. No access to affected Android models and no real dial, acoustic mute or two-way audio quality acceptance of those models is performed.
