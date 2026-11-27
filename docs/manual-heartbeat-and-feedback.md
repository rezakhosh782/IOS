# Manual heartbeat with feedback input

Add ”Send Cloud Heartbeat Now” under the Agent refresh result of Android Settings. No dialing, no text messaging, and no cloud mode is automatically turned on.

- Standalone: Refresh existing device registration in the background, then submit heartbeat; only Relay returns success will show acceptance result. Registration is tied to heartbeat once pure local access control generation.
- AVF: Calls that have been authorized by existing control `POST /api/push/heartbeat`,You need to upgrade the Linux Agent synchronously. The old agent returns 404 and cannot be considered a Relay failure; you should upgrade the agent first.
- Pure local on, cloud off, unconfigured, Agent not running and network/authorization errors do not show success.
- Manual success is only accepted when the heartbeat is not proof that periodic heartbeats, APNs, or call media links are normal.

Descriptions and notes of Android feedback provide independent paste buttons, insert text by current selection range; read clipboard only when clicked. Keep long press edits. Android 11 and above adjust content area by IME and system bar margins, older versions use window resize.

The iPhone settings grouping is unified to ”Android Connection”, and pairing behavior is unchanged.

## Real Machine Check

1. Turn off pure local and confirm that cloud pairing is complete. Click Manual Heartbeat on Android, wait for Relay to accept, then run iPhone Cloud Self-Test immediately.
2. Wait more than 150 seconds before self-testing: Verify that the periodic heartbeat continues; if it expires again, export both ends to investigate without repeated clicks.
3. Click heartbeat after opening pure local, you should be prompted to disable sending; the old operation cannot be shown successfully.
4. After the network is broken, you can try again after the network is restored.
5. Feedback description and comment test Chinese, multiple lines, and paste text after selecting; the cursor and current input box should be visible and scrollable after popping keyboard.

This document is a test checklist and does not mean that the on-device validation has been completed.
