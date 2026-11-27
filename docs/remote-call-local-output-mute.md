# Android native mute after remote call takeover (candidate build 86)

Android Standalone/Bridge Release Candidate `0.9.7.1 (86)`. No changes to iOS, Relay protocol, pairing credentials or PCM codecs. No installation, no release, no code submission; real-time call acceptance is required.

## Trigger conditions

Request a local call output mute to an authorized Shizuku only if the following conditions hold:

There is currently only one non-stop native Telecom call.
- The certified remote control confirms that the Android call ID and that the PCM session is ready.
- The status is dialed, on or on; preparing incoming media does not represent an answer.

VoWLAN is confirmed via DirectCallOwnership’s control/media lease. VoBLE uses the currently confirmed Android call ID and media session, Standalone Cloud is bound by the androidID in the session. Bluetooth pairing only, HTTP success, or cloud online are not muted. The old AVF Cloud does not automatically mute when there is no precise media identity;`remote_silent` Still controls notification presentation, but no longer authorizes mute all calls separately.

## Mute and Recovery

Multiplexing the Shizuku shell/root identity `AudioManager.STREAM_VOICE_CALL` Output control, save initial mute flag and volume, read back after operation. No microphone mute is invoked, no PCM/AudioTrack gain is modified, no system audio service is turned off or auto hang up.

Media release, end of call, native state enters DISCONNECTING, another unclosed call or InCallService is destroyed. Phones that have been muted remain initially muted; they do not force the user to cancel their previous mute. Old policy refreshes queued after service is destroyed cannot be re-muteed.

The VoBLE audio pump encounters an EOF/Exception, only releases the media owner who has failed, even if GATT control is still online. Cleanup executes in the control queue and checks the object identity, old session delay callbacks cannot stop new sessions.

The gateway exits the shared lifecycle lock with the media release. Exit marks destroy and release the current media. TCP handshakes that are completed after exiting will be closed, and no media can be registered again; queued call status events must also be confirmed under the media lock `ready()`It is not possible to resurrect ownership of the PCM.

## Diagnosis

Multiplex “Debug Diagnostics → Save Audio Watchdog TXT.” Mute and recovery completion results are written to the local rotation VERBOSE log, even if the normal Debug is closed. Authorizations are not ready queue intent, vendor interface rejection or readback failure are not muted success. Limited Watchdog review and recovery retry remain.

`acoustic_check=unavailable` Indicates that the log can only prove the system mute state, not the physical lobe/speaker silent. No actual bidirectional speech acceptance can be substituted with build, JVM test or OS flag.

## Validation

New `RemoteCallMuteLifecycleTests` Run real  InCallService, Media Identity Registration and Mute Controller, Replace Only  Android OS/Binder/Event report boundary. Cover normal phone is not muted, takeover and disconnect recovery of three media links in two notification modes, missed incoming calls, second calls,DISCONNECTING, Service destruction, queueing old callbacks, and real  TCP After shaking hands  EOF Bluetooth recovery. Original mute failure, original volume recovery, manufacturer call timeout,PCM Two-way codec and queue tests continue to run.

`VoBLEGatewayMuteLifecycleTests` Run the production gateway’s media start/state release/exit method directly, replace the Android Service shell with a real TCP handshake, reproduce and override “handshake complete after exit” and “queue state rebinding after failure.” Both important risks identified by read-only review are fixed accordingly; acoustics, OEM routing, and full implementations of older Watchdog still do not replace on-device validation with this review.

The physical device needs to check the dial-up/receiving of three links, Android native no call playback, iPhone bidirectional sound still normal, hang up/disconnect recovery, and a new normal Android phone can be used normally. No real number can be automatically dialed instead of user operation.

Local validation for this round:`sh android-standalone/test.sh` Complete pass, 13 new call lifecycle scenarios and 2 real gateway concurrent scenarios; Android 29–35 SMS compatibility, legacy API check, PCM bridge and other original tests passed. Both Standalone and AVF Bridge debug APKs are built and signed, Manifest version is `0.9.7.1 (86)`Minimum API 29. Builds still have Android API deprecation and toolchain prompts, no build errors.

Products:

- Standalone: `android-standalone/build/android/iTamas-Android-Standalone-debug.apk`; SHA-256 `d1462571794e50b0d1df368786aee5a4375ce73eb506d7d7536922fc82e07f6d`. 
- AVF Bridge: `android/phone-control-app/build/android/iTamas-debug.apk`; SHA-256 `03f58a535a5fe9d664040bb9f326c4dfe9cac75f033712a0781c9e8e46c4fd13`. 

Test record:`/tmp/airsim-remote-mute-86-final-tests.log`, `/tmp/airsim-remote-mute-86-bridge-build.log`No installation overwritten, no real call or text message performed, no production Relay deployed again.
