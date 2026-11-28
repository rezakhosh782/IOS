# Spirit Island Connection Icon · 2026-11-04

The realization is located in `iOS/Shared/iTamasLiveActivityShared.swift`, Multiplexed by Minimize, Compact, Expand, Lock Screen and Device List.

| Connection status | Icon |
| --- | --- |
| VoWLAN | Green Wi-Fi |
| VoBLE | Blue Bluetooth symbol, replaces sonic symbol easily mistaken for speakers |
| Both local links are online | Green Wi-Fi Combination with Bluetooth |
| Cloud | Blue Linear Cloud |
| Explicit Offline | Grey Wi-Fi Slashes |
| Online but missing a connection | gray antenna, not assumed to be a certain mode or offline |

outside of color retains different shapes and VoiceOver Labels. No continuous animation, extra blur, or glass layers. Cloud Compact is simplified to confirm on the right side and horizontal to avoid repeating the same pattern icon.

## State Constraints

Icons are presentation layer derived values, not increased or modified ActivityKit/APNs Encoded fields. Explicit offline takes precedence over historical online fields; clear cloud routes will not be replaced by available local links. Dual channel only means that both local links are online, does not mean two audio routes at the same time, and does not represent user connection preferences. CallKit Strategy for exclusive call interface.

## Verify

- Duo iOS 27.2 Simulator:6 Item icon status/Rendering test,10 The activity life cycle returns all through.
- ARM64 iOS App with extended build through;9 a Mach-O the Date Runtime compatibility check passes.
- Atlas for Production Icon Views in Actual at Different Sizes SwiftUI Rendering, not system spirit island screenshot.
- There will be 0.9.8（168）Covering the installation to iPhone Air and successfully launched, device query confirmed build 168; Uninstalled apps. System island typesetting, real multi-activity minimum and VoiceOver Real machine operation is still pending user acceptance.

[Historical screenshot omitted from this bilingual edition.]
