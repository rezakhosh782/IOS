# Tailnet pairing and iOS navigation review

## Current Range

Based on `codex/device-test-20261029` Work tree, reserved previously uncommitted changes. This is not a release, deployment or real-time installation.
Pure Local mode is still only base policies/protocols and tests, with incomplete setup sliders, two-end coordination, and global Relay outbound disabled; existing VoWLAN mode cannot be considered a completed version of this feature.

## User Log Evidence

The user exported iOS 0.9.8 (147) Verbose logs have a total of 1200 local records,`agent_events=0`There is no Android PCM live event.

- 2026-10-29 13:50–13:53 UTC: Marks  VPN Straight. `/api/health` HTTP 200 multiple times, about 0.85–1.66 seconds.
- Bonjour Browser rebuilds about every 10 seconds and selects LAN address, while the user manually paired address is Tailnet address.
- A large number of early `PROBE_STALE`Health results are deprecated by other probes/networks.
- Therefore, Tailscale ACL rejection or PCM failure cannot be determined based on Gateway Unreachable copy; Control API reachable does not equal bidirectional audio availability.

## Modifications

1. Saved 100.64/10 Tailnet candidates are no longer directly overwritten by LAN broadcasts of the same device when verified/on-call LAN routes remain stable; LAN candidates can be explicitly attempted after probe failure. RFC1918 DHCP update policy remains unchanged.
2. Shared tasks with concurrent probes of network generation and endpoint. Network generation changes cancel old tasks, old tasks end cannot clear new tasks. Tasks are independent of the watchdog that initiated it, avoid posting failure/regress status cancelling the watchdog.
3. Candidates are stable during verification, signatures, identity checks and older generation result rejections remain enforced; no open public address, modification  VPN ACL Or downgraded to  Relay. 
4. iOS has changed to each Tab’s own navigation, remove the outer navigation stack that surrounds the entire TabView, avoid pressing the contact search and recent call navigation bar. SMS pages retain separate toolbars and navigation destinations, use native tabBar hidden policies for details.
5. UI testing uses emulator-specific, temporary address book data, does not read personal contacts; normal apps still create system ContactStore by default.

## Validation and Limitation

The new regression has been repeated for Tailnet replacement by LAN, missing contact search, and simultaneous triggering of the same endpoint to start two probes. In the first full test, two UI tests passed, and the unit test had an old candidate policy assertion that failed; it was changed to an explicit LAN fallback scenario instead of “not verified” being equated with “failed”.

Final validation: iOS 27 emulator runs 358 unit tests, 2 UI tests, all passed (xcodebuild exit 0). Results `/tmp/airsim-tunnel-final.xcresult`The Log `/tmp/airsim-tunnel-final.log`.Release Generic iOS Unsigned Build by (exit 0), Log `/tmp/airsim-tunnel-release.log`. `git diff --check` Pass. Tests do not represent Android/Agent full-project testing, nor do they represent signed installable packages.

No real Tailscale tunnel or PCM two-way voice acceptance can be claimed that the user device has been restored; installed apps for the current screenshot will not be updated automatically by modifying local source code.

## Real Machine Review

After installing the repair build, keep Samsung Cellular + Tailscale, iPhone Wi-Fi + Tailscale, use the Samsung Tailnet address and this pairing port to pair. Check signature health verification success, cut background back to foreground, disconnect VPN, confirm that ”Verify” will not persist. Then dial/receive and verify two-way voice separately.

If it still fails, log the time and manually export new logs on both ends (especially Android Control/PCM Gateway status). Do not clear pair keys, public pair codes, or ease VPN ACLs to replace troubleshooting.
