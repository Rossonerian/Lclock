# ARCHITECTURE.md — target structure (brief §8)

Target: one Android module (`:app`), package-by-feature, MVVM + repositories + `StateFlow`, with all
time sources injected so state machines are testable without real clocks or a device. Grounded in the
foundation sources read during M0 (`ClockViewModel.kt`, `ClockStore.kt`, `AlarmScheduler.kt`,
`TimerScheduler.kt`, `Model.kt`, `AndroidManifest.xml`) and the Backdrop API audit.

---

## 1. Package tree

```
app.liquidglassclock
├── core
│   ├── model      Alarm, ClockTimer, Stopwatch, Lap, WorldCity, Settings, state enums
│   ├── common     Result types, id generators, coroutine dispatchers, Clock/ElapsedRealtime/BootId providers
│   ├── database   (deferred) Room schema only if queries justify it; DataStore stays authority for now
│   ├── datastore  Preferences DataStore, JSON codecs, migrations, credential-unlock gating
│   ├── notifications  channels, ringing/timer/stopwatch notifications, pending-intent factories
│   ├── permissions    exact-alarm state receiver, full-screen-intent check, POST_NOTIFICATIONS
│   └── time       java.time scheduling (nextFire, DST overlap), elapsedRealtime conversions
├── clock          Clock destination (analog face + world clock inside it), dial geometry, tickers
├── alarms
│   ├── scheduler  AlarmScheduler (setAlarmClock + setWindow fallback), exact-permission policy
│   ├── receivers  BootReceiver (boot/time/tz/package-replaced/USER_UNLOCKED), AlarmReceiver, ClockActionReceiver
│   └── ringing    AlarmService (typed FGS), AlarmRingActivity, audio/vibration, gradual volume
├── timer          TimerViewModel, TimerScheduler, timer UI, presets
├── stopwatch      StopwatchViewModel, laps/splits, elapsedRealtime UI
├── worldclock     city catalogue, analogue/digital surfaces, time-zone formatting
├── design
│   ├── theme      Material3 expressive theme, AMOLED, accent
│   ├── tokens     dimensions/colours/typography tokens (regenerate Palettes, do not hand-edit)
│   ├── glass      Backdrop composition: one LayerBackdrop → many glass elements; exportedBackdrop nesting
│   ├── motion     motion levels (new: reduced/normal/expressive) driving spring/tween specs
│   └── components reusable composables (dock, pills, sheets)
├── settings       settings repository + screens; reachable via Clock destination shortcut
└── widgets        analog widget provider/renderer/config, remote views
```

## 2. Layering rules

- **MVVM + repositories**: each feature owns a ViewModel exposing `StateFlow<UiState>`; a repository
  wraps `ClockStore` (DataStore) as the single persistence authority. ViewModels never touch
  `AlarmManager` directly — they call a scheduler that receives the just-persisted value, preserving
  the foundation's "scheduling as a consequence of a write" rule (`ClockViewModel.kt:84-90`).
- **Injected time sources**:
  - `java.time.Clock` for wall-clock/zone reads (replaces raw `ZonedDateTime.now()` / `LocalDate.now()`).
  - `ElapsedRealtimeProvider` (`() -> Long`) wrapping `SystemClock.elapsedRealtime()` for timers/stopwatch.
  - `BootIdProvider` for detecting reboot (stored boot id vs current) so timer/stopwatch can clamp or
    recover explicitly — fixes the foundation's reboot-unsafe gap (`BootReceiver.kt:47-49`).
  - `WallTicker`/`ElapsedTicker` abstractions for UI sampling (`ClockViewModel.kt:54-77`).
- **Side effects at the boundary**: `AlarmScheduler`, `TimerScheduler`, notification helpers, and
  permission checks live behind interfaces so JVM tests can assert calls without Android.
- **No network, no extra services**: no INTERNET permission; the only foreground service is the
  ringing FGS (`AndroidManifest.xml:129-132`). Widget providers and receivers are broadcast-driven.
- **Single module**: no `:design-system`, no build-logic; redundancy preferred over shared deps
  (mirrors foundation `settings.gradle.kts:27-29`).

## 3. Foundation → target mapping

| Foundation package / file | Target |
|---|---|
| `app.expressiveclock.core.Model`, `AlarmSchedule` | `core.model`, `core.time` (nextFire/DST rule) |
| `app.expressiveclock.data.ClockStore`, `Settings`, `CredentialStorage` | `core.datastore` + `settings` repository |
| `app.expressiveclock.data.IslandCalibration`, `WidgetConfig/Preset` | `core.datastore` (widget config) / DROP island calibration |
| `app.expressiveclock.alarm.AlarmScheduler`, `TimerScheduler` | `alarms.scheduler`, `timer` |
| `app.expressiveclock.alarm.AlarmReceiver`, `BootReceiver`, `ClockActionReceiver` | `alarms.receivers` (+ `core.permissions` for exact-revocation) |
| `app.expressiveclock.alarm.AlarmService`, `AlarmRingActivity`, `AlarmAudio`, `SoundPlayback`, `Notifications` | `alarms.ringing` + `core.notifications` |
| `app.expressiveclock.ui.ClockViewModel` | split into feature ViewModels + repositories |
| `app.expressiveclock.ui.ClockApp`, `ClockDock`, `screens/*` | `clock`, `alarms`, `timer`, `stopwatch`, `worldclock`, `settings` screens |
| `app.expressiveclock.ui.Glass`, `theme/*`, `screens/ClockHandMotion` | `design.glass` (Backdrop), `design.theme/tokens`, `design.motion` |
| `app.expressiveclock.overlay/*`, `ui/screens/CalibrationProfileGuidance` | DROP |
| `app.expressiveclock.widget/*` | `widgets` (analog renderer adapted) |
| `app.expressiveclock.quicksettings/*` | keep as thin launchers into feature destinations (optional) |
| `app.expressiveclock.MainActivity`, `ClockApplication` | root activity/application under new namespace |

## 4. Manifest / permission target

- Keep: `USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` (maxSdk 32), `RECEIVE_BOOT_COMPLETED`,
  `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`, `VIBRATE`,
  `WAKE_LOCK`, `USE_FULL_SCREEN_INTENT` (with a runtime capability check at ring time — new).
- **Add**: receiver for `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` (`core.permissions`) to
  fix the missing revocation handling.
- **Remove**: `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, overlay accessibility
  service and config (D3/DROP rows in REPOSITORY_AUDIT.md).
- Widgets: analog provider/receiver/config remain; no extra wakeups (M6 gate).
