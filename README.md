# Background Notifier

Posts a local notification 5 seconds after Start and then every 30 seconds, also when
the app is closed. Kotlin, Jetpack Compose, minSdk 26, targetSdk 36. No server or Firebase.

## Install the APK
[Download app-debug.apk](installable%20apk/app-debug.apk), open it on a phone running Android 8.0 or newer,
and allow installs from unknown sources if asked.

## Screenshots
| 1 | 2 | 3 | 4 |
|---|---|---|---|
| <img src="screenshot/1.jpeg" width="200"> | <img src="screenshot/2.jpeg" width="200"> | <img src="screenshot/3.jpeg" width="200"> | <img src="screenshot/4.jpeg" width="200"> |

## Run
- Android Studio: open this folder, let Gradle sync, run the `app` configuration.
- Command line: `./gradlew assembleDebug` (JDK 17+, Android SDK 36). The APK is at
  `app/build/outputs/apk/debug/app-debug.apk`.
- Unit tests: `./gradlew testDebugUnitTest`

## Background approach: foreground service

| Option | Why not / why |
|---|---|
| WorkManager | Periodic work has a 15 minute minimum, and timing is not guaranteed. |
| AlarmManager (exact, while idle) | Heavily throttled in Doze (about once every 9 minutes). Needs exact-alarm access. |
| **Foreground service** | Runs while the user can see it is running; can keep a 30 s schedule. |

Details:
- A **partial wake lock** keeps the CPU awake, otherwise the timer stretches with the
  screen off. It has a timeout and is released on Stop.
- Service type **specialUse**: no other type describes a reminder timer. `dataSync` has a
  daily time limit on Android 15 and cannot be started from `BOOT_COMPLETED`. Publishing on
  Play would require justifying this type in review.
- `START_STICKY` asks Android to recreate the service if it is killed.
- `BootReceiver` resumes after reboot or app update if notifications were on.
- `SharedPreferences` stores on/off and the count: two small values, no extra library needed.

## Structure
- `ui/` Compose screen and ViewModel
- `service/` service, start/stop commands, boot receiver, schedule
- `notification/` channels and notification building
- `data/` persisted state

## Permissions
`POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`.

## Behaviour notes
- Each Start begins a new count at 1. The count continues across restarts while on.
- Each reminder replaces the previous one, so the shade does not fill up.

## Known limits
- **Force stop** ends the service and blocks the boot receiver until the app is opened again.
  Opening the app then restarts the reminders.
- **Phone-maker battery managers** (often Xiaomi, Oppo, Vivo, Realme, OnePlus, Huawei,
  Samsung) may close the app. Set battery use to "Unrestricted" and allow auto-start if offered.
- After a reboot, reminders resume once the phone has been **unlocked** for the first time.
- Holding a wake lock **uses battery**. This is the cost of a 30 second interval.
- On Android 14+ the permanent notification can be swiped away; the service keeps running.
- Focus / Do Not Disturb modes can silence reminders.
# Notification-Builder