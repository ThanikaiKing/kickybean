# Baby Kick Counter: product and build plan

An Android app (Kotlin, Jetpack Compose, Material 3) that helps a pregnant person count their baby's movements each day using the **time to 10** method, with **Bean**, a cut-paper jellybean baby, as the mascot and the counting button itself.

> [!IMPORTANT]
> **Since version 1.1 (LittleBean), the app is a counting journal, not a medical app.** Google Play rejected 1.0 because its health features count as Medical, which only organization developer accounts may publish. Version 1.1 removed the two-hour check, the call sheet and the maternity unit's number, and the "slower/quicker than your usual" verdicts. Where this plan describes those features, it records the original design, not the current app.

Design board: [`design/index.html`](../design/index.html). Open it in a browser. The counting screen on it works.

---

## 1. Principles

1. **One big tap.** While counting, the whole job is "tap Bean when baby moves". Everything else waits.
2. **Calm, never alarming, never silent.** Bean stays gentle, but when the count shows a warning sign the app says plainly: *call your maternity unit now*.
3. **The app is an aid, not a diagnosis.** It never says "everything is fine". It shows the time ten took and how that compares to the user's own usual.
4. **Offline and private.** All data stays on the phone. No account, no analytics on health data.

### Safety rules (must be reviewed by a midwife or obstetrician before release)

- Counting is suggested from **week 28**.
- If ten movements haven't been felt within **two hours**, the call sheet opens: "Call your maternity unit now."
- A "Movements feel different?" link on Today opens the same sheet at any time. Guidance in several countries (the NHS, for example) is to call **as soon as** movements change and not wait for a count. The copy must make that clear.
- "Call maternity unit" uses `Intent.ACTION_DIAL` with the number saved at setup, so no phone permission is needed. If no number is saved, the button reads "Call your maternity unit" and opens the dialer empty.
- Play Store: complete the Health apps declaration and show the disclaimer at onboarding and in About.

---

## 2. Features

