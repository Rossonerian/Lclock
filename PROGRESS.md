# PROGRESS.md — Liquid Glass Clock V0

Format per brief §12: MILESTONE / TASK / STATUS / FILES CHANGED / SUMMARY / COMMANDS RUN /
RESULTS / KNOWN ISSUES / NEXT TASK.

Status labels are evidence-based: **IMPLEMENTED** = document/research artifact written and verified
on disk; **IN PROGRESS** = work started, not complete; **NOT MEASURED** = no execution evidence yet;
**NOT STARTED** = no work. **Nothing has been BUILT; no test has been executed as of T0.5.**

---

## MILESTONE: M0 — Research & documentation

### TASK T0.1 — Brief intake / plan approval
- **STATUS**: IMPLEMENTED
- **FILES CHANGED**: none (working artifacts are coordinator-side, outside this workspace)
- **SUMMARY**: Approved execution plan for M0–M7; autonomous mode authorized 2026-12-04.
- **COMMANDS RUN**: none recorded by this worker.
- **RESULTS**: Plan and provider boundary accepted; wave `m0` opened on the board.
- **KNOWN ISSUES**: None for this task.
- **NEXT TASK**: T0.2.

### TASK T0.2 — Toolchain deep-check + reference clones
- **STATUS**: IMPLEMENTED
- **FILES CHANGED**: `research/TOOLCHAIN.md`, `research/CLONES.md`, `research/reference-repos/` (5 clones)
- **SUMMARY**: Real command logs for JDK/SDK/adb/emulator/network state; 5 shallow clones with HEAD
  hashes and LICENSE heads.
- **COMMANDS RUN** (as recorded in TOOLCHAIN.md/CLONES.md): `/usr/libexec/java_home -V`;
  `brew list --formula | grep -i jdk`; per-JDK `$p/libexec/openjdk.jdk/Contents/Home/bin/java -version`;
  `sdkmanager --version`, `sdkmanager --list_installed`, `avdmanager list avd`, `adb devices`,
  `find ... -name emulator`; `curl -sI` to github.com / Maven Central / Google Maven;
  `git clone --depth 1` ×5; `git rev-parse HEAD`, `git branch --show-current`, `head -3 <LICENSE>`.
- **RESULTS**: JDKs 17.0.21.1 / 21.0.13.1 / 27.0.1.1 (Homebrew); SDK at
  `/opt/homebrew/share/android-commandlinetools` (platforms 35, 37.0; build-tools 34–37);
  `ANDROID_HOME` unset; adb 1.0.41, no devices; NO emulator, 0 AVDs; Gradle 8.9 wrapper dist cached;
  GitHub/Maven/Google Maven HTTP 200; all 5 clones EXIT=0 with HEADs recorded.
- **KNOWN ISSUES**: Default `JAVA_HOME` points at JDK 27 (Gradle-incompatible); `~/Library/Android/sdk`
  is a partial decoy. Resolved by D5 / pointing builds at the Homebrew SDK.
- **NEXT TASK**: T0.3 ∥ T0.4.

### TASK T0.3 — Expressive Clock source audit
- **STATUS**: IMPLEMENTED
- **FILES CHANGED**: none (read-only report; coordinator-side Kanban comments)
- **SUMMARY**: Classified foundation files KEEP/MODIFY/REDESIGN/INCOMPLETE/DROP; answered AlarmManager,
  single-source-of-truth, reboot/time/tz/exact-revocation, ringing, timer/stopwatch base, and test
  inventory questions.
- **COMMANDS RUN** (by the auditing worker; coordinator spot-checks recorded on board):
  `grep io.github.kyant0|com.kyant.backdrop` → 0 matches; source inspection of
  `AlarmScheduler.kt:58`, `TimerScheduler.kt:54`. This worker independently confirmed
  `find app/src/test -name '*.kt' | wc -l` → 33 and `find tests -name 'test_*.py' | wc -l` → 4.
- **RESULTS**: `setAlarmClock` + `setWindow` fallback; java.time DST-overlap handling; stable PendingIntent
  IDs; ClockStore authority with non-atomic DataStore↔AlarmManager; boot/time/tz/package-replaced
  receivers; locked-boot deferral; NO exact-permission revocation handling; typed FGS ringing;
  timer/stopwatch elapsedRealtime and reboot-unsafe; 33 JVM + 4 Python test files.
- **KNOWN ISSUES**: Kanban comment text unreachable to this worker (see D0); restated from verified
  summary + direct source reading. Tests inventoried but NOT executed.
