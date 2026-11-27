# TestFlight 162 Launch Crash:Date Comparison of Runtime Compatible Handling

Date of survey:2026-11-04Source: Provided by the User `TestFlight – iTamas 0.9.8 (162).crash`.

## Confirmed evidence

- iTamas 0.9.8（162）, TestFlight, iPhone18,4, iOS 27.2 Beta `24B5089g`.
- Launch 08:41:54.3049, Termination 08:41:54.5876, About 0.283 Seconds.
- The report contains `EXC_BAD_ACCESS (SIGKILL)`the`CODESIGNING 2 Invalid Page`the`pc=0`the`x16=0` and execution permissions missing page information.
- Stack for `Date.>=` → `VoWLANRecoveryGate.shouldAttempt` → `recoverIfNeeded` → Agent Poll. Reconnect check is called in the main thread controller.
- Find the original Release Filing and App Store Export packages; both main programs UUID All of them `67289F94-8240-3D34-9014-221939926055`, Consistent with crash logs. archive,App Store Export package depth signature verification is all passed.
- Will collapse LR `0x100394908` Minus loading offset `0x44000`, Get `0x100350908`The previous instruction `0x100350904` Call stub `0x1003f3c80`.
- The stub Corresponding to weak link symbols `_$s10Foundation4DateV2geoiySbAC_ACtFZ`（`Date.>=`）; stub From the GOT Take value to x16, And then `br x16`Log in x16 and pc All are zero, matching the empty function address jump.
- Existence before call iOS 27.2 Version Judgement. Current SDK the Foundation Swift Interface Pair `Date.>=` and `Date.<=` Annotation `@backDeployed(before: ... iOS 27.2 ...)`; Its compatible implementation is exactly comparing the sides `timeIntervalSinceReferenceDate`.

## Judgment and Boundaries

The point of direct failure is right `Date.>=` The most powerful explanation is the new SDK Early days with faulty equipment 27.2 Beta Runtime inconsistent: Versions judge select system implementation, but this weak link entry failed to parse.

Initially looking only `CODESIGNING` will point to code page check; combined with matching UUID The disassembly and registers can no longer be attributed to damage to developer certificates or package signatures.`CODESIGNING` No system library or field of faulty equipment was obtained `dlsym` As a result, therefore“The Beta Missing export symbol”It is still a high-confidence inference, cannot be regarded as Apple Confirmed issues.

163 the Debug The program also refers to these two weak symbols, still compatible risk; previous installation and successful launch does not mean that the problem can be solved on the faulty device.Tab The new widget list is not here. 162 in the crash stack.

## Fix

will be specific in the production code `Date` Type of `>=`／`<=` Change to sides `timeIntervalSinceReferenceDate` Value comparison is equal to SDK Compatible implementations, retaining equal boundaries and original expiration and retry rules. VoWLAN recovery, offline confirmation, metadata refresh, call history de-heavy,Push Registration/expiration check, Bluetooth anti replay and shard recovery,Watch Sync.

Not modifying the counter,DispatchTime Or Unix Second integer comparison; no easing of the authentication window, no bypassing signature, no increase in autodialing.

New `iOS/scripts/check-date-runtime-imports.py <app-or-Mach-O>`: Scan Appto expand,Watch and embedded dynamic library, reject the above two unparsed import; execute after subsequent installation/release package signature.

## Verify the results

- Checker correctly rejects original App Store 162: Lord of lords App and Watch Include the above import.
- restore gated production source code in native assert runner by first restore,10 seconds boundary, early retry rejection, unpaired exclusion, online exclusion,reset Check; accordingly XCTest Added boundary assertion. not running full iOS XCTest Hosts.
- Local signature after fix Debug 0.9.8（164）Build through, main App Deep signature check pass;9 a Mach-O No more import these two. Date Functions.
- Build 164 Overwrite version number with native installation configuration, the repository default is still 162Not installed 164No push, no upload TestFlight.
- The faulty device is currently unavailable and is not yet in `24B5089g` Verify cold start, re-entry ApptheVoWLAN Recovery and push path. Can't claim the real machine is gone.

## Acceptance

Retain data coverage installation repair package in the original fault equipment, check cold start, exit reopen,VoWLAN Offline recovery and background back to front desk; verify incoming calls/push and Watch.TestFlight Distribution still needs new Release Archiving, binary import with signature check, upload processing, and actual startup validation on faulty systems.
