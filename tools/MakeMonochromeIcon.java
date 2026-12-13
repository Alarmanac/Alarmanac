// Generates the monochrome launcher layer (Android themed icons) from the app artwork.
//
// Run from the repository root with any JDK 11+ (for example Android Studio's JBR):
//   java tools/MakeMonochromeIcon.java
//
// Recipe:
//   - luminance L = 0.299 R + 0.587 G + 0.114 B of docs/art/icon-source.jpg (1024x1024)
//   - alpha = clamp((L - 95) / (200 - 95), 0, 1) * 255, color white
//   - per density: a transparent 108dp canvas with the mask resized to
//     round(canvas * 70 / 108) px and centered (same placement as the foreground layer)
//   - the mask is built at full size, then halved step by step for a clean downscale
//
// Output: app/src/main/res/mipmap-<density>/ic_launcher_monochrome.png

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class MakeMonochromeIcon {

    private static final String SOURCE = "docs/art/icon-source.jpg";
    private static final String RES = "app/src/main/res";
    private static final String[] DENSITIES = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
    private static final int[] CANVAS_PX = {108, 162, 216, 324, 432};
    private static final double LOW = 95.0;
    private static final double HIGH = 200.0;

    public static void main(String[] args) throws IOException {
        BufferedImage source = ImageIO.read(new File(SOURCE));
        if (source == null) throw new IOException("Cannot read " + SOURCE);
        BufferedImage mask = toWhiteMask(source);

        for (int i = 0; i < DENSITIES.length; i++) {
            int canvas = CANVAS_PX[i];
            int inner = (int) Math.round(canvas * 70.0 / 108.0);
            BufferedImage scaled = downscale(mask, inner);

            BufferedImage out = new BufferedImage(canvas, canvas, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            int offset = (canvas - inner) / 2;
            g.drawImage(scaled, offset, offset, null);
            g.dispose();

            File file = new File(RES + "/mipmap-" + DENSITIES[i] + "/ic_launcher_monochrome.png");
            ImageIO.write(out, "png", file);
            System.out.println("Wrote " + file + " (" + canvas + "px, artwork " + inner + "px)");
        }
    }

    /** White image whose alpha comes from the source luminance. */
    private static BufferedImage toWhiteMask(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage mask = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                double l = 0.299 * r + 0.587 * g + 0.114 * b;
                double t = Math.max(0.0, Math.min(1.0, (l - LOW) / (HIGH - LOW)));
                int alpha = (int) Math.round(t * 255.0);
                mask.setRGB(x, y, (alpha << 24) | 0xFFFFFF);
            }
        }
        return mask;
    }

    /** Halves the image while it is at least twice the target, then scales to the exact size. */
    private static BufferedImage downscale(BufferedImage img, int target) {
        BufferedImage current = img;
        while (current.getWidth() / 2 >= target) {
            current = resize(current, current.getWidth() / 2);
        }
        if (current.getWidth() != target) {
            current = resize(current, target);
        }
        return current;
    }

    private static BufferedImage resize(BufferedImage img, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g.drawImage(img, 0, 0, size, size, null);
        g.dispose();
        return out;
    }
}
