# VoWLAN Multi-Client Pairing Record and Address Migration

Update: 2026-10-23. Addressing the old implementation with only one `secret_v1`Re-pairing overrides other iPhone credentials issues; keeping the same pairing record after Wi-Fi/VoWLAN and Tailscale address switch.

## Problems with old implementations

- Android `VoWLANPairingStore` Only the whole `secret_v1`. 
- A second iPhone or a re-pair will override the secret.
- The old iPhone Keychain still holds the old secret, can find the device but HMAC failed, manifesting as ”can connect, record mismatch, can’t pair”.
- iOS only press the agent’s credentials, no pairing ID, address history, and old record replacement rules.

## the Android Server

`VoWLANPairingStore` Now save `records_v2`: 

```text
id = SHA-256(client-generated VoWLAN secret)
created_at / last_seen
secret(Apply Private  SharedPreferences, Not writing a log)
```

- Each matchmaking call `saveEncoded` **Add or refresh** Corresponding to records, no longer overwrites other clients.
- Keep a maximum of 16 bars, press `last_seen` Eliminate the oldest records.
- Old `secret_v1` Migrate to a legacy record on first read; migration markers are guaranteed not to be written back repeatedly.
- Control Gateway, PCM Gateway and Health Proof are all passed `match(...)` Find the signature secret; old and new clients can be verified simultaneously.
- Single record damage skips only that bar, emptying other pairs.
- Matchmaking Success Log:`vowlan_pairing_client_saved clients=N`. 

## The iOS Client

`VoWLANPairingRecordStore` Save:

```text
pairing id(secret Fingerprints)
agentID
deviceName
createdAt / lastSeenAt
endpoints[](Local Area Network/Tailscale Address history, at most  4 a)
```

secret itself is still on Keychain; UserDefaults only holds fingerprint and address history.

- Write/refresh records after HMAC validation passes.
- The same agent re-pairing (secret rotation) replaces the old pairing id instead of leaving two ”paired” states.
- The endpoint history of old pairing is preserved, updated to the same record after switching to Tailscale or port swapping.
- The settings page Paired Devices shows the pairing id first 8 bits and number of addresses.

## Behavioral boundaries

- Address change only and secret not rotated: no need to re-pair, update endpoint after successful health check.
Android Repairing generates a new secret: Repairing on the same iPhone replaces native records; old records are kept on the Android side, and other iPhones are not affected.
- Old version of iOS `secret_v1`:Android still accepted after migration, no mandatory upgrade.
- Currently there is no client-by-client undo API; deleting native devices only clears iOS records, Android records are still in place, need to add revoke with authentication later.
- Password/Tailscale routes are still limited by the original private segment, HMAC, timestamp, nonce and replay.

## Validation

- iOS: `testPairingRecordsFollowAgentWithoutDuplicatingAfterAddressChange` Overwrites secret with agent, retain address history, and delete multiple agents.
Android: Full JVM/device test pass (including Direct PCM, multi-secret control path compilation).
- Still requires real-time verification: pairing of two iPhones simultaneously, Wi-Fi↔Tailscale switching, legacy client upgrade, Android reboot and record elimination.
