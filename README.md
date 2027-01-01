# lclock

lclock is an offline alarm, clock, timer and stopwatch app for Android phones and tablets, for people who want a clock with no account, ads or tracking.

It is a fork of [Material Clock](https://github.com/rbouaf/material-clock) by [Rayane Bouafia](https://github.com/rbouaf), by way of [Expressive Clock](https://github.com/samuelbeckman/expressive-clock) by [samuelbeckman](https://github.com/samuelbeckman). Much of the app, including its alarm, timer and stopwatch core, comes from their work.

![Platform: Android 8.0 or newer](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
[![Licence: MIT](https://img.shields.io/badge/licence-MIT-blue)](LICENSE)

<img src="docs/images/clock.webp" width="270" alt="The Clock tab: an analog clock, a button for the next alarm at 6:40 AM, and a world clock list with San Francisco, London and Tokyo" />

[More screenshots](docs/SCREENSHOTS.md) · [Settings and build options](docs/CONFIGURATION.md) · [Permissions and privacy](docs/PERMISSIONS.md) · [Report a problem](https://github.com/Rossonerian/Lclock/issues)

**Status:** alpha (`1.0.0-alpha01`). No APK is published and the app is not in any store, so you have to build it yourself. Keep a second alarm for anything important.

## Why it exists

A clock app should ring on time and needs no internet connection to do it. lclock keeps the alarm core of the projects it comes from, and adds a simpler layout, glass-style controls and more protection against missed or accidentally stopped alarms.

## Features

- **Alarms your way.** Repeat on chosen days or ring once on a date. Each alarm has its own label, sound and vibration, and can get louder gradually.
- **Hard to stop by accident.** Hold Stop for 1.2 seconds to end an alarm. Snooze takes one tap. If an alarm rings out, a notice tells you.
- **World clock without internet.** Search over 34,000 places stored in the app.
- **Several timers at once.** Type a time or use a quick start button, and add a minute while a timer runs.
- **Stopwatch with laps.** The fastest and slowest laps are marked.
- **Widgets and tiles.** Analog and digital home screen widgets you can restyle, and Quick Settings tiles for alarms, timers and the stopwatch.
- **Your look.** Light, dark or black background, Material You or a chosen accent, and solid controls if you do not like glass.

## What this fork changes

Compared with the Expressive Clock version it started from (`0.1.21`, commit `0b5074b0`):

- **New look:** redesigned Clock, Alarms, Timers, Stopwatch, Settings and ringing screens, with glass-style controls built on [Backdrop](https://github.com/Kyant0/AndroidLiquidGlass).
- **New alarm behaviour:** hold to stop, a gradual volume option and a missed alarm notice.
- **Alarm fixes:** for example, alarms ring even if another app will not give up the sound, and one damaged record no longer loses the other alarms.
- **Removed:** the floating timer "island" with its overlay and accessibility service, the rotating globe, and the overlay and battery-optimisation permissions.
- **Renamed:** the app is now lclock (`app.lclock`), so it installs beside Expressive Clock and does not share its data.

See [CHANGELOG.md](CHANGELOG.md) for more.

## Install

You need:

- JDK 21, with `JAVA_HOME` set to its folder
- Android SDK with platform 37.2, with `ANDROID_HOME` set to its folder ([Android Studio](https://developer.android.com/studio) can install it)
- A phone with Android 8.0 or newer and USB debugging turned on, or an emulator

```sh
git clone https://github.com/Rossonerian/Lclock.git
cd Lclock
./gradlew -Dorg.gradle.java.home="$JAVA_HOME" installDebug
```

To get only the APK, run `assembleDebug` instead. The file is `app/build/outputs/apk/debug/app-debug.apk`. No signing key is needed.

Keep the `-Dorg.gradle.java.home` part, because `gradle.properties` holds a path from one computer.

## Usage

- **Set an alarm:** open Alarms, tap **+**, choose a time and days, then tap **Save**. The top of the tab shows how long until it rings.
- **Start a timer:** open Timers and tap a quick start time, or tap **+** to type one.

When Android asks, allow notifications. Settings shows whether notifications, exact alarm times and full-screen alarms are allowed.

## How it works

Alarms are saved first and then handed to Android's own alarm clock service, so the app does not have to stay open. After a restart, a time change or an app update, the saved alarms are scheduled again. Timers and the stopwatch use the time since the phone started, so changing the clock does not affect them.

```mermaid
flowchart LR
    UI[Screens] --> VM[ClockViewModel]
    VM --> Store[(ClockStore)]
    VM --> Sched[AlarmScheduler]
    Boot[BootReceiver] --> Sched
    Sched --> AM[Android AlarmManager]
    AM --> Ring[AlarmService and ringing screen]
```

It is one Kotlin module that uses Jetpack Compose, Material 3 and Preferences DataStore. The code is in `app/src/main/java/app/lclock/`.

## Configuration

| Setting | Choices | Default |
| :--- | :--- | :--- |
| Snooze length | 5, 10, 15 or 20 min | 10 min |
| Silence alarm after | 5, 10 or 20 min, or never | 10 min |
| Time format | System, 12-hour or 24-hour | System |
| Reduce transparency | On or off | Off |

The [configuration guide](docs/CONFIGURATION.md) lists every setting and the release signing options.

## Development

Run the unit tests, Android lint and a debug build, then the Python script tests (Python 3):

```sh
./gradlew -Dorg.gradle.java.home="$JAVA_HOME" testDebugUnitTest lintDebug assembleDebug
python3 -m unittest discover -s tests
```

[ARCHITECTURE.md](ARCHITECTURE.md) and [TESTING.md](TESTING.md) are early design plans, so the code may differ from them.

## Limitations

- The full app has been tested on one phone, a Pixel 9a with Android 17. Other phones may behave differently.
- Ringing after a restart was tested on an emulator only. Landscape and TalkBack have not been tested on a phone.
- There are no automated tests that run on a device.
- The app is in English only.
- Notifications use the phone's time format, not the one chosen in the app.
- When several lclock notifications are grouped, expand the group to reach Snooze.

## Contributing

Bug reports and ideas are welcome in [issues](https://github.com/Rossonerian/Lclock/issues). Read [CONTRIBUTING.md](CONTRIBUTING.md) before sending code, and [SECURITY.md](SECURITY.md) to report a security problem.

## Credits

- **Original app:** [Material Clock](https://github.com/rbouaf/material-clock) by Rayane Bouafia, then [Expressive Clock](https://github.com/samuelbeckman/expressive-clock) by samuelbeckman.
- **This fork:** Hardhik Bhatia ([Rossonerian](https://github.com/Rossonerian)).
- **Glass effects:** [Backdrop](https://github.com/Kyant0/AndroidLiquidGlass) by Kyant (Apache-2.0).
- **City data:** [GeoNames](https://www.geonames.org) (CC BY 4.0).

Fonts and the full list of sources are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Licence

The source code is under the [MIT Licence](LICENSE), copyright 2026 Rayane Bouafia. The bundled fonts are under the [SIL Open Font License 1.1](licenses/OFL-1.1.txt).

Google, Google Sans, Material, Android and Pixel are trademarks of Google LLC. lclock is an independent project and is not affiliated with, sponsored by or endorsed by Google.
