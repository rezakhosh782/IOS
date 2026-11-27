# iTamas Set up the full level UI/UX Journey

2026-11-04 · Based on VoBLE Work Tree Existing Settings · **interactive prototype; native settings have been retrofitted with this structure, see [Implementation and Validation](IMPLEMENTATION.md)**.

## Open and use

- [Clickable prototype](index.html): Offline Direct Open HTML No dependencies are needed. Current sessions are also accessible `http://127.0.0.1:8768`.
- The left side is 44 a page entry; on the right 12 The mission journey and 7 kind of scene; click“All page”View the full page atlas.
- Configuration, pair code, connection result in prototype are all demo values, do not access real devices,RelaytheGitHub Or a third party that will not dial, send text messages or upload logs.
- [Initial Hi-Fi Direction](concept.png) · [Interactive Version Overview](prototype-overview.png) · [Machine Readable Pages and Journeys](flows.json).

## Information Architecture

```mermaid
flowchart TD
  S[Set Home Page] --> P[Pure Local Slider with Instructions]
  S --> D[Current Equipment Summary]
  S --> C[Connect with Device]
  S --> N[Call and Text]
  S --> W[Spirit Island with widgets]
  S --> A[Appearance vs. preference]
  S --> H[Help and Diagnosis]
  S --> V[About iTamas]
  C --> C1[Call connection method]
  C --> C2[Add and manage devices]
  C --> C3[Local Area Network and VPN / Bluetooth / Relay / TLS]
  C2 --> C4[Autodiscovery / Manual IP / Bluetooth Security Code / Domain name pairing for first time]
  C4 --> C5[Certification Results and Link Status]
  N --> N1[Cloud Notification / Verification Code Copy]
  N --> N2[Running in the background / System Permissions]
  N --> N3[Notification Forwarding Target with Template]
  W --> W1[Display switch / Device sorting / Add a tutorial]
  A --> A1[Appearance choice / System Accessibility Guidelines]
  H --> H1[Local / Bluetooth / Cloud Check]
  H1 --> H2[Check the results / Failure Steps / Resume action]
  H --> H3[Logs / Manual feedback / How to Use]
  V --> V1[Update Notes / Check the version / Project and Download]
```

**Hierarchical Conventions:** L0 It is the front page;L1 are six classifications and purely local instructions;L2 Is the configuration with the tool;L3 are details, inputs and results; individual L4 It is the next step in the matching or template editing task. The matching entry can also be directly from the home page device card. Common switches do not bury into advanced pages.

## Interaction and Status Rules

| Scenes | Showcase | User Action and Results |
|---|---|---|
| First unpaired | Home Invitation“Connect your Android phone” | Add a device → Chosen → Permissions and one-time codes → Certification → Control/Audio separately checked |
| Device Online | Device summary shows actual link; connection settings show user preferences | Pattern selection success not disguised as link ready |
| Android Offline | Offline for the time being, keep matchmaking records | Rediscovery / Manual Address / Check; does not automatically delete credentials |
| Matchmaking successful but bridge unready | Identity passed, audio not ready | Point to Android Bridge and permission check without false positives“Callable” |
| Permission Denial | Clear which permissions are missing | Open the system settings guide; real system pop-up iOS |
| On the call | Link, Pure Local and Domain Change Not Available | Explained“Can be modified after the call”, Not cutting out the current call |
| Pure Local is on | Clear top status, cloud self-test/Sign up/Restricted feedback | VPN with bluetooth direct connection continues; does not put external VPN Dependency Misconception Relay |
| Open Pure Local but Android Offline | This machine is blocked, Android is synced | No cross-end synchronization is complete; check status after reconnection |
| Sync or save failed | Old settings are reserved, input to keep | User correction or manual retry; no silent retry submission |
| Self-test failure | Step by step / Failure Steps / Unchecked steps apart | Expand failure position, go directly to corresponding settings; can not equal all links offline with no heartbeat |
| Feedback upload failed | Draft left on page, error near submit button | Manually retry, not automatically upload |
| Forget the device / Clear Logs | Confirm panel stating removal range | Confirm or cancel; SMS, call logs are not deleted. |
| Raw Log Export | Reminder to check content before sharing | Original logs cannot be collectively called“Desensitized”; Feedback desensitization line |
| Live Activity Expiration | Explain the system time limit to avoid false alarms offline | Back to the front desk to resume display,PushKit / CallKit Independent |
| Update Check | Inspect / Failure / Current channel | GitHub Updates are not subject to purely local restrictions;TestFlight Distinguish from self-signing channels |

