# Text messages SIM Misjudged as“Removed”

## Real machine evidence

2026-11-14, Redmi 9（M2004J19C, Android API 31）Authorized READ_PHONE_STATEtheREAD_PHONE_NUMBERStheSEND_SMS; READ_PHONE_STATE AppOps For allow.

Read-only check enumerates an enabled SIM Call account, but ordinary `TelephonyManager.getSubscriptionId(handle)` Throwing SecurityException（READ_PHONE_STATE related), corresponding to subscription ID For -1By the same PhoneAccountHandle The compatible query created scope is also not obtained IDNot in depth yet MIUI system implementation, so it cannot be asserted specifically which OEM Permission rules cause exceptions.

The old SMS code will“Full account key It doesn't exist”and“The account exists but subscriptionId=-1”Merge into“Selected SMS Card Slots Removed”, Causing misdirection.

## Fix

- Modern Queries Fail After Attempting Precise PhoneAccountHandle scope query;Android 29 Keep the old API The path.
- The common query still fails when the multiplex user has authorized, currently selected Shizuku Service, Read Only Parsing Full Account key.
- Permission service re-enumeration enabled SIM Accounts that match strictly component + opaque ID + user, Query and confirm that the subscription is still in the active list. will not parse/Speculation opaque ID, No card slot order, phone number, or default card in place of the selected card.
- Added Read Only Binder transaction 9.Return not available when old service is not supported; Android 0.9.8.25（136）, Make the permissions service version follow updates.
- Assist mapping is not called when the app is not granted phone status permission. Not authorized/Not connected Shizuku Or choose only Root Switching access channels; this new auxiliary query is not yet connected RootBridgeTransport.
- Make a clear distinction between account removed and account still in but subscription information unavailable; actual sending still passes SEND_SMSSending policy and sending results.
- `dumpsys activity service ...StandaloneAgentService sim-mapping` Output count only, subscription/Card slot values, query exception categories, etc.; no account output keytheICCIDPhone number or text message.

## Validation and Installation

- DefaultCallAccountTests: Modern API Failure/Invalid time scope query, precise dual card mapping, no permissions, card slots not present/Unmapped, Authorized Assisted Parsing Remains Complete key.
- PrivilegedSIMMappingTests: call the real permission service read only method;API 29/31, Account rearrangement, invalid/Extra long key,Deactivated subscription,Removed account,Delete permissions,Binder Identity recovery, verification zero SMS sending.
- SMSCompatibilityTests: API 29–35 SMS ability recognition and SmsManager Pick the card.
- `android-standalone/test.sh` Pass; Added read-only service routine. Test log `/tmp/airsim-sms-slot-tests-final.log`the`/tmp/airsim-privileged-sim-tests.log`.
- Retained Data Override Installation Redmi Standalone 0.9.8.25（136）.Installation package SHA-256: `6ca8f2c46fce9344b0030e471bc5abed13491751d4c99e0fd24dcae8bbf9abcf`.
- Successfully parsed the same enabled account after installation subscription=9, The original common query still throws permission exception, proving that the new authorization auxiliary path restores the subscription map.slotIndex Still for -1, Not claiming the entirety of the common app SIM Metadata permissions have been restored.
- This one is not updated iOStheWorker,Independence AVF, Not submitted or posted.

## Real machine acceptance

2026-11-14, The user is iPhone Hold VoBLE Mode to manually send test SMS, confirm“sent successfully, the other party has received”This time Redmi 9 + iPhone Sending and receiving end of SMS is measured by user; assistant does not text.

Other equipment, dual entities SIM With Root-only The real machine has not been accepted.