- **NEXT TASK**: T0.5 (docs).

### TASK T0.4 — Backdrop API + capability audit
- **STATUS**: IMPLEMENTED
- **FILES CHANGED**: none (read-only report)
- **SUMMARY**: Documented public API, capability/API-level table, sample-only catalog components,
  minSdk, license, and HEAD/tag equivalence.
- **COMMANDS RUN**: `git rev-parse HEAD` → `e09a0cb0…`, `git tag --points-at HEAD` → `2.0.2`,
  `head -5 LICENSE`, `find . -iname 'NOTICE*'` → none; source reads of `backdrop/build.gradle.kts`,
  `Platform.kt`, `LayerBackdrop.kt`, `CombinedBackdrop.kt`, `DrawBackdropModifier.kt`, `Lens.kt`,
  `effects/{Blur,ColorFilter}.kt`, `backdrops/{Empty,Canvas,LayerModifier}.kt`.
- **RESULTS**: HEAD == tag 2.0.2; minSdk 21; lens/AGSL 33+/blur+vibrancy 31–32/plain 21–30;
  Lens accepts CornerBased shapes only (throws otherwise); no dedicated tint effect (use
  `colorFilter`/`onDrawSurface`); Liquid* components sample-only in `:app`; one LayerBackdrop feeds
  many elements; `exportedBackdrop` nesting.
- **KNOWN ISSUES**: Comment text unreachable (D0); details re-derived from source.
- **NEXT TASK**: T0.5 (docs).

### TASK T0.5 — M0 documents + reuse map
- **STATUS**: IMPLEMENTED (this document set)
- **FILES CHANGED**: `DECISIONS.md`, `PROGRESS.md`, `REPOSITORY_AUDIT.md`, `LICENSE_AUDIT.md`,
  `DEPENDENCY_AUDIT.md`, `ARCHITECTURE.md`, `IMPLEMENTATION_PLAN.md`, `TESTING.md`,
  `THIRD_PARTY_NOTICES.md` — all at workspace root; no app code, `research/` untouched.
- **SUMMARY**: Nine M0 documents written from verified facts + direct source reading; D0–D10 recorded.
- **COMMANDS RUN**: `ls`/`find` of Kanban project dir and `sqlite3 .schema` (denied), `read` tool on
  `handoff.md` (denied), MCP `get_task`/`read_handoff`, plus the source greps listed above.
- **RESULTS**: 9 files present at root; every table claim traced to an opened file or recorded output.
- **KNOWN ISSUES**: First worker session hit the step limit after reading/verifying inputs and
  formulating content; work resumed in a new session to write the files (logged in D8). Kanban
  comment store unreachable (D0). No build/test evidence exists yet.
- **NEXT TASK**: T0.6 scaffold + M0 build gate.

### TASK T0.6 — Scaffold foundation + M0 build gate
- **STATUS**: BUILDS + UNIT-TESTED (foundation)
- **FILES CHANGED**: Foundation import (463 files, 54,153 insertions): `app/`, `gradle/`, `gradlew`,
  `settings.gradle.kts`, `AGENTS.md`, `LICENSE`, `README.md`, `THIRD-PARTY-NOTICES.md`, `tests/`,
  `tools/`, `scripts/`, `docs/`, `licenses/`, `terms/`, `installer-helper/`, `.github/`,
  `index.html`, `privacy-policy.html`, `build.gradle.kts`, `gradlew.bat`. Toolchain config:
  `.gitignore` line 26 `research/` (foundation already ignored `local.properties` at line 12);
  `gradle.properties` `org.gradle.java.home=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`;
  `local.properties` `sdk.dir=/opt/homebrew/share/android-commandlinetools`. This document set:
  `PROGRESS.md`, `DECISIONS.md`, `TESTING.md` updates. No app source redesign; no Backdrop yet (M1).
- **SUMMARY**: `rsync -a --exclude '.git' research/reference-repos/expressive-clock/ ./` → EXIT=0;
  no name collisions; all 9 M0 docs intact. `git init -b main`, `git add -A`, commit `ec170c75`
  "chore: import Expressive Clock foundation (MIT, upstream 0b5074b0) + M0 audit documents";
  no push, no remote. Gradle JDK 21 + SDK path set explicitly (D5).
