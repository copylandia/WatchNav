# WatchNav

Open-source Android navigation notification monitor for affordable smartwatches. Android 8.0 or newer is required.

## v0.1.0

WatchNav captures Google Maps navigation notifications and displays their title and text on the phone. A compatible smartwatch companion app may mirror the original Maps notifications if configured to do so. WatchNav does not yet send data directly to watches. Availability depends on the phone, companion app and watch.

## Install

Download the signed APK and its SHA-256 checksum from this repository's GitHub Releases page. Verify the checksum with `Get-FileHash -Algorithm SHA256 <file.apk>` on Windows or `sha256sum <file.apk>` on Linux. Allow installation from your browser or file manager when Android prompts you, then install the APK.

Open WatchNav, enable notification access in Android settings, and start Google Maps navigation. Notification access can expose notifications from other apps to the listener. WatchNav currently filters for Google Maps and keeps the latest instruction in memory. Android or device policies may restrict notification access for sideloaded apps.

## Development

Install JDK 17 and Android SDK Platform 35. Open the project in Android Studio or run `bash gradlew testDebugUnitTest assembleDebug` on Linux/macOS and `gradlew.bat testDebugUnitTest assembleDebug` on Windows. Debug APKs are in `app/build/outputs/apk/debug`.

## Releases

GitHub Actions builds and tests pushes and pull requests. A version tag such as `v0.1.0` builds a signed APK and publishes it with its checksum to GitHub Releases. The tag must match the version name in `app/build.gradle.kts`.

Before tagging, configure repository Actions secrets `WATCHNAV_KEYSTORE_BASE64`, `WATCHNAV_STORE_PASSWORD`, `WATCHNAV_KEY_ALIAS` and `WATCHNAV_KEY_PASSWORD`. The first is the base64 encoding of your private Android signing keystore. Keep the keystore and passwords private and securely backed up. Use the same signing key for every release so Android can install updates. Release builds without signing configuration are unsigned and are not suitable for distribution.

## Roadmap

- v0.1.0 — Google Maps notification capture
- v0.2.0 — structured maneuver, distance, ETA and vibration
- v0.3.0 — Bluetooth scanning and connections
- v0.4.0 — compass, arrows and supported map displays
- v0.5.0 — brand-specific integrations where protocols or SDKs permit
- v1.0.0 — stable release

Target brands include Xiaomi, Redmi, Huawei, Amazfit, Lenovo, Aolon, Huafit and GOOJODOQ. Direct compatibility has not yet been verified.
