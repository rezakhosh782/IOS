# iTamas 0.9.8.25 — English / Persian edition

Based on the supplied v0.9.8.25 source archive, preserving Android version 0.9.8.25 / code 140 and Apple version 0.9.8 / build 176. Localization was merged from the previous bilingual edition and extended to the newer settings, calls, SMS, Watch and notification code.

## Included changes

- VoBLE control messages now support up to 255 fragments (the existing one-byte wire limit), independently of the 64-fragment audio limit. Android notifications respect the negotiated ATT payload size, including 20-byte notifications at MTU 23. Both message reassemblers retain partial messages for 30 seconds, and iOS allows 30 seconds for `device_info`. The authenticated `device_info` response and SIM fields from the Chinese source remain intact.

- English/Persian selection, persisted preferences, Persian layout direction and localized digit input handling on Android and Apple clients.
- Shared presentation catalogs and Apple localization resources, including new UI and geographic place labels.
- Notification Service uses the shared language preference and translates app-generated messages; decrypted SMS content remains untouched.
- Relay dashboard language selection and diagnostic log filtering. Internal source/documentation copy is English; a Persian build guide is included.
- Android Studio project with separate Standalone/AVF applications, Gradle wrapper, pinned build tooling and shared source sets.
- GitHub Actions workflow for building the iOS Release archive on a macOS runner and uploading a complete unsigned IPA artifact; published GitHub Releases also receive the raw `.ipa` file.
- English romanized phone-region labels. All 298,746 prefix records and their region indices are byte-for-byte preserved. The verification script validates the binary labels and record hash as well as text files.
- Historical documentation screenshots containing untranslated UI were omitted. Runtime icons, licenses and attribution notices remain.

## Validation

- Gradle debug APK builds for both Android applications completed successfully.
- Android test.sh suite passed, including connection lifecycle, call/audio state, SIM mapping, privileged SMS, crypto vectors and startup scenarios.
- Localization tests passed: persistence, English fallback, catalog loading, format placeholders, localized digits and diagnostic redaction.
- Both Go modules passed `go test ./...`.
- Relay: 81 tests passed. Self-hosted runtime: 5 tests passed.
- Source/catalog audit passed with no literal CJK characters in shipped UTF-8 text, matching placeholders and six Apple string tables. Binary region labels are audited separately.
- Xcode project and plist structures parsed. Java/Swift syntax-tree checks found no newly introduced parser errors compared with the supplied source; two existing Swift grammar limitations remain in the parser.

## Practical limits

This VoBLE source fix has not yet been built into Android APKs or an iOS IPA in this environment; an Android SDK, Java compiler and macOS/Xcode are unavailable. The old debug APKs and validation logs were removed to prevent installing binaries that do not contain the fix. Rebuild and sign both apps from this source before testing on the affected devices. The fragment limit addresses an oversized `device_info` response at a small BLE MTU; without a device log from the affected pair, other causes of a raw BLE error cannot be ruled out.

The attached GitHub Actions log showed two source issues during the first Xcode archive: a duplicate `SMSSIMPreference` declaration and an iOS 27-only audio tap symbol missing from the runner SDK. Both are fixed in this edition by removing the duplicate and using the public `AVAudioInputNode.installTap` API supported by the app's iOS 16.3 deployment range. This corrected revision has not yet been rerun on a GitHub macOS runner, and no physical-device call/SMS/audio/Watch tests ran here. Translations include machine-assisted text; comprehensive native-language and device review is still needed.

No literal Chinese characters in source does not mean removing Unicode support. Compatibility recognizers for external Android dialogs, legacy preferences, SMS-code extraction and cryptographic test fixtures retain required Unicode values using ASCII escapes. User SMS, contact names and other user data are intentionally not rewritten. Diagnostic copies are filtered at logging boundaries.

The GitHub IPA workflow was not run from this environment. It needs a GitHub macOS runner and produces an unsigned IPA; it cannot be installed until signed with valid Apple certificates and provisioning profiles. The project also uses example bundle identifiers that need to match the user's developer account before signing. Bundled APKs are development builds, not store releases. Use the original signing key to update an existing installation. See BUILD-ANDROID-STUDIO.md and the Persian guide for build and signing instructions.
