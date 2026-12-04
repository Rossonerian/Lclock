# LICENSE_AUDIT.md — license evidence and obligations

Evidence source: `research/CLONES.md` §2 (real `git rev-parse HEAD`, `git branch --show-current`,
`head -3 <LICENSE>`, `du -sh` output) plus direct reads of the license texts and SPDX headers.
Decisions D2/D3 in DECISIONS.md.

---

## 1. Per-repository license evidence

| Repo | Local path | HEAD / branch | License file + head lines (verbatim) | Effect |
|---|---|---|---|---|
| `samuelbeckman/expressive-clock` | `research/reference-repos/expressive-clock` | `0b5074b0…` / `main` | `LICENSE`: "MIT License" / "Copyright (c) 2026 Rayane Bouafia" | Foundation — copy permitted; MIT notice retained (D1, D2). |
| `Kyant0/AndroidLiquidGlass` | `research/reference-repos/android-liquid-glass` | `e09a0cb0…` / `kmp` (tag `2.0.2`) | `LICENSE`: "Apache License / Version 2.0, January 2004" | Artifact `backdrop-android:2.0.2` used; Apache-2.0 attribution in notices (D6). |
| `mickykhd/chronos` | `research/reference-repos/chronos` | `dbc5b8f5…` / `main` | `LICENSE`: "MIT License" / "Copyright (c) 2026 mickykhd" | Patterns may be ADAPTed with MIT attribution. |
| `FossifyOrg/Clock` | `research/reference-repos/fossify-clock` | `099aa413…` / `main` | `LICENSE`: "GNU GENERAL PUBLIC LICENSE / Version 3, 29 June 2007" | GPL-3.0 — REIMPLEMENT only, no code copied (D3). |
| `fcelar/clock` (aosp-clock) | `research/reference-repos/aosp-clock` | `5bd72d60…` / `main` | `LICENSE`: "GNU GENERAL PUBLIC LICENSE / Version 3, 29 June 2007"; also `LICENSE-Apache-2.0` present | Mixed `GPL-3.0-only` and `Apache-2.0 AND GPL-3.0-only` SPDX headers (230 files, `grep SPDX-License-Identifier`) with no clean directory split → REIMPLEMENT only. |

No clone failed (CLONES.md §4: all five `git clone --depth 1` exited 0). No license file was edited.

## 2. GPL constraints

- GPL-3.0 (`fossify-clock`, `aosp-clock`) requires any derivative work to be licensed GPL-3.0 and its
  source made available on distribution. Copying even a single function would infect the app license.
- `aosp-clock` cannot be cherry-picked per-file: the same package mixes `GPL-3.0-only` and
  `Apache-2.0 AND GPL-3.0-only` headers, and there is no clean GPL-free directory boundary. The safe
  path is to read for behavior and write fresh Kotlin from the spec.
- Therefore: **no GPL code is copied**. Gradual volume, presets, widget config, alarm recovery,
  Direct Boot, missed/snooze/dismiss behavior are independently implemented. This is a hard rule, not
  a preference (reversal would require relicensing the whole app GPL-3.0 and a line-by-line audit).

## 3. App license decision (D2)

The app is **MIT**, matching the foundation (`expressive-clock/LICENSE`). Rationale: permissive,
compatible with Apache-2.0 Backdrop and MIT patterns; GPL would be an unforced license change. The
decision is reversible by replacing the root `LICENSE` file, but notice obligations below survive.

## 4. Attribution obligations carried forward

- **MIT (expressive-clock, © 2026 Rayane Bouafia)**: include the MIT permission notice in the app's
  notices / about screen. Foundation-derived files keep their provenance comments.
- **MIT (chronos, © 2026 mickykhd)** and **MIT dotted-map (© 2021 Basile Bruneau)**: attribution text
  reproduced in `THIRD_PARTY_NOTICES.md`; dotted-map notice already ships in the foundation's assets
  (`app/src/main/assets/licenses/world-map-notices.txt`, per foundation `THIRD-PARTY-NOTICES.md:38-42`).
- **Apache-2.0 (Backdrop, © Kyant)**: artifact is linked (not redistributed as source), but the
  license/copyright notice and a note that changes were made (if any) belong in `THIRD_PARTY_NOTICES.md`.
  Upstream has **no NOTICE file**; create our own notice entry. Apache-2.0 §4 redistribution terms apply
  if the library is ever vendored.
- **SIL OFL 1.1**: foundation bundles modified binaries `res/font/google_sans_flex.ttf`
  (© 2015 Google LLC) and `res/font/noto_sans_arabic_digits.ttf` (© 2022 The Noto Project Authors);
  OFL requires the license and copyright notices to accompany redistribution. The foundation's
  `THIRD-PARTY-NOTICES.md:9-33` documents both; this must be carried over verbatim in substance.
- **AndroidX / Kotlin / Material Symbols**: Apache-2.0 notices (copyright The Android Open Source
  Project / Google LLC / JetBrains s.r.o.), reproduced in the foundation notices and retained.
- **Trademarks**: Google, Google Sans, Material, Android, Pixel are Google LLC trademarks; no
  affiliation/endorsement is claimed (foundation notices §"Trademarks").

All such text is consolidated in `THIRD_PARTY_NOTICES.md`. No attribution obligation is satisfied by
silence.
