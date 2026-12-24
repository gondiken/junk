package slip.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import slip.gfx.Assets;

/** Reads the game's files on a desktop. */
final class Files implements Assets.Source {
    static void use() { Assets.source = new Files(); }

    public byte[] read(String n) {
        try {
            return java.nio.file.Files.readAllBytes(new File("assets", n).toPath());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public byte[] picture(String n, int[] size) {
        try {
            BufferedImage im = javax.imageio.ImageIO.read(new File("assets", n));
            int w = size[0] = im.getWidth(), h = size[1] = im.getHeight();
            int[] p = im.getRGB(0, 0, w, h, null, 0, w);
            byte[] b = new byte[w * h * 4];
            for (int i = 0; i < p.length; i++) {
                b[i * 4] = (byte) (p[i] >> 16);
                b[i * 4 + 1] = (byte) (p[i] >> 8);
                b[i * 4 + 2] = (byte) p[i];
                b[i * 4 + 3] = (byte) (p[i] >> 24);
            }
            return b;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
