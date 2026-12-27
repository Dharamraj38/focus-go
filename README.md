# Focus Go

An offline Pomodoro timer for Android with tasks, focus statistics and real nature sounds.
No account, no ads and no internet permission: everything stays on your phone.

**[Download the latest APK](https://github.com/Dharamraj38/focus-go/releases/latest)** (Android 7.0 or newer)

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/timer.png" width="200" alt="Timer screen"><br>Timer</td>
    <td align="center"><img src="docs/screenshots/tasks.png" width="200" alt="Tasks screen"><br>Tasks</td>
    <td align="center"><img src="docs/screenshots/analytics.png" width="200" alt="Analytics screen"><br>Analytics</td>
    <td align="center"><img src="docs/screenshots/settings.png" width="200" alt="Settings screen"><br>Settings</td>
  </tr>
</table>

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/timer-dark.png" width="200" alt="Timer, dark mode screen"><br>Timer, dark mode</td>
    <td align="center"><img src="docs/screenshots/analytics-dark.png" width="200" alt="Analytics, dark mode screen"><br>Analytics, dark mode</td>
    <td align="center"><img src="docs/screenshots/zen.png" width="200" alt="Zen mode screen"><br>Zen mode</td>
  </tr>
</table>

<sub>Screenshots show example data.</sub>

## Features

- **Timer** that keeps running with the screen off or the app closed. A notification shows the
  countdown with Pause, Resume, Skip and +5 min.
- **Tasks** with an estimated number of pomodoros. Pick one and its count goes up as you work.
- **Analytics**: daily goal, streaks, 7-day chart, time per category, best time of day, a 16-week
  calendar, insights and achievements.
- **Nature sounds**: rain, thunder, campfire, forest, stream, waves, crickets and brown noise.
  Mix any of them, each with its own volume.
- **Living landscapes**: the background is the place you hear. Rain falls over a pine valley,
  waves roll onto a beach, a campfire sends up sparks. Louder sounds show more strongly, and
  everything comes to rest when you pause the sound.
- **Zen mode**: a full-screen countdown with nothing else on it.
- **Help with focusing**: optional Do Not Disturb, keep-screen-on and a daily reminder.
- **A session is one day of light**: the sun crosses the screen while you focus, and its light
  falls on the whole app. Breaks have a light of their own.
- **Six color palettes**, each in light and dark mode.
- **Your data is yours**: export to CSV, or back up and restore from a file.

## Build it yourself

Open the project in Android Studio, let it sync, and run it on a phone or emulator.
It is written in Kotlin with Jetpack Compose and Room.

The tests are in `app/src/test`. `ReadmeScreenshots` creates the pictures above (run it on its own).

### Design rules

- **Hierarchy**: the countdown is the largest thing on the screen and there is one solid button.
  Panels are clear glass; strong color is kept for the light and for live data.
- **Spacing** follows an 8 point grid (`Space` in `ui/theme/Space.kt`, with a 4 point half step).
- **Type** uses nine sizes from 12 to 56, plus the countdown, which is sized to the screen (`Type.kt`).
- **Contrast**: `ThemeContrastTest` checks text at 4.5:1 in every palette, mode, phase and landscape.
- **Landscapes** are drawn in code (`ui/scenery`). They run at about 30 frames per second, only while
  a sound plays, and stand still when animations are switched off in the system settings.

## Credits

- Sounds: public domain and CC0 recordings, listed in [SOUND_CREDITS.md](SOUND_CREDITS.md).
- Font: [Outfit](https://github.com/Outfitio/Outfit-Fonts), under the
  [SIL Open Font License](app/src/main/assets/licenses/Outfit-OFL.txt).
- Blur behind the navigation bar: [Haze](https://github.com/chrisbanes/haze), Apache License 2.0.
