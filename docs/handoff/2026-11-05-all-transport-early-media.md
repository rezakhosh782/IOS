# Full Connection Mode Early Media (Operator Downlink Audio)

This work is located in develop, The goal is to open up VoWLANtheVoBLE,cloud before connecting audio; not press Samsung,Redmi or chip manufacturer unpacking. open protocol does not represent each ROM Cellular downlink audio can be provided.

## Common constraints

- Only callouts belonging to the current certified call DIALING phase; not fake ACTIVE, Not starting call timing early.
- Receive real carrier audio before switching on, no recording rights, no microphone tapNot to create Android The upside AudioTrackNo audio to cellular links.
- Agent Must check the status of the call; end, actively hang up, change call or revoke after losing authorization.
- Multi-pass parallel cannot prove global telephony acquisition source attribution, so early media is disabled.“Can't connect for now”The announcement.
- Android Standalone Change to Telephony Rx / PCM Format / AudioRecord Initialization, first frame and actual route check, cancel vendor/Model Whitelist. Capture Source Fixed VOICE_DOWNLINK.The route is not present or rejected on the hardware, and the software cannot force the manufacturing operator to downside.

## VoWLAN

Keep an existing signature `/api/calls/early-media`thecall/session/expiry Binding and AIRSIMEM1 shake hands. the inner bridge for AIRSIMRX01only to expand Standalone Device access without changing posted v1 Agreement.

## VoBLE（New and optional)

- Sent via existing pair-certified control links `start_early_media`, Along call_id + generation; number field carries each time a media attempt newly generated UUID nonce（Not a phone number).
- Agent Must confirm that identity belongs, exclusive outgoing DIALING and still unconnected; inside `AIRSIMRX01\n` Return after handshake success detail=`early_media_ready_v1`. The old end returns no support, back wait tone, never back to two-way media.
- Early Media key = HMAC-SHA256(Existing Media key, UTF-8("airsim-early-media-v1:" + nonce))Early on/Avoid multiplexing after resetting ordinal number AES-GCM nonce.
- Send original after connection `start_media`, Use the original two-way format; close early audio and old queues first. Early or late ones ACK No resurrecting media.
- Early stream failure or revocation sends authentication control events `early_media_stopped`（the same call_id/generation）; iOS Only spend on the same unconnected call, not affecting connected calls. Both ends 120 Seconds capped.
- independent of the pattern name,VoWLAN+VoBLE/The automatic mode is executed by the transmission path that the current call really has.

## Cloud (New, Optional)

- Stay original Relay WebSocket URLthetoken Authorization and `answer`（Subscribe/Accept media) process; client control frame increase optional `early_media_version: 1`, No change in phone dialing operation.Old client/Old Agent The field can be ignored.
- Standalone Agent Receive only negotiation fields, complete and consistent call_id/call_uuid/generation And outgoing DIALING When open receive-only Bridges.
- It's really done receive-only After shaking hands,Agent Send before the first binary frame `status: early_media_ready_v1`, Must bring complete call_id/call_uuid/generation.iOS Precise identity only with connecting stage accepts this state and does not treat it as ACTIVE.
- Fail to send same identity `status: early_media_unavailable`; No termination, no hanging up. Same WebSocket The Confirmed ACTIVE Status Banned for Being Late early ACK Relegation.
- Agent Only Telecom Actual ACTIVE/HOLDING Post-Switch `AIRSIMPCM1`, On the report active And turn on both directions.PCM READY Not phone call evidence per se.
- Agent audio listening independent of the potentially slow Relay HTTP lifecycle POST, State changes to off old stream; check current attribution before sending/Status.
- Worker Existing media forwarding keeps additional fields,status and binary, no modification required POST Routing or Deploying Worker.Self-hosted services must be reserved if they filter unknown fields early_media_version and the above status.

## U30 Air / AVF Synergistic Border

