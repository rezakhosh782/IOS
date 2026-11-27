# iTamas Cloudflare Relay Deployment Manual

> ECS / VPS Second mode of deployment: see [Independent Relay Deployment Instructions](self-hosted/README.md).Reuse this directory business code, store and domain name separately; HTTPS/WSSand file and push.

2026-10-29 Candidates not deployed:[Feedback only allows manual upload](../docs/manual-feedback-policy.md).`/v1/feedback` Accepted only `trigger=manual`, Other trigger types in writing Notion Ex-rejection; no change after deployment APNsHeartbeat or call media.

2026-10-29 Candidates not deployed:[Feedback only allows manual upload](../docs/manual-feedback-policy.md). `/v1/feedback` Accepted only `trigger=manual`Other trigger types are rejected before writing Notion; online deployment takes effect without changing APNs, heartbeats or call media.

Unreleased v2 directional command protocol, v1 security compatibility and live order see [Multiple Android Route Instruction](../docs/relay-agent-routing.md). Production is not deployed; media connection path and storage namespace are unchanged.

`push-relay-worker/` It is responsible for public network control, APNs push, status synchronization, command queues and call media relay between iTamas iPhone, Apple Watch, Live Activity and Android Standalone’s built-in Agent (or the old AVF Agent). iTamas and DJOneHub should use isolated Workers, KV, Durable Objects and domain names; iTamas production domains for maintainers of this project are `https://airsim-push.remotepilot.site`Other deployers should switch to their own domains controlled by Cloudflare.

> The domain name, Cloudflare resource, Apple Team ID, and key in this article must all be replaced with the deployer’s own values. Do not reuse KV, Durable Objects, Dashboard token, Device Secret, or APNs private keys from other iTamas environments.

## Maintainer Deployment Status (2026-10-09)

| Project | Status |
| --- | --- |
| Worker | `airsim-push-relay` |
| Custom Domain | `https://airsim-push.remotepilot.site` |
| `ALLOWED_BUNDLE_ID` | `com.eric3u.airsim` |
| Worker protocol version | `/healthz` Report `0.2.1` |
| Companion App Release | [`v0.9.6`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.6) |
| the AVF Agent | [`v0.4.6`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.6)the Debian package `0.4.6-1` |
| Storage | iTamas Special `DEVICES` the KV and `MEDIA`, `STATUS`, `COMMANDS` Durable Objects |
| Secret | `APNS_P8`, `DASHBOARD_TOKEN` Name is configured; value is not in repository |
| DJOneHub Isolation | `https://push.remotepilot.site` Continue to return `djonehub-push-relay` |

Verified iTamas `/healthz` Back `airsim-push-relay`the Dashboard Anonymous API Return `401`Correct Bearer token return `200`. The number of devices and events in the iTamas environment at record check is 0, so this only proves that infrastructure, routing, and Dashboard authentication are ready, not that real device registration, PushKit/APNs, Agent heartbeat, commands, or PCM media have been passed.

The address is only maintained `com.eric3u.airsim` Signature build, not a public multitenant Relay. Any deployer using their own Apple Developer Team and Bundle ID must create their own Worker, KV/DO, hostname, Secrets, and APNs configuration.

## 1. Implementation in the Warehouse

Key documents:

| File | Uses |
| --- | --- |
| `src/index.mjs` | HTTP/WebSocket API, Device Authentication, APNs JWT and Push, Command and Media Relay |
| `src/status-store.mjs` | Device, Heartbeat, Relay Status and Dashboard Event Persistence |
| `src/dashboard.mjs` | Protected OandM Panel and Virtual Caller Test |
| `wrangler.example.toml` | Cloudflare Worker, KV, Durable Objects and Variable Templates |
| `test/relay.test.mjs` | Registration, Certification, Push, Command and Protocol Testing |

The current backend contains:

- `POST /v1/devices/register`:iPhone/Watch/APNs token is registered.
- `POST /v1/live-activities/register`:Live activity update token registration.
- `POST /v1/events/call`, `/call-owner`, `/call-state`, `/sms`: Call, call status and SMS events.
- `POST /v1/events/heartbeat`, `/v1/devices/status`: Agent Heartbeat and Device Status.
- `/v1/commands/*`, `/v1/calls/:uuid/actions*`: Device command and call action.
- `/v1/calls/:uuid/connect`, `/v1/devices/:deviceID/commands/connect`: WebSocket is certified.
- `GET /healthz`, `GET /dashboard`: Health check and operation interface.

