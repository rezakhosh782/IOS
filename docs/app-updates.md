# Application Update Notes and New Tests

Historical Status: 2026-10-19, This Feature Incorporates [Apps v0.9.8.1 / build95](releases/0.9.8.1.md) Release Ready. Previously, the local candidate has retained data to install on iPhone Air and Samsung Flip7, and completed the main app startup/process review; Samsung update notes that popup has been confirmed through UI level, iPhone popup layout is still to be confirmed visually by users. Build and release notes are shown in version notes, not ready status as published. iOS and Android use native interface, without modifying Relay, Linux Agent, pairing or calling protocols.

## 2026-11-03 Open screen introduction revision (not installed)

The latest iOS source code is updated to four pages:

1. **U30Air Support**:Animation of device and iPhone connection, introducing calls, SMS and compatible device side/pairing premise.
2. **Small components**:Display device status, power, device/mode switch, recent calls and SMS content summary; indicate signal data and system refresh limit.
3. **TLS public network (experimental)**:Inbound network, valid certificate and independent audio forwarding are required.
4. **Unread/Unreceived Reminder**: Demonstrate bottom label digital corners and specific record marks while introducing quantity reminders in widgets.

All illustrations are packaged in native SVG/CSS animation, no external resources, no user real number or message. Switch to non-current page, App to background, or system to turn on ”reduce dynamic effect” disable animation; text descriptions are read by native interface for accessibility functions. Text summaries are synchronized with carousel.

This change is kept as per version/build Show and confirm mechanism, no empty read mark, same  build Can be set up → About → Current version update ”review. This is not installed or released; installed  160 No new introductions will be automatically obtained.U30Air Early media only completed provisional candidate single auditions, not in the opening screen declared officially open. [Early Media Handover](handoff/2026-11-03-early-media.md). 

Verify:`iOS/scripts/test-app-updates.sh` of 21 Release Policy Checks with 39 Update Lifecycle Checks passed; iPhone 17e Emulator Target Complete Build Passed (`/tmp/airsim-onboarding-features-build.log`).This round does not cover the installation user equipment, no physical device vision acceptance.

The following is the previous introduction and installation history.

## 2026-11-03 Local Candidate Introduction

The new feature rotation and text summary in iOS package has been updated with ”Settings → About → Current Version Update”.

1. Generic end prompts for missed calls, and repeated/late end messages as called.
2. Network failure does not automatically repeat dialing; compatible devices support query only the original dialing request result.
3. U30 Air cancels the same number for two minutes to cool, the last pass ends and the baseband confirms idle allow clear manual new dialing; not bypass device busy or repeated requests for protection.
4. widget power, recent calls/sms, device and mode switching, unread/unpicked numbers and record markers.

The carousel illustrations are synchronized with the copy, and the sample numbers are labeled as illustrative data. The power must be compatible with Android reports, component refresh is subject to system scheduling.

**Installation and Acceptance Boundaries:**This update is only the introduction in the candidate source code, not installed or released. iPhone previously installed 0.9.8 (158) first version of call fix; subsequent request status queries and this introduction have not been installed. U30 Air Thread Record `ce198d0` Installed, unpublished, immediate redial, etc. Real call acceptance is still to be completed. [Client Call Secure Handover](handoff/2026-11-03-u30-r18-client-call-safety.md) and [Dial-up Status Query Handover](handoff/2026-11-03-r18-client-operation-recovery.md). Not clear read marks due to copywriting updates; users of the same version/build can manually rewatch from settings.

## User Conduct

Installation Supplement (2026-11-03): After the user’s subsequent authorization installation, include the original request query, final entry repair and this introduction **0.9.8(159)** Install to iPhone Air and start. Above, ”Not Installed” is the stage record when you introduce modifications; see actual installation and pending acceptance [Final Entry Handover](handoff/2026-11-03-r18-terminal-ingress.md). 

