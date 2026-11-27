# iTamas / VoBLE Full Project Handover — 2026-10-29

Handover Object: Codex
Working Directory:`/Users/kyle/.codex/worktrees/voble/iTamas`
The current branch:`VoBLE`
The current head:`06021aa fix: keep the Contacts navigation bar and search visible`

> This article only records source, build, release and live status. Do not submit `release-assets/`, Dashboard Token, APNs key, Android keystore, Device Secret or full logs.

---

## 1. Current conclusions

Apps have been published on GitHub `v0.9.8.18`: Android `0.9.8.18 (123)`, iOS `0.9.8 (147)`. 
- TestFlight build 147 was uploaded successfully, Apple responded as `Upload succeeded` / processing; Apple processing has not been confirmed or the tester can update.
The current head `06021aa` Than `v0.9.8.18` release tag One more contact search fix;**This fix is not in the 147 release package**. 
Relay Durable Objects free credits are currently overdone and HTTP 500 appears in cloud heartbeat/command/media; this is the highest priority infrastructure issue.
Tailscale/Cellular Down Tap Failure is currently most like control port or PCM port expiration/fill error, not the 147 newly introduced Tailscale code.
Apple Watch real-time call-out verification is not complete: Mac and Watch developer connection is blocked `RemotePairingError 1035` Reject, Watch Current From `devicectl` Not visible.
- PR #11 (NAS/self-built TLS direct connection) has been closed by the author; code can be retrieved from GitHub PR ref to fit current VoBLE, but no NAS/on-device validation and should not be released directly.

---

## 2. Version and Submission

Current version file:

- `android-standalone/AndroidManifest.xml`: versionCode `123`, versionName `0.9.8.18`
- `android/phone-control-app/AndroidManifest.xml`: versionCode `123`, versionName `0.9.8.18`
- `iOS/iTamas.xcodeproj/project.pbxproj`: CURRENT_PROJECT_VERSION `147`, MARKETING_VERSION `0.9.8`

Recent Submissions (New to Old):

```text
06021aa fix: keep the Contacts navigation bar and search visible
5bd9d9b docs: record TestFlight build 147 upload
664f5dc release: iTamas Apps v0.9.8.18
da907bb fix: dedupe Watch call payloads without timestamp
d5afb83 Merge pull request #7 from zeyugao/fix/watch-ring-stop-on-iphone-answer
7a6d24e fix: prepare CallKit audio before answering without failing the action
8e54bc3 fix: use the bound VoWLAN device for cold CallKit answers
7a32939 Merge pull request #9 from Mr-KIDBK/contrib/relay-401-reregister
ca5db2e Merge pull request #5 from zeyugao/VoBLE
```

Tag: 

```text
v0.9.8.18   (release Instructions/docs the  tag; Pointing to  5bd9d9b)
v0.9.8.17
rollback-2026-10-28-pre-cloud-signaling
v0.9.8.16
```

Note:`06021aa` Not yet entered `v0.9.8.18` tag / TestFlight 147. 

---

## 3. Completed functions and fixes

### 3.1 VoWLAN Cloud Notification Independent

- Added new `CloudSignalingPreference`. 
- Settings page ”Cloud Notifications (APNs)” is independent of media mode.
- Turning off local mode won’t automatically switch to auto mode again.
- PushKit/APNs can be retained under VoWLAN; media will still take precedence over VoWLAN.
- Related Documents:`ConnectionModePreference.swift`, `AppModel.swift`, `VoIPPushController.swift`, `BackgroundStandbyController.swift`, `CallKitController.swift`, `iTamasSetupView.swift`. 

### 3.2 CallKit Fix

- CallKit answer is changed to idempotent, avoiding a second answer.
- Try to configure audio before answering, but preconfiguration fails no more `fail()` The entire CallKit action.
- In non-pure cloud mode, CallKit answers and waits for VoWLAN routing to resume.
- Cold start CallKit uses the exclusive credentials and verified endpoints currently bound for Android, no longer using global old credentials/arbitrary discovery devices.
- File:`CallKitController.swift`, `AppModel.swift`, `BackgroundStandbyController.swift`. 

### 3.3 List of Contacts

