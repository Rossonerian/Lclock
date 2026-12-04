# REPOSITORY_AUDIT.md — foundation, Backdrop, and reference patterns

Trace rule: each row is grounded in a file opened under `research/reference-repos/` or a recorded
command output in `research/*.md`. The detailed M0 audit reports live as Kanban comments that were
unreachable to this worker (see DECISIONS.md D0); rows below were re-derived from the sources and
reconciled against the coordinator-verified facts. File paths are relative to the cloned repo unless
stated otherwise.

---

## 1. Foundation classification — `samuelbeckman/expressive-clock` (MIT, HEAD `0b5074b0`)

### KEEP
| File / symbol | Reason (evidence) |
|---|---|
| `app/src/main/java/app/expressiveclock/alarm/AlarmScheduler.kt` — `schedule`, `setAlarmClock` (:58), `setWindow` fallback (:61), stable request code (:79) | Correct exact-alarm strategy; exemption from Doze/standby and system "next alarm" chip. KEEP as-is. |
| `alarm/AlarmReceiver.kt` — `onReceive`/`goAsync` (:25-39), `fire` stale guard `at > now + 1000` (:43), date-occurrence guard (:48) | Idempotent delivery and main-thread deadline handled. KEEP. |
| `alarm/AlarmService.kt` — `ring` (:109), `startForeground` (:129), `USAGE_ALARM` (:140), silence-after (:119) | Typed FGS + alarm audio stream; correct ringing authority. KEEP. |
| `alarm/AlarmRingActivity.kt` — `setShowWhenLocked`/`setTurnScreenOn` (:80-89), no-back callback (:95) | Lock-screen ringing UX contract. KEEP. |
| `alarm/BootReceiver.kt` — `reschedule` (:43-51), `restorationMutex`, credential guard (:31) | Re-arms all schedules after boot/time/tz/package-replace; defers credential-protected storage. KEEP (add exact-revocation recheck — see INCOMPLETE). |
| `alarm/ClockActionReceiver.kt` — snooze (:59), timer/stopwatch actions (:71-109) | Notification actions funnel through ClockStore → flows, so no dual source of truth. KEEP. |
| `alarm/TimerScheduler.kt` — `sync` (:24), elapsed-time rationale (:19-20, :36-51) | One entry point keeps alarm and persisted timer in step; elapsed deadline immune to clock changes. KEEP but document/justify `setAlarmClock` for timers per brief. |
| `data/ClockStore.kt` — `preferencesDataStore("clock")` (:31), flows (:63-73), JSON codecs (:316+), per-widget keys (:132+) | Persistence authority; atomic per edit; robust parsers. KEEP with non-atomicity caveat (§2.3). |
| `data/CredentialStorage.kt` — `credentialUnlocks`, `afterCredentialUnlock` (:20, :39) | Direct Boot deferral. KEEP. |
| `data/Settings.kt` — `ClockSettings`, global `snoozeMinutes`, `DEFAULT_TIMER_PRESETS`, `SILENT` | Global snooze, timer presets, per-alarm sound support. KEEP. |
| `core/Model.kt` — `Alarm.nextFire` (:48), `ClockTimer` (:168), `Stopwatch` (:199), `Lap` (:190) | java.time scheduling + elapsedRealtime timer/stopwatch + laps/splits. KEEP. |
| `core/AlarmSchedule.kt` — `specificDateTime` `withEarlierOffsetAtOverlap` (:26-28), `canDeliverDateOccurrence` (:46) | Explicit DST-overlap policy; late date callbacks suppressed. KEEP. |
| `ui/theme`, `ui/screens/StackedDigits.kt`, `ui/screens/ClockHandMotion.kt`, `ui/MechanicalText.kt`, `widget/*` renderers | Expression/dial geometry, AMOLED support (`Theme.kt:65`, `WidgetColours.kt:50`), analog widget. KEEP/ADAPT. |
| `app/src/main/AndroidManifest.xml` — USE_EXACT_ALARM (:14), SCHEDULE_EXACT_ALARM maxSdk 32 (:15-17), receiver/service declarations | Permission set and component contract. KEEP except overlay/accessibility entries (see DROP). |