**Important constraints:**
- when purely local closed,VoWLANBluetooth andVoWLAN+VoBLE,Automatic and cloud all allow users to manually self-check in the cloud. Self-check only read check, no dialing, no texting.
- Cloud notifications are separate from the call link;“No Cloud Calls Currently”It does not equal Relay Offline.
- Pure local switch blocking iTamas Relay Related outlet, does not claim to turn off all internet. android third party notification forwarding independent configuration, prototype stating its access to third party services.
- TLS Public network pairing is explicitly annotated experimental; does not accept plaintext public networks, ignore certificate errors, or treat control authentication as audio acceptance.
- Notice forwarding to retain existing **Sync the next time you encrypt pairing** The fact that saving this machine does not show up after“Android is in force”.
- Privacy field uses empty security input, does not prefill the real password, key,Webhook Address or cell phone number.
- The form returns to keep the draft; clear unedited before giving up. Buttons complete, fail, and retry status are present.

## Twelve End-to-End Journeys

### 1. Daily use · Find Common Settings

Set up → Call and Text → Spirit Island with widgets → Appearance vs. preference

Home page only leaves summary and entrance, long instructions expand on demand.

### 2. First use · Auto-Discover Pairings

Set up → Connect with Device → Add a device → Discover Android Phone → One-off pairing → Matchmaking results → Redmi 9

Open the Android Matching Window → Enter a six digit code → Identity → Verify gateway and audio separately.

### 3. Off the net / VPN · Manual pairing

Set up → Connect with Device → Add a device → Manual Address Pairing → Matchmaking results → Local Area Network and VPN

With Android IP and paired ports; the same tunnel does not mean that all ports are reachable; does not require Relay.

### 4. Bluetooth · Security Code Confirmation

Connect with Device → Bluetooth connectivity → Check the security code → Matchmaking results

Device discovery and security code confirmation are two steps, number inconsistency is cancelled.

### 5. Purely local · On and off limits

Set up → Pure Local Mode → Call connection method → Cloud Relay → Submit feedback

Turn on and block iTamas Relay; Check, upload to give restricted instructions; resume as per original preference after closing.

### 6. Cloud Barrier · Self-testing to recovery

Set up → Help and Diagnosis → Check the results → Problem and Handling Method → Cloud Relay → Check the results

Diagnosis is not call mode. pure local when off VoWLAN / Bluetooth / Both channels can run cloud self-test.

### 7. Experimental · Domain name pairing for first time

Connect with Device → Add a device → Public Domain Matching → Domain Name Direct Tutorial → Matchmaking results → Public Domain Direct

Effective TLS Certificates, three entrances, identity authentication; temporary pairing entrances run out of closed, audio other acceptance.

### 8. Notification of forwarding · Configuration and Sync

Call and Text → Notification of forwarding → Forward target → Message Template → Notification of forwarding

Save Native Draft → Indicated waiting for next pairing sync. 3rd party forwarding is independent of Relay.

### 9. Showcase · Small Component and Spirit Island

Set up → Spirit Island with widgets → Device display order → Desktop widget → Lock Screen and Spirit Island

Adjusting the display order does not switch the calling device; expiration does not equate to offline.

### 10. Fault feedback · Manual and recoverable

Help and Diagnosis → Check the connection → Check the results → Detailed Log and Technical Information → Submit feedback → Upload Content Range

Diagnose first, read logs on demand, check upload range, upload manually; fail to retain drafts.

### 11. Device Management · Safe Removal

