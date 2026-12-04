# Releasing to Google Play

## 1. One-time: create the upload key

Play App Signing holds the real app signing key. You sign uploads with an **upload key** that you keep yourself. Keep the keystore outside the repository and back it up somewhere safe; if it's lost, Play support can reset it, but that takes time.

```bash
keytool -genkeypair -v -keystore ~/keys/kickybean-upload.jks -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

Then create `keystore.properties` in the project root. It's gitignored, so never force-add it.

```properties
storeFile=C:/Users/you/keys/kickybean-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

In CI, set the `KICK_KEYSTORE_FILE`, `KICK_KEYSTORE_PASSWORD`, `KICK_KEY_ALIAS` and `KICK_KEY_PASSWORD` environment variables instead. Without either, release builds come out unsigned.

## 2. Each release

1. Bump `versionCode` (by one each time) and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters or fewer).
3. Make sure the fonts are present (`./gradlew fetchFonts`), then build and test:
   ```bash
   ./gradlew clean testDebugUnitTest lintRelease bundleRelease
   ```
   Upload with `python scripts/play_publish.py --sa <service-account.json> --track internal` (add `--dry-run` first). Use `--track alpha` for closed testing; while the app is still a draft, Play only accepts `--status draft` there. After a rejection, Play refuses edits that would go straight to review: add `--no-review`, then send the changes from the Publishing overview page in Play Console.
4. Install a release build on a real phone and do a full count to ten before promoting it. R8 shrinking only runs in release builds.
5. Tag the commit: `git tag v1.0 && git push origin v1.0`.

## 3. Play Console checklist (first release)

- [ ] **Not a medical app.** No medical advice, alerts or verdicts have crept in (see CONTRIBUTING.md). Play Console only lets organization accounts publish apps with Medical health features, and this app is published from a personal account.
- [ ] **Testing requirement.** New personal developer accounts must run a closed test with at least 12 testers for 14 days before applying for production. Check the current rule in Play Console.
- [ ] **Privacy policy URL:** `https://thanikaiking.github.io/littlebean/privacy/` (terms: `/terms/`). Edit `PRIVACY.md` or `TERMS.md`; the Pages workflow republishes on push to main. The app's About screen links to both pages (`AboutScreen.kt`).
- [ ] **Data safety:** no data collected, no data shared. The app has no internet permission. Data stays on the device and the user can delete it by uninstalling.
- [ ] **Health apps declaration** (App content): must not tick a Medical category. The first submission ticked "Reproductive and sexual health" (Medical) and was rejected, because Medical health apps need an organization account.
- [ ] **Ads:** none. **Target audience:** 18 and over. **Content rating:** complete the questionnaire (no objectionable content).
- [ ] **Category:** Parenting.
- [ ] **Store listing:** copy is in `fastlane/metadata/android/en-US/`. Add at least two phone screenshots, a 512×512 icon and a 1024×500 feature graphic.
- [ ] **App name:** the listing title is "LittleBean: Baby Kick Counter". The launcher name is "LittleBean" (`app_name` in `strings.xml`); the listing title adds "Baby Kick Counter" so people searching for it find the app.

## 4. Manual tests that unit tests can't cover

- [ ] Daily reminder fires, and survives a reboot.
- [ ] Reminder time is right after a clock change (daylight saving).
- [ ] Force-close the app mid-count, then reopen it: the count is still there.
- [ ] Largest font size and display size: every screen scrolls rather than clips.
- [ ] TalkBack: Bean announces "Count a movement, N of 10".