### MODIFY
| File / symbol | Reason (evidence) |
|---|---|
| `ui/ClockViewModel.kt` | Central VM reads/writes ClockStore and re-schedules from persisted value (:79-90) — sound architecture, but split into feature-scoped VMs/repositories and inject time sources (ARCHITECTURE.md). |
| `ui/ClockApp.kt` — `Tab` enum (:110), pager/navigation (:358-540), settings top-bar (:321-335), `GlassBackdrop` (:357) | Redesign navigation: world clock becomes part of Clock destination; settings reachable via Clock shortcut; keep dock. |
| `ui/screens/SettingsScreen.kt`, `ui/sheets/SettingsSheets.kt` | Move settings behind Clock shortcut; retain AMOLED/snooze/preset rows; drop overlay calibration rows. |
| `ui/screens/WorldClockScreen.kt` / `WorldClockPanel.kt` / `WorldClockPresentation.kt` | Reorder into Clock destination; keep analogue/digital styles and city catalogue. |
| `widget/ClockWidgetProvider.kt` / `ClockWidgetRenderer.kt` | Adapt as analog widget cut #1; keep remote-views rendering path. |
| `alarm/TimerScheduler.kt` | Add written justification for `setAlarmClock` (quota rationale at :37-46) or switch to a suitable API — brief explicitly asks. |

### REDESIGN
| File / symbol | Reason (evidence) |
|---|---|
| `ui/Glass.kt` — `GlassBackdrop` (:51), `Modifier.glass` (:60), `luminousElasticClickable` (:186) | Hand-rolled glass/translucent gradient + border; no Backdrop usage (grep `io.github.kyant0|com.kyant.backdrop` → 0). Replace with Backdrop in M1 (D7). |
| `ui/ClockDock.kt`, `ui/screens/WideClockPages.kt` | Dock navigation kept conceptually but re-skinned with Backdrop glass; wide two-pane composition reworked around new motion system. |
| `ui/theme/Palettes.kt`, `ui/theme/Theme.kt` | Generated palette (AGENTS.md: "Palettes.kt is generated — do not edit by hand"); regenerate for new accent/Prismatic design. |

### INCOMPLETE / missing
| Gap | Evidence |
|---|---|
| Exact-alarm permission revocation handling | `grep SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED|canScheduleExactAlarms` → only `AlarmScheduler.kt:42`; no receiver registered in manifest. Current behavior degrades to `setWindow` silently. |
| Gradual alarm volume | `grep setVolume` over `app/src/main/java` → no hits; only Compose `fadeIn` animation hits. Volume is immediate (`AlarmService.ring` → `sound.play`). |
| Motion levels | No user-facing motion-level setting in `Settings.kt`/`SettingsSheets.kt`; animations hard-coded (springs/tweens in `ClockApp.kt`, `ClockDock.kt`). |
| Full-screen-intent capability check at ring time | `canUseFullScreenIntent` called only in `ui/screens/OnboardingScreen.kt:501` and `ui/sheets/SettingsSheets.kt:401`; never in `AlarmService.kt`/`AlarmRingActivity.kt`. Correct restatement of the audit fact (degrades to heads-up banner at ring time). |
| Timer/stopwatch reboot recovery | `BootReceiver.kt:47-49` re-syncs timer from persisted state "and let the store's own clamp decide"; no missed-occurrence recovery/clamp policy. |

