<p align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_launcher_pixel.png" width="112" alt="Recuro app icon">
</p>

# Recuro

Recuro is a fast, offline-first Android app for tracking recurring daily services and expenses, such as milk, newspapers, meals, or any custom routine.

## Features

- Create multiple trackers with custom schedules, reasons, quantities, and prices.
- Mark entries from a calendar and review monthly statistics.
- Get reminders only when an entry has not already been marked.
- Receive an unpaid-total reminder after a month ends.
- Reorder tracker reasons with drag-and-drop and haptic feedback.
- Personalize the interface with themes, accent colors, and an HSL color picker.
- Export data as CSV or PDF, and create or restore local backups.
- Use the home-screen widget for quick updates.
- Choose English, Hindi, Punjabi, Tamil, Telugu, Kannada, or Malayalam.

## Privacy and data retention

Recuro works offline and contains no ads, analytics, accounts, or tracking SDKs. Your information stays on your device unless you explicitly export or share it.

To keep storage use low, Recuro retains only the latest six calendar months of entry and payment data. The complete privacy policy is available in the app under **Settings > About > Privacy policy** and in [`app/src/main/assets/privacy_policy.md`](app/src/main/assets/privacy_policy.md).

## Build

Open the project in a current version of Android Studio with JDK 17 and Android SDK 36 installed, then run the `app` configuration. Recuro supports Android 8.0 (API 26) and newer.

Release signing is optional for local builds. To create a signed release, copy `keystore.properties.example` to `keystore.properties` and replace the placeholder values with your own signing details. Signing files and credentials are excluded from Git.

## Release

The first public release is **v1.0**.

## License

Recuro is available under the [MIT License](LICENSE).
