# Pure Local Mode Implementation and Validation Records

Date: 2026-10-29. Corresponding design:`superpowers/specs/2026-10-29-pure-local-mode-design.md`;The plan:`superpowers/plans/2026-10-29-pure-local-mode.md`. 

## Current Status: In Development, Not Release Acceptance

The realization is located in `codex/device-test-20261029` Isolation Work Trees, based on `6c01709` No changes submitted. Original work tree, tunnel recovery and contact/recent page fix remain unchanged. No push, deployment, installation or release.

Already have a strategy/signature contract base across Swift, Java, Go. Android adds:

- Independently synchronize persistent transactions to save first cloud configuration snapshots; conservatively disable when records are corrupted and mismatched.
- Serial entry/exit coordinator, emptying unfinished, necessary AVF not confirmed, write or restore failure cannot give effective confirmation.
- Relay HTTP/WebSocket export registration, cancellation, emptying and intergenerational isolation; disconnection itself is blocked without blocking the drain.
- Apply Start Read-First Policy; Old Register and Cloud Switch cannot override Disable status.
Feedback and notification of webhook request blocking and queueing failures; no changes to GitHub update preferences.
- SMS retains local inbox, clears cloud upload obligations; call events, old cloud commands and media retry are disabled by generation.

Notification webhooks are also paused, including custom destinations such as Feishu, Bark, etc. They do not necessarily belong to the iTamas Relay, but arbitrary webhooks or redirects cannot be allowed to bypass this mode; the final interface must state this effect.

## Validation that has been performed

`sh android/phone-control-app/test-pure-local.sh`:Real policy, signature, persistence, coordinator, exit and event queue testing. Overwrite disk failure, reboot, repeat entry reserved snapshot, AVF pending confirmation, exit recovery failure, Android native exit priority, older generation denial, emptying timeout.

`sh android/phone-control-app/test-pure-local-integration.sh`: Performed after full Android build and JVM base test. Use real client and count transfer, confirm that disabled Relay HTTP, feedback, notification webhook send number is zero; check local SMS retention and cloud backlog drop. Transfer stand-in does not connect to actual server.

`./android-standalone/test.sh`: Built with full regression and debug APK, including new pure local test, original call attribution, SMS, VoBLE, and WebSocket lifecycle tests. Older tests still reflect warnings on newer JDKs that modify the final field, not a test failure.

## Not yet done and can’t claim zero Relay full link acceptance.

### 2026-10-30 Offline Checkpoint

This round uses only local code and cache dependencies, no push, deploy, publish or install physical devices.

- AVF’s HTTP/WebSocket has been added to a controlled export; unfinished requests are not considered emptying.
- Added regression to actually reproduce old SMS retry sent again after exit (count from expected 1 to 2), canceled retry after fix, old cloud command and result upload rejected by operation generation; new generation still retains normal evasive.
- Registration tasks are registered before creating background tasks, retry wait can be cancelled; not only read Boolean switch once before sending.
- Added AVF standalone policy log and startup reads. Policy corruption, read failure, and disable Relay when pure local on or exit is not complete, no fallback to older loose policies; pre-recovery configuration snapshots are saved in logs with permission 0600.
Java protocol codec and state HMAC tests passed, including nonce mismatches and state tamper rejections.

This round verifies:

```sh
# module/module-agent Inside, prohibited  Go Download the module/Tool chain
GOPROXY=off GOSUMDB=off GOTOOLCHAIN=local go test -race ./...

# Check all dependencies cached first, run again; no downloads missing dependencies
sh android/phone-control-app/test-pure-local.sh
AIRSIM_ANDROID_BUILD_VARIANT=debug ./android-standalone/test.sh
git diff --check
```

All through.Go Log `/tmp/airsim-offline-go-final.log`The Android Log `/tmp/airsim-offline-android-tests.log`. Android still has existing final field reflection test warnings. No iOS tests were reruns and no real AVF negotiations or device network traffic was verified.

**AVF policy files are currently only stored and boot protected, and the authentication interface has not yet called it to complete entry/exit transactions, so full native mode cannot be enabled from the app.** The following list remains unfinished.

1. Android coordinator’s actual environment wiring, Android native exit page.
2. WLAN/BLE authentication policy interface and full ACK proof; AVF persistence policy, real exit closure and confirmation.
3. iOS full relay export constraint, late PushKit processing, two-terminal transaction coordination, first pair integration.
4. Set the top sliding entrance, VoiceOver, active call ban switching and exit confirmation.
5. The full functionality of  iOS/Go Regression, final independent review and physical device request records.

Existing `VoWLAN+VoBLE` The mode is not equal to the all-app pure local policy above. AVF confirmation in Android Coordinator unit test comes from controlled test dependencies, which does not mean that real AVF is adapted. Samsung/iPhone LAN, Hotspot, Tailscale, Lock Screen, DHCP or Call SMS are not tested.