### DROP
| File / symbol | Reason (evidence) |
|---|---|
| `overlay/*` (`DynamicIslandOverlay.kt`, `OverlayAccessibilityService.kt`, `OverlayManager.kt`, `IslandDisplayMonitor.kt`, `IslandGeometry.kt`, `MechanicalTicker.kt`, `FullscreenVisibility.kt`, `AppLifecycleTracker.kt`), `res/xml/accessibility_service_config.xml` | Overlay/accessibility machinery removed per brief; manifest service at `AndroidManifest.xml:134-144` and `SYSTEM_ALERT_WINDOW` (:35) to be removed. |
| `data/IslandCalibration.kt`, island calibration settings/preferences (`ClockStore.kt:250-265`, `Settings.kt:75-79`) | Only supports the dropped overlay. |
| `app/src/debug/java/app/expressiveclock/*Probe*.kt`, `app/src/debug/AndroidManifest.xml` | Developer probes, not shipping behavior. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission (`AndroidManifest.xml:38`) | Tied to background overlay/timer behavior; remove unless justified by reliability tests. |

---

## 2. Answers to the brief §2.1 reliability questions

1. **AlarmManager API + next-trigger computation** — `setAlarmClock(AlarmClockInfo(at, showPendingIntent), fire)`
   at `AlarmScheduler.kt:58`; if `canScheduleExact` is false (API 31–32 revocation), `setWindow(RTC_WAKEUP,
   at, 60_000L, fire)` at :61. `at` = `alarm.nextFire(ZonedDateTime.now(zone)).toInstant().toEpochMilli()`
   (:47-52). `Alarm.nextFire` (`Model.kt:48-67`): pending snooze wins; specific date via
   `AlarmSchedule.kt:26-28` `withEarlierOffsetAtOverlap()` (java.time picks the earlier occurrence in a
   DST overlap), rejecting invalid dates and consumed occurrences; one-shot today-or-tomorrow; repeating
   scan over 7 candidates excluding skipped occurrence millis/date.
2. **Single source of truth?** — Yes, logically: `ClockStore` (Preferences DataStore `"clock"`,
   `ClockStore.kt:31`) owns all state; `ClockViewModel` writes first and schedules from the returned
   persisted value (`ClockViewModel.kt:84-90, :163-166`), and notification buttons write the same store
   (`ClockActionReceiver.kt:20-25`). **Caveat**: the DataStore write and `AlarmManager` mutation are two
   separate operations — a crash between them leaves them inconsistent; boot/init re-arm
   (`BootReceiver.kt:43-51`, `ClockViewModel.kt:127-132`) is the mitigation, not an atomic guarantee.
3. **Reboot / time / tz / update / exact-revocation** — `BootReceiver` is `directBootAware` and listens
   to `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`
   (`AndroidManifest.xml:146-162`) plus `USER_UNLOCKED` (`CredentialStorage.kt:27-34`); `reschedule`
   re-arms alarms and syncs the timer under a mutex. Locked boot defers credential storage
   (`BootReceiver.kt:31`). **Exact-permission revocation is NOT handled** — no state-change receiver.
4. **Ringing path + API levels** — `AlarmReceiver.fire` starts a foreground service
   (`startForegroundService`, `AlarmReceiver.kt:64-70`); `AlarmService.ring` uses `startForeground`
   (:129), looping `MediaPlayer`/`USAGE_ALARM` (:45-46, :140), `VibratorManager` on API 31+ else
   `Vibrator` (:133-138), FGS type `systemExempted` on Android 14+ via
   `@integer/alarm_foreground_service_type` (`AndroidManifest.xml:129-132`), full-screen intent and
   content intent to `AlarmRingActivity` (:185-186), which sets `setShowWhenLocked`/`setTurnScreenOn`
   on `O_MR1+` with flag fallback (`AlarmRingActivity.kt:80-89`). `canUseFullScreenIntent` is checked in
   onboarding/settings only, not at ring time (see INCOMPLETE).
