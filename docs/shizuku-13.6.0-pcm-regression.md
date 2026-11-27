# Shizuku 13.6.0 PCM Launch Regression on HyperOS 3

Update: 2026-10-23. Shizuku PCM Bridge for Android iTamas Standalone/AVF Bridge. This issue is from upstream of Shizuku and is not a code defect for iTamas 0.9.8.9.

## Phenomenal

- The iTamas shows Shizuku is connected, but the PCM audio bridge repeatedly switches between ”On-Run/To-Start”.
- Logs can see that the PCM child process exits just after it starts, and then retry every 5 seconds:
  ```text
  pcm=running ... pcm_event=bridge_listening pcm_initialized=false
  pcm=stopped ...
  ```
  Or upstream bridge logs:
  ```text
  event=listener_restarting
  result=retrying
  retry_delay_ms=5000
  ```
- Doesn’t show up without real calls `audio_initialized`/`client_ready`The call cannot establish a two-way PCM.
- The same HyperOS 3 device went back to normal after downgrading Shizuku.

## Known Causes

Shizuku **13.6.0** Contains a regression that forces the application context to be created, which fails on some HyperOS 3 devices, causing iTamas’s PCM UserService to crash every time it starts. The same stack is reported in the official repository;**Shizuku 13.5.4 does not include this regression**. 

The iTamas side did not bypass that upstream issue by modifying the security model, forcing restart of audio services, or masking exceptions.

## Temporary processing

1. Uninstall Shizuku 13.6.0.
2. Install the official **Shizuku 13.5.4**. 
3. Open Shizuku and click ”Start” in ”Start with Wireless Debug”. Pairs can be reserved, no need to repair.
4. Go back to iTamas and confirm that the PCM bridge is stable as “running” and make a real phone call to check the two-way audio.

Do not use Shizuku Resign Packs of unknown origin; do not put a pairing key, number, push token or audio into the issue report.

## Judgment

- Normal: PCM process is stable and alive at idle `pcm_event=bridge_listening`, `pcm_initialized=false` Is expected; shows up on call `audio_initializing` → `audio_initialized` → `client_ready`No more restarting every 5 seconds.
- Exception: PCM child process repeatedly `running → stopped`, or `listener_restarting` continued and did not `client_ready`. 
- Another standalone issue: the old AVF package is not available `avf_tap_fixed` Retry in the background on your Standalone device; please deactivate/uninstall the old AVF package and don’t confuse it with Shizuku regression.

## Version and Border

- Recurrence environment:HyperOS 3, iTamas 0.9.8.9; User Confirmation iTamas The problem is still on after the upgrade.
- Restoring the Environment:Shizuku 13.5.4.
- The record does not equal all HyperOS 3／Shizuku Versions will all fail; upgrade Shizuku Before should be checked at target device PCM.
- If a fix is released upstream, re-validate and upgrade; do not treat downgrades as permanent.
- iTamas still require a default phone role,Shizuku Mandates, objectives OEM cellular audio capabilities; these conditions do not change due to this issue.


## 2026-11-04: Redmi 9 / MIUI 13 Supplemental Empirical

Redmi 9（MT6768theAndroid 12theMIUI 13）It's also resurfaced 13.6.0 User service loading crash. This machine appears as a service binding timeout. iTamas PCM Initialization; with the above“After the service has been connected PCM Repeated withdrawal”The phenomenon should be distinguished. `LoadedApk.makeApplication(LoadedApk.java:1395)` The empty pointer,13.5.4 Can create the same service; after the user authorization downgrade and restart, actual Shizuku Binding with PCM Monitor Recovery [Redmi 9 Record](android-redmi9-pcm-adaptation.md)The Official Upstream [#1198](https://github.com/RikkaApps/Shizuku/issues/1198) The same exception should not be recorded alone“MediaT”The brand infers that all devices or all startup errors are the same.