U30Air Maintained by an independent thread, this thread does not modify its patches, does not operate USB. its existing VoWLAN Early media can continue to work. Maintenance threads have paid off: cloud v1 Negotiation, Full Identity Check, First Frame Confirmation, and On Status Check have been written to their integration patches,Agent/Plugins racethevet With 29 the item Node Test passed; new protocol has not been installed or joint real machine acceptance. U30Air The warehouse's `docs/handoff/2026-11-05-cloud-early-media-v1.md`, This does not represent the existing R21 The release package already contains the change. AVF Agent No new Bluetooth provided/Cloud receive-only Ability to remain compatible, not support unknown abilities.

## Validated and unaccepted items

Automatic regression coverage: different vendor metadata does not affect bridge access, only receive bridge does not create upside, illegal upside is discarded, Bluetooth key is consistent across languages and isolated at different stages, call attribution/Final, Cloud Real Native TCP Synth PCM In the DIALING→ACTIVE Switching (must not be solely due to READY On the report active）The final test result (2026-11-05, develop No work tree submitted):

- iOS Build success;Duo iOS 27.2 Simulator `iTamasTests` Full **496 The item is passed,0 Failure**, Contains 7 New cross-mode early media testing. Orientation 66 Item also passed.
- Two in the first round. LocalDeviceDirectory End of call test in 2 Timed out at second wait; did not ease assertion or skip use case. Targeted review and final full amount passed; test service started pending, restart simulator testmanagerd Recovery. The only root cause of the first timeout cannot be asserted.
- Android `phone-control-app/test.sh`the`test-cloud-call.sh` With `phone-audio-bridge/build.sh` By the end; Standalone Debug APK Build success.
- Relay Forward test 64 The item is adopted;Worker Production code unchanged, no need to be deployed Worker.
- iOS 10 a Mach-O the Date Compare runtime import checks and `git diff --check` Through.
- Test did not read real microphone, dial or save call audio. Build product is still local test product, not installed/Submit/Push/Post.

Review the log:`/tmp/airsim-early-ios-full-confirm.log`the`/tmp/airsim-early-ios-retry.log`the`/tmp/airsim-early-android-final.log`the`/tmp/airsim-early-cloud-final2.log`the`/tmp/airsim-early-apk-final2.log`the`/tmp/airsim-early-relay-test.log`.

Manual real machine verification is still required:/ROMand operator announcements under three transmissions, busy lines/Refusal/Unanswered, normal two-way call, active hang-up immediately, no old audio serial when switched on. Scenes without actual downside cannot promise to hear announcements; not installed, not released, not dialed or recorded for users.

## Follow-up iPhone Installation (2026-11-05）

User Licensed by Current develop Work Tree Building Development Signature **0.9.8（170）**, Covering the installation to iPhone Air（`com.eric3u.airsim`）, No data was uninstalled or cleared.`devicectl` Confirmed Version 170, Start command succeeded; main ApptheWidgettheWatch The build version is consistent, deeply signed and 9 a Mach-O the Date Import check passed. Installation log corresponds to `/tmp/airsim-170-device-build.log`, Local Signature Configuration Override build No, the repository version is unchanged. iPhone, Android and U30Air Not updated, three link operator voice still to work with new Agent Manual acceptance; not submitted, pushed or published.

## 170 Client compatibility fix after real machine feedback

User Feedback U30Air Operator announcement disappears after cloud denial, and speaker switching is invalid. Read iPhone Diagnostic record (state only, not read)/Save call audio) Confirmation: Two callouts received R21 `EARLY_MEDIA`, Complete call_id/call_uuid/generation exist, but 170 Identify only `early_media_ready_v1`, No early reception engine started. Device published R21 Unlike the new source protocol, users cannot be required to upgrade the unreleased Agent Restore the old function.

The client now recognizes both `early_media` With `early_media_ready_v1`, Both require current callouts connecting and exact full identity; late, wrong call, connected/End state never authorizes early streams. No changes needed Relay Or U30Air Packages have been released.

Output Routing Repair: Cloud CallKit Prepare to unify shared audio controller, avoid prompting the audio controller to switch to playback Category;CallKit Replenish ownership when activated. Cloud engine starts/Restores user speaker selection when cut bidirectionally, cloud re-ready no longer force clear output override. Speaker retry tasks add independent generations, old tasks end not clear new tasks; new additions only include requests/Diagnosis of actual route, category, error code. Logs do not record the reason for failure of old button clicks, so the root cause of the speaker is not fully confirmed by the above code defect.