### MVP (v1.0)
| Area | What it does |
| --- | --- |
| Onboarding | Welcome (Bean says hello), then setup: due date, maternity unit phone, a daily reminder slot (morning, afternoon or evening). Every step can be skipped except accepting the disclaimer. |
| Today | Gestational week and day (from due date), **Start counting**, last count, your usual (median of the last 7 completed counts), reminder time, and "Movements feel different?" |
| Counting | Tap Bean on each movement. A count of N of 10 and ten footprints that fill. A timer, **Undo last** and **Pause/Resume**. Bean kicks on each tap and you get a haptic tick. The count stops at 10. |
| Ten reached | "Ten movements in 17 minutes", compared with your usual. An optional "How did they feel?" (strong, gentle, like usual), then **Save count** or **Discard** (with undo). |
| Two hours | At 2:00:00 with fewer than ten, the call sheet appears. If the app is in the background, a notification fires at the same moment. |
| History | A 14-day bar chart of minutes to ten with a dashed "usual" line, plus a list of sessions. Tap a session for its detail (each movement's time). |
| Settings | Due date, maternity unit number, daily reminder (on/off and time), buzz on each tap, **Share with my midwife** (PDF), and About counting and safety. |
| Reminders | A daily notification at the chosen time: "Bean's ready when baby is." |

### Later
- CSV export, and a backup to the user's own Drive.
- Twins mode (two counters).
- Wear OS tile: tap the watch to count.
- A dark "night" theme (derived from the tokens below, not inverted).
- Localisation, with the safety copy reviewed per region.

---

## 3. Screens and navigation

```
Onboarding (first launch only)
  Welcome ─▶ Setup ─▶ Today

Bottom bar: Today · History · Settings
  Today ─▶ Counting ─▶ Ten reached ─▶ Today
               └──(2 h, < 10)──▶ Call sheet
  Today ─▶ "Movements feel different?" ─▶ Call sheet
  History ─▶ Session detail
  Settings ─▶ About counting and safety
```

Counting is a full-screen destination, so the bottom bar is hidden while counting. The call sheet is a `ModalBottomSheet`.

### States every data region draws
| Region | Loading | Empty | Error |
| --- | --- | --- | --- |
| History | Skeleton in the chart's and rows' shape | Sleepy Bean: "No counts yet", plus Start counting | Shouldn't happen (local DB). Log it and show "Couldn't open your history" with Retry |
| Today, last count | Placeholder line | "Your first count shows here" | Same as History |
| Export | Spinner in the button | n/a | "The PDF wasn't saved. Your phone may be low on space." and Try again |

---

## 4. Counting rules

- The **session starts on the first tap**, not when the screen opens, so the user can open the screen and wait.
- **Accidental double taps:** ignore a tap within **1 second** of the previous one (a setting, default on).
- **Undo** removes the last movement. If the count drops back to 0, the timer keeps running from the first tap.
- **Pause** stops the clock. Paused time is excluded from "time to ten" and from the two-hour limit.
- **Elapsed time is computed from timestamps, never from a ticking counter**, so it survives process death and screen-off. A session in progress is stored in the database as soon as it starts.
- **The two-hour check** runs from the ViewModel while the app is in the foreground. In the background, an `AlarmManager.setAndAllowWhileIdle` alarm at `start + 2h + pausedMs` posts the notification. It is cancelled when the session ends.
- **Your usual** is the median duration of the last 7 completed sessions, and it's shown only once 3 or more exist.

---

## 5. Data

**Room** (`kicks.db`)

```kotlin
@Entity data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Instant,
    val endedAt: Instant?,          // null while in progress
    val pausedMs: Long = 0,
    val pausedAt: Instant? = null,  // non-null while paused
    val target: Int = 10,
    val outcome: Outcome,           // IN_PROGRESS, COMPLETED, TIMED_OUT, DISCARDED
    val feel: Feel? = null,         // STRONG, GENTLE, USUAL
    val note: String? = null,
)

@Entity(foreignKeys = [ForeignKey(Session::class, ["id"], ["sessionId"], onDelete = CASCADE)],
        indices = [Index("sessionId")])
data class Movement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val at: Instant,
)
```

**Proto or Preferences DataStore**: `dueDate: LocalDate?`, `unitPhone: String?`, `reminderEnabled`, `reminderTime: LocalTime`, `hapticsOn`, `doubleTapGuardOn`, `onboarded`, `disclaimerAcceptedAt`.

Exclude the DB from cloud backup in `data_extraction_rules.xml` / `backup_rules.xml` until the user opts in.

---

## 6. Architecture

Single activity, Compose, MVVM with unidirectional state.

```
com.phoenixdev.kickybean
├── MainActivity.kt
├── KickApp.kt                     // Application, DI root
├── data/
│   ├── db/ (KickDatabase, SessionDao, Converters)
│   ├── prefs/ (SettingsRepository on DataStore)
│   └── SessionRepository.kt
├── domain/
│   ├── CountSession.kt            // pure state machine: start, tap, undo, pause, resume, finish, timeout
│   ├── Usual.kt                   // median of last 7
│   └── Gestation.kt               // week and day from due date
├── ui/
│   ├── theme/ (Color.kt, Type.kt, Shape.kt, Theme.kt, Paper.kt)
│   ├── bean/ (Bean.kt, BeanPose.kt, BeanPaths.kt)
│   ├── components/ (CardStockButton, Pills, FootprintProgress, PaperSurface, MinutesChart)
│   ├── onboarding/ · today/ · counting/ · history/ · settings/ · safety/
│   └── nav/AppNavHost.kt
├── reminders/ (ReminderScheduler, ReminderReceiver, TwoHourReceiver)
└── export/ (PdfExporter with android.graphics.pdf.PdfDocument, shared through FileProvider)
```

- `CountSession` is plain Kotlin with no Android types, so it's unit-tested with a fake clock.
- Each screen has a `UiState` data class and a `ViewModel` that exposes a `StateFlow`.
- Keep DI manual (an `AppContainer` in `KickApp`) unless the app grows; Hilt is optional.

### Dependencies to add to `gradle/libs.versions.toml`
`androidx.navigation:navigation-compose`, `androidx.room:room-runtime` + `room-ktx` + KSP compiler, `androidx.datastore:datastore-preferences`, `androidx.lifecycle:lifecycle-viewmodel-compose` + `lifecycle-runtime-compose`, `androidx.core:core-splashscreen`. Permissions: `POST_NOTIFICATIONS` (API 33+, requested when the reminder is switched on), `RECEIVE_BOOT_COMPLETED` (to reschedule reminders).

---

## 7. Design system, in Compose terms

Theme: **Hum** (cut paper: cream, grained stock, torn edges, light from the top left), plus Bean's blush. Each colour has one job.

| Token | OKLCH (board) | Compose `Color` | Job |
| --- | --- | --- | --- |
| Paper | 97% 0.012 95 | `0xFFF7F5EC` | Screen ground |
| Paper2 | 94.5% 0.018 95 | `0xFFF0EDE0` | Wells, bottom bar, tap pad |
| Paper3 | 91% 0.022 95 | `0xFFE6E1D1` | Skeletons, hover |
| Card | 98.8% 0.007 95 | `0xFFFCFBF6` | Sheets, inputs, secondary buttons |
| Rule | 87% 0.016 95 | `0xFFD7D4C9` | Hairlines |
| Edge | 83% 0.04 88 | `0xFFD2C6AA` | Card-stock lip under secondary buttons, empty footprints |
| Ink | 20% 0.014 255 | `0xFF12161C` | Text, chosen pill, the count |
| Ink2 | 29% 0.014 255 | `0xFF272C32` | Secondary text |
| Muted | 47% 0.014 255 | `0xFF565B63` | Captions, field borders |
| Pear | 87% 0.175 96 | `0xFFF7D21A` | **The** primary action, active tab |
| PearDeep | 72% 0.16 92 | `0xFFC9A000` | Primary button lip, "usual" line |
| Coral | 70% 0.2 22 | `0xFFFF5E63` | **Only** "Call maternity unit" (cheeks at 45%) |
| MintDeep | 48% 0.12 155 | `0xFF00713E` | Progress: filled feet, chart bars, switches |
| Blue | 50% 0.17 250 | `0xFF0064BE` | Text links, focus ring |
| Blush | 86% 0.06 45 | `0xFFF4C5B1` | Bean's body |
| BlushHi | 91% 0.045 55 | `0xFFFADAC6` | Bean's top-left highlight |
| BlushDeep | 76% 0.085 40 | `0xFFE09F88` | Bean's arms and feet |
| Error | 52% 0.19 27 | `0xFFBE2323` | Error text and borders |

Map to `lightColorScheme(primary = Pear, onPrimary = Ink, background = Paper, surface = Card, surfaceVariant = Paper2, outline = Muted, outlineVariant = Rule, error = Error, …)` and keep the extra roles (Coral, Mint, Blush, Edge) in a `KickColors` `CompositionLocal`.

**Type:** Chillax (Indian Type Foundry, free from Fontshare) in two weights, 500 and 600, bundled in `res/font`. Confirm the licence permits app embedding before release; the fallback is the system's rounded sans.

| Role | Size | Weight |
| --- | --- | --- |
| The count | 88sp, tabular figures (`fontFeatureSettings = "tnum"`), tracking −0.04em | 600 |
| Screen head | 28sp, line height 1.08, tracking −0.03em | 600 |
| Title / timer | 23sp | 600 |
| Body | 16sp, never smaller, line height 1.5 | 500 |
| Label / caption | 14sp, sentence case, never tracked caps | 500 |

**Shape:** screen sheets 32dp, cards 24dp, buttons 16dp, inputs 14dp, pills fully round. Nothing is square.

**Card-stock buttons:** 56dp tall with a solid 5dp lip below in a darker shade (PearDeep on primary, Edge on secondary). Pressing moves the button down 4dp and the lip shrinks to 1dp, so it feels like pressing card. Implement it with `MutableInteractionSource.collectIsPressedAsState()` and `Modifier.offset` plus a `drawBehind` lip.

**Paper:** a tiled, pre-rendered grain PNG (about 180px, alpha ≤ 0.12) drawn over surfaces with `Modifier.drawWithCache`. Torn edges use a seeded-noise `GenericShape` on the hill under Bean and on the history chart band.

**Motion:** Bean's kick (a spring, `dampingRatio = 0.5`) is the one playful motion. Everything else uses 120–220ms ease-out. If `Settings.Global.ANIMATOR_DURATION_SCALE` is `0`, skip the kick and change only the count.

---

## 8. Bean

- **Build:** one Compose `ImageVector` set, translated from the SVG `<symbol id="bean">` in `design/index.html` (viewBox 200 × 220). Parts: body (kidney path), highlight, curl, two feet, two arm pairs (down / up), three eye sets (open, happy, closed), three mouths (smile, open, small), and "z z" for sleepy.
- **Poses** (`enum class BeanPose { Idle, KickLeft, KickRight, Cheer, Sleepy, Calm }`):
  - Idle: Today, Welcome
  - Kick (alternating feet): every tap while counting
  - Cheer: ten reached
  - Sleepy: empty history
  - Calm: the call sheet. Never sad, never worried.
- **Kick:** the foot group rotates ±55° about the hip (110, 172) / (90, 172), springs back after about 300ms, and a haptic `HapticFeedbackType.LongPress` (or `VibrationEffect.EFFECT_TICK`) fires with it.
- **Paper look:** a soft drop shadow down and to the right (light from the top left) and a lighter highlight at the top left. On API 33+, an optional `RuntimeShader` adds the rough-cut edge; below that, the plain path is fine.
- **Accessibility:** Bean is decorative everywhere except the counting button, whose label is "Count a movement, 7 of 10".
- **App icon:** Bean's face on Pear, as an adaptive icon with a monochrome layer.

---

## 9. Accessibility

- The tap target is the whole Bean pad (about 260dp). Every other control is at least 48dp.
- TalkBack announces "N of 10" after each tap through a polite live region.
- All text meets 4.5:1 contrast on its surface; Ink on Pear and on Coral both pass.
- Supports font scaling to 200%. The count shrinks with `autoSize`, and the layout scrolls rather than clips.
- Nothing relies on colour alone: the feet fill **and** the number changes.

---

## 10. Testing

- **Unit:** the `CountSession` state machine (tap, undo, pause, resume, debounce, timeout at 2h minus paused time, process-death restore), `Usual` median, and `Gestation` week maths around the due date.
- **Room:** DAO tests with an in-memory DB.
- **Compose UI:** counting flow to ten, the call sheet at timeout (with an injected clock), onboarding skip paths, TalkBack labels.
- **Manual:** reminder delivery under Doze, notification permission denied, and DST changes for the reminder time.

---

## 11. Milestones

| # | Milestone | Done when |
| --- | --- | --- |
| 1 | Theme and Bean | `ui/theme` holds the tokens above, Chillax is bundled, and Bean renders all poses in a preview |
| 2 | Counting | Tap, undo, pause and stop at 10 work against Room, and a count survives process death |
| 3 | Today and History | The last count, your usual, the chart and the list come from real data, with all states drawn |
| 4 | Onboarding and Settings | Due date, unit number, reminder and haptics are stored in DataStore, and reminders fire |
| 5 | Safety and export | The two-hour sheet and notification, the "feel different" path, and the PDF share work |
| 6 | Release prep | Accessibility pass, clinician review of all safety copy, Play health declaration, icon, store listing |
