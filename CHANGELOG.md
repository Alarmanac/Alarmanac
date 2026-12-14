# Changelog

All notable changes to this project are documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the
project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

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
