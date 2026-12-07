# Features

Feature IDs used in code comments (H1, A3, W2 …) are listed here with their state. For how to
use them, see the [user guide](USER_GUIDE.md).

| Mark | Meaning |
|---|---|
| ✅ | Done |
| 🔜 | Planned |
| ⚠️ | Needs a permission or role the user grants |
| ⛔ | Not possible for a downloadable app (needs a system or privileged app) |

## Home screen

| ID | Feature | State |
|---|---|---|
| H1 | Paged home screen with page indicator; the home page shows a house | ✅ |
| H2 | Home screen grid (4×5, 4×6, 5×5, 5×6), picked from pictures of each grid; items re-flow on change | ✅ |
| H3 | Choose the default (home) page | ✅ |
| H4 | Add, delete and reorder pages in edit mode | ✅ |
| H5 | Clean up pages (fill gaps, drop empty pages) | ✅ |
| H6 | Drag and drop, folder on drop, edge paging, App info / Remove / Uninstall targets | ✅ |
| H7 | Multi-select on Home: create folder, remove, uninstall (apps only); on the Apps screen: add to Home (folders as copies), create folder, move to folder (apps only, into a folder already on the Apps screen), delete folder (only when nothing but folders is picked), uninstall (apps only). The bar shows from the start, greyed out until an action applies | ✅ |
| H8 | Lock Home screen layout | ✅ |
| H9 | Layout mode: Home and Apps screens, or Home screen only | ✅ |
| H10 | Add new apps to Home screen | ✅ |
| H11 | Rotate to landscape | ✅ |
| H12 | App size slider, on the *Icon size and shape* page with a live preview; label switches | ✅ |
| H12b | App icon shape: square, rounded, squircle or circle presets and a roundness slider, on the *Icon size and shape* page with a live preview; folders and highlights follow it | ✅ |
| H13 | Custom app label and label colour | ✅ |
| H14 | Hide apps | ✅ |
| H15 | Apps button | ✅ |
| H16 | Search bar on Home | 🔜 |
| H17 | Own feed page | 🔜 |
| H19 | Stickers | 🔜 |
| H20 | Free placement | 🔜 |
| H21 | Swipe down for notification panel | ✅ |
| H22 | Swipe up for search | ✅ |
| H23 | Edit-mode toolbar: Wallpaper and style, Widgets, Clean up pages, Settings | ✅ |
| H24 | Wallpaper scrolls with the pages | ✅ |
| H25 | Home button closes everything and returns to the home page | ✅ |

## Favourites (dock)

| ID | Feature | State |
|---|---|---|
| F1 | Favourites row | ✅ |
| F2 | Add to favourites | ✅ |
| F3 | Second favourites row | 🔜 |

## Apps screen

| ID | Feature | State |
|---|---|---|
| A1 | Vertically scrolling Apps screen over the blurred, shaded wallpaper (darker shade where blur is unavailable). A short swipe up on Home opens it: it follows the finger over about a third of the screen, and a slanted thumb swipe counts | ✅ |
| A2 | Apps screen grid: 4, 5 or 6 columns | ✅ |
| A3 | Sort: custom or A–Z; A–Z can put folders first and be case-sensitive, and apps inside folders follow it | ✅ |
| A4 | Clean up gaps | ✅ |
| A5 | Folders on the Apps screen | ✅ |
| A6 | Drag an app out to Home | ✅ |
| A7 | Personal / Work tabs, under the search bar | ✅ |
| A8 | Private space | 🔜 |
| A10 | Locate app | ✅ |
| A12 | Apps screen background: blur strength, shade colour, shade and edge fade, with a live preview in settings | ✅ |
| A11 | Search bar across the top with ⋮ at its end, a capsule that widens into a band across the whole top once the list scrolls under it; tap it to search; option to open the Apps screen with search focused | ✅ |

## Folders

| ID | Feature | State |
|---|---|---|
| D1 | Create folder | ✅ |
| D2 | Open folder (paged grid); it grows out of its tile and shrinks back into it | ✅ |
| D3 | Folder name, named after the apps' category when they share one | ✅ |
| D4 | Folder colour and opacity | ✅ |
| D5 | Folder grid | ✅ |
| D6 | Add apps to folder | ✅ |
| D7 | Large folder tile | 🔜 |
| D8 | Pop-up folder | 🔜 |
| D9 | Locked folders (launcher-level) | 🔜 |
| D10 | Delete folder | ✅ |
| D11 | Default folder style: the colour and opacity of folders that have none of their own, with a live preview in settings | ✅ |

## Long-press menu

| ID | Feature | State |
|---|---|---|
| Q1–Q5, Q7–Q10, Q12 | Select, Add to Home, Add to favourites, App info, Uninstall, Remove, Edit name, Folder name, Locate, Widget settings | ✅ |
| Q6 | Disable app | ⛔ (App info instead) |
| Q11 | Widget stacks | 🔜 |
| Q13 | App shortcuts | 🔜 ⚠️ default home |
| Q14 | Notifications in the menu | 🔜 ⚠️ notification access |

## Widgets

| ID | Feature | State |
|---|---|---|
| W1 | Widget list with live previews and search | ✅ |
| W2 | Add and bind (system consent once) | ✅ ⚠️ |
| W3 | Resize | ✅ |
| W4 | Pin requests from apps | 🔜 ⚠️ default home |
| W5 | Stacked widgets | 🔜 |
| W8 | Widget labels | ✅ |
| W11 | Space checks | ✅ |

## Badges and search

| ID | Feature | State |
|---|---|---|
| N1 | Icon badges, number or dot | ✅ ⚠️ notification access |
| N2 | Notification preview in the menu | 🔜 |
| S1 | App search by name: the name's start first, then word starts, then anywhere (from two letters); accents ignored | ✅ |
| S4 | Web search hand-off, voice search | ✅ |
| S2, S3, S5–S8 | Settings, contacts, files, history, suggestions | 🔜 |

## Motion

| ID | Feature | State |
|---|---|---|
| M1 | Items glide to their new place when apps are installed or removed, sorted, cleaned up, or moved into and out of folders: on the Apps screen, in open folders, on Home pages and in favourites. On the Apps screen apps also fade in and out; in an open folder, added apps fade in. A dropped or resized item lands in place without moving | ✅ |

## Not possible for a downloadable launcher

Recents screen, gesture navigation and remote app-launch animations belong to the system's
recents provider, so they stay with the phone's own launcher. Cove Home opens apps with a
clip-reveal animation instead.

## Backup and accessibility

| ID | Feature | State |
|---|---|---|
| B1 | Layout export and import (JSON), Android Auto Backup | ✅ |
| — | TalkBack actions for every long-press option and page moves; spoken drag feedback | ✅ |

## Updates

| ID | Feature | State |
|---|---|---|
| U1 | Daily check for a new release on GitHub, shown as a card at the top of settings and a dot on the Apps screen's ⋮; can be turned off | ✅ |
