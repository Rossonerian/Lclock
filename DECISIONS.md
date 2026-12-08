# DECISIONS.md — Liquid Glass Clock V0, M0 decisions log

Scope: M0 (2026-12-04, autonomous mode). Every entry states the decision, its rationale, and how it
can be reversed. Source traces point to files opened during M0 or to recorded command output in
`research/TOOLCHAIN.md` / `research/CLONES.md` and the coordinator-verified audit summaries.
Nothing here is an invented "previous decision" — where a fact could not be independently opened,
the source is named explicitly.

---

## D0 — Kanban-comment store unreachable; audits restated from verified summaries + direct source reading

- **Decision**: The detailed T0.3/T0.4/T0.7 audit reports live as comments in the project-local
  Kanban store (`/Users/rossonerian/Library/Application Support/OpenCodeTeam/projects/f947f8598f2c22020750/`,
  `tasks.sqlite`). Both `sqlite3` via shell and the `read` tool were refused with
  `permission.rejected: external_directory`; the MCP `get_task` tool returns task metadata but no
  comments. Therefore the M0 documents restate the coordinator-accepted audit facts and re-derive
  every table row from direct reading of the cloned sources under `research/reference-repos/`.
  This fallback is explicitly authorized by the T0.5 brief.
- **Rationale**: Sandbox policy forbids access outside the active project; no read-comments tool
  exists. Direct source reading is the only traceable path available to this worker.
- **Reversibility**: Fully reversible — once the coordinator (who can read the store) supplies the
  raw comment text, any row in the M0 docs can be reconciled verbatim. No decision below depends on
  unverified content; all are cross-checked against opened files.

## D1 — Case B: foundation is Expressive Clock

- **Decision**: Workspace was empty and not a git repo (`research/TOOLCHAIN.md` §1, `CLONES.md`), so
  the app is built from a copy of `samuelbeckman/expressive-clock` (MIT, © 2026 Rayane Bouafia,
  HEAD `0b5074b0e1be238d3679ce597fffc00cb7f33913`) imported at workspace root in T0.6.
- **Rationale**: Case B per brief; the foundation already supplies alarm/timer/stopwatch/clock
  engines, tests, and a coherent design system — cheaper and safer than greenfield.
- **Reversibility**: Reversible pre-T0.6 (choose another base or greenfield). Post-T0.6 it becomes a
  large refactor; the copy is a plain directory copy, so it can be replaced wholesale.

## D2 — App license: MIT

- **Decision**: The app ships under the MIT License, matching the foundation. Apache-2.0 adapted
  sample code keeps its attribution in `THIRD_PARTY_NOTICES.md`; OFL-1.1 fonts and the dotted-map
  MIT notice from the foundation are carried forward.
- **Rationale**: Foundation is MIT (CLONES.md §2). MIT is permissive and compatible with the
  Apache-2.0 Backdrop artifact. Choosing GPL would be gratuitous and would conflict with D3.
- **Reversibility**: Change the root `LICENSE` file; notice obligations in `THIRD_PARTY_NOTICES.md`
  persist regardless of the app license.

## D3 — GPL reference repos are study-only / REIMPLEMENT

- **Decision**: `fcelar/clock` (aosp-clock) and `FossifyOrg/Clock` are read for *patterns only*, never
  copied. Their algorithms (gradual volume, timer presets, widget config, alarm recovery, Direct
  Boot, missed/snooze/dismiss rules) are re-implemented independently in our own Kotlin.
- **Rationale**: Both are GPL-3.0 (CLONES.md §2); aosp-clock carries mixed `GPL-3.0-only` and
  `Apache-2.0 AND GPL-3.0-only` SPDX headers across 230 files with no clean directory split, so no
  file can be safely lifted. Copying would force the whole app to GPL-3.0, contradicting D2.
- **Reversibility**: Reversible only by relicensing the whole app GPL-3.0 and auditing every line —
  treated as effectively irreversible; hence the hard REIMPLEMENT rule.

## D4 — Keep foundation build versions; alpha BOM risk noted

- **Decision**: Preserve AGP `9.2.1`, Kotlin/Compose plugin `2.4.0`, Gradle wrapper `9.4.1`
  (`gradle/wrapper/gradle-wrapper.properties`), `compileSdk 37`, `minSdk 26`, `targetSdk 36`,
  Compose BOM `compose-bom-alpha:2026.07.01`, Material3 `1.5.0-alpha25` (from
  `app/build.gradle.kts` + `gradle/libs.versions.toml`). Do not adopt the newer upstream Backdrop
  toolchain (AGP `9.5.3`/Kotlin `2.4.21`/CMP `1.13.0`, read from its `libs.versions.toml`).
