# CmST0us/iTamas Cloud Media Optimization Review

Dates:2026-11-03（Asia/Shanghai）.This round is source code comparison and directional automation verification, no code merge, no deployment, no installation, no real calls.

## Compare the range

- Current working tree:`VoBLE`, `1f353767faaf26d764f2e359b962e5104d8b693c`, Included in the main project `main` the `71006f4`; Both programs are the same code,main Also reserved README Remove the modification of the sponsored block.
- Fork: [`CmST0us/iTamas`](https://github.com/CmST0us/iTamas), main `aafb2036e40bcebf6452531f4020ef6fe3931da9`.
- Common Ancestors:`454a2bb`（2026-10-12）From that ancestor now. VoBLE Solo 224 a submission,fork Solo 126 commit. This is not a set of small patches based on the current version.
- Just read the quote:`review-cmst0us/main`; Review copy in `/tmp/airsim-cmst0us-aafb203-review`, Not added to production build.
- Use the existing VoBLE Working tree; uncommitted modifications to the original home directory are still saved in the original reserved branch, without switching or overwriting it.

## Conclusion

Worth absorbing, but not recommended for whole branches merge, It is also not recommended to direct cherry-pick The whole WebRTC submission. the most valuable is the media/Control lifecycle separation, attributable cardton statistics, mature codec vs. jitter processing, and test fixtures that validate these behaviors.

Fork It has been taken from v1 Evolving into v2: iOS libwebrtc + Modules Pion + Native Opus helper + ECS control/PostgreSQL/TURNOptimization is mainly for EG25/RM500of the common ancestor,`android/`the`android-standalone/`The old `push-relay-worker/` No change; module test results cannot be Samsung Standalone The performance verification.

## Current project capabilities

The cloud is still WebSocket/TCP On the 8 kHzthe16-bit Mono PCM, 20 ms/320 Byte one frame. Both ends already:

- Bounded reception buffer, initial 80 ms Pre-buffer, adaptive target, stable back fall; hard queue cap 12 Frames.
- Send Queue Cap 12 The frame,250 ms Expiration discard, shortage frame attenuation compensation and boundary smoothing.
- Android Gathering/Send/Receive/Play separation, write blocking watchdog;iOS Independent media queue, restricted player queue.
- Call ID/Sub-generation isolation, cloud connection reconstruction, and quality counting.

Can't put fork the“80 ms Buffering,12 Frame cap, auto reconnect”As a new feature completely missing from this project. Another documentation bias:`docs/cloud-pcm-resilience.md` Write goals the most 10 Frames, actual iOS `CloudPCMAdaptiveJitterBuffer` Highest goals 12 Frames,Android Highest 10 Frames; subsequent should be uniformly stated by code and measurement.

Source code:`iOS/iTamas/IPhoneCloudCallSession.swift`the`CloudPCMAudioQueue.java`the`CloudPCMMediaPump.java`the`StandaloneCloudMediaManager.java`.

## Worth porting directions with boundaries

| Directions | Fork The realization of | Suggestions for Current Projects |
| --- | --- | --- |
| Segmented Media Diagnosis | helper Wait andRTP Write, receive interval, play beat count separately; record maximum pause,GCtheFEC/PLCAnd the queue cropping,iOS Record RTT/NetEQ | P0.Keep existing statistics, add collection interval, send time, play interval and queue time distribution; first distinguish device scheduling, network, play end.raw PCM Network packet loss cannot be inferred by arrival number |
| Media failure doesn't equal end of call | The media is provided by Agent Life cycle holding, control connection reconstruction without canceling media;iOS New Media for Same Call session Recovery | P0/P1.Keep the pass call ID/UUID/generation With CallKit Ownership, clearly shown“Audio recovery in”; Short-term control failure does not close health media. Multiple media re-connect failures will end this machine CallKit, Should be unpacked media glitches with authority phone finality |
| Same Call Session Replacement | New session Replace the old session, Waiting for the old helper Quit Restart New helper; Keep Mute with Output Routing | P1.Rebuild media only, no redial; use standalone media session ID, Cannot replace the dial operation ID Bypass idempotent control; late callbacks to old connections continue to do generational isolation |
| Play clock with delay fallback | Fixed 20 ms grid; continuous deep queue fallback frame by frame; more than 12 Frame back to 4 Frames;RTP Sort by number/FEC/PLC | P1.Refer to target delay control and measurable clock; do not copy 5 ms Catch-up Send Strategy, It’s With Us“No burst sending after recovery”different strategies, may change hearing or create new backlogs |
| Audio Thread Scheduled | Native Module Thread Tried SCHED_FIFO 10; Reduce heat path repeat check/JSON Assignment | P1.Samsung path prioritizes investigation of ordinary thread scheduling, assignment and lock waiting, adoption Android Available audio threads prioritize and record actual results.modules root Real-time scheduling cannot be copied into ordinary APK; No reduction in real-time authentication requirements |
| WebRTC/Opus | 20 msthe16 kHz Enter,32 kbps VBRtheFEC/PLCtheDTLS-SRTPtheiOS NetEQ, TURN UDP For the Lord/TCP A throwback | P2The most structural value, iOStheAndroid, the signaling and TURN together, first do optional experimental media transmission, retain the original PCMOld Agent and Watch Must remain available |
| Proper resampling | Modules 16→8 kHz There is a low pass treatment;16 kHz Native devices can retain more bands | Independent sound quality improvement.Current iOS Cloud resampling is linear interpolation, no special anti-mixing filters, system converters or correct stateful resampling; separately evaluated from Caton causes |

Fork Key source code:

- [Media Statistics and the Independent Life Cycle](https://github.com/CmST0us/iTamas/blob/aafb2036e40bcebf6452531f4020ef6fe3931da9/module/airsim-agent/internal/cloud/bridge.go)
- [Module jitter buffer with clock](https://github.com/CmST0us/iTamas/blob/aafb2036e40bcebf6452531f4020ef6fe3931da9/module/airsim-agent/internal/cloud/jitter.go)
- [iOS Media Coordinator](https://github.com/CmST0us/iTamas/blob/aafb2036e40bcebf6452531f4020ef6fe3931da9/iOS/iTamas/CloudV2/V2MediaCoordinator.swift)
- [iOS Call Belonging and Recovery](https://github.com/CmST0us/iTamas/blob/aafb2036e40bcebf6452531f4020ef6fe3931da9/iOS/iTamas/CloudV2/CloudV2Model.swift)
- [WebRTC Access](https://github.com/CmST0us/iTamas/blob/aafb2036e40bcebf6452531f4020ef6fe3931da9/iOS/iTamas/CloudV2/V2WebRTC.swift)
- [Opus Configuration](https://github.com/CmST0us/iTamas/blob/aafb2036e40bcebf6452531f4020ef6fe3931da9/module/rm500/audio/src/opus_codec.c)

## Current Code Specific Areas to Focus on

1. `IPhoneCloudCallSession.swift:1378` the `recoverConnectionIfNeeded()`: Dispatched after retries run out `.failed`And the end CallKit And `stop()`.This is a confirmable code behavior, not equal to the device end operator phone has hung up.“Media unavailable, phone status to be confirmed”Limited recovery status; retains user hangs up with the original call, prohibits automatic second call.
2. `IPhoneCloudCallSession.swift:1853`: iOS To the received raw PCM Assign local arrival number, send is still naked PCM.Android Optional `airsim-pcm-v1` Frame head with serial number/timestamp, but current iPhone Not negotiated use,Android Decoding also only takes out PCM.It is recommended to do backward compatible and negotiated bidirectional media frame metadata. The acquisition time should use a clear time base; no clock synchronization can not directly subtract the impersonation end-to-end delay.
3. `CloudPCMMediaPump.java` The cycle through `CloudPCMAudioQueue.nextTickNanos()` dispatch, obsolete after restarting one from the current time 20 ms Period; can test the rhythmic changes brought about by continuous late waking.Fork Keep the grid and limited catch-up, but not a direct alternative.
4. `StandaloneCloudMediaManager.java` Run media tasks through shared thread pool; bridge `PhoneAudioBridge.java` Establishing the Ordinary Thread, This is a scheduling optimization candidate, no native load data proving that it is the main cause of user cardton.
5. `CallMediaSession` Direct forwarding WebSocket message; the endpoint limit queues cannot control all TCP/The system/Line up inside the relay. Enlarged buffer is just swapped between the cardton and the delay. TCP Retransmission team head blocking.
6. Current `CloudMediaTransport.webRTC` with the type of negotiation belongs to the reserved structure; there is no production path to actually call the negotiator, and enum presence cannot be described as already supported WebRTC.

## Recommended Architecture

Retention of Existing Worker/APNs/control protocols, first implementing diagnostics, audio scheduling and“Media Failure Independent Recovery”.

Additional optional media pathways in the next phase:

```text
iPhone ── Original Worker: identity, call command,APNstheSDP/Session consultation ── Android
   └────── WebRTC / DTLS-SRTP / Opus / TURN ───────────┘
```

This is advice for the main project, not fork the current architecture;fork Use your own ECS control/PostgreSQL/TURN, And module cloud forced relay Candidate, not already implemented serverless P2P A free call plan.

- No need to migrate user, SMS and matchmaking databases for ported media capabilities; but Worker Requires new signaling and session interface with call attribution check.
- Existing Worker WebSocket The endpoint is not TURN; It needs to be other TURN infrastructure or suitable hosting services. specific vendors/Billing is not assessed this round and cannot commit to free line coverage.
- Android It takes real WebRTC/Opus Media fit, access Shizuku Get the call PCM, Cannot impersonate a carrier audio track using the default phone microphone track.Watch Maintaining old media capability or otherwise verifying that cannot be assumed iOS the WebRTC Relying on support watchOS.
- codec/transport Ability to negotiate on both ends. fallbacks are only executed at secure session establishment boundaries; active calls cannot let old/New media both hold audio devices or let late callbacks change call attribution.
- Retain the purely local Relay Export restrictions; not due to additional signaling/Statistics visit again Relay.Keep the rules for users to manually upload feedback.
- 8 kHz/16-bit PCM Load for each direction 128 kbps; 32 kbps Opus The nominal load is about a quarter, network package,VBR/FECtheTURN and billing caliber, not equal to total flow/Fees fall 75%.
- Current samsung bridge fixed 8 kHz.Upgrading the transmission first improves jitter resistance and bandwidth, but will 8 kHz The interpolation is 16 kHz No return to high frequencies; true broadband needs to prove the target first Android The audio path provides native 16 kHz.

## Content that should not be adopted directly

- Whole set v2 Pairing/Single Permanent Phone/Certificate and database replacement, will change the main project multi-device,Watch And existing pair compatibility.
- Front desk 3 Seconds presence Window Suppression VoIP Push: Recent Backstage with Main Project CallKit Fixed interaction, not optimized by Catton./Lock screen border, can not join.
- Current fork Just for active Call start media; no support for existing authentication and short leases for main project only audio semantics. Migration must be designed separately recv-only→duplex, No early acquisition of microphones or initiation of the on-off timing.
- Fork Maximum single media sessions 30 minutes, and current recovery is not used ICE restart Instead full new session; long call renews lease/Change net restoration costs require redesign and acceptance.
- Fork the SCHED_FIFO The call is not checked, the return value may be returned to normal dispatch. The document also clearly shows that the pause after real-time priority change is not yet verified.
- LC3 is its historical middle route, the latest implementation has switched Opus; Not recommended to introduce two new sets at the same time codec.

## Other Drawnable Features

- Media Reconnection Retention Mute and Audible/Speakers/External audio routing; suitable for main project supplemental regression testing separately.
- Backend SMS Only clean up decoded full old messages when the storage is full, keeping shards/Abnormality/This round is new; six shorts and PDU Use case worth it U30Air End reference . its EG25 AT Logic doesn't work for direct porting Samsung SMS Provider; Forwarding“It has read”Not equal to all clients, but need to define persistence before recycling.
- Fixed Error Stage/Error Code, Read-Only Diagnosis, Crash Self Boot/Atomic rollbacks refer to, but do not conjointly deploy their service, renaming, or replicating environment configuration.
- Source end serial number loopback, out of order, underload, session replacement, old helper Automated fixtures such as exit are worth porting and more reliable than regulating just a few milliseconds.

## Validate results with no acceptances

This round is actually performed on independently reviewed copies:

```sh
go test ./internal/cloud \
  -run 'Test(Jitter|Paced|StreamMedia|MediaOutlives|RunMediaThroughRelay|LocalMediaStats|MediaOwner)' \
  -count=1 -timeout=90s -v
```

14 A top use case is passed (40.116 Seconds without download/compilation), including TURN UDP/TCP Ring bidirectional data, control broken media hold, new session replace old session, first cause of failure, statistics, serial number loopback,FEC Select and cushion back down.Here FEC Test Verification Take a Pack decoder decision, not sound quality score on real carrier sound; not running this round iOS Solid/Full fork Tested, no operation on microphone or real phone.

Fork The actual basis is EG25 With iPad mini About a minute two-way call, report inbound packet loss about 2.9%theiPad Buffer about 205 ms, and module scheduling pause. It lists both power outages, long calls, lock screen,USB, Control disconnect recovery and real-time dispatch after review and other unaccepted items. It belongs to the other party report, not reproduced by this round./U30Airor network-wide environment verified. see [WebRTC Audio instructions](https://github.com/CmST0us/iTamas/blob/aafb2036e40bcebf6452531f4020ef6fe3931da9/docs/WEBRTC_AUDIO.md).

Subsequent Minimum Test Matrix: Same Device/Routing/Record first tone time, under load per minute on cellular/Crop, Send and Play Interval p95/p99Length of line; synthesis 1/3/5% random packet loss and sudden packet loss,50/100/200 ms Jitters;CPU The pressure,Wi-Fi/Cellular/VPN Change the net; interrupt control and media respectively; mute at both ends, Bluetooth headset,CallKit Active hang-up with user in the background; continuous 30 More than a minute call;U30Air Early Media→Two-way acceptance. Real dialing is still done by the user.

Order of Implementation:**Diagnosis and Current PCM Corrections → Same Call Media Recovery → Optional WebRTC/Opus Prototype → Grayscale after comparison**Not a total merger. fork.
