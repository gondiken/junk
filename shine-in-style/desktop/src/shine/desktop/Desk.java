package shine.desktop;

import shine.game.Platform;
import shine.gfx.Pic;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;

/** The device as a desktop check sees it. */
public class Desk implements Platform {
    public String saved;
    public String load() { return saved; }
    public void save(String t) { saved = t; }
    public void tick(float s) { }
    public void exit() { }
    public byte[] file(String n) {
        try { return Files.readAllBytes(new File("assets", n).toPath()); } catch (java.io.IOException e) { throw new RuntimeException(e); }
    }
    public Pic picture(String n) {
        try {
            BufferedImage im = javax.imageio.ImageIO.read(new File("assets", n));
            int w = im.getWidth(), h = im.getHeight();
            int[] p = im.getRGB(0, 0, w, h, null, 0, w);
            byte[] o = new byte[w * h * 4];
            for (int i = 0; i < p.length; i++) { o[i * 4] = (byte) (p[i] >> 16); o[i * 4 + 1] = (byte) (p[i] >> 8); o[i * 4 + 2] = (byte) p[i]; o[i * 4 + 3] = (byte) (p[i] >>> 24); }
            return new Pic(w, h, o);
        } catch (java.io.IOException e) { throw new RuntimeException(e); }
    }
}
