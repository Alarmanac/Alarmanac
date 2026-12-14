// Generates the alarm sound bundled with the app, used only when no sound of the device
// can be played (see AlarmService). Original, made by this script; no recording is used.
//
// Run from the repository root with any JDK 11+ (for example Android Studio's JBR):
//   java tools/MakeFallbackAlarm.java
//
// Recipe (2.0 s, played in a loop by the alarm):
//   - three beeps of 150 ms with 100 ms of silence between them, then silence to 2.0 s
//   - each beep: 1000 Hz sine plus its 2000 Hz harmonic at a quarter of the level
//     (sharper, easier to hear), peak at 70% of full scale
//   - 8 ms fade in and out on each beep, so that there are no clicks; the file starts
//     and ends in silence, so the loop is seamless
//   - 22050 Hz, mono, 16-bit PCM WAV
//
// Output: app/src/main/res/raw/fallback_alarm.wav

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class MakeFallbackAlarm {

    private static final String OUTPUT = "app/src/main/res/raw/fallback_alarm.wav";
    private static final int RATE = 22050;
    private static final double LENGTH_S = 2.0;
    private static final double BEEP_S = 0.150;
    private static final double GAP_S = 0.100;
    private static final int BEEPS = 3;
    private static final double FREQ = 1000.0;
    private static final double HARMONIC_LEVEL = 0.25;
    private static final double PEAK = 0.70;
    private static final double FADE_S = 0.008;

    public static void main(String[] args) throws IOException {
        int total = (int) Math.round(LENGTH_S * RATE);
        short[] samples = new short[total];
        for (int beep = 0; beep < BEEPS; beep++) {
            int start = (int) Math.round(beep * (BEEP_S + GAP_S) * RATE);
            int length = (int) Math.round(BEEP_S * RATE);
            int fade = (int) Math.round(FADE_S * RATE);
            for (int i = 0; i < length; i++) {
                double t = (double) i / RATE;
                double wave = Math.sin(2 * Math.PI * FREQ * t)
                        + HARMONIC_LEVEL * Math.sin(2 * Math.PI * 2 * FREQ * t);
                double envelope = Math.min(1.0, Math.min(i, length - 1 - i) / (double) fade);
                double value = wave / (1 + HARMONIC_LEVEL) * envelope * PEAK;
                samples[start + i] = (short) Math.round(value * Short.MAX_VALUE);
            }
        }
        writeWav(samples);
        System.out.println("Wrote " + OUTPUT + " (" + total + " samples)");
    }

    private static void writeWav(short[] samples) throws IOException {
        int dataBytes = samples.length * 2;
        ByteBuffer header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        header.put("RIFF".getBytes()).putInt(36 + dataBytes).put("WAVE".getBytes());
        header.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16);
        header.put("data".getBytes()).putInt(dataBytes);
        ByteBuffer data = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN);
        for (short s : samples) data.putShort(s);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(header.array());
        out.write(data.array());
        new java.io.File(OUTPUT).getParentFile().mkdirs();
        try (FileOutputStream file = new FileOutputStream(OUTPUT)) {
            out.writeTo(file);
        }
    }
}
