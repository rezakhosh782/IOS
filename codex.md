# iTamas Full Project Codex Deployment Assist

2026-10-31 Release Preparation: Apps `v0.9.8.20`, Android `0.9.8.20 (125)`, iOS/Watch/Live Activity `0.9.8 (152)`See you `docs/releases/0.9.8.20.md`. User authorizes this round to submit VoBLE, GitHub Release and TestFlight uploads; do not deploy Worker, do not publish Linux Agent, do not change existing Latest tags. TestFlight must use production APNs, upload/process/extest status separately recorded. The following versions and authorizations are history only and cannot be extended for future tasks.

Unpublished experimental feature: NAS/Soft Routing Self-built Domain Name TLS Directly See `docs/self-hosted-tls-direct.md`. Supports first pairing of HTTPS domain names, and actively adds HTTPS/PCM TLS routing for paired devices; along with Android private gateway and HMAC/authentication. First pairing uses temporary TLS entry, which does not expose Android plaintext pairing or AVF internal ports, and does not add background push. Optional syncing iPhone and Watch when modifying `pcm_tls` Fields, retain old route decoding, device binding, off/delete cleaning and call path fixing.

2026-10-19 Release Preparation: Apps `v0.9.8.1`, Android `0.9.8.1 (95)`, iOS/Watch/Live Activity `0.9.8 (95)`See you `docs/releases/0.9.8.1.md`. User authorizes this round to submit push, GitHub Release and upload TestFlight via Xcode; No Relay deployment, no new workflow, no Linux Agent release. Apps do not have Latest, reserved Agent v0.4.6; Apple upload/processing/audit respectively confirmed. The old candidate status is traced below.

2026-10-19 Workspace app update feature (not released)See `docs/app-updates.md`:iOS/Android first/upgrade version description and settings rewatch, apply new version check; anonymous GitHub Release list is automatically tried once a day, manually can retry, do not access Relay, do not install automatically, do not use the latest entry of Linux Agent. Subsequent release must be synchronized maintenance package summary, Android build detection requires APK file name included `-buildNN`No Android versionCode from iOS build, no automatic release or installation.

2026-10-18 Preparation for Application Release: Apps `v0.9.8`, Android/iOS/Watch/Live Activity `0.9.8 (92)`See you `docs/releases/0.9.8.md`. Includes local dual-channel/multi-device attribution and Android confirmation hang-up receipt; top local switch is derived from existing mode. Recommended for Android 10–13 install Standalone; multi-Android and latest audio/cloud hang-ups are still pending final real-time verification. No Relay deployment, no new workflow, no release of new Linux Agent binary; TestFlight upload and processing/audit must be verified separately.

2026-10-16 App Release Update: Apps `v0.9.7.2`, Android `0.9.7.2 (91)`, iOS `0.9.7 (91)`See you `docs/releases/0.9.7.2.md`;Recommended for Android 10–13 upgrade Standalone. Follow-up candidate features are included, but Samsung minimum volume and more background/OEM scenarios are still pending; no Linux Agent binary updates, no workflows added, no Relay released with the app. The earlier baseline below remains retroactive.

This article provides the AI coding agent with facts sources, build order, deployment boundaries and security constraints for iTamas’s full warehouse. Read the root directory before starting the task `README.md`Read the README and actual source code of the modified component. Also read when it comes to AVF installation, pairing, or recovery `docs/AVF_INSTALL_GUIDE.md` and `LLM.txt`Source code and tests are protocol facts; this article cannot replace them.

