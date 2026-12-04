# THIRD_PARTY_NOTICES.md — reuse map and attribution

This app is MIT-licensed (DECISIONS.md D2). The table maps target files/patterns to their source,
license, and reuse class. **No GPL code was copied** — see the explicit statement at the end.
Attribution texts below are reproduced from the license files opened in `research/reference-repos/`
and the foundation's own `THIRD-PARTY-NOTICES.md` (read directly).

---

## 1. Reuse map

| Target (this app) | Source | License | Class |
|---|---|---|---|
| Whole app foundation (alarm/timer/stopwatch/clock engines, codecs, design system) | `samuelbeckman/expressive-clock`, HEAD `0b5074b0` | MIT © 2026 Rayane Bouafia | **KEEP / ADAPT** (D1) |
| `design/glass` Backdrop integration | `Kyant0/AndroidLiquidGlass` `backdrop` module, tag `2.0.2` | Apache-2.0 © Kyant | **ADAPT** (linked artifact; D6/D7) |
| `design/components` Liquid-style controls (only if used) | `android-liquid-glass/app/.../catalog/components/{LiquidButton,LiquidToggle,LiquidSlider,LiquidBottomTabs}.kt` | Apache-2.0 © Kyant | **ADAPT — sample code, attribution required** |
| Analog clock face geometry / smooth sweep | `chronos/ui/components/AnalogClock.kt` (`drawLine`, sweep comment) | MIT © 2026 mickykhd | **ADAPT** |
| Dial time picker | `chronos/ui/components/ChronosTimePicker.kt` | MIT © 2026 mickykhd | **ADAPT** |
| Stopwatch layout / laps | `chronos/ui/stopwatch/StopwatchScreen.kt` | MIT © 2026 mickykhd | **ADAPT** |
| Alarm UX structure | `chronos/ui/alarm/*` | MIT © 2026 mickykhd | **ADAPT** |
| Gradual-volume ramp (`design`/`alarms.ringing`) | `FossifyOrg/Clock/services/AlarmService.kt` (`scheduleVolumeIncrease`) | GPL-3.0 | **REIMPLEMENT** (spec only) |
| Timer presets / widget configuration | `FossifyOrg/Clock/helpers/Config.kt`, `activities/Widget*ConfigureActivity.kt` | GPL-3.0 | **REIMPLEMENT** |
| Alarm registration / recovery / missed / snooze / dismiss / Direct Boot | `fcelar/clock/alarms/AlarmStateManager.java` (`registerInstance` :687, `fixAlarmInstances` :793), `PackageReplacedReceiver.java`, `AlarmInitReceiver.java` | GPL-3.0-only / Apache-2.0 AND GPL-3.0-only (mixed SPDX) | **REIMPLEMENT** |
| Bundled fonts `res/font/google_sans_flex.ttf`, `noto_sans_arabic_digits.ttf` | Google Fonts / Noto Project (via foundation) | SIL OFL 1.1 | **KEEP / redistribute with notice** |
| Dotted world map data | `NTag/dotted-map` via foundation assets | MIT © 2021 Basile Bruneau | **KEEP / notice shipped in assets** |

## 2. MIT attribution texts

**Expressive Clock** (`expressive-clock/LICENSE`, head verified in `CLONES.md`):
```
MIT License

Copyright (c) 2026 Rayane Bouafia
```
Permission notice: "Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the 'Software'), to deal in the Software without
restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute,
sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions: The above copyright notice and this
permission notice shall be included in all copies or substantial portions of the Software. THE
SOFTWARE IS PROVIDED 'AS IS', WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED..."

**Chronos** (`chronos/LICENSE`):
```
MIT License

Copyright (c) 2026 mickykhd
```
Same MIT permission notice applies to adapted pattern code.

**Dotted map** (foundation `app/src/main/assets/licenses/world-map-notices.txt`, referenced at
`THIRD-PARTY-NOTICES.md:38-42`):
```
Copyright (c) 2021 Basile Bruneau — MIT License
```
Underlying map data from Natural Earth are public domain (credit voluntary).

## 3. Apache-2.0 attribution

**Backdrop / AndroidLiquidGlass** (`android-liquid-glass/LICENSE`):
```
Apache License
Version 2.0, January 2004
http://www.apache.org/licenses/
```
- Artifact: `io.github.kyant0:backdrop-android:2.0.2`, © Kyant, repository
  `https://github.com/Kyant0/AndroidLiquidGlass`. The upstream repo has **no NOTICE file**, so this
  entry is our notice. Apache-2.0 §4 requires the license copy and attribution on redistribution;
  note any modifications made to adapted catalog components.
- Jetpack Compose / AndroidX / Material Symbols / `androidx.graphics:graphics-shapes`: © The Android
  Open Source Project / Google LLC, Apache-2.0 (as listed in the foundation's notices §"Libraries").
- Kotlin standard library: © JetBrains s.r.o., Apache-2.0.

## 4. SIL OFL 1.1 fonts (from foundation notices, carried forward verbatim in substance)

- **Google Sans Flex** — `Copyright 2015 Google LLC`; license SIL Open Font License 1.1
  (`licenses/OFL-1.1.txt` in the foundation). Modified: per-script woff2 subsets from
  `fonts.gstatic.com` converted to TTF and merged; outlines/design space/variable axes unchanged.
  No Reserved Font Name declared. The OFL grants no rights in the Google name or trademarks.
- **Noto Sans Arabic** — `Copyright 2022 The Noto Project Authors (https://github.com/notofonts/arabic)`;
  OFL 1.1. Modified: 10-glyph subset (U+0660–0669 Eastern Arabic digits) for the widget.

OFL requires the copyright + license notice to accompany any redistribution of the font software;
both notices must stay in this file and in any shipped about/licenses screen.

## 5. Trademarks

Google, Google Sans, Material, Material Design, Android and Pixel are trademarks of Google LLC. This
project is not affiliated with, sponsored by, or endorsed by Google. The Material 3 Expressive
research-concept renders are Google's copyright and are not bundled; only measurements taken from
them are reproduced (foundation notices §"What this app is a recreation of").

## 6. Explicit statement: no GPL code copied

No source code, shader, algorithm text, or resource from `FossifyOrg/Clock` (GPL-3.0) or
`fcelar/clock` (GPL-3.0 / mixed SPDX headers) has been copied into this project. Those repositories
were studied for behavior only; all functionality inspired by them — gradual volume, timer presets,
widget configuration, alarm registration/recovery, missed-alarm handling, snooze/dismiss rules, Direct
Boot — is independently written Kotlin. Consequently this app does not inherit GPL-3.0 obligations
and remains MIT.
