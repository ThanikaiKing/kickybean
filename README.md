# KickyBean: Baby Kick Counter

A calm, private Android app for counting your baby's movements each day, from week 28. Tap **Bean**, a cut-paper jellybean baby, each time you feel a movement. The app times how long ten movements take and, over a few days, learns your baby's usual pattern.

> [!IMPORTANT]
> **KickyBean is a counting aid, not a medical device, and not medical advice.**
> If your baby's movements slow down, stop, or change in pattern, call your maternity unit or midwife straight away, day or night. Don't wait to finish a count, and don't wait until tomorrow.

## Features

- **Time to ten.** Tap Bean on each movement. The app shows ten footprints, a timer, undo and pause, and a buzz on each tap so you can count with your eyes closed.
- **Your usual.** The median of your last seven completed counts, shown beside each new one.
- **Two-hour safety check.** If ten movements haven't been felt within two hours, the app asks you to call your maternity unit. This works even when the app is in the background.
- **"Movements feel different?"** Opens the call sheet at any time, with your unit's number ready to dial.
- **History.** A 14-day chart of minutes to ten, plus every count with the time of each movement.
- **Share with my midwife.** A PDF of every count, shared only when you choose.
- **Daily reminder.** Morning, afternoon or evening.

## Privacy

Everything stays on your phone. There's no account, no analytics, no ads, and no internet permission. Counts are excluded from cloud backup. Read the [privacy policy](https://thanikaiking.github.io/kickybean/privacy/) and [terms of use](https://thanikaiking.github.io/kickybean/terms/); their sources are [PRIVACY.md](PRIVACY.md) and [TERMS.md](TERMS.md), published to GitHub Pages by `.github/workflows/pages.yml`.

## Building

Requirements: Android Studio (or JDK 21) and the Android SDK. Gradle installs the compile SDK (API 37) automatically.

```bash
git clone https://github.com/ThanikaiKing/kickybean.git
cd kickybean
./gradlew fetchFonts      # one-time: downloads the Chillax font from Fontshare
./gradlew assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest
```

### Why the font isn't in the repository

The app's typeface is [Chillax](https://www.fontshare.com/fonts/chillax) by the Indian Type Foundry, licensed under the ITF Free Font License. That licence allows apps to embed the font, but it forbids redistributing the font files, including through public repositories. `./gradlew fetchFonts` downloads your own copy straight from Fontshare into `app/src/main/res/font/`, which is gitignored. Please don't commit those files. The build stops with instructions if they're missing.

## Project layout

| Path | What's there |
| --- | --- |
| `app/src/main/java/.../domain` | The counting rules: a pure, unit-tested state machine. |
| `app/src/main/java/.../data` | Room database and DataStore settings. |
| `app/src/main/java/.../reminders` | Daily reminder and two-hour alarms. |
| `app/src/main/java/.../ui` | Jetpack Compose screens, the theme, and Bean. |
| `design/` | The design board. Open `design/index.html` in a browser. |
| `docs/` | Product plan, implementation plan and release checklist. |

All safety wording lives together in `app/src/main/res/values/strings.xml`. Changes to it need review by a midwife or obstetrician (see [CONTRIBUTING.md](CONTRIBUTING.md)).

## Contributing

Bug reports and pull requests are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) first. Security issues: see [SECURITY.md](SECURITY.md).

## Licence

The source code is licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for third-party components.

The Apache licence doesn't grant rights to the names "KickyBean" and "Baby Kick Counter", the Bean character or the app icon (Apache-2.0, section 6). If you publish your own build, please give it a different name and icon so people don't mistake it for this app.