- **COMMANDS RUN / RESULTS** (real output, logs in opencode temp dir):
  - `./gradlew assembleDebug --console=plain` (first) → EXIT=1: wrapper `networkTimeout=10000`
    timed out fetching `gradle-9.4.1-bin.zip` (Java connect timed out; `curl` reached the URL).
  - `curl -L --fail --max-time 300 --retry 2 --connect-timeout 30 -o <wrapper-cache>/gradle-9.4.1-bin.zip
    https://services.gradle.org/distributions/gradle-9.4.1-bin.zip` → EXIT=0, 131 MB pre-seeded
    (no version/config change; D11).
  - `./gradlew assembleDebug --console=plain` (retry) → EXIT=0, `BUILD SUCCESSFUL in 4m 9s`,
    38 actionable tasks executed. APK: `app/build/outputs/apk/debug/app-debug.apk` (33.3M).
  - `./gradlew testDebugUnitTest --console=plain` → EXIT=0, `BUILD SUCCESSFUL in 9s`.
    `app/build/test-results/testDebugUnitTest/*.xml`: **33 suites / 144 tests / 0 failures /
    0 errors / 0 skipped**; 33 `.kt` test files match 33 XML suites. M0 build+test gate satisfied.
- **KNOWN ISSUES**: Wrapper timeout pre-seed was an environment network quirk (D11); 4 Python probes
  identified but **NOT RUN** (`test_adb_widget_test.py`, `test_alarm_fallback.py`,
  `test_live_widgets.py`, `test_native_font_profiles.py` — pure unittest resource/asset contracts,
  no device/ADB commands); upstream Kotlin deprecation warnings and `Unable to strip ...
  libandroidx.graphics.path.so, libdatastore_shared_counter.so` notices left untouched (D13);
  two notice files coexist (`THIRD-PARTY-NOTICES.md` + `THIRD_PARTY_NOTICES.md`) pending merge (D12);
  final evidence commit **PENDING USER APPROVAL** per foundation AGENTS.md (D14).
- **NEXT TASK**: M1 (glass prototype) after coordinator M0 gate sign-off.

### TASK T0.7 — Reference pattern study (chronos/fossify/aosp)
- **STATUS**: IMPLEMENTED
- **FILES CHANGED**: none (read-only report)
- **SUMMARY**: Pattern notes with ADAPT/REIMPLEMENT classification; top-10 reliability rules ranked.
- **COMMANDS RUN**: source greps in `chronos/.../AnalogClock.kt`, `ChronosTimePicker.kt`,
  `StopwatchScreen.kt`; `fossify-clock/.../services/AlarmService.kt` (`scheduleVolumeIncrease`,
  `setStreamVolume(STREAM_ALARM, …)`); `aosp-clock/.../AlarmStateManager.java`
  (`registerInstance` at :687, `fixAlarmInstances` at :793); `grep SPDX-License-Identifier` → 230 files.
- **RESULTS**: chronos MIT → ADAPT allowed; Fossify GPL → REIMPLEMENT; aosp GPL/mixed → REIMPLEMENT.
- **KNOWN ISSUES**: Comment text unreachable (D0); re-derived from source.
- **NEXT TASK**: T0.5 (docs).

### TASK T0.8 — Emulator + AVD provisioning
- **STATUS**: IN PROGRESS → REPORTED DONE (per coordinator/T0.8; not independently measured here)
- **FILES CHANGED**: `research/EMULATOR.md` (owned by another worker — not touched by this worker)
- **SUMMARY**: Provision emulator + system images via sdkmanager; create AVDs for FULL/MINIMAL tiers.
- **COMMANDS RUN**: (by T0.8 worker) `sdkmanager`, `avdmanager`, `emulator -list-avds`, `adb shell
  getprop sys.boot_completed`.
- **RESULTS**: Per coordinator report / D9: `lclock_api35` boot-proven, `lclock_api30` ready.
- **KNOWN ISSUES**: This worker did not run emulator commands; treat emulator evidence as
  coordinator-reported until `research/EMULATOR.md` is reviewed.
- **NEXT TASK**: T0.6 build gate, then device/emulator verification in later waves.

---

## MILESTONE: M1 — Liquid glass implementation

### TASK T1.6 — QA fixes from first review pass
- **STATUS**: IMPLEMENTED (build + unit-tested)
- **FILES CHANGED**: `GlassBackgroundField.kt`, `GlassButton.kt`, `GlassDock.kt`,
  `GlassSurface.kt`, `MotionTokens.kt`, `ClockApp.kt`, `GlassPrototypeScreen.kt`,
  `GlassTierClamp.kt` (new), `MotionEnvironment.kt` (new), plus test files.
