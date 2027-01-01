# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
Notes for the earlier Expressive Clock versions are in `docs/releases/`.

## [Unreleased]

### Added
- Hold to stop alarms (1.2 seconds).
- Undo after deleting an alarm.
- Quick-start timers (1, 2, 5, 10 min) and keypad entry.
- Fastest and slowest lap markers in the stopwatch.
- Solid mode through Reduce transparency.
- Missed-alarm notice.
- Tablet layout.

### Changed
- Redesigned Clock, Alarms, Timers, Stopwatch, Settings, and ringing screens.
- Example alarms start turned off.
- App renamed to lclock.

### Fixed
- Alarms ring before the first unlock after a restart.
- Dismissing one timer no longer cancels others.
- City list crash.
- Ringing time hard to read before first unlock.
- App icon was white on white.
- With notifications turned off, a ringing alarm could not be stopped from the app.
- Typing an alarm time could change the digits and save the wrong time.
- Snoozing a late alarm past midnight skipped it the next night.
- Cancelling a timer also stopped a ringing alarm.
- A timer that ended while the phone was off gave no notice.
- A possible crash when an alarm was deleted just as it started ringing.
- Text cut off at the largest text size, in Timers and Stopwatch.
- Restored widgets could lose their settings.
- The Time format setting only changed the Clock tab. It now also changes alarms and the ringing screen.
- The alarm message covered the "Rings in" time.

### Removed
- The battery-optimization permission, which was never used.
- The system "set alarm" and "set timer" actions, because the app ignored the time asked for.
- The widget editor's bin button, which did not delete the widget.
