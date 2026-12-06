# Settings

Open settings in any of these ways:

- long-press an empty spot on the Home screen, then **Settings** in the toolbar;
- on the Apps screen, **⋮ → Settings**;
- from Android's own settings: **Apps → Default apps → Home app**, then the gear next to Cove
  Home (on phones that show it).

Settings are listed here in the order they appear. Changes apply straight away.

![Settings](../fastlane/metadata/android/en-US/images/phoneScreenshots/7.jpg)

## Make Cove Home your home app

A card at the top, shown only while another app is the default home app. **Set as default** asks
Android to make Cove Home the default. Until you do, the Home button opens your old launcher.

## Look

### App size on Home and Apps screens

A slider with five steps, from 80% to 120% of the normal icon size. Default: the middle step
(100%). The preview above it shows the result.

### Show app labels on Home screen

Shows app names under icons on the Home screen. Default: **on**. Apps screen labels are always
shown.

### Show labels for widgets

Shows each widget's name under it. Default: **off**.

### App icon shape

![Icon shape](../fastlane/metadata/android/en-US/images/phoneScreenshots/8.jpg)

Every app icon, folder and highlight uses the same outline.

- **Square**, **Rounded**, **Squircle** and **Circle** presets.
- **Corner roundness**: a slider in eleven steps, from square to circle.

Default: **Squircle**. Icons that are already a filled square or circle are stretched to fill the
shape; icons that are just a logo sit on a white plate.

## Layout

### Home screen layout

- **Home and Apps screens** (default): apps live on the Apps screen; the Home screen holds the
  ones you put there.
- **Home screen only**: every app is on the Home screen and there is no Apps screen. Swiping up
  opens search. See the [user guide](USER_GUIDE.md#home-screen-only-mode).

The settings marked *Home and Apps screens only* below are hidden in Home screen only mode.

### Home screen grid

**4×5**, **4×6**, **5×5** or **5×6** (columns × rows), picked from a picture of each. Default:
**4×6**. Items move to fit when the grid changes. The favourites row has as many slots as the
grid has columns.

### Apps screen grid

*Home and Apps screens only.* **4**, **5** or **6** columns. Default: **4**. The Apps screen
scrolls, so there is no row count.

### Folder grid

The grid of an open folder: **3×3**, **3×4**, **4×4**, **4×5**, **5×5**, **5×6**, **6×6**,
**6×7** or **7×7**. Default: **3×4**. Folders with more apps get more pages.

## Apps screen

### Sort apps

*Home and Apps screens only.*

- **Custom order:** apps stay where you drag them. Switching to it keeps the order on screen.
- **Alphabetical** (default), with two options:
  - **Folders first:** folders come before apps. Default: off.
  - **Case-sensitive:** capitals come before small letters ("Zoom" before "eBay"). Default: off.

Apps inside folders follow the same order.

### Focus search when Apps screen opens

*Home and Apps screens only.* The keyboard comes up, ready to type, every time the Apps screen
opens. Default: **off**.

## Home screen

### Show Apps screen button on Home screen

*Home and Apps screens only.* Puts an **Apps** icon on the Home screen that opens the Apps screen.
Default: **off**. You can move or remove it like any icon.

### Lock Home screen layout

Stops items on the Home screen from being moved, removed or added, and hides those options from
long-press menus. If you try anyway, Cove Home tells you the layout is locked. Default: **off**.

### Add new apps to Home screen

*Home and Apps screens only.* Newly installed apps also get an icon on the Home screen, in the
first free cell. Default: **on**. (In Home screen only mode, new apps always go on the Home
screen.)

### Hide apps on Home and Apps screens

A list of apps with a search box; tick the ones to hide. Hidden apps disappear from the Home
screen, the Apps screen and folders, but search still finds them. The row shows how many are
hidden. (In Home screen only mode it is called *Hide apps on Home screen*.)

## Notifications and behaviour

### App icon badges

The switch turns badges on or off. Default: **on**, but badges need notification access: turning
the switch on takes you to Android's notification access screen if Cove Home doesn't have it yet.
Until then the row says *Allow notification access*.

Tap the row's text to choose the badge style:

- **Number** (default): how many notifications the app has.
- **Dot**: just that it has some.

### Swipe down for notification panel

A downward swipe on the Home screen opens the notification panel. Default: **on**.

### Rotate to landscape mode

Lets the Home and Apps screens turn sideways with the phone. Default: **off**.

## Default home app, backup and about

### Default home app

Shows whether Cove Home is the default home app. Tap to choose a different one.

### Export layout

Saves the Home screen (pages, folders, favourites, the Apps screen's custom order and folders,
and app names you changed) to a JSON file wherever you choose. Widgets are listed but can't be
restored, because their IDs belong to this phone.

### Import layout

Replaces the current layout with one from an exported file. Cove Home tells you how many widgets
need to be added again.

### About Home screen

Cove Home's version.
