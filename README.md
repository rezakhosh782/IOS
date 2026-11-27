> **English / Persian edition:** See [BILINGUAL-EDITION.md](BILINGUAL-EDITION.md) for language selection, APK variants and validation limits.

> **iOS IPA from GitHub:** See [the Persian build guide](راهنمای-بیلد.md#گرفتن-فایل-ipa-با-github-actions) and `.github/workflows/ios-ipa.yml`. A published GitHub Release receives the raw unsigned `.ipa` asset; it must be signed before installation.

[Apps v0.9.8.25 · Android 140 / iOS 176](docs/releases/0.9.8.25.md): VoBLE Call Recovery with Early Audio Optimization, SMS Send Receipts, Power and SIM Select Repair. Pure local cross-end negotiation and zero Relay Traffic still hasn't completed end-to-end acceptance; please read the posting limits.AVF Linux Agent Hold v0.4.7.

[Apps v0.9.8.21 · Android 126 / iOS 162](docs/releases/0.9.8.21.md) adds U30Air client support, widgets, experimental TLS pairing over the internet, unread-message and missed-call reminders, and call cleanup fixes. Local-only cross-device negotiation and zero Relay traffic have not yet passed end-to-end validation. Read the release limitations. The AVF Linux Agent remains at v0.4.7.

This version includes the [local audio startup race fix after answering an APNs call](docs/vowlan-first-call-startup.md). Restarting polling when the app enters or leaves the foreground no longer cancels audio startup for the same call. A genuine hangup, a change in media ownership or the locked route, or CallKit deactivation still cancels it. See the release notes for TestFlight upload and physical-device validation status.

Unreleased workspace fixes reconcile APNs and local call termination using authenticated identity, clean up the original CallKit/PCM session, handle event ordering across channels and cold-start takeover, and preserve stale-event isolation and the transport lock for each call. See the [iOS implementation and validation notes](iOS/README.md).

[![Android Standalone](https://img.shields.io/badge/Android-Standalone%20APK-3DDC84?logo=android&logoColor=white)](android-standalone/README.md)
[![iOS](https://img.shields.io/badge/iOS-16.3%2B-000000?logo=apple&logoColor=white)](iOS/README.md)
[![watchOS](https://img.shields.io/badge/watchOS-10%2B-000000?logo=apple&logoColor=white)](iOS/README.md)
[![Android AVF](https://img.shields.io/badge/Android%20AVF-Linux%20arm64-FCC624?logo=linux&logoColor=black)](module/packaging/README.md)
[![Apps release](https://img.shields.io/badge/Apps-v0.9.8.25-2563EB)](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.25)
[![AVF Agent release](https://img.shields.io/badge/AVF%20Agent-v0.4.7-0F766E)](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.7)
[![Cloudflare Relay](https://img.shields.io/badge/Relay-airsim--push.remotepilot.site-F38020?logo=cloudflare&logoColor=white)](https://airsim-push.remotepilot.site/healthz)
[![Project status](https://img.shields.io/badge/status-active%20development-1f6feb)](#status-of-project)
[![License](https://img.shields.io/badge/license-PolyForm%20Noncommercial%201.0.0-7c3aed)](LICENSE)
[![GitHub stars](https://img.shields.io/github/stars/kai-wu-cortex/iTamas?style=flat&logo=github&label=Stars)](https://github.com/kai-wu-cortex/iTamas/stargazers)

**iTamas uses an Android phone as the cellular endpoint so an iPhone or Apple Watch can remotely place and answer calls and send and receive text messages.** The recommended Android Standalone APK handles Android Telecom, SMS, device identity, Relay heartbeats, cloud commands, and media coordination in one foreground service. It does not require AVF Linux, Terminal, Debian, ports `8575/8576`, or `airsim-installerd`. Apple clients use CallKit, PushKit, ActivityKit, and VoWLAN. The optional Cloudflare Workers Relay handles internet events, APNs notifications, command queues, and media relay.

iTamas is a source-available, noncommercial cross-device calling and messaging project that connects Android phones, iPhone, Apple Watch, Android AVF Linux, CallKit, PushKit, VoWLAN, APNs, and Cloudflare Workers.

> The repository contains full source code, build scripts, and deployment documentation. It does not provide reusable Apple Developer identities, production APNs keys, or Cloudflare account resources. The maintainer deploys iTamas Relay for self-signed build tests, but it is not a public hosting service for third-party Bundle IDs, nor does it offer availability commitments; re-signing users must deploy Relay themselves.

> [!IMPORTANT]
> This project is intended for personal study, research, experiment and other non-commercial use. Any commercial use, fee-based service, commercial product integration or intended commercial application is not authorized; separate written permission from the copyright owner must be obtained in advance. [PolyForm Noncommercial License 1.0.0](LICENSE)Due to the prohibition of commercial use, this item is **source-available**It is not open source software defined by OSI.

**Tags / Topics:** `Android` · `iPhone` · `Apple Watch` · `CallKit` · `PushKit` · `VoWLAN` · `VoBLE` · `Android AVF` · `Cloudflare Workers` · `APNs` · `SwiftUI` · `Go`

## Discussion Group ##
<img width="362" height="358" alt="image" src="https://github.com/user-attachments/assets/402158bb-2263-408c-a85f-00b34a16b1bd" />
https://t.me/+TRDazm-qnXlhNGRl

## Core competencies

- **Application Release Notes and Update Detection**:iOS/Android display offline instructions after the first installation or upgrade, you can rewatch / manually check the new version of the app in the settings; foreground automatically checks up to once a day, not download and install automatically, not mix with Linux Agent updates.[Instructions](docs/app-updates.md). 

- **Cross-device phone**Dial, answer, reject, hang up, mute and send DTMF on your iPhone or Apple Watch to complete carrier calls from your Android phone.
- **Android Full Screen Caller**:No matter ”distant silent” or ”local display”, direct call to Android number will pull up full screen caller page and highest priority notification, display number, answer, reject and hang up; mode selection click to save.
- **Cross-device SMS**Synchronize SMS status, send SMS and notify Apple clients via APNs; local mode can be sent via the VoBLE control channel.
- **Xiaomi SMS Assist**:MIUI Non-Default SMS App can’t read the full inbox, use Accessibility Assist to confirm ”whether to send SMS” and optionally forward only `com.android.mms` New SMS notifications write back and forth; no default SMS role is required, nor can you bypass system signature restrictions.
- **VoBLE Bluetooth Direct Connect**:Independent of Wi-Fi, Relay, PushKit connection mode, certified BLE GATT bearer phone control and two-way audio; control message support sharding, select session disconnect and press 1/2/4/8/16 to avoid automatic reconnection.
- **VoWLAN Local Direct and Recovery**: HMAC-certified controls and PCM links within the same LAN or Android hotspot; rediscover and authenticate when network restores, no switching of transfers during calls.
- **Own Domain Name Direct (Trial)**:Supports the first encrypted pairing of HTTPS domain names. Paired devices can also add HTTPS control and TLS audio entry for NAS/soft routing. LAN is preferred, need to be proactively configured, compatible with existing Android VoWLAN protocol.[Configuration and Boundaries](docs/self-hosted-tls-direct.md). 
- **Pair by Address**:Automatic discovery limited time can fill in Android IPv4 and paired port, retain six-digit encryption authentication; support LAN and Tailscale address.
- **CallKit, PushKit and Live Activity**iPhone uses system caller interface and VoIP push; the mobile island/lock screen can switch Android Agent and display call and connection status.
- **Single APK for Android**Built-in Agent and Bridge, no longer relying on AVF Linux, Terminal, Debian or installer after installation.
- **Cloud Relay**: Connect Android built-in Agent and Apple clients with standalone deployments of Cloudflare Worker, KV, and Durable Objects.
- **Observable Patterns with Self-Test**: Android Home and iOS Settings page show current VoWLAN / Cloud status; iOS can then verify Push credentials, iTamas Relay identity, device registration, and AVF Agent 90-second heartbeat.
- **HyperOS Automatic Configuration**: When the default phone role interface is not available, the APK can be automatically set up by authorized Shizuku.
- **Android Call Audio Bridge**By Shizuku `UserService` And the system `TYPE_TELEPHONY` Routing forwards two-way PCM in memory and does not save call audio.

## System Architecture

The recommended Standalone architecture runs Bridge and Agent in the same APK:

```text
iPhone / Apple Watch
        │  VoWLAN, VoBLE Or  Cloudflare Relay
        ▼
Android iTamas Standalone APK
        ├─ Built-in  Agent: Identity, heartbeat, command and media orchestration
        ├─ Android Telecom / Messages
        └─ Shizuku Calls  PCM Bridge
```

The old AVF architecture continues to be reserved for compatibility and fallback, but is no longer the recommended path for new installations.

Maintainer current use `https://airsim-push.remotepilot.site`and only allow `com.eric3u.airsim`DJOneHub is still in use. `https://push.remotepilot.site`; Behind the two domains are separate Worker, KV, Durable Objects and Dashboard tokens, which prohibit cross-multiplexing. Other signature identities must use their own domain names, Cloudflare resources, and APNs credentials.

Each call selects VoWLAN or Relay when established and maintains the same transmission path until the end of this call, avoiding media and control surfaces drifting halfway through the call.

### VoBLE Bluetooth Mode

VoBLE is a mode option alongside VoWLAN and Cloud Relay. It is not an essential component of existing Wi-Fi links. Select Bluetooth Direct, iPhone and Android pair with temporary keys confirmed by one-time shortcodes. Control messages and G.711 μ-law 8 kHz mono audio are encrypted using AES-256-GCM authentication; same binding during calls `call_id` and generation, avoid misoperation of another call after reconnection. A short chain break only allows recovery within three seconds, on the same call and on the same generation.

Bluetooth mode only transmits iTamas control and call audio,**Will not share Android mobile networks with iPhone via Bluetooth PAN**.You should still use Android hotspot, Wi-Fi or iPhone’s own cellular network when you need to surf the Internet. iOS devices continue to display and manage calls using CallKit, but local Bluetooth mode does not require PushKit or Relay; iOS does not guarantee BLE background wake up after the app is forced to exit, and should reopen iTamas before calling. Apple Watch can mirror iPhone CallKit call and control status.

Realization and Acceptance BoundariesSee [VoBLE Design](docs/superpowers/specs/2026-10-12-voble-bluetooth-call-design.md) and [VoBLE Real Machine Test Matrix](docs/voble-real-device-test-matrix.md). 

## Warehouse structure

| Table of Contents | Components | Key Duties |
| --- | --- | --- |
| [`android-standalone`](android-standalone/README.md) | Android Standalone APK | Recommended portal; combine Agent, Telecom, SMS, VoWLAN, Relay and Media Orchestration into a single APK |
| [`android/phone-control-app`](android/phone-control-app/README.md) | Android Control App | Default Phone Roles, Android Telecom, Pairing, SMS, VoWLAN and Guardian Services |
| [`android/phone-audio-bridge`](android/phone-audio-bridge/README.md) | Samsung Call Audio Bridge | Bidirectional PCM via Shizuku and limited to AVF private network interfaces |
| [`module/module-agent`](module/module-agent/README.md) | Android AVF Agent | Control API, device status, Relay heartbeat, command and media orchestration |
| [`module/avf-installerd`](module/avf-installerd) | AVF Rescue Installation Service | Verify-Signed Debian Packages, Health Checks and Fail Rollbacks |
| [`module/packaging`](module/packaging/README.md) | AVF Debian Release | Build a single `arm64` Packages, systemd units and first install scripts |
| [`iOS`](iOS/README.md) | iPhone / Apple Watch App | CallKit, PushKit, VoWLAN, SMS, Live Events and Call Media |
| [`push-relay-worker`](push-relay-worker/README.md) | Cloudflare Relay | Device Registration, APNs, Cloud Commands, Dashboard and Public Media |
| [`docs`](docs) | Protocol and Design Documentation | VoWLAN / VoBLE design, Samsung hotspot pairing protocol and security perimeter |

## A quick start

### Current Release Baseline

| Components | Current version or address |
| --- | --- |
| Android Standalone / AVF Bridge | [`v0.9.8.25 (135)`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.25), Recommend installation Standalone |
| iPhone / Apple Watch App | `0.9.8 (175)`, As [v0.9.8.25](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.25) Provided full／sideload unsigned IPA; TestFlight Status see release notes |
| Android AVF Linux Agent | [`v0.4.7`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.7)（Debian Pack version `0.4.7-1`） |
| iTamas Relay | `0.2.1` · [`https://airsim-push.remotepilot.site`](https://airsim-push.remotepilot.site/healthz) |
| DJOneHub Relay | `https://push.remotepilot.site`(Independent service, iTamas may not be used) |

### App Release Pack

The current edition is [Apps v0.9.8.25（Android 140 / iOS 176）](docs/releases/0.9.8.25.md), Highlights include: cloud audio buffering, compatible SMS encryption,SIM With no notification, carrier voice switch. Pure local cross-end functionality is still experimental.

- `iTamas-Android-Standalone-0.9.8.24-build135.apk`: New installation recommended, built in Agent, No reliance AVF Linux.
- `iTamas-Android-AVF-0.9.8.24-build135.apk`: Old AVF Deployed Android Bridge; Does not include new Linux Agent.
- `iTamas-iOS-0.9.8-build175-unsigned.ipa`／`-sideload-unsigned.ipa`: Public unsigned packages, must be used by the deployer's own TeamtheBundle ID With profiles Resign, cannot be installed or uploaded directly TestFlight.
- TestFlight: Use of this edition production APNs the build 175, Uploading and processing status see this release note. Apple Processing is complete, out-of-test audit or tester can be updated.

Formal  APK Use both  iTamas Release certificate, can override same package name, same signature installation; do not uninstall or clear pair data first. historical version with old  Android 10–13 The repair package remains in [Releases](https://github.com/kai-wu-cortex/iTamas/releases).Debug packages are different from formal package signatures and cannot be directly overwritten.

### 1. Prepare the development environment

- Android test phones with support for Android Telecom, Shizuku and wireless debugging; Standalone does not require Android AVF Linux environment.
Android build: JDK 17, Android SDK Platform 35 and Build Tools 35.
- Apple build: Xcode; engineering minimum target is iOS 16.3 and watchOS 10.
- Agent build: Go 1.24.
Relay deployment: Node.js 20 or later, Cloudflare Wrangler, and the deployer’s own Cloudflare and Apple Developer resources.

### 2. Build Android Standalone APK

```sh
./android-standalone/test.sh
./android-standalone/build.sh
```

After installing the APK, set iTamas Standalone as the default phone app, launch Shizuku and license it to iTamas. When Xiaomi HyperOS fails to display the system role selection page, the App will be automatically set after Shizuku authorization. See full steps [Android Standalone documentation](android-standalone/README.md). 

### 3. Optional: Install the old  Android AVF Agent

Use the Standalone APK in the previous section for new devices. Use the following AVF processes only if you need compatibility with older deployments or fallbacks.

Enter the Android AVF Linux Terminal on the first installation and execute after confirming that the Debian prompt is available (`pipefail` It will make the download error clear). `0.4.4-1` The device cannot be upgraded with the first install command, use the next one-time key migration command:

```sh
bash -o pipefail -c 'curl -fsSL --connect-timeout 10 --max-time 90 --retry 2 --proto =https --proto-redir =https --tlsv1.2 https://github.com/kai-wu-cortex/iTamas/releases/download/v0.4.7/install-avf.sh | sudo sh'
```

Installed `0.4.4-1` The device must perform a signature key migration in the same AVF Terminal; the script checks the old package summary, checks the new package, keeps the old package, and tries to roll back when it fails.**Don’t just click ”Update to Latest” in the app: The old installer doesn’t trust the new public key yet.**

```sh
curl -fsSL --connect-timeout 10 --max-time 90 --retry 2 --proto =https --proto-redir =https --tlsv1.2 -o /tmp/airsim-rotate-v0.4.5.sh https://github.com/kai-wu-cortex/iTamas/releases/download/v0.4.5/rotate-avf-key.sh
printf '%s  %s\n' '9ae6b8c69d5d9877638a50240282a67d06b73d807dba444c816c5efb9c5ec04d' /tmp/airsim-rotate-v0.4.5.sh | sha256sum -c - && sudo sh /tmp/airsim-rotate-v0.4.5.sh
```

App copy only commands and must paste execution in Debian Terminal. Installer accepts only matching `arm64` Debian package and Ed25519 signature.**Installation is completed only if both Agent and installerd health checks are passed.**Fixed boot script encountered already `current.deb` Restore service priority when needed, reload from reserved packages, no longer ”installed” into irreparable dead path. Then run in Terminal `sudo airsim-avf-pair`,Save control token to Android App;AVF address takes the guest private network address dynamically assigned by the current device,cannot copy the sample network segment. Subsequent updates, fixes and rollbacks by independent `airsim-installerd` Done. If the app says ”Not paired yet” or `8576` Not available see [AVF Installation and Lossless Drainage Guide](docs/AVF_INSTALL_GUIDE.md);Package details see [AVF Debian Release Documentation](module/packaging/README.md).Repository source code repairs must be re-signed and published in GitHub Release before entering the above online installation command.

If, if `apt` The Newspaper `udev` With `libudev1` Inconsistent version, follow the installation guide to simulate system dependency repair first, do not run directly that may remove system components `apt --fix-broken install`. The repaired boot script intercepts existing Debian dependency failures before installing the Agent.

DJOneHub can be reserved within the same AVF: iTamas dedicated Agent/installer port is `8575` / `8576`It is not owned by DJOneHub. `7575`. Check GitHub Release included this port migration before installation; older online packages still listen `7575`, **Do not run legacy commands in the DJOneHub concurrent environment**. 

0.4.5 for repair, key migration and acceptance steps see [Release Markdown](docs/releases/0.4.5.md). 

### 4. Configure and Sign iPhone / Apple Watch App

```sh
open iOS/iTamas.xcodeproj
```

Use your own Apple Developer Team, For the Lord ApptheWatch ApptheLive Activity Extension and Notification Service Extension Set the unique Bundle ID, and regenerate provisioning profilein the warehouse `com.example.airsim` Just placeholder and can't be used directly for posting or APNsSign and SignCallKitthePushKit With APNs topic The correspondence see [iOS / watchOS Documentation](iOS/README.md).

### 5. Optional: Deployment  Cloudflare Relay

Maintainer Deployment Information:

| Project | Current Value |
| --- | --- |
| Worker | `airsim-push-relay` |
| iTamas Address | `https://airsim-push.remotepilot.site` |
| Allowed Primary Bundle ID | `com.eric3u.airsim` |
| Address of DJOneHub | `https://push.remotepilot.site`Stay independent |
| Need a secret | `APNS_P8`, `DASHBOARD_TOKEN`Saved by Cloudflare Secret |

As of 2026-10-08, iTamas with DJOneHub `/healthz` All return their respective service names, iTamas Dashboard Verified Anonymous `401`The correct bearer token `200`The new iTamas environment does not yet have a device registration, so real PushKit, APNs, Agent heartbeat and cloud PCM are still pending acceptance.

The above table is not a public access commitment. When re-signing with your own Apple Developer Team and Bundle ID, you should deploy your Relay as follows:

```sh
cd push-relay-worker
npm ci
cp wrangler.example.toml wrangler.toml
npm test
npm run check
npx wrangler deploy --dry-run --config wrangler.toml
```

You must create your own KV before deployment, configure Durable Objects with custom domain names, and will `APNS_P8`, `DASHBOARD_TOKEN` As a result of **Worker Secret** cannot be added to Git or `[vars]`See full tutorial [Cloudflare Relay Deployment Manual](push-relay-worker/README.md). 

## Apple’s own signature requirement

iTamas does not come with the original author’s Apple Developer Team, App ID, certificate, or provisioning profile. Each user must:

1. Will the Lord App the `com.example.airsim` Replace the only one you control. Bundle ID.
2. will Watch ApptheLive Activity Extension and Notification Service Extension Set to main separately Bundle ID Plus `.watchkitapp`the`.liveactivity` With `.notificationservice`The Lord App With Notification Service Extension Need to be switched on Keychain Sharing, Share `$(AppIdentifierPrefix)airsim.e2e-sms`, for end-to-end encrypted cloud text messaging ([iOS Documentation](iOS/README.md)）.
3. Use your own Apple Developer TeamAnd development/Distribute the certificate with provisioning profile Re-sign.
4. In the Relay Midmaster `ALLOWED_BUNDLE_ID` Set to the same master App Bundle ID.
5. Verify separately APNs sandbox With production in the environment PushKitand notice,Watch and Live Activity topic.

Retaining another’s Bundle ID by replacing only signed certificates does not gain access to the App ID or APNs topic.

## Document Navigation

| Documentation | Applicable scenarios |
| --- | --- |
| [Android Standalone APK](android-standalone/README.md) | Recommended install, build, sign, HyperOS permissions, migration and on-device acceptance |
| [Old Android Control App](android/phone-control-app/README.md) | AVF compatibility mode, default phone role, matchmaking and vendor compatibility |
| [Samsung Call Audio Bridge](android/phone-audio-bridge/README.md) | Shizuku Audio Bridge Build, Run and PCM Boundaries |
| [Android AVF Agent](module/module-agent/README.md) | Agent Configuration, API, Security and Launch Probe |
| [AVF Debian Release](module/packaging/README.md) | `.deb` Build, Sign, First Install, Upgrade and Rollback |
| [AVF Installation and Lossless Derailment](docs/AVF_INSTALL_GUIDE.md) | Terminal, Control Token, Dual Service Health Check and Start Conflict Recovery |
| [iOS and watchOS](iOS/README.md) | Xcode, Bundle ID, Apple Signature, CallKit, PushKit and Real Machine Testing |
| [Cloudflare Relay](push-relay-worker/README.md) | Wrangler, KV, Durable Objects, APNs, Secret and Custom Domain Names |
| [VoWLAN Design](docs/2026-09-11-vowlan-design.md) | Local Transmission Design and Protocol Boundaries |
| [VoBLE Real Machine Test Matrix](docs/voble-real-device-test-matrix.md) | Bluetooth mode configuration, automation results, device matrix and unfinished hardware acceptance |
| [Shizuku 13.6.0 PCM is back](docs/shizuku-13.6.0-pcm-regression.md) | PCM repeatedly starts and exits after upgrading Shizuku on HyperOS 3; 13.5.4 temporary recovery |
| [Samsung Hotspot Pairing Protocol](docs/samsung-hotspot-pairing-protocol.md) | Pairing, Key Derivation, HMAC and Anti-Replay |
| [Codex Deployment Assist](codex.md) | Full-project build, validate and deploy rules for Codex |
| [Claude Deployment Assist](claude.md) | Order of operation and security constraints for Claude |
| [General LLM Context](LLM.txt) | Machine-friendly project contracts for other AI tools |

## Full Project Validation

```sh
./android-standalone/test.sh
./android/phone-control-app/test.sh
./android/phone-audio-bridge/build.sh
./android/phone-control-app/build.sh
(cd module/module-agent && go test ./...)
(cd module/avf-installerd && go test ./...)
./module/packaging/test.sh
(cd push-relay-worker && npm test && npm run check)
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build-for-testing
```

Automated validation cannot replace real link acceptance for Android, iPhone, Apple Watch, AVF Linux, APNs sandbox/production, and public Relay.

## Security and Privacy

- AVF Agent, installation services and PCM ports can only listen for intradevice private networks or loopbacks.
- VoWLAN control requests must verify timestamp, nonce and HMAC, and the pairing key is stored in platform secure storage.
- Device Secret, Agent Tokens, APNs `.p8`, `DASHBOARD_TOKEN`Private keys, real numbers and production configurations may not be submitted to the repository.
- Calls PCM are handled only in memory and network, not drop-off; logs must not contain PCM, full SMS, Push token or authentication material.
- Emergency calls must be returned to the system telephone capability; iTamas cannot be used as an emergency communication safeguard.
Android Apps cannot bypass OEM firmware or system signature restrictions to force on hidden or removed AVF Linux features.

## Status of Project

iTamas is currently in active development. The repository has integrated Android Standalone, old AVF Agent / Installer, iOS / watchOS and Cloudflare Relay source code and provides local automated verification. Release number is Android `0.9.8.19 (124)` With iOS `0.9.8 (148)`;The base submission was installed and started with the old number, but the new number distribution is still pending full on-device validation. Pure local cross-end negotiation, zero relay traffic, cloud reception, SMS, lock screen and restart recovery still need to be verified jointly.

## Project Trend

[![iTamas Star History Chart](https://api.star-history.com/svg?repos=kai-wu-cortex/iTamas&type=Date)](https://www.star-history.com/#kai-wu-cortex/iTamas&Date)

## License

iTamas adoption [PolyForm Noncommercial License 1.0.0](LICENSE): 

- Allows individual study, research, experimentation, testing, amateur projects, and other non-commercial use as specified in the license.
- Permission to view, modify and redistribute under non-commercial purposes, but must be accompanied by a license with [Required Notice](NOTICE). 
- **No commercial use or intended commercial application is allowed**;Business license requires written permission from the copyright owner.
- This license contains a patent license within the scope of the contributor’s authorization, but does not provide any guarantees.
- Third-party components continue to apply their own licenses, see details [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). 

Banning commercial use means that this project does not comply with OSI’s Open Source Definition. Please describe iTamas using “source-visible” or “source-available” rather than labeling it as OSI open source software.