- Identify iOS 18 `.limited` Contacts permissions, no longer disguised as full authorization.
- Contact change listen and force refresh.
- Contact Search Bar Regression has been fixed:`06021aa`Make the contact tab visible to the navigation bar.
- Note: This search fix is not in TestFlight 147.

### 3.4 Text Message

- PR #5 Merge: Native style session, date grouping, text selection, copy, multiple-select deletion, system sharing, Tab bar turn field.
- Subsequent discovery and fix Watch payload de-heavy:`da907bb`. 
- PR #5 The SMS UI introduced is larger, still needs physical device check VoiceOver, large font, iPad and side slide return.

### 3.5 Watch to bell

- PR #7 Merge: iPhone CallKit active/ended via WatchConnectivity mirror.
- Added call ID/UUID/alias match, tombstone, late APNs anti-heavy pull.
- Fix Watch payload de-heavy:`da907bb`. 
- **Real Watch installation/rebell verification has not been completed.**

### 3.6 Relay 401 Recovery

- PR #9 to merge.
Standalone only triggers re-registration with HTTP 401; retreat 1/2/4...60 minutes.
- Reset when heartbeat is successful and other channels are 401.
- Related:`RelayRegistrationRecovery.java`, `StandaloneAgentService.java`. 
Note: Only 401 is processed, not HTTP 500 for the current Relay.

### 3.7 Open Screen Display

- Only Modify `iOS/iTamas/AppUpdateView.swift` and `AppReleaseNotes.items`. 
- Page Content: VoWLAN CallKit, Contacts, SMS Session, Watch Stop.
- No change in business logic.

---

## 4. Current Release Assets

Local untracked directory:

```text
release-assets/0.9.8.18/
  iTamas-Android-Standalone-0.9.8.18-build123.apk
  iTamas-Android-AVF-0.9.8.18-build123.apk
  iTamas-iOS-0.9.8-build147-unsigned.ipa
  iTamas-iOS-0.9.8-build147-sideload-unsigned.ipa
  SHA256SUMS.txt
  LICENSE
  NOTICE
  THIRD_PARTY_NOTICES.md
```

Checksum:

```text
b2a27ea8eb42d7cc6609243d0c08db6ba13551d3fbc9a76bf73c1a73157eb88d  Standalone APK
8e11f711c499b256505f31894ed1db65b6c9452dabe69390ed658ed20e9ad13c  AVF APK
87890a6e0723ccb1bb507342c475c4c967f9fef359c6eef8566a601e435d56c4  full IPA
ab8900a9801ebc7fbefdf612374b32a3c7f0e1da324a4b4fbfd43e4d76a9ee80  sideload IPA
```

GitHub: 

```text
https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.18
```

Publish assets not submitted to Git, don’t add them incorrectly.

---

## 5. TestFlight Status

Build 147 upload success:

```text
Upload succeeded
Uploaded package is processing
```

Upload time approx. 2026-10-29 01:20 (Asia/Shanghai).

Uploading issues that have been encountered and resolved:

- System HTTP/HTTPS/SOCKS proxy `127.0.0.1:7890` It causes Xcode’s Apple account login to produce TLS errors.
- Proper upload: Close the system HTTP/HTTPS/SOCKS proxy and execute after clearing the environment proxy variable `xcodebuild -exportArchive`. 
- The system agent must be restored after uploading ends.

Reproduce the used command:

```sh
networksetup -setwebproxystate Wi-Fi off
networksetup -setsecurewebproxystate Wi-Fi off
networksetup -setsocksfirewallproxystate Wi-Fi off
env -u HTTP_PROXY -u HTTPS_PROXY -u ALL_PROXY \
    -u http_proxy -u https_proxy -u all_proxy \
  xcodebuild -exportArchive \
    -archivePath /tmp/iTamas-0.9.8.18.xcarchive \
    -exportOptionsPlist /tmp/iTamas-ExportOptions.plist \
    -exportPath /tmp/iTamas-export-0.9.8.18 \
    -allowProvisioningUpdates
networksetup -setwebproxystate Wi-Fi on
networksetup -setsecurewebproxystate Wi-Fi on
networksetup -setsocksfirewallproxystate Wi-Fi on
```