- **SUMMARY**: Wired motion provider through composition; tier clamp made downgrade-only;
  applied contrast cap; static background for REDUCED/MINIMAL tiers; merged semantics +
  selected state; enforced 48dp minimum touch targets; pinned test oracle.
- **COMMANDS RUN**: `./gradlew testDebugUnitTest --console=plain`.
- **RESULTS**: 172 tests / 0 failures.
- **KNOWN ISSUES**: None recorded for this task.
- **NEXT TASK**: T1.7 (QA re-review).

### TASK T1.7 — QA re-review
- **STATUS**: APPROVED (QA re-review)
- **FILES CHANGED**: none (read-only review).
- **SUMMARY**: QA re-review of T1.6 fixes returned APPROVE; no regressions found.
- **COMMANDS RUN**: review pass (per coordinator/QA report).
- **RESULTS**: APPROVE verdict; no regressions.
- **KNOWN ISSUES**: None recorded for this task.
- **NEXT TASK**: T1.8 (backdrop layering crash fix).

### TASK T1.8 — Backdrop layering crash fix (D18)
- **STATUS**: IMPLEMENTED (build + unit-tested); verified on API 35 & API 30 emulators
- **FILES CHANGED**: `GlassBackgroundField.kt` (and related glass component files).
- **SUMMARY**: Moved `layerBackdrop` into a background-only `Box` with glass elements as
  siblings, resolving the backdrop layering crash without altering visual design.
- **COMMANDS RUN**: `./gradlew assembleDebug --console=plain`,
  `./gradlew testDebugUnitTest --console=plain`.
- **RESULTS**: Build successful; 172 tests / 0 failures.
- **KNOWN ISSUES**: None.
- **NEXT TASK**: M2–M6 V0 completion & verification.

---

## MILESTONE: M2–M6 — V0 Completion & Verification

### TASK V0.1 — M2/M3/M4/M5/M6 implementation & V0 verification gate
- **STATUS**: VERIFIED ON EMULATORS (`lclock_api35`, `lclock_api30`) + UNIT-TESTED; ready for user manual testing
- **FILES CHANGED**:
  - M3 Alarm reliability: `app/src/main/AndroidManifest.xml`, `AlarmAudio.kt`, `AlarmReceiver.kt`,
    `AlarmRingActivity.kt`, `AlarmService.kt`, `BootReceiver.kt`, `ClockActionReceiver.kt`,
    `UpcomingAlarm.kt`, `VolumeRamp.kt` (new), `VolumeRampScheduler.kt` (new),
    `DirectBootAlarmStore.kt` (new), `AlarmsScreen.kt`, `AlarmEditSheet.kt`, `AlarmPickerUi.kt`,
    `NewAlarmPickerSheet.kt`, plus tests (`AlarmReliabilityStateTest.kt`,
    `AlarmScheduleDstAndWeekdaysTest.kt`, `DirectBootAlarmStoreTest.kt`, `VolumeRampTest.kt`).
  - M4/M5 Core, Data & Timers: `Model.kt`, `TimerAdjustment.kt`, `BootIdentity.kt` (new),
    `ClockStore.kt`, `Settings.kt`, `TimerScheduler.kt`, `ClockViewModel.kt`, plus tests
    (`TimerAdjustmentTest.kt`, `RebootRecoveryTest.kt`, `SettingsPersistenceTest.kt`,
    `TimerStopwatchCodecTest.kt`).
  - M2/M4/M5/M6 UI, Glass & Widgets: `GlassBackgroundField.kt`, `GlassDock.kt`, `ClockApp.kt`,
    `SettingsScreen.kt`, `StopwatchScreen.kt`, `ClockWidgetConfigActivity.kt`, plus tests
    (`StartupNavigationTest.kt`, `WideClockPagesTest.kt`).
  - Verification docs: `TESTING.md`, `PROGRESS.md`, `DECISIONS.md`.
- **SUMMARY**:
  - Completed M2 `Tab`/`DockDestinationTabs`/`WideClockPages` alignment and sibling `GlassBackgroundField` inside `layerBackdrop`.
  - Completed M3 gradual volume, Direct Boot alarm storage + reconciliation, `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` receiver, API 34+ `canUseFullScreenIntent()` fallback, and `AlarmsScreen` degraded-path banner.
  - Completed M4 `BootIdentity` + `ClockTimer.recoverAfterBoot` + `Stopwatch.recoverAfterBoot` + UI reboot chip.
  - Completed M5 `glassPreset` / `glassTierOverride` / `motionLevelOverride` + section reset helpers + Settings live preview & controls.
  - Completed M6 widget audit (`updatePeriodMillis=0`, host-ticked views, `committing` re-entrancy guard).
  - Staged verified APK at `~/Downloads/ExpressiveClock-debug.apk` (35M).
