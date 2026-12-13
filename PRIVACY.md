# Alarmanac privacy policy (draft)

Draft for version 0.1.0. To be reviewed before the first store release.

## Summary

Alarmanac does not collect, store on a server, share or sell any personal data. The
app has no internet permission, so it cannot send data anywhere.

## Data the app uses on your phone

| Data | Why | Stored? | Shared? |
|---|---|---|---|
| Your alarms (time, repeat days, label, briefing on/off) | To ring at the right time | Yes, only in the app's private storage on your phone | No |
| App options (time format, theme) | To show the app as you chose | Yes, only on your phone | No |
| Today's calendar events (title, start and end time) | To read them aloud after you dismiss an alarm with the briefing turned on | No: read when needed and kept only in memory while they are spoken | No |

Calendar access (`READ_CALENDAR`) is asked only when you first turn on the briefing.
You can refuse or revoke it at any time; the alarms keep working without it.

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

## Contact

Open an issue at <https://github.com/Alarmanac/Alarmanac/issues>.
