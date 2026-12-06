# Changelog

All notable changes to Cove Home. Versions follow `versionName` in `app/build.gradle.kts`; the
store changelog for each version is in `fastlane/metadata/android/en-US/changelogs/`.

## 0.2.0 (2026-12-06)

The first public source release.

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
