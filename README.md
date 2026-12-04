# LittleBean: Baby Kick Counter

A calm, private Android journal for counting your baby's movements. Tap **Bean**, a cut-paper jellybean baby, each time you feel a movement. The app times how long ten movements take and keeps a record of every count.

> [!IMPORTANT]
> **LittleBean is a counting journal, not a medical device, and it doesn't give medical advice.**
> It doesn't monitor your baby or interpret your counts. If you're worried about your baby's movements, contact your midwife or doctor.

## Features

- **Time to ten.** Tap Bean on each movement. The app shows ten footprints, a timer, undo and pause, and a buzz on each tap so you can count with your eyes closed.
- **Typical time.** The median of your last seven completed counts, as plain data on Today and in the chart. The app never judges a count against it.
- **History.** A 14-day chart of minutes to ten, plus every count with the time of each movement.
- **Export PDF.** A PDF of every count, shared only when you choose.
- **Daily reminder.** Morning, afternoon or evening.

## Privacy

Everything stays on your phone. There's no account, no analytics, no ads, and no internet permission. Counts are excluded from cloud backup. Read the [privacy policy](https://thanikaiking.github.io/littlebean/privacy/) and [terms of use](https://thanikaiking.github.io/littlebean/terms/); their sources are [PRIVACY.md](PRIVACY.md) and [TERMS.md](TERMS.md), published to GitHub Pages by `.github/workflows/pages.yml`.

## Building

Requirements: Android Studio (or JDK 21) and the Android SDK. Gradle installs the compile SDK (API 37) automatically.

```bash
git clone https://github.com/ThanikaiKing/littlebean.git
cd littlebean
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
| `app/src/main/java/.../reminders` | The daily reminder. |
| `app/src/main/java/.../ui` | Jetpack Compose screens, the theme, and Bean. |
| `design/` | The design board. Open `design/index.html` in a browser. |
| `docs/` | Product plan, implementation plan and release checklist. |

LittleBean is deliberately a counting journal, not a medical app: no medical advice, alerts or verdicts on a count. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Contributing

Bug reports and pull requests are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) first. Security issues: see [SECURITY.md](SECURITY.md).

## Licence

The source code is licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for third-party components.

The Apache licence doesn't grant rights to the names "LittleBean" and "Baby Kick Counter", the Bean character or the app icon (Apache-2.0, section 6). If you publish your own build, please give it a different name and icon so people don't mistake it for this app.
