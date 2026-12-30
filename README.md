<div align="center">

<img src="docs/images/logo.png" width="96" alt="">

# Passwords

**An Android password manager that keeps your passwords where you choose.**

Made by [shatheitguy](https://github.com/shatheitguy)

[Download](#download) · [Two ways to use it](#two-ways-to-use-it) · [Features](#features) · [Security](#security) · [Build](#build) · [Licence](#licence)

<img src="docs/images/start.webp" width="200" alt="First screen: on this phone, or on my server"> <img src="docs/images/list.webp" width="200" alt="List of passwords"> <img src="docs/images/details.webp" width="200" alt="An entry with a one-time code and notes"> <img src="docs/images/backup.webp" width="200" alt="Settings with automatic backup">

</div>

## Download

**[Download Passwords for Android](https://github.com/shatheitguy/Passwords/releases/latest/download/Passwords.apk)** (Android 7.0 or newer), then open the file on your phone. Android asks
you to allow installing from your browser the first time. All versions are under
[Releases](https://github.com/shatheitguy/Passwords/releases).

For later versions, tap "Check for updates" in Settings.

## Two ways to use it

You choose on the first screen.

| | On this phone | On my server |
|---|---|---|
| **Needs** | Nothing. No account and no server | Your own [Nextcloud](https://nextcloud.com) with its [Passwords app](https://apps.nextcloud.com/apps/passwords) |
| **Where your passwords are** | Only on this phone, encrypted | On your server, with a copy on the phone |
| **Other devices** | – | Android, iPhone and the web, always in sync |
| **Backup** | Automatic, to an encrypted file | Your server's backups |

### On my server

Enter the address of your server, log in once, and everything works together with Nextcloud: passwords, notes,
one-time codes, custom fields, folders, tags and favourites. A change on one device shows up on the others. If
end-to-end encryption is turned on in the Passwords app, entries are encrypted before they leave the phone.

It also syncs with an iPhone through the same server. Entries, including one-time codes and tags, are stored in the
format that Nextcloud Passwords apps on iPhone use.

### On this phone

Nothing is sent to a server, so nobody can bring the passwords back if the phone is lost, unless there is a backup:

- **Automatic backup** in Settings saves an encrypted file to a folder you choose after every change. It keeps the
  last file of each of the last 7 days with changes. The files stay when the app is deleted. Choose a folder that is
  copied to a computer or cloud drive, or copy a file there yourself, so that a lost phone is covered too.
- **Save a backup** saves a single file wherever you like.
- **Restore a backup** adds what is missing and never deletes anything. It is also offered on the first screens, for
  moving to a new phone.

Entries can't be moved between the phone and a server yet, and are not checked for weak or leaked passwords.

## Features

- Fills in usernames, passwords and one-time codes in other apps and browsers (Android 8.0 or newer)
- One-time codes (TOTP and HOTP), added by camera, from a picture or by hand
- Notes with formatting, custom fields, folders, tags and favourites
- Password generator, search and many ways to sort
- A shield shows whether your server is connected: green when it is, red when not
- App lock with a passcode, fingerprint or face
- Light and dark design
- No ads and no tracking

Needs Android 7.0 or newer.

## Security

| What | How |
|---|---|
| Entries kept on this phone | XSalsa20-Poly1305 with a random key, which is itself encrypted by the Android Keystore |
| Backup files | XSalsa20-Poly1305, with a key made from the backup password by Argon2id. The password itself is never stored |
| App lock | Asked for again when the screen was off. Wrong passcodes lead to growing waits |
| Other apps | Can't ask for a login by themselves, and can't take screenshots of release builds |

The only thing the app contacts by itself is your server. "Check for updates" asks GitHub, and only when you tap it.

## Build

Needs JDK 17 and the Android SDK, or open the folder in Android Studio.

    ./gradlew :app:testDebugUnitTest :app:assembleDebug

The APK is written to `app/build/outputs/apk/debug/app-universal-debug.apk`. Tests of the whole app on an emulator are
described in [tools/e2e](tools/e2e/README.md).

### Make it yours

Edit `branding.properties`, then rebuild. Icons are in `app/src/main/res` (`drawable/ic_launcher_*.xml`,
`drawable-night/ic_launcher_*.xml`, `drawable/ic_tile.xml`, `drawable/app_icon*.xml`, `mipmap-*/ic_launcher.webp`).

For "Check for updates" to work, set `app.sourceUrl` to your GitHub repository. It must be public, and each new
version must be published there as a release with a tag such as `v1.0.1`. Name its file `Passwords.apk`, so that the
download links keep working.

The website is in `docs`. In the `fastlane` folder only the English store text is for this app. The other languages and
the pictures are still those of the original app, so don't publish with them.

## Based on Nextcloud Passwords

This is a **modified version** of [Nextcloud Passwords](https://github.com/hegocre/NextcloudPasswords) 1.3.1,
Copyright (C) Hèctor Godoy. The changes are by [shatheitguy](https://github.com/shatheitguy). It is not made or endorsed by the original author or by Nextcloud GmbH.

<details>
<summary>Changes from the original (December 2026)</summary>

- Can be used without a server: the entries are then kept on the phone, encrypted with a key that is protected by the Android Keystore, and the app asks for a passcode
- Backups of these entries, automatic or by hand, as a file that only opens with its own password
- New first screens, and an easier page for the address of the server
- App name, app ID and links are read from `branding.properties`; the name is no longer translated
- New wine red logo with a dark variant, and colours to match
- Screens laid out like the iPhone app: large titles, grouped cards, search at the bottom, a menu when holding an entry, and more ways to sort
- One-time codes use the same format as the iPhone app, and are filled into login pages by the autofill service. Codes saved by the original app, which the iPhone app can't read, are rewritten after syncing
- Reads encrypted values and custom fields in all the forms that the iPhone app reads
- Changes made on other devices show up when the app is opened again, not only after pulling the list down
- One-time codes can also be read from a QR code in a picture
- Tags can be shown, created and set
- A shield shows whether the server can be reached, and moves while loading
- Round line icons, controls with a light edge on dark, and menus that open over their button
- "Check for updates" in Settings, which asks GitHub for the latest release of the repository set in `app.sourceUrl`
- The About screen names the maker of this version, and the original project under Licenses
- Accepting an unknown certificate at login loads the page again instead of leaving it blank
- Security: the app locks when the screen goes off even if it was closed before, other apps can't ask the app to return a login, pictures in notes are not loaded, stored passwords are left out of Android's own backups, release builds hide their screens from screenshots, and wrong app lock passcodes lead to growing waits

</details>

## Licence

GNU GPL v3 or later, see [LICENSE](LICENSE). If you give this app to anyone, you must also offer them this source code.
