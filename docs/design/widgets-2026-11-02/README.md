# iTamas Full Size Widget Concept Scheme

- 01 System Native (historical screenshot omitted):Priority recommendation, white bottom, clear state, blue entrance.
- 02 Connect the instrument panel (historical screenshot omitted):Dark color, high information density, multi-device overview.
- 03 Light Glass (historical screenshot omitted):Light color translucent surface with pastel layers.
- [Completely Generate Hint Words with Realization Boundaries](prompts.md)Use built-in image generation tool; interface cannot specify or confirm image2.5.

Covers desktop small, medium, large, iPad oversized, and lock screen round, rectangular, inline. Images are visual exploration, size scales, fonts, icons and monochrome renderings of lock screen need to be revalidated in WidgetKit. Solution 01 is implemented as WidgetKit widget, see [Implementation and Configuration Instructions](../../widgets.md) and Actual View Render (historical screenshot omitted)The remaining two are concepts.

## Real-time event expiration processing

2026-11-02 Add an entry to refresh the display immediately when AppModel starts and returns to the foreground, restoring cards from existing devices/call states without waiting for network polling to end. ActivityKit activity ends without rewriting device online status, PushKit deactivation or CallKit hang-up calls. Pure on-premises cloud disabling policy remains unchanged.

Validation: iOS build pass; 10 LiveActivityReconciliationTests pass, including expired cards only foreground rebuild, stay online, keep current calls, clean duplicate cards. Worker’s `status-only clients keep CallKit delivery without starting or overwriting device activities` Targeted test passed. The above is a local mock test, no real 8 hour overnight test or real APNs/CallKit call acceptance, not installed/deployed/released.
