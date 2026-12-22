# WatchNav

Open-source Android navigation for affordable smartwatches. Android 8.0 or newer is required.

## Appearance

WatchNav includes a compass-inspired launcher icon and a redesigned dashboard. Tap the appearance button in the top-right corner to choose System, Light or Dark. System is the default and the selection is saved on the phone.

## Install and use

Download the signed APK and SHA-256 checksum from [GitHub Releases](https://github.com/copylandia/WatchNav/releases). Verify with `Get-FileHash -Algorithm SHA256 <file.apk>` on Windows or `sha256sum <file.apk>` on Linux. Allow installation from your browser or file manager when Android prompts you.

1. Open WatchNav and enable notification access in Android settings.
2. On Android 13 or newer, tap **Allow alerts** and grant notification permission.
3. Start Google Maps navigation. WatchNav displays the latest navigation notification.
4. For notification mirroring, enable WatchNav in your watch companion app's notification settings. Disable Google Maps mirroring there if you receive duplicate alerts. Watch support and vibration depend on the companion app and watch.
5. Tap **Send test alert** to check whether your watch receives WatchNav notifications.

The dashboard shows the phone's magnetic heading when a rotation sensor is available. Hold the phone flat for a useful compass reading. Maneuver arrows, distance and arrival time appear when those fields can be parsed from Google Maps.

Notification access lets the listener see notifications from other apps. WatchNav filters for Google Maps and keeps navigation data in memory. Device policies may restrict notification access for sideloaded apps.

## Direct Bluetooth

Tap **Scan**, grant Bluetooth permissions (or location permission on Android 8–11), and select a nearby device. Results appear five at a time. Use **Previous** and **Next** to browse. Bluetooth must be enabled. Scanning stops after 15 seconds. WatchNav connects only to devices exposing the writable WatchNav GATT service described below. Select **Disconnect** to close the connection.

Most commercial watches use proprietary protocols. Discovering a watch does not establish compatibility. No Xiaomi, Huawei, Amazfit, Lenovo, Aolon, Huafit or GOOJODOQ direct integration has been verified. Notification mirroring is the available path when a companion app supports it.

## WatchNav BLE protocol

A compatible watch acts as a BLE peripheral and exposes service UUID `b89e0001-6e7d-4c50-9e9a-57415443484e` with characteristic UUID `b89e0002-6e7d-4c50-9e9a-57415443484e`. The characteristic must support writes with response.

Each write contains a zero-based frame index byte, total frame count byte, and up to 18 bytes of UTF-8 JSON. Interpret the first two bytes as unsigned. Reassemble frames in order before decoding UTF-8. Discard incomplete messages on disconnect or when frame zero arrives. Messages can contain up to 255 frames.

Active messages contain `active` set to true, `instruction` and `detail` strings, a `maneuver` of left, right, uturn, straight or unknown, and nullable `distance` and `eta` strings. An inactive message contains `{"active":false}`. Parsing is best effort for English Google Maps text and can vary by locale and Maps version.

This experimental protocol has no application-layer authentication. Select only a trusted device. The app does not automatically reconnect after a disconnect. Physical watch testing remains necessary.

## Development

Install JDK 17 and Android SDK Platform 35. Run `bash gradlew testDebugUnitTest assembleDebug` on Linux/macOS or `gradlew.bat testDebugUnitTest assembleDebug` on Windows.

## Releases

GitHub Actions tests pushes and pull requests. A version tag such as `v0.4.0` builds a signed APK and publishes it with a SHA-256 checksum. The tag must match the version name in `app/build.gradle.kts`.

Configure repository Actions secrets `WATCHNAV_KEYSTORE_BASE64`, `WATCHNAV_STORE_PASSWORD`, `WATCHNAV_KEY_ALIAS` and `WATCHNAV_KEY_PASSWORD`. Keep the signing keystore and its password securely backed up. Use the same key for every release to preserve Android update compatibility. Release builds without signing configuration are unsigned.

## Roadmap

- v0.2.0 — notification mirroring, structured fields and experimental BLE protocol
- v0.3.0 — dashboard redesign and appearance settings
- v0.4.0 — phone compass, maneuver arrows and notification testing
- v0.5.0 — brand-specific integrations where protocols or SDKs permit
- v1.0.0 — stable public release
