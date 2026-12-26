package hoop.desktop;

import hoop.gfx.Assets;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javax.imageio.ImageIO;

/** Files and pictures for the checks. */
final class Desk {
    private Desk() {}

    static void files() {
        Assets.source = new Assets.Source() {
            public byte[] read(String name) {
                try {
                    return Files.readAllBytes(new File("assets", name).toPath());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            public byte[] picture(String name, int[] size) {
                try {
                    BufferedImage im = ImageIO.read(new ByteArrayInputStream(read(name)));
                    int w = size[0] = im.getWidth(), h = size[1] = im.getHeight();
                    int[] a = im.getRGB(0, 0, w, h, null, 0, w);
                    byte[] b = new byte[w * h * 4];
                    for (int i = 0; i < a.length; i++) {
                        b[i * 4] = (byte) (a[i] >> 16);
                        b[i * 4 + 1] = (byte) (a[i] >> 8);
                        b[i * 4 + 2] = (byte) a[i];
                        b[i * 4 + 3] = (byte) (a[i] >>> 24);
                    }
                    return b;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        };
    }

    static void save(BufferedImage im, String name) {
        try {
            File f = new File(name);
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            ImageIO.write(im, name.endsWith("jpg") ? "jpg" : "png", f);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
