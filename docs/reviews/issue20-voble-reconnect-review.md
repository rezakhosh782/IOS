# Issue #20: VoBLE Broken Line Recovery Review

Dates:2026-11-05Baseline:`develop` / `ead7bf8`.

Source of the problem:[Issue #20](https://github.com/kai-wu-cortex/iTamas/issues/20), Feedback Version v0.9.8.20.Issue There is no double-ended log, model, system version, or clear recurrence timing, so the reason for the first Bluetooth disconnect cannot be confirmed.

## Discovery

### P1: Occupancy of the handshake queue may not be released after a line break

Location:`iOS/iTamas/VoBLEDeviceHub.swift:202–214,288–300`; `VoBLECentralController.swift:1070–1072`.

Hub Only in ready/stopped/failed When released handshake.No error break line will enter scanning, No occupancy release; faulty line breaks may be synchronized failed → scanning, Asynchronous state subscriptions due to“The current state must equal the event state”Skipping failedRediscover the same device. handshake Check for rejection, other devices can't initiate a queuing handshake either.

This does not mean that the queue is locked every time a ready connection is disconnected:ready Occupancy has been released; defect trigger point is disconnection when the handshake has not been completed.

Suggestion: Finish with handshakes with connected generations/Failure/Cancellation of event releases ownership and does not let UI State stream assumes resource recovery.Old connection events cannot release new connection occupancy.

### P1: Missing Timeout Recovery Exit After Connection Certification Phase

Location:`iOS/iTamas/VoBLECentralController.swift:598–600,625–638,1022–1025,1064–1068`.

didConnect After unconnection timeout start service discovery, subsequent service discovery, subscription and authentication no corresponding stage timeout. If callback or authentication response does not arrive, it will stop in authentication; again connect The same peripheral And because connecting/authenticating The status is returned directly. Automatic system reconnection is also excluded from the existing timeout policy.

The control request timeout is not equal to the authentication process timeout. Hub At most 5 Sub-refuge retries do not guarantee advancing the inner state.“No auto reconnect at all”The claim is inaccurate, the actual problem is that retry may not advance the state.

Suggestion: Join the phase timeout of isolation by connection generation, distinguish between waiting users to confirm the pair code and waiting network response. Cancel the old connection and confirm the end, then start the next connection without breaking the normal call or background system reconnection.

### P1: Android Close GATT Post Residue Old Certified Owner

Location:`android/phone-control-app/src/com/itamas/voble/VoBLEGattServer.java:502–517`.

close Increases generation, close server, clear devices, Not one by one. channel.disconnect Or notice GatewayService.onDisconnected. The old server callback will then be generation Protective discard. If the normal disconnect callback is not complete before closing, the original channel the authenticatedOwner,Subscription and service sessions may still exist. iPhone Use different BLE Address will be canAuthenticate Rejected for another owner.devices It has been emptied and old device cleanup when new connected also cannot be remedied.

Recommendation: Retire all connections, certified owners, subscriptions, and media sessions at one time at closing while retaining generation Protection and persistence pairing credentials. This is source code path confirmation, no real Bluetooth switch yet/Address rotation acceptance.

### P2: Android Part of the broadcast startup failed to go into retry scheduling

Location:`VoBLEGattServer.java:88–101,144–147,351–357`; `VoBLEGatewayService.java:224–235`.

Existing 2/4/8 Second retry by onAdvertisingFailed Triggered, but startAdvertising Throw exceptions, service addition failures, and sections start Back false The path is closed only/Logs, no access to that dispatch. Service may still survive, but no longer broadcast until service is started again or Bluetooth is switched.

Suggestion:Uniform boot failure result and limited number of times to avoid recovery, clear permissions are missing, bluetooth shutdown, no retry when service is destroyed, avoid unlimited restart loop.

## Verify

- Temporary Access to Two XCTest, With real HubThe state reducer and existing RadioIOProbe Construct“Certification Interruption Line → And find out.”Timing, no wireless device operation.
- `testIssue20ReviewCleanDisconnectMustReleaseHandshakeQueue`: Failing, queuing equipment B Not created session.
- `testIssue20ReviewFailedThenScanningMustReleaseHandshakeQueue`: failure, the same assertion, proves transient failed Queues are still occupied after being skipped.
- 2 the end of the2 Anticipated assertions fail without unexpected exceptions. They are defect recurrences, not passed fixes.
- Temporary testing is restored, production source not modified.`/tmp/airsim-issue20-review-tests.log`; Temporary Test Source Snippets:`/tmp/airsim-issue20-repro.patch`（Swift Fragments, non-unity diff）.
- Contrast v0.9.8.20 With the current HEAD, VoBLEDeviceHubtheVoBLERadioController and VoBLEGattServer None of the files have changed; only the upgraded version cannot be considered that the above defects have been eliminated.

## Fix and Acceptance Sequence

1. Fix iOS Handshake ownership release, covering error-free line break,failed Tight scanningLate events and multi-device queues.
2. Increase connection/Service Discovery/Authentication stage recovery, overwrite lost callbacks, front background switching, system reconnection long-term incomplete; ensure old sub-generation events do not cancel new connections.
3. Complement Android close Clean and start failed retry, verify the Bluetooth switch,GATT To rebuild,BLE Address change and subscription re-establish.
4. Double-ended same-time window log association first disconnect:iOS disconnected Error Domain/The error code,is_reconnecting/local_cancel; Android GATT status/newState,service and broadcast life cycle. Distinguishing wireless links, system power saving, service recycling or active cancellation.

This is not fixed, installed, published or made a real call.The above fixes do not require modification Relay HTTP API Or U30Air Agent Protocol. First-break cause and long-term back-office stability after repair still require real-time verification.
