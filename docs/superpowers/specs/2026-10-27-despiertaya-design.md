# DespiertaYa — Design Spec

Date: 2026-10-27. Source of requirements: the owner's original prompt (treated as the approved
requirements). This document records the design decisions and the assumptions made where the
prompt left room for interpretation. Anything listed under "Assumptions" can be changed later.

## Goal

An Android alarm clock (Kotlin + Jetpack Compose) that cannot be silenced until a challenge is
completed (math, photo of a reference spot, or both), followed by an "are you still awake?" check.
Fully offline, zero data collection, localized in English (default) and Spanish.

## Toolchain

| Item | Version | Why |
|---|---|---|
| Gradle | 9.6.x (wrapper committed) | Minimum/default for AGP 9.4 |
| AGP | 9.4.0 | Latest stable (Sep 2026), supports API 37 |
| Kotlin (KGP, built-in Kotlin) | 2.4.x | Matches AboutLibraries 15.3 / Compose 1.12 |
| KSP | 2.3.x | Room annotation processing (kapt is incompatible with built-in Kotlin) |
| compileSdk / targetSdk | 37 (Android 17, stable) | Latest stable API level |
| minSdk | 26 | Requirement |
| JDK | 21 (CI) | AGP needs 17+ |

AGP 9 uses built-in Kotlin: the `org.jetbrains.kotlin.android` plugin is not applied, compiler
options go in `kotlin { compilerOptions { } }`.

## Architecture

Single `:app` module, package `com.despiertaya.app`, split by responsibility:

- `alarm` — scheduling (`AlarmScheduler`), pure next-trigger calculation (`NextTriggerCalculator`),
  holidays (`holiday/SpanishHolidays`), receivers (alarm fire, boot, time/zone change, awake check,
  battery check), the ringing foreground service, sound generation (`sound/`), vibration,
  volume enforcement, pure escalation rules (`Escalation`).
- `challenge` — pure math generator (`math/`), photo comparison (`photo/ImageComparator` works on
  pixel arrays, pure), photo storage (app-private), difficulty/punishment rules.
- `stats` — pure streak + punishment logic (`StreakCalculator`), pure statistics (`StatsCalculator`).
- `data` — Room (alarms, profiles, wake records), DataStore settings, repositories.
- `ui` — theme, navigation, screens, view models.

Dependency injection is manual (`AppContainer` owned by the `Application`).

Pure logic (no Android imports) lives in: `alarm/NextTriggerCalculator.kt`,
`alarm/holiday/SpanishHolidays.kt`, `alarm/Escalation.kt`, `challenge/math/*`,
`challenge/photo/ImageComparator.kt`, `challenge/ChallengeRules.kt`, `stats/*Calculator.kt`.
These are unit-tested with JUnit (TDD).

## Data model

- `ProfileEntity(id, name, enabled)` — a default profile is created on first launch. Deleting a
  profile deletes its alarms (confirmation dialog says so). The last profile cannot be deleted.
- `AlarmEntity(id, hour, minute, daysMask, label, profileId, enabled, challengeType, difficulty,
  mathOperations, photoStrictness, referencePhoto, sound, customSoundUri, customSoundName,
  escalationEnabled, skipHolidays, awakeCheckEnabled, awakeCheckDelayMinutes)`.
  Effective state = `alarm.enabled && profile.enabled`. One-shot alarms disable themselves after
  firing.
- `WakeRecordEntity(id, alarmId, scheduledAt, rangAt, solvedAt, wrongAttempts, maxEscalation,
  awakeCheckPassed, reRang, punished)` — only for real (non-test) alarms.
- DataStore settings: onboarding done, flashing enabled, flash warning acknowledged,
  punishment pending, last battery warning date.

## Alarm pipeline

1. `AlarmScheduler` computes the next trigger for each effective alarm and calls
   `AlarmManager.setAlarmClock()` (exact, Doze-proof). Re-run on: any alarm/profile change, app
   start, `BOOT_COMPLETED`/`LOCKED_BOOT_COMPLETED`-safe boot receiver, `TIME_SET`,
   `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`.
2. `AlarmFireReceiver` starts `RingingService` (foreground, type `systemExempted` on API 34+,
   which is the type documented for alarm apps holding exact-alarm permission).
3. `RingingService` loads the alarm, applies a pending punishment (real alarms only), posts a
   high-priority notification with a full-screen intent to `RingingActivity`, starts sound,
   vibration, the volume enforcer and the escalation ticker. It keeps ringing if the activity is
   closed and re-posts the full-screen notification every few seconds while the activity is not in
   the foreground (Android only launches full-screen intents when the device is locked/screen off;
   otherwise it shows a persistent heads-up — documented as a limitation).
