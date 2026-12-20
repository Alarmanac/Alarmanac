# Manual test checklist

Run on a real phone before every release. Record the date, device and result.
Device so far: Samsung SM-A576B, Android 17 (API 37).
On this phone the text-to-speech settings are under Accessibility > TalkBack >
Settings > Text-to-speech.

Legend: ✅ passed (date) · ⏳ to do · ➖ not possible on this device

## Release 0.1.0

### Alarms

| Check | Result |
|---|---|
| Create, edit, toggle and delete an alarm; data kept after force-stop | ✅ 2026-12-12 |
| One-time alarm rings once and turns itself off | ✅ 2026-12-12 |
| Repeating alarm: rings on the chosen days only | ✅ 2026-12-13 |
| Locked phone, screen off: screen turns on, alarm rings, Dismiss stops it | ✅ 2026-12-12 |
| Snooze: rings again after 10 minutes | ✅ 2026-12-12 |
| Unanswered alarm stops by itself after 10 minutes | ✅ 2026-12-13 |
| Alarm volume stays constant for 60 s or more (Android 17 audio hardening) | ✅ 2026-12-13 |
| Overnight alarm, phone unplugged (Doze) | ✅ 2026-12-13 (light idle; forced deep idle via adb with min_time_to_alarm lowered to 1 min, then restored; heard on time) |
| Silent mode: the alarm still rings | ✅ 2026-12-13 |
| Do Not Disturb on: the alarm still rings | ✅ 2026-12-13 |

### Reliability

| Check | Result |
|---|---|
| Reboot, then unlock: an alarm set 5 minutes ahead still rings | ✅ 2026-12-13 |
| App update (reinstall): alarms rescheduled | ✅ 2026-12-12 |
| Time-zone change in Settings, then back: alarms still at the right local time | ✅ 2026-12-13 |
| Notifications blocked: banner shown; alarm sounds; opening the app shows the ring screen | ✅ 2026-12-12 |
| Full-screen alarms not allowed: banner shown, button opens the right settings page | ✅ 2026-12-12 |
| Exact-alarm banner on Android 12 (API 31-32) | ➖ no device |

### Briefing

| Check | Result |
|---|---|
| Calendar permission asked only when the briefing is first turned on; "Not now" and denial leave it off | ✅ 2026-12-12 |
| Preview matches today's calendar (timed, all-day, recurring events) | ✅ 2026-12-12 |
| After Dismiss on a locked phone, the briefing is read completely in Italian | ✅ 2026-12-13 |
| Same in English (app language English) | ✅ 2026-12-13 |
| Briefing off: nothing is read after Dismiss | ✅ 2026-12-13 |
| No TTS voice for the app language: default voice used, notification shown. Not reproducible on this phone: the Samsung and Google engines both have Italian and installed voices cannot be deleted; covered by `DismissBriefingTest.missingVoice_showsHint` | ➖ 2026-12-13 |

### Options, Info, languages

| Check | Result |
|---|---|
| Theme light/dark/system, also the system bar icons | ✅ 2026-12-13 |
| 12/24-hour in the list, time picker, ring screen and briefing | ✅ 2026-12-13 |
| Options kept after removing the app from recents | ✅ 2026-12-13 |
| Ring screen shows the current time | ✅ 2026-12-13 |
| Info: version 0.1.0, "What's new" readable offline | ✅ 2026-12-13 |
| Report a bug and source code link open GitHub (logged in; 404 while the repository is private) | ✅ 2026-12-13 |
| App language Italian and English (per-app language setting) | ✅ 2026-12-13 |

## Release 0.2.0

### Briefing screen and volume

| Check | Result |
|---|---|
| Ring screen stays open during the briefing; volume keys change the alarm volume and the voice; alarm volume restored at the end | ✅ 2026-12-13 |
| Stop (Interrompi) button on the briefing screen stops the speech, closes the screen and restores the alarm volume | ✅ 2026-12-13 |
| A new alarm arriving during the briefing stops the briefing and rings normally | ✅ 2026-12-13 |

### Advanced options (ringtone, gradual volume)

| Check | Result |
|---|---|
| App update with data kept: database migrated to version 2, alarms kept and rescheduled | ✅ 2026-12-14 |
| Ringtone: a Samsung sound chosen in the picker is the one that rings | ✅ 2026-12-14 |
| Ringtone "Default": the default alarm sound rings | ✅ 2026-12-14 |
| Gradual volume 30 s on a locked phone: starts quietly, reaches full volume; Android 17 log shows only the known "would be ignored/muted" warnings, focus granted | ✅ 2026-12-14 |
| Snooze: the alarm rings again after 10 minutes with its own sound, the ramp starts again, then the briefing is read | ✅ 2026-12-14 |
| Chosen sound deleted: "Ringtone not available" shown, the default alarm sound rings. Not possible here: system sounds cannot be deleted and the Samsung picker cannot add sounds; covered by `AlarmSoundsTest` and `AlarmEditViewModelTest` | ➖ 2026-12-14 |
| User-added sound: the Samsung picker on this phone offers no way to add one | ➖ 2026-12-14 |
| Bundled fallback beeps (needs every system sound to fail; covered by `AlarmSoundsTest`) | ➖ 2026-12-14 |

### Calendar selection

