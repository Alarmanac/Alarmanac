# Alarmanac

An open-source alarm clock for Android that can read today's calendar events aloud
after you dismiss an alarm.

> **Status: work in progress.** The first version (MVP) is being built step by step,
> following [docs/MVP_PLAN.md](docs/MVP_PLAN.md). There is no release yet.

## Features

Working now:

- Alarm list with on/off switches; create, edit and delete alarms.
- One-time and repeating alarms (pick the days of the week), optional label.
- Exact alarms with `AlarmManager.setAlarmClock`, correct across daylight-saving
  changes.
- Ringing: the default alarm sound on the alarm volume, vibration, a full-screen ring
  screen over the lock screen, Dismiss and Snooze (10 minutes). An unanswered alarm
  stops after 10 minutes.
- Alarms are scheduled again after a reboot, a clock or time-zone change and an
  app update.
- Banners on the alarm list when a setting stops alarms from working properly
  (notifications, full-screen alarms, exact alarms), with a button to the right
  settings page.
- English and Italian.

Planned for the MVP:

- Per alarm, a spoken briefing of today's calendar events after Dismiss.
- Options (12/24-hour format, light/dark theme) and an Info screen.

## Building

Requirements: a recent Android Studio, or JDK 25 and the Android SDK with API 37.

```
./gradlew assembleDebug        # build the debug APK
./gradlew test                 # unit tests
./gradlew lint                 # Android lint
./gradlew installDebug         # install on a connected device
./gradlew connectedDebugAndroidTest   # instrumented tests on a device
```

Minimum Android version: 12 (API 31).

## Permissions and why they are needed

| Permission | Why |
|---|---|
| `USE_EXACT_ALARM` (Android 13+), `SCHEDULE_EXACT_ALARM` (Android 12) | Ring at the exact time. |
| `POST_NOTIFICATIONS` | Show the ringing notification and the ring screen. |
| `USE_FULL_SCREEN_INTENT` | Show the ring screen over the lock screen. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` | Keep playing the alarm while the app is in the background. |
| `VIBRATE`, `WAKE_LOCK` | Vibrate and keep the device awake while ringing. |
| `RECEIVE_BOOT_COMPLETED` | Schedule the alarms again after a reboot. |
| `READ_CALENDAR` (planned) | Read today's events for the spoken briefing; asked only when you turn the briefing on. |

## Privacy

- No `INTERNET` permission: the app cannot send anything anywhere.
- No Google Play Services, Firebase, analytics or ads.
- Calendar events (planned feature) are read from the calendars already on your
  device, only when the briefing is spoken. They are never stored or sent.

## Contributing

To report a bug, use "Report a bug" in the app's ⋮ menu, or open a
[new issue](https://github.com/Alarmanac/Alarmanac/issues/new/choose). Both need a
GitHub account. The in-app entry opens the form in the browser with the app version,
Android version, phone model and app language filled in; the app itself sends nothing.

See [CONTRIBUTING.md](CONTRIBUTING.md). Third-party material and its licenses are
listed in [THIRD_PARTY.md](THIRD_PARTY.md); changes in [CHANGELOG.md](CHANGELOG.md).

## License

Alarmanac is free software, released under the
[GNU General Public License v3.0](LICENSE).

Source code: <https://github.com/Alarmanac/Alarmanac>
