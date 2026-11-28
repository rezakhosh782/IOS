# 2026-10-30 Cloud Heartbeat HTTP 500 Review

Real-time Worker Log Confirmation:`/v1/events/heartbeat` Throwing
`Exceeded allowed volume of requests in Durable Objects free tier.`. 
The cloud command WebSocket interface is also affected. Not a pure local switch or pairing failed.

## This treatment

- Known DO request line exhaustion returns HTTP 503,`relay_capacity_exhausted` and
  `Retry-After: 300`; will not return heartbeat success, nor transfer high frequency write to KV.
Android auto heartbeat compliance with Retry-After (minimum 30 seconds, maximum 1 hour),
  The wait time uses a monotonous clock; manual heartbeat failure likewise postpones automatic retry.
- The manual button still allows users to actively retry and does not turn on the cloud or bypass pure local export restrictions.

## OandM Recovery and Acceptance

Deployers need to view Durable Objects usage on Cloudflare and wait for the credits to resume.
Or adjust the package after confirming the fee. Code update does not equal the amount reinstatement.
Local VoWLAN/VoBLE does not rely on this cloud heartbeat; cloud command/media functions are not guaranteed to be available.

Verification after recovery: Android manual heartbeat success; iPhone cloud self-test shows fresh Agent heartbeat;
Conduct cloud call/receive test again. Healthz success alone cannot prove DO or cloud call recovery.

Worker integrated warehouse test 64 passes; relay, routing, feedback tests for deployment snapshots
63 pass; Android HeartbeatRetryTests pass, APK build and signature check pass.
Hybrid version routing tests require Git history, are already running in the integrated repository, not in temporary snapshots.
