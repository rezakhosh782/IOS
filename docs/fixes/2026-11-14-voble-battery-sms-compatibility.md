# VoBLE Electric display with old Android Text message ability miscalculation

## Real Evidence and Cause

User Confirmation: Desktop widget and App I don't see any Android power.Redmi 9 Text Message Sending Tips“System SMS sending is not supported”.
Connecting the device for M2004J19C, API 31（Android 12）.Read-only query gets power about 60%, System Statement
android.hardware.telephony / gsm / cdma / ims, No. android.hardware.telephony.messaging.
The latter from API 33 Just added, original SMSCommandExecutor without the system version mandating it, resulting in a selection of
SIMand call SmsManager or misrejected before the privilege is sent Redmi/MediaTek or VoBLE.

Electricity has been AndroidBatteryStatus → Certified VoBLE device_info → AndroidAgentMetadata →
AppModel the data channel. But App Set Home Page/Device details are not drawn charge; medium and small size Widget
There is no power view. Large size already has power. User feedback is mainly about the lack of display entrance./Parsing/
Widget The desensitization log published to verify that the actual data arrived, avoiding equating the field presence with a real machine success.

## Modifications

- SMS: API 33+ Check FEATURE_TELEPHONY_MESSAGING; API 32 and the following check
  FEATURE_TELEPHONYContinue to execute SEND_SMS Permissions,SIMSystem service, return and operation to logic.
  Does not automatically resend failed SMS; does not have to do with the vendor.“Samsung”Qualified.
- Set home device card and device details increase percentage with charging status; share original Widget by device identity,
  Certification BLE State and sample limitation filter rules. Pure local mode is not used Relay Samples.
- Small/Medium size Widget Increase compact power, large size retain original display; no data/More than five minutes without power.
- Desensitization Diagnosis:Android voble_battery_sample; iOS BATTERY_METADATA / METADATA_FAILED; 
  Widget BATTERY_SNAPSHOT. Records only power, freshness, count and error type, no number or key.
- Unchanged WorkertheHTTP/POSTtheU30Air Or BLE Media agreement; retain previous early media optimizations.

## Verify

SMSCompatibilityTests First in API 29 Old system miscalculation failed, after fix API 29/30/31/32/33/35
By; verifying that modern systems cannot be generic alone telephony Signs bypass messaging Requirements, No Phone Capability Equipment
Still rejected. Test does not send SMS.Android Standalone Complete test.sh By means of APK Build and
manifest Check).iOS Build and Real Media/The following is the result of the coordinator regression and after installation.

Reference:https://developer.android.com/reference/android/content/pm/PackageManager#FEATURE_TELEPHONY_MESSAGING

### Installation and real machine read

- iOS build-for-testingthecodesignThe media parity With 8 Item Coordinator/5 The return of the item;
  Complete XCTest Not running, not running results in compile substitution.
- Redmi Standalone Debug Overwrite the installation and start successfully;APK SHA-256: 
  582b19454dcf433a1a3aacd553bca4bb39b45259d14f2e39fa7aba1191729b78.
- iPhone Air Cover the installation and start successfully, installation UUID 8B57D44E-C23C-4306-BEF1-8F70F82851F7, 
  Database serial number 3544.Reserve pairing with set up.
- 19:13:42 Android Certified VoBLE device_info Path:voble_battery_sample present=true percent=59.
- 19:14:18 iPhone BATTERY_SNAPSHOT: devices=1thebattery_count=1theselected_percent=59, 
  Prove the actual Widget Snapshots are stored. The log does not indicate the source of the sample.
  This save only goes through Bluetooth and no other verified sources are used.New UI The final display is confirmed by the user viewing.
- No automatic texting; fixed is the ability miscalculation before sending, real SMS delivery is still pending manual acceptance by the user.
- Not submitted, pushed, released or deployed Worker.