Data responsibilities are as follows:

- `DEVICES` KV: Disaster image of device and state, short-term relay data.
- `STATUS` Durable Object: Device registration authority records, Agent heartbeats, and Dashboard events.
- `COMMANDS` Durable Object: Command queues, results, and commands for each device.
- `MEDIA` Durable Object: A two-way media session for each call.

## 2. Apple side premise

### 2.1 Apple Developer and Real Machine Signature

Requires a valid Apple Developer Program team and a Mac that can be used for live debugging. This repository is source-visible, non-commercial projects only, without the original author’s App ID, development team permissions, certificates, or provisioning profile. `com.example.airsim` Just a placeholder that is not available directly; each deployer must change to a unique reverse domain name identity that they control and re-sign with their own Apple Developer Team.

For example, having `example.org` The deployer can choose `org.example.airsim`the Lord of ApptheWatch ApptheLive Activity Extension and Notification Service Extension Create four Explicit App ID: 

| Target | Placement Bundle ID | Replacement rules |
| --- | --- | --- |
| iTamas | `com.example.airsim` | Change to deployer's own master Bundle ID, For example, `org.example.airsim` |
| iTamasWatchApp | `com.example.airsim.watchkitapp` | Must be the Lord Bundle ID Plus `.watchkitapp` |
| iTamasLiveActivityExtension | `com.example.airsim.liveactivity` | Must be the Lord Bundle ID Plus `.liveactivity` |
| iTamasNotificationService | `com.example.airsim.notificationservice` | Must be the Lord Bundle ID Plus `.notificationservice`; No own APNs topic |

Must be modified at the same time before first build:

1. Xcode → Signing & Capabilities The middle four Target the Team and Bundle Identifier.
2. Watch Target the `WKCompanionAppBundleIdentifier`, Make it equal to the new master App Bundle ID.
3. `wrangler.toml` the `ALLOWED_BUNDLE_ID`, Make it equal to the new master App Bundle ID.
4. Apple Developer The middle four Explicit App IDthecapabilities And correspond provisioning profile.
5. Debug/Release Actual signature entitlementtheRelay Registration field and all APNs topic.

Do not try to register or sign the original author in the repository history; it is not a source user. `DEVELOPMENT_TEAM` Not enough either, four Bundle IDtheWatch companion Relationships and Relay allowlist It has to be revised together.

Lord of lords App and Watch App Needed Push Notifications capabilityThe Lord App the Background Modes Include at least Voice over IP and Remote notifications; This project also uses background audio.Live Activity Target It needs to be right ActivityKit Configuration. Main App With Notification Service Extension Needed Keychain Sharing, Share `$(AppIdentifierPrefix)airsim.e2e-sms`, For end-to-end encrypted text messages; when not turned on App Encryption will not be enabled.

The main App element of the repository contains:

```xml
<key>aps-environment</key>
<string>$(APS_ENVIRONMENT)</string>
```

Debug is currently mapped as `development`and use the relay `sandbox` APNs environment; Release maps to `production`Please sign after `.app` Check the final element, don’t just look at the source code:

```sh
codesign -d --entitlements :- /path/to/iTamas.app
```

`com.apple.developer.calling-app` and `com.apple.developer.messaging-app` An Apple-administered entity. The product can only be checked if the team account is authorized and the provisioning profile does contain them; otherwise, Apple’s capability application should be completed or removed from the target configuration first. Service-side workflows pushed by normal CallKit UI and PushKit VoIP do not automatically obtain these two managed entities.

### 2.2 Relationship between CallKit, PushKit and Certificate

- **Develop/distribute certificates and provisioning profile**: for signing apps, installing them to physical devices, and putting the right `aps-environment` Write to the App Entity.
- **PushKit**The iPhone is via `PKPushRegistry` Get a VoIP token; after receiving the VoIP push, the App must promptly report incoming calls to CallKit.
- **CallKit**Responsible for system call interface and call lifecycle; it does not have a separate Relay server certificate.
- **APNs Server Authentication Key**Relay is downloaded by Apple Developer. `AuthKey_<KEY_ID>.p8`Key ID and Team ID create the ES256 provider JWT, and then connect to APNs.