Connect with Device → Redmi 9 → Address and Matchmaking Information → Redmi 9

Choose to forget → Indicate Clearance Range → Delete or cancel. No need to clear system SMS.

### 12. Update · Know and Check Version

About iTamas → Updates → Check for app updates

Real channels determine how to update; version checks are not restricted by pure local switches.

## Existing Feature Migration and New Designs

| Current Entry / Features | The revamped entrance | Nature |
|---|---|---|
| Pure local slider, full segment explanation | Home Slider + Pure Local Instructions | Retain the slide, explain the fold |
| Connection Mode, Repeat Connection Status | Connect with Device + Home Page/Equipment Summary | Distinguish preferences from actual links |
| Private Net Segment / Tailscale | Local Area Network and VPN → Custom Private Network Segment | Retain whitelist verification |
| Android Auto/Manual/Domain pairing | Add a device → Corresponding to pair tasks | Retention of Certification and Experimental Boundaries |
| Paired devices, delete button | Equipment details → Forget the device | Clear confirmation of scope |
| Bluetooth pairing/Scan/Clear credentials | Bluetooth connectivity → Security Code / Unpairing | Retention of Double End Certification |
| Relay Address and Registration | Cloud Relay | Address verification is separate from device registration |
| Cloud Self Inspection | Help and Diagnosis / Relay Quick Entry | Retain pure local limits and remove pattern limits |
| Bluetooth Diagnostic Indicator | Detailed Log and Technical Information | Remove Technical Data from Home Page |
| Cloud Notification, Back Office | Call and Text → Running in the background | Separately Explain Wake vs. Power Consumption |
| Verification code auto copy | Call and Text | Retain Cover Clipboard Instructions |
| Notification Forwarding, Target, Template | Call and Text → Notification of forwarding | Goal and template unfold |
| Live Activity Switch and Device Sorting | Spirit Island with widgets | Sort Not Switching Calling Devices |
| About, Update, Download | About iTamas | Channel Description Aggregation |
| Appearance | Appearance vs. preference | Default follow system |
| Verbose With the Export | Help and Diagnosis → Detailed Log | Raw Logs Before Sharing Check |
| Feedback Description, Remarks, Manual Upload | Help and Diagnosis → Submit feedback | Retain Manual vs Pure Local Restrictions |
| Local/Bluetooth unified check, failure disposal page | Check the connection → The results → Next steps | New organization and presentation, need access to existing state sources |
| Permission Summary, Upload Range Preview, Task Tutorial | Corresponding to set secondary/Level 3 Page | Design new entry, not the client implemented |

## Full Page Index

