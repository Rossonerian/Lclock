# Configuration

## Settings in the app

| Setting | Choices | Default |
| :--- | :--- | :--- |
| Theme | System, light or dark | System |
| Black background in dark theme | On or off | Off |
| Dynamic wallpaper color (Android 12 or newer) | On or off | On |
| Accent, when wallpaper color is off or not available | Five colors | Blue |
| Motion | System, reduced or minimal | System |
| Reduce transparency | On or off | Off |
| Snooze length | 5, 10, 15 or 20 min | 10 min |
| Silence alarm after | 5, 10 or 20 min, or never | 10 min |
| Time format | System, 12-hour or 24-hour | System |
| Start week on | System, Saturday, Sunday or Monday | System |
| Startup tab | Alarms, World Clock, Timer or Stopwatch | Alarms |
| Show seconds | On or off | Off |
| Timer vibration | On or off | On |

Label, sound, vibration and gradual volume are set for each alarm in its editor. Each widget has its own settings too.

## Build options

A debug build needs no configuration. It installs as `app.lclock.debug`, beside any release build.

A release build (`assembleRelease`) stops unless you give it your own signing key. Put these values in a `keystore.properties` file in the project folder, or pass them as Gradle properties. Git ignores that file. Never commit it or your key.

| Property | Meaning |
| :--- | :--- |
| `clockStoreFile` | Path of the keystore, from the project folder |
| `clockStorePassword` | Password of the keystore |
| `clockKeyAlias` | Name of the key |
| `clockKeyPassword` | Password of the key |

[Back to the README](../README.md)
