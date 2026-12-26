package penny.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import penny.gfx.Assets;
import penny.gfx.Picture;

/** The game's files, and pictures of what was drawn. */
final class Files implements Assets {
    @Override
    public byte[] bytes(String n) {
        try {
            return java.nio.file.Files.readAllBytes(new File("assets", n).toPath());
        } catch (IOException e) {
            throw new RuntimeException(n, e);
        }
    }

    @Override
    public String text(String n) {
        return new String(bytes(n), StandardCharsets.UTF_8);
    }

    @Override
    public Picture picture(String n) {
        return read(new File("assets", n));
    }

    static Picture read(File f) {
        try {
            BufferedImage b = ImageIO.read(f);
            int w = b.getWidth(), h = b.getHeight();
            int[] p = b.getRGB(0, 0, w, h, null, 0, w);
            byte[] d = new byte[w * h * 4];
            for (int i = 0; i < p.length; i++) {
                d[i * 4] = (byte) (p[i] >> 16);
                d[i * 4 + 1] = (byte) (p[i] >> 8);
                d[i * 4 + 2] = (byte) p[i];
                d[i * 4 + 3] = (byte) (p[i] >> 24);
            }
            return new Picture(w, h, 4, d);
        } catch (IOException e) {
            throw new RuntimeException(f.getPath(), e);
        }
    }

    static BufferedImage raw(int w, int h, int left, int top, int cw, int ch) {
        byte[] d = new byte[w * h * 4];
        DesktopGl.read(d);
        BufferedImage o = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < ch; y++)
            for (int x = 0; x < cw; x++) {
                int i = ((h - 1 - y - top) * w + x + left) * 4;
                o.setRGB(x, y, (d[i] & 255) << 16 | (d[i + 1] & 255) << 8 | d[i + 2] & 255);
            }
        return o;
    }

    /** The current frame, made half as large so that edges come out smooth. */
    static BufferedImage shot(int w, int h) {
        byte[] d = new byte[w * h * 4];
        DesktopGl.read(d);
        BufferedImage o = new BufferedImage(w / 2, h / 2, BufferedImage.TYPE_INT_RGB);
        int[] row = new int[w / 2];
        for (int y = 0; y < h / 2; y++) {
            int a = (h - 1 - y * 2) * w * 4, b = (h - 2 - y * 2) * w * 4;
            for (int x = 0; x < w / 2; x++) {
                int v = 0;
                for (int k = 0; k < 3; k++) {
                    int i = x * 8 + k;
                    v = v << 8 | ((d[a + i] & 255) + (d[a + i + 4] & 255) + (d[b + i] & 255) + (d[b + i + 4] & 255) + 2) / 4;
                }
                row[x] = v;
            }
            o.setRGB(0, y, w / 2, 1, row, 0, w / 2);
        }
        return o;
    }
}
