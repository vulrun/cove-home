# Cove Home

A free and open-source home screen for Android 8.0 and later, with a rounded, familiar design:

- every icon in one shape you choose (square to circle, squircle by default); older icons that are
  already a filled square or circle are stretched to fill it, bare logos sit on a white plate;
- folders that preview nine apps, in your colour and opacity;
- a vertically scrolling Apps screen over the blurred wallpaper, with search and sort (custom or A–Z, folders first) at the top;
- an edit mode of page cards with a Wallpaper, Widgets, Clean up and Settings toolbar;
- notification badges, rounded settings cards and bottom dialogs.

It runs on any phone or tablet from any maker: it uses only public Android APIs, with no root and
no system permissions.

Cove Home is an independent project. It is not affiliated with or endorsed by any phone maker,
and it contains no code, images, fonts or sounds from another launcher.

## Install and try it

```
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Cove Home also shows up as an app in your current launcher, so you can try it without switching.
To make it your home screen, open **Settings → Default home app** in Cove Home.

## Build

- JDK 17 or later on the path.
- Android SDK with platform 35 (set `sdk.dir` in `local.properties`, or `ANDROID_HOME`).

```
./gradlew assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease   # R8-shrunk
./gradlew lintDebug
```

Release builds are signed with the key described in `keystore.properties`, if that file exists
(it is ignored by git):

```
storeFile=release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Without it, release builds use the debug key.

## Permissions

| Permission | Why |
|---|---|
| `QUERY_ALL_PACKAGES` | A launcher has to list every installed app. |
| `REQUEST_DELETE_PACKAGES` | Uninstall from the long-press menu; the system asks you to confirm. |
| `EXPAND_STATUS_BAR` | Swipe down on Home to open the notification panel. |
| `VIBRATE` | Long-press feedback. |
| Notification access (optional) | Counts notifications for icon badges. Nothing leaves the phone. |

There is no internet permission.

## What a downloadable launcher can't do

The recents screen, gesture navigation and icon-to-window launch animations belong to the
system's recents provider (the launcher that shipped with the phone). Cove Home leaves those to
it and opens apps with a clip-reveal animation.

## Source layout

| Package | What |
|---|---|
| `data/db` | Room: `items` (apps, folders, widgets, Apps button), `pages`, `app_overrides`. |
| `data/layout` | `LayoutRepository` / `LayoutEditor` (one transaction per change), grid maths, default layout, JSON backup. |
| `data/settings` | DataStore-backed settings. |
| `data/AppsRepository`, `data/IconShaper` | Launchable apps of every profile; icons drawn in the chosen shape. |
| `data/LauncherModel` | First-run layout, installs, removals, grid changes, layout modes. |
| `widgets` | `AppWidgetHost` and widget sizing. |
| `system` | Launching, App info, uninstall, wallpaper, search, notification badges. |
| `ui` | `LauncherViewModel` (state machine, drag and drop) and `LauncherRoot`; one package per surface: `home`, `drawer`, `folder`, `widgets`, `common`. |
| `ui/common/Controls.kt`, `ui/theme` | The design system: colours, switch, slider, cards, rows, bottom dialogs. |
| `settings` | Home screen settings. |

`docs/FEATURES.md` lists every feature ID used in comments and what is done or planned.

### State machine

`HomeMode` is `Normal`, `Edit` (page cards) or `Select(surface)`. Overlays are flags in
`LauncherUi`: Apps screen, open folder, widget list, resize frame, long-press menu and dialogs.
Back and Home close them from the top down.

### Drag and drop

1. A long press shows the menu and arms a `DragSession`.
2. The root composable follows the finger; past the touch slop the menu closes and the drag starts.
3. Drop zones register their on-screen rectangles in `DropZones`; each move resolves one of: a drop
   target, a folder slot, an Apps screen slot, a favourites slot, or a home cell (nearest free
   cell, or a folder merge over the centre of an icon).
4. Holding at a screen edge turns the page (or scrolls the Apps screen).

## Contributing

Issues and pull requests are welcome. Please keep the clean-room rule: no code, images, icons,
fonts, sounds or names copied from other launchers.

## Licence

Cove Home is licensed under the [Apache License 2.0](LICENSE).
