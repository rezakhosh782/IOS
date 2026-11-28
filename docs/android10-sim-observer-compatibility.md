# Android 10: SIM subscription listening causes startup crash

## Cause and Scope of Support

User reports Redmi Note 8 Pro / Android 10 on Standalone Service `onCreate` Mid-collapse.
Code Confirmation `SIMSlotObserver.start` Unconditional call
`SubscriptionManager.addOnSubscriptionsChangedListener(Executor, listener)`, 
But this overload is only available from API 30. API 29 executing this path will occur `NoSuchMethodError`. 

Standalone and AVF Bridge Manifest `minSdkVersion=29`. 
This is an app that leaves out a low-version compatible branch, and users should not be required to upgrade to Android 11, uninstall apps, or clear data.
This does not mean that AVF virtual machines and all OEM audio capabilities are available on Android 10.

## Fix

- API 29 with single argument `addOnSubscriptionsChangedListener(listener)`. 
- API 30 and above retains Executor overload, callbacks use the main thread.
- Reserved in `Service.onCreate` The main thread creates listeners that meet the Looper requirements of the old interface.
- Log out of the old listener before restarting, and log out of the current listener’s life cycle when stopped.
- No minimum system version raised, no matchmaking, push, audio and SIM selection protocols changed.

New Production for Shared Test Scripts `SIMSlotObserver` the API 29/30/35 branch testing,
And overwrite subscription callbacks, repeat start, repeat stop, no subscription service.
API 29 Test Substitute Throws On Miscall Executor Overload `NoSuchMethodError`. 
JVM testing is not a substitute for Android 10 real boot acceptance.

2026-10-31 Local Verification:`android-standalone/test.sh` Completely passed (including the above compatibility test,
Core / SMS / Audio Bridge / Cloud Calling / Pure Local Mode Testing and Standalone Debug APK Build),
`git diff --check` By. ADB has not found the device and has not yet covered installation or verified Redmi cold start.
Only local VoBLE work tree is modified this time; published v0.9.8.20 assets are not replaced and fixes have not been released.

## Real Machine Acceptance

1. Overwrite the installation with a fix APK with the same package name and signature as the old package, keep the data; do not overwrite the official signed package with Debug package.
2. Continuous cold start and start the built-in agent, confirm that it no longer appears `NoSuchMethodError`. 
3. Toggle the default SIM or start-stop SIM on a dual-card enabled device to confirm that your iPhone’s SIM information is refreshed.
4. Stop and restart Agent, confirm that there are no repeat subscription callbacks, pairing and call status can still be read.
5. In the  Android 11 and above repeat the above process, verify  Executor The branch did not return.

Reference:[Android Official SubscriptionManager API](https://developer.android.com/reference/android/telephony/SubscriptionManager). 
