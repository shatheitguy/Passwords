# My Passwords

An Android client for the [Passwords app](https://apps.nextcloud.com/apps/passwords) on your own Nextcloud server.

This is a **modified version** of [Nextcloud Passwords](https://github.com/hegocre/NextcloudPasswords) 1.3.1,
Copyright (C) Hèctor Godoy. It is not made or endorsed by the original author or by Nextcloud GmbH.

## Changes from the original (December 2026)

- App name, app ID and About screen links are read from `branding.properties`
- New launcher, quick settings tile and login icons
- The About screen credits the original project and links to its source and licence
- The app name is no longer translated per language

## Make it yours

Edit `branding.properties`, then rebuild. Icons are in `app/src/main/res` (`drawable/ic_launcher_*.xml`,
`drawable/ic_tile.xml`, `drawable/app_icon.png`, `mipmap-*/ic_launcher.webp`).

## Build

Needs JDK 17 and the Android SDK, or open the folder in Android Studio.

    ./gradlew :app:testDebugUnitTest :app:assembleDebug

The APK is written to `app/build/outputs/apk/debug/app-universal-debug.apk`.

## Server requirements

A Nextcloud server with the Passwords app installed and enabled.

## Licence

GNU GPL v3 or later, see `LICENSE`. If you give this app to anyone, you must also offer them this source code.
