# DEPENDENCY_AUDIT.md — foundation inventory + the one new dependency

Source of the foundation inventory: cloned `research/reference-repos/expressive-clock/app/build.gradle.kts`
and `gradle/libs.versions.toml` (read directly), plus `settings.gradle.kts` and `gradle.properties`.
Only one new artifact is added (D6). Nothing else in M0–M7 without a written reason.

---

## 1. Build toolchain (from `gradle/libs.versions.toml`, wrapper, settings)

| Item | Version | Reason / note |
|---|---|---|
| Android Gradle Plugin (`com.android.application`) | `9.2.1` | Foundation-pinned; keep per D4. AGP 9 has built-in Kotlin — `kotlin.android` must NOT be applied (`app/build.gradle.kts:4`). |
| Kotlin / Compose plugin (`org.jetbrains.kotlin.plugin.compose`) | `2.4.0` | Foundation-pinned. |
| Gradle wrapper | `9.4.1` | `gradle/wrapper/gradle-wrapper.properties` `distributionUrl=…gradle-9.4.1-bin.zip`; no 9.x dist cached locally (TOOLCHAIN.md §1), download on first build. |
| compileSdk / minSdk / targetSdk | `37` / `26` / `36` | `app/build.gradle.kts:11,15,16`. minSdk stays 26 (D10). |
| Java source/target | `17` | `app/build.gradle.kts:69-72`. Gradle daemon JDK 21 (D5) — distinct from compile target. |
| Repositories | `google()`, `mavenCentral()`, `FAIL_ON_PROJECT_REPOS` | `settings.gradle.kts:19-25`; all reachable (HTTP 200 in TOOLCHAIN.md). |
| Foojay toolchain resolver | `1.0.0` | `settings.gradle.kts:15-17`; keep for toolchain provisioning. |
| Gradle properties | `-Xmx4096m`, parallel, caching, configuration-cache, `org.gradle.tooling.parallel=true` | `gradle.properties`; keep. |
| Single module | `include(":app")` | `settings.gradle.kts:31`; no new modules planned. |

## 2. Foundation runtime dependencies (`app/build.gradle.kts:122-156` + version catalog)

| Dependency | Version (catalog) | Reason |
|---|---|---|
| `androidx.compose:compose-bom-alpha` (platform) | `2026.07.01` | Pins ui/foundation/runtime `1.12.0-rc01` + material3 `1.5.0-alpha25` together (catalog comment :5-9). **Alpha risk**: APIs may shift between alphas; do not mix with the stable BOM. |
| `androidx.compose.material3:material3` | `1.5.0-alpha25` | Expressive components live in core material3 (catalog :26-28). **Alpha risk**; compiled against `graphics-shapes 1.0.1`, not 1.1.0 (catalog :16-18). |
| `androidx.compose.ui:ui`, `ui-text`, `ui-tooling-preview` | via BOM | Core Compose UI. |
| `androidx.compose.material:material-icons-extended` | `1.7.8` | Material Symbols icon set. |
| `androidx.core:core-ktx` | `1.19.0` | Platform compat. |
| `androidx.core:core-splashscreen` | `1.0.1` | Splash screen. |
| `androidx.activity:activity-compose` | `1.13.0` | `ComponentActivity`/`setContent`. |
| `androidx.lifecycle:lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` | `2.11.0` | MVVM StateFlow collection (`collectAsStateWithLifecycle`). |
| `androidx.datastore:datastore-preferences` | `1.2.1` | Persistence authority `ClockStore` — keep; no Room unless a future query/schema need justifies it. |
| `androidx.graphics:graphics-shapes` | `1.0.1` | RoundedRectangularShape used by Backdrop lens (also by expressive shapes). |
| `com.google.android.play:app-update`, `app-update-ktx` | `2.1.0` | In-app updates. Transitive Fragment pinned to `1.9.1` via a constraint (`:123-127`) to satisfy Play Console. |
| `androidx.compose.ui:ui-tooling` (`debugImplementation`) | via BOM | Previews in debug only. |

## 3. Test dependencies

| Dependency | Version | Reason |
|---|---|---|
| `org.json:json` | `20240303` | Real JSON codec in JVM tests (Android stubs are no-ops) — `app/build.gradle.kts:150-151`. |
| `junit:junit` | `4.13.2` | JVM unit tests. |
| `org.jetbrains.kotlin:kotlin-test` | `2.4.0` (catalog `kotlin`) | Kotlin test assertions. |
| `androidx.test:core` | `1.7.0` | AndroidX test core. |

## 4. Bundled assets (not Gradle dependencies, but redistributed)

| Asset | License | Note |
|---|---|---|
| `res/font/google_sans_flex.ttf` | SIL OFL 1.1, © 2015 Google LLC | Modified subset/merge (foundation `THIRD-PARTY-NOTICES.md:11-23`); notice carried forward. |
| `res/font/noto_sans_arabic_digits.ttf` | SIL OFL 1.1, © 2022 The Noto Project Authors | 10-glyph subset (`:25-32`); notice carried forward. |
| `assets/world-cities.tsv.gzip`, `world-cities-manifest.json` | derived from dotted-map (MIT © 2021 Basile Bruneau) + Natural Earth (public domain) | Notices in `assets/licenses/`; retained. |

## 5. The one new dependency

| Dependency | Version | Written reason |
|---|---|---|
| `io.github.kyant0:backdrop-android:2.0.2` | `2.0.2` | Only new artifact, per D6. Authentic liquid-glass lens/refraction/chromatic aberration required by the brief; cannot be reproduced by the hand-rolled `ui/Glass.kt` gradient/border. Maven-verified release 2.0.2; repo HEAD `e09a0cb0` == tag `2.0.2` (branch `kmp`); Apache-2.0, no NOTICE file; minSdk 21 (compatible with minSdk 26). |

Note: the published coordinates use the Android artifact id `backdrop-android` (the repo's
`backdrop/build.gradle.kts:88` publishes `io.github.kyant0:backdrop`; the coordinator-verified Maven
check resolved `io.github.kyant0:backdrop-android:2.0.2`). Confirm resolution at the T0.6 build gate;
if the id differs, use the published Android artifact id and record the correction here.

**Resolution result (T1.1):** Gradle resolved `io.github.kyant0:backdrop-android:2.0.2` from Maven
Central with no exclusions or forced-resolution rules. Its metadata transitively selects Compose
1.13.0 artifacts, whose AAR metadata requires compileSdk 37.1/37.2; the project therefore moved to
`compileSdk = 37` + `compileSdkMinor = 2` (D16). No version pin in `libs.versions.toml` changed.

## 6. Risks and rules

- **Alpha-version risk**: Compose BOM alpha + Material3 alpha can break source/binary compatibility
  between releases; pin exactly, never mix with the stable BOM, and capture compile errors at T0.6.
- **Gradle 9.4.1 not cached**: first build must download the distribution (network verified HTTP 200).
- **No other new dependencies**: widget config, gradual volume, direct-boot recovery, and motion are
  implemented with existing platform APIs and our own code — no new libraries. Room is explicitly
  deferred: `ClockStore`'s DataStore JSON approach is adequate for the current dataset
  (`ClockStore.kt:40-55`), and a database would add schema/migration cost without a query need.
- **Unused foundation deps** (`app-update`): keep initially to avoid unforced change; remove in a
  later wave only with a recorded reason.
