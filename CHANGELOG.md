# Changelog

All notable changes to Cove Home. Versions follow `versionName` in `app/build.gradle.kts`; the
store changelog for each version is in `fastlane/metadata/android/en-US/changelogs/`.

## 0.3.1 (2026-12-08)

### Look

- An open folder has the same colour as its tile. A folder in Cove's default grey opened on a
  light panel in the light theme; it now opens on the grey too, with white names.

## 0.3.0 (2026-12-08)

### Apps screen

- *Move to folder* in select mode: pick apps, then a folder already on the Apps screen, and the
  apps move into it.
- Labels in the select-mode bar wrap to a second line instead of being cut off.
- The search bar is always at the top, with ⋮ at its end; tap it to search. When the list scrolls
  under it, it widens into a band across the top. The Personal / Work switch moved under it.
- Dropping an app in the empty space below the last row no longer cancels the drag: an app
  dragged out of a folder joins the list, and in custom order an app goes to the end.
- *Sort* moved from the ⋮ menu to settings (*Sort apps*). Switching to custom order there keeps
  the order on screen, as it did from the menu.

### Settings

- Cove Home checks GitHub once a day for a new version. When there is one, a card at the top of
  settings offers it, and ⋮ on the Apps screen (and Settings in its menu) has a dot. *Check for
  updates* in settings turns this off. This adds the internet permission; the check is the only
  thing that uses it, and it sends nothing about you or your phone.
- Settings are grouped under headings by where they act: *Home screen*, *Apps screen*, *Folders*,
  *App icons*, *General* and *Backup*.
- Icon size and shape moved to a page of their own, *Icon size and shape*, with one preview of
  your Home screen showing both, and *Reset to default*.
- The pictures in the Apps screen grid picker no longer draw a search bar over the last row.

### Look

- *Folder style* in settings: the colour and opacity of every folder without a colour of its own,
  with a preview of a folder closed and open.
- *Apps screen background* in settings: blur strength, tint colour, shade and edge fade, with a
  miniature Apps screen as the preview.
- The chosen colour in colour pickers has a tick, so it shows on blue too.
- Icons in an open folder are the size of the icons on its screen. A folder on the Apps screen
  used the Home screen's size, which is bigger when the Apps screen has more columns. Folder
  grids with many columns shrink the icons so they don't touch.

### Widgets

- Widgets no longer flicker. A widget keeps its view when edit mode opens or closes, when you
  swipe pages away and back, and when it moves, so it isn't rebuilt and lists in it don't reload.
- Widgets keep their size in edit mode: the page there is as tall as the Home page, so the
  widget isn't asked to redraw at a new size and then back again.
- Widgets are told the size they are actually drawn at, and only when it changes. Before, some
  widgets were sent a size slightly larger than their space every time the Home screen redrew,
  and redrew themselves each time.

### Motion

- Apps glide to their new place when others are installed, removed, sorted, cleaned up, or
  moved into and out of folders: on the Apps screen, in open folders, on Home pages and in
  favourites. On the Apps screen apps also fade in and out, and apps added to an open folder fade
  in. A dropped app lands where the finger lets go, without a second move.
- Folders grow out of their tile when they open and shrink back into it when they close, with the
  dim and blur behind them following along.

## 0.2.0 (2026-12-07)

The first public release.

### Home screen

- Pages on a 4×5, 4×6, 5×5 or 5×6 grid, with a favourites row and a page indicator that marks the
  home page.
- Drag and drop with edge paging, folders by dropping one app on another, and App info, Remove
  and Uninstall drop targets.
- Edit mode with page cards (add, delete, reorder, set the home page) and a Wallpaper and style,
  Widgets, Clean up pages and Settings toolbar.
- Widgets with live previews, search, resizing and labels.
- Swipe down for the notification panel; the wallpaper scrolls with the pages.
- Lock the layout, hide apps, rename apps and colour their labels.
- *Home screen only* layout mode.

### Apps screen

- One vertically scrolling grid over the blurred wallpaper, with a darker shade where blur isn't
  available.
- Opens with a short swipe up: it follows the finger over about a third of the screen, and
  slanted thumb swipes count.
- A search button that grows into a search bar across the top, with ⋮ at its end; web and voice
  search hand-off; an option to open with search focused.
- Sort in custom or alphabetical order, with *Folders first* and *Case-sensitive*.
- Folders, clean-up of gaps, dragging apps out to the Home screen, and Personal / Work tabs.

### Selecting several items

- The action bar shows from the start, with actions greyed out until they apply.
- Home screen: Create folder, Remove, Uninstall.
- Apps screen: Add to Home (folders are copied), Create folder, Delete folder (only when nothing
  but folders is picked), Uninstall.
- Uninstall only acts on picked apps that can be uninstalled, never on folders, widgets or
  system apps.

### Look

- Every icon in one shape, from square to circle (squircle by default), with a size slider.
- Folders that preview nine apps, in your colour and opacity.
- Notification badges as numbers or dots.
- Rounded settings cards and bottom dialogs.

### Other

- Layout export and import (JSON), and Android backup of the layout and settings.
- TalkBack actions for every long-press option and page move, and spoken drag feedback.
- Runs on Android 8.0 and later, with no internet permission.

## 0.1.0

Internal test build; not released.
