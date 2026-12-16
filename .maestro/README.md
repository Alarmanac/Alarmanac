# Maestro UI flows

End-to-end checks of the notification before the alarm, of selecting and deleting
alarms in the list and of the alarm color (release 0.3.0), run with
[Maestro](https://docs.maestro.dev) on a real phone or an emulator.

- The phone must be unlocked, with the app language set to Italian (the flows match
  Italian text) and 24-hour time.
- Each flow creates its own alarms, labelled "Maestro test …", ringing 30–35 minutes
  later, and deletes them at the end, also when it fails. Other alarms are not touched.
- `lead_time_off.yaml` sets the lead time back to "1 hour" at the end.
- The flows do not wait for an alarm to ring: ringing is still checked by hand.

Run them all with `maestro test .maestro` (only the files at the top level are flows;
`common/` holds shared steps).