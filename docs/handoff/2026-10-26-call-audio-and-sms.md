# iTamas Handoff: Call Audio, SMS Copy/Card Slot with VoWLAN 401

Handover Date: 2026-10-26 night (Asia/Shanghai). This article is a snapshot of the workspace, not a release or real check.

## 1. Take over conclusion

VoBLE Current  HEAD 8731b75, than the far end  main(cc2ade3)Do  11 A submission.iTamas-ZTE Still parked in  a60962a. 

This round was completed:

- All-manufacturer call mute policy changed to minimum non-zero volume
- Redmi/MediaTek VOICE_DOWNLINK Full Zero Diagnostics and Repair
- Dial number copy/paste
- SMS body copy, CAPTCHA copy, automatic copy of CAPTCHA
- SMS SIM card slot annotation
- KernelSU root bridge Looper crash fix
- VoWLAN Long Poll 401 Idempotent GET Resign Retry

Not verified: The new VoWLAN 401 retry actually eliminates long polling failures; the physical device is not currently connected.

## 2. Branch and Release Status

| Project | Status |
| --- | --- |
| VoBLE worktree | /Users/kyle/.codex/worktrees/voble/iTamas |
| VoBLE HEAD | 8731b75 |
| origin/main | cc2ade3 (11 commits behind VoBLE) |
| iTamas-ZTE | a60962a (unsynchronized this round) |
| main worktree | /Users/kyle/codex project/iTamas with stash and untracked files |
| Apps | Android 0.9.8.12 (117), iOS 0.9.8 (141) |
| Release | v0.9.8.12 Released; Subsequent fixes for this round did not enter New Release/TestFlight |

This round of code submissions:

    e93e8c6 feat: add visible SMS copy menu
    a0c4fde fix: prepare looper before KernelSU root bridge context
    84d9115 feat: auto-copy new SMS verification codes for keyboard paste
    717c3b0 feat: label received SMS with SIM slot
    cfca4d3 feat: copy SMS content and dial numbers
    51ebdd4 fix: use capture-safe minimum volume for every vendor
    bdb343f fix: keep Xiaomi VOICE_DOWNLINK capture unmuted at minimum volume
    5c75013 fix: retry idempotent VoWLAN GETs once after stale-signature 401
    8731b75 fix: discard cached LAN route after Wi-Fi/DHCP changes

## 3. call audio and red rice problem

LocalOutputMuteController has removed the vendor branch and uses MINIMUM_NONZERO_VOLUME uniformly:

- does not set muted=true
- Do not use volume=0
- Keep the VOICE_DOWNLINK acquisition stream unmuteed

The reason is that some HAL VOICE_DOWNLINK acquisition is coupled to the call stream mute/zero volume, and true silence will press the downlink PCM forwarded to iPhone to full zero.

Evidence: Red Rice  Note 13 5G / The Sky  6080 In the log  muted=true volume=0 When  downlink_peak=0; Volume Add to  10 Immediately after recovery  12800→24204. 

Real machine acceptance is still required. Redmi target machine is not connected to the current ADB (currently only see U30Air). After installing APK, confirm:

    output_policy=minimum_nonzero_volume
    minimum_volume=1
    pcm_down_peak > 0
    pcm_capture=observed

## 4. SMS Copy, Verification Code and Card Slot

Dialing page no longer shows the copy/paste button line below the number, keep the long press number menu: copy number, paste number. Paste will clean up spaces/ parentheses/crosslines and only +*#0-9. 

Text message session top-right menu: copy the latest text message, copy the entire session. Long press a single text message to copy the text message content; body support selected copy.

CAPTCHA: The identified captcha is displayed at the top of the session and can be copied; Settings → SMS → Automatically copy captcha to clipboard (on by default). Only process new messages received within 5 minutes, press delivery_id to resize.

Note: This is a clipboard scheme, not a keyboard extension; whether iOS displays pasting suggestions above the keyboard is up to the system.

SIM card slot:

- Added sim_slot to Android SMS event
- IncomingSMSReceiver read from intent subscription extra
- SMSInboxScanner reads from inbox sub_id
- iPhone SMSMessage.simSlot appears as SIM 1 / SIM 2

Old SMS does not show up when they do not have that field.

## 5. KernelSU root bridge

Crash:

    RuntimeException: Can't create handler inside thread Thread[main]
    that has not called Looper.prepare()
    at ActivityThread.systemMain

