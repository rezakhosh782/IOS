[تغییر جدید مسیر صدای مستقیم و نتیجه بررسی iTell](docs/direct-pstn-audio-fa.md)

# iTamas: automatic Wireless debugging pairing

Android 11 or newer. Shizuku does not need to be installed.

1. In iTamas open Settings > Call audio access > Direct setup. Tap Start pairing. Android 12+ opens the Wireless debugging page through its quick-settings route. Allow notifications if asked, then tap Start pairing again.
2. Enable Wireless debugging in Android Developer options and select Pair device with pairing code. **Keep that dialog open.**
3. Pull down the notification shade. Expand the iTamas notification and choose Enter pairing code. Submit the six-digit code there. Do not switch back to the app. Persian and Arabic digits are accepted.
4. iTamas discovers the local pairing address and port with mDNS, pairs, discovers the separate connection port, and starts the direct service. No manual IP or port is required.
   The connect service can appear a few seconds after pairing; iTamas retries discovery and connection for up to 20 seconds.
5. Pair the iPhone normally. For VoWLAN, keep both devices on the same local network and accept the Android default Phone role prompt.

After pairing, the saved iTamas Bluetooth credentials are reused when the radio returns; the Bluetooth connection should recover without starting the pairing flow again. Reconnect retries stop while the GATT link is connected or authenticating so a second attempt cannot replace the active link. Keep Wireless debugging enabled while using direct mode. After reboot, re-enable it. If Android has removed iTamas from its paired wireless-debugging devices, pair again. The pairing notification stays available until pairing is cancelled or the audio bridge starts.

Android logs now include the negotiated BLE MTU when media starts. A connected call without a negotiated MTU can accept call control but fail to carry audio; confirm that the media-start record reports a negotiated value rather than the default 23 before treating audio as connected.

## Diagnostic changes

The direct helper now runs a main Looper and handles socket operations on a worker. Local RPC calls invoke the shared privileged service directly, preserving sanitized failure type and source location instead of hiding every cause behind IllegalStateException. Audio startup waits up to 500 ms for the system recording/playback states to settle. A failed PSTN-redirection attempt now records a sanitized phase and error code before trying the legacy route. Underlying vendor audio restrictions still require device verification.

The latest attached log showed ADB pairing succeed, an immediate refused connect, and a later shell bridge connection with UID 2000. That confirms the no-Shizuku control channel came up. The call-audio failure was separate: both PSTN redirection and the legacy capture path failed to enter recording state, so the PCM handshake ended before READY. See [docs/direct-pstn-audio-fa.md](docs/direct-pstn-audio-fa.md) for the exact log reading and verification boundary.

The provided BLE GeneralSecurityException cannot identify the precise cause. New logs distinguish stale challenges, expired challenges, mismatched SAS and mismatched reconnect keys. Authentication is not bypassed or automatically reset.

## VoWLAN comparison with original AirSIM 0.9.8.25

Confirmed mismatch: iOS emitted X-iTamas-VoWLAN-* while Android read x-airsim-vowlan-*. Restored original protocol header names across callers and accepted the renamed aliases on Android through the same signature/time/replay checks. The UI remains iTamas.

Restored the original AirSIMPair/v1: pairing key-derivation domain on Android/iOS. Android additionally accepts the prior iTamasPair/v1: encrypted registration after validating its AES-GCM tag. Restored the original default-Phone-role advertising gate. Existing SMS and watch encryption domains were not rotated. Audio wire markers, ports, and VoBLE cryptographic domain match the original.

## Validation

Full Android Java compile: passed. JVM tests cover Persian/Arabic code input; original and renamed signed headers; tamper/expired signature rejection; both encrypted pairing domains; replay rejection; X25519 compatibility; and Phone role gate. No Android/iPhone hardware or Xcode is available here; actual notification pairing and two-way PCM audio must still be verified on devices.
