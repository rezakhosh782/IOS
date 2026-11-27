# iTamas Full Project Claude Deployment Assist

2026-10-31 Release Preparation: Apps `v0.9.8.20`, Android `0.9.8.20 (125)`, Apple `0.9.8 (152)`See you `docs/releases/0.9.8.20.md`. This round of authorization commits push VoBLE, GitHub Release, and TestFlight uploads; no worker deployment, no Linux Agent release, no change to existing Latest tags. TestFlight uses production APNs, upload/processing/outtest can be verified separately. Old candidates and authorizations below are history only.

Unpublished experimental feature: NAS/Soft Routing Self-built Domain Name TLS Directly See `docs/self-hosted-tls-direct.md`. Supports first pairing of HTTPS domain names, and actively adds HTTPS/PCM TLS routing for paired devices; along with Android private gateway and HMAC/authentication. First pairing uses temporary TLS entry, which does not expose Android plaintext pairing or AVF internal ports, and does not add background push. Optional syncing iPhone and Watch when modifying `pcm_tls` Fields, retain old route decoding, device binding, off/delete cleaning and call path fixing.

2026-10-19 Release Preparation: Apps `v0.9.8.1`, Android `0.9.8.1 (95)`, Apple `0.9.8 (95)`See you `docs/releases/0.9.8.1.md`. This round users are authorized to submit Push, Application Release and Xcode TestFlight uploads; No Relay/Add workflow/Distribute new Linux Agent, No Apps Latest. The old candidate status below is history.

2026-10-18 Preparation for Application Release: Apps `v0.9.8`, Android/Apple `0.9.8 (92)`See you `docs/releases/0.9.8.md`. Recommended Android 10–13 installation Standalone; Local dual channel and device attribution, pair/Verbose and cloud hangup confirmation fixes still have to be distinguished between test and on-device validation as described. No Relay deployment, no new workflow, no new Linux Agent binary release; TestFlight status is based on Apple actual receipt. The old baseline below remains retroactive.

Wi-Fi return recovery for workspace candidate build 85 see `docs/vowlan-network-return.md`:Android network changes to reissue NSD and isolate old callbacks, iOS limited rediscover authentication. Fixed cloud, no link change in calls, no new Relay query timer. No installation/release/lock screen on-device validation, no commitment to system hang or OEM strong stop instant recovery.

Workspace candidate build 84 for iOS native SMS removal, Android identity constraint audio Watchdog and VERBOSE TXT export see `docs/sms-deletion-audio-watchdog.md`.Not installed or published, the system mute flag shall not be considered as physical silent or on-device validation.

You’re dealing with iTamas: a multi-end project that hosts cellular calls and text messages on your Samsung Android phone, and lets your iPhone/Apple Watch use those capabilities via VoWLAN or Cloudflare Relay.