5. **Timer/stopwatch time base + persistence** — both use `SystemClock.elapsedRealtime`:
   `ClockTimer.deadlineElapsedMillis` (`Model.kt:173`) derives `remaining()` (:176-181), stopwatch keeps
   `startedAtElapsed + accumulated` (:199-211), and `TimerScheduler.sync` converts to wall time only at
   the scheduling handoff (:48-57). Process-death-safe within a boot (no ticking needed). **Reboot-unsafe**:
   `elapsedRealtime` resets on boot; `BootReceiver` reschedules from the stale deadline without a
   recovery/clamp policy (`BootReceiver.kt:47-49`), so `remaining` clamps to zero (`Model.kt:178`).
6. **Tests present and runnable?** — 33 JVM test files under `app/src/test/java/...` and 4 Python files
   under `tests/` (`test_adb_widget_test.py`, `test_alarm_fallback.py`, `test_live_widgets.py`,
   `test_native_font_profiles.py`), verified via `find … | wc -l`. They were **not executed** at T0.5 —
   execution is the T0.6 gate.

---

## 3. Backdrop — `Kyant0/AndroidLiquidGlass` (branch `kmp`, HEAD `e09a0cb0` == tag `2.0.2`)

### Modules and artifact
- `settings.gradle.kts`: `include(":backdrop")`, `include(":app")`, `include(":androidApp")`.
  `:backdrop` is the published library (`backdrop/build.gradle.kts:88 coordinates("io.github.kyant0",
  "backdrop", "2.0.2")`); `:app` is a sample catalog (LiquidButton/LiquidToggle/LiquidSlider/
  LiquidBottomTabs in `app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components/`);
  `:androidApp` is a demo. minSdk 21 (`backdrop/build.gradle.kts:13`). Apache-2.0 LICENSE; no NOTICE file (`find -iname 'NOTICE*'` → none).

### Public API (source-verified)
| API | Source |
|---|---|
| `rememberLayerBackdrop(graphicsLayer, onDraw)` → `LayerBackdrop` | `backdrops/LayerBackdrop.kt:25` |
| `rememberCombinedBackdrop(2/3/vararg)` | `backdrops/CombinedBackdrop.kt:13,23,34` |
| `rememberBackdrop(backdrop, onDraw)` | `backdrops/Backdrop.kt:13` |
| `rememberCanvasBackdrop(onDraw)` | `backdrops/CanvasBackdrop.kt:13` |
| `emptyBackdrop()` | `backdrops/EmptyBackdrop.kt:12` |
| `Modifier.layerBackdrop(layerBackdrop)` | `backdrops/LayerBackdropModifier.kt:13` |
| `Modifier.drawBackdrop(...)` / `Modifier.drawPlainBackdrop(...)` | `DrawBackdropModifier.kt:80,45` |
| Effects in `BackdropEffectScope`: `blur`, `lens`, `colorFilter`, `opacity`, `colorControls`, `vibrancy` | `effects/{Blur,Lens,ColorFilter}.kt` |
| Highlight / shadow / inner-shadow modifiers | `highlight/`, `shadow/` packages; wired in `DrawBackdropModifier.kt:104-132` |
| `exportedBackdrop` parameter enables nested glass | `DrawBackdropModifier.kt:88`, `:327-334`, `:346` |

One `LayerBackdrop` can feed many glass elements (the backdrop is a recorded `GraphicsLayer` reused by
each `drawBackdrop` call) — confirmed by `LayerBackdrop.kt:46-68` (drawing translates by relative
coordinates) and `DrawBackdropModifier.kt:337-347` (position tracking).

