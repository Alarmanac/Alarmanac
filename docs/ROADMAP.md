# Alarmanac roadmap

Planned work after the 0.1.0 MVP. Versions follow SemVer: patch releases
for fixes, minor releases for features, 1.0.0 for the first public store
release. The order can change; each item is designed and tested on its own.

## 0.1.1 — Done

Closed 2026-12-13: all checks passed or covered, no fixes needed, no 0.1.1
release (see `docs/MANUAL_TEST_CHECKLIST.md`).

## 0.2.0 — Everyday improvements

Released 2026-12-14: all items done except the Google Play closed test, which has
not started yet (now planned from 0.3.0).

- Briefing volume follows the volume keys while the briefing is spoken.
- Megaphone icon on alarms that have the briefing turned on.
- Advanced options at the bottom of the alarm detail:
  - ringtone choice;
  - gradually increasing alarm volume (to be checked against the Android 17
    background audio rules).
- Choose which calendars the briefing reads (for example, skip work or
  birthdays).
- Small polish of the "What's new" screen.
- Not started yet, planned from 0.3.0: start the Google Play closed test (at least 12 testers for
  14 consecutive days are required for new personal developer accounts before production).

## 0.3.0 — Look and feel

Released 2026-12-16 (0.3.1 the same day: release build fix). The widgets moved to
0.4.0; the Google Play closed test starts from this version.

- Custom color per alarm ("Change color" in the advanced options).
- "Alarm in 1 hour" notification with a button to skip that ring.
- Alarm detail: repeat days as one row of round toggles; briefing preview with one
  event per line.
- "Rings in X h Y min" message after saving or turning on an alarm.
- Next alarm with a countdown at the top of the list.
- One-time alarms show their day (today, tomorrow or the date).
- Vibration on or off per alarm, in the advanced options.
- Friendlier empty list: app artwork and an invitation to create the first alarm.
- Long press on an alarm starts selection mode: select several (or all) alarms and
  delete them at once, with Undo for 5 seconds.

## 0.3.2 — Crash reports — Done (2026-12-19)

- Info: a button to email the project (done, in Unreleased).
- After the app closes unexpectedly, the next start offers to send a report:
  by email (the mail app opens with the report filled in) or as a GitHub issue
  (shortened stack trace, link length limit), or "No thanks". Nothing is sent
  automatically and the app keeps no INTERNET permission: the user sends it.
  The report holds the app and Android version, the device model and the stack
  trace, never calendar data or alarm labels. "No thanks" deletes the saved
  report. Written without a library (no third-party crash SDK).
- Upload the R8 mapping file with every release bundle, so that the crashes in
  Play Console (Android vitals) are readable.

## 0.4.0 — More languages — Done (2026-12-19)

- App in Spanish, French, German and Portuguese (one `values-pt` in Brazilian Portuguese, for Brazil and
  Portugal): app texts, spoken briefing (check the spoken sentences in each
  language), Play store listing and privacy policy. Each language reviewed by a
  native speaker if possible (for example a tester).
- Spanish and Portuguese reviewed by native speakers among the testers; French and
  German translated without a native review for now.
- Spoken briefing: the words for 1 o'clock can differ from the other hours (Spanish
  "a la 1", Italian "all'1").

## 0.5.0 — Widgets and more natural voices — Done (2026-12-20)

- Home screen widgets (screenshots of the desired widgets needed first).

- Choice of the voice and speed of the phone's default TTS engine. No engine
  choice and no engine guide in the app (decided 2026-12-20, for simplicity).
- No bundled neural voice: it would make the app much larger and is not
  needed to stay offline and F-Droid friendly.
- Open: on a Samsung phone the app sees only Google's speech engine, not Samsung's
  (cause not investigated, decided 2026-12-20).

## 0.5.1 — Done (2026-12-22)

- "What's new" in the app language.
- "Duplicate" and "Skip next ring" from the list selection (decided 2026-12-20: ⋮ menu
  in the selection bar; copies start off).
- ⋮ menus with icons, rounded corners and larger text (approved 2026-12-20).
- Colored ringing notification with "Tap to open" (approved 2026-12-22; Snooze stays
  before Dismiss, as in Google Clock).

## 0.6.0 — Done (2026-12-24)

- Second widget "Next alarm" (1x1, approved 2026-12-24): an alarm-clock drawing with the
  time of the next alarm on its face, the short weekday or date above it when the alarm
  is not today or tomorrow, "--:--" when no alarm is on; a tap opens Alarmanac.
- Options as rows with the current value; a tap opens a dialog with the choices, the
  calendars to read included (approved 2026-12-24, after the stock clock app settings).

## Ideas not scheduled yet

- Optional "first event tomorrow" at the end of the briefing.
- Configurable snooze length.
- Pick any audio file as the alarm sound (system file picker + persistable URI
  permission); the Samsung ringtone picker cannot add custom sounds.