Current Release Baseline (2026-10-14): Apps `v0.9.7.1`, Android `0.9.7.1 (81)`, iOS `0.9.7 (81)`;Recommended for Android 10–13 Repair. Compatible with AVF Agent `v0.4.6`(Debian `0.4.6-1`The Relay Protocol `0.2.1`. GitHub IPA is unsigned re-signing package; maintainer uploads TestFlight separately via Xcode, upload, process and audit status cannot be confused. Maintainer iTamas Relay is `https://airsim-push.remotepilot.site`the DJOneHub `https://push.remotepilot.site` May not be used in iTamas. Old version numbers in historical Release documents are archived facts and cannot be replaced mechanically.

This version changes: iOS ”pair Android phone” local pair switch only controls this configuration package, do not write global mode; Agent auto-registration must protect this local configuration, pair and on-the-go agent write serialization. For Android API 29+ compatible branch see Share README; Old AVF recovery uses clickable notification below API 34, do not call new ActivityOptions method. `docs/cloud-pcm-resilience.md`,Users have feedback that the physical device hang up UI is no longer reproduce, sound more stable; does not represent the full model / weak network / Watch acceptance.

## Before you start

workspace candidate build 83 increase manual IP+ pairing ports, see `docs/manual-ip-pairing.md`;Not released/real Tailscale acceptance yet. Keep six-digit encryption, HMAC and PCM single session; address save is not equal to online, relinking requires authentication. Android loopback agent for userspace Tailscale, AVF must not be exposed `8575/8576` the Shell `7580`.Delete clean save address, broken chain only ends binding calls, expired asynchronous callbacks cannot override new endpoints.

Finish in turn:

1. Read the root directory `README.md`. 
2. Read the target subdirectory `README.md`Source code and testing.
3. Run `git status --short`Retain existing user changes.
4. Use of `rg` Find all references to cross-end protocols, environment variables, ports, or Bundle IDs.
5. Only modify the files required for the task and synchronize the tests and documents.
6. Installation, pairing or recovery tasks also read `docs/AVF_INSTALL_GUIDE.md` With `LLM.txt`;In the future related changes to update the root directory and corresponding components README, installation guide,`LLM.txt`, `codex.md`, `claude.md`. 

Don’t rely on old brands, old deployment domains, or memory Cloudflare/Apple behavior. Current source and locked versions are the source of fact.

## System boundaries

- `android-standalone`Recommended single APK build entry; multiplex Android implementation and enable built-in Agent, no AVF Linux dependency.
- `android/phone-control-app`: Samsung Default Phone Role, Android Telecom, SMS, VoWLAN, Pairing, AVF Start Boot and Installation Management.
- `android/phone-audio-bridge`: Shizuku `UserService`It is responsible for two-way PCM.
- `module/module-agent`Device status, control APIs, relay and media orchestration in AVF Linux.
- `module/avf-installerd`:Independent rescue installation service, installs only Debian packages verified by signature and package metadata.
- `module/packaging`A single `arm64` Debian packages, systemd units, signatures and first-time installation scripts.
- `iOS`: iPhone, Apple Watch, CallKit, PushKit, ActivityKit, SMS and Transfer Choices.
- `push-relay-worker`Cloudflare Worker, KV, Durable Objects, APNs, Dashboard and WebSocket.

Cross-component protocol changes must update producers, consumers, models, tests, and documentation at the same time.

## Mandatory safety rules

1. AVF Agent, installerd and  PCM can only listen to internal private networks or  loopback. 
2. VoWLAN Time stamp must be kept,nonce, HMAC, Routing whitelist and size limits.
3. Call PCM does not drop, log cannot contain PCM, full SMS, Push token or Secret.
4. Agent must not be updated on its own; updates, fixes and rollbacks can only be by independent  installerd Execute.
5. installerd No arbitrary execution  shell, No wrong package name is accepted. `arm64` Or the unsigned package.
6. Emergency calls are handed over to the system telephone capacity, and iTamas cannot be claimed for emergency communications.
7. Ordinary  Android App No getting around. OEM Or system signature limit is hidden/Deleted  AVF Features.
8. the AVF `/api/health` Only the agent can be reached;`8576` installerd, control token and real phone link must be verified separately. Do not hardcode unique AVF segments, or clear Terminal data or delete `current.deb` As a regular fix.

v0.4.5 is a signature trust root migration: the private key for v0.4.4 is not retained, and the old installerd rejects the new signature. `0.4.4-1` The device must be checked in the AVF Terminal `rotate-avf-key.sh`,Keep the old package and status before restoring in-app signature updates. New release private keys only exist outside of the repository in restricted storage with GitHub Actions Secret `AIRSIM_RELEASE_PRIVATE_KEY_PEM`;Signature operation must not echo or submit private keys. `docs/AVF_INSTALL_GUIDE.md`. 

Submissions or Echoes are strictly prohibited:`APNS_P8`, `DASHBOARD_TOKEN`, Cloudflare API token, Apple `.p8`Device Secret, Agent token, HMAC, Debian release private keys, Android keystore, Apple certificate/profile, real number and text message content.

## Apple Signing Rules

`com.example.airsim` is a placeholder in the source repository. Each deployer must reconfigure with his own Apple Developer Team:

- Lord of lords App: The only deployer Bundle ID.
- Watch App: Lord of lords Bundle ID Plus `.watchkitapp`.
- Live Activity: Lord of lords Bundle ID Plus `.liveactivity`.
- Notification Service Extension: Lord of lords Bundle ID Plus `.notificationservice`, With the Lord App Shared Keychain Group `$(AppIdentifierPrefix)airsim.e2e-sms`（End-to-end encrypted cloud text messaging).
- Test Target: Lord of lords Bundle ID Plus `.tests`.
- Watch companion Logo: equal to main App Bundle ID.
- Relay `ALLOWED_BUNDLE_ID`: Equal to the Lord App Bundle ID.

It is not feasible to keep someone else’s Bundle ID by changing Team or Signature Certificate. Debug token corresponds to APNs sandbox, TestFlight/App Store token corresponds to production; it cannot be mixed.

## The Relay Rule

Producers must use their own Cloudflare account, KV, Durable Objects, and custom domain names. Maintainer iTamas Worker is `airsim-push-relay`The address is `https://airsim-push.remotepilot.site`and only allow `com.eric3u.airsim`;It is not a public service for third party re-signing App. DJOneHub `https://push.remotepilot.site` Must remain independent and iTamas must not take over its hostname, KV, Durable Objects or Dashboard tokens. Clients and Agents cannot treat any historical domain as hardcoded dependencies.