- **Rationale**: The brief forbids unforced upgrades; the foundation comments state the alpha BOM is
  deliberate (stable M3 1.4.0 lacks expressive components; pinning 1.5.0-alpha25 on the stable BOM
  links half of Compose at the wrong version).
- **Reversibility**: Reversible (single version-catalog edit) but must be a deliberate, tested wave —
  alpha BOM churn and AGP/Kotlin coupling make ad-hoc upgrades risky. Risk accepted and logged.

## D5 — Gradle JDK = 21

- **Decision**: Build with `openjdk@21` 21.0.13.1, `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`
  (with `$JAVA_HOME/bin` first on PATH; beware the Homebrew `java`/`javac` shim pointing at JDK 27).
- **Rationale**: `research/TOOLCHAIN.md` §3 — JDK 27 (default `java`) cannot run the cached Gradle
  (needs Gradle 9.8+, unavailable); JDK 21 is within Gradle 8.9+/9.4.1 supported range and clears
  AGP's ≥17 requirement with headroom. JDK 17 is the safe fallback.
- **Reversibility**: One environment/`gradle.properties` change; JDK 17 or 21 both acceptable.

## D6 — Only new dependency: `io.github.kyant0:backdrop-android:2.0.2`

- **Decision**: Add exactly one new artifact, `io.github.kyant0:backdrop-android:2.0.2`, to achieve
  the authentic lens/refraction glass required by the brief. No other new dependencies in M0–M7
  without a written justification.
- **Rationale**: Maven-verified release 2.0.2 (2026-12-02); repo HEAD `e09a0cb0` == tag `2.0.2`
  (branch `kmp`), Apache-2.0. The foundation's current glass is hand-rolled
  (`ui/Glass.kt: GlassBackdrop/glass`), not Backdrop — confirmed by source reading.
- **Reversibility**: Reversible (one Gradle line); removing it reverts M1 to the hand-rolled glass,
  with a visible fidelity loss.

## D7 — Replace hand-rolled glass with Backdrop in M1

- **Decision**: In M1, swap `ui/Glass.kt` glass treatment for `Backdrop` (`rememberLayerBackdrop` +
  `Modifier.drawBackdrop`); keep one `LayerBackdrop` feeding many glass elements, use
  `exportedBackdrop` for nested glass. Gate M1 on a glass prototype before other screens are reworked.
- **Rationale**: Brief requires authentic glass; Backdrop is the only dependency added (D6).
- **Reversibility**: Reversible at the design layer (glass component boundary); M1 gate exists
  precisely to catch fidelity/API-level problems early.

## D8 — Execution deviations (recorded, not normalized)

- **Decision**: (a) Coordinator shell remained `permission.rejected` even after permissions were
  enabled → verification/implementation commands run through leased feature-engineer workers, with
  the coordinator inspecting recorded outputs; (b) `core-engineer` model is region-blocked by org
  privacy settings → implementation routed to `feature-engineer`; (c) `principal-architect` hit step
  limits mid-audit → sessions were resumed to finish the reports. T0.5 itself hit a step limit after
  reading all inputs and formulating content, then resumed to write the files.
