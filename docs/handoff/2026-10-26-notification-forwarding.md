# iTamas Handoff: Notification Forwarding, CallKit/VoWLAN and Relay Downgrade

Handover Date: 2026-10-26 (Asia/Shanghai). This article is a snapshot of the local workspace, not a release, physical device or production inspection.

## 1. Take over conclusion

The current mainline includes Notification Forwarding First Edition, Bark V2, Flybook Response Check, Call Refix and CallKit/Cloud Link fixes.

- **Branch**: `VoBLE` With the far end `main`, `iTamas-ZTE` All located in `a60962a`(Before this article was submitted.)
- **App version**: Android `0.9.8.12 (117)`, iOS/Watch/Live Activity `0.9.8 (141)`. 
- **Post status**: `v0.9.8.12` Published; TestFlight 141 was uploaded and processed, and requires re-querying Apple’s actual status when taking over.
- **Unreleased**: Notification forwarding, Bark/flybook repair, Relay APNs decoupling are still in the workspace and no new Release/TestFlight has been formed.
- **Maximum external blockage**Cloudflare Durable Objects Free Credit is Exhausted, Worker Still Records `Exceeded allowed volume of requests in Durable Objects free tier`. This blocks Relay registration, media, heartbeat and partial commands; APNs path is downgraded but not guaranteed full availability of cloud calls.

## 2. Work area and branch

| Project | Snapshot |
| --- | --- |
| VoBLE worktree | `/Users/kyle/.codex/worktrees/voble/iTamas` |
| main worktree | `/Users/kyle/codex project/iTamas` |
| Distant | `origin/VoBLE`, `origin/main`, `origin/iTamas-ZTE` |
| the Common HEAD | `a60962a`(`Key mergers  flag`) |
| main Untracked file | `dist/`, `docs/assets/`, `video/`,Deployment guide docx, etc.; do not clean |
| main stash | `stash@{0}: On main: pre-main-sync 2026-10-26` |
| Local Main | Fast forward to `a60962a`, untracked file retention |

`iTamas ZTE` Since Git does not allow spaces, the actual branch is named `iTamas-ZTE`. 

Take over to run first:

```sh
cd /Users/kyle/.codex/worktrees/voble/iTamas
git status -sb
git branch -vv
git rev-list --left-right --count origin/main...origin/VoBLE
git stash list
```

## 3. Notification forwarding (main new feature in this round)

### Configure the entry

iPhone: 

```
Settings → Notification of forwarding
```

Support channels:

- Bark
- Discord
- Slack
- Corporate WeChat
- Fly Book Custom Robot
- Telegram Bot
the QQ Official Bot
- Universal Webhook

Each target is configured independently:

- SMS / Caller / No incoming switch
- Whether it contains body, number
- Normal template
- Unreceived Call Standalone Template
- Signature / Token / Chat ID / Device Key

### Down Hair Way

Forwarding configuration only comes with**Crypto Pair Registration Pack**Next Post:

```
iPhone NotificationForwardingConfig
→ AgentPushRegistration.notification_forwarding
→ Encryption  pairing registration
→ Android ForwardingConfigStore
```

Relay divests before registration `notification_forwarding`Webhook URL/token does not upload Relay/APNs.

### Android Send

`NotificationForwarder` Direct HTTPS POST:

- Not through the relay
- Not going through APNs
- iPhone is crossed out/shut down without impact
- Failure not blocking SMS/calls
- `delivery_id` Go heavy; caller use `call_id + state + direction`
- Single threaded background queue

## 4. Repair of this round

### SMS Forwarding

Old Android SMS event did not `event` field, Forwarder only judges `incoming_sms`All channel messages are not forwarded.

Fix:

- `WireJson.smsEvent` Increases `event=incoming_sms`
- Forwarder compatible with older events:`delivery_id` And none `call_id` Also seen as SMS

### Call Forwarding

Old go rekey degenerates to fixed `":incoming"`The second call was all skipped.

Fix:

```
call_id + state + direction
```

### Missed Call

Android Event Added `missed`: 

- According to `getConnectTimeMillis()` Judge whether it is truly connected
- Unreceivable incoming calls use independently `missedTemplate`
- No longer misjudged as missed after being answered

### Bark V2

- Use `POST /push`
- `device_key`, `title`, `body`, `group`, `level=active`, `isArchive=1`
- Support `https://api.day.app/<key>` Or `.../push` + Device Key
- Title distinction between SMS/Caller/Unreceived Caller

### Flybook

- Parsing the HTTP 200 response body `code/StatusCode`
- Support for signature Secret:`timestamp + "\n" + secret` the HMAC - SHA256
- Current actual blocking is flybook return `Bot Not Enabled`The robot is not enabled, not code.

