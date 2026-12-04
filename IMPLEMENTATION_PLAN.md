# IMPLEMENTATION_PLAN.md — waves M0–M7

Dependency graph (arrow = "must precede"):

```
M0 (done: research + 9 docs + build gate T0.6)
 └─> M1 glass system (prototype gate)
      ├─> M2 clock + world-clock into Clock destination, settings shortcut
      │    └─> M5 widgets + customisation
      └─> M3 alarm reliability
           └─> M4 timer/stopwatch reliability + motion levels
                └─> M6 integration/harden
                     └─> M7 full verification + polish
```

Each wave ends with its gate; a failed gate blocks the next wave.

---

## M0 — Scaffold + build gate (task T0.6)
- **Work**: copy foundation to root (D1), package-by-feature skeleton per ARCHITECTURE.md, `research/`
  in `.gitignore`, Backdrop dep (D6), JDK/SDK env (D5), git init per coordinator authorization (no push).
- **Gate**: `./gradlew assembleDebug` succeeds **and** existing tests run (or failures documented with
  root cause in PROGRESS.md). Status labels honest — nothing is "BUILT" until this passes.

## M1 — Backdrop glass system
- **Work**: replace hand-rolled `ui/Glass.kt` with `rememberLayerBackdrop` + `Modifier.drawBackdrop`;
  one layer feeds many elements, `exportedBackdrop` for nesting; capability tiers 33+/31–32/≤30;
  Lens only with corner-based shapes; motion-level abstraction introduced.
- **Gate (glass prototype, before other screens)**: prototype renders correct glass on API 35 (lens)
  and API 30 (plain clipped + highlights) devices; no crash, acceptable frame stats. If it fails,
  revert to D7's reversible glass boundary before touching screens.

## M2 — Clock destination + navigation
- **Work**: world clock moved into Clock destination; settings via Clock shortcut; dock retained but
  re-skinned; remove overlay/accessibility machinery and its manifest entries.
- **Gate**: navigation works on compact and wide layouts; no overlay permissions remain.

## M3 — Alarm reliability
- **Work**: exact-permission revocation receiver; re-arm on revocation/restore; per-alarm sound and
  global snooze preserved; gradual volume re-implemented (from Fossify spec, no code copied);
  full-screen-intent capability checked at ring time; keep `setAlarmClock` and setWindow fallback.
- **Gate**: alarm tests pass; `dumpsys alarm` shows **no duplicate or stale PendingIntents** after
  schedule/reschedule/cancel/snooze; notification actions idempotent.

## M4 — Timer + stopwatch reliability and motion
- **Work**: explicit boot-id detection/clamp for elapsedRealtime timers and stopwatch; timer
  `setAlarmClock` justification recorded (or changed); laps/splits preserved; motion levels wired
  through `design.motion`.
- **Gate**: Doze/background-kill test passes; clock-change/DST drift **< 10 ms**; timer expiry fires
  once after process kill; reboot yields a defined (clamped) state.

## M5 — Widgets + customisation
- **Work**: analog widget adapted first; custom accent and Prismatic palette regenerated via the
  palette script; widget config per-id persistence preserved.
- **Gate**: persist/restore/remap token surfaces audited (no orphan config keys); widget renders on
  API 30 and 35 without wakeups.

## M6 — Integration hardening
- **Work**: permission flows, notification channels, direct-boot deferral, backup/restore remap,
  accessibility/semantics pass; perf pass.
- **Gate**: widget receivers cause **no unnecessary wakeups**; a11y labels complete; no exact-alarm
  gap; lint clean.

## M7 — Full verification + polish
- **Work**: execute the complete TESTING.md playbook on both AVDs; record evidence; final docs update.
- **Gate**: all §10 playbook steps PASS with recorded output; a11y + perf budgets met; known issues
  listed honestly.

---

## Feature cut order (if scope pressure arrives)

Cut in this order, from first to last:
1. Analog widget polish
2. Custom accent theming
3. Prismatic palette
4. World-clock reorder
5. Stopwatch split refinements

**Never cut**: alarm reliability (M3), Backdrop glass (M1), or the motion system (M1/M4). These are
the brief's core differentiators and the reliability gates that protect them.

## Cross-wave rules
- No new dependencies without a written DEPENDENCY_AUDIT entry (D6).
- No GPL code copied; REIMPLEMENT only (D3).
- Every status label backed by a command output; "NOT MEASURED" until executed.
- Bounded retries: 3 same-root-cause failures → stop and report to coordinator.