Fix: RootBridgeMain.main was executed before ActivityThread.systemMain():

    if (Looper.myLooper() == null) Looper.prepareMainLooper();

The socket service loop is reserved, does not call Looper.loop(). Commit a0c4fde. Root machine has not been tested yet.

## 6. VoWLAN 401 / Long Poll

Log features:

    GET /api/health                          HTTP 200
    GET /api/events?after=1 HTTP 401 (about 20 seconds later)
    GET /api/calls/events?after=0 HTTP 401 (about 30 seconds later)
    GET /api/calls/events?after=184467...    HTTP 200

Android side appears at the same time:

    vowlan_control_forwarded GET /api/events
    vowlan_control_failed path=unknown
    SocketTimeoutException: Read timed out

Judging: more like long polling connections queueing/cancelling causing signature time window to expire and semi-connection read timeout, not permanent key mismatch. health check by stating secret itself works.

Fixed: After Idempotent GET receives 401, re-sign with new nonce/timestamp and try again; POST is not replayed. Commit 5c75013.

Not verified. Current device is not available; new trace is required to confirm:

    First time 401
    The second time 200

If you are still 401, grab the Android VoWLAN_control_rejected and iOS request timestamps, check the 30-second clock window, nonce multiplexing, multiple pairing records.

### DHCP/Wi-Fi Reconnecting Old IP

The log appeared NETWORK_CHANGED at 09:53, but then reused the old LAN host until the foreground rebuilds the browser again. Fixed: Cache endpoint and manual LAN route for local LAN are discarded when network path changes, waiting for new Bonjour/health check; Tailscale/non-local subnet routes are retained, no switching during calls.

Submit 8731b75. New DISCOVERED/VERIFIED appears after DHCP is changed to IP, instead of continuing to probe the old host.

## 7. Notification Forwarding (Continuation of previous handover)

Implemented iPhone Configuration → Paired Down Hair → Android Direct Webhook:

- Bark / Discord / Slack / Enterprise WeChat / Feishu / Telegram / QQ Official Bot / Universal Webhook
- Custom SMS/Incoming/Unreceived Call Template
- Independent send queues without relay/APNs
- Webhook URL/token does not upload Relay
- Flybook signing and response code check
- Bark V2 /push + device_key
- Call to reuse call_id + state + direction
- SMS event compatible with old no event field

Known to block:

- Bot Not Enabled is required to enable/rebuild bots in the group.
Cloudflare Durable Objects free credits ran out; APNs fallback deployed, but cloud media may still fail
- Forward configuration storage Android Private SharedPreferences, not yet with independent Keystore encryption

## 8. Verification status

Passed: Android test.sh full volume, Standalone build, iOS build-for-testing, Notification Forwarding /SMS/Bark/flybook/root/401 compilation.

Unfinished: Redmi Note 13 physical device audio review, KernelSU root bridge physical device review, latest 401 retry real long poll verification, end-to-end acceptance of all forwarding channels, new Release/TestFlight.

## 9. Key documents

- iOS/iTamas/PhoneViews.swift:Dial, SMS Copy, Verification Code, SIM card slot display
- iOS/iTamas/APIModels.swift: SMSMessage.simSlot
- iOS/iTamas/AppModel.swift: Automatic copy captcha trigger
- iOS/iTamas/iTamasSetupView.swift: Automatic Copy Settings
- iOS/iTamas/iTamasAPI.swift:VoWLAN 401 Retry
- android/phone-control-app/src/com/itamas/LocalOutputMuteController.java
- android/phone-control-app/src/com/itamas/IncomingSMSReceiver.java
- android/phone-control-app/src/com/itamas/SMSInboxScanner.java
- android/phone-control-app/src/com/itamas/WireJson.java
- android/phone-control-app/src/com/itamas/RootBridgeMain.java

## 10. The Next Step

1. Connect to Redmi, install the latest APK, and review VOICE_DOWNLINK downlink peak.
2. Connect  KernelSU Equipment, confirm  root bridge No more due  Looper Collapse.
3. With the current  iPhone Run once. VoWLAN Long poll to confirm  401 After the retry was successful.
4. Dealing with flybooks  Bot Not Enabled. 
5. Changes  Wi-Fi/DHCP After confirming the old  LAN host It is no longer reused.
6. Rebuild when it needs to be released  Release/TestFlight; Current  main Still behind. VoBLE 11 A submission.
