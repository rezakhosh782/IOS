# Cloud Audio Buffer

Entrance:iPhone Set up → Connect with Device → Call connection method → Cloud Audio. Cloud Relay The page also offers the same settings.

| Options | Behavior |
| --- | --- |
| Automatic (default) | Retain the original strategy: from 80 ms Up,iPhone Targets at most 240 mstheAndroid At most 200 ms, Receive queue cap 240 ms. |
| Stability priority | From the 240 ms Up, depending on arrival jitter and absence frame, the target is up 720 ms; Steady back down to 240 ms. Queue Hard Cap 760 ms. |
| Manual | Fixed target optional 240the480the720the960 ms, Default Selection 720 ms; Queue Hard Cap for Target Plus 40 ms. |

Each frame is 20 ms.720 ms Sign up first 36 Frame replay, not end-to-end delay guarantee;iPhone Player can also be 40 ms. Larger buffers absorb short arrival intervals at the cost of increased conversation waiting. TCP The current strategy re-buffers after exhaustion and does not fill the gap by repeating old speech infinitely.

Set persistent save in iPhone, Only in the cloud PCM receive playback; does not affect VoWLANtheVoBLEthePushKittheCallKit Or Relay Forwarding timing. Modifications are prohibited during calls, new calls read snapshots; network reconnection and audio route recovery of same call use this snapshot. End call emptied buffer. Send side still subject 240 ms Queue and 250 ms Expired discard rule constraint, not added at microphone acquisition 720 ms Wait.

## Old and new Agent Synergy

Existing Certified Media WebSocket the `answer` Control Frame Carry Optional Fields:

```json
{
  "audio_buffer_version": 1,
  "audio_buffer_mode": "manual",
  "audio_buffer_ms": 720
}
```

Must be together with the existing `call_id`the`call_uuid`the`generation`the`command_id` and `trace_id` Send, without introducing additional dialing intent.Android Accept this call for the first time only after the authentication media connection and full call identification pass answer Replay cannot be repeated. Mode only accepts automatic/stable/manual, Manual millisecond values accept only the above four gears, unknown versions or illegal parameters fallback automatically.Android Use the same option when receiving playback; allow only the original one-way downlink before switching on. active/Timekeeping.

Current Cloudflare Worker With ECS Self-hosted media forwarding retains these optional fields without adding delays or modifying business code. Old AndroidtheU30Air With AVF Agent These fields can be ignored,iPhone The receiving side is still in effect, but cannot therefore claim the old Agent The reception buffer also changes.U30Air/AVF To apply bidirectionally, the same identity constraint and bounded queues should be adapted; they are not modified in this round.

## Validation and Real Machine Checklist

automation overwrites defaults and illegal configurations,720 ms Pre-buffering,400 ms Reaching the gap, backlog hard cap, stable mode dropback, reset not playing old frames, send side not being delayed, true Android PCM pump the pre-buffer threshold, and Relay Optional field transmissibility. All audio is synthetic data.

2026-11-08 Verify the results:iOS Final interface build through; native Xcode Directed regression 29 Item Pass (with new buffer) 5 Item, audio graph and cloud life cycle).Android Full set of script tests and Standalone Debug Build through;Worker 80 Passed the test. First time MCP Full set iOS The test timed out when the test process was started and was not counted as pass; the directed regression was subsequently completed using the native command.

Real machine suggestions in the same Relay Test the three strategies:

1. Select Auto first and complete a two-way call, record the cardton and the conversation wait.
2. Next pass change stability priority, contrast continuity during network jitter.
3. Next pass change manual 720 ms, Check for smoother sound with increased latency.
4. Voice before operator, no timing before connection, speaker/No residual voice after headphone switch and hang up.
5. After reconnection check buffer still use this call selection; next cut back to automatic, confirm no use 720 ms.
6. Old Agent Validation alone only iPhone Play side change, can't misjudge bidirectional unfit to set failure.

Source code implementation and simulation test do not mean real weak mesh sound quality accepted; real phone is manually tested by user.

## Real machine installation (2026-11-08）

By user subsequent installation instructions, data has been retained to override the installation and start:

- iPhone Air: `com.eric3u.airsim`, 0.9.8（174）, Develop a signature / APNs sandbox.Device query version confirmation, deep signature and 12 a Mach-O the Date Compare import checks to pass.
- Redmi 9（M2004J19C）: Standalone Debug 0.9.8.23（134）, Original Debug signature consistent; device query version confirmation,Standalone Agent / VoWLAN / VoBLE The services are all operational.

Installed version numbers are overwritten by out-of-repository build configurations; not submitted, published, or redeployed Worker, Weak network,720 ms Two-way sound and operator early media are still to be tested.
