# TESTING.md — state machines, verification playbook, inventory

Status of ALL items in this document: **NOT MEASURED — execution deferred to T0.6+**. No test has been
run and no device command executed by this worker. The state machines below are the specification to
implement and then verify; the playbook commands are the concrete execution plan (brief §10).

---

## 1. Alarm state machine

States: `DISABLED`, `SCHEDULED`, `RINGING`, `SNOOZED`, `DISMISSED` (+ return to `SCHEDULED` for repeats).
Modeled on foundation behavior (`AlarmScheduler.kt`, `AlarmReceiver.kt`, `AlarmService.kt`,
`ClockActionReceiver.kt`, `core/Model.kt`) and AOSP reliability rules re-implemented from spec.

| From | To | Trigger | Valid? | Side effects / assertions |
|---|---|---|---|---|
| DISABLED | SCHEDULED | toggle on / save, `nextFire != null` | valid | one `setAlarmClock` + stable request-code PendingIntent; notification chip shows next alarm |
| SCHEDULED | SCHEDULED | reschedule / time-tz-package change / boot | valid | **idempotent**: cancel+re-arm by same id, never two intents; `dumpsys alarm` count unchanged |
| SCHEDULED | RINGING | exact fire (`at <= now + 1000`) | valid | store occurrence consumed; typed FGS starts; USAGE_ALARM audio + vibration; full-screen intent |
| SCHEDULED | DISMISSED | stale fire (`at > now + 1000`) or expired date | valid | no ring; `canDeliverDateOccurrence` false → alarm disabled/skipped, cancel |
| RINGING | SNOOZED | snooze button / notification action | valid | FGS stops; `snoozedUntilMillis = now + globalSnooze`; re-arm; one-shot re-enabled |
| RINGING | DISMISSED | dismiss / swipe / silence-after timeout | valid | FGS stops, notification gone, no re-arm |
| SNOOZED | RINGING | snooze fire | valid | snooze cleared; repeat alarms advance to next occurrence |
| DISMISSED | SCHEDULED | next repeat occurrence | valid | repeating alarm returns; one-shot stays DISABLED |
| any | DISABLED | delete / toggle off | valid | cancel by id; no orphan intent |
| DISABLED | RINGING | fire without enabled flag | **invalid** | receiver must ignore (`AlarmReceiver.kt:47`) |
| SNOOZED | SCHEDULED (early) | clock jump forward past snooze | **invalid** | must not ring early; snooze time is absolute wall millis |
| RINGING | RINGING | duplicate fire / second start | **invalid** | service mutex (`AlarmService.starts`) + occurrence guard → single ring |

Cross-cutting checks: persistence (alarm/snooze/skipped-occurrence survive DataStore rewrite and process
death), process recreation (cold start re-arms all via `ClockViewModel.init` + `BootReceiver`), recovery
(boot/time/tz/package-replace re-arm; permission revocation handled in M3), side effects (audio,
vibration, notification, status-bar chip exactly once per firing).

## 2. Timer state machine

States: `IDLE`, `RUNNING`, `PAUSED`, `COMPLETED` (foundation: `FINISHED`), `CANCELLED`.
Time base: `elapsedRealtime` deadline (`core/Model.kt:168-187`, `TimerScheduler.kt:24-61`).

| From | To | Trigger | Valid? | Side effects / assertions |
|---|---|---|---|---|
| IDLE | RUNNING | start / preset | valid | persist deadline; `setAlarmClock` handoff; timer notification |
| RUNNING | PAUSED | pause | valid | store `pausedRemaining`; cancel alarm; notification reflects paused |
| PAUSED | RUNNING | resume / +10s / +1min | valid | recompute deadline from `elapsedRealtime`; re-arm exactly once |
| RUNNING | COMPLETED | expiry fire | valid | state=FINISHED, notification chime once, FGS started once |
| RUNNING/PAUSED | CANCELLED | cancel | valid | store null, cancel intent, hide notification |
| COMPLETED | IDLE | dismiss | valid | no residual alarm |
| RUNNING | RUNNING | clock change / DST | valid invariant | remaining unchanged (elapsed base); drift < 10 ms |
| PAUSED | RUNNING | reboot with stale deadline | **invalid** | boot-id detection must clamp/recover, not fire missed countdown |
| RUNNING | COMPLETED | duplicate expiry intent | **invalid** | guard `remaining > 1000` returns; one chime |

