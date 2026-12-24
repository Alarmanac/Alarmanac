# Alarmanac

An open-source alarm clock for Android that can read today's calendar events aloud
after you dismiss an alarm.

## Why this app exists

Until a few months ago my mornings went like this: the alarm on my Android phone
went off, I turned it off, and the Google Assistant read me the day's appointments
from Google Calendar. Small thing, big help before the first coffee.

Then it stopped. As far as I can tell, alarm routines like this one belong to the
Google Assistant, and they don't carry over to Gemini, which is replacing the
Assistant on Android phones. I'm sure Google will bring something like it back
sooner or later, and when that happens this app can happily retire. Until then, I
missed my morning briefing, so I built one.

Alarmanac is a hobby project, made for fun in my spare time with the help of Claude Code. If it helps even one
other person who misses that feature, it was worth it. It's free and it stays free:
no ads, no in-app purchases, no "buy me a coffee" button. If you like it, a nice
review is all the payment I need. 🙂

*Alarmanac is an independent project and is not affiliated with or endorsed by Google.*

> **Status:** version 0.5.1. What comes next is in
> [docs/ROADMAP.md](docs/ROADMAP.md). Not yet published on a store.

## Features

Working now:

- Alarm list with on/off switches; create, edit and delete alarms.
- One-time and repeating alarms (pick the days of the week), optional label.
- Exact alarms with `AlarmManager.setAlarmClock`, correct across daylight-saving
  changes.
- Ringing: the chosen sound (or the default alarm sound) on the alarm volume,
  vibration, a full-screen ring screen over the lock screen, Dismiss and Snooze
  (10 minutes). An unanswered alarm stops after 10 minutes. If no sound of the
  device can be played, short beeps bundled with the app are used.
- Advanced options per alarm: ringtone choice, gradually increasing volume
  (30 seconds, 1 or 2 minutes), vibration on or off, and a color (8 colors) shown in
  the list and on the ring screen.
- The next alarm at the top of the list with a countdown; "Alarm in …" after saving
  or turning on an alarm; one-time alarms show their day.
- A silent notification before each alarm (30 minutes, 1 or 2 hours before, or off)
  with a Skip button; a skipped ring can be restored from the list.
- Long press to select alarms and delete, duplicate or skip the next ring of several at
  once, with Undo.
- Alarms are scheduled again after a reboot, a clock or time-zone change and an
  app update.
- Banners on the alarm list when a setting stops alarms from working properly
  (notifications, full-screen alarms, exact alarms), with a button to the right
  settings page.
- Per alarm, a spoken briefing of today's calendar events after Dismiss, in the app
  language (text-to-speech on the alarm volume). The ring screen stays open while it
  is read, with a Stop button, and the volume keys change the voice volume. A
  megaphone icon in the list marks the alarms with the briefing.
- "Briefing voice" in the options: choose among the phone's offline voices for the
  app language, set the speed and test it. Only offline voices are used; if there is
  none, a warning above the alarms leads to a button that opens the voices on Google
  Play.
- Home screen widgets: a resizable clock with the date and the next alarm, and a 1x1
  alarm clock with the time of the next alarm.
- Options: 12/24-hour format and light/dark theme, each "Same as system" by default,
  and "Calendars to read" to choose which calendars the briefing reads; each option
  opens a dialog with the choices.
- Info screen with version, "What's new" (short release notes in the app language)
  and source code link; "Report a bug" opens the GitHub issue form in the browser;
  "Email" writes to the project.
- After the app closes because of an error, the next start offers to send a report
  by email or on GitHub; nothing is sent automatically.
- English, Italian, Spanish, French, German and Portuguese (Brazil).

  Sorry if the Spanish, French, German or Portuguese translation is not accurate: if
  you would like to improve it, just send an email to <alarmanac@gmail.com> and I will
  fix it right away. Thank you!

## Known limitations (0.5.1)

- If Alarmanac's notifications are blocked, the alarm still sounds but the ring
  screen cannot open by itself: open the app to reach Dismiss and Snooze.
- After a reboot, alarms are scheduled again only after the first unlock (no
  direct-boot support yet).
- If the phone has no offline voice for the app language, another offline voice reads
  the briefing and a warning above the alarms explains how to add one.
- On a Samsung phone the app could not see Samsung's own speech engine, only Google's
  (cause unknown): languages that only the Samsung engine has are not read.
- Android 17 logs a warning that it "would ignore" the app's audio focus request
  while ringing. Today the request is granted; this is re-checked after Android updates.
- On some phones (for example Samsung) the system sound picker cannot add your own
  sounds, so only the phone's sounds can be chosen.
- The French and German translations have not been reviewed by a native speaker.
- Tested on one Android 17 phone only; Android 12 (API 31-32) has not been tested on
  a device.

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
| `READ_CALENDAR` | Read today's events for the spoken briefing; asked only when you turn the briefing on. |

## Privacy

- No `INTERNET` permission: the app cannot send anything anywhere.
- No Google Play Services, Firebase, analytics or ads.
- Calendar events are read from the calendars already on your device, only when the
  briefing is spoken. They are never stored or sent. See [PRIVACY.md](PRIVACY.md).

## Contributing

To report a bug, use "Report a bug" in the app's ⋮ menu, or open a
[new issue](https://github.com/Alarmanac/Alarmanac/issues/new/choose). Both need a
GitHub account. The in-app entry opens the form in the browser with the app version,
Android version, phone model and app language filled in; the app itself sends nothing.

See [CONTRIBUTING.md](CONTRIBUTING.md). Third-party material and its licenses are
listed in [THIRD_PARTY.md](THIRD_PARTY.md); changes in [CHANGELOG.md](CHANGELOG.md)
(short notes for users, by language, in [release-notes](release-notes)).

## License

Alarmanac is free software, released under the
[GNU General Public License v3.0](LICENSE).

Source code: <https://github.com/Alarmanac/Alarmanac>
