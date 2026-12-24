# Changelog

All notable changes to this project are documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the
project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.6.0] - 2026-12-24

### Added

- A second home screen widget, "Next alarm" (1x1): an alarm clock with the time of the next
  alarm on its face, the day above it when the alarm is not today or tomorrow.

### Changed

- Options look like the stock clock app settings: each option is a row with its current
  value, and a tap opens a dialog with the choices. The calendars to read are picked in a
  dialog too, confirmed with OK.

## [0.5.1] - 2026-12-22

### Added

- "Duplicate" and "Skip next ring" in the ⋮ menu of the list selection (long press on
  an alarm), for one or more alarms, with Undo. Copies are off until you turn them on.

### Changed

- The ⋮ menus have icons, rounded corners and larger text.

- While the phone is in use, Android shows a ringing alarm as a notification instead of
  the full screen. That notification now has the alarm's color and says that a tap opens
  the alarm screen.

- "What's new" shows short release notes in the app language, the same as on
  Google Play. This technical changelog stays in English on GitHub.

## [0.5.0] - 2026-12-20

### Added

- "Briefing voice" in the options: choose the voice, set the speed (slow, normal,
  fast) and test the voice. The phone's default speech engine reads the briefing; if it has
  no offline voice for the app language, another installed engine that has one is
  used. When none has, a button opens the voices on Google Play.
- Home screen clock widget: time, date and the next alarm ("Tomorrow at 18:30").
  Resizable; at small sizes it shows the time and the next alarm only. A tap opens
  the app.
- A warning above the alarms when the briefing voice has a problem (no speech
  engine, no offline voice for the app language, the chosen voice is gone).
  A tap opens the voice options.

### Changed

- Only voices that work without internet read the briefing, so the events never
  leave the phone.
- "Listen to a preview", "Select calendars", "Allow access" and the buttons on the
  Info screen have the same style as the Save button.

## [0.4.1] - 2026-12-20

### Changed

- "Preview briefing" in the alarm detail is now in every build, not only in debug
  builds: it shows and reads today's briefing without waiting for the alarm. The
  button is now called "Listen to a preview".
- The Spanish and Portuguese texts were checked by native speakers.

## [0.4.0] - 2026-12-19

### Added

- The app and the spoken briefing in Spanish, French, German and Portuguese (Brazilian
  Portuguese, also used in Portugal). Choose the language in the system settings,
  under Apps, Alarmanac, Language. The Spanish and Portuguese texts are being
  reviewed by native speakers; corrections are welcome at alarmanac@gmail.com.
- The privacy policy in Spanish, French, German and Portuguese; it now also describes
  the error reports.

### Fixed

- Italian briefing: events at 1 o'clock are read as "all'1" instead of "alle 1".

## [0.3.2] - 2026-12-19

### Added

- Info: a button to email the project (alarmanac@gmail.com); the privacy policy
  lists the same address.
- After the app closes because of an error, the next start offers to send a report
  by email or on GitHub, or to drop it. Nothing is sent automatically; the report
  holds the app and Android version, the phone model and the error details, never
  calendar data or alarm labels.

## [0.3.1] - 2026-12-16

### Fixed

- The optimized release build closed right after starting; it had not been
  published yet. The whole app is now optimized the same way.

## [0.3.0] - 2026-12-16

### Added

- A silent notification before each alarm ("Next alarm: …") with a Skip button.
  Choose when it appears in the options: 30 minutes, 1 hour (default) or 2 hours
  before, or Off.
- Skip on a repeating alarm skips only that ring: the list shows "Skipped · next: …"
  with Undo. Skip on a one-time alarm turns it off.
- The next alarm is shown at the top of the list, with its day and a countdown.
- After saving or turning on an alarm, a message says how long until it rings.
- One-time alarms show their day: today, tomorrow or the date.
- "Vibrate" in the advanced options, to turn vibration off for one alarm
  (on by default).
- Long press on an alarm to select it; select more alarms (or all of them) and delete
  them at once. "Undo" brings them back for 5 seconds.
- "Change color" in the advanced options: give an alarm one of 8 colors. Its card in
  the list, the "Next alarm" card and the ring screen take that color, in the light
  and dark theme.

### Changed

- The repeat days are one row of round toggles with the first letter of each day.
- The briefing preview shows one event per line.
- The empty alarm list shows the app artwork and a "Create your first alarm" button.

### Fixed

- After an app update, the notifications before the next alarms come back the first
  time the app starts (some phones did not let the app reschedule them during the update).

## [0.2.0] - 2026-12-14

### Added

- The ring screen stays open while the briefing is read, with a Stop button.
  The volume keys change the volume of the alarm and of the spoken briefing; when
  the briefing ends, the alarm volume goes back to its previous value.
- A megaphone icon in the alarm list marks the alarms that read today's events.
- "Advanced options" at the bottom of the alarm detail, with a ringtone choice per
  alarm. If the chosen sound is no longer available, the alarm rings with the
  default alarm sound.
- "Gradually increase volume" in the advanced options: the alarm starts quietly and
  reaches its normal volume after 30 seconds, 1 minute or 2 minutes. The system alarm
  volume is not changed.
- If no sound of the device can be played, the alarm rings with short beeps bundled
  with the app (before, it only vibrated).
- "Select calendars" in the options: untick the calendars whose events should not
  be read aloud (for example work or birthdays). New calendars are read until you
  untick them.

### Changed

- New app icon, also as a themed (single-color) icon where the launcher supports it.

## [0.1.0] - 2026-12-13

First version (MVP).

### Added

- Alarm list with on/off switches; create, edit and delete alarms with time,
  repeat days and label.
- Alarms saved on the device (Room database).
- Exact alarms with `setAlarmClock`, including daylight-saving changes.
- Ringing with the default alarm sound, vibration, a full-screen ring screen over
  the lock screen, Dismiss and Snooze (10 minutes); automatic stop after 10 minutes.
- Alarms scheduled again after a reboot, clock or time-zone change and app update.
- Warnings on the alarm list when notifications, full-screen alarms or exact alarms
  are not allowed.
- With notifications blocked, opening Alarmanac while an alarm rings shows the ring
  screen, so the alarm can always be dismissed.
- Briefing text of today's calendar events (read on the device only): calendar
  access is asked when "Read today's events" is first turned on. Debug builds show a
  "Preview briefing" button.
- Spoken briefing: after Dismiss, today's events are read aloud in the app language
  on the alarm stream; "Stop" in the notification or a new alarm interrupts it. If
  the voice for the app language is missing, the default voice is used and a
  notification explains how to add it. The debug preview is read aloud too.
- Audio focus is requested while an alarm rings.
- The ring screen shows the current time.
- Menu (⋮) on the alarm list with Options, Report a bug and Info.
- Options: time format (same as system, 12-hour, 24-hour) and theme (same as system,
  light, dark), also used by the spoken briefing.
- Report a bug: opens the bug report form on GitHub in the browser, with the app
  version, Android version, phone model and app language filled in. Needs a GitHub
  account; the app itself sends nothing.
- Info: version, this changelog (readable offline) and a link to the source code.
- English and Italian translations.