Cross-cutting: persistence of deadline across process death; recovery after reboot (M4 gate); side
effects (one `setAlarmClock`, one chime, one notification).

## 3. Stopwatch state machine

States: `IDLE`, `RUNNING`, `PAUSED` (foundation: `running: Boolean`, `startedAtElapsed`, `accumulated`, `laps`).

| From | To | Trigger | Valid? | Side effects / assertions |
|---|---|---|---|---|
| IDLE/RUNNING | RUNNING | start | valid | `startedAtElapsed = elapsedRealtime` |
| RUNNING | PAUSED | pause | valid | `accumulated += now - startedAt` |
| PAUSED | RUNNING | resume | valid | new `startedAtElapsed`; accumulated kept |
| RUNNING | RUNNING | lap | valid | new `Lap(index, split, total)` newest-first; fastest/slowest derived |
| PAUSED | IDLE | reset | valid | zero elapsed, clear laps, hide notification |
| PAUSED | RUNNING | lap while paused | **invalid** | ignored (`ClockActionReceiver.kt:103`) |
| RUNNING | — | clock change / DST | valid invariant | elapsed unchanged (elapsedRealtime) |
| RUNNING | — | reboot | invalid | boot-id recovery: defined clamp, no bogus elapsed |

## 4. Cross-cutting test matrix (per state machine)

- **Valid/invalid transitions**: table above; assert state after each.
- **Idempotency**: repeated fire/action events produce one side effect (`dumpsys alarm` + log counts).
- **Persistence**: write → DataStore read-back → codec round-trip (JSON) → reload.
- **Process recreation**: `am kill` then relaunch; state equals pre-kill snapshot.
- **Recovery**: boot, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`, exact-permission revoke/restore.
- **Side effects**: audio stream, vibration, notification/full-screen intent, PendingIntent counts, wakeups.

---

## 5. §10 verification playbook — concrete commands (ALL NOT MEASURED)

Both AVDs from D9: `lclock_api35` (FULL, lens/AGSL), `lclock_api30` (MINIMAL, plain backdrop).
Set env for builds: `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`,
`ANDROID_HOME=/opt/homebrew/share/android-commandlinetools`, `$JAVA_HOME/bin` first on PATH.

1. **Build/test gate**: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`;
   `./gradlew testDebugUnitTest` (33 JVM classes). **NOT MEASURED — starts T0.6.**
2. **Install**: `adb install -r app/build/outputs/apk/debug/app-debug.apk`. **NOT MEASURED.**
3. **Schedule an alarm, inspect scheduling**:
   `adb shell dumpsys alarm | grep -i expressiveclock` (adapt package id) — count pending intents,
   verify one per alarm id, no duplicates after reschedule. **NOT MEASURED.**
4. **Exact-alarm permission revoke/restore**:
   `adb shell cmd appops set <pkg> SCHEDULE_EXACT_ALARM ignore` / `... allow`, then
   `adb shell am broadcast -a android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` —
   re-arm occurs; `dumpsys alarm` stable. **NOT MEASURED.**
5. **Doze**: `adb shell deviceidle force-idle`, wait past alarm, `adb shell deviceidle unforce` —
   alarm still rings (`setAlarmClock` exemption). **NOT MEASURED.**
6. **Background kill**: `adb shell am kill <pkg>` while timer running — timer still expires once;
   `dumpsys alarm` shows one pending expiry. **NOT MEASURED.**
7. **Time / timezone change**:
   `adb shell date -s 20261204.1200` (or `adb shell settings put global auto_time 0`),
   `adb shell settings put global time_zone_id Europe/London` — no early/late ring; timer drift < 10 ms;
   `getprop persist.sys.timezone`. **NOT MEASURED.**
8. **Reboot recovery**: `adb reboot`, wait `adb shell getprop sys.boot_completed` = 1, check
   `dumpsys alarm` re-armed and timer clamped/recovered. **NOT MEASURED.**
