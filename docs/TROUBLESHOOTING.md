# Troubleshooting

- [The Home button still opens my old launcher](#the-home-button-still-opens-my-old-launcher)
- [How do I go back to my old launcher?](#how-do-i-go-back-to-my-old-launcher)
- [Swiping up doesn't open the Apps screen](#swiping-up-doesnt-open-the-apps-screen)
- [The Apps screen isn't blurred](#the-apps-screen-isnt-blurred)
- [Badges don't show](#badges-dont-show)
- [Swiping down doesn't open the notifications](#swiping-down-doesnt-open-the-notifications)
- [I can't move or remove anything on the Home screen](#i-cant-move-or-remove-anything-on-the-home-screen)
- [An app is missing](#an-app-is-missing)
- [There is no Uninstall option for an app](#there-is-no-uninstall-option-for-an-app)
- [A widget won't add](#a-widget-wont-add)
- [Widgets are missing after importing a layout](#widgets-are-missing-after-importing-a-layout)
- [Recents, the back gesture or app-opening animations look different](#recents-the-back-gesture-or-app-opening-animations-look-different)
- [Reporting a problem](#reporting-a-problem)

## The Home button still opens my old launcher

Cove Home isn't the default home app yet. Open Cove Home's settings and tap **Set as default**
(or **Default home app**), then choose Cove Home.

Some phones forget the choice when Cove Home is updated, or ask again later. Choose Cove Home and
**Always** if Android shows the home app chooser.

## How do I go back to my old launcher?

In Cove Home's settings, tap **Default home app** and pick the other launcher. Or use Android's
settings: **Apps → Default apps → Home app** (the exact names vary by phone). Your Cove Home
layout is kept, so you can switch back any time.

## Swiping up doesn't open the Apps screen

- Start the swipe above the gesture bar. A swipe from the very bottom edge belongs to Android (it
  goes Home or opens recents).
- Swipe more up than sideways. A mostly sideways swipe changes page instead.
- In **Home screen only** mode there is no Apps screen; swiping up opens search. See
  [Home screen layout](SETTINGS.md#home-screen-layout).
- Swiping does nothing while a folder is open, in edit mode or while selecting. Press Back first.

## The Apps screen isn't blurred

Cove Home blurs the wallpaper with Android's window blur, which needs Android 12 or later and a
phone that supports it. Android also turns it off:

- in battery saver mode;
- when **Allow window-level blurs** is off in developer options;
- on phones whose maker has disabled it.

Without blur, Cove Home uses a darker shade behind the Apps screen, so it stays readable. The blur
comes back by itself when Android allows it again.

## Badges don't show

1. Check that **App icon badges** is on in Cove Home's settings.
2. If the row says *Allow notification access*, tap the switch and allow Cove Home in the screen
   Android opens.
3. Some phones take notification access away after an update or with aggressive battery
   settings. Turn it on again in Android's settings: **Notifications → Device & app
   notifications** or **Special app access → Notification access** (names vary).

Badges count the notifications an app is showing. Ongoing notifications (music, navigation,
downloads) don't count, and neither do notification categories where the app or you turned
badges off in Android's notification settings.

## Swiping down doesn't open the notifications

- Check **Swipe down for notification panel** in settings.
- Start the swipe on the Home screen itself, not on a widget that scrolls.
- Android has no public way for apps to open the notification panel, so Cove Home asks the
  status bar directly. A few phones block this; there, swipe down from the top edge instead.

## I can't move or remove anything on the Home screen

The layout is locked. Turn off **Lock Home screen layout** in settings.

## An app is missing

- It may be hidden: settings → **Hide apps on Home and Apps screens**. Search still finds hidden
  apps.
- Work apps are on the **Work** tab of the Apps screen. If the work profile is paused, its apps
  can't be opened until you turn it back on.
- Only apps with a launcher icon are listed, as in any launcher.

## There is no Uninstall option for an app

System apps that came with the phone can't be uninstalled by a launcher. Use **App info**, where
Android may let you disable the app or uninstall its updates.

Folders and widgets are never uninstalled; **Uninstall** in select mode only acts on the apps you
picked.

## A widget won't add

- If Cove Home says *permission to create widgets was not given*, add the widget again and tap
  **Create** (or **Allow**) when Android asks.
- If it says there is no space, make room on the page, use another page, or pick a smaller
  widget. Cove Home places new widgets on the page you are on.

## Widgets are missing after importing a layout

That's expected. A widget belongs to the phone and launcher it was made on, so an exported layout
can't bring it back. Cove Home tells you how many widgets to add again after an import.

## Recents, the back gesture or app-opening animations look different

The recents screen, gesture navigation and the animation of an app opening from its icon belong
to the launcher that came with your phone. Android doesn't let a downloaded launcher replace them,
so they stay as they were. Cove Home opens apps with a clip-reveal animation instead.

## Reporting a problem

Open an issue at <https://github.com/vulrun/cove-home/issues> with:

- your phone model and Android version;
- Cove Home's version (settings → **About Home screen**);
- what you did, what you expected, and what happened instead;
- a screenshot or screen recording if you can.
