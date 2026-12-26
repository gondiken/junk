package trip.desktop;

import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import trip.game.Platform;

/** The device, for checks: assets from the folder, the save in memory. */
public class Box implements Platform {
    public String saved;
    public int ticks, saves;
    public Box(String saved) { this.saved = saved; }
    public String load() { return saved; }
    public void save(String t) { saved = t; saves++; }
    public void tick(float s) { ticks++; }
    public void exit() { }
    public byte[] asset(String n) {
        try { return Files.readAllBytes(new File("assets/" + n).toPath()); } catch (IOException e) { throw new RuntimeException(e); }
    }
    public byte[] picture(String n, int[] size) {
        try {
            BufferedImage im = ImageIO.read(new File("assets/" + n));
            int w = size[0] = im.getWidth(), h = size[1] = im.getHeight();
            byte[] o = new byte[w * h * 4];
            if (im.getRaster().getNumBands() == 1) {
                Raster r = im.getRaster();
                int[] row = new int[w];
                for (int y = 0, i = 0; y < h; y++) { r.getSamples(0, y, w, 1, 0, row); for (int x = 0; x < w; x++, i += 4) { o[i] = o[i + 1] = o[i + 2] = (byte) row[x]; o[i + 3] = -1; } }
                return o;
            }
            int[] p = im.getRGB(0, 0, w, h, null, 0, w);
            for (int i = 0; i < p.length; i++) { o[i * 4] = (byte) (p[i] >> 16); o[i * 4 + 1] = (byte) (p[i] >> 8); o[i * 4 + 2] = (byte) p[i]; o[i * 4 + 3] = (byte) (p[i] >>> 24); }
            return o;
        } catch (IOException e) { throw new RuntimeException(e); }
    }
}
