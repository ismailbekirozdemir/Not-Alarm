# NotAlarm — Local-First Notes, Alarms & Guided Routines for Android

![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-API_26%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Architecture](https://img.shields.io/badge/Room_%2B_Hilt-Offline--First-0F172A?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)

> **Unified personal productivity tool built with Native Kotlin & Jetpack Compose.** Combines Google Keep-style notes (text, checklists, photos, live-waveform voice notes) with a Doze-resilient alarm/reminder engine, modular dismiss challenges, guided routines, and a token-driven theme engine — with **zero cloud dependencies** and **zero `INTERNET` permission**.

---

## Key Features

### 1. Keep-Style Notes + Media + Reminders
- **Zero-Friction Quick Capture:** One-tap creation for freeform text, interactive checklists, live voice recordings, or camera/gallery photos.
- **Photos:** Android Photo Picker (`PickVisualMedia`) + `FileProvider` camera capture, automatic EXIF rotation & `1920px` downscaling, zoomable full-screen lightbox, and automatic orphan file cleanup on delete.
- **Voice Notes:** M4A/AAC recording via `MediaRecorder` with live amplitude waveform visualization (`80ms` sampling), pause/resume, and an inline audio player with clickable seekable waveform bars.
- **Note → Reminder Link:** Attach multiple reminders or full-screen alarms directly inside any note, with optional **Notification → Alarm Escalation** (if a reminder notification goes unhandled for X minutes, it escalates into a full-screen alarm).
- **Organization:** Pinning, archiving, Snackbar Undo deletion, theme-harmonized card tints, dynamic `#tag` filtering, and instant local search across titles, bodies, checklists, and tags.

### 2. Reliable Alarm Clock & Modular Dismiss Challenges
- **Two Delivery Modes:** Standard actionable notifications (`Tamamla`, `15 dk Ertele`, `Alarma Çevir`) or full-screen lock-screen alarms on `AudioAttributes.USAGE_ALARM` with gradual volume fade-in and vibration.
- **Linked Note Preview on Lock Screen:** When an alarm tied to a note rings, the lock screen displays the note's title, checklist preview, or attached photo alongside the clock.
- **4 Pluggable Dismiss Challenges:**
  1. **Swipe (`SwipeDismissChallenge`):** Spring-backed tactile slider with haptic snap.
  2. **Math (`MathDismissChallenge`):** Easy/Medium/Hard multi-problem arithmetic with a built-in custom lock-screen numeric keypad.
  3. **Typing Confirmation (`TypingDismissChallenge`):** Type a custom phrase, linked note title, or default calm prompt.
  4. **Shake (`ShakeDismissChallenge`):** `SensorManager` accelerometer magnitude detector with progress ring and hardware fallback.

### 3. Guided & Flexible Routines + Alarm → Routine Handoff
- **Guided Sequence (`GUIDED_SEQUENCE`):** Step-by-step runner (`RoutineRunnerScreen`) with circular Canvas countdown timers for timed steps, `+1 min`, Pause/Resume, Skip, and haptics.
- **Alarm → Routine Bridge:** Dismissing a morning alarm with a linked routine automatically unlocks/launches straight into the first step of that routine.
- **Flexible Daily Checklist (`DAILY_CHECKLIST`):** Unordered daily habits within an optional time window that reset automatically at midnight.
- **Restrained Consistency Tracking:** 7-day dot strip on routine cards and a calm `4×7` 28-day matrix dialog (no artificial streaks or gamification clutter).

### 4. Curated Design Token Engine (Anti-AI-Slop)
Built via `CompositionLocal` (`LocalAppTokens`) with bundled OFL typography (**Space Grotesk**, **Newsreader**, **JetBrains Mono**) and tabular numerals (`fontFeatureSettings = "tnum"`):
- **Studio:** Braun/Dieter Rams-inspired warm stone & matte charcoal with crisp `1dp` hairline borders and industrial orange accents.
- **Paper:** Editorial warm paper surface, zero drop shadows, Newsreader serif headings, and forest ink accent.
- **Obsidian:** Pure `#000000` AMOLED background with 5 calibrated high-contrast accent swatches.
- **Dynamic:** Android 12+ Material You wallpaper-derived colors.
- **Structural Controls:** Choice of **Notes Layout** (`Grid` / `List`), **Shape Language** (`Sharp` / `Balanced` / `Soft`), and **Clock Face** (`Digital Bold` / `Minimal` / `Canvas Analog Dial`).

### 5. Local Portable Backup (ZIP / JSON)
- Exports all Room tables, `UserPreferences`, and local `media/**` files into a single portable `.zip` archive via Storage Access Framework (`CreateDocument` / `OpenDocument`).
- Restores atomically inside `database.withTransaction { ... }` with Zip-Slip path traversal protection and automatically reschedules active alarms.

---

## Architecture

```mermaid
flowchart TD
    UI["Compose UI Layer\n(Notes · Alarms · Routines · Settings · AlarmRingActivity)"]
    VM["ViewModels & Reducers\n(StateFlow + Hilt)"]
    DOMAIN["Pure Kotlin Domain\n(NextTriggerCalculator · MathChallengeGenerator · RoutineScheduleEvaluator)"]
    PORT["AlarmSchedulingPort"]
    SYS["Android System Engine\n(AlarmScheduler · DirectBootAlarmMirror · BootReceiver · AlarmForegroundService)"]
    DATA["Local Persistence\n(Room SQLite · DataStore Preferences · MediaStorageManager · LocalBackupManager)"]

    UI --> VM
    VM --> DOMAIN
    VM --> DATA
    VM --> PORT
    PORT -.-> SYS
    SYS --> DOMAIN
    SYS --> DATA
```

---

## Android Alarm Reliability Deep-Dive

1. **`setAlarmClock` & Exact Alarms:** Uses `AlarmManager.setAlarmClock()` for `ALARM` delivery (maximum Doze immunity + system status bar alarm indicator) and `setExactAndAllowWhileIdle()` (with graceful fallback if `canScheduleExactAlarms()` is revoked) for `NOTIFICATION` reminders.
2. **Direct Boot (`LOCKED_BOOT_COMPLETED`):** `DirectBootAlarmMirror` persists lightweight serialized alarm metadata inside `createDeviceProtectedStorageContext()`. If the device reboots overnight before the user enters their PIN, `BootReceiver` and `AlarmReceiver` can still schedule and ring alarms without accessing credential-encrypted Room storage.
3. **Lock-Screen Foreground Playback:** `AlarmForegroundService` (`foregroundServiceType="mediaPlayback"`, `directBootAware="true"`) acquires a timeout-bounded `PARTIAL_WAKE_LOCK`, posts a `CATEGORY_ALARM` full-screen intent notification targeting `AlarmRingActivity` (`showOnLockScreen="true"`), and plays audio on `USAGE_ALARM` with coroutine volume fade-in.
4. **Reliability & Permissions Center:** Live status diagnostics inside Settings checking `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT` (API 34+), and `isIgnoringBatteryOptimizations` with one-tap deep links to system settings.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language & UI | Kotlin 2.1.0, Jetpack Compose (BOM 2025.02.00), Material 3 |
| Architecture | Single-module layered clean architecture + MVVM + Hilt DI (`2.53.1`) |
| Persistence | Room (`2.6.1`, KSP, schema export), Preferences DataStore (`1.1.2`) |
| Serialization | `kotlinx.serialization` JSON (`1.7.3`) + `java.util.zip` SAF Backup |
| Media | Coil 3 (`3.1.0`), `MediaRecorder` (M4A/AAC), `MediaPlayer`, `ExifInterface` |
| Concurrency | Kotlin Coroutines & Flow (`1.9.0`) |
| Testing | JUnit 4 (`4.13.2`), Coroutines Test, pure JVM domain & reducer suites |

---

## Build & Verification

```bash
# Run all JVM unit tests and build debug APK
./gradlew testDebugUnitTest assembleDebug

# Build R8-minified release APK (verifies ProGuard/R8 rules)
./gradlew assembleRelease
```

Minimum SDK: **API 26 (Android 8.0)** • Target & Compile SDK: **API 35 (Android 15)**

---

## Screenshots *(Ready for Device Captures)*

| Notes Wall (Studio) | Alarm Editor & Analog Dial | Lock-Screen Math Challenge | Guided Routine Runner |
| :---: | :---: | :---: | :---: |
| *Add capture* | *Add capture* | *Add capture* | *Add capture* |

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