This project uses APNs token-based authentication, not `.p12` TLS certificate. Enable the Apple Push Notifications service on the Keys page of Apple Developer when you create a key, download `.p8`Log the Key ID and log the Team ID from the Membership page.`.p8` Usually only one download is allowed and must be put in a password manager; do not commit to Git.

APNs topic used by Relay:

| Scenes | `apns-push-type` | topic |
| --- | --- | --- |
| iPhone Caller | `voip` | `${ALLOWED_BUNDLE_ID}.voip` |
| Watch the Call | `voip` | `${ALLOWED_BUNDLE_ID}.watchkitapp.voip` |
| Ordinary Notifications/SMS | `alert` Or `background` | `${ALLOWED_BUNDLE_ID}` |
| Live Activity | `liveactivity` | `${ALLOWED_BUNDLE_ID}.push-type.liveactivity` |

Relay is based on the registration record `environment` Select `api.sandbox.push.apple.com` Or `api.push.apple.com`Tokens generated by development signatures cannot be sent to production, nor can production tokens from TestFlight/App Store be sent to sandboxes.

## 3. Cloudflare Premise

Need to:

- A Cloudflare account; when customizing a domain name, the zone must be in that account.
Node.js 20 or later.
- The Wrangler version locked in this directory, using `npx wrangler` Calls to avoid global version differences.
- A new KV namespace; Durable Objects are created by migration in the configuration on first deployment.

Install the dependency and log in:

```sh
cd push-relay-worker
npm ci
npx wrangler login
npx wrangler whoami
```

Instead of using interactive logins in CI, use the Cloudflare API token with minimal permissions and provide it as a CI Secret; do not write to the repository.

## 4. Create the Wrangler Configuration

### 4.1 Creation of KV

```sh
npx wrangler kv namespace create DEVICES
```

The command returns the namespace ID. Copy the template:

```sh
cp wrangler.example.toml wrangler.toml
```

Then edit `wrangler.toml`: 

```toml
[vars]
APNS_TEAM_ID = "YOUR_APPLE_TEAM_ID"
APNS_KEY_ID = "YOUR_APNS_KEY_ID"
ALLOWED_BUNDLE_ID = "org.example.airsim"
WEBRTC_TRANSPORT_READY = "false"
WEBRTC_ROLLOUT_PERCENT = "0"

[[kv_namespaces]]
binding = "DEVICES"
id = "YOUR_KV_NAMESPACE_ID"
```

Do not rename code dependent `DEVICES`, `MEDIA`, `STATUS`, `COMMANDS` binding, and do not delete or rearrange existing Durable Object migration tags. After the initial deployment of the production environment, subsequent schema changes must be added.

### 4.2 Configure a Custom Domain Name

Production environment advised to close `workers.dev` and configure custom domain:

```toml
workers_dev = false

[[routes]]
pattern = "airsim-push.remotepilot.site"
custom_domain = true
```

will be in the example `pattern` Change to iTamas-specific hostname, for example `airsim-push.remotepilot.site` Or `airsim-push.example.com`. Custom Domain deployments create DNS records and issue certificates by Cloudflare; this hostname cannot pre-existing conflicted CNAME. Do not bind iTamas Worker to the one hosting DJOneHub `push.remotepilot.site`Do not reuse DJOneHub’s KV, Durable Objects or Dashboard tokens.

### 4.3 Write to Secret

Ordinary variables can be saved in `wrangler.toml`, but the following two values are **Required Worker Secret**: 

| The Secret Name | Content | Uses |
| --- | --- | --- |
| `APNS_P8` | Apple `AuthKey_<KEY_ID>.p8` Full PEM text, including the BEGIN/END line | Relay creates APNs provider JWT, which must be associated with `APNS_KEY_ID` and `APNS_TEAM_ID` It’s on the same Apple team. |
| `DASHBOARD_TOKEN` | A standalone random Bearer token generated by the password manager, with a minimum of 32 random bytes recommended; it is not a Cloudflare API token | Protection `/dashboard/api/summary` and `/dashboard/api/virtual-call` |

`wrangler.toml` The configuration in it is:

```toml
[secrets]
required = ["APNS_P8", "DASHBOARD_TOKEN"]
```

