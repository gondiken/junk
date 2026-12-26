package bone.desktop;

import bone.gfx.Assets;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import javax.imageio.ImageIO;

/** What the phone gives the game, on a desktop. */
public final class Desk {
    private Desk() { }

    public static void assets() {
        final String dir = System.getProperty("assets", "assets");
        Assets.source = new Assets.Source() {
            public byte[] read(String n) {
                try {
                    return Files.readAllBytes(Paths.get(dir, n));
                } catch (java.io.IOException e) {
                    throw new RuntimeException(e);
                }
            }
            public byte[] picture(String n, int[] s) {
                try {
                    BufferedImage m = ImageIO.read(new File(dir, n));
                    int w = s[0] = m.getWidth(), h = s[1] = m.getHeight();
                    int[] a = m.getRGB(0, 0, w, h, null, 0, w);
                    byte[] o = new byte[w * h * 4];
                    for (int i = 0; i < a.length; i++) {
                        o[i * 4] = (byte) (a[i] >> 16);
                        o[i * 4 + 1] = (byte) (a[i] >> 8);
                        o[i * 4 + 2] = (byte) a[i];
                        o[i * 4 + 3] = (byte) (a[i] >>> 24);
                    }
                    return o;
                } catch (java.io.IOException e) {
                    throw new RuntimeException(e);
                }
            }
        };
    }
}
