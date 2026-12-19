# Alarmanac privacy policy

Last updated: 2026-12-19 (error reports, more languages). Translations:
[Italiano](PRIVACY_it.md), [Español](PRIVACY_es.md), [Français](PRIVACY_fr.md),
[Deutsch](PRIVACY_de.md), [Português (Brasil)](PRIVACY_pt.md). The English text is the
reference.

## Summary

Alarmanac does not collect, store on a server, share or sell any personal data. The
app has no internet permission, so it cannot send data anywhere. There are no ads,
no analytics and no accounts.

## Data the app uses on your phone

| Data | Why | Stored? | Shared? |
|---|---|---|---|
| Your alarms (time, repeat days, label, briefing on/off, chosen sound, gradual volume, vibration, color) | To ring at the right time, as you set it up | Yes, only in the app's private storage on your phone | No |
| App options (time format, theme, calendars not to read) | To show the app and read the calendars as you chose; calendars are stored as internal numbers, not names | Yes, only on your phone | No |
| The list of calendars on your phone (name, account, color) | To let you choose which calendars are read | No: read when the options screen is open | No |
| Today's calendar events (title, start and end time) | To read them aloud after you dismiss an alarm with the briefing turned on | No: read when needed and kept only in memory while they are spoken | No |

Calendar access (`READ_CALENDAR`) is asked only when you first turn on the briefing
or tap "Allow access" in the calendar choice. You can refuse or revoke it at any time; the alarms keep
working without it.

The spoken briefing uses the text-to-speech engine installed on your phone. The
event text is passed to that engine on the device; how the engine handles text is
defined by its own provider.

## Backups

Your alarms and options may be included in the Android backup of your phone, if you
have turned it on in the system settings. Calendar events are never part of it.

## Bug reports

"Report a bug" in the app only opens a page on GitHub in your browser. The form is
filled in with the app version, Android version, phone model and app language, and
nothing is sent until you submit it yourself on GitHub, under GitHub's own privacy
policy.

If the app closes because of an error, it saves a short error report on your phone
(app and Android version, phone model, app language and the technical details of
the error; no calendar data and no alarm labels). It is not part of backups. At the
next start the app asks whether to send it: by email, with your own mail app, or on
GitHub, in your browser. You can read and change it before sending. "No thanks"
deletes it, and a report older than 30 days is deleted without asking. Nothing is
sent automatically.

## Children

The app is not directed at children and collects no data from anyone.

## Changes

Changes to this policy are listed in the repository history and in the app's
changelog.

## Contact

Write to <alarmanac@gmail.com> or open an issue at
<https://github.com/Alarmanac/Alarmanac/issues>.