New Test Validation Old/New Status, Full Identity, Call Stage Constraints, and Speaker Selection, Rebuild Recovery, and Listener under Fake System Routing; No Real Dialing or Recording is invoked.171 Package build with final installation result subsequent recording.

171 The end result:9 Early Media Orientation Test and Complete **498 the item iOS Unit/The integration test passed,0 Failure**（`/tmp/airsim171-full-retry.log`）.First test service does not start use case, restart the emulator testmanagerd After execution through. device build, deep signature,9 a Mach-O the Date Import Check Passed. Overlaid Installation iPhone Air and successfully launched **0.9.8（171）**, Retain application data; not deployed WorkerNot updated U30Air/Android, not released. Carrier announcement recovery and speaker real switch are still to be reviewed manually.

## 171 Subsequent speaker feedback with 172 Native Play Recovery

User Confirmation U30Air Early media in the cloud is restored, but the sound disappears or is still not playing from the speaker button. Read 171 Real machine status log visible:CallKit Activated, cloud receiving engine from Receiver Initiation and subsequently SPEAKER_REQUESTED → SPEAKER_CONFIRMED, The actual port is Speaker, The category has been for PlayAndRecord/VoiceChat.Can confirm that the system accepts the switch; the log does not have the old engine shutdown sampling, can not put“Engine stops”It is the only reason that has been confirmed.

Code Defect: Cloud PCM Engine not responding AVAudioEngineConfigurationChange and output routing/Format change; hardware format when playback diagram binding is established, after downtime drainPlayback No more queues, while the original play window may also still retain the failure buffer count.172 Add recovery on serial queue for this:

- Merge route and engine configuration notifications, rebuild native audio in new hardware format, clear old playback window, jitter buffer and capture callback generation; no reconnection WebSocketNo sending answer/dialDo not change the call time.
- Retention receiveOnly with mute intent.Early media reconstruction still does not create input tap, voice processing input or uplink timer; only the microphone link is restored.
- Up to three local recoveries (waiting 150/350/750 ms）; CallKit Deactivation, hang-up, stage replacement invalidates queue recovery. Old engine notifications cannot affect new engines. Front start/Health retry if restored first clears old plots and old recovery tasks.
- Record route_recovered/route_recovery_failedThe real port,receive_onlytheengine_running and error code; does not capture audio. engine running is not equal to the user has heard sound.
- Four new deterministic scheduling test coverage notices de-heavy, de-use, phase/Call replacement, three retry caps, instantaneous failure recovery and cancellation pending retry.

Real machine pending acceptance: manually by the user in U30Air Switching during cloud carrier announcements and during two-way calls“Speakers→The earpiece→Speakers”, Check the downlink continuous, normal call uplink, active hang up and not resume playback. No need for this update U30Air Or Worker.Automatic testing is not a substitute for this true acoustic acceptance.

172 Verify:13 Targeted test passed; final source code complete **502 the item iOS The test passes,0 Failure**（`/tmp/airsim172-full-final.log`）First round of three. UI Failure is not possible. UIWindowScene, Completely passed after resuming the test host foreground window without skipping tests or modifying assertions.`/tmp/airsim-172-device-build.log`）, Lord of lords App/Widget/Watch All of them 0.9.8（172）, In depth signature,9 a Mach-O the Date Import Check with diff Blank check passed. Source code is still not adjusted, local xcconfig Coverage build No.; not submitted, pushed or published.

172 It is overlaid to install to iPhone Air, Retain application data and startup success;devicectl Query the actual installed version as 0.9.8（172）.The first installation was a remote connection error, the retry was successful. No dialing or recording for the user, the actual sound is still to be tested.

2026-11-05 User Return 172Tested and confirmed this round U30Air Cloud speaker repair is available and authorized to submit, push,GitHub Release and TestFlight. This feedback is not extended to all models, all operators or all transmission combinations tested.
