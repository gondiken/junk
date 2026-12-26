package rule.desktop;

import rule.game.Platform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javax.imageio.ImageIO;

/** The device, for checks: assets from the folder, the save in memory. */
public class Box implements Platform {
    public String saved;
    public int ticks;
    public Box(String saved) { this.saved = saved; }
    public String load() { return saved; }
    public void save(String t) { saved = t; }
    public void tick(float s) { ticks++; }
    public void exit() { }
    public byte[] asset(String n) {
        try { return Files.readAllBytes(new File("assets/" + n).toPath()); } catch (IOException e) { throw new RuntimeException(e); }
    }
    public byte[] picture(String n, int[] size) {
        try {
            BufferedImage im = ImageIO.read(new File("assets/" + n));
            int w = size[0] = im.getWidth(), h = size[1] = im.getHeight();
            int[] p = im.getRGB(0, 0, w, h, null, 0, w);
            byte[] o = new byte[w * h * 4];
            for (int i = 0; i < p.length; i++) { o[i * 4] = (byte) (p[i] >> 16); o[i * 4 + 1] = (byte) (p[i] >> 8); o[i * 4 + 2] = (byte) p[i]; o[i * 4 + 3] = (byte) (p[i] >>> 24); }
            return o;
        } catch (IOException e) { throw new RuntimeException(e); }
    }
}
