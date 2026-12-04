# Contributing to KickyBean

Thank you for helping. A few things are different here because this app touches pregnancy safety.

## Safety comes first

- All safety wording sits in one block of `app/src/main/res/values/strings.xml`. **Don't change it, or the safety rules (week 28, the two-hour limit, the call sheet), without saying so clearly in your pull request.** Those changes need review by a midwife or obstetrician before release.
- The app must never reassure. It shows the time ten took and how that compares to the user's usual. It never says "everything is fine".
- Keep the app offline. Pull requests that add network access, analytics, ads or tracking won't be accepted.

## Getting set up

```bash
./gradlew fetchFonts        # downloads Chillax from Fontshare (never commit these files)
./gradlew assembleDebug testDebugUnitTest lintDebug
```

See the [README](README.md) for why the font isn't in the repository.

## Pull requests

1. Open an issue first for anything larger than a small fix, so we can agree on the approach.
2. Keep changes focused. Match the existing style: Kotlin, Jetpack Compose, and the design tokens in `ui/theme`.
3. Add or update unit tests for anything in `domain/` or `data/`.
4. Make sure `./gradlew assembleDebug testDebugUnitTest lintDebug` passes.
5. For UI changes, include before-and-after screenshots, and check them at the largest font size.

## Reporting bugs

Use the bug report template. **Never include real health data** (dates, counts, phone numbers) in an issue.

By contributing, you agree that your contributions are licensed under the [Apache License 2.0](LICENSE).
