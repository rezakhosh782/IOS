# iTamas Native widget

2026-11-02, adopted Concept Plan 01 (historical screenshot omitted):White baseboard, dark text, blue gradient phone logo and blue operating entrance. Standard fonts are as easy as possible to restore the original image; lock screen monochrome, system margin, dark color and accessibility large fonts obey the actual layout of WidgetKit.

## Size and content

| Size | Content |
| --- | --- |
| Desktop small | Current device, connection method, recent status, update time |
| On the desktop | The left device status, the redaction number of recent calls on the right, and the content summary of recent text messages; jump record page respectively |
| Desktop Big | Device status and toggle controls; bottom left and right columns show the device’s most recent call details, recent text message body and time |
| iPad oversized | Up to two devices, respective entrances and call logs |
| Lock Screen Round | Phone symbol, device abbreviation, refresh status |
| Lock Screen Rectangle | Device, update time, recent status |
| Lock screen inline | Device Name and Recent Status |

The new version of Android reports true power; the old APK, no sampling or sampling expires with ”-” is unknown, and 82% of the concept map is not considered true. Gallery preview and test screenshots use sample devices and calls; the actual components of the home screen only load data saved by the app.

## Data and Operations

- `Shared/iTamasWidgetSnapshot.swift` Define display snapshots, redaction, and App Group file storage.
- The main app releases snapshots from the existing pairing directory and call history, the status changes immediately apply for refresh, up to once per minute when the status is unchanged. WidgetKit actual refresh timing is scheduled by the system, no real-time refresh is promised.
- Save up to  12 A pair of Android devices,6 The call ended and  6 SMS summaries of known paired devices. Snapshots do not contain pairing keys, network addresses, or  Push token; Call numbers keep only the first three and the last four digits. SMS text messages show content summary by user choice, up to  120 The number in the body will not be redacted.
- Component extension does not establish network connection; Relay is not accessed due to add component when pure local on. Recent online data is switched to ”Status to refresh” after 5 minutes via pre-scheduled timeline, not written back to offline status.
- Record and state entry use `airsim://widget/…` Jump to Status, Dial, SMS, Contacts or Recent Calls. Choose an existing paired device; no switching devices while the call is in progress. Taps do not initiate calls or send SMS directly.
- Widget and Live Activity share extension targets, not relying on each other for lifecycle. Neither component refresh nor real-time activity expiration log out of PushKit or end CallKit calls. Resuming live activity back to the foreground is performed by the primary app’s original state coordinator.

## Configure when you sign yourself

1. In their own  Apple Developer Account Creation  App Group, For example, `group.<Your logo>.airsim.widgets`. 
2. Main app for iTamas and `iTamasLiveActivityExtension` The App ID opens App Groups and associates the same group. Regenerate or have Xcode automatically update both provisioning profiles.
3. Set up the project build `AIRSIM_WIDGET_APP_GROUP` Set this flag in Debug/Release; do not publish default examples `group.com.example.airsim.widgets`. 
4. Two  target the  entitlements Refers to the same build variable; two  Info.plist the `iTamasWidgetAppGroup` Refers to the variable as well. Keep your respective Bundle ID and development team correct.
5. Build, sign and override the installation master  App(Inclusion of extensions); open  App Once, confirm the device is paired, return to desktop to add  iTamas Small components.

When shared groups are not configured correctly, components can only display empty status and cannot read devices across processes. Files within the App Group are protected by atomic writes and files available after first unlocking. Watch does not read this snapshot without adding same group permissions.

## Design Constraints and Acceptance

Use of apple-design skills in `widgets.md › Updating widget content`:Small component cycle refresh, no continuous real-time updates;`widgets.md › Adding interactivity`: The interaction should open the App in the correct location;`accessibility.md › Vision`: Text changes with the system.

Visually labeled as blue gradient telephone with white base, the rest is kept low decoration. Regular use of system header, caption, standard 16 pt content margins, 44 pt operation height. Light colors emphasize blueyo `#0052C7` 6.9:1 on white; dark emphasis on blue `#6BB3FF` The main button is black, about 9.5:1. The state provides text at the same time, not just the green dots. The maximum auxiliary word size reduces the number of historical bars and decorations, preserving device, status, update time and page entry.

Verify the record:

