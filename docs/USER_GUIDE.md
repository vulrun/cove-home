# Cove Home user guide

This guide covers everything Cove Home does and how to use it. For each setting on its own, see
[SETTINGS.md](SETTINGS.md); for problems, see [TROUBLESHOOTING.md](TROUBLESHOOTING.md).

- [Getting started](#getting-started)
- [Gestures at a glance](#gestures-at-a-glance)
- [Home screen](#home-screen)
- [Apps screen](#apps-screen)
- [Search](#search)
- [Folders](#folders)
- [The long-press menu](#the-long-press-menu)
- [Drag and drop](#drag-and-drop)
- [Selecting several items](#selecting-several-items)
- [Edit mode and pages](#edit-mode-and-pages)
- [Widgets](#widgets)
- [Notification badges](#notification-badges)
- [Personalising apps](#personalising-apps)
- [Home screen only mode](#home-screen-only-mode)
- [Backing up your layout](#backing-up-your-layout)
- [Accessibility](#accessibility)

## Getting started

1. Install Cove Home (see the [README](../README.md#install)).
2. Open **Cove Home** from your current launcher. It works as a normal app, so you can look around
   before switching.
3. To make it your home screen, open its settings (long-press an empty spot, then **Settings**;
   or **⋮ → Settings** on the Apps screen) and tap **Set as default** on the card at the top, or
   **Default home app** further down. Android asks you to confirm.

On first start Cove Home builds a starting layout from the apps on your phone:

- the favourites row gets your phone, messaging, browser and camera apps;
- the first page gets a **Google** folder (only if at least two Google apps are installed), the
  Play Store, your gallery and Settings.

Apps it can't find are skipped, so the layout works on any phone. Every other app is on the Apps
screen.

![Home screen](../fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg)

## Gestures at a glance

| Where | Gesture | What happens |
|---|---|---|
| Home | Swipe up | Opens the Apps screen (in [Home screen only mode](#home-screen-only-mode), search) |
| Home | Swipe down | Opens the notification panel (can be turned off) |
| Home | Swipe left or right | Changes page |
| Home | Long-press empty space | Edit mode |
| Any icon, folder or widget | Tap | Opens it |
| Any icon, folder or widget | Long press | The long-press menu; keep holding and move to drag |
| A widget | Long press, then let go without moving | Resize handles |
| Apps screen | Swipe down at the top of the list | Closes the Apps screen |
| Anywhere | Back | Closes whatever is on top: menu, dialog, folder, search, Apps screen, edit mode |
| Anywhere | Home button | Closes everything and goes to your home page |

The swipe up is forgiving: a short, relaxed swipe is enough, and a slanted thumb swipe counts as
long as it moves more up than sideways. The Apps screen follows your finger and is fully open
after about a third of the screen.

## Home screen

The Home screen is a set of pages, each a grid of cells (4×6 by default; see
[Home screen grid](SETTINGS.md#home-screen-grid)). Below the pages are the page indicator and the
**favourites row**, which stays the same on every page.

- **Page indicator:** one dot per page; your home page shows a small house.
- **Favourites row:** as many slots as the grid has columns. Put an app or folder there by
  dragging it in, or with **Add to favourites** in its long-press menu.
- **Wallpaper:** scrolls a little as you change page, if the wallpaper is wider than the screen.
- **Home button:** pressing Home while Cove Home is open closes any folder, menu or the Apps
  screen and goes back to your home page.

Change the wallpaper from edit mode (**Wallpaper and style**); it opens the phone's own wallpaper
picker.

## Apps screen

![Apps screen](../fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg)

The Apps screen lists every app on one vertically scrolling grid over the blurred wallpaper. On
phones that can't blur behind a window (see [Troubleshooting](TROUBLESHOOTING.md#the-apps-screen-isnt-blurred)),
it uses a darker shade instead. Set the blur, tint and shade in
[Apps screen background](SETTINGS.md#apps-screen-background).

Open it by swiping up on Home, or with the Apps button if you
[turned it on](SETTINGS.md#show-apps-screen-button-on-home-screen). Close it with Back, the Home
button, or by pulling down when the list is at the top.

At the top is the **search bar**, with the **⋮** menu at its end. When you scroll the list, the
bar widens into a band across the top of the screen.

| ⋮ menu item | What it does |
|---|---|
| Select | Starts [selecting several items](#selecting-several-items) |
| Clean up pages | Removes gaps between apps (custom order only) |
| Settings | Opens Cove Home's settings |

**Sorting.** Choose the order in settings, under [Sort apps](SETTINGS.md#sort-apps).
*Alphabetical* (the default) sorts by name, ignoring case unless you turn on *Case-sensitive*
(then capitals come first: "Zoom" before "eBay"). *Folders first* puts folders before apps. Apps
inside folders follow the same order. *Custom order* keeps apps where you drag them; when you
switch to it, it starts from the order on screen.

**Work apps.** If your phone has a work profile, a **Personal / Work** switch appears under the
search bar. Work apps have their own tab.

**New apps** go onto the Apps screen, and onto the Home screen as well if
[Add new apps to Home screen](SETTINGS.md#add-new-apps-to-home-screen) is on.

## Search

![Search](../fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg)

Tap the search bar at the top of the Apps screen. A back arrow appears at its start, and the
microphone before ⋮. To have the keyboard come up every time the Apps screen opens, turn on
[Focus search when Apps screen opens](SETTINGS.md#focus-search-when-apps-screen-opens).

How apps are matched:

1. names that **start** with what you typed come first;
2. then names with a **word** that starts with it ("ma" finds "Google Maps");
3. then, from two letters on, names that contain it **anywhere**.

Accents are ignored, so "cafe" finds "Café". Apps you [hid](#personalising-apps) still show up in
search, so you can always open them.

Below the results, **Search the web for "…"** hands your text to the phone's web search app (or
the browser). The microphone button starts voice search, where the phone has it. Long-press a
result for its menu, including **Locate app**, which closes search and scrolls the Apps screen to
the app, with a short pulse so you can spot it.

## Folders

![An open folder](../fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpg)

**Make a folder** by dragging one app onto another, on the Home screen or the Apps screen, or by
selecting two or more apps and choosing **Create folder**. A new folder is named after its apps'
category (for example *Games*) when they share one, otherwise *Folder*.

**Open a folder** by tapping it. At the top of an open folder:

- the **palette** button sets its colour and opacity (folders you don't colour follow
  [Folder style](SETTINGS.md#folder-style));
- tap the **name** to rename it;
- the **+** button adds apps from a list.

A folder's tile previews up to nine apps. An open folder shows a grid you can set in
[Folder grid](SETTINGS.md#folder-grid), with more pages if it holds more apps.

**Take an app out** by dragging it out of the open folder. On the Apps screen you can drop it on
an empty cell or anywhere below the last row; below the last row it goes at the end of the list
in custom order. A folder left with one app turns back into that app.

**Delete a folder** from its long-press menu, or select folders and choose **Delete folder**.
Cove Home asks first. Its apps are not uninstalled:

- on the Home screen, they stay on the Apps screen (in Home screen only mode, they move onto the
  Home screen);
- on the Apps screen, they move out of the folder into the grid.

## The long-press menu

![Long-press menu](../fastlane/metadata/android/en-US/images/phoneScreenshots/5.jpg)

Long-press anything to open its menu. Which items appear depends on what and where it is:

| Item | Apps on Home | Folders on Home | Widgets | Apps on the Apps screen | Folders on the Apps screen | Search results |
|---|---|---|---|---|---|---|
| Select | ✓ | ✓ | | ✓ | ✓ | |
| Add to Home | | | | ✓ | | ✓ |
| Add to favourites | ✓ (on a page) | ✓ (on a page) | | ✓ | | |
| Edit name | ✓ | | | ✓ | | |
| Edit folder name, Folder colour | | ✓ | | | ✓ | |
| Locate app (shows it on the Apps screen) | ✓ | | | | | ✓ |
| App info | ✓ | | ✓ | ✓ | | ✓ |
| Settings (the widget's own) | | | ✓ if it has any | | | |
| Uninstall | ✓ | | | ✓ | | ✓ |
| Remove | ✓ | | ✓ | | | |
| Delete folder | | ✓ | | | ✓ | |

*Select* is not offered for apps inside a folder, *Uninstall* not for system apps, and *Locate
app* not in Home screen only mode.

When the [layout is locked](SETTINGS.md#lock-home-screen-layout), items that would change the Home
screen (Add to Home, Add to favourites, Remove, Delete folder on Home) are left out.

*Remove* takes the icon or widget off the Home screen; the app stays installed and on the Apps
screen. *Uninstall* asks Android to uninstall the app, and Android asks you to confirm.

## Drag and drop

Long-press an item and, without letting go, move your finger. The menu closes and the item
follows your finger.

- **On the Home screen**, the item lands in the nearest free cell. Hold it over the centre of an
  app to make a folder, or over a folder to add to it. Hold it at the left or right edge to move
  to the next page.
- **At the top of the screen** are drop targets: *App info*, *Remove* and *Uninstall*, depending
  on the item.
- **From the Apps screen**, drag an app to the strip at the top ("Drag here to add to Home
  screen") to place it on the Home screen.
- **On the Apps screen** in custom order, drop an app or folder anywhere to move it. In
  alphabetical order, apps stay in order, but you can still drop one app onto another to make a
  folder, or drag apps out of folders.

If there is no room on a page, Cove Home says so and the item goes back.

## Selecting several items

Choose **Select** from a long-press menu, or from ⋮ on the Apps screen. Tap items to tick them;
the bar at the bottom shows what you can do. Actions that don't apply to what you picked yet are
greyed out.

| Action | Home screen | Apps screen | Available when |
|---|---|---|---|
| Add to Home | | ✓ | Any app or folder is picked (folders are copied) |
| Create folder | ✓ | ✓ | Two or more apps are picked, and no folders |
| Move to folder | | ✓ | Apps are picked, no folders, and the Apps screen has a folder |
| Delete folder | | ✓ | Only folders are picked |
| Remove | ✓ | | Anything is picked |
| Uninstall | ✓ | ✓ | A picked app can be uninstalled (folders, widgets and system apps never are) |

**Move to folder** lists the Apps screen's folders; tap one to move the picked apps into it, after
the apps already there. **Cancel** goes back to your selection. In custom order, the apps leave
gaps where they were; **Clean up pages** in ⋮ removes them.

Back or ✕ ends selection.

## Edit mode and pages

![Edit mode](../fastlane/metadata/android/en-US/images/phoneScreenshots/6.jpg)

Long-press an empty spot on the Home screen. The pages shrink into cards you can swipe through.

- **Home page:** tap the house above a card to make it the page the Home button returns to.
- **Delete a page:** tap the bin above its card (there when you have more than one page). Cove
  Home asks first. Everything on the page is removed from the Home screen; apps stay installed.
- **Add a page:** swipe to the last card and tap **+**.
- **Reorder pages:** long-press a card and drag it left or right.
- **Open a page:** tap its card.

The toolbar at the bottom:

| Button | What it does |
|---|---|
| Wallpaper and style | Opens the phone's wallpaper picker |
| Widgets | Opens the [widget list](#widgets) |
| Clean up pages | Moves items to fill empty cells and removes empty pages (asks first) |
| Settings | Opens Cove Home's settings |

Back or Home leaves edit mode.

## Widgets

1. Enter edit mode and tap **Widgets**.
2. The list shows each app's widgets with live previews and their size in cells. Use the search
   box to find one.
3. Tap a widget, then **Add**. The first time, Android asks whether Cove Home may create widgets.
   Some widgets then show their own setup screen.

The widget goes onto the current page if it fits. Cove Home checks for space first and tells you
if there isn't any.

- **Resize:** long-press the widget and let go without moving it. Drag the handles, then tap
  elsewhere or press Back.
- **Move:** long-press and drag, like an icon.
- **Widget settings:** long-press, then **Settings**, if the widget has any.
- **Labels:** turn on [Show labels for widgets](SETTINGS.md#show-labels-for-widgets) to name each
  widget under it.

## Notification badges

Badges show how many notifications an app has, as a number or a dot.

1. In settings, turn on **App icon badges**.
2. Android opens the notification access screen. Allow **Cove Home**.
3. Tap **App icon badges** to choose **Number** or **Dot**.

Cove Home only counts notifications. It doesn't keep or send them anywhere; see
[PRIVACY.md](../PRIVACY.md).

## Personalising apps

- **Rename an app:** long-press it, **Edit name**. You can also pick a **label colour**. The name
  is used on both the Home and Apps screens, and in search. Clear the name to go back to the app's
  own.
- **Hide apps:** settings → **Hide apps on Home and Apps screens**. Hidden apps disappear from the
  Home screen, the Apps screen and folders, but search still finds them. They stay installed.
- **Icon size and shape:** settings → **Icon size and shape**: the size slider, and the shape
  (Square, Rounded, Squircle, Circle, or the roundness slider). The preview updates as you move
  them.
- **Lock the layout:** settings → **Lock Home screen layout** stops items from being moved,
  removed or added on the Home screen.

## Home screen only mode

Settings → **Home screen layout** → **Home screen only** puts every app on the Home screen, with
no Apps screen.

- Swiping up opens a search screen that lists every app A–Z until you type.
- New apps go onto the Home screen.
- Deleting a folder moves its apps onto the Home screen.
- The Apps screen settings (grid, sort, focus search, Apps button, add new apps) are hidden.

Switch back with **Home and Apps screens**.

## Backing up your layout

- **Export layout** (settings) saves your Home screen to a JSON file wherever you choose.
- **Import layout** replaces your Home screen with one from such a file. Widgets can't be
  restored this way, because their IDs belong to the phone they were made on, so Cove Home tells
  you how many to add again.
- **Android backup:** your layout and settings are included in Android's own backup and phone-to-
  phone transfer, where the phone has them turned on.

## Accessibility

- Every icon, folder and widget is one item for TalkBack, read with its name (and, for folders,
  how many apps they hold).
- Everything in a long-press menu is also offered as a TalkBack action, so you don't need to
  long-press.
- In edit mode, page cards have *Move page left*, *Move page right* and *Set as default page*
  actions.
- Dragging, creating folders and adding or removing pages are spoken aloud.
