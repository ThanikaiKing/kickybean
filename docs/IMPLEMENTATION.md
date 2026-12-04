# Implementation plan

How `docs/PLAN.md` and the Hallmark board (`design/index.html`) become the v1.0 app. Work runs in the PLAN.md milestone order; each phase ends with a green `./gradlew assembleDebug`.

## 0. Build fixes and dependencies

- The scaffold does not build as committed: `core-ktx 1.19.0` needs compileSdk 37, which isn't installed. Pin `core-ktx` to **1.17.0** (compileSdk 36.1 stays).
- Add to `libs.versions.toml`: KSP **2.3.x** (works with AGP 9 built-in Kotlin), Room **2.8.5** (runtime, ktx, compiler), Navigation Compose **2.10.x**, DataStore Preferences **1.3.0**, Lifecycle ViewModel/Runtime Compose + Process **2.10.0**, Core SplashScreen **1.2.0**, kotlinx-coroutines-test for unit tests.
- Room schema export to `app/schemas`.

## 1. Theme and Bean (milestone 1)

| File | Content |
| --- | --- |
| `ui/theme/Color.kt` | All PLAN.md §7 tokens, plus Hill (`0xFFD6EACC`) and Scrim (Ink at 32%) from the board |
| `ui/theme/Theme.kt` | `lightColorScheme` mapping from §7, `KickColors` CompositionLocal (Coral, Mint, Blush, Edge, …). Light only, no dynamic colour |
| `ui/theme/Type.kt` | Chillax 500/600 from `res/font` (official TTFs, unmodified per the FFL). Count 88sp tnum, head 28sp, title 23sp, body 16sp, label 14sp |
| `ui/theme/Shape.kt` | 32 / 24 / 16 / 14dp, pills fully round |
| `ui/theme/Paper.kt` | Seeded noise tile (180px, alpha ≤ 0.12) generated once into an `ImageShader`; `Modifier.paper()`; `TornEdgeShape` from the board's polygon |
| `ui/bean/*` | Bean drawn on a `Canvas` from the board's SVG symbol (viewBox 200×220) via `PathParser`. Poses Idle, KickLeft, KickRight, Cheer, Sleepy, Calm. Kick = foot group rotating ±50° about the hip with a `dampingRatio = 0.5` spring. Paper shadow down-right |
| `ui/components/*` | `CardStockButton` (Primary/Secondary/Loud, 56dp + 5dp lip that collapses on press), `TextLinkButton`, `Pills`, `FootprintProgress`, `KickSwitch`, `AppBar`, icons as `ImageVector`s from the board's `<symbol>`s |

## 2. Counting (milestone 2)

- `domain/CountSession.kt`: pure state machine (`tap`, `undo`, `pause`, `resume`, `activeMs`, `isTimedOut`) on `Instant`s. Session starts on the first tap; 1s double-tap guard; a tap while paused resumes; stops at 10; elapsed always from timestamps.
- Room `kicks.db`: `SessionEntity`, `MovementEntity` (cascade), `Converters`, `SessionDao`. `SessionRepository` writes the session on the first tap and every movement/undo/pause immediately, so a count survives process death.
- Reaching ten marks the session `COMPLETED` at once (a backed-out ten is never lost). **Save** stores the optional feel; **Discard** sets `DISCARDED` and Today offers Undo.
- `CountingViewModel` restores the in-progress session, ticks the clock from timestamps, and checks the 2h limit in the foreground. `TwoHourAlarm` (`AlarmManager.setAndAllowWhileIdle` at `start + 2h + pausedMs`) is scheduled on start/resume and cancelled on pause/finish.
- Haptics through `Vibrator` (click per tap, heavy click at ten), gated by the "Buzz on each tap" setting. Kick skipped when animator scale is 0.

## 3. Today and History (milestone 3)

- `domain/Usual.kt` (median of last 7 completed, shown from 3), `domain/Gestation.kt` (280 − days to due date).
- Today: week/day, Bean on the torn hill, Start/Continue counting, well (last count, your usual, reminder), "Movements feel different?" → call sheet. Discard-undo snackbar.
- History: 14-day bar chart (latest completed count per day, today in Ink, dashed PearDeep usual line) drawn on `Canvas`, session list, and Loading / Empty (sleepy Bean) / Error (Retry) states. Session detail lists each movement's time and offset.

## 4. Onboarding and Settings (milestone 4)

- `SettingsRepository` on Preferences DataStore with every PLAN.md §5 key.
- Onboarding: Welcome (Bean says hello) → Setup (due date picker, unit phone, reminder pills Morning 09:00 / Afternoon 14:00 / Evening 19:30, disclaimer checkbox). Everything but the disclaimer is optional.
- Settings rows: due date, maternity unit, daily reminder (switch + time picker), buzz on each tap, ignore double taps, Share with my midwife, About counting and safety.
- `ReminderScheduler` + `ReminderReceiver` (daily alarm, rescheduled after it fires), `BootReceiver` (boot, update, time and timezone changes). `POST_NOTIFICATIONS` requested when a reminder is switched on.

## 5. Safety and export (milestone 5)

- `CallSheet` (`ModalBottomSheet`, calm Bean, Coral button, `ACTION_DIAL`, empty dialer if no number) in two variants: two-hour timeout and "feel different".
- `TwoHourReceiver` marks the session `TIMED_OUT` and posts a high-priority notification when the app isn't in the foreground; tapping it opens the call sheet.
- Export screen: `PdfExporter` (`android.graphics.pdf.PdfDocument`) writes a table of every count to cache, shared through `FileProvider`. Spinner while busy; the board's error state with Try again.
- About counting and safety screen with the disclaimer.

## 6. Release-prep items done in code

- Adaptive icon (Bean's face on Pear) with a monochrome layer; splash screen on Pear.
- DB excluded from backup in `backup_rules.xml` / `data_extraction_rules.xml`.
- TalkBack: the tap pad reads "Count a movement, 7 of 10"; a polite live region announces "N of 10". Screens scroll at 200% font scale.
- Unit tests: `CountSession`, `Usual`, `Gestation`.

Out of scope here (needs people, not code): clinician review of the safety copy, the Play health declaration, store listing.
