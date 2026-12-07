# Privacy

Cove Home does not collect, send or share any data. It has no analytics, no ads, no crash
reporting and no accounts. Its only use of the internet is the update check described below.

## What stays on your phone

| Data | Why | Where |
|---|---|---|
| Your layout: pages, icons, folders, widgets, custom names and label colours | To show your Home and Apps screens | Cove Home's private storage |
| Your settings | To remember your choices | Cove Home's private storage |
| The list of installed apps | A launcher has to list them; read from Android when needed | Memory only |
| Notification counts per app (if you allow notification access) | For icon badges | Memory only; no notification content is read into storage |

## When data leaves Cove Home

Only when you ask for it, and only to places Android or you choose:

- **Export layout** writes your layout to a file in the place you pick.
- **Android backup:** if backup is on in your phone's settings, Android includes Cove Home's
  layout and settings in its backup and in phone-to-phone transfer. This is handled by Android and
  your backup provider, not by Cove Home.
- **Web search:** "Search the web for …" hands your text to your phone's web search app or
  browser. **Voice search** uses your phone's speech recogniser. Those apps' own privacy policies
  apply.
- **Opening apps, App info, Uninstall and the wallpaper picker** hand over to Android or the app
  concerned.

## Update check

Once a day, Cove Home asks GitHub for the version number of its latest release, so it can tell
you when a new one is out. The request carries nothing about you or your phone: no identifiers,
no list of apps, no settings. Like any website, GitHub sees your IP address; GitHub's privacy
statement applies. **Get update** opens the release page in your browser; Cove Home never
downloads or installs anything itself. Turn the check off with **Settings → Check for updates**.

## Permissions

| Permission | Use |
|---|---|
| `QUERY_ALL_PACKAGES` | To list every installed app |
| `REQUEST_DELETE_PACKAGES` | To start an uninstall; Android asks you to confirm |
| `EXPAND_STATUS_BAR` | To open the notification panel when you swipe down |
| `VIBRATE` | Long-press feedback |
| `INTERNET` | The daily update check, if it is on |
| Notification access (optional, you grant it) | To count notifications for badges |

## Questions

Open an issue at <https://github.com/vulrun/cove-home/issues>.
