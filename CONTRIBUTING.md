# Contributing to LittleBean

Thank you for helping. A few things are different here because this app is used during pregnancy.

## A counting journal, not a medical app

- LittleBean records counts. It must not give medical advice, raise alerts that tell people what to do, or judge a count (no "slower than usual", no "everything is fine"). Pull requests that add such features won't be accepted: they would make it a medical app, which needs clinical review and a different kind of Play Console account.
- The disclaimer wording sits at the top of `app/src/main/res/values/strings.xml`. Say clearly in your pull request if you change it.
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

Use the bug report template. **Never include real health data** (dates or counts) in an issue.

By contributing, you agree that your contributions are licensed under the [Apache License 2.0](LICENSE).
