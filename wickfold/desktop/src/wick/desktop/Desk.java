package wick.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import wick.game.Platform;

/** Stands in for the phone. */
class Desk implements Platform {
    String stored;
    int ticks;

    Desk(String stored) { this.stored = stored; }

    public String load() { return stored; }
    public void save(String s) { stored = s; }
    public void tick(float s) { ticks++; }
    public void exit() { }

    public String text(String name) {
        try { return new String(Files.readAllBytes(Paths.get("assets/" + name)), "UTF-8"); } catch (java.io.IOException e) { throw new RuntimeException(e); }
    }

    public byte[] picture(String name) {
        try {
            if (name.equals("tile")) return rgba(javax.imageio.ImageIO.read(new File("assets/tile.png")));
            BufferedImage c = javax.imageio.ImageIO.read(new File("assets/art.jpg")), a = javax.imageio.ImageIO.read(new File("assets/art.png"));
            byte[] o = rgba(c);
            int w = c.getWidth();
            int[] row = new int[w];
            for (int y = 0; y < c.getHeight(); y++) {
                a.getRaster().getSamples(0, y, w, 1, 0, row);
                for (int x = 0, k = y * w * 4; x < w; x++, k += 4) {
                    int q = row[x];
                    for (int i = 0; i < 3; i++) o[k + i] = (byte) (((o[k + i] & 255) * q + 127) / 255);
                    o[k + 3] = (byte) q;
                }
            }
            return o;
        } catch (java.io.IOException e) { throw new RuntimeException(e); }
    }

    private static byte[] rgba(BufferedImage im) {
        int w = im.getWidth(), h = im.getHeight(), n = im.getRaster().getNumBands();
        byte[] o = new byte[w * h * 4];
        int[] p = im.getRaster().getPixels(0, 0, w, h, (int[]) null);
        for (int i = 0; i < w * h; i++) for (int k = 0; k < 4; k++) o[i * 4 + k] = (byte) (k < n ? p[i * n + k] : 255);
        return o;
    }
}
