# Version 5.0 changes: Soft shapes redesign

- New look on every screen: flat pastel blocks with large round corners, no borders or shadows, light and dark.
- Timer screen re-ordered: dial, task and Start button first. Start is visible without scrolling on a 360x640 phone.
- The dial is a scalloped shape that changes color for focus, short break and long break.
- Daily goal and streak are now two blocks; time per category is a ring with a list.
- Outfit font (SIL Open Font License) bundled in `res/font`; licence text in `assets/licenses`.
- Color palettes still work and tint the blocks. "Crimson Focus" is now called "Soft Peach" (same saved id).
- Design tokens are in `ui/theme/Soft.kt` (`MaterialTheme.soft`). No changes to timer, data or settings logic.

# Version 4.1.1 changes

- Fixed layouts that broke on phone-width screens: duration cards (value squashed, + button missing), theme
  list, Resume button, "In focus" label, analytics cards, session history and calendar day labels.
- The tallest bar in the 7-day chart no longer covers its day label.
- Duration and goal sliders no longer show a dot for every minute.
- `ScreenLayoutTest` renders all four tabs at 360dp with normal and enlarged text.

# Version 4.1 changes

- Ambient sounds are now real public domain / CC0 field recordings (see `SOUND_CREDITS.md`) instead of
  synthesized ones. New sounds: Thunderstorm and Stream. Brown noise is still generated.
- Soundscape mixer: play any combination of sounds, each with its own volume, plus ready-made mixes.
- Sounds fade in and out, play in stereo, and loop without a gap.
- The mix is stored in the existing `ambientSound` setting (`RAIN:80,FIRE:45`), so there is no database
  change. Old single-sound settings and backups still work.

# Version 4.0 changes

The original v3 project is saved in `original-backup-v3.zip`.

## Bugs fixed

| Problem | Fix |
|---|---|
| Timer counted down with `delay(1000)` in the ViewModel: drifted, froze when the phone slept, stopped if the app was swiped away, no alert in the background. | New `timer/FocusTimerController` (app-wide, state persisted) tracks an end time on the wall clock. `TimerService` (foreground service) shows a live countdown notification; `TimerAlarmReceiver` finishes the phase on time even if the process was killed. |
| "Skip" logged the *full* planned duration as a completed session, inflating stats. | Skip/stop/phase-switch log the real elapsed time as an incomplete ("stopped early") session if it was at least 1 minute. |
| Completion rate was always 100% (abandoned sessions were never stored). | Rate is now completed vs. all logged focus sessions. |
| Streak broke across New Year (Dec 31 → Jan 1 not seen as consecutive) and day math ignored DST. | Days computed as local epoch days. Covered by unit tests. |
| Any schema change wiped all history (`fallbackToDestructiveMigration`, no migrations). | Proper `MIGRATION_4_5` that adds columns/tables and keeps data. |
| Settings claimed data was "100% encrypted"; it isn't. Unused Firebase/Retrofit/OkHttp libs added the INTERNET permission to an "offline" app; DB was included in Google cloud backup. | Text corrected; unused network libs commented out; DB excluded from cloud backup (device-to-device transfer still allowed). |
| Last selected tag wasn't restored on launch. | Restored from saved timer state / settings. |
| Ambient audio thread could write to a released `AudioTrack` (crash risk). | Thread joins before release, exceptions contained, fade-in on start. |
| Debug build required a `debug.keystore` that isn't in the project. | Falls back to the default debug key when the file is missing. |
| History rendered every session at once (slow with long history). | Paged ("Show more"). |
| Tapping the already-selected phase tab reset a running timer. | No-op now. |
| White text on colored buttons failed WCAG contrast for 21 of 36 palette colors (as low as 1.6:1, mostly in dark mode). | `readableOn()` picks white or near-black text per color; worst case is now 4.2:1. |

## New features

- Live countdown notification with Pause / Resume / Skip / +5 min / Stop actions; heads-up alert when a phase ends in the background (with "Start break/focus" action).
- Tasks tab: tasks with pomodoro estimates, active task on the timer, automatic progress, plan summary with estimated finish time, edit/delete with undo, clear completed.
- Session complete dialog: 1-5 focus rating, "mark task done", "Start break" / "Later".
- Zen mode: fullscreen timer, system bars hidden.
- Optional Do Not Disturb during focus (only restores DND that the app itself turned on).
- Keep screen on while running; daily reminder (skipped once the goal is met).
- Analytics: 16-week heatmap, insights (week-over-week, best weekday, peak hour, avg/longest session, focus quality), 13 achievements.
- CSV export, JSON backup and restore (merge, de-duplicated).
- Launcher shortcuts: Start focus / Start break.
- Settings status rows for notification permission and precise alarms with one-tap fixes.

## New / changed files

- `timer/` (new): `FocusTimerController`, `TimerState`, `TimerService`, `TimerNotifications`, `TimerReceivers`, `DndController`
- `reminder/ReminderScheduler.kt` (new), `data/backup/BackupManager.kt` (new), `data/model/FocusTask.kt` (new)
- `ui/screens/TasksScreen.kt`, `ZenModeScreen.kt`, `ui/components/AnalyticsExtras.kt`, `TaskComponents.kt` (new)
- Rewritten: `PomodoroViewModel`, `FocusAnalytics`, `TimerScreen`, `MainAppScaffold`, `AppDatabase`, `FocusDao`, `PomodoroRepository`
- Updated: `Theme.kt` (contrast-aware text colors), `SettingsScreen`, `AnalyticsScreen`, `SessionHistoryItem`, `NavDestination`, `MainActivity`, `AmbientSoundEngine`, models, manifest, `app/build.gradle.kts`, backup rules, strings; new drawables and `xml/shortcuts.xml`
- Tests: `FocusAnalyticsTest` (9 new tests). The existing tests still pass.

## New permissions

`POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `SCHEDULE_EXACT_ALARM`,
`RECEIVE_BOOT_COMPLETED`, `ACCESS_NOTIFICATION_POLICY`. The `specialUse` foreground service type
needs a short justification if you publish on Google Play.
