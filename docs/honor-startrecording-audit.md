# HONOR Android 16 Call Capture Initiation Compatibility (PR #35）

## Faults with evidence provided by contributors

PR #35 The contributors are in HONOR AMG-AN00 / Android 16（SDK 36）On the report:
Signaling available but privileged `app_process` PCM The bridge in `AudioRecord.startRecording()` Inside throw NPE, 
No audio on the up and down lines.Contributor disassembled ROM Call at the method entry
`Objects.requireNonNull(ActivityThread.currentApplication())`, And yes CAMCORDER(5) Skip this audit.
This belongs to the ROM details of implementation, not from all NPE Inferring the same cause.

Contributors report the original patch in v0.9.8.23 and v0.9.8.24 Recovery of two-way audio on baseline, approximately 39 The million bytes,
The up and down peak is non-zero. Its historical experiments use separate test package names; no Honor special edition or generic package names are added in this project.
These are real machine reports and do not mean that the maintainer has accepted the following narrowed patches on Glory.

## Incorporation Strategy

Original patch unconditionally reflected and modified `mRecordSource`, Ordinary Android may also have the field,
Therefore therefore therefore therefore“Fallback when field does not exist”Not enough to keep other brands unaffected.

1. All devices are called once normally `startRecording()`; Normal success is completely out of touch fields.
2. Only HONOR / SDK 36, And NPE The first two frames of the stack are exact for `Objects.requireNonNull` →
   `android.media.AudioRecord.startRecording`, and not yet in recording One compatible retry is allowed when state.
3. Construct still uses real call acquisition sources; only during retry will Java Field Temporarily set as 5, `finally` Recovery.
4. Keep first exception when field is not accessible, do not continue to start;SecurityExceptionAnd others NPEand other brands/SDK No retrying.
5. Recovery failure cannot be reported READY, Hand over to existing endpoint lease Termination and release acquisition; retry exception is reserved for the primary exception.
6. Really get in recording Post atomically record each process once `capture_audit_bypass`.

Calls only at two places: early media downlink capture and full call capture. native Constructing parameters, upside, authentication,
Call status and timing, no new permissions. Reflect private fields exist ROM Differential risk, not verified system maintains original failure behavior.
Logs `error_stack` At most 8 Frames, only classes, methods, and line numbers, do not contain abnormal body or source file paths.

## Auto-verify

```sh
sh android/phone-audio-bridge/build.sh
sh android/phone-control-app/test.sh
```

Add a host JVM Android Boundary pile test covers normal path, match exception one retry, restore true source,
Other vendors/SDKNo hit, no audit NPE,not bypass permission failure,retry failure recovery,reflection not available,
Diagnosis Stack Truncation and Privacy. early/full session Start cleanup tests continue to perform.
2026-11-10 Verification: Audio Bridge Test and DEX Build through, add new 16 Item Check Passed,Android App The full set returns through,`git diff --check` Through.
These tests do not simulate HAL, Nor can it prove actual call sound quality.

## Standby Acceptance

- HONOR AMG-AN00 / SDK 36: Whether or not hit narrowing conditions after common startup failure, whether only one compatible success is recorded.
- Call two-way sound, remote hang-up, redial, early media only take downside and not timed in advance.
- Samsung/Redmi: Normal paths do not produce compatible events, and audio and acquisition volume do not return.
- New ROM If stack form is different, you need to collect exception stacks without private text.

This time only change Android PCM bridge with diagnosis that does not involve WorkertheiOStheGo Agent APItheU30Air Firmware.
No need to sync modifications for this U30Air Protocol. No automatic installation, call, deployment or release of new versions.