| Check | Result |
|---|---|
| Options: "Select calendars" row with the right summary (all, some, none) | ✅ 2026-12-14 |
| The row opens the list of calendars grouped by account, with their colors; back returns to Options and the summary is updated | ✅ 2026-12-14 |
| An unticked calendar's events are left out of the briefing preview; ticked again, they come back | ✅ 2026-12-14 |
| Unticking the last calendar shows the bottom message once; the preview says there are no events | ✅ 2026-12-14 |
| Calendar access revoked: explanation and "Allow access" button | ⏳ |

## Release 0.3.0

### Notification before the alarm

| Check | Result |
|---|---|
| Options: "Notification before the alarm" with Off, 30 minutes, 1 hour (selected by default), 2 hours | ⏳ |
| An alarm set less than the chosen time ahead: the notification appears at once, silent, with the time, the label and Skip | ✅ 2026-12-15 (Maestro) |
| An alarm further ahead: the notification appears at the chosen time before it (also with the screen off) | ⏳ |
| Tapping the notification opens the app; it disappears by itself when the alarm rings | ⏳ disappears when ringing ✅ 2026-12-15; tap still to check |
| Skip on a repeating alarm: the notification goes, the alarm does not ring that time, the list shows "Skipped · next: …" with Undo | ✅ 2026-12-15 (notification and list with Maestro; did not ring, checked by hand) |
| Undo: the skipped ring sounds again, and the notification comes back | ✅ 2026-12-15 (notification with Maestro; rang on time, checked by hand) |
| Skip on a one-time alarm: the alarm is turned off | ✅ 2026-12-15 (Maestro) |
| Editing, turning off or deleting the alarm removes its notification | ⏳ |
| Choosing "Off" in Options removes the notifications already shown | ✅ 2026-12-15 (Maestro) |
| After a reboot, the notification is planned again | ⏳ |
| Existing alarms are kept after updating from 0.2.0 (database 2 → 3) | ✅ 2026-12-15 |

### Look and feel

| Check | Result |
|---|---|
| Alarm screen: the seven repeat days fit on one centred row, as letters in circles (Italian L M M G V S D) | ✅ 2026-12-16 (screenshot) |
| Same with the largest font size and display size | ⏳ |
| TalkBack reads the full day name and whether it is selected | ⏳ |
| Briefing preview: header line, then one event per line; the voice reads the same as before | ⏳ |
| After Save, and after turning an alarm on in the list: "Alarm in X hours and Y minutes" at the bottom | ⏳ after Save ✅ 2026-12-16 (screenshot); turning on in the list still to check |
| Top of the list: next alarm card with day, time and countdown, updated every minute | ⏳ card with day, time and countdown ✅ 2026-12-16 (screenshot); minute update still to check |
| One-time alarm that is on shows Today, Tomorrow or the date; when off, "Once" | ⏳ Today ✅ 2026-12-16 (screenshot); Tomorrow, date and "Once" still to check |
| Advanced options: Vibrate off → the alarm rings without vibrating; on by default | ⏳ |
| Existing alarms are kept and still vibrate after updating (database 3 → 4) | ⏳ kept ✅ 2026-12-15 (MigrationTest on the phone); still vibrating to check |
| Empty list: app artwork, invitation and "Create your first alarm" button | ✅ 2026-12-16 |

### Selecting and deleting alarms

| Check | Result |
|---|---|
| Long press on an alarm: short vibration, the alarm is selected, the bar shows ←, "1 selected", Select all and the bin; the + button is hidden | ⏳ |
| While selecting, a tap selects or deselects instead of opening; switches cannot be touched | ⏳ |
| Deselecting the last alarm, ← or the system Back leave selection mode | ⏳ |
| Select all, then the bin: every alarm is deleted and "N alarms deleted" with Undo shows for about 5 seconds | ⏳ |
| Undo brings the alarms back with the same settings, and they ring (and notify) as before | ⏳ |
| TalkBack: rows offer "Select", and say "selected" while selecting | ⏳ |

### Alarm color

| Check | Result |
|---|---|
| Advanced options: "Change color" shows the current color (dot and name), "No color" for new alarms | ⏳ |
| The dialog shows "No color" and 8 colors in two rows; picking one applies it and closes the dialog; Cancel changes nothing | ⏳ |
| List: a colored alarm has a tinted card; text and switch stay readable, also when the alarm is off | ⏳ |
| "Next alarm" card takes the color of the alarm that rings first | ⏳ |
| Ring screen: background in the alarm's color, Dismiss in its accent; no color = as before | ⏳ |
| Selecting: a selected card shows the check and a border, whatever its color | ⏳ |
| Light and dark theme: every color is readable in both | ⏳ |
| TalkBack reads the color names and which one is selected | ⏳ |
| Existing alarms are kept, without a color, after updating (database 4 → 5) | ⏳ |

### Crash report (0.3.2)

Debug build: `adb shell am start -n io.github.alarmanac.app.debug/io.github.alarmanac.app.MainActivity --ez crash_test true`
makes the app crash on purpose.

| Check | Result |
|---|---|
| After the test crash, `no_backup/crash_report.txt` holds time, versions, device, language and the stack trace | ✅ 2026-12-18 |
| Next start: the dialog appears; "Show details" shows the report text | ✅ 2026-12-18 |
| Email: the mail app opens to alarmanac@gmail.com with subject and text; the report is deleted | ✅ 2026-12-18 |
| GitHub: the bug report form opens filled in; the report is deleted | ✅ 2026-12-18 |
| No thanks: the dialog closes and does not come back; the report is deleted | ✅ 2026-12-18 |
| No mail app: a message shows the address and the dialog can still offer GitHub | ⏳ |
| A real crash in the release build shows the dialog at the next start | ⏳ |
