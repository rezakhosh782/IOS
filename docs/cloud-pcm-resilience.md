# Cloud hang-up with PCM jitter handling (v0.9.7.1)

This round retains the existing Relay WebSocket, authentication, CallKit/PushKit and raw PCM protocols without changing the media implementation of VoWLAN, VoBLE or legacy Linux Agent.

## End of hang-up

iPhone Submission `ending` Immediately turn off Call Display, Ringtone, and Watch call prompts while waiting for the Agent/baseband confirmation of the original persistent hang-up command. UI shutdown does not mean that remote hang-up has succeeded; final failure still shows an error.

Lifecycle Merger retains up to 64 end identities, rejecting late arrival of same call `ringing/connecting/active`The cloud media callback binds the WebSocket connection identity and validates it again after asynchronous logs; the control receipt of old calls does not modify the media state of the new call.

## Audio strategy

- Adopt at both ends 20 ms/320 Byte,8 kHzthe16-bit Mono PCM; Keep protocol compatible with no new codec dependencies.
- Automatic Mode Initial Reserve 4 Frame (80 ms）, Press reach jitter and frame absence up; current Android Targets at most 10 Frame (200 ms）, iPhone At most 12 Frame (240 ms）; Steady arrival 100 Gradually lower target after frame. Optional stable priority or manual buffering, see [Cloud Audio Buffer](cloud-audio-buffer.md).
- Auto Mode Receive Queue Hard Cap 12 Frame (240 ms）; iPhone Player at most 2 Frame (40 ms）.This is application layer queue cap, not end-to-end latency guarantee.
- Short frame is best 2 Frame attenuation audio compensation (40 ms）, Do it while recovering 5 ms border smooth. longer interrupt re-prebuffer, not infinite loop old sound. it's simple PCM Lack of frame compensation, not complete NetEqtheOpus PLC Or FEC.
- Sending end maximum backlog 12 frame, more than 250 ms Discarded pending voice; only one frame per time, no catch-up burst sent after blocking recovery.
- Android Separation PCM acquisition, network sending, network receiving and PCM playback. network audio writes do not occupy threads that read control frames; audio write blocking more than 2 Seconds close the connection, and the existing reconnection process is restored. Old worker cannot close the new connection.
- Android WebSocket Reset media startup status when rebuilt, allowing iPhone Reissues `answer` Post Reboot PCM.
- Each 5 Seconds record queue size, target buffering, lost frames, missing frames and compensated frame count; does not record PCM Content.

## Reference and Boundaries

Design reference [Adaptive Buffering and Play Clock for WebRTC NetEq](https://webrtc.googlesource.com/src/+/refs/heads/main/modules/audio_coding/neteq/g3doc/index.md) and [Jitter buffer for Telegram libtgvoip](https://github.com/telegramdesktop/libtgvoip/blob/master/JitterBuffer.cpp)Implement simplified strategies that fit existing PCM pathways independently, without replicating their implementation or introducing dependencies.

WebSocket/TCP is still in use. TCP retransmissions and header blocking, operating system and Relay internal queuing cannot be eliminated by local buffering. raw PCM has no source-end serial/timestamp; iPhone serial number is only a local arrival order and cannot calculate network drop rate or full end-to-end latency. Severely weak networks can still interrupt; migrating WebRTC/Opus, SRTP/UDP and TURN is another project that requires dual-end and server collaboration.

## Validation

Automation coverage: late-to-state after hangup, higher generation, old events after next pass, callback identity, send backlog/expiration, burst reception cap, buffer fallback, short compensation, play window, and send non-blocking reception playback on blocked networks under synthetic PCM. Android directed legacy API scans to execute with build.

Real-machine acceptance must be built with a Release of matching signatures and sandbox Relay, retaining data overlaying the installation; mock tests must not be equated with actual auditory acceptance.

1. Hang up after dialing/receiving in the cloud; watch for 30 seconds, call UI, Watch and Spirit Island may not be restored to old calls.
2. Start another call immediately after hanging up, old receipts must not end or activate new calls.
3. Speak and create transient network jitter; check sound, buffer target fallback and drop frame classification, do not save or upload speech.
4.Recover after network outage, confirm re- `answer` Can restart PCM; actual long disconnect does not guarantee seamless recovery.
5. Test VoWLAN and VoBLE again to make sure that the cloud buffer path is not taken over.

The real-time problem is solved without the actual call acceptance. Release and deployment must be authorized separately; Relay is not deployed for this application release.

2026-10-14 Local Validation: iOS 110 Tests Passed; Android Standalone Full Test, Synthetic PCM Blocking/Timeout Test, Old Java API Orientation Scan and `NewApi` lint Pass (does not represent full lint no other historical warning).Release build has retained data overlay installed to iPhone Air main iTamas `0.9.7 (81)`(sandbox/develop push signature) and Redmi Standalone `0.9.7.1 (81)`,all started successfully. The user completes the call and responds ”no more reproduce, sound more stable”. This is the manual acceptance result of this round, does not mean that all weak network conditions or carrier scenarios have been covered. Then the user authorizes to submit, push and release Apps v0.9.7.1, production TestFlight builds are uploaded through Xcode, not consider sandbox actual test as production push acceptance.
