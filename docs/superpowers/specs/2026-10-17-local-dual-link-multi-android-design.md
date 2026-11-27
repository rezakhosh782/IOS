# Local Dual Channel with Multi-Android Connection Design

Status: The user is already  2026-10-17 Reply ”Start” to approve this first edition range and reply to ”Execute” selection  Native Implementation. device domain registry, sharing  BLE Radio, Multi-device routing and reminders have entered the regression; full review and construction is being completed. Two Android physical devices have not been accepted, installed, submitted or published. Xcode Test Service.

## 1. Confirmed Rules of Use

- Added VoWLAN+VoBLE dual-channel option in the settings, with single VoWLAN, single Bluetooth, cloud, automatic mode retained.
- An iOS iTamas can connect multiple paired Androids at the same time, instead of just saving multiple pairing history and switching.
- Android device is specified by the user when dialing out; the default dialing device simply dials preferences and does not filter incoming calls from other devices.
- Caller action always points to the true Android caller, not transferred due to default device or current list selection changes.
- When Android A calls, Android B calls only alerts, does not interrupt A, does not automatically answer or hang up any one.

The following first-edition scope and technical trade-offs are proposed by the implementer and go into the plan with the full design approved by the user; implementation details are still handled at the authorization boundary.

## 2. First Edition Scope and What Not to Do

The new mode is tentatively named ”local dual channel”: VoWLAN and VoBLE maintain authentication control connection at the same time, without forcing Relay or PushKit on the same device. Before calling, the same device takes priority VoWLAN, then select VoBLE; only one link holds audio, does not copy PCM while playing.

The first version does not commit to seamless migration of VoWLAN↔VoBLE during calls. Continue to maintain the existing ”this call transmission lock” security contract in the repository: the current link fails, only perform the recovery of the existing transmission, binding the same call and generation; the recovery fails, clearly prompts this call to fail.

The first version only allows iPhone to hold all-the-way audio, no cross-Android hold/meet/mix, and no cloud multi-device push protocol, Relay deployment, or Apple Watch direct multi-Android connection. Cloud and Auto mode maintain their existing behavior; new modes are not required for existing Wi-Fi features.

Acceptance covers at least two Androids connecting, standby and receiving incoming calls at the same time. Resource limits for more connections are determined by actual testing, do not impersonate concurrent capacity with the number of saved devices, and do not promise unlimited connections.

## 3. Dial, Call and Concurrent Reminder

### Specified Device Dial Out

Snapshot user selected at start of dialing operation  agentID; Select only allowed available transfers within this device. Undialable when selected offline, and not dialed out from another online device. Dual channel “Available” must come from authentic authentication, control, and media capabilities, not paired cache or  HTTP 200 Instead.

Once a call starts, the device, call identity and transmission attribution does not change with the default dialing device. Hang-up, Denial, DTMF, Audio Start, and Low Volume policies use this attribution.

### Answer incoming calls at idle

The caller comes with a certified source device. Only the user explicitly answers, the unique audio ownership is obtained for the device. The original callID and number of different Androids may be the same, and cannot be weighed separately. Multiple idle calls remain at the same time.

### Calls from other devices on the call

1. A continues the call, and neither audio, CallKit master call nor Spirit Island master timer are replaced by B.
2. B’s first effective ringing event generates a clear source reminder, including device name and caller information, comply with system privacy settings. By default, visual cues and system allow tap feedback, do not mix into A’s PCM, and do not refresh repeated reminders with each state.
3. B continues to ring itself; iTamas does not send reject, hang up, answer, PCM start or controlled volume down commands due to iPhone busy.
4. After A, check whether B is still ringing; when still ringing, allow the user to answer, not automatically. If there are more than one still ringing device, keep all the sources, wait for the user to choose, not automatically pick one.
5. B ends with its reminder and correctly records the actual final state it was not connected/processed on Android; B’s end event cannot end A.
6. Repeated events, disconnects and late alarms cannot be restored. Notification operations must carry the source device and call ID to verify current status before operation; do not re-infer the target with the current global selected device.

Lock screen/Backstage alerts are limited to iOS actual authorization and system scheduling. You cannot promise to back off-line local caller a certain wake up call.

## 4. Session Isolation with Existing Code Adjustment Direction

Currently currently `VoBLECentralController` Hold a peripheral, an active authentication session and a set of pending commands;`CallKitController` With `AppModel` The primary call status is likewise geared towards single current calls.`VoBLEPairingStore` Keychain credentials have been saved by identity, multi-credentials do not equal multi-active connections implemented.

This round should split the following responsibilities, specific type names with document boundaries left to the implementation plan:

