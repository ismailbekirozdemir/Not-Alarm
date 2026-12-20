# NotAlarm

Local-first Android app built with Kotlin and Jetpack Compose that combines notes, reliable alarms, and daily routines. It has no cloud backend and does not request the `INTERNET` permission.

## Screenshots

| Alarms | Routines | Notes |
| :---: | :---: | :---: |
| <img src="docs/screenshots/alarms.jpg" alt="Alarms screen" width="240" /> | <img src="docs/screenshots/routines.jpg" alt="Routines screen" width="240" /> | <img src="docs/screenshots/notes.jpg" alt="Notes screen" width="240" /> |

## Features

- **Notes & Media:** Text notes, checklists, camera/gallery photos (EXIF rotation, downscaling, orphan cleanup), M4A/AAC voice recordings with live waveform and seekable playback, `#tag` filtering, pinning, archiving, and local search.
- **Note Reminders & Alarms:** Attach reminders or full-screen alarms to notes, with optional escalation from an unhandled notification to an alarm.
- **Dismiss Challenges:** Four modular options for shutting off alarms: swipe slider, math problems, typing confirmation, and shake detection (`SensorManager`).
- **Routines:** Sequential guided routines with step timers (plus optional alarm-to-routine handoff) and unordered daily checklists with 7-day / 28-day completion views.
- **Themes:** Token-based styling via `CompositionLocal` with four themes (`Studio`, `Paper`, `Obsidian`, `Dynamic`), bundled fonts (`Space Grotesk`, `Newsreader`, `JetBrains Mono`), configurable grid/list layout, and digital/analog clock styles.
- **Backup:** Local `.zip` export/import of Room tables, preferences, and media files via Storage Access Framework, with transactional restore and path traversal checks.

## Alarm Reliability Notes

- Uses `AlarmManager.setAlarmClock()` for alarms and `setExactAndAllowWhileIdle()` for reminders (with fallback when exact alarm permission is revoked).
- Mirrors minimal alarm metadata to device-protected storage (`DirectBootAlarmMirror`) so alarms can reschedule and ring after a reboot before PIN unlock (`LOCKED_BOOT_COMPLETED`).
- `AlarmForegroundService` (`mediaPlayback`, `directBootAware`) uses a bounded wake lock, `USAGE_ALARM` audio with fade-in, and full-screen intent targeting `AlarmRingActivity`.
- Includes an in-app permissions check for `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, and battery optimization settings.

## Tech Stack

- Kotlin 2.1.0, Jetpack Compose (BOM 2025.02.00), Material 3
- Room 2.6.1 (KSP), Preferences DataStore 1.1.2, Hilt 2.53.1
- Coroutines & Flow, `kotlinx.serialization`, Coil 3
- JUnit 4 + Coroutines Test (`minSdk` 26, `targetSdk`/`compileSdk` 35)

## Build & Test

```bash
# Unit tests + debug APK
./gradlew testDebugUnitTest assembleDebug

# R8-minified release APK
./gradlew assembleRelease
```

## License

MIT. See [LICENSE](LICENSE).