- **Rationale**: Tool/model constraints observed during M0 (board task #1 evidence + handoff).
- **Reversibility**: Operational only — disappears when shell permission/model availability is fixed.

## D9 — Emulator provisioning via sdkmanager; boot-proven AVDs

- **Decision**: Provision emulator + system images with `sdkmanager` under
  `/opt/homebrew/share/android-commandlinetools` (`JAVA_HOME=openjdk@21`) to obtain
  VERIFIED-ON-EMULATOR evidence. Recorded outcome per T0.8 / coordinator report: AVD
  `lclock_api35` (FULL tier, boot-proven via `sys.boot_completed`) and `lclock_api30` (MINIMAL tier,
  no RenderEffect) are ready.
- **Rationale**: `research/TOOLCHAIN.md` §1–2 found no emulator/AVDs; UI and API-level fallback
  verification requires real devices. API 30 exercises the 21–30 plain-backdrop path.
- **Reversibility**: AVDs are disposable (recreate via `avdmanager`); no app code depends on them.
  This worker did not independently run the emulator — status is as reported by T0.8.

## D10 — minSdk stays 26

- **Decision**: Keep `minSdk = 26` from the foundation; do not lower it to Backdrop's minimum.
- **Rationale**: Backdrop supports API 21+ (`backdrop/build.gradle.kts:13 minSdk=21`), so it imposes
  no downgrade. Raising/lowering minSdk would change the supported-device contract for no benefit;
  the brief fixes the foundation's floor. The 21–30 effect-skip path still applies to API 26–30.
- **Reversibility**: A one-line Gradle change with a device-support consequence; not planned.

## D11 — Gradle 9.4.1 wrapper distribution pre-seeded via curl

- **Decision**: The first `./gradlew assembleDebug` failed (EXIT=1) because the wrapper's
  `networkTimeout=10000` expired while Java connected to the redirect target for
  `gradle-9.4.1-bin.zip`; `curl -L` reached the same URL and downloaded 131 MB (EXIT=0) into the
  wrapper cache (`~/.gradle/wrapper/dists/gradle-9.4.1-bin/arn2x92ynaizyzdaamcbpbhtj/`). The retry
  built successfully. No wrapper URL, Gradle version, or build config was changed.
- **Rationale**: Environment network quirk, not a project/toolchain mismatch; the required version
  (D4) must stay pinned. Pre-seeding the standard cache is the minimal non-invasive fix.
- **Reversibility**: Fully reversible — deleting the cache entry restores stock wrapper behaviour;
  the project itself is untouched.

## D12 — Both notice files retained; merge deferred

- **Decision**: The foundation's `THIRD-PARTY-NOTICES.md` and our M0 `THIRD_PARTY_NOTICES.md` both
  remain at root (distinct filenames, no overwrite). Reconciling them is a documented later task.
- **Rationale**: Both carry real attribution obligations (foundation MIT/Apache/OFL notices vs. our
  audit of the same plus Backdrop). Merging content is beyond the scaffold gate and risks dropping
  a notice if rushed.
- **Reversibility**: Fully reversible — a later task merges them into one file and deletes the
  duplicate.

## D13 — Upstream build warnings recorded, not silently fixed

- **Decision**: Build output's Kotlin deprecation/`!!` warnings and the `Unable to strip ...
  libandroidx.graphics.path.so, libdatastore_shared_counter.so` notice are left unchanged; only
  toolchain config was touched.
- **Rationale**: T0.6 is a scaffold gate; fixing upstream source warnings would silently expand
  scope and risk behaviour changes. They are pre-existing, non-fatal, and do not block the gate.
- **Reversibility**: Each warning can be addressed in a dedicated later wave with its own tests.

## D14 — Commit policy after the import commit

- **Decision**: Foundation `AGENTS.md` requires explicit approval before commits. The import commit
  `ec170c75` was made under the user's 2026-12-04 full-autonomy grant and the T0.6 brief's explicit
  commit instruction; coordinator is asked to ratify it. No further commits (including the pending
  "local toolchain config + M0 build gate evidence" commit) are made until the user decides.
  No push and no remote were performed.
- **Rationale**: User/project governance takes priority over the brief's default commit step once
  the foundation's approval rule entered scope. Reversibility of the import commit itself is high
  (`git revert`/reset available locally), but git-history operations also need user approval.
- **Reversibility**: User can approve, ratify, or revert; the working tree evidence already exists
  in `PROGRESS.md`/`TESTING.md` regardless of commit state.

## D15 — Incremental glass migration under the existing namespace

- **Decision**: M1 adds `app.expressiveclock.design.glass.*` (GlassStyle, GlassPresets, GlassTier,
  GlassTierResolver, GlassDebugOverlay) alongside the existing app code. The full package rename to
  the `ARCHITECTURE.md` target layout is deferred; `ui/Glass.kt` stays working and untouched until a
  later task replaces it. No production screen is rewired by T1.1.
- **Rationale**: `AGENTS.md` requires preserving the existing architecture and visual design; a
  namespace-wide rename in the same change as a new dependency and capability tiering would be
  unverifiable and risk unrelated UI regressions. Additive packages make each step independently
  reversible and let the M1 prototype gate test glass before any screen depends on it.
- **Reversibility**: High — delete the new `design/glass` packages and their tests, and revert the
  Gradle dependency entries; zero changes to existing screens are needed to roll back.

## D16 — compileSdk 37.0 -> 37.2 forced by Backdrop's AAR metadata

- **Decision**: Installed `platforms;android-37.2` via `sdkmanager` and set `compileSdk = 37` plus
  `compileSdkMinor = 2` (AGP 9 minor-version DSL) in `app/build.gradle.kts`. AGP/Kotlin/Compose BOM
  versions are unchanged; no dependency exclusions or forced-resolution rules were added.
- **Rationale**: `io.github.kyant0:backdrop-android:2.0.2` resolves, but its Gradle metadata pulls
  Compose 1.13.0 artifacts, and `checkDebugAarMetadata` failed with dependencies requiring
  compileSdk 37.1 (Compose) / 37.2 (Backdrop) while the project was at 37.0. The platform is the
  minimum that satisfies every resolved AAR. `sdkmanager --list` offered 37.1 and 37.2; 37.2 is the
  installed, highest stable revision available.
- **Reversibility**: Two-line Gradle change plus an SDK install; removing the Backdrop dependency
  allows reverting to plain `compileSdk = 37`. Toolchain versions, `minSdk`, and `targetSdk` are
  untouched.

## D17 — Display name "lclock", new GitHub remote, commit/push authorization

- **Decision**: The user created `Rossonerian/Lclock` on 2026-12-05 and requested the app be renamed
  to `lclock`. This resolves D14's pending question: the user's new repo authorizes local commits and
  a push to `https://github.com/Rossonerian/Lclock.git`. Push remains gated on a green build/tree and
  is owned by task #16; this task makes no commit and no push.
- **Implementation**: Only `launcher_name` and `app_name` in `app/src/main/res/values/strings.xml`
  become `lclock`, plus `rootProject.name = "lclock"` in `settings.gradle.kts`. Package names,
  namespace, `applicationId`, widget labels and all UI code are unchanged per D15's incremental
  migration decision. `git remote add origin` and `git fetch origin` both succeeded; the repo is
  empty (no remote refs / no `origin/main`), so there is no divergence to resolve.
- **Rationale**: A display-name-only rename avoids bundling a package migration into a build-greening
  wave. The new remote is user-created and explicitly supplied, so it is the authorized push target.
- **Reversibility**: High — revert the two string values, `rootProject.name` and the remote URL.
  Nothing was pushed by this task.

## D18 — Native SIGSEGV in glass prototype: layerBackdrop captured its own glass

- **Root cause (coordinator-verified)**: `Modifier.layerBackdrop(backdrop)` was applied to the root
  `Box` of `GlassPrototypeScreen.kt`, which contained BOTH `GlassBackgroundField` (the backdrop
  content) AND every glass element that samples the backdrop. The layer therefore captured itself:
  a circular dependency during layer preparation, crashing natively in libhwui
  `prepareTreeImpl/pinImages` (SIGSEGV). Both the API 35 emulator and a Pixel on API 37 crashed
  before the fix, so this was not device- or API-specific.
- **Decision**: Restructure `GlassPrototypeScreen` so an outer `Box(Modifier.fillMaxSize())` (no
  `layerBackdrop`) holds two siblings: (1) `Box(Modifier.fillMaxSize().layerBackdrop(backdrop))`
  containing ONLY `GlassBackgroundField(Modifier.fillMaxSize())`, and (2) the `Column` carrying the
  debug overlay, buttons, preset/tier/theme switchers, glass sheet and dock. Exactly one
  `rememberLayerBackdrop()` remains at the composable root; all glass consumers still sample it.
- **Rationale**: Matches the library sample pattern in `BackdropDemoScaffold.kt:66-78`, where
  `layerBackdrop` sits on the background only and glass elements are siblings. This preserves the
  intended visual design and D7's single-backdrop architecture while removing the capture cycle.
  No other file, dependency or build version was changed.
- **Verification / reversibility**: Gated on `assembleDebug` and `testDebugUnitTest` (172 tests);
  native rendering fix itself requires on-device re-verification, which is the next task. Reversible
  by restoring the single-root-Box layout, which also restores the crash.

## D19 — V0 Verification Scope & Unprivileged Shell Limits (2026-12-07)

- **Decision**: Verify V0 using `./gradlew assembleDebug testDebugUnitTest --console=plain` (48 suites /
  215 JVM tests), `python3 -m unittest discover -s tests -v` (12 tests), and both provisioned AVDs
  (`lclock_api35` FULL tier and `lclock_api30` MINIMAL tier). Stage the verified debug APK at
  `~/Downloads/ExpressiveClock-debug.apk`. Do not fabricate or skip-claim physical-device checks when
  `5B271XEBF3XDF0` is `unauthorized`/detached.
- **Rationale**: Protected system broadcasts (`SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` from
  shell `uid=2000`) throw `SecurityException`, and on API 33+ `USE_EXACT_ALARM` (`AndroidManifest.xml:14`)
  keeps `AlarmManager.canScheduleExactAlarms()` true. Therefore, live banner verification on API 35
  used `cmd appops set app.expressiveclock.debug USE_FULL_SCREEN_INTENT ignore` + `ON_RESUME`, while
  exact-alarm permission fallback logic and Direct Boot/reboot recovery remain covered by JVM unit tests
  and `dumpsys alarm` / `am kill` / Doze checks.
- **Reversibility**: Operational/verification record only; re-running on an authorized physical device
  or API 31–32 emulator can supplement `TESTING.md` without code changes.

## D20 — Package/namespace rename to app.lclock, branch consolidation & authorized push (2026-12-08)

- **Decision**: Complete the package-by-feature rename `app.expressiveclock` → `app.lclock`
  (namespace `app.lclock`, debug applicationId `app.lclock.debug`), consolidate the uncommitted work
  onto `main` via a safe plain `git switch main` from `v1` (both at `d8f53e8`), append final verification
  results, commit, and push to `origin/main`. User explicitly authorized the branch switch, all
  commits, and the push on 2026-12-08 ("push everything fix everything and then move everything to
  main safely then go"), following D17. Device testing was explicitly cancelled the same day.
- **Rationale**: The rename tree was already green (identical gate results on both branches); no
  build/test errors remained to fix. The only source-level `expressiveclock` reference left is a
  private PendingIntent data-URI tag in `app/lclock/alarm/UpcomingAlarm.kt:29` with no matching
  intent-filter — changing it would alter PendingIntent identity, so it was deliberately preserved.
  No force-push, no branch deletion, no reset/stash/clean; `v1` was left intact.
- **Verification / reversibility**: Final gate `EXIT=0` with 32 suites / 155 tests / 0 failures /
  0 errors / 0 skipped; python suite 12/12 `OK`; APK staged at `~/Downloads/ExpressiveClock-debug.apk`
  with matching SHA-256. Reversible via a normal revert of the rename commit; documentation-only
  entries require no code changes.

## D21 — Project signing key: debug and release signed as lclock (2026-12-08)

- **Decision**: Generate a project-local keystore at the repo root (`lclock.keystore`, alias `lclock`,
  DN `CN=lclock, O=lclock, C=US`, RSA-2048, 10,000-day validity, store/key password `lclock`). Debug
  signing is wired lazily in `app/build.gradle.kts` via `signingConfigs.getByName("debug")`: when
  `lclock.keystore` exists it is used for debug; when absent (contributor checkouts) AGP's default
  debug signing still works. A local `keystore.properties` (`clockStoreFile=lclock.keystore`,
  `clockStorePassword=lclock`, `clockKeyAlias=lclock`, `clockKeyPassword=lclock`) makes release
  builds sign as `lclock` too. The explicit release guard (`verifyProductionSigning`, no debug-key
  fallback) is unchanged.
- **Rationale / credentials handling**: Both `keystore.properties` and `*.keystore` are already
  gitignored, so both files stay local-only (not committed, not force-added). Other checkouts
  therefore fall back to default debug signing and must supply their own properties/Gradle values
  before release packaging can pass the guard.
- **Caveat**: This is a V0 project convenience key, NOT a production secret — self-signed, trivial
  passwords, never use it for a published release. Changing the debug signer invalidates previously
  installed debug builds: they share applicationId `app.lclock.debug` but carry a different
  signature, so they MUST be uninstalled before installing the new APK (Android rejects an in-place
  upgrade across signature changes). No device testing was performed for this change.
- **Verification**: `./gradlew assembleDebug testDebugUnitTest --console=plain` → `EXIT=0` (32 suites /
  155 tests / 0 failures / 0 errors / 0 skipped; forced fresh `--rerun-tasks` run confirmed the same
  totals). `apksigner verify --print-certs` (build-tools 37.0.0) → `V2 Signer: certificate DN:
  CN=lclock, O=lclock, C=US`. APK `~/Downloads/lclock-debug.apk` (25,315,471 bytes; SHA-256
  `7063b8285e0a29a480cf60cabf39b352532e1597e42893719f3848fd9a7a9df8`).
- **Reversibility**: Remove the `getByName("debug")` block from `app/build.gradle.kts` and delete the
  two local ignored files; checkouts then revert to default debug signing with no committed keystore
  to clean up.