This configuration **Declare only Secret Name**,does not set nor upload secret values. It lets Wrangler identify desired secrets when developing/type generation locally and checks for missing items when deployed. Never write the following `wrangler.toml` Or `[vars]`: 

```toml
# Error Example: Submitting real values is strictly prohibited
APNS_P8 = "-----BEGIN PRIVATE KEY-----..."
DASHBOARD_TOKEN = "Real Management Token"
```

#### Interactive Addition to Cloudflare

Finish first `wrangler.toml` Account Resources, Bundle ID, and Domain Name Configuration, then do:

```sh
npx wrangler secret put APNS_P8 --config wrangler.toml
npx wrangler secret put DASHBOARD_TOKEN --config wrangler.toml
npx wrangler secret list --config wrangler.toml
```

Paste when the first command prompts input `.p8` Full multi-line content; second command pastes random tokens generated by password manager.`secret list` Only Secret names are displayed, no values are displayed. Cloudflare Current `wrangler secret put` A new Worker version is created and immediately deployed, so adding, modifying, or rotating Secrets in an online environment should be considered a production release.

Do not use it directly when publishing with progressive versions `secret put`And change to:

```sh
npx wrangler versions secret put APNS_P8 --config wrangler.toml
npx wrangler versions secret put DASHBOARD_TOKEN --config wrangler.toml
```

This creates only a new version and then releases it through the version deployment process.

#### First deployment or CI upload two secrets simultaneously

To avoid two updates, you can temporarily create something that has been ignored by Git locally or in CI. `.env.production`: 

```dotenv
APNS_P8="-----BEGIN PRIVATE KEY-----\nFull private key content\n-----END PRIVATE KEY-----"
DASHBOARD_TOKEN="Random values generated by password manager"
```

Then upload the code and two secrets at once:

```sh
npx wrangler deploy \
  --config wrangler.toml \
  --secrets-file .env.production
```

The CI should dynamically generate this temporary file from the platform’s Secret Store, destroy it after the task, and cannot put it into a cache or build product.`--secrets-file` Is incremental: Existing Secrets that are not included in the file are retained and are not automatically deleted.

#### Local development

Local `wrangler dev` Can use unsubmitted `.dev.vars`: 

```dotenv
APNS_P8="-----BEGIN PRIVATE KEY-----\n...\n-----END PRIVATE KEY-----"
DASHBOARD_TOKEN="replace-with-a-local-only-random-token"
```

Presence `.dev.vars` Do not mix `.env`Because it was declared `secrets.required`Only the two names listed are loaded as Secret, and missing items produce warnings.`.dev.vars*`, `.env*`, `wrangler.toml` And all `.p8` It has been `.gitignore` Exclusion.

## 5. Validate and deploy

Run the repository test and syntax check first:

```sh
npm test
npm run check
npx wrangler deploy --dry-run
```

Verify that the Worker name, KV ID, Durable Object bindings, and route in the output belong to the target environment, and then deploy:

```sh
npm run deploy
```

Verify:

```sh
curl --fail --show-error https://airsim-push.remotepilot.site/healthz
```

The expected response is similar:

```json
{"ok":true,"service":"airsim-push-relay","version":"0.2.1"}
```

The Dashboard page is located in `/dashboard`. Its API uses the Bearer token:

```sh
curl --fail --show-error \
  -H "Authorization: Bearer ${AIRSIM_DASHBOARD_TOKEN}" \
  https://airsim-push.remotepilot.site/dashboard/api/summary
```

Do not expose real tokens in shell history, screenshots, or tickets.

## 6. Configure the iOS App

the Master App `Info.plist` Read from the build settings:

- `AIRSIM_PUSH_RELAY_URL`:For example `https://airsim-push.remotepilot.site`Do not follow the trail.
- `AIRSIM_APNS_ENVIRONMENT`Use of Debug `sandbox`Use of Release/Test Flight `production`. 
- `APS_ENVIRONMENT`The Debug is `development`the Release for `production`It must be consistent with the signature profile.

This can be set up in Xcode Target’s Build Settings, or it can be overridden when automating a build:

```sh
xcodebuild \
  -project iOS/iTamas.xcodeproj \
  -scheme iTamas \
  -configuration Debug \
  AIRSIM_PUSH_RELAY_URL=https://airsim-push.remotepilot.site \
  AIRSIM_APNS_ENVIRONMENT=sandbox \
  APS_ENVIRONMENT=development
```