- One shared Bluetooth discovery/system recovery entry manages multiple peripherals, avoiding continuous full scan of each device.
- Each authenticated agentID has independent peripherals, authentication status, encrypted session, message splitter, replay window, command continuation/timeout, reconnection generation and current device data.
- The device level coordination layer combines VoWLAN and VoBLE of the same agentID into two candidate links. You can’t guess that the two links belong to the same device by display name, phone number or peripheral UUID.
- The call key contains at least `(agentID, callID, generation)`,Also establish a clear mapping with CallKit UUID; here generation is a unified call generation, can not directly treat BLE session generation and VoWLAN connection generation as equal. Two transmissions retain their respective reconnection generations independently, combined with Android authoritative call ID and authenticated temporary ID mapping to the same call; double transmission reporting the same call can only produce one call entity.
- Global Audio Arbiter allows only one active media lease; control connections for other devices continue to stand-by and do not start PCM for ”online”.
- Bluetooth resolution, authentication, Keychain I/O and PCM scheduling continue to leave the UI main thread. The UI only receives merged device status and cannot restore the cardton caused by previous scans.

Global Android bindings are available for default context dialing and cannot be filtered as incoming subscriptions; deleting/disabling a device must still prevent automatic reconnection. Unconnecting, credentials, manual routing, and pending tasks when deleting only one device without affecting other devices.

VoWLAN currently has global credentials entry: new device registration and routing must have a clear device-credential association, and cannot be paired at once to override the authentication materials being used by other devices. Old installed credentials and existing connections are retained; only successfully authenticated existing bindings or explicitly repaired by users can migrate to device-level records.

Upgrade Compatibility Supplement: Older installations that do not have ”Default Dial-Out Device” may also be paired effectively. Allows the candidate to redo the nonce binding identity HMAC check with the old key, save it after success `agent_id` Device credentials; if another default device is specified, no global old key is used for candidate devices. Broadcast names, numbers, or HTTP 200 are not migration proofs.

This round is not designed with multi-device SMS product interface; however, any event sent by the connection layer must retain the true source. The target of existing SMS sending operation must be locked at the time of submission and cannot be rewritten by another device in the background.

## 5. CallKit, Backstage and security perimeter

Dual-channel does not rely on cloud push; CallKit is native call system integration, not equal to turn on Relay. New mode must not disable CallKit for Bluetooth calls along the old Boolean value of Local Mode or start a new Relay query/registration timer for dual standby.

Local B caller walks the alert branch during A call, not covering A’s system call object. If you receive a real VoIP push, you must still report CallKit according to Apple’s rules. You cannot replace or ignore PushKit with local notification.

Standby B is not affected. Logs only record redaction status, generation and fault classification, and do not log keys, full number text, SMS body, or PCM.

## 6. Migration and delivery boundaries

- Incremental increase mode, old set values and old pair records are still readable; do not reset existing user mode or silently change to dual channel.
- Enable two local control links in the new mode, release resources by ownership when left mode; active calls are not transferred to another device/link due to change of mode settings.
- Continue to be compatible with Android with only one link, not falsely ”dual-channel ready”.
- Form an implementation plan first, layer migration device session, call attribution and prompt strategy, then access mode and presentation; each layer retains regressable old functions.
- This document is not an installation, commit, push, Release, TestFlight or production Relay deployment authorization. Actual installation and release are performed as specifically requested by the user.

## 7. Acceptance

Automation should cover: two device active connection not covered; source same number / callID not collide; double transmission event with the same device de-heavy; default dialing device is different from incoming device; selected device offline does not change machine dialing out; A call when B alert, B hang up does not affect A; Two cases where B still rings/ended after A ends; late reply and old generation callback; deletion of single device does not affect another; paired but not authenticated cannot dial; only current PCM owner triggers volume takeover; old mode and SMS session navigation do not return.

The physical device uses at least one iPhone and two Android devices: two standby simultaneously, dial/call calls, call B in A call, two belongings with the same number, lock screen reminder, Wi-Fi/Bluetooth disconnect, repeat events without repeated ringing, no string/echo and UI cardton. Dual channel also requires verification that Bluetooth can create next pass when there is no Wi-Fi, VoWLAN can create next pass without Bluetooth, and no protocol confirmation link migration occurs for the current call.

## 8. Reference

- Existing protocols and routing constraints:`codex.md`, `iOS/iTamas/ConnectionModePreference.swift`, `iOS/iTamas/VoBLECentralController.swift`, `iOS/iTamas/VoBLEPairing.swift`, `iOS/iTamas/VoWLANAuth.swift`, `iOS/iTamas/CallKitController.swift`. 
- Apple Core Bluetooth Multi Peripheral Connectivity:[Performing Common Central Role Tasks](https://developer.apple.com/library/archive/documentation/NetworkingInternetWeb/Conceptual/CoreBluetooth_concepts/PerformingCommonCentralRoleTasks/PerformingCommonCentralRoleTasks.html). 
- Backstage/strong retreat border:[Bluetooth State Restoration app relaunch rules](https://developer.apple.com/documentation/technotes/tn3115-bluetooth-state-restoration-app-relaunch-rules). 
VoIP Push cannot be changed to arbitrary reminders:[Responding to VoIP Notifications from PushKit](https://developer.apple.com/documentation/pushkit/responding-to-voip-notifications-from-pushkit). 
