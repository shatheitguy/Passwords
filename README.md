# Password (Android)

An Android client for the [Passwords app](https://apps.nextcloud.com/apps/passwords) on your own Nextcloud server.

This is a **modified version** of [Nextcloud Passwords](https://github.com/hegocre/NextcloudPasswords) 1.3.1,
Copyright (C) Hèctor Godoy. It is not made or endorsed by the original author or by Nextcloud GmbH.

## Changes from the original (December 2026)

- App name, app ID and links are read from `branding.properties`; the name is no longer translated
- New wine red logo with a dark variant, and colours to match
- Screens laid out like the iPhone app: large titles, grouped cards, search at the bottom, a menu when holding an entry, and more ways to sort
- One-time codes use the same format as the iPhone app, and are filled into login pages by the autofill service. Codes saved by the original app, which the iPhone app can't read, are rewritten after syncing
- Changes made on other devices show up when the app is opened again, not only after pulling the list down
- One-time codes can also be read from a QR code in a picture
- Tags can be shown, created and set
- "Check for updates" in Settings, which asks GitHub for the latest release of the repository set in `app.sourceUrl`
- The About screen credits the original project and links to its source and licence
- Accepting an unknown certificate at login loads the page again instead of leaving it blank
- Security: other apps can't ask the app to return a login, pictures in notes are not loaded, stored passwords are left out of backups, release builds hide their screens from screenshots, and wrong app lock passcodes lead to growing waits

## Make it yours

Edit `branding.properties`, then rebuild. Icons are in `app/src/main/res` (`drawable/ic_launcher_*.xml`,
`drawable-night/ic_launcher_*.xml`, `drawable/ic_tile.xml`, `drawable/app_icon*.xml`, `mipmap-*/ic_launcher.webp`).

For "Check for updates" to work, set `app.sourceUrl` to your GitHub repository. It must be public, and each new
version must be published there as a release with a tag such as `v1.0.1`.

In the `fastlane` folder only the English store text is for this app. The other languages and the pictures are still
those of the original app, so don't publish with them.

## Build

Needs JDK 17 and the Android SDK, or open the folder in Android Studio.

    ./gradlew :app:testDebugUnitTest :app:assembleDebug

The APK is written to `app/build/outputs/apk/debug/app-universal-debug.apk`.

## Server requirements

A Nextcloud server with the Passwords app installed and enabled.

## Licence

GNU GPL v3 or later, see `LICENSE`. If you give this app to anyone, you must also offer them this source code.