If TestFlight does not see builds: wait for Apple processing; check App Store Connect → TestFlight → Builds and Export Compliance. Current `ITSAppUsesNonExemptEncryption=false` It is on Info.plist.

---

## 6. Current top priority issues

### P0 - Relay Durable Objects Free Credit Overtime

The worker log:

```text
Exceeded allowed volume of requests in Durable Objects free tier.
```

Impact:

- `/v1/events/heartbeat` Back to 500
- `commands/connect` WebSocket handshake 500
PCM WebSocket 500 in the Cloud
- Dashboard Show 0 Online
- PushKit is not guaranteed, cloud pick up is not available

Do not fix it by reloading the app. Directions:

1. Upgrade  Cloudflare Workers / Durable Objects The amount, or
2. Reduce the old  Android Agent/Command connection, lowering  DO the amount of requests, or
3. Redesign command/heartbeat storage, not just KV heartbeat (KV free write limit will also exceed).

Current Worker Latest Deployment Version:

```text
8557af4c-29eb-4a14-97f0-c824e8b4a4f7
```

Note: The temporary Notion read route has been removed and redeployed.

### P1 — Tailscale/cellular downlink failed, HTTP 500/Invalid HTTP

User feedback:

- LAN is normal.
- Honeycomb + Tailscale Undertake hit is not normal.
- Emerge `Agent Agent returned an invalid  HTTP Response`. 

Highlights of the row:

1. Android The current control port and  PCM Does the port change.
2. Whether the iOS manual Tailscale route still saves the old port.
3. Tailscale ACL Whether to release control/PCM, not just the pairing port.
4. `Invalid  HTTP` TCP connection is not iTamas HTTP, most commonly HTTP requests are sent to PCM/pairing ports.
5. Re-pair the current port, select ”only this pairing is not written to the cloud”.
6. If the port changes after Android restart, manual routing needs to be updated; there is no automatic port refresh implementation.

The user has not yet got the current Android control/PCM port and the actual iOS save port; the next step is to collect these two sets of values.

### P1 — Contact Search

Fixed source code, not published:

```text
06021aa fix: keep the Contacts navigation bar and search visible
```

Need to get into the next 148 build/TestFlight.

### P1 — Watch physical device verification

Current blocking:

```text
com.apple.dt.RemotePairingError error 1035
The device rejected the Bluetooth connection attempt.
```

Had performed `devicectl manage unpair` Repair, but Watch is not visible. Users are required to:

- Unlock the Watch
Open Developer Mode
- Stay close to iPhone/Mac
- Retrust pairing in Xcode Devices/Bluetooth
- Jean `xcrun devicectl list devices` Resurface Available Watch

After the installation:

```text
/tmp/watch-real-device/Build/Products/Debug-iphoneos/iTamas.app/Watch/iTamasWatchApp.app
```

Tests:

1. iPhone App receives APNs call without background/lock screen.
2. Watch Ringing bell.
3. iPhone CallKit answer.
4. Watch Stop ringing in seconds,iPhone Keep up the call.
5. The same APNs that are late do not pull up the Watch again.
6. Watch the answer/denial path to hang up your iPhone.

### P2 — Notion feedback link not readable

The user-provided page is not shared with the Notion integration used by Relay `WebCMS`: 

```text
Could not find page with ID ...
Make sure the relevant pages and databases are shared with your integration "WebCMS".
```

Users are required to share the page with WebCMS, or paste the body/log directly. Temporary read routes have been deleted, do not write Notion tokens to code.

---

## 7. PR #11 Assessment (not consolidated, closed)

PR: 

```text
https://github.com/kai-wu-cortex/iTamas/pull/11
Status:CLOSED, Author closes
Goals:main, No. VoBLE
```

Features: NAS/soft routed self-built domain name + TLS termination + TCP forwarding (HTTPS control, PCM TLS), add optional remote direct connection to paired Android without relay.

Code to get:

```sh
git fetch origin refs/pull/11/head:refs/remotes/origin/pr11
```

Only when it comes to current VoBLE. `VoWLANController.swift` Conflict:

