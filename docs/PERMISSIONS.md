# Permissions and privacy

## Permissions

| Permission | Why |
| :--- | :--- |
| `USE_EXACT_ALARM` | Ring at the exact minute. |
| `SCHEDULE_EXACT_ALARM` | The same, on Android 12 and 12L only. |
| `POST_NOTIFICATIONS` | Show alarms and timers. |
| `USE_FULL_SCREEN_INTENT` | Show the ringing screen over the lock screen. |
| `RECEIVE_BOOT_COMPLETED` | Schedule alarms again after a restart. |
| `FOREGROUND_SERVICE` | Keep ringing in the background. |
| `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` | The service type Android requires for a ringing alarm. |
| `VIBRATE` | Vibrate for alarms and timers. |
| `WAKE_LOCK` | Keep the phone awake while ringing. |

## Privacy

lclock has no `INTERNET` permission, so it cannot send data itself. There is no account, advertising or analytics. Your alarms and settings stay on the phone, except that Android's own backup may include them.

[Back to the README](../README.md)