- First install, first start after version name or build/versionCode change, show update instructions in package; no network, agent, or pairing required. Click ”Know” to save read mark of this installation version, no repeat prompts for subsequent startup.
- ”Settings → About” provides ”current version update content”, ”check app updates” and check status. Manual entry can always re-watch instructions and re-check.
- Automatic check when the foreground is idle, persistence time before each attempt, no automatic request within 24 hours; failure is limited. No background timer, no polling Relay. Manual check skips daily cooling, but shares a single on-the-go request with automatic check.
- Automatic check only shows prompts for new versions that have not been alerted; no new version or network failure only updates status. Manual check shows clear results, failure does not claim ”latest version”. New calls/existing calls are preferred and should not be blocked by update prompts.
- iOS shows up before the first pairing boot; Android shows up before Shizuku/role boot after the required permissions request. Android check results are owned by the process, Activity rebuilds can still receive results without making up for rotation loss via repeated networking.

## Update Sources with Boundaries

Read anonymously [GitHub Releases API](https://docs.github.com/en/rest/releases/releases) of the last 100 posts:`https://api.github.com/repos/kai-wu-cortex/iTamas/releases?per_page=100`The daily ”check” is a bounded API request, not used. `/releases/latest`:Repository Latest is reserved for AVF Linux Agent and cannot be used to apply updates. Response cap 4 MiB, limited timeout, no automatic retry, no device identification, number, Push token or Relay credentials are sent. This GitHub access is independent of call local/cloud mode; local mode alone does not equal to disabling confirmed app update checks.

Only accept non-draft, non-prerelease, digital version tags, and require HTTPS download path matching for the platform’s uploaded assets and official repository. Number comparison supports three-segment / four-segment versions, not sorted by string. No guessing when installed version is not recognized; update is not prompted when known remote build is less than or equal to native.

Android Select Standalone and AVF Bridge **APK**;Don’t select Debian package. Open the corresponding Release page only,Do not download automatically,Do not request to install unknown application permissions,Do not install APK;The same package name but different signatures can not be covered.

TestFlight users are required to view available builds in TestFlight, GitHub releases do not certify that Apple has processed, reviewed, or open testing. Self-signed users still need sideload tool re-signing. When no verifiable items are configured, no App-specific update URLs are fabricated.

No updates found in the last 100 items only indicate that there are no new app versions identified within this scan, and do not guarantee third-party distribution channels or App Store status. Check results and pending reminders are saved in the process; if the process ends in a request, keep the same day try time, manually check again, and automatically check again the next day.

iOS hotfix retention repositories are named: e.g. Release `v0.9.7.2` It can contain `iTamas-iOS-0.9.7-build91-unsigned.ipa`. The four-paragraph release tag can correspond to the same iOS version of the first three paragraphs, according to the IPA’s own build judgment upgrade; the fourth paragraph of the release tag cannot be considered as the version of iOS, nor can you accept old assets inconsistent with the primary/second version.

## Post maintenance conventions

Current compatible asset name:

```text
iTamas-Android-Standalone-0.9.8-Android10-13.apk
iTamas-Android-AVF-0.9.8-Android10-13.apk
iTamas-iOS-0.9.8-build92-unsigned.ipa
iTamas-iOS-0.9.8-build92-sideload-unsigned.ipa
```

Further recommended Android filenames to add explicit build to support repackaging comparisons with versions:

```text
iTamas-Android-Standalone-0.9.8.1-build95-Android10-13.apk
iTamas-Android-AVF-0.9.8.1-build95-Android10-13.apk
```

Older files without Android build can only compare version names: the same version cannot prove that versionCode is higher, no upgrade is prompted; different versions can only prompt new releases, whether overwriting is allowed is still checked by the system installer. Do not guess Android versionCode from iOS build.

Maintenance at the same time when a new release is released `iOS/iTamas/AppUpdateView.swift` the `NewFeatureCatalog`(actual round-robin), corresponding to illustrations and `AppReleaseNotes`(text summary) and Android `AppUpdatePresenter.showNotes` Native summary, check the package version and validation boundaries, and remove the candidate wording for published items. Official release still requires user authorization, no new workflow.

## Validation

```sh
sh iOS/scripts/test-app-updates.sh
sh android-standalone/test.sh
xcodebuild -project iOS/iTamas.xcodeproj -scheme iTamas \
  -destination 'platform=iOS Simulator,name=iPhone Air' CODE_SIGNING_ALLOWED=NO test
```

Overwrite digital version sorting, platform filtering, rejecting incorrect platform/URL/unfinished uploads, first/upgrade read persistence, daily cooling failure, manual check, concurrent check with Android Activity consumer handover.
