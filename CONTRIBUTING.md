# Contributing to Cove Home

Thanks for helping. Bug reports, testing on phones we don't have, documentation fixes and code are
all welcome.

## The clean-room rule

Cove Home is an independent launcher with a familiar look. It must stay free of anything taken
from another launcher. Do not add:

- code, decompiled or otherwise, from another launcher or a phone maker's apps;
- images, icons, animations, fonts or sounds copied from them;
- their names, trademarks or wording in the UI, store listing or package names.

Matching how something *behaves*, or a general design language (rounded cards, a blurred
background), is fine. Write it yourself, with your own values, and if you're unsure, ask in an
issue first. Pull requests that break this rule can't be accepted.

## Reporting bugs and asking for features

- Search [the issues](https://github.com/vulrun/cove-home/issues) first.
- For a bug, include your phone model, Android version, Cove Home's version (settings → **About
  Home screen**), the steps, what you expected and what happened. Screenshots or a screen
  recording help a lot.
- For a feature, describe what you want to do, not only the control you imagine. Check
  [docs/FEATURES.md](docs/FEATURES.md); it may already be planned, or impossible for a downloaded
  launcher.
- For a security problem, see [SECURITY.md](SECURITY.md) instead of opening an issue.

## Making a change

1. For anything bigger than a small fix, open an issue first so we can agree on the approach.
2. Fork the repository and branch from `main`.
3. Make the change. Build, lint and try it on a phone (see [docs/BUILDING.md](docs/BUILDING.md)).
4. Open a pull request that says what changed, why, and how you tested it (phones and Android
   versions). CI must pass.

### Code

- Kotlin, official code style (`kotlin.code.style=official`), Jetpack Compose for UI.
- Read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) first. In short: change the layout only
  through `LayoutRepository.edit`, keep UI state in `LauncherViewModel`/`LauncherUi`, and put
  shared controls in `ui/common`.
- Comments explain *why*, not what. Name features by their ID from
  [docs/FEATURES.md](docs/FEATURES.md) (for example `// A3: …`), and update that list when you add
  or finish one.
- User-facing text is plain, short English, written in place or in `ui/Strings.kt`. Translations
  aren't set up yet.
- Only public Android APIs. No new permissions without a clear reason in the pull request; never
  the internet permission.
- No new libraries without discussion. The app is small on purpose.

### Keep it smooth

The launcher is on screen more than any other app, so frame time matters. When you touch
anything that draws while scrolling or animating:

- read fast-changing state in the layout or draw phase (`Modifier.layout`, `graphicsLayer { }`,
  `derivedStateOf`), not in composition;
- give each tile one semantics node, and keep hidden screens out of the semantics tree;
- prefer `Modifier.Node` gesture handlers to per-tile callbacks that run every frame;
- measure on a real phone with a release build before and after
  ([how](docs/BUILDING.md#measuring-smoothness)), and put the numbers in the pull request.

### Accessibility

Every action reachable by long press or drag must also be reachable with TalkBack, as a custom
action. Tiles read their name; announce what a gesture did when it isn't visible.

### Commits

Write commit messages in the imperative ("Add folder colour picker"), with a short body saying
why when it isn't obvious.

## Licence

By contributing, you agree that your contributions are licensed under the
[Apache License 2.0](LICENSE), like the rest of the project.
