# VoWLAN recovery after VPN and Wi-Fi switch

## Problem and Scope of Evidence

User reports:iPhone In the  5G + VPN Use the Android below  192.x Address is normal, closed  VPN And connect  Wi-Fi After that, the status is repeatedly switched between offline and ready.

The code check found that network recovery only restarts AppModel polling, and no localDeviceDirectory device subscriptions are reconstructed in sync. In addition, the same IP re-authentication will reuse old subscriptions; failure of old network long poll delay can still mark newly authenticated devices offline.

This is a timing flaw that can be simulated in the test. This real-time switch log has not been obtained, and it cannot be assumed that it explains all the recurring disconnects; in particular, it is necessary to confirm that the switched Wi-Fi and Android are actually on the same reach network as the Android, rather than another network using the same 192.168.x segment.

## This modification

- After successful re-certification of the same device, same address, cancel the old long poll and get a new snapshot from the initial event cursor.
- Once the VoWLAN network recovery is successful, cancel old subscriptions and expired certifications in the device directory, re-validate devices, and then resume subscriptions. Wi-Fi and cellular/VPN recovery use this process.
- Cancelled authentication requests can no longer mark the device offline.
- Retain device identity, pairing key and call epoch; still adhere to the original route fix policy when calling.
- No relaxation of private network checks or authentication, no add Relay fallback.

## Regression testing

`LocalDeviceDirectoryTests` Added two new use cases: old VPN request failed after same address recertification, old subscription failed after network restore recertification. Test transport layer deliberately does not respond to cancellations to verify that late failure will not override the new state.

At the same time verifying the foreground recovery, invalid identity credentials cannot be restored online, repeated network notifications do not invalidate recovery tasks, call mode constraints.

2026-11-02: iOS emulator build pass, the above 9 directed regressions all pass,`git diff --check` Pass. Test results are located in the native `~/Library/Developer/XcodeBuildMCP/workspaces/iTamas-f427c59789df/result-bundles/test_sim_2026-11-02T01-24-14-436Z_pid50551_9ffefed0.xcresult`. A test startup hangs and restarts tests successfully; these tests are not equivalent to real VPN/Wi-Fi environment acceptance.

## Real Machine Acceptance Step

1. Use the iOS build that includes this fix, and keep the original pairing. Android is on the same LAN as the target Wi-Fi.
2. iPhone Turn off Wi-Fi, use 5G + VPN, confirm availability via a paired Android 192.x address.
3. Close  VPN, Connect the target  Wi-Fi, waiting for recertification; observe at least  2 minutes, check if repeatedly offline/Ready to go.
4. Reverse Switching Back  5G + VPN, Repeat  3 times; test when pure local mode is on and off, respectively.
5. Test dial, answer and two-way audio once after recovery. Seamless cross-network switching in calls is not covered by this guarantee.
6. If it is still unusual, export iOS Verbose logs and Android logs covering the time period before and after switching, record switching time, Wi-Fi segment, and VPN type; remove keys, pair codes, and full phone numbers before sharing.

This time it is not installed to physical device, no Release or TestFlight has been released.