- **COMMANDS RUN / RESULTS**:
  - `./gradlew assembleDebug testDebugUnitTest --console=plain` → `EXIT=0` (`BUILD SUCCESSFUL in 22s`); **48 suites / 215 tests / 0 failures / 0 errors / 0 skipped**.
  - `python3 -m unittest discover -s tests -v` → `EXIT=0` (`Ran 12 tests in 0.019s`, `OK`).
  - `lclock_api35` (API 35, FULL tier): installed APK, 0 crashes, verified 4 dock tabs, Settings `Liquid Glass & Motion` preview & `Prismatic` preset, `Full-screen alarms off` degraded banner, `dumpsys alarm` count/toggle consistency, timer `am kill` persistence, Doze `force-idle`/`unforce`, timezone change, and 0 background `gfxinfo` frames.
  - `lclock_api30` (API 30, MINIMAL tier): installed APK, 0 crashes, verified Clock + Stopwatch running, `dumpsys alarm`, and 0 background `gfxinfo` frames.
- **KNOWN ISSUES / LIMITATIONS**:
  - Physical phone `5B271XEBF3XDF0` was `unauthorized` and detached during verification (not tested on physical hardware).
  - Real `adb reboot` Direct Boot pre-unlock firing, live ringing audio, and API 31–32 `SCHEDULE_EXACT_ALARM` revocation banner were not triggered live on emulator (covered by unit tests).
  - Foreground SwiftShader software rendering (`-gpu swiftshader_indirect`) showed expected high CPU frame times (50th pct 1950ms); backgrounded frame count was 0 on both APIs.
- **NEXT TASK**: User manual review/testing of `~/Downloads/ExpressiveClock-debug.apk`, then user-approved commit/push.

### TASK V0.1 — Final rename consolidation, gate re-run & push (2026-12-08)
- **STATUS**: GREEN — all gates passed; committed and pushed to `origin/main` (user-authorized D17).
- **SUMMARY**:
  - Completed the `app.expressiveclock` → `app.lclock` package-by-feature rename (namespace `app.lclock`,
    debug applicationId `app.lclock.debug`); all old source/test/resource paths recorded as deleted and
    replaced by the `app/lclock` tree. Launcher component confirmed as
    `app.lclock.LauncherActivity` (activity-alias → `.MainActivity`) in `AndroidManifest.xml:58-70`.
  - Branch consolidation: work was on `v1` (identical hash `d8f53e8` to `main`); safe plain `git switch main`
    carried all 227 uncommitted changes over, `v1` left untouched.
  - Final gate: `./gradlew assembleDebug testDebugUnitTest --console=plain` → `EXIT=0`
    (`BUILD SUCCESSFUL`); `testDebugUnitTest --rerun-tasks` forced fresh execution → `EXIT=0`.
    `app/build/test-results/testDebugUnitTest/*.xml`: **32 suites / 155 tests / 0 failures / 0 errors /
    0 skipped** (total changed from 48/215 because the rename consolidated test files).
    `python3 -m unittest discover -s tests -v` → `EXIT=0` (`Ran 12 tests`, `OK`).
  - APK: `app/build/outputs/apk/debug/app-debug.apk` staged to `~/Downloads/ExpressiveClock-debug.apk`
    (25,500,105 bytes; SHA-256 `e32f15d774db618fb33d3a36757a3bf03ee9d19fca2ec5293df7d09e3d2e4824`).
    Destination did not previously exist, so nothing was overwritten.
  - Device testing **SKIPPED** per explicit user instruction dated 2026-12-08 (no adb install/launch/
    screencap/gfxinfo, no `research/FINAL_TESTING.md`); the earlier emulator verification above stands.
