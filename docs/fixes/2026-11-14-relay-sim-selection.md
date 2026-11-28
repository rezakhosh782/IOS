# Relay Pattern SIM Pick Card Repair

## Causes confirmed

- iPhone Dial page already has dual card selector, but card slot list is only from VoWLAN/BLE; Android Standalone in a heartbeat,Relay State and iOS None of the cloud models carry a list, and there is no option for pure cloud cold start.
- iOS Cloud Dial No incoming selected PhoneAccount; Worker the enqueue Just for `send_sms` Retention `sim_account`, `dial` Will discard.
- Android Gateway's existing cloud dial-up execution chain is read `sim_account` and call `DefaultCallAccount.dialExtras`. An error occurs when the specified card is removed or cannot be checked.

## Behavior and Agreement

- Standalone In the certified `/v1/events/heartbeat` On the report `sim_slots`, Follow the card slot format for local health checks; no change to local or Bluetooth dialing protocols.
- Worker Limitations at most 8 Entries, check the identity, text length, and field type, remove duplicates and non-whitelisted fields.`/v1/devices/status` In correspondence Agent Return to list below.
- Empty array indicates no card slots available; field missing indicates legacy Agent This ability is not provided and cannot be from anything else Agent Borrow the list.
- iOS Dialing and SMS in cloud mode Agent list of clouds; dial pick still press Agent Save, SMS remains independent of preference.
- This dial is fixed before sending Agent with the selected card; no more synchronization status query when the target is already available, no stable modification operation ID, No automatic redial is introduced.
- Worker For dial/send_sms Check and forward `sim_account`; The same command ID Trying to change card return 409, Retry the original command to remain idempotent.
- The old client keeps the original Android default card behavior when the card field is not passed. Agent Not fictitious when listing is not provided SIM 1/2.

## Test and deployment requirements

Need new iOSNew Standalone And new Worker Synergistic. update only iPhone Or just refresh the page. Relay Loss of parameters. Self-hosted Relay Need to sync too Worker source code;AVF/U30Air Devices that do not report card slots do not claim card selection.

1. Android dual card enabled, permissions normal, send a cloud heartbeat.
2. iPhone Go to the cloud and reopen App Or run cloud self-test to get a new list; dial-up page can choose two cards.
3. Select the card dial, the user check the Android actual card; normal answer, hang up, early media other real machine verification.
4. If you close a card, the old card should not continue to be listed; Android should reject the unavailable card when the old list is not refreshed.
5. SMS can also see the cloud card slot; call and SMS card preferences are not overwritten.

Automation results are recorded separately from real machine acceptance; this fix has not been installed, deployed, or released.

## 2026-11-14 Verify records

- Worker 82 Pass the test, including card slot authentication, press Agent Isolation, empty list clearance, exception fields, card selection parameter passing, same dial/SMS intent card change refused to be compatible with older clients.
- Worker Local workerd Routing integration through.
- `android-standalone/test.sh` Complete with actual source build, cloud dialing, service life cycle, pure local mode and early media simulation tests; no real calls or SMS were initiated.
- `iOS/scripts/test-cloud-sim-roster.sh` 7 The Real Swift Model protocol check passed, covering dual card fields, independent AgentEmpty list, old missing fields and code round trip.
- iOS New XCTest Cover cloud cold start dual card, select second card incoming dial, no additional status query, remove card slot and SMS list update; emulator test host not started use case twice, cannot be marked as test pass.
- The cloud explicit pick also requires the Agent Cloud Snapshot Confirms Same PhoneAccount, Otherwise prompt an update/Refresh without silent downgrading to Android default card.
- Standby: Two SIM Actual outgoing and SMS outgoing, single card removal, multi-Android switching, normal call audio/Early media and hang-ups.
- Ultimately iOS `build-for-testing` Success (arm64/x86_64 Simulator ApptheWatch With XCTest）, `git diff --check` by; this only proves compileable and does not substitute for the above unexecuted XCTest And double card real machine acceptance.