### Other channels

Supplemental Business Response Checklist:

- Corporate WeChat `errcode`
- Slack / Telegram `ok`
- QQ `code`

## 5. CallKit / VoWLAN / Cloud Link

- Explicit cloud mode only relays, no longer back VoWLAN.
- In-App Access Use `IPhoneCloudCallSession.call`No more local mistakes.
- Cloud answer HTTP early submit first, without waiting for media WebSocket.
- Early answer The same command ID as Confirm multiplexing.
- Banned after CallKit activation `AVAudioSession.setActive(false)`; stop ringing use `deactivateSession:false`. 
- Android owner-claim push no longer mis-ends voice calls to the cloud.
- VoWLAN is now also enabled with CallKit(`usesCallKit=true`). 
- Repair Cloud Media `CheckedContinuation` Repeat the resume flashback.
- Android Cloud Media Reconnect Index retreat (2/4/8/15 seconds) to avoid full DO.
- Cloud hang-up no longer goes local VoWLAN.
- Cloud self-test is 6 steps and replicable; health check 3 retry.

## 6. Relay / APNs Status quo

It is confirmed that it is not the normal Cloudflare Worker limit, but rather:

```text
Exceeded allowed volume of requests in Durable Objects free tier
```

Downgrades that have been deployed:

- Device Log DO Failed Fallback KV
- Register write DO Fail to write at least KV
- Call/SMS lifecycle, de-heavy, live activity do your best
- VoIP / Watch VoIP / Normal alert sent separately, VoIP fails not to swallow alert

Recently deployed version:`c7a8448c-097a-44c3-9e27-b67925d99b67`. 

Attention is still required:

- During the DO line run out, the media/call record may not be written, CallKit can ring, but the answer media may fail.
- Normal alerts can be displayed, but CallKit cannot be pulled by a normal alert.
- iOS does not restart apps due to VoIP Push after users cross off the app from multitasking; this is a system limitation.
- APNs themselves also have sandbox/production, token, Apple side limits, not equal to Relay normal.

## 7. Verify and Unverified

It has been implemented:

- iOS `build-for-testing` Success
- Android `test.sh` Passing in full
- Android Standalone build success
- Relay `npm test`:62 Item Passed
- Relay `npm run check` By
- Multiple real-time overlay installation iPhone/Android

Unfinished:

- All forwarding channels end-to-end acceptance
- Real delivery after flying book Bot enabled
- Normal call alert full acceptance after user scratches out App
- Full cloud call acceptance after DO credits are restored
- New Release/TestFlight Released

## 8. Key document

- [iTamasSetupView.swift](../../iOS/iTamas/iTamasSetupView.swift):Notify forwarding configuration model and UI (this round is appended at the end of the file)
- [VoIPPushController.swift](../../iOS/iTamas/VoIPPushController.swift):Registration Pack, Self Test, Relay Health Retry
- [SamsungPairingClient.swift](../../iOS/iTamas/SamsungPairingClient.swift):pair configuration pass
- [ForwardingConfigStore.java](../../android/phone-control-app/src/com/itamas/ForwardingConfigStore.java)
- [NotificationForwarder.java](../../android/phone-control-app/src/com/itamas/NotificationForwarder.java)
- [WireJson.java](../../android/phone-control-app/src/com/itamas/WireJson.java)
- [iTamasInCallService.java](../../android/phone-control-app/src/com/itamas/iTamasInCallService.java)
- [StandaloneAgentGateway.java](../../android/phone-control-app/src/com/itamas/StandaloneAgentGateway.java)
- [push-relay-worker/src/index.mjs](../../push-relay-worker/src/index.mjs)
- [status-store.mjs](../../push-relay-worker/src/status-store.mjs)
- [cloud-pcm-resilience.md](../cloud-pcm-resilience.md)

## 9. The Next Step

1. Deal with it first  Cloudflare Durable Objects Limit: Waiting to reset or upgrade  Workers Paid; Do not relink repeatedly when exhausted.
2. flybook side enable/rebuild custom bot, confirm no return `Bot Not Enabled`. 
3. Test Bark/FlyBook/Discord/Slack/Corporate WeChat/Telegram/QQQ/Universal Webhook with new SMS and new callers respectively.
4. Test ”Home/Lock Screen Background” and ”Multitasking Off” two states, record the difference between CallKit and ordinary alert.
5. DO Verify cloud registration, heartbeat, answer, hang up, media after DO restore.
6. Rebuild and upload when you need to post  TestFlight; Current Workspace Fixes Not Entering New  Release. 