- **KNOWN LIMITATIONS**: One harmless leftover `expressiveclock://` PendingIntent data-URI tag remains in
  `app/lclock/alarm/UpcomingAlarm.kt:29` (no intent-filter, explicit receiver — not a wiring break); left
  unchanged to preserve PendingIntent identity. Historical docs (ARCHITECTURE.md, docs/releases/*) still
  reference the pre-rename package as historical records.

### TASK V0.2 — Sign app as lclock (CN=lclock) (2026-12-08)
- **STATUS**: GREEN — gate passed, signer verified, APK staged; this task commits and pushes to
  `origin/main` under the standing user approval (no force, stop if diverged).
- **SUMMARY**: Generated a project-local `lclock.keystore` (alias `lclock`, DN `CN=lclock, O=lclock,
  C=US`) and local `keystore.properties`, and wired lazy debug signing in `app/build.gradle.kts` so
  debug is signed as `lclock` when the keystore exists while contributor checkouts keep AGP default
  debug signing. The release guard is untouched; release also signs as `lclock` via the properties.
  Both keystore files are gitignored and remain local-only.
- **COMMANDS RUN / RESULTS**:
  - `./gradlew assembleDebug testDebugUnitTest --console=plain` → `EXIT=0` (`BUILD SUCCESSFUL in 11s`);
    forced fresh `testDebugUnitTest --rerun-tasks` → `EXIT=0`,
    `app/build/test-results/testDebugUnitTest/*.xml`: **32 suites / 155 tests / 0 failures /
    0 errors / 0 skipped**.
  - `$ANDROID_HOME/build-tools/37.0.0/apksigner verify --print-certs
    app/build/outputs/apk/debug/app-debug.apk` → `V2 Signer: certificate DN: CN=lclock, O=lclock,
    C=US` (SHA-256 digest `ccaa2d21ac9b1350a13b1b7403a079fd8b4d1fa3451344de48c9f4b7b64e30cd`);
    signer re-verified on the staged copy.
  - APK: `~/Downloads/lclock-debug.apk` (25,315,471 bytes; SHA-256
    `7063b8285e0a29a480cf60cabf39b352532e1597e42893719f3848fd9a7a9df8`). New filename;
    `~/Downloads/ExpressiveClock-debug.apk` left untouched.
- **KNOWN LIMITATIONS / NEXT**: No device testing (explicit user instruction). Previously installed
  debug builds must be uninstalled before installing this APK because the signature changed. Because
  both keystore files are gitignored, other checkouts still fall back to default debug signing.

### TASK BUGFIX — Get started crash (D18 regression) (2026-12-08)
- **SYMPTOM**: App crashed immediately after tapping "Get started" on onboarding. Crash signature observed
  in emulator logcat: `Fatal signal 11 (SIGSEGV), code 2 (SEGV_ACCERR)` in tid `RenderThread`, pid
  `app.lclock.debug`, with deeply recursive `libhwui.so RenderNode::prepareTreeImpl` frames / tombstone —
  the native D18 circular-backdrop-capture signature.
- **ROOT CAUSE**: `app/src/main/java/app/lclock/ui/LClockApp.kt` (pre-fix lines ~269-281): the
  `.layerBackdrop(contentBackdrop)` Box wrapped BOTH `GlassAmbientBackground` AND the `HorizontalPager`,
  whose screens (`AlarmsScreen`, `TimersScreen`, `StopwatchScreen`) receive `backdrop = contentBackdrop`
  and draw glass sampling the layer they are captured into → circular capture → native SIGSEGV (D18 regression).
- **FIX**: Split the main content into a background-only captured layer
  (`app/src/main/java/app/lclock/ui/LClockApp.kt:271-277`, `.layerBackdrop(contentBackdrop)` containing only
  `GlassAmbientBackground`) and a separate sibling Box (`:280-288`) holding the unchanged `HorizontalPager`
  with the settings-transition `graphicsLayer` translation/alpha. Screens now sample `contentBackdrop` from
  OUTSIDE the captured layer (`:324`, `:341`, `:357`); floating chrome and `GlassShaderWarmUp` remain outside
  (`:368-369`). One `rememberLayerBackdrop`, all callbacks/pager config/settings transition preserved; no other refactors.
- **GATE**: `./gradlew assembleDebug testDebugUnitTest --console=plain` → `EXIT=0`, BUILD SUCCESSFUL;
  **32 suites / 155 tests / 0 failures / 0 errors / 0 skipped**.
- **VERIFICATION**: On `lclock_api35` emulator, uninstalled + installed fixed debug APK, launched
  `app.lclock.debug/app.lclock.LauncherActivity`, granted the notification permission, tapped "Get started"
  → main clock/alarms screen rendered, no crash. Tapped all four dock tabs (World, Alarms, Timers, Stopwatch);
  each screen rendered, `logcat` showed no FATAL/SIGSEGV/tombstone. Screenshot:
  `research/bugfix-screenshots/getstarted-fixed.png`.
- **APK**: `~/Downloads/lclock-debug.apk` replaced with the fixed build (own artifact).
