// Picks a ring time 30 to 35 minutes from now, on the 5-minute marks of the picker dial.
// Close enough for the upcoming notification (default lead 1 hour), far enough that the
// test alarm does not ring while the flows run.
var t = new Date(Date.now() + 30 * 60 * 1000)
var minute = Math.ceil(t.getMinutes() / 5) * 5
var hour = t.getHours()
if (minute === 60) {
  minute = 0
  hour = (hour + 1) % 24
}
output.hour = String(hour)
output.minute = String(minute)
output.time = (hour < 10 ? '0' : '') + hour + ':' + (minute < 10 ? '0' : '') + minute