Formal pack changeover `Release`, `production` and distribute signatures. Don’t let users enter the app `.p8`The APNs private key belongs to the Relay only.

## 7. How to auto-register

Wrangler is only responsible for deploying Worker, binding KV/DO, configuring domain names and secrets,**Do not generate or write APNs tokens for each device**. Device accession is done automatically by signed apps:

1. Register PushKit when the app is first launched, and apply for normal notification permission separately; the system returns VoIP token and normal APNs token respectively, Watch and Live Activity tokens can be added later.
2. App is generated and stored locally `device_id` With `device_secret`. 
3. App Put  token, Bundle ID, APNs The environment,Relay URL and media competencies submitted to `POST /v1/devices/register`and to the assigned agent.
4. Relay Validation  Bundle ID, token Format and Environment, Save `device_secret` The hash does not keep the plain text secret;`STATUS` Durable Object is the authority record, KV is the mirror/fallback.
5. The same `device_id` Subsequent registrations must provide the same Secret. App is automatically re-registered when system updates or APNs tokens rotate.

So the right thing to do with “Join a Device” is: install signed apps → set Relay URL → pair with agent → turn on cloud mode/notifications → keep the app foreground once until registration is successful. Do not maintain a list of devices in your Wrangler file or prefill KV manually.

Use place values to check API shapes only when diagnosing test environments:

```sh
curl --fail-with-body \
  -H 'Content-Type: application/json' \
  -d '{
    "device_id":"test-device-01",
    "device_secret":"replace-with-at-least-16-random-characters",
    "voip_token":"00112233445566778899aabbccddeeff",
    "alert_token":"",
    "watch_voip_token":"",
    "live_activity_push_to_start_token":"",
    "bundle_id":"org.example.airsim",
    "environment":"sandbox",
    "media_transport":"legacy_pcm"
  }' \
  https://airsim-push.remotepilot.site/v1/devices/register
```

Do not copy this example Secret to production devices. Production Secrets should be randomly generated by the App and saved in Keychain.

## 8. On line acceptance

Execute it once with the Debug real package and the Release/TestFlight package:

1. `/healthz` Normally, Dashboard can be read with tokens, but anonymous access to API returns `401`. 
2. iPhone installation package `aps-environment` With `AIRSIM_APNS_ENVIRONMENT` Consistent.
3. After the app starts registration successfully, Dashboard appears registration event.
4. After the lock screen, App background and App are recycled, VoIP push can still appear CallKit interface.
5. Answer, reject, hang up and timeout events can be returned to the agent, repeating events will not generate a second call.
6. The ordinary notice,Watch Call and  Live Activity Verify your own separately  topic. 
7. Agent The broken line,Secret Errors, expired orders and media authentication failures were all rejected.
8. `WEBRTC_TRANSPORT_READY=false` When keeping `legacy_pcm`Adjust the rollout separately when preparing grayscale.

## 9. Common faults

| Phenomenal | Priority check |
| --- | --- |
| `APNs credentials are incomplete` | `APNS_TEAM_ID`, `APNS_KEY_ID` and `APNS_P8` In the same environment |
| APNs `InvalidProviderToken` | Team ID/Key ID `.p8`Is the Worker Time and PEM Content Correct? |
| APNs `BadDeviceToken` | Sandbox/production is mixed, token has been rotated |
| APNs `DeviceTokenNotForTopic` | Bundle ID, provisioning profile, `.voip`/Watch/Live Activity topic is consistent |
| Sign up `400` | At least one token, hex format, Bundle ID, Watch Bundle ID, and environment field |
| Sign up `401` | Same `device_id` Used differently `device_secret`; don’t directly cover production records |
| Caller Interface `409` | The device does not have an iPhone or Watch VoIP token |
| Dashboard `503` | `DASHBOARD_TOKEN` Not configured yet |
| `Exceeded allowed volume of requests in Durable Objects free tier` | The Durable Objects request amount is exhausted on the same day of your Cloudflare account; `STATUS`, `COMMANDS`, `MEDIA` Packet check call volume.`/commands/connect` It is a failed entry, not necessarily the main source of consumption. The free credit resets at 00:00 UTC (08:00 CEST); you must check the HF client poll or reconnect after recovery. |
| Custom Domain Deployment Failed | hostname Whether there is already a conflicting CNAME/Worker route, whether zone belongs to the current account |

