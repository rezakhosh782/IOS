# CallKit Caller Number Isolated from Device Region

## User Feedback and Evidence Boundaries

User Notes: When an iPhone using an Apple ID in the US receives a Chinese SIM call, the system shows `+1` and the wrong number format. There is no faulty screenshot or original payload, you can’t assert whether the Apple ID is the direct cause, nor can you confirm whether the error occurred in the system caller interface or history.

Static Exclusion Finds:

Android Telecom Reading `Call.Details.handle.schemeSpecificPart`The call path does not follow the iPhone area code.
- The agent’s CLIP/CLCC/DSCI path reads the reported numbers; currently no number type field is converted to a uniform E.164 number. No guessing or rewriting these numbers.
- Worker vs. iOS PushKit parsing was not added by Apple ID or Locale `+1` The logic.
The iPhone and Watch originally used numbers without a national area code as CallKit. `.phoneNumber`The device region and remote SIM region may differ, so there is a display ambiguity.
- Address Book `ContactStore.normalized` Will go off. `+86` Used to match with contact cache but not added `+1`No change in contact data format.

## Modifications

Sharing `iOS/Shared/CallKitNumberPresentation.swift`For iPhone and Watch incoming calls, CallKit entrances:

1. A clear international number (`+` Start, reasonable length, numbers and common separators) `.phoneNumber` and original values that neither replace the true `+1`Nor to force add. `+86`. 
2. No area code, short number, service code, unknown number `.generic`;Explicitly use the original value as the display name when there is no contact name, avoid interpretation by receiving device region.
3. Keep the actual dial string, PushKit payload, call identity and routing logic; no conversion `00` / `011`No moving history records.
4. Keep the title of the virtual notice and  iTamas The name of your contact.

Cost: No area code number is no longer given to CallKit phone number match; system address book association and system recent callback behavior require real-time acceptance. Explicit international area code still uses phone number handle. `+1`. 

## Validation

New `CallKitNumberPresentationTests`, local numbers covering China/other regions, explicit `+86`/`+1`/Other area code, contact name, unknown number, invalid format, constant dialing target, real PushKit and outgoing transaction entry, virtual notification title.

Verification status: iPhone / Watch emulator target and test target containing 9 number special tests completed compilation, link, no compilation error;`git diff --check` Through.

Initial automatic testing stopped at startup: iOS 27 after reboot `-testLanguage en -testRegion US` The retry has not started, and the new iOS 26.5 emulator has not started. Mac load averages have been reached during this period `363.04 / 230.47 / 124.61`. The test command was interrupted, the compilation result is not counted as a test pass, and no other project process is closed.

Release stage supplement: English/US region, new  9 Number show and  CallKit All entrance tests passed. Complete source code return  387 the item  385 Through the 2 Item failed (multi-device link timeout,Watch Takeback Return After Occupancy Release `stale`), does not claim full approval. Final reruns and TestFlight 152 uploads are indicated in the release notes.

Logs:`/tmp/airsim-number-presentation-tests.log`, `/tmp/airsim-number-us-tests.log`, `/tmp/airsim-number-us-clean-tests.log`Independent Test Simulator:`DB712BA4-C0B9-4DB1-A3C0-0E7FAC5F9497`(iTamas-Number-Region, iOS 26.5). Rerun after environment recovery `CallKitNumberPresentationTests`, `DeviceCallActionRouterTests`, `OtherDeviceCallReminderTests`Then do real acceptance.

The user then authorizes the installation, has been installed and launched over the iPhone Air **0.9.8 (151)**, device query confirmation bundle `com.eric3u.airsim` / build `151`This physical device is built `BUILD SUCCEEDED`, `codesign --verify --deep --strict` By. Follow the local Apple Development signature and APNs sandbox configuration without uninstalling older apps.

All contacts, text messages and call logs are identical before and after installation. Backup and build logs are kept in restricted local directories. Do not submit or disclose preferences, logs and user data. `../releases/0.9.8.20.md`. 

## Real Machine Acceptance

1. Fault iPhone Keep original account and region, use the same Chinese SIM to check caller without area code: system call interface and iTamas record should be kept full number, not much out `+1`. 
2. Clear test separately `+86`It’s real `+1` Call to confirm that the area code is not forcibly rewritten.
3. Test saved contacts, unknown numbers, and callbacks in recent calls from iTamas and the system.
4. if still received `+1`,Compared to Android/module raw number, push payload and CallKit handle; only view natively, cover the middle number when sharing, do not upload a full private number or token.
