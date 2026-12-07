# Building and releasing

- [Requirements](#requirements)
- [Build](#build)
- [Install and try it on a phone](#install-and-try-it-on-a-phone)
- [Release signing](#release-signing)
- [Versions and changelogs](#versions-and-changelogs)
- [Publishing a release](#publishing-a-release)
- [Continuous integration](#continuous-integration)
- [Store metadata](#store-metadata)
- [Testing on devices](#testing-on-devices)
- [Measuring smoothness](#measuring-smoothness)

## Requirements

- JDK 17 or later on the path.
- The Android SDK with platform 35 and build tools. Point to it with `sdk.dir` in
  `local.properties` (ignored by git) or the `ANDROID_HOME` environment variable.
- No other tools: the Gradle wrapper downloads Gradle 8.11.1.

## Build

```
./gradlew assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk, shrunk by R8
./gradlew lintDebug         # app/build/reports/lint-results-debug.html
```

The release build turns on R8 code shrinking and resource shrinking. Lint must pass with no
errors; warnings are allowed.

## Install and try it on a phone

```
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open **Cove Home** from the current launcher, or make it the default home app from its settings.
After `adb install -r`, some phones drop Cove Home as the default home app; press Home and pick
Cove Home → **Always** again.

To compare smoothness fairly, build the release APK. Debug builds run without R8 and are much
slower.

## Release signing

Release builds are signed with the key described in `keystore.properties` at the project root,
if that file exists. It is ignored by git, and so are `*.jks` and `*.keystore`.

```
storeFile=release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

`storeFile` is relative to the project root, or an absolute path. Without the file, release builds
are signed with the debug key, which is fine for testing but can't update an install signed with
the real key.

Published releases are signed with the RSA-4096 key whose certificate has this SHA-256 digest:

```
5D:3D:FA:4D:7D:BF:B8:21:95:5F:BB:9C:77:02:B0:FA:24:53:B3:B0:D6:D6:95:8D:14:54:4C:1C:EE:DA:1D:ED
```

Every release must be signed with this key, or it won't install over the previous one.

To make a key:

```
keytool -genkeypair -v -keystore release.jks -alias cove -keyalg RSA -keysize 4096 -validity 10000
```

Keep the keystore and its passwords safe and out of the repository. A lost key means users have to
uninstall to get updates.

## Versions and changelogs

1. Raise `versionCode` (by one) and set `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`, a few lines for users (at
   most 500 characters).
3. Add the version to [CHANGELOG.md](../CHANGELOG.md).
4. Commit, then tag the commit `v<versionName>`, for example `v0.3.0`.

## Publishing a release

With `keystore.properties` in place, on the commit to be tagged:

```
./gradlew clean lintDebug assembleRelease
cp app/build/outputs/apk/release/app-release.apk cove-home-0.3.0.apk
apksigner verify --print-certs cove-home-0.3.0.apk     # SHA-256 digest must match the one above
sha256sum cove-home-0.3.0.apk > SHA256SUMS
```

`apksigner` is in the SDK's `build-tools/<version>/` folder. Then create the tag and the release,
with the version's section of [CHANGELOG.md](../CHANGELOG.md) as its notes:

```
git tag -a v0.3.0 -m "Cove Home 0.3.0" && git push origin v0.3.0
gh release create v0.3.0 cove-home-0.3.0.apk SHA256SUMS --title "Cove Home 0.3.0" --notes-file notes.md
```

## Continuous integration

`.github/workflows/build.yml` runs on every push to `main` and every pull request:

1. JDK 17 (Temurin) and Gradle with caching.
2. `./gradlew lintDebug assembleDebug assembleRelease`.
3. The APKs are uploaded as the `cove-home-apks` artifact of the run.

CI has no signing key, so its release APK is signed with a throwaway debug key. Use it for
testing only.

## Store metadata

`fastlane/metadata/android/en-US/` holds the listing in the layout F-Droid and fastlane read:

| File | What |
|---|---|
| `title.txt` | App name |
| `short_description.txt` | One line, at most 80 characters |
| `full_description.txt` | The long description (simple HTML) |
| `changelogs/<versionCode>.txt` | What's new in each version |
| `images/phoneScreenshots/` | Screenshots, in order of their file names |

The build leaves out Google Play's encrypted dependency block (`dependenciesInfo`), which F-Droid
can't read.

To retake screenshots, use an emulator or a test phone with a neutral layout, not a personal one.
Turn on Android's demo mode so the status bar is clean:

```
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930
adb exec-out screencap -p > shot.png
adb shell am broadcast -a com.android.systemui.demo -e command exit
```

## Testing on devices

Test on at least one phone from Google and one from another maker, since launchers meet the most
differences there (home app defaults, blur, notification panel, widget hosts). Things worth
checking after a change:

- swiping up and down on Home, with short, slow and slanted swipes;
- dragging an app, a folder and a widget, including to another page and into a folder;
- select mode on Home and on the Apps screen;
- rotating, if *Rotate to landscape mode* is on;
- TalkBack on: every tile reads its name, and the long-press actions are offered.

On some phones `adb shell input` taps and swipes are blocked until you allow them. On Xiaomi
phones, for example, turn on **USB debugging (Security settings)** in developer options.

To check the UI from a script, read `adb shell uiautomator dump`, where Compose text and content
descriptions appear, rather than guessing coordinates.

## Measuring smoothness

The emulator draws with a software renderer, so measure on a real phone.

1. Install the release build and compile it ahead of time, as an installed app would be:

   ```
   adb shell cmd package compile -m speed -f app.cove.home
   adb shell am force-stop app.cove.home
   adb shell input keyevent HOME
   ```

2. Reset the frame counters, do the gesture a few times, then read them:

   ```
   adb shell dumpsys gfxinfo app.cove.home reset
   adb shell input swipe 540 1900 540 600 120     # a fling on the Apps screen
   adb shell dumpsys gfxinfo app.cove.home
   ```

   Look at *Janky frames* and the 90th/99th percentiles against the frame budget (16.7 ms at
   60 Hz, 11.1 ms at 90 Hz, 8.3 ms at 120 Hz).

3. For where the time goes, record a trace and look at Cove Home's `Choreographer#doFrame`
   slices:

   ```
   adb shell atrace --async_start -b 32768 -a app.cove.home gfx view input sched
   # … do the gesture …
   adb shell atrace --async_stop -z > trace.raw
   ```

   Open it in [Perfetto](https://ui.perfetto.dev). Filter by Cove Home's process, because other
   apps also write frames into the trace.

`adb shell input swipe` waits for the app between moves. During a stall the final position can
land far from the last move, and the gesture looks shorter than it was. Use swipes of a few
hundred milliseconds or more when testing gestures.
