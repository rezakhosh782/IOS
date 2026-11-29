# Build iTamas 0.9.8.25 in Android Studio

Open the `android-studio` directory, which contains `settings.gradle`. Do not open an individual Java source directory.

1. Install Android Studio with support for Android Gradle Plugin 8.7.3.
2. In SDK Manager install Android SDK Platform 35 and Build Tools 35.0.0.
3. Set Gradle JDK to JDK 17 or 21. Use the bundled compatible JDK if available.
4. Open `android-studio` and allow Gradle Sync to download dependencies.
5. Select the `standalone` or `avf` module and the `debug` build variant.
6. Use Build > Build App Bundle(s) / APK(s) > Build APK(s), or run the module on a connected device.

The module source sets point to the shared source, resources and localization assets. There is no separate copied Java codebase to keep in sync. Gradle manifests preserve the original permissions, services, providers and application classes; Gradle owns application ID, version and debuggability.

## Windows command line

Open PowerShell in `android-studio`:

```powershell
.\gradlew.bat :standalone:assembleDebug :avf:assembleDebug
```

Git Bash, Linux or macOS:

```bash
./gradlew :standalone:assembleDebug :avf:assembleDebug
```

Paths containing spaces are supported. Android Studio writes your machine's SDK path into `local.properties`; do not copy another computer's SDK path.

## Outputs

- `standalone/build/outputs/apk/debug/standalone-debug.apk`
- `avf/build/outputs/apk/debug/avf-debug.apk`

Build the APKs from this source. Previously bundled debug APKs predate the VoBLE metadata fix and have been removed.

For a release signed with your own key, use Build > Generate Signed App Bundle / APK. Keep your existing signing key when updating an installed edition. A newly generated debug key cannot update an app signed with a different key; do not uninstall an existing installation without preserving its important data and pairing information.

## Dependency downloads

Gradle uses Google Maven and Maven Central. It does not invoke `android-standalone/build.sh`. The earlier curl 404 cannot be attributed to a specific dependency without its failing URL. If Gradle Sync fails, inspect the exact repository URL and your proxy/network settings. Do not substitute random dependency binaries.

Pinned tools: AGP 8.7.3, Gradle 8.9 (wrapper distribution SHA-256 verified), compile/target SDK 35, minimum SDK 29, Java language level 17.

AGP compatibility reference: https://developer.android.com/build/releases/agp-8-7-0-release-notes

## GitHub Actions IPA

The workflow at `.github/workflows/ios-ipa.yml` runs on a GitHub macOS runner when started from Actions, when a `v*` tag is pushed, or when a GitHub Release is published. It archives the Release scheme. A manual run or tag push uploads a 14-day Actions artifact, which GitHub wraps in a ZIP. When a Release is published, the workflow also attaches the raw `iTamas-iOS-unsigned.ipa` file to that Release.

This is a complete but unsigned IPA. Installing it on an iPhone or distributing it through TestFlight requires Apple signing credentials, valid provisioning profiles, and bundle IDs/App Groups registered for the developer account. The workflow does not store signing credentials in the repository.

## Language

Android: Settings > Language. iPhone/iPad: Settings > Language and Accessibility. English and Persian are the selectable languages. The Watch receives the selected language through the existing paired-device synchronization. The Relay dashboard has its own language selector.