9. **Ringing UI**: `adb shell am start -n <pkg>/.alarm.AlarmRingActivity` (or fire a short alarm) —
   full-screen intent appears over keyguard on API 35; heads-up on API 30 if capability absent. **NOT MEASURED.**
10. **Render/performance**: `adb shell dumpsys gfxinfo <pkg> framestats` on both AVDs; check glass
    prototype frame times. **NOT MEASURED.**
11. **Python helper suites**: `python3 -m pytest tests/ -v` (4 files: widget adb, alarm fallback,
    live widgets, native font profiles). **NOT MEASURED.**
12. **Accessibility**: `adb shell uiautomator dump /sdcard/window.xml && adb pull /sdcard/window.xml`
    — verify content descriptions on dock/ring controls. **NOT MEASURED.**

## 6. Test inventory (verified by `find … | wc -l`)

- **33 JVM test files** under `app/src/test/java/app/expressiveclock/`, grouped by area:
  - alarm (4): `AlarmEditsTest`, `DateUpcomingAlarmTest`, `SoundPlaybackTest`, `UpcomingAlarmTest`
  - core (3): `AlarmConfirmationDurationTest`, `DateAlarmTest`, `TimerAdjustmentTest`
  - data (3): `CredentialStorageTest`, `DateAlarmCodecTest`, `WorldCityCodecTest`
  - overlay (5): `ExpandedCardLayoutTest`, `FullscreenVisibilityTest`, `IslandGeometryTest`,
    `IslandProfileTest`, `MechanicalTickerTest` (overlay tests to be dropped with overlay code)
  - ui (5): `AlarmConfirmationPresenterTest`, `GlobeRotationTest`, `MechanicalTextTest`,
    `StartupNavigationTest`, `StartupPageTest`
  - ui/screens (10): `CityDaylightTest`, `ClockHandMotionTest`, `PillLabelFitTest`,
    `StopwatchSizingTest`, `TimerLayoutTest`, `WideClockPagesTest`, `WorldClockDetailsGeometryTest`,
    `WorldClockHeaderVisibilityTest`, `WorldClockSnapTest`, `WorldClockTimeTest`
  - ui/sheets (1): `LocationChoicesTest`
  - widget (2): `DigitalTextFitTest`, `WidgetFontPolicyTest`
  (Counts reconciled at T0.6: 4+3+3+5+5+10+1+2 = 33 files/suites; `ui/screens` was miscounted as 8.)
- **4 Python files** under `tests/`: `test_adb_widget_test.py`, `test_alarm_fallback.py`,
  `test_live_widgets.py`, `test_native_font_profiles.py` — pure `unittest` resource/asset-contract
  probes (no device or ADB commands); identified, **NOT RUN**.

**Execution status (2026-12-07, V0 verification):**
- `./gradlew assembleDebug testDebugUnitTest --console=plain` → `EXIT=0` (`BUILD SUCCESSFUL in 22s`).
  `app/build/test-results/testDebugUnitTest/*.xml`: **48 suites / 215 tests / 0 failures / 0 errors / 0 skipped** (48 `.kt` test files match 48 XML suites).
