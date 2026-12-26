package knot.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import javax.imageio.ImageIO;
import knot.game.Platform;

/** The desktop standing in for a phone. */
public class Desk implements Platform {
    public String saved;

    public String load() { return saved; }
    public void save(String t) { saved = t; }
    public void tick(float s) { }
    public void exit() { System.out.println("exit"); }

    public byte[] asset(String name) {
        try {
            return Files.readAllBytes(Paths.get("assets", name));
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    public byte[] picture(String name, int[] size) {
        try {
            BufferedImage im = ImageIO.read(new File("assets", name));
            int w = size[0] = im.getWidth(), h = size[1] = im.getHeight();
            int[] p = im.getRGB(0, 0, w, h, null, 0, w);
            byte[] o = new byte[w * h * 3];
            for (int i = 0; i < p.length; i++) { o[i * 3] = (byte) (p[i] >> 16); o[i * 3 + 1] = (byte) (p[i] >> 8); o[i * 3 + 2] = (byte) p[i]; }
            return o;
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }
}
