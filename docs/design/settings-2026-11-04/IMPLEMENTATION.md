# Native Setup Interaction Revamp

2026-11-04 · VoBLE The Work Tree · Corresponding [Interaction scheme](README.md)

## Implementing the structure

HomeRetaining Pure Local Slider, Current Device Summary, and Six Categories: Connections & Devices, Callers & SMS, Spirit Island & Widgets, Appearance & Preferences, Help & Diagnostics, About iTamas.

Use SwiftUI `NavigationStack`Typed routing and system grouping Form, System return, scrollable input and semantic color. Glass is only used for the original pure local slide and system navigation controls; support old system material fallback and reduce transparency. iOS 26 and above using native `scrollEdgeEffectStyle(.soft, for: .top)`, Make scroll content soft and blur out at the top;iOS 27.2 Also using this public interface, legacy systems retain native default behavior.

`iTamasSettingsView` Uniformly hold draft forms and diagnostic tasks; switching details page will not rebuild the entire setup model, nor will self-test due to the home page disappear. Relay Or cancel related tasks when switching purely local policies.

## Prototype to Native Correspondence

| Prototype Journey | Native Entry and Implementation |
| --- | --- |
| Everyday settings | Home Page → Six categories, commonly used switches in the category first screen |
| First pairing | Connect with Device → Add a device → Automatic discovery; multiplex real discovery, one-time code and result flow |
| Manual IP / VPN | Add a device → Manual address pairing, preselect the correct method; web tutorials are individually paged with special web segments |
| Bluetooth pairing | Add a device / Bluetooth connectivity → Bluetooth pairing; true security code with authentication status continues to be showcased by existing pairing pages |
| Purely local | Home Slider + Independent note; locked during call; native blocking and Android sync status not mixed |
| Cloud Check | Help and Diagnosis / Relay → Cloud connection self-test; no call preferences, only local restrictions |
| Public TLS | Domain name first pairing separately from paired domain configuration; tutorials, test marks, certificates and verification retention |
| Notification of forwarding | Call and Text → Notification of forwarding → Target Edit → Message template; template share not saved draft, cancellation required |
| Small components / Spirit Island | Display switch, sort, desktop tutorial, system time limit instructions separate; sort without switching the calling device |
| Feedback | Help and Diagnosis → Submit feedback → Upload range; text persistent, manual upload, pure local intercept before acquisition |
| Device Management | List of devices → Details → Address and pairing information; delete to confirm, not forget the device on call |
| Version Update | About → Original update notes / Version Checking; Continue Using Existing Delayed Presentation with Channel Policies |

The prototype of 44 A page is not 44 A separate server interface. Matching results, security codes, log entries, update results, and templates continue in existing task pages or system panels; avoid excess jumps and duplicate network requests.

## Icon Details

The left and right arrows of the pure local slider are white with busy instructions. Based on subsequent feedback, set the category and subpage navigation icons to restore the blue linear style without the bottom box.Tab Icon enlarged in previous size 10%, The tab bar is always expanded and no longer shrinks with scrolling up and down.

## Behaviour bound

- Local checks only detect paired control gateways. Bluetooth pages show real authentication, queue and media status; neither claims two-way audio acceptance.
- Mode selection checks both pure local constraints, active calls, remote calls, and to-dial status.Selecting mode does not falsify connection success.
- Relay Enter first to verify full URL.Invalid input retention, will not silently change to maintainer server. Compatible already HTTP Self-hosted address; recommended HTTPS.
- Modifications Relay After clearing old self-test results; saving address does not equal registration success.
- Notification permission read iOS Actual value; local network with bluetooth does not provide a falsified authorization conclusion, but rather gives the system setup entrance.
- Feedback“Upload range”Explicit is field category and user text preview, not claiming to be full upload load or has been thoroughly desensitized original TXT.
- Notifications are still synced to Android on the next encrypted pairing. No silent uploads or test SMS.
- TLS Tutorial support as navigation details or standalone sheet; Avoid nesting the second navigation stack in the settings details.

