# Pomodoro Focus: notes for Claude Code

Offline, privacy-first Pomodoro timer for Android. Jetpack Compose + Room, Kotlin 2.2.10,
AGP 9.1.1 (built-in Kotlin), compileSdk 36 (minor 1), minSdk 24, namespace `com.example`,
applicationId `com.aistudio.pomodoro.privfocus`. Originally generated in Google AI Studio.

## History (handoff from a claude.ai chat, 2026-12-13)

Version 4.0 was written in a claude.ai session that could NOT compile it (no access to
Google Maven / Android SDK there). Read `CHANGES.md` for the full list. The original v3
code is in `original-backup-v3.zip` (do not delete).

What was verified: every Kotlin file passes the kotlinc 2.2.10 syntax check; the pure-Kotlin
analytics (`analytics/FocusAnalytics.kt`) passes all 11 unit tests in
`app/src/test/.../FocusAnalyticsTest.kt` + `ExampleUnitTest.kt`. What was NOT verified:
anything that needs the Android SDK / Compose / Room (KSP) to compile. Expect some compile
errors on the first build; fix them without changing behavior.

## Immediate task: build the debug APK

Goal: `app/build/outputs/apk/debug/app-debug.apk`, then copy it to the project root.

- Android Studio is NOT installed on this PC and there is no Gradle cache yet.
- There is no Gradle wrapper (`gradlew`) in the project. Either install Android Studio and
  build there, or set up a command-line toolchain: a JDK (17 or 21), Android command-line
  tools + `sdkmanager` for the platform/build-tools that compileSdk 36.1 needs, `local.properties`
  with `sdk.dir`, and a Gradle version compatible with AGP 9.1.1 (check the AGP/Gradle
  compatibility table), then `gradle wrapper` and `./gradlew assembleDebug testDebugUnitTest`.
- Debug signing falls back to the default debug key when `debug.keystore` is missing.
- Upgrade caveat: v4 only installs over an existing v3 install if signed with the same key.

## Architecture (v4)

- `timer/FocusTimerController.kt`: app-wide singleton that owns the timer. Wall-clock end
  time, state persisted in SharedPreferences (`TimerState.kt`), logs sessions, credits tasks,
  alerts, DND (`DndController.kt`), ambient sound. Schedules an AlarmManager alarm at phase end.
- `timer/TimerService.kt`: foreground service (`specialUse`) with live countdown notification.
- `timer/TimerReceivers.kt`: notification actions, phase-end alarm, boot.
- `reminder/ReminderScheduler.kt`: optional daily reminder.
- `ui/viewmodel/PomodoroViewModel.kt`: combines controller state with Room flows.
- `data/db/AppDatabase.kt`: Room v5 with `MIGRATION_4_5` (keep it; users' history depends on it).
- `data/backup/BackupManager.kt`: CSV export, JSON backup/restore via SAF.
- Screens: Timer, Tasks, Analytics, Settings, Zen mode (`ui/screens/`).
- Look (v5, "Soft shapes"): color blocks come from `MaterialTheme.soft` (`ui/theme/Soft.kt`), font Outfit.
  No card borders or shadows. Put text in onSurface/onSurfaceVariant, never in tag colors.

## Open items (from the review doc)

Strings to `strings.xml` + translations,
Quick Settings tile, Material You palette, home-screen widget, CI, Room schema export +
migration tests, timer-controller tests with an injected clock, enable R8 for release.
