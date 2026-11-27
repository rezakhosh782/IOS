# Operator Voice Before Connecting: Client and U30 Air Connection Contract

The user is asked to hear the voice before the real operator is connected, keep it unconnected and do not time in advance. The user has explicitly authorized the notification of the U30Air thread co-device; this thread is responsible for Agent, Gateway and Audio source. This thread only changes the iTamas client.

## The state that cannot be confused

- `EARLYMEDIA` It is a downlink media indication, not a reason for rejection, nor is it equal to active.
- Only the real active of the current device/current call enters the two-way call, initiates the on-off timing.
- ended: Stops early audio, waits and interfaces as defined; cannot wait for announcements to finish before consuming the final state.
- The device only supports the old protocol, does not turn on unauthorized PCM, and does not cut to Relay redial.

## Control interface

Multiplexing the authentication GET of the paired agent `/api/calls/early-media?call_id=<backend ID>`3 second timeout, new request nonce; server does not accept other media addresses.

| Response | Client Behavior |
| --- | --- |
| 200 + valid signature grant | Start or renew to receive audio only |
| 202 | Media not ready early on this call, continue after 2 seconds |
| 404 / 409 / 501 | No support, stop this detection, keep the original behavior |
| 400 / 401 / 403 / 410 or invalid grant | Stop Early Media; Don’t Fake Call Ends accordingly |
| Network Error / Other 5xx | Fail up to 3 times in a row and then stop; do not repeat the dial |

Talk single round uses a monotone clock for a total of 120 seconds. Calls are closed, replaced, and task cancelled immediately exit; CallKit stops negotiating when audio is disabled, re-activates and negotiates the same call again without sending dials.

the 200’s `EarlyMediaGrant` With [Original Client Protocol](2026-11-03-u30-r18-client-call-safety.md) Consistent: Version 1, clear agent / backend call / session, validity within 30 seconds,`early_media`, `recvonly`, `s16le-8000-mono`, use the pairing key and this nonce verification `AIRSIM-EARLY-MEDIA1` proof. 

## PCM and lease renewal

The original PCM port uses standalone `AIRSIMEM1` Signature handshake; can’t send PCM before confirmation, can’t downgrade to two-way handshake. Server replies `AIRSIMREADY`, then stream for 8 kHz mono s16le bytes.

- Client does not request microphone permissions, does not create input node/tap; transport layer rejects sendPCM. Device side must also reject client uplink data after handshake.
- Renewal of the same paired identity/call GET maintains session_id, returns a new expiration date, and the device side synchronizes the extension of the PCM session lease. Client renews about 8 seconds before expiration, and the session does not rebuild the player.
- New authorizations update thread-safe handshake status at the same time, use the latest expiration date when TCP reconnects; refuse to return authorization to old expiration or other session. Stop old early playback immediately when renewal returns 202 and wait for new authorization.
- If a new session_id is returned, the client closes the old connection and re-shakes the old authorization, not using the new session.
- Clients have separate expiration tasks, renewal requests are pending and cannot cross the last valid authorization. The device side also has to close early channels when they expire, live active, ended or identity revoked.
- Stops local wait tone when the first valid PCM frame arrives. Receiving grant or ACK does not itself prove that an announcement has been heard and does not simulate carrier voice.

## iPhone interface and time

The callout is not connected. The callout is not connected. When the early PCM is received, it shows ”Operator Voice · Not connected”, only the reception status is distinguished by blue. This stage retains speaker and hang-up, does not show recording, mute/DTMF, and on time. Only real active starts timing, the first active observation moment is used as the starting point for this UI time.

Undo the early session after real active, start a two-way call along the original permissions and CallKit audio path; old early tasks must not stop new call audio.

## Validation and Status

The client passed 40 iOS emulator tests in the first round, including 6 early media tests: delay-ready, same session renewal, 120 second cap, unsupported end, late authorization, number of failures, expired authorization, nonce/identity/direction signature verification. Real loopback TCP test completes iTamasEM1 → iTamasREADY → Downlink PCM and confirms that calling sendPCM does not generate uplink data. Also covers call timing, active start, repeat active do not reset, and ended cleanup.

The above is simulator and synthetic PCM validation, not operator sound acceptance. Device side is being implemented independently; production capacity should still be turned off without real evidence before connection.

2026-11-03 The iPhone Air is installed from 0.9.8 (159) overlay to 0.9.8(160) without uninstalling the old app, and successfully started; devicectl query installation version is 160. Device-side installation is performed by U30Air thread, status can be seen in subsequent records. Real dialing, rejection, normal reception, announcements more than 30 seconds, active hang-up, and switching next pass are all subject to separate acceptance; no commitment to have carrier announcements for each rejection. R18 continues to suspend posting.

## Client Candidate 160