Watch for redaction when viewing live logs:

```sh
npx wrangler tail
```

Logs must not be logged `.p8`Full APNs token, device secret, full phone number or media content.

## 10. Safety and Rollback

- Secret is only managed through Wrangler Secret/CI Secret; rotates and revokes old values immediately at Apple/Cloudflare when the key is suspected to be leaked.
- Dashboard token is separated from Device Secret and the device cannot call the Dashboard management API.
- Workers only store device secret hash; media connections also verify call UUIDs, roles, generation, and single call secrets.
- APNs payload is uniformly limited to 4096 bytes in this implementation. Text message body appears twice in push (`aps.alert.body` With `content`), It can still be put in. 4096 The longest prefix of bytes (at most  700 Add ”...” to the end and mark `content_truncated: true`More than 600 words in Chinese will be cut off.
- End-to-end encrypted text messages (`/v1/events/sms` Strap `e2e` Envelope, see issue #24): 
  - Envelope Format:`v` For the numbers `1`; `kid` For  8 bit lower case hexadecimal;`n` is unfilled base64url, exactly 16 characters (12 bytes nonce);`ct` For No Fill  base64url, 23–8192 One character  16 Byte  GCM tag). will also decode and reencode validation  ct For the norm  base64url, Reject impossible lengths with non-zero tail fill bits; other keys discard.
  - Push only top level `event`, `delivery_id`, `agent_id`, `timestamp`, `e2e`. `aps` For the placeholder copy ”iTamas/New SMS”, with `mutable-content: 1`, `content-available: 1`, `thread-id` For `airsim-sms-agent-<agent_id>`(up to 64 characters), replaced by iPhone decryption. Even if requested `sender`, `content` Or `code`Nor will it be put in.
  - Envelope format is not returned `400 {"error":"invalid encrypted SMS"}`Push more than 4096 bytes (Relay cannot truncate the ciphertext) `400 {"error":"encrypted SMS too large"}`. Both are processed before the record goes to heavy, corrected with the same `delivery_id` Reissues will still push.
  - These two bodies are interfaced to Android, literals cannot be changed: Android only abandons a text message when Relay returns the exact spec body (`CloudSMSUploader.rejected()`Android versions that support encryption must add them to the waiver list or try again.
  - `/healthz` the `capabilities.e2e_sms` Relay supports this format.
- Keep the previous worker version before release. Roll back the worker version in case of failure, and do not delete KV namespace or Durable Object migration.
JSON and media protocol changes for Worker, Agent, iOS/watchOS must be compatible with older clients or synchronized releases.

## 11. AI Assisted Deployment

The same directory `codex.md`, `claude.md` and `LLM.txt` Provides warehouse facts, security perimeters, and acceptance sequences for deployment assistants. They are not a substitute for Apple/Cloudflare permissions held by the operator or contain real credentials.

## 12. Official Reference

- Apple: [Communicate with APNs using authentication tokens](https://developer.apple.com/help/account/capabilities/communicate-with-apns-using-authentication-tokens), [Sign up to receive remote notifications](https://developer.apple.com/documentation/usernotifications/registering-your-app-with-apns), [Response to PushKit VoIP Notifications](https://developer.apple.com/documentation/pushkit/responding-to-voip-notifications-from-pushkit), [Send and receive VoIP calls with CallKit](https://developer.apple.com/documentation/callkit/making-and-receiving-voip-calls). 
- Cloudflare: [Wrangler Configuration](https://developers.cloudflare.com/workers/wrangler/configuration/), [Custom Domains](https://developers.cloudflare.com/workers/configuration/routing/custom-domains/), [Workers Secrets](https://developers.cloudflare.com/workers/configuration/secrets/), [Create a KV namespace](https://developers.cloudflare.com/kv/get-started/), [Durable Object migrations](https://developers.cloudflare.com/durable-objects/reference/durable-objects-migrations/). 

### Encrypted SMS Upline Boundaries

the Relay `e2e_sms: 1` Envelope forwarding capability is declared only; this PR does not generate content keys, nor does it enable Android encryption or iOS decryption. The current client continues to send plaintext SMS messages. End-to-end encryption can be claimed only after subsequent Android/iOS dual-ended ability negotiation, key isolation and Notification Service Extension are completed.