- `python3 -m unittest discover -s tests -v` → `EXIT=0` (`Ran 12 tests in 0.019s`, `OK`; `pytest` is not installed in Python 3.15).
- **Emulator `lclock_api35` (API 35, FULL tier, `-gpu swiftshader_indirect`)**:
  - `adb install -r app/build/outputs/apk/debug/app-debug.apk` → `Success` (`EXIT=0`).
  - Verified 0 crashes (`adb logcat -d -b crash` empty).
  - Visually verified all 4 dock tabs (`Clock`, `Alarms`, `Timers`, `Stopwatch`) + Settings -> Appearance -> `Liquid Glass & Motion` expanded preview (`Soft Frost · Auto · System`, `Tier: Full · Motion: Standard`), preset switch to `Prismatic`, and `Full-screen alarms off` degraded banner after `cmd appops set app.expressiveclock.debug USE_FULL_SCREEN_INTENT ignore` + `ON_RESUME`.
  - Verified `dumpsys alarm` counts: 2 `FIRE` + 2 `UPCOMING` alarms with 2 default alarms enabled; toggling `6:40 AM` off reduced active `FIRE`/`UPCOMING` alarms to 1 `FIRE` + 1 `UPCOMING` (no duplicate `PendingIntent`s).
  - Started 1-min Timer → `TIMER_EXPIRED` scheduled; `am kill app.expressiveclock.debug` preserved `TIMER_EXPIRED` in `dumpsys alarm` and relaunch resumed countdown at `00:00:44`.
  - `dumpsys deviceidle force-idle` + `unforce` preserved `FIRE`/`UPCOMING`/`TIMER_EXPIRED` alarms.
  - `settings put global auto_time_zone 0` + `service call alarm 3 s16 Europe/London` completed without crash; `auto_time_zone` restored to `1`.
  - `dumpsys gfxinfo app.expressiveclock.debug framestats`: foreground SwiftShader software rendering measured 19 frames (50th pct 1950ms due to CPU SwiftShader + RenderEffect blur/lens); backgrounded (`KEYCODE_HOME`) measured **0 frames rendered** (`Janky frames: 0`, `Contexts: 1 (stopped = 1)`).
- **Emulator `lclock_api30` (API 30, MINIMAL tier, `-gpu swiftshader_indirect`)**:
  - `adb install -r app/build/outputs/apk/debug/app-debug.apk` → `Success` (`EXIT=0`), `ro.build.version.sdk=30`.
  - Verified 0 crashes (`adb logcat -d -b crash` empty), onboarding completion, Clock tab, and running Stopwatch (`00:03.60` with `Lap`, `Reset`, `Stop`).
  - Verified `dumpsys alarm`: 2 `FIRE` + 2 `UPCOMING` alarms; backgrounded `dumpsys gfxinfo` measured **0 frames rendered** (`Total frames rendered: 0`).
- **Honest limitations / NOT MEASURED on device**:
  - Physical phone `5B271XEBF3XDF0` was `unauthorized` initially and detached before verification, so physical-device testing was not run.
  - Real `adb reboot` Direct Boot pre-unlock alarm ringing, real wall-clock `date -s` jump, `AlarmRingActivity` live firing/audio playback, and `SCHEDULE_EXACT_ALARM` revocation banner (which only triggers on API 31–32 because API 33+ declares `USE_EXACT_ALARM` per `AndroidManifest.xml:14-17`) were not exercised live on emulator (covered by JVM unit tests and API 35 FSI banner check).
  - API 30 verification covered Clock and Stopwatch UI + `dumpsys alarm` + background `gfxinfo`; Alarms, Timers, and Settings screens were visually verified on API 35 only.

**Final re-verification (2026-12-08, post-rename, on `main`):**
- `./gradlew assembleDebug testDebugUnitTest --console=plain` → `EXIT=0` (`BUILD SUCCESSFUL`);
  `testDebugUnitTest --rerun-tasks` → `EXIT=0` (fresh execution, directly observed).
  `app/build/test-results/testDebugUnitTest/*.xml`: **32 suites / 155 tests / 0 failures / 0 errors /
  0 skipped**. This supersedes the earlier 48 suites / 215 tests figure above: the
  `app.expressiveclock` → `app.lclock` package-by-feature rename consolidated the test tree.
  All result XMLs carry `app.lclock.*` class names (verified: 32 app.lclock refs, 0 expressiveclock refs).
- `python3 -m unittest discover -s tests -v` → `EXIT=0` (`Ran 12 tests`, `OK`).
- Launch component confirmed by manifest grep: `app.lclock.LauncherActivity` (alias for `.MainActivity`).
- APK at `~/Downloads/ExpressiveClock-debug.apk` (25,500,105 bytes), SHA-256
  `e32f15d774db618fb33d3a36757a3bf03ee9d19fca2ec5293df7d09e3d2e4824`, matching build output.
- **NOT TESTED**: physical-device testing was explicitly skipped by the user on 2026-12-08;
  no adb install/launch/screencap/gfxinfo was run on Pixel `5B271XEBF3XDF0`. Emulator results above
  remain the only device verification on record.