- Xcode 27.2 Final Code Simulator Build Passed.
- 4 Widget tests with 10 live activity coordination tests passed in a run of 10:34 overlay snapshot validity, file corruption/version compatibility, number redaction, jump URLs, 7 sizes rendering, and expiration restore and call status isolation.
- Render check contains 7 sizes light/dark with 4 desktop size maximum auxiliary wordmark, picture in [implementation](design/widgets-2026-11-02/implementation/). These are actual SwiftUI views rendered using sample data, not fake physical device screenshots.
- Finally, add limited scaling of minimum size state lines, and fix iOS 16 lock screen transparent background, build passed; review encountered Duo test host startup hang, restarted emulator, still not perform the test, has terminated these pending tasks. Existing renderings are from previous run, small-accessibility can still be seen before correction status omit number; final scaling effect needs to be completed.
- Duo emulator system gallery to find iTamas, the unpaired null status is displayed correctly after actually being added to the home screen.
- No physical iPhone/iPad signature installation, overnight refresh, real background caller, VoiceOver operation or system coloring appearance acceptance. Oversize verified by view rendering, not accepted on iPad home screen.

Real machine check: add support sizes; check device and redaction record after opening App sync; wait for cache expiration to confirm ”state pending refresh” instead of offline; click dial/sms should enter the correct page but not automatically send; switch dark color and maximum word; pure local switch to observe components without adding cloud request; lock screen call separately verify PushKit/CallKit is not affected by component expiration.

## 2026-11-02 Round corner fitting

Button baseboard, phone icon baseboard and profile `ContainerRelativeShape`Instead of fixed 12 pt and rounded corners by icon size. Real component outer boxes are still drawn by WidgetKit, keeping the system default content margins; no fixed radius outer boxes are set in extensions. Based on apple-design `widgets.md › Choosing margins and padding`:Content rounded corners should be coordinated with the component outer box.

The rendering test uses a 28 pt sample box to provide the container environment to check the inner and outer corners; this is just the outer box for testing, not the fixed radius of the production component. The size selection icon and menu box in the screenshot are iOS-based and are not part of the iTamas self-drawing interface.

This round corner modification builds through,`git diff --check` Pass. Oriented rendering review is still stuck in Duo test host startup stage, aborted; sample screenshots are not updated, rounded corners are actually displayed after emulator recovery or physical device installation.

## Medium Size Recent Record

The text message snapshot saves the device identity, content summary, time and direction, and does not save old message IDs that may contain full body. The old snapshot lacks the messages field is still decodable; the old text message record shows ”Open View Text Message Content” when the old text message record has no content summary, waiting for the main app to refresh. The widget continues to mark privacySensitive, masking the scene where sensitive content is requested.

11:13 Resumed Simulator Tests: 5 iTamasWidgetTests passed (including old snapshot compatibility, device record isolation, and full size rendering), updated implementation atlas. The previous small size maximum font and relative rounded corners were completed.

## Large size double bar record

Remove the ”Open Dial” and ”View SMS” fill button and the original bottom line of call history, merge the area into left and right columns. The left column displays the redaction number, in/out/out/out, and time of the latest phone calls; the right column shows the summary, receipt/out, and time of the latest SMS text message.

## Connection Mode and Device Switching

Desktop small, medium, large and oversized components add the Device Mode button, blue letter, left-aligned, no fill. Displays the selected device and talk mode; button loops to the next item, not the network switch.

Use of iOS 17+ `iTamasWidgetSwitchIntent: LiveActivityIntent` Execute in the background of the main app process, without switching to the main interface; iOS 26+ is clearly set `supportedModes = .background`And again `AppModel.performWidgetControl` Call the original `bindAndroidAgent` / `setConnectionMode`Update shared snapshots and real-time activity. iOS 16 does not support interactive widgets, displays the current value but does not provide switching.
- Normal mode order: VoWLAN → Bluetooth → VoWLAN+VoBLE → Cloud → Automatic. Only on the first three loops when pure local open, no change of pure local switch; main process check again according to current protected state, can not restore cloud with old snapshot.
- Device switch in stable cycle order, only paired devices are allowed; single device button disabled. Pair boot is still displayed when no device is available.
- Switching is prohibited in call, call and call termination processing. Component display disabled only as prompt, final judgment re-executed in main process.
- Intent carries the expected current value and the target value; repeat clicks or expired snapshots refuse to execute and request a refresh if they are inconsistent with the current value, preventing one operation from crossing multiple consecutively.
- Optional controls field is added for component snapshots; the original display is retained when no fields are available in older snapshots, waiting for app updates. Refresh widgets and live activity after switching, the system actually displays updates.

