# iTamas Android AVF Agent

Unreleased Dual Channel Protocol Development: Call JSON Remains Old `id`Add an option `android_id`(Android original Telecom call ID);`/api/health` Increases `canonical_call_ids: true`. With the new AVF Bridge, iOS can combine VoWLAN/VoBLE calls from the same Android as authenticated original identity, without guessing by number/time. The old interface and the old client remain compatible; devices that do not upgrade Agent do not open new device attribution VoWLAN dialing.

Agent runs on AVF Linux environment for Samsung Android and connects the Samsung Control App, Call Audio Bridge, Cloudflare Relay with iPhone/Apple Watch client.

The current agent is published as [`v0.4.7`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.7)the Debian package `0.4.7-1`), the companion Android/iOS app is released as [`v0.9.8.10`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.10)The maintainer relay is `https://airsim-push.remotepilot.site`; `https://push.remotepilot.site` It is owned by DJOneHub only.

First installation, control token pairing,`8575` The agent can reach but `8576` installerd is not available, and the non-destructive blocking steps of Terminal start conflict, see unified [AVF Installation Guide](../../docs/AVF_INSTALL_GUIDE.md). `/api/health` Success does not mean that the installation service or pairing is ready.

## Key Duties

- Expose call, SMS, device status and diagnostic APIs.
- Receive Telecom and SMS events reported by Samsung Android.
- Distribute dial, answer, reject, hang up, DTMF and SMS commands to the Samsung Control App.
Manage Relay heartbeats, device registration, cloud commands and call media.
Verify Android controls tokens and restricts private network calls from sources.
- Monitor Samsung PCM backend and report media health status.

## Build and Test

```sh
(cd module/module-agent && go test ./...)
(cd module/avf-installerd && go test ./...)
./module/packaging/test.sh
```

Formal deployment under the repository root `module/packaging/build-avf-deb.sh` Generated single `arm64` Debian package. Agent is installed to `/usr/bin/airsim-agent`Independent Rescue Installer `/usr/lib/airsim/airsim-installerd`. 

## Required Configuration

```sh
AIRSIM_RUNTIME_PROFILE=android-avf
AIRSIM_VOICE_BACKEND=samsung_android
AIRSIM_SAMSUNG_PCM_ADDRESS=<AVF_PRIVATE_IP>:7580
AIRSIM_DATA_DIR=/var/lib/airsim
AIRSIM_ANDROID_CONTROL_TOKEN_FILE=/var/lib/airsim/control.token
```

The control token file must only be read by the Agent service account. Private address and token may not be submitted to the repository or written to public logs.

## Cloud Relay Configuration

Agent does not hardcode public domain names; it uses iPhone pair registration `relay_url`The maintainer `com.eric3u.airsim` Build Use `https://airsim-push.remotepilot.site`and DJOneHub continued to use `https://push.remotepilot.site`. Two sets of Worker, KV, Durable Objects, Device Identity and Command/Media Session are isolated from each other, and iTamas Agent cannot connect to DJOneHub Relay.

The re-signed deployer must configure his own relay address,`ALLOWED_BUNDLE_ID` and APNs credentials.Relay `/healthz` Success only proves that Worker is accessible; also verify device registration, Agent heartbeat, command pull, APNs and media WebSocket separately.

## Launch Validation

Run before restarting official service:

```sh
AIRSIM_RUNTIME_PROFILE=android-avf \
AIRSIM_VOICE_BACKEND=samsung_android \
AIRSIM_SAMSUNG_PCM_ADDRESS=<AVF_PRIVATE_IP>:7580 \
/usr/bin/airsim-agent --startup-probe voice-backend
```

Probe validates configuration, private network address, TCP connection and `AIRSIMPCM1` / `AIRSIMREADY` Shake hands.

## Interface with Samsung Control App

Samsung App Use Protected `/api/android/*` The interface is complete:

- Matchmaking Registration
- Call and text report
- Order long polling
- Order the result back.
- Health Status and Competency Inquiry

External clients must not directly access AVF internal control addresses. VoWLAN is forwarded after authentication, routing whitelisting and response size limits are performed by Samsung App.

VoWLAN to answer, reject and hang requests with JSON `call_id`, correspond to `/api/calls/status` Activity call `id`.Agent rejects expired or mismatched IDs, preventing old notifications from controlling new calls; the old client still handles it on a compatible path when the field is not carried.

## Safety and Operation

- Service running configuration fixed to `android-avf` With `samsung_android`. 
- Log hides Android control request body, text message content, device secret, and PCM data.
- Protocol fields for Relay, Android App, and Agent must be published in sync.
- Samsung live calls, SMS, restart recovery and long-term stability acceptance are required before production deployment.
- Agent itself no longer installs updates; Android App via standalone `airsim-installerd` Check signing, installation, health check and rollback.
