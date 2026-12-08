# Architecture

Cove Home is one Android app module (`app/`) written in Kotlin with Jetpack Compose. It has one
launcher activity, one settings activity, a widget host and a notification listener. There is no
dependency-injection framework and no native code. The only networking is the daily update check
(`data/Updates`), a single request with `HttpURLConnection`.

- [Stack](#stack)
- [Source layout](#source-layout)
- [Process objects](#process-objects)
- [Data](#data)
- [Keeping the layout current](#keeping-the-layout-current)
- [UI state](#ui-state)
- [Surfaces](#surfaces)
- [Gestures](#gestures)
- [Drag and drop](#drag-and-drop)
- [Wallpaper blur](#wallpaper-blur)
- [Icons](#icons)
- [Widgets](#widgets)
- [Badges](#badges)
- [Performance](#performance)
- [Feature IDs](#feature-ids)

## Stack

| | Version |
|---|---|
| Android | `minSdk` 26 (8.0), `targetSdk` and `compileSdk` 35 |
| Kotlin | 2.1, JVM target 17 |
| Android Gradle Plugin | 8.10, Gradle 8.11 |
| Jetpack Compose | BOM 2026.03.01 (Compose 1.10, Material 3 1.4) |
| Storage | Room 2.6 (layout), DataStore Preferences 1.1 (settings) |

## Source layout

All code is under `app/src/main/java/app/cove/home/`.

| Package | What |
|---|---|
| `CoveApp`, `LauncherActivity` | Process-wide objects; the home activity |
| `data/db` | Room: `items` (apps, folders, widgets, Apps button), `pages`, `app_overrides` |
| `data/layout` | `LayoutRepository` / `LayoutEditor` (one transaction per change), grid maths, default layout, JSON backup |
| `data/settings` | DataStore-backed `LauncherSettings` |
| `data/AppsRepository`, `data/IconShaper` | Launchable apps of every profile; icons drawn in the chosen shape |
| `data/LauncherModel` | First-run layout, installs, removals, grid changes, layout modes |
| `data/Updates` | Daily check of GitHub's latest release; the newest version is kept in settings |
| `widgets` | `AppWidgetHost`, the widget view, widget sizing |
| `system` | Launching, App info, uninstall, wallpaper, web search, notification panel, badges |
| `ui` | `LauncherViewModel` (state machine, drag and drop), `LauncherRoot`, `LauncherState`, `Strings` |
| `ui/home` | Home pages, favourites row, edit-mode page cards and toolbar |
| `ui/drawer` | Apps screen, its model (entries, sort, search) and row prefetching |
| `ui/folder` | The open-folder overlay |
| `ui/widgets` | The widget list |
| `ui/common` | Design-system controls, dialogs, gestures, icons, the long-press menu, wallpaper blur |
| `ui/theme` | Colours, text styles, text on the wallpaper, label and folder palettes |
| `settings` | The settings activity and its parts |

Resources are small: an adaptive launcher icon drawn as vectors, themes, `default_layout.xml`
and backup rules. The Room schema is exported to `app/schemas/`.

## Process objects

`CoveApp` creates every long-lived object lazily and holds them for the process (manual
dependency injection; reach it with `context.cove`):

| Object | Role |
|---|---|
| `db` | The Room database `cove.db` |
| `settings` | `SettingsRepository`: a `StateFlow<LauncherSettings?>` and setters |
| `apps` | `AppsRepository`: every launchable activity of every profile, with shaped icons |
| `layout` | `LayoutRepository`: the layout as a `Flow<Layout>` and the only way to change it |
| `widgetHost` | `CoveWidgetHost`, the `AppWidgetHost` |
| `model` | `LauncherModel`, started in `onCreate`, which keeps the layout in step with the system |

`LauncherActivity` sets up edge-to-edge drawing, the wallpaper blur and the widget host's
listening, and shows `LauncherRoot` with a `LauncherViewModel`.

## Data

### Layout database

Everything on the Home screen, in folders and the Apps screen's custom order is a row of `items`:

| Column | Meaning |
|---|---|
| `type` | `APP`, `FOLDER`, `WIDGET` or `APPS_BUTTON` |
| `container` | `DESKTOP` (a page; `parentId` is the page id), `HOTSEAT` (favourites; `x` is the slot), `FOLDER` (`parentId` is the folder, `rank` the order) or `DRAWER` (Apps screen; `rank` is the slot) |
| `x`, `y`, `spanX`, `spanY` | Cell and size on a page |
| `component`, `userSerial` | The app's activity and profile |
| `appWidgetId` | For widgets |
| `title`, `color`, `opacity` | For folders |

`pages` holds page ids and their order. `app_overrides` holds custom names and label colours, keyed
by app.

The Apps screen is built from the app list plus the `DRAWER` rows: its folders and, in custom
order, the slots apps have been placed in.

### Changing the layout

Every change goes through `LayoutRepository.edit { … }`. It runs a `LayoutEditor` block in one
Room transaction, one at a time under a mutex, so a change is never half applied. Widget ids freed
by a change are released to the widget host after the transaction commits.

`normalizeFolder` keeps folders tidy after every change: a folder left with one app becomes that
app, and an empty folder is deleted.

### Settings

`LauncherSettings` is an immutable data class read from DataStore Preferences. Each setting has a
key in `SettingsRepository` and a setter; the UI collects the `StateFlow`. Keys keep their
original names when a setting is renamed (for example *Focus search when Apps screen opens* is
still `swipe_up_search`).

### Backup

- `LayoutBackup` exports pages, items and overrides as JSON (format `cove-home-layout`, versioned)
  through the Storage Access Framework. Import replaces the layout; widgets are skipped, since
  their ids belong to this device's widget host.
- `backup_rules.xml` and `data_extraction_rules.xml` include `cove.db` and the DataStore files in
  Android's cloud backup and device-to-device transfer.

## Keeping the layout current

`LauncherModel` listens to settings, apps and package events:

- **First run:** reads `res/xml/default_layout.xml`. Entries name generic intents (dialer,
  messaging, browser, camera, gallery, settings) or packages, so the layout works on any device;
  missing apps are skipped, and a folder is kept only if two of its apps exist.
- **Installs (H10):** with *Add new apps to Home screen* on, new apps get a Home icon.
- **Removals:** icons of uninstalled or disabled apps and widgets of removed providers are swept.
- **Grid changes (H2):** items re-flow to fit the new grid.
- **Home screen only (H9):** every app is kept on the Home screen.
- **Apps button (H15):** added or removed with its setting.

## UI state

`LauncherViewModel` owns the UI state, `LauncherUi`, as Compose snapshot state:

- `mode`: a `HomeMode` of `Normal`, `Edit` (page cards) or `Select(surface)`.
- Overlays as flags: `drawerOpen` and `drawerProgress` (the Apps screen), `searchFocus` and
  `query`, `openFolderId`, `popup` (the long-press menu), `dialog`, `widgetPicker`,
  `resizeItemId`, and `selection`.
- Requests the UI acts on once: `homePageRequest`, `drawerPageRequest`.
- `announcement`: text for TalkBack's live region.

**Back** closes the top-most thing, in order: menu, dialog, resize frame, widget list, folder,
selection, search, Apps screen, edit mode. A launcher never finishes on Back. **Home** (a new
intent while Cove Home is in front) closes everything and goes to the home page (H25).

`DragController` holds the current `DragSession` and the on-screen rectangles of drop zones.

## Surfaces

`LauncherRoot` stacks the surfaces in one `Box`, bottom to top:

1. **Home** (`ui/home`): a `HorizontalPager` of pages, the page indicator and the favourites row.
   In edit mode the pages become cards with the toolbar below.
2. **Apps screen** (`ui/drawer`): composed shortly after start and kept, placed off-screen while
   hidden, so opening it never builds every tile in one frame. It fades and slides in with
   `drawerProgress`.
3. **Open folder** (`ui/folder`).
4. Drop targets and the selection bar, the widget list, the long-press menu, the drag preview and
   dialogs.

`DrawerModel` builds the Apps screen as a list of slots (null for gaps in custom order), sorts
it, and searches it. Search ranks names that start with the query, then word starts, then (from
two letters) matches anywhere, ignoring accents.

The design system is in `ui/common/Controls.kt` and `ui/theme`: the colours (flat black or
light-grey pages, rounded cards, one blue accent), switch, slider, cards, rows and bottom dialogs.
Text uses the system font; no font is bundled.

## Gestures

Two custom `Modifier.Node` gesture handlers in `ui/common/Gestures.kt`:

- **`launcherItem`**: tap and long press for every tile. It reads the tile's bounds only when the
  finger acts, instead of tracking positions every frame.
- **`verticalSwipe`**: the swipe that opens the Apps screen (and, downwards, the notification
  panel). It watches each touch in the *initial* pass, before the pages, tiles and widgets below,
  and takes it once the finger is past the touch slop and moving within about 50° of vertical.
  So a slanted thumb swipe opens the Apps screen instead of being taken by the pager. Taps and
  long presses stay within the slop and are untouched.

`LauncherRoot` turns the swipe into `drawerProgress`. The Apps screen is fully open after
0.32 × screen height, capped at 320 dp. On release, a fling faster than 300 dp/s decides the
direction; otherwise it opens past 25% and, when pulled down from open, closes below 75%. A spring
finishes the move from the finger's velocity. Pulling down at the top of the Apps screen goes
through a `NestedScrollConnection` into the same progress.

## Drag and drop

1. A long press shows the menu and arms a `DragSession`.
2. The root composable follows the finger in the initial pass. Past the touch slop the menu
   closes and the drag starts.
3. Drop zones register their on-screen rectangles in `DropZones`. Each move resolves one of: a
   drop target, a folder slot, an Apps screen slot, a favourites slot, or a home cell (the nearest
   free cell, or a folder merge over the centre of an icon).
4. Holding at a screen edge turns the page.
5. The drop is applied as one `LayoutRepository.edit`.

## Wallpaper blur

`WallpaperBlur` blurs the wallpaper behind the window with `FLAG_BLUR_BEHIND` and
`blurBehindRadius` (Android 12+, where the device allows cross-window blur). It is used behind the
Apps screen, folders, the widget list and edit mode.

- The radius moves in six steps as the Apps screen opens, because each change is a window update.
- A 0.02 `FLAG_DIM_BEHIND` goes with the blur. Without any dim, Android 17 on a Pixel 7a kept the
  dim layer that draws the blur hidden, so the wallpaper stayed sharp.
- A listener follows `isCrossWindowBlurEnabled` (battery saver, developer options). Without blur,
  the Apps screen uses a darker gradient shade.

## Icons

`IconShaper` draws every icon in one shape, the superellipse |x|ⁿ + |y|ⁿ = 1. Its *roundness*
runs from 0 (square) through 0.6 (the default squircle) to 1 (circle):

- adaptive icons: background and foreground layers clipped to the shape;
- legacy icons that are already a filled square or circle: stretched to fill it, with uncovered
  corners painted in the icon's edge colour;
- other legacy icons: centred on a white plate, sized by their visible part;
- work-profile icons get the system's work badge.

Folders and highlights use the same `IconShape`.

## Widgets

`CoveWidgetHost` is the `AppWidgetHost`. `CoveWidgetHostView` reports a long press anywhere on a
widget, even over its own buttons and lists, then takes the rest of the gesture so the widget can
be dragged. `WidgetSizing` turns a provider's minimum and resize sizes into cells, and tells a
provider the size its content is drawn at: the cell minus the view's padding, in whole dp, sent
only when it changes. `WidgetViews` keeps one view per widget while the Home screen is shown, so a
widget leaving and re-entering the composition (edit mode, far pages, a move) keeps its view
instead of being inflated again. Binding asks the user once through `ACTION_APPWIDGET_BIND`;
configurable widgets then open their own setup screen.

## Badges

`BadgeListener` is a `NotificationListenerService`, active only after the user grants
notification access. It counts notifications per app into `Badges`, which the tiles read: group summaries and ongoing
notifications are skipped, as are channels where badges are turned off. No notification content
is stored.

## Performance

The Apps screen scrolls with most frames under 8 ms on a Pixel 7a (90 Hz). What made the
difference, mostly found by tracing with `atrace`:

- **Accessibility work:** with an accessibility service on, Compose re-sorted every semantics
  node on every scroll frame. Each tile is now one node (`clearAndSetSemantics`), and hidden
  screens are taken out of the semantics tree.
- **No always-on graphics layers** on tiles.
- **`Modifier.Node` gesture handlers** instead of per-tile position callbacks.
- **`AheadPrefetch`** builds three rows ahead of a fling, in idle time between frames, instead of
  the default one.
- **`LabelWarmup`** lays out every label once off the main thread, so a fallback font (emoji,
  another script) isn't loaded inside a scroll frame.
- **Home fades** under the Apps screen instead of being re-blurred every frame.
- **Animations read state in the layout or draw phase** (`graphicsLayer`, `Modifier.layout`,
  `derivedStateOf`), so they don't recompose every frame.

See [BUILDING.md](BUILDING.md#measuring-smoothness) for how to measure.

## Feature IDs

Comments name features by ID (H1, A3, W2 …). [FEATURES.md](FEATURES.md) lists every ID with its
state. Use them in new comments and keep the list current.