- Final emulator regression: 41 passes, including new authorization for TCP reconnection after renewal, CallKit audio pause/recovery without redial, no pre-timer. Log `/tmp/airsim-early-media-renewal-tests.log`. 
- 50 Production Call Strategy Assertions By:`python3 scripts/tests/r18-call-safety/run.py`. 
- iPhone arm64 Debug 0.9.8(160) build successfully, master app and extension signature depth check passed. Logs `/tmp/airsim-early-media-build160-final.log`.Overlaid to install iPhone Air and boot, not yet submitted or published.
- Installable package:`/Users/kyle/Library/Caches/iTamas/iPhone153/DerivedData/Build/Products/Debug-iphoneos/iTamas.app`. 
- The main executable file SHA-256:`c358ccca8195367c4c66e5e8d1b64cc06702ef7820184ec205f2d6b2256ea522`. 
- Debug implement dynamic library SHA-256:`bf3e4660342fc87fd9cf18f11704fd7ad6d9ffcfcc7f85197725071cc5339a5f`. 

The temporary trial scheme prepared by the device thread is turned off by default; after explicitly enabled, return to wait, and then only for one minute for the currently paired callout authorization dialed out manually by the user. U30Air Thread final handover is provided; this thread does not modify or operate the end.

Device-side candidates have been delivered, Go race/vet, 29 Node tests, Isolated Agent race/vet, and two ARM64 static builds passed; this thread only read-checks candidate summaries and validation records. Agent SHA-256 is `7e8ad32fee0ec488202afc035ddc3cf9f39770306b4be482c4274c006b02c372`the gateway to SHA-256 `68500ee0b69cd7d492698132aa1da859eb703ad83b2ed5230ae6760fedab22da`.Commands, Single Call Temporary Permissions and Recovery Steps [U30Air Device Side Handover](</Users/kyle/codex project/U30Air/out/openwrt-sms/docs/handoff/2026-11-03-r18-early-media-device.md>).This link is used for double threaded connection, non-public distribution of download address.

## This Wheel Installation Record

- Review the two iOS binary summary and codesign depth check before installation, both consistent.
- devicectl override installation success, startup success, query after installation as `com.eric3u.airsim / 0.9.8 / 160`. 
- The U30Air head has been notified via a user-authorized thread message confirming device idle, backup and installation candidate; its USB or device files have not been operated by this thread.
- There is no manual real call yet, carrier voice, two-way voice after real active and hang-up are still pending acceptance.

### U30Air Installation Return

Device is responsible for thread return: two candidates installed and started, running  Agent/gateway summary match,3 Group pairing is reserved; no call or audio stream after pre-check and installation. Temporary audition window to Beijing time  2026-11-03 About  10:41:50, No calls yet for any  arm. The call is turned on by device thread after user manually dials  60 Second try, end and confirm idle after restore normal service. USB; Real announcements and two-way voice are still to be accepted by users.

## This Single Call Device Observation (2026-11-03, Beijing Time)

U30Air Thread Return: 10:34:53 Current call temporary authorization successful; 10:35:02 Received EARLYMEDIA and started to go down, accumulated 248 frames, up 0; 10:35:09 revision 3 Call is empty and audio closed; 10:35:14 Restore-normal.sh reported success after idle pretest. Observer then exited. ADB was no device at the time of subsequent independent review, so the restored field state cannot be written to verify success again; no new audition window.

iPhone 160 The source code is real. active Front not set  callConnectedAt, After receiving the same call, empty the clock and stop the audio, turn off the call display; before automated verification passed, but not substitute for this real-time evidence. Try read-only to get phone persistent  Verbose When logging,CoreDevice The return connection failed, the client decoding/ attribution/lifecycle/page cleanup link was not obtained. The user’s previous ”still timed” feedback is unclear. 160 Acceptance failure or success.

Still waiting for the user to confirm the actual sound heard, reject interface and timing results; real early media to bidirectional connection has not been tested. Device output PCM does not equal the user has heard carrier announcements. R18 is not released.

### User Confirms Real Audible

2026-11-03 The user responds explicitly to ”Did you hear carrier voice when I was using 160 test just now?” in conjunction with this single-talk device observation, the carrier’s early media audible acceptance of this iPhone 160 + U30Air provisional candidate. This conclusion is for this call only and does not guarantee that all carriers/denial scenarios will be announced.

The response did not confirm pre-connection timing, post-final interface cleanup or early media transfer normal two-way call; these three remain independent acceptance. R18. 

### User Confirms Timing and End

The user then responds ”Normal” to ”Playing voice is not timed in advance? After the announcement, does the call interface normally shut down?”. According to this, the following real acceptance of the iPhone 160 and U30Air provisional candidate passed:

Normal two-way voice, other carriers/models and long-time scenarios after early media transition to real active still has not been accepted. Normal service has been reported to resume, production capacity is still closed by default; no new installation, equipment operation or release, R18 continues to suspend release.