| ID | Page path | Interaction convention |
|---|---|---|
| `home` | Set up | Pure local slider is fixed to the first card. Connection status is separate from selected mode. Long explanation only appears in details. |
| `local` | Set up → Pure Local Mode | Sliding to the end→Immediate display in processing→Successful status; Failed to keep the original settings. No switching in calls. Native block when offline, Android is synced. |
| `connections` | Set up → Connect with Device | Replacement mode does not equal connection success; present actual link at current device card. |
| `mode` | Set up → Connect with Device → Call connection method | Can not be changed during calls; the cloud is not optional when pure local, only try local. |
| `device` | Set up → Connect with Device → Redmi 9 | Number missing display“Carrier not provided”, No numbers. Forget the device to confirm, keep the phone system SMS. |
| `deviceInfo` | Set up → Connect with Device → Redmi 9 → Address and Matchmaking Information | The mask identity, certificate, and port are only on this page; no pairing keys are shown. |
| `add` | Set up → Connect with Device → Add a device | Shared one-time pairing boot; no first configuration required Relay. Domain name first pairing must TLS. |
| `discover` | Set up → Connect with Device → Add a device → Discover Android Phone | Permission Denial→System Permissions Guide; No Devices→Resweep or manual address. matchmaking success with gateway available must be demonstrated separately. |
| `pairCode` | Set up → Connect with Device → Add a device → Discover Android Phone → One-off pairing | Errors can be corrected in situ, and continue to verify control and audio status after success. |
| `manual` | Set up → Connect with Device → Add a device → Manual Address Pairing | Fill in the Android address and this pairing port; not iPhone The addressADB port. network error reserved input. |
| `domainPair` | Set up → Connect with Device → Add a device → Public Domain Matching | Explicit experimental markup; three ports each have duties; certificate check cannot be skipped. Success does not mean audio accepted. |
| `paired` | Set up → Connect with Device → Add a device → Matchmaking results | The pairing was successful but PCM / Does not show when gateway is not ready“Callable”; No fallback to write Relay. |
| `bluetooth` | Set up → Connect with Device → Bluetooth connectivity | Bluetooth pairing adopts two-party security code confirmation; failure supports retry and clear credentials confirmation. |
| `sas` | Set up → Connect with Device → Bluetooth connectivity → Check the security code | Digital inconsistencies must be cancelled; dial and audio are not open until certification is completed. |
| `network` | Set up → Connect with Device → Local Area Network and VPN | Regular users don't need to edit CIDR; Tailscale It is supported by default. |
| `prefixes` | Set up → Connect with Device → Local Area Network and VPN → Custom Private Network Segment | Check CIDR; Deny invalid or disallowed public range; failure stays on current page and retains input. |
| `relay` | Set up → Connect with Device → Cloud Relay | Any call mode can be manually self-checked when pure local shutdown; saving a new address is not a registration success. |
| `tls` | Set up → Connect with Device → Public Domain Direct | No device pairing first; no modification is prohibited in calls; control authentication is saved after successful, audio still needs to be measured. |
| `tlsGuide` | Set up → Connect with Device → Public Domain Direct → Domain Name Direct Tutorial | Tutorial multiplexed with actual form; native page foldable unfolds, does not require users to remember protocol details. |
| `calls` | Set up → Call and Text | Cloud notifications are independent of call mode; disable but not forget original preference when pure local. |
| `background` | Set up → Call and Text → Running in the background | Retain existing settings, first turn on to emphasize power consumption; turn off won't turn off PushKitDo not commit to forced withdrawal after call. |
| `forwarding` | Set up → Call and Text → Notification of forwarding | Retention of existing“Next time pair sync”Behavior; cannot show as instant distal effective. independent forwarding may access third party services. |
| `forwardEditor` | Set up → Call and Text → Notification of forwarding → Forward target | Sensitive information is not prefilled; save will not send test SMS. body and number send range clear. |
| `templates` | Set up → Call and Text → Notification of forwarding → Forward target → Message Template | Templates are retained as drafts and eventually saved with forwarding targets; return without dropping drafts. |
| `widgets` | Set up → Spirit Island with widgets | Real-time activity expiration is not offline; back to foreground resume, does not affect incoming link. widget updates are subject to system scheduling. |
| `order` | Set up → Spirit Island with widgets → Device display order | Only the display order is affected, no actual calling device is switched off. |
| `widgetGuide` | Set up → Spirit Island with widgets → Desktop widget | Large size up to five bars per bar, adaptable by space; unread corners are consistent with body. Button toggle does not open main App. |
| `islandGuide` | Set up → Spirit Island with widgets → Lock Screen and Spirit Island | No new background renewal commitment; expiration display is separated from real device status. |
| `preferences` | Set up → Appearance vs. preference | Keep existing appearance settings, follow the system by default. Text is adjusted with system assistive functions. |
| `accessibility` | Set up → Appearance vs. preference → Language and Accessibility | System fonts, reduce dynamic effects,VoiceOver Maintain system behavior; this page provides guidance. |
| `help` | Set up → Help and Diagnosis | Checks are performed only after user clicks; no auto upload, no dialing, no texting. |
| `diagnostics` | Set up → Help and Diagnosis → Check the connection | Local, Bluetooth unified check entry is proposed to add organization; follow existing state and diagnostic sources. |
| `result` | Set up → Help and Diagnosis → Check the connection → Check the results | The result is check time, not disguise real-time online. Push Credentials,Relay identity, registration,Agent Heartbeat with Command Routing. |
| `checkDetail` | Set up → Help and Diagnosis → Check the connection → Check the results → Problem and Handling Method | Keep technical reasons in the fold details, avoid putting permissions, networks and PCM Faults are mixed up. |
| `permissions` | Set up → Call and Text → System Permissions | Do not fake system authorization popup; click open system settings and re-read the real state after returning. |
| `logs` | Set up → Help and Diagnosis → Detailed Log and Technical Information | Manually reading Android requires verified direct connection; check content before exporting share, you can't assume the original log is completely desensitized. |
| `logDetail` | Set up → Help and Diagnosis → Detailed Log and Technical Information → Log details | Support text selection and copy; avoid default layout. |
| `feedback` | Set up → Help and Diagnosis → Submit feedback | Support paste; input area scrollable when keyboard pops up. pure local disallow upload; failed to keep drafts, not automatically retry. |
| `feedbackPreview` | Set up → Help and Diagnosis → Submit feedback → Upload Content Range | This is not the full original log autoupload; desensitization preview and withdrawal entry are well-designed items for this round. |
| `guide` | Set up → Help and Diagnosis → How to Use | All tutorials can return to the action page. |
| `guideDetail` | Set up → Help and Diagnosis → How to Use → Connecting Ready with Barricades | More network parameters are completed on the corresponding configuration page, do not require users to repeat the input. |
| `about` | Set up → About iTamas | Check for updates independent of Relay; Pure local still allowed GitHub Version check. |
| `notes` | Set up → About iTamas → Updates | Do not treat designed features as official releases. |
| `update` | Set up → About iTamas → Check for app updates | Follow the actual channel differences:TestFlight Updates go to system channels; unsigned IPA Can not be installed directly. |

