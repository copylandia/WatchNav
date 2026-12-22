# WatchNav

Tap **Hide Google Maps on watch** in Watch setup for instructions tailored to Mi Fitness, Wear OS or other companion apps. Keep Google Maps notifications enabled on the phone so WatchNav can read them. WatchNav cannot change another companion app's settings automatically.

Open-source Android navigation for smartwatches. Android 8.0 or newer is required on the phone.

The dashboard focuses on live guidance and instruments. Open **Settings** using the top-right button for appearance, watch setup, Bluetooth and app updates.
Tap a settings section to expand its controls.

## In-app updates

WatchNav checks GitHub for a newer release when opened. Under **App updates**, download the update and tap **Install update**. Android may ask you to allow WatchNav to install unknown apps and confirm the installation. The app verifies the APK checksum, package, version and signing certificate before offering installation. Wear OS companion updates still require installing the matching watch APK.

## Google Maps connection

Enable WatchNav notification access, then start a route in Google Maps. The **Google Maps connection** card shows whether the listener is connected and receiving guidance. Use **Reconnect** if notification access is enabled but the listener is disconnected. Keep Maps notifications enabled on the phone. WatchNav reads available notification text and expanded fields, with best-effort English maneuver parsing.

## Wear OS companion

Release v0.5.5 includes two signed APKs. Install `WatchNav-v0.5.5.apk` on the phone and `WatchNav-WearOS-v0.5.5.apk` on a paired Wear OS watch. Both must come from the same release and use the same signing key. Install the watch APK using Android debugging tools on the watch, such as `adb install -r WatchNav-WearOS-v0.5.5.apk` after pairing and connecting ADB. See the watch manufacturer's developer settings for wireless debugging instructions.

1. Open WatchNav on the watch and allow alerts if prompted.
2. On the phone, enable notification access for WatchNav.
3. In **Wear OS companion**, tap **Check** and enable **Share navigation with Wear OS**.
4. Tap **Send watch preview** to verify the watch screen. Open WatchNav on the watch if it is not already visible.
5. Start Google Maps navigation on the phone. The watch screen shows the current maneuver, distance and arrival time when available.

Watch alerts depend on notification permission and watch settings. The Wear OS Data Layer synchronizes guidance to paired watches with the companion installed. WatchNav does not currently render a full map on the watch. Hardware testing is still needed.

## Xiaomi Smart Band 9 Active and Huafit Q5

In **Settings → Watch profile**, select your band. Pair the 9 Active with Mi Fitness or the Q5 with GloryFit. In the companion's notification settings, enable WatchNav and disable Google Maps mirroring if individual app controls are available. Keep Maps notifications enabled on the phone and grant WatchNav notification access. Use **Settings → Notifications → Send test alert** to check mirroring before starting a route.

These profiles format phone notifications for mirroring. They do not install a native watch screen or establish a direct Bluetooth connection. Companion menus and notification behavior vary by device and version. Hardware verification is still needed.

## Other watches

For watches with a notification companion app, enable WatchNav in that app's notification settings and use **Send test alert** on the phone. Vibration and mirroring depend on the watch and companion app. Disable duplicate Google Maps mirroring if needed.

Direct BLE scanning supports peripherals implementing the experimental WatchNav service. Commercial Xiaomi, Huawei, Amazfit, Lenovo, Aolon, Huafit and GOOJODOQ devices have no verified direct integration. Their proprietary systems require device-specific support. The Wear OS APK does not install on non-Wear OS bands.

## WatchNav BLE protocol

A compatible peripheral exposes service UUID `b89e0001-6e7d-4c50-9e9a-57415443484e` with characteristic UUID `b89e0002-6e7d-4c50-9e9a-57415443484e`. The characteristic must support writes with response.

Each write contains a zero-based frame index byte, total frame count byte, and up to 18 bytes of UTF-8 JSON. Interpret the first two bytes as unsigned. Reassemble frames in order before decoding UTF-8. Discard incomplete messages on disconnect or when frame zero arrives. Messages can contain up to 255 frames.

Active messages contain `active` set to true, `instruction` and `detail` strings, a `maneuver` of left, right, uturn, straight or unknown, and nullable `distance` and `eta` strings. An inactive message contains `{"active":false}`. The protocol has no application-layer authentication. Select only a trusted device.

## Phone setup and appearance

Enable notification access in Android settings and grant alert permission on Android 13 or newer. Notification access allows the listener to see notifications from other apps. WatchNav filters for Google Maps and parses English text on a best-effort basis. Device policies may restrict notification access for sideloaded apps.

The dashboard shows the phone's magnetic heading when a rotation sensor is available. Hold the phone flat for a useful compass reading. Tap the top-right appearance button to choose System, Light or Dark. The setting is saved on the phone.

## Install and verify

Download the signed APKs and their SHA-256 checksums from [GitHub Releases](https://github.com/copylandia/WatchNav/releases). Verify with `Get-FileHash -Algorithm SHA256 <file.apk>` on Windows or `sha256sum <file.apk>` on Linux. Allow installation from your browser or file manager when Android prompts you.

## Development

Install JDK 17 and Android SDK Platform 35. Run `bash gradlew testDebugUnitTest :app:assembleDebug :wear:assembleDebug` on Linux/macOS or use `gradlew.bat` on Windows.

## Releases

GitHub Actions tests pushes and pull requests. A version tag matching the version in `app/build.gradle.kts` builds signed phone and watch APKs and publishes SHA-256 checksums. Keep the signing keystore and password securely backed up. Both APKs must use the same key for Wear OS communication. Configure repository Actions secrets `WATCHNAV_KEYSTORE_BASE64`, `WATCHNAV_STORE_PASSWORD`, `WATCHNAV_KEY_ALIAS` and `WATCHNAV_KEY_PASSWORD`. Release builds without signing configuration are unsigned.