- Keep the current VoWLAN verification watchdog.
- while keeping the PR’s `remoteConfigurationGeneration` / `configureRemoteRoute`. 
- Retain the current `probeNow(attempted:)` TLS remote probing logic with PR.
- Have resolved conflicts in a temporary worktree and passed `build-for-testing`. 
- `RemoteDirectTests` 9 items passed.

Don’t merge the posting directly:

- NAS/router, DDNS, certificate, port mapping required.
- Requires IPv4/IPv6, certificate renewal, Android restart port changes, iPhone/Watch public audio acceptance.
- This is an advanced user feature, not out of the box.

---

## 8. Current device status (may change, reconfirm before use)

Known Recent Status:

- iPhone Air: The development package was recently `0.9.8 (146)`;TestFlight 147 uploaded but not confirmed installation.
Android SM-F766U: Installed the development package `0.9.8.17 (122)`The latest release 123 was built but not installed.
Apple Watch Series 11: Mac developer pairing rejected `devicectl` Not visible.
- Android Wireless ADB frequently disconnected; executed before use `adb devices -l`. 

Confirm the order:

```sh
xcrun devicectl list devices
xcrun devicectl device info apps --device 00008150-0019598E01C0401C
xcrun devicectl device info apps --device 00008310-000C2AAC0240E01E
adb devices -l
adb shell dumpsys package com.itamas.standalone | grep version
```

---

## 9. Build and Validate Commands

The iOS Emulator:

```sh
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath /tmp/airsim-build \
  CODE_SIGNING_ALLOWED=NO build-for-testing
```

iOS physical device development package:

```sh
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -configuration Debug -destination 'generic/platform=iOS' \
  -xcconfig iOS/build/relay-routing-install/Install.xcconfig \
  -allowProvisioningUpdates \
  -derivedDataPath /tmp/airsim-device build
```

Android: 

```sh
./android/phone-control-app/test.sh
./android-standalone/build.sh
```

Relay: 

```sh
cd push-relay-worker
npm test
npm run check
```

Note:`android-standalone/test.sh` There are known baseline failures (`test-gateway-lifecycle.sh` The fake Handler/BroadcastReceiver method is missing); don’t mistake it for business regression.

---

## 10. Release Process Alert

1. Confirm that no changes have been submitted before the liter version.
2. Android release Needed  keychain In the `iTamas Android Release Keystore Password` / `Key Password`Do not show back.
3. iOS production archive Use `/tmp/iTamas-AppStore.xcconfig` Or equivalent autosign configuration; the public IPA must regenerate unsigned full/sideload.
4. TestFlight Shut down the system before uploading  HTTP/HTTPS/SOCKS Agents and Environmental Agents otherwise  Xcode Apple Accounts  TLS Will fail.
5. Upload success only on behalf of Apple; processing, external audit, tester can be verified separately.
6. Do not submit `release-assets/`. 
7. The current `v0.9.8.18` Released; Contact Search Fix 06021aa requires a new 148 release, do not overwrite an existing release tag.

---

## 11. Security borders

- Dashboard Token in user Downloads; do not output or submit.
- APNs `APNS_P8`NOTION_TOKEN, Android keystore, Device Secret, PCM secret are not printed or written.
- `wrangler.toml` Ignored by Git, contains the production configuration/secret name and cannot override or commit real values.
- Notion pages are private; reads require user authorization to WebCMS and temporary production routes have been cleaned.
- Don’t confuse ”build success” ”upload success” ”Apple processing” ”Tester visible”.

---

## 12. Suggest the next order of Codex

1. **Restore the Relay DO line first**Otherwise, all cloud/APNs validation doesn’t make sense.
2. With the current  Android Actual  control/PCM Port Replication  Tailscale Cellular Failure, Record  iOS Verbose the  host/port And the original  HTTP Response; don’t change the business code first.
3. Put the Contact Search Fix 06021aa into new version 148 and do a TestFlight once.
4. Repair your Apple Watch, install the Watch App, and complete the physical device verification.
5. If the user confirms that they want to do NAS TLS direct connection, then based on PR #11 ref branch separately, do not mix into the current release.
6. After users share Notion pages to WebCMS or paste logs, then analyze feedback.

