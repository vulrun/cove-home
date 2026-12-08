# Settings

Open settings in any of these ways:

- long-press an empty spot on the Home screen, then **Settings** in the toolbar;
- on the Apps screen, **⋮ → Settings**;
- from Android's own settings: **Apps → Default apps → Home app**, then the gear next to Cove
  Home (on phones that show it).

Settings are listed here in the order they appear. Changes apply straight away.

![Settings](../fastlane/metadata/android/en-US/images/phoneScreenshots/7.jpg)

## New version available

A card at the very top, shown when GitHub has a newer version of Cove Home than the one you have
(and [Check for updates](#check-for-updates) is on). **Get update** opens the release page in your
browser; download the APK there and install it over this one, and your layout and settings stay.
The **⋮** on the Apps screen, and **Settings** in its menu, have a dot while a new version is waiting.

## Make Cove Home your home app

A card at the top, shown only while another app is the default home app. **Set as default** asks
Android to make Cove Home the default. Until you do, the Home button opens your old launcher.

## Home screen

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

### Show app labels on Home screen

Shows app names under icons on the Home screen. Default: **on**. Apps screen labels are always
shown.

### Show labels for widgets

Shows each widget's name under it. Default: **off**.

### Show Apps screen button on Home screen

*Home and Apps screens only.* Puts an **Apps** icon on the Home screen that opens the Apps screen.
Default: **off**. You can move or remove it like any icon.

### Add new apps to Home screen

*Home and Apps screens only.* Newly installed apps also get an icon on the Home screen, in the
first free cell. Default: **on**. (In Home screen only mode, new apps always go on the Home
screen.)

### Lock Home screen layout

Stops items on the Home screen from being moved, removed or added, and hides those options from
long-press menus. If you try anyway, Cove Home tells you the layout is locked. Default: **off**.

### Swipe down for notification panel

A downward swipe on the Home screen opens the notification panel. Default: **on**.

## Apps screen

In Home screen only mode this group is called *Search screen* and holds only the background.

### Apps screen grid

*Home and Apps screens only.* **4**, **5** or **6** columns. Default: **4**. The Apps screen
scrolls, so there is no row count.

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

### Apps screen background

How the wallpaper looks behind the Apps screen (in Home screen only mode, the search screen). A
preview at the top shows the Apps screen in miniature, with your apps. Android doesn't let a
launcher read the wallpaper picture, so the preview paints a stand-in in your wallpaper's colours.

- **Blur**: how much the wallpaper is blurred, 0% to 100%. Default: **100%**. Some phones can't
  blur behind an app, and battery saver can turn it off; then this is greyed out and the shade is
  drawn darker so labels stay readable.
- **Colour**: the tint over the wallpaper: black (the default) or one of nine deep colours.
- **Shade**: how strong the tint is, 0% to 100%. Default: **25%**.
- **Edge fade**: how much deeper the tint gets at the top and bottom, 0% to 50%. Default: **20%**.
- **Reset to default** puts all four back.

## Folders

### Folder grid

The grid of an open folder: **3×3**, **3×4**, **4×4**, **4×5**, **5×5**, **5×6**, **6×6**,
**6×7** or **7×7**. Default: **3×4**. Folders with more apps get more pages. Icons in an open
folder are the size of the icons on its screen (the Apps screen or the Home screen), and smaller
when the grid has too many columns for that.

### Folder style

The colour and opacity of every folder that you haven't given a colour of its own (with the
palette button in an open folder). A preview at the top shows a folder closed, on the Home screen,
and open.

- **Colour**: Cove's grey (the default) or one of ten colours.
- **Opacity**: a slider from 0% to 100%, in steps of 10%. Default: **100%**.
- **Reset to default** goes back to grey at 100%.

An open folder is in the same colour as its tile, a little more opaque so the app names on it stay
readable.

A folder with its own colour keeps it; choose **Default** in its colour dialog to make it follow
this style again.

## App icons

### Icon size and shape

![Icon shape](../fastlane/metadata/android/en-US/images/phoneScreenshots/8.jpg)

How big app icons are and the outline they share. A preview at the top shows two rows of the Home
screen, with your apps and a folder, at the size and in the shape you are choosing. The row on the
main page shows the current size and shape.

- **Size**: a slider with five steps, from 80% to 120% of the normal icon size, on the Home and
  Apps screens. Default: **100%**.
- **Shape**: every app icon, folder and highlight uses the same outline. Pick a **Square**,
  **Rounded**, **Squircle** or **Circle** preset, or set **Corner roundness**, a slider in eleven
  steps from square to circle. Default: **Squircle**. Icons that are already a filled square or
  circle are stretched to fill the shape; icons that are just a logo sit on a white plate.
- **Reset to default** goes back to 100% and Squircle.

### App icon badges

The switch turns badges on or off. Default: **on**, but badges need notification access: turning
the switch on takes you to Android's notification access screen if Cove Home doesn't have it yet.
Until then the row says *Allow notification access*.

Tap the row's text to choose the badge style:

- **Number** (default): how many notifications the app has.
- **Dot**: just that it has some.

### Hide apps on Home and Apps screens

A list of apps with a search box; tick the ones to hide. Hidden apps disappear from the Home
screen, the Apps screen and folders, but search still finds them. The row shows how many are
hidden. (In Home screen only mode it is called *Hide apps on Home screen*.)

## General

### Default home app

Shows whether Cove Home is the default home app. Tap to choose a different one.

### Rotate to landscape mode

Lets the Home and Apps screens turn sideways with the phone. Default: **off**.

### Check for updates

Once a day, asks GitHub for the latest version of Cove Home, so the
[New version available](#new-version-available) card and the dot on **⋮** can tell you about it.
Only the version number is fetched; nothing about you or your phone is sent (see
[Privacy](../PRIVACY.md#update-check)). Default: **on**.

## Backup

### Export layout

Saves the Home screen (pages, folders, favourites, the Apps screen's custom order and folders,
and app names you changed) to a JSON file wherever you choose. Widgets are listed but can't be
restored, because their IDs belong to this phone.

### Import layout

Replaces the current layout with one from an exported file. Cove Home tells you how many widgets
need to be added again.

## About Home screen

Cove Home's version.
