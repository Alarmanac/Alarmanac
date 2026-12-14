// Packs named entries into one scrambled data file for the app's assets, and back.
//
// Run from the repository root with any JDK 11+ (for example Android Studio's JBR):
//   java tools/PackData.java pack <out.bin> <name>=@<file> <name>=<text> ...
//   java tools/PackData.java unpack <in.bin> <directory>
//
// Format: int count, then per entry a UTF name, an int length and the bytes; every
// byte is XORed with the bytes of KEY in turn (same key as ChangelogData.kt).

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class PackData {
    private static final byte[] KEY = "Alarmanac".getBytes(StandardCharsets.UTF_8);

    public static void main(String[] args) throws IOException {
        if (args[0].equals("pack")) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(buffer);
            out.writeInt(args.length - 2);
            for (int i = 2; i < args.length; i++) {
                int eq = args[i].indexOf('=');
                String name = args[i].substring(0, eq);
                String value = args[i].substring(eq + 1);
                byte[] bytes = value.startsWith("@")
                    ? Files.readAllBytes(Path.of(value.substring(1)))
                    : value.getBytes(StandardCharsets.UTF_8);
                out.writeUTF(name);
                out.writeInt(bytes.length);
                out.write(bytes);
            }
            Files.write(Path.of(args[1]), scramble(buffer.toByteArray()));
        } else {
            DataInputStream in = new DataInputStream(
                new ByteArrayInputStream(scramble(Files.readAllBytes(Path.of(args[1])))));
            Path dir = Files.createDirectories(Path.of(args[2]));
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                String name = in.readUTF();
                byte[] bytes = new byte[in.readInt()];
                in.readFully(bytes);
                Files.write(dir.resolve(name), bytes);
                System.out.println(name + " (" + bytes.length + " bytes)");
            }
        }
    }

    private static byte[] scramble(byte[] bytes) {
        for (int i = 0; i < bytes.length; i++) bytes[i] ^= KEY[i % KEY.length];
        return bytes;
    }
}
