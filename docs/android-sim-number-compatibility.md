# Multicard Number Read Compatibility

2026-11-04, VoBLE Work Tree, Unification Android Standalone.

User feedback after early media acceptance passes, multi-card interface shows“Number not provided”Current application READ_PHONE_STATE With READ_PHONE_NUMBERS All authorized. read actual by pair authentication `/v1/health`, Device number is empty, two SIM The number ofslot_index With sub_id It's also empty./Unknown; two of the system's subscription records are on the card with number.“Is there a number”, No number or pairing key was written to the document.

The code is only subscription Fill in when mapping with read success SIM number, the null value is reserved directly after exception; the same Telecom PhoneAccount The number provided is not used. Read-only phone account probe confirms that both accounts are provided address / subscriptionAddress.The probe's process environment is not equivalent to App, Cannot be extrapolated with the subscription service exception stack within the probe App The specific ROM Abnormal causes.

## Fixing behaviour

- Keep original subscription interface as priority source; read when missing**The same enabled cellular PhoneAccount** the `getSubscriptionAddress()`, Read more `getAddress()`, Accept only `tel:` Address.
- Last Can Be Confirmed subscription ID Corresponding `createForSubscriptionId(...).getLine1Number()`; Not from opaque Telecom ID,card list order or number pushback subscription/Card slots.
- Phone status and number permissions are still required. Unsupplied numbers remain empty. SIM Or contact to complement.
- Device Summary First Use App Explicitly selected call card, second system default call account, then use confirmed default voice subscription/Uniquely used card. Explicit selection has been removed; do not display the first card with a number when multiple cards have no default card.
- This only displays metadata without modifying the system default SIM, call out card, SMS route or audio path.iPhone Still through the original health/sim_slots field to receive the result.

Android Official note:[PhoneAccount](https://developer.android.com/reference/android/telecom/PhoneAccount) will subscriptionAddress defined as a subscription number available for display,address the address of the account;[TelephonyManager](https://developer.android.com/reference/android/telephony/TelephonyManager) Provides a query interface for binding subscriptions. The presence of a number still does not represent the carrier's verified identity.

## Directed regression

Overwrite subscription mapping failure, original subscription result preferred,SIM Order change not serial number, no number permission not read, empty/null/Non tel Address remains unknown, default account and manual selection SIM No other card numbers. API 29 Compatibility Check with Full Core Regression.

## Build and Real Results

Complete `sh android/phone-control-app/test.sh`theDebug Build and `git diff --check` All passed. Data overlay installed unified version `0.9.8.21 (132)`, Start up successfully.Package for `android-standalone/build/candidate-132/iTamas-Android-Standalone-debug.apk`, SHA-256: `37cc7fafc8a9e17dfa40bb53e7ffbd1892eae09b2f8d72ed1a981d0063460ece`.

Re-read real with original pair authentication after installation `/v1/health`: 

- `phone_number` Restore from empty to non-empty.
- Two `sim_slots` Each returns a non-empty and different number; in memory is consistent with the current subscription number, and no output number itself.
- `slot_index` / `sub_id` Still for -1, Indicates that existing subscription mapping is not available; did not borrow this time number back counterfeit card slots, subscription numbers, or default voice markers.
- iPhone No updates needed, refresh with existing fields. Dialing, sending SMS or recordings for unrepresented users; not published or pushed.

Previous edition 131 The operator's early media fix retention. This confirmation is the number metadata recovery, not the new full model audio or SMS card acceptance.
