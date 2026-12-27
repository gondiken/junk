package nose.desktop;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import nose.game.Platform;

/** The game's files on a desktop; what is saved stays in memory, or in the file named by SAVE. */
public final class Disk implements Platform {
    public String saved;
    public Disk() { String s = System.getenv("SAVE"); try { if (s != null && new File(s).exists()) saved = new String(Files.readAllBytes(new File(s).toPath()), "UTF-8"); } catch (IOException e) { throw new RuntimeException(e); } }
    public byte[] file(String n) { try { return Files.readAllBytes(new File("assets", n).toPath()); } catch (IOException e) { throw new RuntimeException(e); } }
    public byte[] picture(String n, int[] size) {
        try {
            BufferedImage b = javax.imageio.ImageIO.read(new ByteArrayInputStream(file(n))); int w = b.getWidth(), h = b.getHeight(); int[] p = b.getRGB(0, 0, w, h, null, 0, w); byte[] o = new byte[w * h * 4]; size[0] = w; size[1] = h;
            for (int i = 0; i < p.length; i++) { o[i * 4] = (byte) (p[i] >> 16); o[i * 4 + 1] = (byte) (p[i] >> 8); o[i * 4 + 2] = (byte) p[i]; o[i * 4 + 3] = (byte) 255; } return o;
        } catch (IOException e) { throw new RuntimeException(e); }
    }
    public String load() { return saved; }
    public void save(String t) { saved = t; String s = System.getenv("SAVE"); if (s != null) try { Files.write(new File(s).toPath(), t.getBytes("UTF-8")); } catch (IOException e) { throw new RuntimeException(e); } }
    public void tick(float s) { }
    public void exit() { }
}