4. `RingingActivity` (`showWhenLocked`, `turnScreenOn`, back disabled) shows the flashing
   background, a giant clock, the escalation level and the challenge in a fixed dark panel.
5. On success the service stops sound/vibration, stores the record, and schedules the awake check
   with `setAlarmClock` (delay per alarm, default 5 min). The awake check notification has a
   full-screen intent to `AwakeCheckActivity`; a second alarm 60 s later re-rings the full alarm if
   the button was not pressed. After a re-ring, the awake check runs again.
6. When the awake check passes, the summary screen is shown.

Test alarm: same pipeline with `isTest = true`, rings 10 s after pressing the button, awake check
after 30 s; no stats, no streak, no punishment consumption.

## Challenges

- Math: per-difficulty operand ranges, results never negative (keypad has no minus sign).
  Easy: 2-digit ±, 2-digit × 1-digit. Medium: up to 3-digit ±, 2-digit × 1-digit / teen × 2-digit.
  Hard: 3-digit ±, 2-digit × 2-digit. Brutal: 3-digit × 2-digit and `a × b + c` chains.
  Wrong answer → new problem, counted as a wrong attempt.
- Photo: reference photo taken in the editor with CameraX, stored as JPEG in app-private storage.
  Attempt photos are processed in memory and never written to disk. Comparison = perceptual hash
  (DCT pHash, 64 bit) similarity AND colour histogram intersection; both must pass the threshold
  of the chosen strictness. Low-detail images (covered lens, darkness, blank wall) are rejected.
- Safety: if the camera permission is missing, no camera exists or the reference photo is missing,
  the photo step falls back to math so the alarm can always be stopped.

## Escalation

Level = whole minutes ringing, capped at 5 (0 when disabled). Per level: sound tempo and pitch
rise, vibration pattern gets denser, flashing frequency = min(1 + 0.25·level, 2.0) Hz. The 2.0 Hz
hard cap keeps flashing below WCAG 2.3.1's 3 flashes/second, enforced by a unit test.

## Streak and punishment

- A "session" is one real alarm firing. It is first-try when the challenge was solved and the
  awake check passed without a re-ring.
- Days are grouped by the local date of the scheduled time. A day succeeds when all its sessions
  are first-try. Current streak = consecutive successful days counting back from the latest day
  with sessions (days without alarms do not break it); a failed latest day gives 0.
- On failure (awake check re-ring) `punishmentPending = true`. The next real alarm that fires
  consumes it: difficulty +1 (brutal stays brutal), +2 math operations, photo strictness +1 level.
  The card of the next scheduled alarm shows a red "Harder tomorrow" badge while pending.

## Statistics

Average time to wake (solvedAt − rangAt), best/worst day (fastest/slowest date), current/best
streak, weekly bar chart (last 7 days, average seconds per day) drawn with Compose Canvas, wipe
button.

## Other features

- Low battery warning: inexact `AlarmManager.set` at 21:00 and 23:00 daily (battery friendly);
  if an alarm is due within 12 h, battery < 20 % and not charging → notification.
- Hearing protection: if wired/USB/Bluetooth headphones are connected, alarm volume is capped at
  50 % and not forced; a notice is shown on the ringing screen.
- Flashing: setting to disable, disabled automatically when system animations are off, one-time
  photosensitivity warning dialog.
- Permissions: POST_NOTIFICATIONS, USE_EXACT_ALARM (+ SCHEDULE_EXACT_ALARM maxSdk 32),
  USE_FULL_SCREEN_INTENT, CAMERA, FOREGROUND_SERVICE(+_SYSTEM_EXEMPTED), RECEIVE_BOOT_COMPLETED,
  VIBRATE, WAKE_LOCK. Battery optimisation exemption is requested through the system
  dialog (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS; changed after the owner reported the list did not work). INTERNET is
  explicitly removed from the merged manifest and CI fails if it ever appears.
- Backup disabled entirely (`allowBackup=false` + data extraction rules excluding everything) so no
  data ever leaves the device.

## Assumptions (changeable)

1. Days without any alarm do not break the streak.
2. Deleting a profile deletes its alarms.
3. Test alarm includes a 30 s awake check so the whole flow can be verified.
4. Battery optimisation exemption uses the direct system dialog (the generic list was hard to use on real phones).
5. Icons are original vector drawables drawn for this app (no icon library).
6. The workflow also runs on `claude/**` branches because the repository has no `main` branch yet.

## Testing

JUnit unit tests for: math generator per difficulty, next trigger (repeat days, one-shot, DST,
time zone change, holiday skipping incl. Good Friday across years), holidays, escalation caps,
streak and punishment, statistics, photo comparator basics. CI runs `testDebugUnitTest` and
`assembleDebug` and uploads the APK.