## Design Based

- `apple-design / settings.md`: Infrequently used settings are grouped, disclosed step by step by task.
- `apple-design / layout.mdtheaccessibility.md`: Use system layout, dynamic font, text status, keep function in compact and widescreen reach.
- `apple-design-os`: System navigation, grouping Formclear return,44 Touch area, focus task sheet.
- `liquid-glass-design`: glass is used for the control layer, with multiple glass elements located `GlassEffectContainer`; Provide entity fallback when transparency is reduced.

## Verify records

- iOS 0.9.8（164）Signature device build passed; signature integrity verification passed, not installed to iPhone.
- iPhone 17e / iOS 27.0 Simulator build through.
- 20 Item Orientation Unit / Integrated Regression Through: Setting Routing with Call Lock 3 Item, Notification Forwarding Form 2 Item, Manual Feedback Policy 2 the itemTLS Public Network Direct 13 Item.
- 5 Bar UI Journey through: classification and manual pairing return, feedback preview and draft retention, manual cloud self-testing entrance in Bluetooth mode, maximum auxiliary word six classification navigation, cross-screen maximum auxiliary word six classification navigation. fixture, No real self-test requests, text messages or feedback are sent.
- Light, dark, and maximum auxiliary word screenshot check through; full screen screenshot review through, content by system Form Scroll.
- `git diff --check` Through;9 a Mach-O the Date Compare Runtime Import Check Pass, Keep Previous 162 Flashback Repair.

Test record:`/tmp/airsim-settings-final-tests.xcresult`（20 + 4）, `/tmp/airsim-settings-landscape-screen.xcresult`（1, Use full screen screenshots).Feedback input positioning and click positioning of visible rows in the cross-screen section have been corrected; these test failures cannot be described as true feedback drafts are missing or navigation is corrupted.

### No acceptance yet

- Duo Simulator installation, startup and five settings UI Journey verified; detailed scope, fold check and evidence see [Duo Verify records](DUO-VALIDATION.md).
- VoiceOver Real reading, real keyboard combination, real network switching, background call and cross-end synchronization still require real machine acceptance.
- UI Test Confirms Cloud Self-Testing Portal Available, Not True Relay, register or Agent Heartbeat healthy.

### Native interface screenshot

- [Light Color Home](native-home-light.png)
- [Dark Front Page](native-home-dark.png)
- [Desktop widget tutorial](native-widget-guide.png)
- [Maximum auxiliary word](native-large-type.png)
- [Cross screen maximum auxiliary](native-landscape-large-type.png)

Screenshots are shown using emulator, not representing real connection status. Screenshots were cropped, changed to full screen screenshots after review; this is a problem with screenshot scope.

This time does not include real dialing, SMS, feedback upload,Worker The deployment,Release Or TestFlight Release. Real network and background calls UI Test instead.

### iPhone Air Installation (2026-11-04）

Rebuild with existing developer signature after user authorization 0.9.8（164）, Contains the last Tab Size, top soft transitions, white slider arrows and classified rounded icon bottom frame. Signature integrity,9 a Mach-O the Date import check passed. overlaid install to iPhone Air and started successfully, not uninstalled; device version query is made by 163 Updated as 164Real calls and network behaviors are still pending.

### Press the screenshot to streamline the entry (2026-11-04）

Remove four navigation entry points (total 10):

- Check connections: System permissions, log details, and technical information.
- Connection and Device: LAN and VPNBluetooth connection and cloud Relaypublic domain name directly.
- Address and Matching Information: Public Domain Direct, LAN and LAN VPN.
- Pure local mode: call connection method, check connection.

This time only removes the entry and corresponding empty grouping of the above pages; pair records, connection ability and other pages keep the original behavior. 0.9.8（166）To iPhone Air; Device Version Query Confirmation 166, Successful startup, retain original application data.
