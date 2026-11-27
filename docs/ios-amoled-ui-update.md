# iOS interface, Bluetooth QR and call handling update

This version includes the previous AMOLED changes and the following revision.

## Interface

- Redesigned Recent rows with contact avatars, direction icons, missed-call colour, grouped counts, native detail navigation, and separate call/detail actions. Search matches names and numbers. List changes animate unless Reduce Motion is enabled.
- Refined Call Details with a large contact avatar, Call/Message/Copy actions, localised dates, SIM information and call history. Removed duplicate SIM information and duplicate appearance callbacks.
- Replaced Exhale with Call. Removed number-allocation/location labels from Recent, Call Details and the incoming/active call screen. The unwanted Xinjiang label is also filtered in the remaining legacy lookup helper. Allocation data is never presented as a caller's location.
- Incoming calls have more generous portrait spacing, native accept/decline controls, and a simpler caller identity section. CallKit continues to own system incoming-call presentation and audio activation.
- The dialer shows green Online text for the selected authenticated Bluetooth link and red Offline when disconnected, with Persian translations.

## Settings and language

- Descriptions in Call and Text are plain explanatory text, with longer descriptions and no custom bubbles.
- Removed Understanding Pure Local Mode and the long Forget confirmation description.
- Added subtitles to the home categories. Add a Device opens Bluetooth Pairing directly.
- Stored language is updated before view invalidation. The presentation tree is rebuilt on language changes without recreating AppModel, audio or transport owners; this also clears native cached labels and menus when switching back to English.
- Reworked Persian wording, removed accidental repeated-word translations, localised settings labels, and isolated Latin terms/numeric arguments in mixed-direction labels. Stored messages and protocol data are not rewritten.
- Removed automatic first-connection and release-note covers on initial launch. System permissions remain controlled by iOS.

## Single-scan Bluetooth connection — install both updated apps

Android now includes a random 256-bit optical token in its Bluetooth QR, valid for two minutes. A proof authenticated with that token binds the QR to the ECDH pairing key and current challenge. iOS verifies the identity, peripheral, expiry and proof, then confirms the same handshake automatically. Selecting the discovered device or manually comparing codes is unnecessary for the updated QR flow. The token is not transmitted over Bluetooth, persisted in preferences or printed in logs.

The Android sources in this archive must be rebuilt and installed as well as the iOS sources. Older Android builds retain the existing code-confirmation fallback. Existing paired devices continue authenticated reconnect. OS-controlled Bluetooth/camera permissions cannot be suppressed by the app. Invalid/expired/mismatched QR proof fails rather than silently granting trust.

## Dynamic Island

The activity store observes ended/dismissed activities and changes to activity authorization, reconciling against the latest desired state while creation is permitted. Foreground startup/return continues to restore the standby activity. It does not alter call/audio ownership.

iOS controls Dynamic Island display. A Live Activity normally has an eight-hour active limit, and background execution, user dismissal, disabled permissions or system decisions can prevent immediate recreation. Permanent visibility cannot be guaranteed. See Apple's ActivityKit documentation: https://developer.apple.com/documentation/activitykit/displaying-live-data-with-live-activities

## Reopen reminder

A single local reminder is scheduled 15 seconds after the scene enters the background. Returning to the app cancels pending and delivered copies, including a registration race. Tapping it uses the normal notification launch and does not open a fake incoming call. The English/Persian message asks the user to reopen iTamas to keep receiving calls and messages.

Force-quit itself does not provide a reliable execution callback. This is a background-transition reminder, not detection of the exact moment a user force-quits. Notification permission, Focus and system notification settings affect display.

## Accept-call protection

The in-app answer path stops ringtone playback without deactivating the shared call audio session. If Android's authenticated ACTIVE/HELD event for the same call, generation and UUID arrives before a late failed answer acknowledgement, the coordinator preserves that connected call rather than surfacing a failure to CallKit. A successful late acknowledgement also cannot regress ACTIVE back to CONNECTING. A genuine unconfirmed failure still reports an error; this does not redial or send reject/end as a fallback.

This addresses a concrete race found during review. The reported carrier/network-unavailable symptom has not been reproduced on the user's devices, so its exact cause and resolution still require a two-device test and, if it persists, the exact error/log.

## Validation

- All changed/new Swift and Java files passed syntax parsing.
- VoBLEQRTrustTests: ten checks passed, covering token size/expiry, stable refresh, proof byte layout, challenge/key binding, expiry rejection, rotation, redaction and malformed keys. The production pairing manager was compiled and executed on the JVM using ECJ in Java 17 mode.
- Targeted source checks passed for removed onboarding/help, plain descriptions, direct Bluetooth Add route, status translations and absence of allocation labels from active calls.
- Added two iOS regression tests for confirmed-active versus unconfirmed failed answer acknowledgements. Updated legacy location-display expectations. These Swift tests were not executed here.
- The broad existing Android test command ran several preliminary suites, then stopped because this environment lacks javap; it is not reported as a full-suite pass.
- No Xcode, Apple SDK, simulator or physical iPhone is available in this environment. No iOS type-check/build, IPA, physical Bluetooth/camera test, notification-delivery test or carrier-call test was performed. The UI is an adaptation using native controls; exact parity with all iOS 27 screens/animations is not asserted.

Recommended device checks: first launch without intro; Persian-English-Persian switching in every tab; QR from the newly installed Android build; incoming Bluetooth Accept with two-way audio; Recents and SIM choices; background reminder and tap-to-open; Dynamic Island after a return from background. Some legacy UI tests still target removed Settings pages and need their acceptance flow updated.
