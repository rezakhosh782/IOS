# VoWLAN first on audio boot

## Repair Scope

Older versions wait for push registration, cloud status, and real-time activity updates after handling Agent call status, before stopping iPhone waits and starting local PCM. These non-audio requests may delay connection processing when first registration or the network is slow.

The new version synchronizes stop wait times when an authoritative connection event arrives, and then prioritizes the call status and starts local audio. Push and real-time activity use a single merge task; call changes, hang up, stop or restart polls invalidate old tasks.

### 2026-10-30: Cut foreground during APNs pick-up (not released)

Client log records for build 149 `agent_ready` Tight `stopped`the CallKit `DEACTIVATED` The hang-up occurs after about 18 seconds. The PCM on the same call on the server has authenticated, received data, and then received the client `peer-end`. Also recorded in the boot window `foreground call_active=true`.Old compatibility path binds audio validity to `pollingGeneration`, and can be started directly from polling tasks; front background refresh allows calls to be rolled back after registration returns.

Fix the task of handing audio startup to a standalone, single-fly task, CallKit waits for the same task as polling; restarting polling still cancels old queries and supplement work, but does not cancel audio. Compatible paths judge validity by call ID, UUID, call generation, dial attempt, media attribution, and locked transmission/PCM routing, no longer use polling generation. True hang up/replace calls, AppModel stops, CallKit audio deactivation, or provider reset will cancel boot mid-way; late rollback only releases itself `sessionOwner`No audio of new calls.

This fix does not change APNs credentials, PCM protocols, or server timeouts. There is no need to deploy Relay or restart the server. Compatible Path Regression rolls back after successful re-registration on old implementations, and passes after fix; Target 46 and full 367 XCTest pass. Independent Swift run check confirms that cancel polling does not revoke registration, explicitly cancel audio still rollback. No TestFlight has been installed or uploaded yet.

### 2026-10-31: PR #18 Merge Review Supplement (not released)

the Original PR `cancel()` The new request is still waiting for the old task, and then returned directly, causing the new startup to be swallowed. Supplemental fixes use serial handover: wait for the old task to complete its own cleanup, check the current task slot, reuse alternative tasks already initiated by other observers, or perform the current request.

Added test coverage single handover after cancellation merges with multiple observers, cancels waiter does not restart audio, and restarts after consecutive cancellation. 46/367 results are original PR validation; see the consolidated validation records `handoff/2026-10-31-callkit-background-repair.md`. 

This change handles the PCM life cycle after receiving a call, and does not mean that Lock Screen Caller Delay has been fixed. The delay must still be associated with when Agent finds an incoming call, Worker receives a request, APNs accept, and iPhone receives a PushKit/Report CallKit.


## Initiate diagnostics

Existing Agent Verbose TXT export will include `call-audio` Start-up and time-consuming. Keep a limited number of stages even when full Verbose is off; only fixed stages are accepted, no numbers, call logos, keys, PCM content or server addresses are logged.

- `answer_observed`: Receive authority access status.
- `phone_start` / `engine_ready`:Start phone audio/engine ready, time consuming including microphone authorization.
- `agent_register` / `agent_ready`:Registration Agent Audio/Registration return, registration time is calculated separately.
- `pcm_ready` / `first_downlink`:PCM Handshake Success / First Submission Downline Play, Relative Phone Audio Start Timing. Received Byte is not equal to Acoustic Quality Verification.
- `failed` / `stopped`Fail or stop.
- `rollback`: start the rollback;`reason` Take only fixed values `task_cancelled`, `call_changed`, `call_not_active`, `media_owner_changed`, `route_changed`, `agent_call_inactive`, `registration_unavailable`, `registration_failed`.Do not record call identity or endpoint.

## Real Machine Acceptance

After keeping the original pairing and data overlay installed, initiate the first call with VoWLAN. After the other person answers, check the wait tone stops, two-way sound is available; hang up to see if the call page is recreated.

APNs return calls in the app background/lock screen, answer from CallKit and immediately go back to foreground, then cut back to background. Confirm `agent_ready` After persisting two-way audio, front background toggle does not appear boot `rollback`;Real hang up or system deactivate audio should stop. Check permissions waiting or registration pending, no re-pull PCM due to late completion; next call can still be answered.


Automatic tests cover slow replenishment requests, merge requests, late return failures, and hang up boundaries. Simulator tests only verify control logic and cannot prove that Samsung Cellular PCM and iPhone’s real two-way audio has been restored.