### Capability / API-level table
| Effect | API level | Fallback below it | Source |
|---|---|---|---|
| Lens / refraction / chromatic aberration (AGSL `RuntimeShader`) | 33+ (`TIRAMISU`) | Effect skipped; plain clipped backdrop remains | `androidMain/.../Platform.kt:9-10`, `effects/Lens.kt:22` |
| Blur, color filters, vibrancy, opacity (`RenderEffect`) | 31+ (`S`) | Effect skipped (`updateEffects` returns early at `DrawBackdropModifier.kt:363`) | `Platform.kt:6-7`, `effects/Blur.kt:13`, `effects/ColorFilter.kt:12` |
| Plain clipped backdrop + overlays/highlights/outer shadows | 21–30 | — (base path; highlights/shadows are not RenderEffect-gated) | `DrawBackdropModifier.kt:104-145,316-335`, `build.gradle.kts:13` |
| Tint | no dedicated `tint(...)` effect | Use `colorFilter`/`vibrancy` (`effects/ColorFilter.kt:11,43`) or `onDrawSurface` (`DrawBackdropModifier.kt:91`) | source read |

`lens(...)` accepts only corner-based shapes: `cornerRadii` resolves `RoundedRectangularShape`,
`AbsoluteRoundedCornerShape`, `CornerBasedShape`; anything else calls `throwUnsupportedSDFException()`
("Only RoundedRectangularShape or CornerBasedShape is supported in lens effects."), `effects/Lens.kt:62-119`.
Upstream toolchain is newer than the foundation's — AGP `9.5.3`, Kotlin `2.4.21`, CMP `1.13.0`,
compileSdk 37 (`android-liquid-glass/gradle/libs.versions.toml`, `backdrop/build.gradle.kts:15-19`) —
intentionally NOT adopted (D4).

---

## 4. Reference patterns — ADAPT vs REIMPLEMENT

| Source repo / file : symbol | Pattern | Classification |
|---|---|---|
| `chronos` (MIT) `ui/components/AnalogClock.kt:36` (`drawLine` :167/:188, continuous-sweep comment :31-33) | Analog Canvas geometry + smooth second-hand sweep | **ADAPT allowed** (MIT) |
| `chronos` `ui/components/ChronosTimePicker.kt:68,170,196,252` | Animated dial picker with `DialLabel`s | **ADAPT allowed** |
| `chronos` `ui/stopwatch/StopwatchScreen.kt:66,119,198` (`Lap`, `StopwatchGauge`) | Stopwatch layout + lap list | **ADAPT allowed** |
| `chronos` `ui/alarm/*` (`AlarmScreen`, `AlarmEditScreen`, `AlarmRingActivity`) | Alarm UX structure | **ADAPT allowed** |
| `fossify-clock` (GPL-3.0) `services/AlarmService.kt:127-164` (`scheduleVolumeIncrease`, `setStreamVolume(STREAM_ALARM, …)`, `VOLUME_INCREASE_STEP`) | Gradual-volume ramp algorithm | **REIMPLEMENT only** |
| `fossify-clock` `helpers/Config.kt`, `helpers/Constants.kt`, `activities/Widget{Analogue,Digital}ConfigureActivity.kt` | Timer presets + widget configuration | **REIMPLEMENT only** |
| `aosp-clock` (GPL-3.0 / mixed) `alarms/AlarmStateManager.java:687 registerInstance`, `:793 fixAlarmInstances`, `:482 setMissedState`, `:105 ACTION_DISMISS_MISSED_ALARM`, `:427 snooze duration` | Alarm registration/recovery, missed alarms, snooze/dismiss, time-change handling | **REIMPLEMENT only** |
| `aosp-clock` Direct Boot / `PackageReplacedReceiver.java`, `AlarmInitReceiver.java` | Direct Boot and package-replace recovery | **REIMPLEMENT only** |

License evidence: `chronos/LICENSE` head = "MIT License / Copyright (c) 2026 mickykhd";
`fossify-clock/LICENSE` and `aosp-clock/LICENSE` head = "GNU GENERAL PUBLIC LICENSE / Version 3".
`aosp-clock` has 230 files with SPDX headers mixing `GPL-3.0-only` and `Apache-2.0 AND GPL-3.0-only`
(`grep SPDX-License-Identifier` → 230 matches) with no clean directory split, so no source file is safe
to copy. Re-implementation specs only; see LICENSE_AUDIT.md and THIRD_PARTY_NOTICES.md.
