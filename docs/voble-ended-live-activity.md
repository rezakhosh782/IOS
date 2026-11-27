# VoBLE hangs up after the Spirit Island is still timed (iOS Candidate 89)

## Phenomenal and Recurrence

2026-10-16 User Feedback iPhone Master iTamas 0.9.7(88)Bluetooth Call by iPhone After hanging up, the Spirit Island and lock screen still display ”In Call · Bluetooth” and timed. Previously switching Bluetooth mode of cardton, user has confirmed disappear; this fix does not restore high frequency polling.

Code and autotest reproduce a determined error path:

1. Bluetooth dialing first generates the temporary iPhone ID and writes the unified call state.
2. Android Telecom Back to Real  ID, Bluetooth coordinator has accepted it, uniform state will be different  ID As another phone call declined.
3. `applyVoBLEState` Ignoring this rejection, I still publish active records to the UI and real-time activities.
4. The hung up real ID is different from the temporary ID in the unified state,`finishVoBLECall` Skip cleaning due to identity mismatch. ActivityKit does not know for itself that the remote call has ended.

This proves that the code gap is consistent with symptoms, not equivalent to a full iOS event track on the phone; real-time results need to be checked.

## Fix

- Allow temporary ID replacement only on explicit VoBLE handovers: the source must be Agent, UUID and generation exactly the same, the old state must be connecting, and the new state can only be connecting/active. Old temporary IDs join decommissioned collections and cannot be revived; end/ended intentions must not be bypassed or replaced by other calls.
- If the machine hangs up first and the temporary ID has entered ending, only the real ID of the same UUID/generation is allowed to terminate the handover with ended/failed. No connecting/active will be accepted. End the cleanup checks the UUID/generation and merge results at the same time to avoid getting stuck in ending or mis-clearing the next call.
- No longer modifying remoteCall, CallKit, Watch or live activity first after status merge is rejected.
- Re-reads the current call after unified state filtering when active asynchronous task execution in real time, and does not capture old active data when queued.
- Live Activity Builder treats ending/ended/failed or endedAt records as inactive calls, returning to online standby/offline without generating call timing or hang-up buttons. Standby Spirit Island is reserved by the original user switch.

## Validation

Five new regressions cover normal end after ID handover, wrong UUID/generation rejection, old display data failure after hang up/wire change, end records can’t become active, and termination handover for early hang-ups under temporary ID. Verify the old behavior failed first, then verify the fix; Full iOS test 161/161, fast hang-up boundary reviewed.

Signature Release Build and signature check passed, data overlay installed to iPhone Air main ”iTamas”, device app list confirmed 0.9.7(89), startup command successfully. After the actual Bluetooth call hangs up, the magic island effect is still waiting for physical device check, not accepted with install/start impersonation call.

No Android, Relay, paired credentials, or verified audio codec queues were modified. No push or release TestFlight was submitted. Real-machine acceptance covers iPhone hang up and hang up for about 30 seconds to confirm that call timing is no longer restored, and make sure the next call is displayed properly.
