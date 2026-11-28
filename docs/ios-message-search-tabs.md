# SMS Search Interacts with Tab Bar

2026-11-04, VoBLE The working tree.

## Behavior

- The SMS list adds a search bar to retrieve the contact name, number and body of the text message that has been synchronized.
- Hitting an old text message shows the summary and time of the last matching text message; still a full session after entering. Empty the search to restore the full list, search does not mark read or trigger server queries.
- Empty the bulk delete selection when the search criteria change, avoid deleting hidden sessions; delete sessions still use the original entire session delete rule.
- The five bottom tabs use linear SF Symbols, The selected state keeps outline icon, the original unread corner is reserved. symbol, The current 20.57 pt（In the previous 18.7 pt Scale up on the basis 10%）; Headings with system click areas do not scale.
- The tab bar is always expanded.iOS 26 and above for explicit use `.tabBarMinimizeBehavior(.never)`, Removes Shrink/Expand Listen, Status and Old Threshold policies caused by scrolling up and down; legacy system maintains normal tab bar.

## Verify

- `PhoneNavigationPolicyTests` Retain SMS Search Regression. old autoshrink strategy and two tests have been removed for latest needs.
- Source code with the above three test scenarios Mac native assertion runner passes; this doesn't equal running iOS XCTest/UI Test the host.
- iOS Debug Unsigned build through.
- 2026-11-04 Installed overlaid with original developer signature iPhone Air, Device query confirmed as 0.9.8（163）and started successfully, did not uninstall the app. Installing the build using native configuration override version number is 163, The repository default version is still 162; Contains this search, tag bar and five widget record changes. Native tag bar animation, check icon and search bar rendering are still pending.

## Real machine inspection

1. Text message search name, format number and body only in old text message, confirm result and summary; list resume after emptying search.
2. After searching, returning to the session, and switching tags, it is confirmed that the unread quantity is not cleared by the search operation.
3. Scroll up and down in the Recent, SMS, Contacts, and Settings long list to confirm that the tab bar is always expanded and does not shrink as a single button.
4. Check five labels in turn to confirm that the icons remain linear and corners are normal; test light, dark and large fonts.
