# DSDS, call card slots and paired clocks (Work Zone Candidate, 2026-10-20)

This document records unpublished workspace changes; does not represent published APK/IPA, TestFlight, or Production Relay.

## Agreement and Behavior

- Pairing GET /pair/v1/info Added server_time (ms). iOS manual pairing converts it to clock offset with VoWLANCredential persistence; VoWLANRequestSigner’s default timestamp uses the offset. The old Android doesn’t return the field, offset is 0, and remains compatible.
- sim_slots Added optional fields: slot_index, sub_id, carrier_name, is_embedded, is_default_voice, is_default_sms. The SIM menu for iOS displays these metadata.
- SMS: iPhone uses the current agent selected SIM card slot, /api/sms/send carries sim_account; Android SMSCommandExecutor parses the corresponding subscription sent after sending. When not selected, the system default SMS SIM is still left.
- Calls: Android call event/status Added slot_index/slot_id, parsed by Call.Details.getAccountHandle(); iOS CallRecord displays the actual card slot (VoWLAN path) in the call interface.
- Subscription changes: Android SIMSlotObserver listens on SubscriptionManager; VoWLAN /api/events returns sim_revision/sim_slots, iOS refreshes the SIM menu with event override. BLE-only mode is still updated at the next device_info/foreground refresh, no unauthenticated push channels are added.
- StandaloneLongPoll defaults after=0, the new client will not report a cursor error for the first time poll. The port is still notified with the actual localPort() of Bonjour/direct route; no v2 cluster is introduced.

## Validation

- iOS 292 items XCTest, 0 failed.
- Android phone-control-app/test.sh passed in full; Standalone debug APK built successfully.
- No voice/SMS real-time double check; dual SIM devices, Huawei BLA-L29 PCM, BLE-only real-time refresh still need to be tested. Redmi/official 0.9.8.2 of the current test machine does not include Android changes, need a new build.

## KernelSU root SMS(0.9.8.4 / 98)

- Send order: KernelSU root → Shizuku shell → Normal App SmsManager.
- Root: RootSmsSender uses su -c to start RootSmsMain in app APK; SMS JSON is placed in App private cache file, passed to helper via path, body does not enter shell command line; helper uses UID 0 to tune SmsManager, return ok:<segments>. 
- Do not set iTamas as the default SMS app; do not change the default SIM. KernelSU will play root authorization once for the first call and then send it via root channel.
- Fall back Shizuku/old path on failure; not verified in KernelSU Xiaomi, MIUI needs to return the pop-up window/log if it still blocks package.
- Global root channel (0.9.8.5 / 99): ShizukuBridgeManager priority Root; RootBridgeTransport starts RootBridgeMain via su, multiplexes PCM, mute, audio snapshot, dial role and SMS from ShizukuBridgeUserService; TCP loopback + one-time token; fails back to Shizuku.
- A KernelSU authorization is requested when Root starts; it has not yet been verified on root.
- Added permission channel menu for Shizuku / Root Permissions and PCM Bridge to the settings page: Automatic (Root First), Shizuku only, Root only; Root authorization/retry and refresh state. Select persistence, toggle rebuilds PCM bridge.

## Private network segment and preferred port (0.9.8.7 / 101)

- Android Settings page ”Private Network and Port”: CIDR can be appended (e.g. 30.0.0.0/8); immediately after saving, act on VoWLAN control/PCM pair policy, Bonjour with manual address, pair release.
- You can set the VoWLAN control port (default 7592), PCM port (default 7593), and pairing port (0=Auto). Automatically switch to idle port when the port is occupied or restricted, Bonjour and match page announce actual port; re-establish gateway after saving, without interruption in call, next round of life cycle will take effect.
- The iOS settings page Private Network can also append CIDR, save and rediscover; manual pairing prompts and placeholders have been updated.
- Security perimeter: public address is not considered private in any configuration; 127/8 is still only used for original loopback semantics, manual pairing continues to reject; HMAC, nonce, timestamp check unchanged.

## VoBLE Native Silent and Downstream Acquisition (0.9.8.8 / 102)

- Phenomenon: When VoBLE calls, the iPhone can not hear each other, it must be restored after Android manually cranks up the volume, and Android also starts to put out.
- Root Cause: From 0.9.7.2 Samsung uses ”lowest volume (usually 0)” to mute the native output; this model’s `VOICE_DOWNLINK` Capture is coupled to output volume, and index 0 also mutes downlink acquisition forwarded to iPhone.
- Fix: Samsung switched to lowest**Non-zero**The volume (`MINIMUM_NONZERO_VOLUME`),keep acquisition path open; call end restores original volume/mute bit. VoBLE/VoWLAN both take acquisition security policy, and transmission labels are reserved for diagnosis.
- Note: The local microphone may still have a slight sound in the lowest non-zero level; if the test is still clearly out, the next step is to mute the mix of ”Keep Collect Volume + Output Index 0 by Device Only”.
- Validation: Android full test pass (including new VoBLE regression use case); not yet tested on Samsung physical device.

## Spirit Island Action and Cloud Hangup (0.9.8 / 109)

- The ECM button was originally written dead USB ECM address http://192.168.225.1:7575, Cloud/VoWLAN The call click hang-up necessarily fails and throws an error, and the activity does not end.
- Fix: LiveActivityIntent calls the unified action within the app (cloud/VoBLE/VoWLAN both multiplex answer/reject/hangup) and fails to return old USB HTTP; AppModel registers the bridge when the process starts.
- Cloud remote hang-up: When the cloud life cycle enters the final state, extra force refresh the island to standby, avoid applyCallLifecycle after being rejected by random events, and clean up currentCallTransport, prevent residual .bluetooth from getting the next cloud call wrongly answered by VoBLE.
- VPN Copywriting: Only 100.64/10 (Tailscale/CGNAT) shows ”VPN Direct”, normal 10/172.16/192.168 private network shows ”Same LAN”, even if the system is routed.
- Known: Old regression use case for this component testLateNativeIncomingReportFailureCannotResetReplacementUUID also failed on baseline HEAD, unrelated to this one.

## Lingang Island Call Ends with Lock Screen Layout (0.9.8 / 111)

- The VoBLE/VoWLAN button originally opened the app with Link(iTamas://...) and then entered the VoBLE-specific processing; to the cloud/ended call prompts ”This Bluetooth call has ended or been replaced by another phone” and the activity does not end.
Fix: All transfers use AppIntent (LiveActivityIntent is executed in the App process, answer/reject/hangup of the AppModel); the old URL entry also takes the same path.
- Remote hang-up: The final state forces the Live Activity to a force update even if it is rejected by applyCallLifecycle, and the timer stops immediately;**No end event**,Otherwise, the backend resident will disappear.
- Lock screen layout: Call stage no longer superimpose Agent summary lines, tighten horizontal/vertical spacing, call timing and number support scaling and limit single rows, avoid exceeding the system Live Activity boundaries.

## Espresso Island retains Agent status only (0.9.8 / 113)

- The user decides: CallKit is managed all calls, and the island no longer carries any call status.
LiveActivityStateBuilder no longer produces incoming/active/held, only standby/cloudStandby/offline (Agent name, number, VoWLAN/VoBLE/Cloud online status and signal remain).
- Call activity created in older versions is normalized to standby when rendered; hang-up/distant hang-up only refreshes standby, does not end the activity, Agent status is still displayed in background.
- CallKit takes care of the call timing, answer/deny/hang-up buttons on the island and lock screen have been removed; CallKit takes care of the answer, hang-up and call interface.
