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
