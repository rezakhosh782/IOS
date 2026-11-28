# PR #34 Front Desk Service Start Integration

2026-11-10, Goals developThe original PR head: 51fbd09b82813342e5168a4ffecc33a6bf8c189a.

## Retention and Adjustment

- Retain three services concurrently start de-heavy,Standalone Elevate the front desk in advance, as well as test annotation piles.
- Unification ServiceStartGate, Distinguish RUNNING / PENDING / REQUESTED / REJECTED.
  Launch Back null Or throw exception lifting pending; Service destruction can be restarted; late old instance destruction will not clear new instances.
  gating is an in-process request de-heavy, does not represent Android It would have created multiple Service Instances.
- Runs VoBLE Again start when merging broadcast recovery requests in main thread. multiplex GATT.start The Impotency of semantics,
  Reset Retry Budget, Not Off GATT, authentication session or media. Destroy/Queue callback fails after instance replacement.
- Start up use BridgeNotification.startup, Only basic channels, icons, titles and statuses, no preferences read,
  SIM Query or cut card action builds; subsequent routine status updates continue to provide full notification.
- Revocation PR The release version is increased, 0.9.8.24 / 135.Remain until the next official release of unified update.
- No change HTTP/POST The agreement,Go AgenttheWorkertheiOS Or U30Air; No need to notify device thread synchronization protocols.

## Verify

- `sh android-standalone/test.sh` Passed in full, containing Android JVM regression, audio bridge testing and DEX Build,
  Standalone Debug APK build, cloud calling, gateway lifecycle, dial-up ownership, pure local export and Manifest Check-in.
- New ServiceStartupTests 13 Item Check:16 Road concurrent requests, wait to create, repeat start, empty return, platform reject,
  destroy restart, late destroy, restore request merge, delay execution, discard after destruction and Handler Retry after rejection.
- New Actual VoBLEGatewayService Method Regression: Existing Services start Resuming broadcast retry budget, not requesting new
  OS Services are initiated and ongoing media identities are retained.`test-gateway-lifecycle.sh` Passed again.
- PR #35 the CaptureAuditCompatTests 16 The inspection is continued;`git diff --check` Through.

## Acceptance Boundaries

Host test not simulated Android Front desk service time limit or real Bluetooth RF. Still required at contributor report Motorola / Pixel
and the existing Samsung,Redmi Cold start, repeated pairing/Registration, return to front desk after broadcast retry exhaustion, permission changes,
Service rebuild and call back to front desk. Not automatically installed, made calls, deployed or posted.

This change reduces startup critical path effort and does not guarantee ForegroundServiceDidNotStartInTimeException: 
Application Initialization, System Scheduling and ROM Behavior can still affect time limits.pending Only in system explicit rejection or lifecycle
Uncheck and unrequited requests for front desk service.
