# App Drawer for Android TV

<img width="1672" height="941" alt="05303812ea1dbb71d13c1d25c9512e0e5b9e1a866da887b1be29e3c38efee759" src="https://github.com/user-attachments/assets/5ebb0989-001a-4f31-8fd3-29817564bd08" />

A floating app drawer for Android TV that puts your TV apps, sideloaded apps and HDMI inputs in one place, all usable with the remote.

Inspired by the **Samabox Labs Dashboard** app and **Sideload Launcher**. This is an independent project, not affiliated with either.

## Features

- **Side drawer or full screen.** Choose 3 to 9 columns (default 5). Up to 5 opens a side drawer, and 6 or more fills the screen.
- **TV and sideloaded apps together.** Apps you install show up automatically, along with Settings and Google Play Store where available.
- **Favorites.** Pin the apps you use most to the top.
- **Organize your way.** Move, hide and unhide apps, or reset to alphabetical order.
- **App management.** Open App Info or uninstall from the long-press menu.
- **HDMI inputs** on supported devices (see below).
- **Close When Leaving.** Optionally close the drawer and clear its image cache when you exit.
- **Update checks.** Looks for new GitHub releases once a day when you open it, or on demand from Settings.

## HDMI support

The **HDMI Inputs** section appears only if your device and TV firmware expose HDMI inputs to apps and allow switching to them. If they don't, the section stays hidden.

When available, you can:

- Select an input to switch to it
- Rename it, with presets such as PS5, Xbox, Switch, Apple TV, PC, Soundbar, Cable and Blu-ray
- Hide inputs you don't use

This is most likely to work on TVs with Android TV built in. External streaming boxes and sticks usually have no HDMI inputs to switch.

## Remote controls

| Action | Button |
|---|---|
| Open an app or switch input | OK |
| Show options for an app or input | Long-press OK |
| Open Drawer Settings | OK on the gear icon |
| Open Android Settings | Long-press OK on the gear icon |
| Go back or close the drawer | Back |

## Install

1. Download the latest APK from [Releases](https://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-/releases/latest).
2. Copy it to your TV, or use a downloader app.
3. Allow installs from unknown sources when asked, then install.

Requires Android 7.0 (API 24) or newer.

## Build from source

You need JDK 21, Android SDK 37 and Gradle 9.3.1.

```bash
git clone https://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-.git
cd App-Drawer-Android-TV-
base64 -d ci-debug.keystore.base64 > debug.keystore
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. Every push to `main` also runs the tests and publishes a release through GitHub Actions.

## Permissions

- **Internet:** checks GitHub for updates
- **Request delete packages:** lets you uninstall apps from the drawer

## Built with

Kotlin, Jetpack Compose, DataStore and OkHttp.
