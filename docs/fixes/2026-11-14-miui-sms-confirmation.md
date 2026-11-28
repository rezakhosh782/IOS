# Xiaomi SMS confirmation popup survey (not completed confirmation free acceptance yet)

2026-11-14, User Confirmation VoBLE Sending is successful and received on the receiving end, each time Redmi On Confirmation“iTamasBridge Send a text”.Users request to use authorized Shizuku/Root Enable automatic sending.

## It's confirmed

- Last time I actually sent the log:Root Back `error:NullPointerException`, Shizuku Also return `error:NullPointerException`, Then use `sms_send_path=system subscription=9`, Final ordinary App The path pullback was successful.
- Therefore, the previous successful receipt did not verify the permission service sent successfully; Shizuku It is exempt from confirmation.
- Android 0.9.8.25（138）The diagnostic package has retained data overwrite installation.
- Added Read Only `sms-preflight` dumpsys / Binder transaction 10; Do it with fixed synthetic text SmsManager Prepare and segment without calling to send API.Redmi Back `ready:parts=1`.
- For Shizuku Really send out exception records manager/divide/send Stages, and up to six class names/method name; does not record exception messageThe number and the text.
- `test-privileged-sms.sh` Pass, two new pre-test tests confirm zero sending and identity recovery.
- Just read this one. Redmi The system SmsManager/ISms Implements for verifying compatibility without modifying system files, global SMS permissions, or security centers.

## Positioning and Repair (139）

- The cast confirmation popup is from MIUI Security Center the `com.miui.permcenter.ctaverify.SendSmsVerificationActivity`.
- 20:16 The diagnostic capture Shizuku `stage=send` empty pointer, stack pointing `IAppOpsService.reportRuntimeAppOpAccessMessageAndGetConfig` and `AppOpsManager` log logic. Then the old code falls back to normal App Send; the popup window still hasn't disappeared after a normal send timeout.
- System implementation use `ActivityThread.currentOpPackageName()` Belonging Access. Naked `app_process` Missing Application, An empty package name may be obtained; cannot be judged that the text message was not submitted, the user observes that it has been sent.
- New `PrivilegedSmsRuntime`: Minimize the authorized process Application context;shell Use the real provided by the system shell Context, Not running iTamas Application.onCreate, Not disabled AppOps, Nor disguise text messages App.
- Root and Shizuku Sendings distinguish between preparation failure and indeterminate sending result. Only clear pre-send failure allows fallback; sending stage exception, timeout, loss of remote result, etc. Stop cross-path retransmission, prompt first check the recipient.
- “Only Shizuku”Now won't try first. Root.Precise subscription selection, matchmaking certification and App the SEND_SMS Permission Check Retention.
- Cancelled the old timeout popup before update, did not confirm sending. Data override installation Android `0.9.8.25 (139)`.

## Validation and Pending Acceptance

- `android-standalone/test.sh` All through, containing API 29–35 SMS compatibility, permission process initialization,SIM Mapping and uncertain results prohibit fallback use cases;`git diff --check` Through.
- Redmi 9 Real machine read only pretest return `sms_preflight ready:parts=1 appops_attribution=true`.This pre-test is only prepared SmsManager And fixed synthetic text segmentation, zero SMS sending.
- User Realistic 139: The text arrived, and the reply was iPhone received; but iPhone The result is not confirmed and the message is not saved. 139 Consider the repair done.Root-only The actual delivery has not been accepted.
- `ok:<segments>` It only means sending API Returned, not equal to carrier delivery success or receiving end./Unit tests instead of real acceptance.

No texting, changing the global settings of System Security Center, or adding auto-click authorization; no commit, publish or deploy.

## Send back to refill (140）

- 139 In the Shizuku Correctly blocked cross-path resend when call result is uncertain, but permissions send did not pass sent PendingIntent, Unable to use the system to actually send back receipt correction status.
- iOS `AppModel.sendSMS` Call only after sending success `saveSentMessage`; Android error message is missing. Android Inbox sync does not contain the system sent records, so it does not automatically refill the message.
- New Binder transaction 11, Keep the old transaction 6.App Create unique, one-time, and unmodifiable receipts per paragraph PendingIntent, incoming authorized service; after the service verifies the number of segments, the same batch token Passing on SmsManager. will not be resend to detect results.
- Permission call returns successful or send-stage exception, all waiting for system sent Return receipt (at most) 45 Seconds). All segments are successful./Timeout remains unconfirmed; clear failure returns actual system errors. Repeated or off-limits receipts cannot be completed in advance.
- Use the new independent action UUID and packet-limited receiver isolation; log out and cancel token.Logs only record random short traceNumber of paragraphs, result codes, no numbers or body.
- VoBLE The original SMS request timed out for 60 seconds, can hold this receipt window; successful results multiplex existing iOS Sending a letter history. 139 Missing messages will not be automatically refilled.
- The new path is only for the current Shizuku Binder Sent;Root JSON The bridge still uses the original path and cannot claim Root The old permission service does not support new transactions, only safely fallback if the transaction is not executed.
- Automation: Will still correct call back when thrown after sending token Give to the system, single paragraph/Multiple segment only send once, segment number does not match zero send, part/Repeat/Cross-boundary receipt cannot pretend to be success, real failure./Bullet-free windows/Sending records still require manual acceptance by the user.
- 140 APK Build through and retain data overlay installation, equipment `dumpsys package` Confirmation `0.9.8.25 / versionCode=140`; Real machine read-only pre-test still passed. 23 Item Pass, SMS Compatibility Regression and `android-standalone/test.sh` Full return to pass.

## 140 Real machine acceptance

2026-11-14, User response to the error,iPhone Responses to acceptance of texting, receiving and repeating SMS “OK It's solved.'

Synchronized read-only log confirmation Beijing time 20:59:05 The same send trace: Permission call still returns `error:send_unknown:NullPointerException`, About 420 ms After receiving the segment system sent Retrieval `result=-1`（Activity.RESULT_OK）, and then parsed `ok:1 callbacks=1` And back pass Shizuku Sent successfully without going into ordinary App Back to send.

Therefore, this round of repair verified the correct convergence of sending results by real system retrieving, not the underlying vendor null pointer has disappeared. iPhone Record problem solved with user confirmation; current sample is single segment Shizuku Send, multi-paragraph and Root-only Still not a valid statement.
