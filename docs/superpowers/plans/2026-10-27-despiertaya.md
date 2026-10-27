# DespiertaYa Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (chosen by the owner) to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** An offline Android alarm clock that only stops after a math/photo challenge and an awake check.

**Architecture:** Single `:app` module split into `ui / data / alarm / challenge / stats`. Pure logic
(trigger time, holidays, escalation, math, photo comparison, streak, stats) has no Android imports and
is developed test-first in a local JVM harness, then compiled for Android by GitHub Actions.

**Tech Stack:** Kotlin 2.4 (AGP 9 built-in Kotlin), Jetpack Compose (BOM), Material 3, Room + KSP,
DataStore, CameraX, AboutLibraries, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-10-27-despiertaya-design.md`

## Global Constraints

- minSdk 26; compileSdk/targetSdk 37; Gradle wrapper committed; JDK 21 in CI.
- No INTERNET permission, no analytics/ads/Firebase/crash reporting, no device identifiers.
- Only Apache-2.0 / MIT / BSD dependencies. No third-party sounds, fonts, images or icons.
- Every user-facing string in `values/strings.xml` (EN) and `values-es/strings.xml` (ES).
- Code, comments and commit messages in English; commits without attribution trailers.
- Flashing never above 3 flashes/s (hard cap 2.0 Hz); touch targets ≥ 48 dp; text contrast ≥ 4.5:1.
- `.gitignore`: `local.properties`, `*.jks`, `*.keystore`, build outputs.

## Review Focus

1. Device rebooted / time zone or clock changed while alarms are set → alarms are rescheduled to the
   right wall-clock time (tests: `NextTriggerCalculatorTest.zoneChange*`, `dstGap*`).
2. Photo challenge impossible (camera permission revoked, reference deleted, no camera) → falls back
   to math so the alarm can always be stopped (test: `ChallengeRulesTest.photoFallsBackToMath*`).
3. Custom sound file deleted or permission lost → falls back to the built-in siren
   (manual check with a deleted file; code path guarded by try/catch).
4. Escalation at maximum level → flash frequency still ≤ 2.0 Hz (test: `EscalationTest.flashNeverExceedsSafeLimit`).
5. Several alarms on the same day, one failed → that day breaks the streak
   (test: `StreakCalculatorTest.failedSessionSameDayBreaksStreak`).

---

### Stage 1 — Foundations (Task 1)

**Files:** `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`,
`gradle/wrapper/*`, `gradlew*`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`,
`app/src/main/res/values{,-es}/strings.xml`, `app/src/main/java/com/despiertaya/app/{App,MainActivity}.kt`,
`ui/theme/*`, `.github/workflows/build.yml`, `.gitignore`.

- [ ] Generate the Gradle wrapper (9.6.x, with `distributionSha256Sum`).
- [ ] Skeleton app with Compose theme (dark, red accent) and localized placeholder screen.
- [ ] Workflow: triggers `push` (main, `claude/**`), `workflow_dispatch`; JDK 21; install
      `platforms;android-37`; restore cached debug keystore; `./gradlew testDebugUnitTest assembleDebug`;
      fail if merged manifest contains `android.permission.INTERNET`; upload `app-debug.apk`.
- [ ] Push and iterate until the run is green and the artifact exists. Commit.

### Stage 2 — Alarms (Tasks 2–6)

**Task 2: Holidays (TDD)** — `alarm/holiday/SpanishHolidays.kt`
- Produces: `object SpanishHolidays { val FIXED: List<MonthDay>; fun easterSunday(year: Int): LocalDate; fun goodFriday(year: Int): LocalDate; fun isHoliday(date: LocalDate): Boolean; fun holidaysOf(year: Int): Set<LocalDate> }`
- Tests: Good Friday 2019-04-19, 2024-03-29, 2025-04-18, 2026-04-03, 2027-03-26, 2028-04-14, 2030-04-19, 2038-04-23; all 9 fixed dates are holidays; 2026-04-02 (Maundy Thursday) is not.

**Task 3: Next trigger (TDD)** — `alarm/NextTriggerCalculator.kt`
- Produces: `data class NextTrigger(val at: ZonedDateTime, val skippedHoliday: LocalDate?)`;
  `object NextTriggerCalculator { fun next(hour: Int, minute: Int, days: Set<DayOfWeek>, skipHolidays: Boolean, now: ZonedDateTime, isHoliday: (LocalDate) -> Boolean = SpanishHolidays::isHoliday): NextTrigger? }`
- Tests: one-shot later today / tomorrow when passed; equal minute → tomorrow; weekday repeat skips weekend;
  holiday skipped and reported (2026-12-08 Tuesday → Wednesday 9th); Good Friday skipped; DST gap
  (Europe/Madrid 2026-03-29 02:30 → 03:30); zone change (same wall clock in America/New_York).

**Task 4: Escalation (TDD)** — `alarm/Escalation.kt`
- Produces: `object Escalation { const val MAX_LEVEL = 5; const val MAX_FLASH_HZ = 2.0; fun level(elapsedMs: Long, enabled: Boolean): Int; fun flashHz(level: Int): Double; fun toneTempo(level: Int): Float; fun tonePitch(level: Int): Float; fun vibrationPattern(level: Int): LongArray }`
- Tests: level 0 at start, 1 after 60 s, capped at 5, 0 when disabled; `flashNeverExceedsSafeLimit` for levels 0..100; patterns get shorter gaps.

**Task 5: Data + scheduling** — `data/db/*`, `data/*Repository.kt`, `data/SettingsRepository.kt`,
`alarm/AlarmScheduler.kt`, `alarm/receivers/*`, manifest receivers.
- Room entities from the spec; `AlarmScheduler.rescheduleAll()`, `scheduleTest(alarmId: Long?)`,
  `cancel(alarmId)`; request codes: alarm id, test = `Int.MAX_VALUE - 1`.

**Task 6: Ringing** — `alarm/RingingService.kt`, `alarm/RingingState.kt`, `alarm/sound/{ToneSynth,BuiltInSound,AlarmSoundPlayer}.kt`,
`alarm/VibrationController.kt`, `alarm/VolumeEnforcer.kt`, `ui/ringing/RingingActivity.kt`, alarm list/editor/profile UI.
- Built-in sounds: `SIREN`, `BEEP`, `SCREECH` via AudioTrack on `USAGE_ALARM`; preview 3 s.
- Custom sound via `ACTION_OPEN_DOCUMENT` + persisted permission; fallback to siren.
- Commit + push + green CI.

### Stage 3 — Challenges (Tasks 7–10)

**Task 7: Math (TDD)** — `challenge/math/{Difficulty,MathProblem,MathGenerator}.kt`
- Produces: `enum class Difficulty { EASY, MEDIUM, HARD, BRUTAL; fun harder(): Difficulty }`;
  `data class MathProblem(val text: String, val answer: Int)`; `class MathGenerator(random: Random) { fun next(d: Difficulty): MathProblem }`
- Tests per difficulty: operand ranges, answers correct (parse text), answers ≥ 0, deterministic with seed.

**Task 8: Challenge rules + punishment (TDD)** — `challenge/ChallengeRules.kt`
- Produces: `data class ChallengePlan(val steps: List<ChallengeStep>, val difficulty: Difficulty, val mathOperations: Int, val photoStrictness: PhotoStrictness)`;
  `fun plan(type, difficulty, ops, strictness, punished: Boolean, photoAvailable: Boolean): ChallengePlan`
- Tests: punished → harder, +2 ops, stricter; brutal stays brutal; `photoFallsBackToMath` when unavailable.

**Task 9: Photo comparison** — `challenge/photo/{ImageComparator,PhotoStore}.kt`, `ui/camera/*`
- Produces: `object ImageComparator { fun fingerprint(argb: IntArray, w: Int, h: Int): Fingerprint; fun compare(a: Fingerprint, b: Fingerprint, s: PhotoStrictness): PhotoMatch; fun hasEnoughDetail(f: Fingerprint): Boolean }`
- Tests: identical passes; brightened copy passes; unrelated pattern fails; flat image lacks detail.

**Task 10: Awake check + streak (TDD)** — `stats/StreakCalculator.kt`, `alarm/AwakeCheck*.kt`, `ui/awake/*`
- Produces: `data class Session(val date: LocalDate, val firstTry: Boolean)`; `object StreakCalculator { fun current(sessions): Int; fun best(sessions): Int }`
- Tests: consecutive days, gap days without alarms keep streak, `failedSessionSameDayBreaksStreak`, best streak.
- Commit + push + green CI.

### Stage 4 — Stats & polish (Tasks 11–13)

**Task 11: Stats (TDD)** — `stats/StatsCalculator.kt`, `ui/stats/*`
- Produces: `data class WakeSample(val date: LocalDate, val secondsToWake: Long)`; `data class StatsSummary(val averageSeconds: Long?, val bestDay: WakeSample?, val worstDay: WakeSample?, val week: List<Pair<LocalDate, Long?>>)`; `object StatsCalculator { fun summarize(samples, today: LocalDate): StatsSummary }`
- Tests: average, best/worst, 7-day window with empty days, empty input.

**Task 12: Summary, battery warning, onboarding, check-up** — `ui/summary/*`, `alarm/BatteryCheck*.kt`, `ui/onboarding/*`, `ui/checkup/*`.

**Task 13: Design & icon** — adaptive icon (`mipmap-anydpi`), design critique pass.
- Commit + push + green CI.

### Stage 5 — Compliance (Task 14)

- Privacy screen + `PRIVACY.md` (ES/EN), `LICENSE` (MIT), AboutLibraries screen, delete reference photo / delete all data.
- Accessibility review (contrast script, contentDescriptions, font scale), security scans (secrets, deps, ship-check), code review, README (ES) with skills used and legal checklist.
- Final checklist against the prompt; push; green CI with artifact.