As of 2026-10-08, maintainer deployments have only completed health checks and Dashboard authentication acceptances, and iTamas environments do not yet have device registrations; no real APNs, Agent heartbeats or cloud PCMs can be claimed.

`APNS_P8` With `DASHBOARD_TOKEN` It is a required worker secret:

```sh
npx wrangler secret put APNS_P8 --config wrangler.toml
npx wrangler secret put DASHBOARD_TOKEN --config wrangler.toml
npx wrangler secret list --config wrangler.toml
```

`wrangler.example.toml` the `[secrets] required` Only name is declared, no value is saved. Secret cannot write `[vars]`Git, build product or log. Execute `secret put` And the production `deploy` All external state changes can only be performed if explicitly requested by the user.

## Permit Boundaries

Use of iTamas `PolyForm-Noncommercial-1.0.0`iTamas must not be described as OSI open source software or assist in the use of iTamas for fee-based services, commercial products, internal business purposes, or other intended commercial applications unless the user provides a separate written commercial license from the copyright owner. `LICENSE`, `NOTICE` and applicable third party statements.

## Standard Validation

```sh
./android/phone-control-app/test.sh
./android/phone-audio-bridge/build.sh
./android/phone-control-app/build.sh
sh ./android/phone-control-app/verify-apk.sh
(cd module/module-agent && go test ./...)
(cd module/avf-installerd && go test ./...)
./module/packaging/test.sh
(cd push-relay-worker && npm test && npm run check)
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build-for-testing
```

Run a full set of tests before release. Document changes are performed at least `git diff --check`Relative link checking and sensitive value scanning.

## Deployment Sequence

1. Build and install Samsung  Android App, Set default phone roles and authorize  Shizuku. 
2. Launch AVF Linux and press `docs/AVF_INSTALL_GUIDE.md` Executing Bands in Debian Terminal `pipefail` and timed out signature installation command; App button is only responsible for copying, cannot be executed on guest system. `current.deb` And `8576` installerd should be restored when unavailable, not the rollback package. Run `sudo airsim-avf-pair`,Save the current dynamic AVF address and control token. The fix of the source boot script will only enter the online command after explicitly authorizing the release of a new Release.
   If `udev` With `libudev1` Exact version dependent conflict, read first `apt-cache policy` and `sudo apt-get -s -f install` Simulation results, not running automatically `apt --fix-broken install`The boot script checks the status of an existing Debian package before installing the agent.
3. Verify separately `8575` iTamas Agent(`product=airsim`), `8576` installerd, audio bridge, and Android Telecom control surface. Existing DJOneHub remains at `7575`;Old iTamas Release conflicts with it and cannot be used for co-existing installations. Terminal’s `VM is not in stopped state` The conflict should be initiated without loss, not attributed to the Agent package.
4. Use the deployer’s own  Apple Identity Configure and Sign  iOS/watchOS Engineering.
5. For remote mode, create independent  Relay Resources, Setup  Secret, dry-run Then deploy later.
6. Verify first  VoWLAN, Verify the public network  Relay, APNs sandbox/production and  Watch Link.
7. Complete Samsung call/decall, SMS, two-way audio, background wake, disconnect, restart and rollback acceptance.

## Report Format

Final replies to distinguish:

- Modified and Verified.
- Real machine or production operations that have not been performed.
- User-provided account, device, signature or domain condition is required.
- Known risks with the next step.

Don’t write dry-run as a successful deployment, don’t compile emulators as physical devices are available, and don’t write the capabilities in your code that have been accepted through the carrier network.
No Relay directed command implementation, see docs/relay-agent-routing.md: multi-Android connection slot, fixed attribution of command/call, HTTP/WSS cooling to avoid repeated requests amplification. Must be authorized separately press Relay → Android/AVF → Apple live; not deployed or published.
# 2026-10-16 Application Release Update

Apps `v0.9.7.2`: Android `0.9.7.2 (91)`, iOS `0.9.7 (91)`See you `docs/releases/0.9.7.2.md`. Recommended  Android 10–13 Upgrade  Standalone. Samsung minimum volume physical effect to be reviewed; not deployed with this app  Relay Or post  Linux Agent. The old baseline above is retained retroactively.
# Workspace Supplement: Application Update (2026-10-19, not released)

Offline instructions, settings rewatch and new app version after iOS/Android first install or upgrade `docs/app-updates.md`. Independent of AVF Linux Agent’s Latest/Debian update, auto-try daily including failure, manual retry, not automatic download, installation or release. Maintenance package instructions, Android and version need asset name included `-buildNN`You can’t use iOS build.
