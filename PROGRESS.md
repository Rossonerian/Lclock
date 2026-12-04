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
- **STATUS**: NOT STARTED
- **FILES CHANGED**: none yet
- **SUMMARY**: Planned: copy foundation to root, package-by-feature per ARCHITECTURE.md, add
  `research/` to `.gitignore`, add Backdrop dep, resolve JDK/SDK env, run `./gradlew assembleDebug`
  and the test suites.
- **COMMANDS RUN**: none
- **RESULTS**: **NOT MEASURED** — no build has been run; no test executed.
- **KNOWN ISSUES**: M0 EXIT GATE not yet satisfied; JDK/SDK env must be set explicitly (D5).
- **NEXT TASK**: M1 (glass prototype) after gate passes.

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
