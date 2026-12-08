# Cove Home

[![Build](https://github.com/vulrun/cove-home/actions/workflows/build.yml/badge.svg)](https://github.com/vulrun/cove-home/actions/workflows/build.yml)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84.svg)

A free and open-source home screen for Android 8.0 and later, with a rounded, familiar design.
It runs on any phone or tablet from any maker, uses only public Android APIs, and needs no root
and no system permissions. Its only use of the internet is a daily check for a new version, which
you can turn off.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="19%" alt="Home screen with a clock widget, folders and the favourites row">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="19%" alt="Apps screen over the blurred wallpaper">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpg" width="19%" alt="An open folder">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.jpg" width="19%" alt="Edit mode with page cards and the toolbar">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.jpg" width="19%" alt="Home screen settings">
</p>

## Features

- **Home screen:** pages of apps and widgets on a 4×5, 4×6, 5×5 or 5×6 grid, a favourites row,
  drag and drop, folders made by dropping one app on another, and a layout lock.
- **Apps screen:** one vertically scrolling grid over the blurred wallpaper. Open it with a short
  swipe up. Search sits at the top, sorting is your own order or A–Z (optionally folders first),
  and work apps get their own tab.
- **Icons:** every icon in one shape you choose, from square to circle (squircle by default). Older
  icons that are already a filled square or circle are stretched to fill it; bare logos sit on a
  white plate.
- **Folders:** previews of nine apps, in a colour and opacity you pick, named after their apps'
  category when they share one.
- **Edit mode:** page cards to add, delete, reorder and pick the home page, with a Wallpaper,
  Widgets, Clean up and Settings toolbar.
- **Also:** widgets with live previews and resizing, notification badges as numbers or dots,
  swipe down for notifications, hidden apps, custom app names and label colours, layout export
  and import, and TalkBack actions for everything you can do by long press.

The full list, with what is done and what is planned, is in [docs/FEATURES.md](docs/FEATURES.md).

## Install

Download `cove-home-<version>.apk` from the
[latest release](https://github.com/vulrun/cove-home/releases/latest) and open it on your phone,
allowing installs from your browser or file manager when asked. Or install it from a computer:

```
adb install cove-home-0.3.0.apk
```

Cove Home isn't in an app store yet. Release APKs are signed with this certificate:

```
SHA-256: 5D:3D:FA:4D:7D:BF:B8:21:95:5F:BB:9C:77:02:B0:FA:24:53:B3:B0:D6:D6:95:8D:14:54:4C:1C:EE:DA:1D:ED
```

To check a download, run `apksigner verify --print-certs cove-home-<version>.apk` and compare
the *SHA-256 digest*, or compare the file with `SHA256SUMS` in the release.

You can also build it yourself:

```
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Builds you make yourself, and the APKs from
[Build runs](https://github.com/vulrun/cove-home/actions/workflows/build.yml), are signed with a
different key. To switch between one of those and a release APK, uninstall first.

Cove Home also appears as an app in your current launcher, so you can try it without switching.
To make it your home screen, open **Settings → Default home app** in Cove Home.

## Documentation

| Document | What's in it |
|---|---|
| [User guide](docs/USER_GUIDE.md) | Everything Cove Home does and how to use it |
| [Settings](docs/SETTINGS.md) | Every setting, its default and what it changes |
| [Troubleshooting](docs/TROUBLESHOOTING.md) | Common questions and fixes |
| [Features](docs/FEATURES.md) | Feature IDs used in the code, done and planned |
| [Architecture](docs/ARCHITECTURE.md) | How the code is organised: data, state, UI, gestures, performance |
| [Building and releasing](docs/BUILDING.md) | Build, sign, test on devices, CI, store metadata |
| [Contributing](CONTRIBUTING.md) | How to help, and the clean-room rule |
| [Changelog](CHANGELOG.md) | What changed in each version |
| [Privacy](PRIVACY.md) | What Cove Home does with your data (it stays on the phone) |

## Permissions

| Permission | Why |
|---|---|
| `QUERY_ALL_PACKAGES` | A launcher has to list every installed app. |
| `REQUEST_DELETE_PACKAGES` | Uninstall from the long-press menu; the system asks you to confirm. |
| `EXPAND_STATUS_BAR` | Swipe down on Home to open the notification panel. |
| `VIBRATE` | Long-press feedback. |
| `INTERNET` | Once a day, asks GitHub for the latest version, to tell you when there is a new one. Turn it off with **Settings → Check for updates**. |
| Notification access (optional) | Counts notifications for icon badges. Nothing leaves the phone. |

## What a downloadable launcher can't do

The recents screen, gesture navigation and icon-to-window launch animations belong to the
system's recents provider (the launcher that shipped with the phone). Cove Home leaves those to
it and opens apps with a clip-reveal animation.

## Independent project

Cove Home is not affiliated with or endorsed by any phone maker, and it contains no code, images,
fonts or sounds from another launcher. Contributions must keep it that way; see
[CONTRIBUTING.md](CONTRIBUTING.md).

## Licence

Cove Home is licensed under the [Apache License 2.0](LICENSE).