11:29 Final build passed, 6 widget tests and 10 real-time activity coordination tests total 16 passes; all size renderings were updated. Mode loop with pure local limit, old snapshot decoding is covered; Real multi-device switching and cross-process intent clicks still need acceptance on paired devices.

Large-size double-bar validation: first simulator compilation passed; directed test continuous stuck in XCTest host connection stage, including retry after restarting the emulator, no new rendering result has been generated. The final compilation and signature verification passed, overlaid installation on iPhone Air and successfully started, device verification version is 0.9.8 (154).

## Background Switching with Cold Start

Switching the intent `openAppWhenRun` To false, do not use the opening page as a prerequisite for execution. App entry registration delay initialization callback, background intent and SwiftUI page multiplex same AppModel; processor registers at model initialization, cold start press `start(sceneIsActive: false)` Restore state without triggering front-office permission requests. Multiplexing processor directly while running in the background. Data is protected before first unlock or CallKit has managed incoming calls, does not preempt the incoming processor. In-call, old snapshots, unpaired devices and pure local mode restrictions are still reviewed by the master process.

The implementation is based on:[Apple — Adding interactivity to widgets and Live Activities](https://developer.apple.com/documentation/widgetkit/adding-interactivity-to-widgets-and-live-activities) With [LiveActivityIntent](https://developer.apple.com/documentation/appintents/liveactivityintent).Record details entry is still open; only device/mode switch button is executed in background.

Background switching verification: emulator and physical device compile; Intent metadata generated by main app/extension `openAppWhenRun=false`, Backstage  supportedModes, Signed with  App Group Verification passed. New cold start processor initialization, multiplexing of existing processor and rejection result propagation test compiled, but simulator test host starts pending, did not execute to the test case, has stopped the task; cannot be remembered as test pass. iPhone Air 0.9.8(155), Still need to click mode from desktop/Device button verifies no front-end jump and tests separately  App Resident background and first click after being closed.

## Unread SMS vs Unviewed Caller Corner Signs

The ”Recent/SMS” tab at the bottom of the app shows the total number of reminders for the full local history; the ”Recent/SMS” header in the desktop, the ”Recent/SMS” header in the large component displays the number of reminders for the device. 0 hidden, greater than 99, shows ”99+”.

Read state is saved in the main app `history-attention.json`,Use the device-wide identity hash key and atomic write; do not send to Relay, does not affect Agent delivery ACK. Initial migration treat existing old history as viewed, avoid hundreds of old reminders out of thin air, and subsequent new deliveries count. Repeat synchronization does not increase the number, same delivery ID between devices independently statistics, sent SMS and deleted records do not count; corrupt status files are not overwritten by empty state.

Lord of lords  App Write the shared snapshot by the number of device aggregated; the snapshot will be updated and refreshed when the background SMS notification is successfully persisted, no additional network connection is initiated.WidgetKit Refresh timing is controlled by the system. press when old snapshots before upgrade lack count fields  0 Show.

Validation: Production `LocalHistoryStore` Completed 3 persistence tests with homolog model in macOS native assertion runner, covering device isolation, duplicate delivery, sent exclusions, read state restart retention, deletion, history migration, old SMS upgrade ID and corrupted file protection. iOS test target compiled; emulator host started hanging again, stopped, can not count as iOS test run pass.

The real package was finally compiled and signed/App Group verified. The iPhone Air has been installed, and the device list is verified to be 0.9.8 (156). After installation boot was rejected by the system Locked, the user needs to unlock the app once.

## Real Android Power

Large size and iPad oversized components present the current battery position shows the percentage of the phone, 0% is a valid reading. Lightning and green are displayed when charging; red when not charged and not higher than 20%, battery icon is split with percentage. VoiceOver provides sampling time. Samples over 5 minutes or more than 60 seconds before time display ”-/Power to Refresh”, Timeline contains charge expiration refresh points, and no expired samples are treated as real-time values.

- Android read from system ACTION_BATTERY_CHANGED sticky intent, no new permissions, no resident broadcast receiver. Reference [Android Power Documentation](https://developer.android.com/training/monitoring-device-state/battery-monitoring). 
- Certification of VoWLAN `/v1/health`Certification of VoBLE `device_info` Added optional battery. Refreshes when connected or back to foreground; refreshes every 60 seconds when foreground is not on call, disconnects and no new background maintenance.
- Standalone’s original heartbeat carries the battery, which is saved to the original state record after worker check-in; no new heartbeat frequency, KV write or request channel.
- AVF Android comes with X-iTamas-Android-Battery in the authentication command long poll, Go Agent validates and caches it short, and then reports it in a heartbeat. Never use virtual Linux sysfs power data as your phone’s power.
- iOS only selects the latest valid sample from certified local, Bluetooth and allowed cloud status for paired devices. Pure local does not select cloud candidates, no new Relay requests; Widget itself is not connected.

The field is `battery: {percent: 82, charging: false, observed_at_ms: 1800000000000}`. Abnormal metadata does not cause the entire health response decoding failure; no other device data is borrowed when missing or expired.

New versions of Android APK and iOS are required to take effect; new versions of Worker are also required in the cloud, and Go Agent is upgraded in AVF. The old terminal is still connected without fields, only unknown charges are displayed.

Verify:Android JVM Full test and Debug APK Build,Go Agent Full test and Worker 70 Passed test (including real heartbeat status query power transfer and old end missing field clearance).iOS Test target compiled through; production  Swift Type of power in  macOS Native runner via  0%, Charging, Expiration, Future Time, Abnormality  JSON, Snapshot round trip and expiration time check. Not claimed this time  iOS Simulator use case run or physical device charge and discharge acceptance pass.2026-11-02 Covered installation  iPhone Air 0.9.8(157)and successfully launched, Samsung  SM-F766U Standalone 0.9.8.20(125, Debug), Keep the application data.Worker Deployed to  airsim-push.remotepilot.site, Version  ID For  a26b1fc8-49a0-4763-8e90-9c6864511216, On the line  healthz Normal. The real system power is  13%, When not charged,VoWLAN Certified Health Interface (ID Verification) and Online  Relay Status queries return consistent power samples. The widget desktop display and charge-discharge changes are still pending. Standalone”Requirements to update their built-in  Agent, Independent  AVF Linux Agent Not Installed, Not Released  Release. 

## Unread identification of list entries (2026-11-02)

The number of unreads in blue (greater than 99 shows 99+) is displayed next to the title of the SMS session. The persistent unread collection is shared with the bottom SMS Tab and widget; open the session along with read processing. The last call has a red “not viewed” tab for each outstanding record that has not been viewed.

The above list identification version is 2026-11-02 Cover installation and start in iPhone Air, Device Query Confirmation 0.9.8（158）The Lord App With Widget Extended signature and App Group Validation passed, no old application uninstalled. Real new SMS/Unreceived call list identification and clear interaction for acceptance.

## Large size recently recorded five bars each (2026-11-04）

Large size widget retains left and right two columns, show the latest by current device 5 A call and 5 Text message, reverse order. Call display desensitization number, call in/Exhale/Unpicked and time; SMS shows content summary, direction and time. Header marker still indicates that the device is all unread/No number of views, no display bar limit; red dot for missed calls, blue dot for unread text messages.

Compress the device information above with the list line spacing, leaving room for five records; larger font or smaller available height reduce the number of rows by actual space, avoiding cropping. Medium size retains original single-bar summary; lock screen component is unchanged.

Shared snapshot by original“All equipment combined 6 Bar”Change to“Each paired device 5 Bar”, At most 12 Device. Front-office and back-office SMS updates use the same filter rule to avoid one device's history from crowding out other devices. Added optional unread/unseen field, compatible with old snapshots; does not export old messages that may contain text message body ID.No network access added or changed incoming audio path.

Validation: Main ApptheWidget The extended iOS Debug Build pass (unsigned, not installed); Production Snapshot type native assertion covers 5 lines per device, inverted order, unfamiliar device isolation, read state, and codec round trip. Already XCTest Regression is added, but not running iOS XCTest Host. Desktop SwiftUI Render Check Cover Shallow/Dark colors and different component heights; desktop check only shielded macOS Supported lock screen branches, using the same large size layout, are not substituted iPhone WidgetKit Final real acceptance.

2026-11-04: The above five records change with local test pack 0.9.8（163）Covering the installation to iPhone Air and successfully launched.Main App With extended signatures and shared group check-ins passed; desktop actual presentation is still pending user acceptance.