Current Release Baseline (2026-10-14): Apps `v0.9.7.1`, Android `0.9.7.1 (81)`, iOS `0.9.7 (81)`;Recommended for Android 10–13 Repair. Compatible with AVF Agent `v0.4.6`(Debian `0.4.6-1`The Relay Protocol `0.2.1`. GitHub IPA is unsigned re-signing package; maintainer uploads TestFlight separately via Xcode, upload, process and audit status cannot be confused. Maintainer iTamas Relay is `https://airsim-push.remotepilot.site`the DJOneHub `https://push.remotepilot.site` May not be used in iTamas. Old version numbers in historical Release documents are archived facts and cannot be replaced mechanically.

This version changes: iOS ”pair Android phone” local pair switch only controls this configuration package, do not write global mode; Agent auto-registration must protect this local configuration, pair and on-the-go agent write serialization. For Android API 29+ compatible branch see Share README; Old AVF recovery uses clickable notification below API 34, do not call new ActivityOptions method. `docs/cloud-pcm-resilience.md`,Users have feedback that the physical device hang up UI is no longer reproduce, sound more stable; does not represent the full model / weak network / Watch acceptance.

## 1. Objective of the project

Same-network VoWLAN recovery for workspace candidate build 85 see `docs/vowlan-network-return.md`. Android observes Wi-Fi Network/Interface/Address change and reissue NSD, expired registration callback must be isolated generationally; limited recertification after iOS path change, only priority back to local when automatic mode is idle. Fixed cloud unchanged, no link change in call, no new Relay timer added.

Workspace candidate build 84:iOS SMS delete only native, hash mark atom save anti-reflow;Android Watchdog only fixes confirmed remote calls, up to three times, cool down 15 seconds, do not restart PCM/system audio, do not automatically hang up.TXT export with old AVF cloud limit see `docs/sms-deletion-audio-watchdog.md`.Not installed or published, no dual on-device validation can be claimed.

Workspace candidate build 83 Added manual IP+ pairing port, see protocol and usage instructions `docs/manual-ip-pairing.md`,Not published or real Tailscale acceptance yet. Manual entry cannot rely on Bonjour; save address does not equal authentication online. Support LAN and `100.64.0.0/10`,Android userspace Tailscale agent requires explicit loopback gateway, still performs HMAC/nonce/timestamp and PCM single session check; AVF/Shell internal interface must not be open. Device removal must clean manual address, old asynchronous detection must not overwrite switched endpoints, broken chain cleanup only operates the bound call ID.

iTamas uses Android phones as cellular and SMS terminals:

- Recommended Android Standalone APK docks Android Telecom, SMS, Shizuku Audio Bridge and has Agent built-in in foreground service.
- Built-in Agent to maintain device status, command orchestration, Relay session and media status without AVF, Terminal, Debian,`8575/8576` Or `airsim-installerd`. 
- Old Android AVF Agent with `airsim-installerd` For compatibility and fallback only.
- iPhone and Apple Watch use call and text capabilities via VoWLAN or Cloudflare Relay.
Cloudflare Relay is responsible for public network events, APNs, command queues, Dashboard and media relays.

Don’t describe iTamas as a soft SIM, carrier alternative, or emergency call service. Do not revert to historical branding, historical hardware module schemes, or instructions that are inconsistent with the current Samsung Android architecture.

Use of iTamas `PolyForm-Noncommercial-1.0.0`,is a source-visible project and not OSI open source software. It only assists individuals with learning, research, experimentation and other non-commercial use as specified in the license; `LICENSE`, `NOTICE` and third party statements.

## 2. Component Map with Fact Sources

| Range | Read first | Core entry | Validate the command |
| --- | --- | --- | --- |
| Android Standalone | `android-standalone/README.md` | `android-standalone/`, `android/phone-control-app/src/` | `./android-standalone/test.sh` |
| Samsung Control App | `android/phone-control-app/README.md` | `android/phone-control-app/src/`, `build.sh` | `./android/phone-control-app/test.sh` |
| Samsung Audio Bridge | `android/phone-audio-bridge/README.md` | `android/phone-audio-bridge/src/`, `run-device-bridge.sh` | `./android/phone-audio-bridge/build.sh` |
| AVF Agent | `module/module-agent/README.md` | `module/module-agent/main.go`, `router.go` | `(cd module/module-agent && go test ./...)` |
| AVF Installer | `module/packaging/README.md` | `module/avf-installerd/` | `(cd module/avf-installerd && go test ./...)` |
| Debian Release | `module/packaging/README.md` | `module/packaging/build-avf-deb.sh` | `./module/packaging/test.sh` |
| iOS / watchOS | `iOS/README.md` | `iOS/iTamas.xcodeproj`, `iOS/iTamas/` | `xcodebuild ... build-for-testing` |
| Cloudflare Relay | `push-relay-worker/README.md` | `push-relay-worker/src/index.mjs` | `(cd push-relay-worker && npm test && npm run check)` |
| Agreement | `docs/` | VoWLAN Pairing Documents with Samsung Hotspot | Control and testing |

When modifying a cross-component protocol, you must search all producers, consumers, models, persistence fields, tests, and documents at the same time. Don’t just modify one end.

## 3. Indestructible architecture contract

1. Android end for Samsung Android and system phone ability, emergency call back to system phone app.
2. AVF Linux Just post one `airsim-avf-agent_<version>-<release>_arm64.deb`Hardware differences are handled by the Android App’s ability detection and adaptation layer.
3. The main agent is not updated. Android App calls stand alone `airsim-installerd` Complete inspection, installation, repair and rollback.
4. Installer Only accept package names `airsim-avf-agent`, architecture `arm64` Ed25519 signed a valid Debian package and cannot execute arbitrary shells.
5. AVF Control and  PCM The service only listens on the intraprivate network or  loopback, Must not be exposed to generic  Wi-Fi, Hotspot, cellular or public network interface.
6. VoWLAN The control surface must execute a route whitelist, timestamp,nonce, HMAC And message size check.
7. Determine VoWLAN or Relay transmission when the call is established; do not silently switch paths until the end of this call.
8. PCM Only in memory and network, not saved to disk or diagnostic logs.
9. iOS/watchOS In the works `com.example.airsim` Is a placeholder. Deployers must use their own Apple Team, unique Bundle ID, certificate, and provisioning profile.
10. Relay the `ALLOWED_BUNDLE_ID` Must be equal to the main iOS App Bundle ID after re-signing.
11. iTamas and DJOneHub must use different hostname, Worker, KV, Durable Objects and Dashboard tokens. Maintainer iTamas hostname is `airsim-push.remotepilot.site`; `push.remotepilot.site` Belongs to DJOneHub and may not be taken over by iTamas.

## 4. Safety and  Secret The rules

The following must never be committed, outputted to a log, or written to the plaintext value of the example configuration:

- Apple APNs `.p8` Private Key and `APNS_P8`
- `DASHBOARD_TOKEN`
- Cloudflare API token
- Agent bearer token, Device Secret, Pairing Key and HMAC
- AVF Debian releases private keys
Android keystore, Apple signature identity and provisioning profile
- Real Number, Full Text Message, Push Token and PCM Data

the Relay `APNS_P8` and `DASHBOARD_TOKEN` It is required Cloudflare Worker Secret.`wrangler.example.toml` Names can only be declared; production value is used `wrangler secret put`,versions secret process or CI Secret Store. Don’t put secrets in `[vars]`. 

Check before any deployment:

```sh
git status --short
git diff --check
git grep -nE 'BEGIN (EC |)PRIVATE KEY|APNS_P8[[:space:]]*=|DASHBOARD_TOKEN[[:space:]]*=' -- ':!push-relay-worker/README.md' ':!push-relay-worker/wrangler.example.toml'
```

The place text in the sample command does not equal true Secret; if a scan hits, it must be judged itemized and no sensitive values should be reflected in the reply.

## 5. Recommended work order

1. Reading Roots  README, Target Components  README, Source code and existing tests.
2. Check `git status --short`,Retain user changes; do not reset, overwrite or clean unrelated files.
3. Use of `rg` Locate protocol fields, environment variables, Bundle ID, ports and all consumers.
4. Modify the minimum necessary scope before synchronizing the test and documentation.
5. Run target component validation first, then expand the scope by cross-component impact.
6. Synchronize update related components README when it comes to installation process, port, version or recovery method.`docs/AVF_INSTALL_GUIDE.md`, `LLM.txt`, `codex.md` With `claude.md`Don’t just change the app copy or script.
7. Do it before deployment  Secret, A placeholder,Bundle ID, Cloudflare Resource and target environment checks.
8. Final report lists modified documents, validation results, unexecuted physical device/production steps and remaining risks.

Do not perform Cloudflare production deployments, Apple releases, GitHub Release, real device installation, remote push or Git push without explicit user request. Even if a user requests deployment, they must use their clearly specified account, device, domain name and signature identity without guessing.

## 6. Build and Validate

### Android

```sh
./android/phone-control-app/test.sh
./android/phone-audio-bridge/build.sh
./android/phone-control-app/build.sh
sh ./android/phone-control-app/verify-apk.sh
```

APK path is based on component README and build script output. Real call acceptance also requires checking default phone role, Shizuku, AVF privatenet, dial-up, answer, hang-up, SMS, two-way audio, and restart recovery.

### AVF Agent, Installer and Debian Packages

```sh
(cd module/module-agent && go test ./...)
(cd module/avf-installerd && go test ./...)
./module/packaging/test.sh
```

An official build requires an Ed25519 private key outside the repository and a corresponding public key. A private key build can only be considered as a development product, and cannot be claimed to be checked by production installerd.

v0.4.5 Enables new issue public key; old v0.4.4 private key is not retained. Installed `0.4.4-1` The device cannot be upgraded directly via the old installerd, you must press `docs/AVF_INSTALL_GUIDE.md` Perform a one-off at AVF Terminal `rotate-avf-key.sh`,check, keep old packages and do health checks. The new private keys are stored outside the repository and backed up as GitHub Actions Secret `AIRSIM_RELEASE_PRIVATE_KEY_PEM`;Publishing packages must be signed with a local restricted private key or an authorized CI. No private keys can be exported from Secret.

### iOS / watchOS

```sh
xcodebuild -project iOS/iTamas.xcodeproj \
  -scheme iTamas \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO \
  build-for-testing
```

Simulator builds cannot verify PushKit, CallKit real life cycle, APNs, Watch companion installation, cellular calls or call audio. Complete replacements of Bundle ID, Team, capabilities, entitlements, and provisioning profiles must be completed before the physical device is installed.

### Cloudflare Relay

Maintainer Production Facts (as of 2026-10-08): Worker named `airsim-push-relay`The hostname is `https://airsim-push.remotepilot.site`and only allow `com.eric3u.airsim`.It is with `https://push.remotepilot.site` The DJOneHub Worker on it is completely isolated, not a public Relay for arbitrary re-signing of the Bundle ID. Both sides verified `/healthz`iTamas Dashboard Anonymous `401` With the right credentials `200`The iTamas environment is not currently registered and cannot claim that real APNs, Agent heartbeats or cloud PCMs are accepted.

```sh
cd push-relay-worker
npm ci
npm test
npm run check
npx wrangler deploy --dry-run --config wrangler.toml
```

`wrangler.toml` is local/production configured and ignored; from `wrangler.example.toml` Create. KV ID, Durable Object migrations must be confirmed before production deployment.`ALLOWED_BUNDLE_ID`APNs Team/Key ID, a custom domain name, and two required secrets.

## 7. Deployment list

### Samsung Android with AVF

- iTamas APK is built, signed and installed.
- iTamas has been set to the default phone app; Shizuku is running and authorized.
- AVF Linux is started and the source and signature public key of the first installation script has been checked.
- Android App stores the correct AVF private address and control token.
- `airsim-agent` With `airsim-installerd` Check the device side at 8575, 8576 and check the agent. `/api/health` the `product=airsim`. Already DJOneHub can be retained at 7575; old iTamas Release is still occupied at 7575, and no old online installation commands can be executed on co-existence devices until port migrations are released. Agent health success is not a substitute for installerd, control tokens, and real call acceptance; AVF network segments change dynamically.
- `cannot create runner / VM is not in stopped state` Is an Android Terminal startup status issue, can’t directly clear Linux data or install as Debian failed; press `docs/AVF_INSTALL_GUIDE.md` Lossless debarriers.
- The ”one-click install” entry of the app only copies commands and does not execute automatically in AVF Debian. If Agent `8575` installerd on line `8576` Offline, check and restore existing services by following the guide. `current.deb`Old Release may still refuse to repeat the installation. Rollback packages should not be removed to bypass inspections, and source fixes should not be called online without explicit release authorization.
If you have a Debian suggestion `udev` / `libudev1` Versions don’t match, see first `apt-cache policy udev libudev1` With `sudo apt-get -s -f install`iTamas package is not direct `libudev1` Dependency. boot script should be in advance `apt-get check` and stop, without automatically repairing system packages, removing components or downgrading.
- Agent, installerd, and audio bridge health; external network cannot access internal ports.
- Dial, Answer, Deny, Hang Up, DTMF, SMS, Two-Way PCM and Restart Recovery verified.

### iPhone and Apple Watch

- Lord of lords ApptheWatch ApptheLive ActivitytheNotification Service ExtensionAnd the test Target the Bundle ID Relationship correct; Lord App With Notification Service Extension Shared Keychain Group `$(AppIdentifierPrefix)airsim.e2e-sms`.
- TeamThe certificate,provisioning profilethecapabilities And the final signature entitlement Correct.
- Relay `ALLOWED_BUNDLE_ID` With the Lord App Completely consistent.
- sandbox and production token Unmixed.
- VoWLAN The pairing,CallKitthePushKittheWatchtheLive Activity The media is verified.

### Relay

- Use the deployer’s own Cloudflare account, KV, Durable Objects, and domain names.
- iTamas hostname cannot be reused or overridden by DJOneHub `push.remotepilot.site`; maintainer deployment use `airsim-push.remotepilot.site`. 
- `APNS_P8` With `DASHBOARD_TOKEN` It only exists in the Secret Store.
- Test, grammar check and dry-run pass.
- `/healthz`Dashboard authentication, device registration, Agent heartbeat, APNs and WebSocket are verified.
- Use after posting `wrangler tail` Observe errors, but the log does not show sensitive content.

## 8. Completion criteria

Build Pass only indicates local compilation or test success; Deploy Complete must have the target environment deployment results; Real Machine Available must have actual Samsung Android, iPhone/Apple Watch, AVF and network link evidence. Unexecuted steps cannot be written as completed.
No Relay directed command implementation, see docs/relay-agent-routing.md: Keep device authentication, target immutable, WSS/HTTP shared cooling; no additional iOS status polling. This round is not deployed, installed, submitted or published, and cannot be modified mechanically.
