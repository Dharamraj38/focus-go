# Pomodoro Focus

An offline, privacy-first Pomodoro timer for Android (Jetpack Compose + Room).
No account, no internet permission. Everything stays on the device.

## Features

- **Reliable timer**: wall-clock based, keeps running with the screen off or the app closed.
  A foreground service shows a live countdown notification with Pause / Resume / Skip / +5 min.
  An alarm ends the session on time and posts a "session finished" alert.
- **Tasks**: plan tasks with estimated pomodoros, pick the one you're working on,
  and its count goes up automatically. Shows an estimated finish time for today's plan.
- **Focus quality rating** (1-5 stars) after each focus session.
- **Zen mode**: fullscreen, distraction-free countdown.
- **Focus environment**: optional Do Not Disturb during focus, keep-screen-on, daily reminder.
- **Analytics**: daily goal, streaks, 7-day chart, tag breakdown, time of day,
  16-week focus calendar, insights (best day, peak hour, average session, focus quality),
  achievements. Session history with undo-delete.
- **Ambient soundscapes**: real nature recordings (rain, thunder, fire, forest, stream, waves, crickets) plus brown noise.
  Mix any of them, each with its own volume. Sources are listed in `SOUND_CREDITS.md`.
- **6 color palettes** with light / dark / system mode.
- **Your data**: CSV export, JSON backup & restore (merge, duplicates skipped).
- **Launcher shortcuts**: long-press the icon to start a focus session or break.

## Build

1. Open the project folder in Android Studio and let Gradle sync.
2. Run on a device/emulator, or **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.
   The debug APK appears in `app/build/outputs/apk/debug/`.

A `debug.keystore` in the project root is used if present; otherwise Android Studio's
default debug key is used. Release builds are signed only when `my-upload-key.jks`
(or `KEYSTORE_PATH`) exists.

Run unit tests with `./gradlew testDebugUnitTest`.

See `CHANGES.md` for what changed in version 4.0.