## Full Size Page Atlas

- [01 · Six Core Pages](01-overview.png)
- [02 · First Matchmaking Process](02-pairing.png)
- [03 · Device and Network](03-device-network.png)
- [04 · Bluetooth,TLS With Pure Local](04-bluetooth-tls.png)
- [05 · Notification and Permission](05-notifications.png)
- [06 · Show and Preference](06-display.png)
- [07 · Diagnosis and Feedback](07-diagnostics.png)
- [08 · Guide and Update](08-help-update.png)

Static maps show initial viewports of each page; forms over screen height can be scrolled in prototype.“State Lab”And specific operation showcases.

## Design basis and realization of boundaries

Adopt Apple Design Principles of set-up, layout, input, feedback and modal interaction:`settings.md › General settings / Task-specific options` the “Put general, infrequently changed settings in your custom settings area”; `entering-data.md › Best practices` the “Dynamically validate field values”; `sheets.md › Best practices` the “Display only one sheet at a time”; `feedback.md › Best practices` the “Consider integrating status feedback into your interface”.

This prototype is Web Display rather than native implementation: use explicit return entry, system style grouping,44 Touch rows above, status with text, keyboard focus, cancel tasks; switch between dark and large fonts. Native implementation should continue to use SwiftUI Dynamic typeface,VoiceOverSystem permissions page and share panel;Duo / iPad Lists and details are not available. Web The fixed phone box of the simulator is copied into production fixed size.

Native dynamic fonts and primary navigation have been verified by emulator; full VoiceOverReal keyboard blocking,Duo Folding, background lifecycle and cross-end synchronization still require real-time verification. Prototype pages are not Release.Native implementation and actual acceptance [Implementation and Validation](IMPLEMENTATION.md), Not deployed at this time Worker.

## Prototype Inspection

See you [Automated Check Record](verification.json).Overwrite page jump, form error, pair status separation, pure local limit, bluetooth mode cloud self-test, call lock, feedback fail to retain draft, delete confirmation, set top undo,TLS Input and Dark/Large font layout; results only apply to this interactive prototype.

Duo Native Validation Scope and Results:[DUO-VALIDATION.md](DUO-VALIDATION.md).
