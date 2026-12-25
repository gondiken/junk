package sis.game;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import sis.desktop.*;
import sis.gfx.*;
import sis.sim.Kind;

/** Draws the app's icon from the game's own figures: Icon android/res preview.png. An elephant and a hen, about to tip off a melon. */
public final class Icon {
    static final int N = 1728;
    static App app; static DesktopGl gl; static Draw d;
    static final float NAN = Float.NaN;

    static void things() {
        float s = N * 0.142f, a = -0.17f, x = N * 0.5f, y = N * 0.308f;
        Kind m = app.art.kind("melon"), e = app.art.kind("elephant"), h = app.art.kind("hen");
        d.figure(m, 0, x, y, s * 0.92f, a, false, 0, 0, 1, 1);
        put(e, x - 0.02f * N, y + 0.159f * N, s * 1.55f, a + 0.02f);
        put(h, x + 0.012f * N, y + 0.347f * N, s * 1.0f, 0.14f);
    }
    static void put(Kind k, float x, float y, float s, float a) { app.animal(k.id, x, y, s, a, x + N, y - 0.6f * N, 1.2f, 0); }

    static BufferedImage draw(boolean ground, boolean body, int plain) {
        d.begin(N, N); d.plainLook();
        d.cast(); if (body || ground) things(); d.endCast();
        if (ground) {
            d.scenery("place0", -N * 0.1f, -N * 1.05f, N * 1.25f, N * 2.5f, 0, 0, 1, 1, 0, 0, 1, 1);
            // Sun rays of torn yellow and orange paper behind them.
            d.four(0, 0, N, 0, N, N, 0, N, 0xffc21f, 1, 0.80f);
            for (int i = 0; i < 12; i++) { double q = i * Math.PI / 6 + 0.1, w = Math.PI / 12; float cx = N * 0.5f, cy = N * 0.42f, r = N; d.four(cx, cy, cx, cy, cx + r * (float) Math.cos(q), cy + r * (float) Math.sin(q), cx + r * (float) Math.cos(q + w), cy + r * (float) Math.sin(q + w), 0xf58a1d, 1, 0.55f); }
            d.flush();
        } else { d.four(0, 0, N, 0, N, N, 0, N, plain, 1, 1); d.flush(); }
        if (body) { things(); d.flush(); }
        return gl.image();
    }
    public static void main(String[] v) throws Exception {
        gl = new DesktopGl(N, N); app = new App(new Desk()); app.art.wait = true; app.created(gl); app.resized(N, N); d = app.d; app.art.want("hen", 0, false); app.art.want("elephant", 0, false); app.art.want("melon", 0, false);
        gl.skip = false; app.frame(1 / 60f, 1);
        BufferedImage back = draw(true, false, 0), full = draw(true, true, 0), dark = draw(false, true, 0), light = draw(false, true, 0xffffff), front = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int p = dark.getRGB(x, y), q = light.getRGB(x, y), a = 255 - ((q >> 8 & 255) - (p >> 8 & 255)); a = Math.max(0, Math.min(255, a));
            if (a < 6) { front.setRGB(x, y, 0); continue; }
            int c = a << 24; for (int k = 0; k < 24; k += 8) c |= Math.min(255, (p >> k & 255) * 255 / a) << k; front.setRGB(x, y, c);
        }
        String[] name = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"}; int[] size = {108, 162, 216, 324, 432};
        for (int i = 0; i < 5; i++) { File o = new File(v[0], "mipmap-" + name[i]); o.mkdirs(); ImageIO.write(small(back, size[i]), "png", new File(o, "icon_back.png")); ImageIO.write(small(front, size[i]), "png", new File(o, "icon_front.png")); ImageIO.write(rounded(full, size[i] * 48 / 108), "png", new File(o, "icon.png")); }
        BufferedImage p = new BufferedImage(1100, 560, BufferedImage.TYPE_INT_RGB); Graphics2D g = p.createGraphics(); g.setColor(new Color(0x5d7886)); g.fillRect(0, 0, 1100, 560);
        g.drawImage(rounded(full, 512), 24, 24, null); g.drawImage(rounded(full, 192), 570, 24, null); g.drawImage(rounded(full, 96), 790, 24, null); g.drawImage(rounded(full, 48), 910, 24, null); ImageIO.write(p, "png", new File(v[1])); ImageIO.write(rounded(full, 512), "png", new File(new File(v[1]).getParentFile(), "icon-512.png"));
    }
    /** What a round-cornered launcher shows: the middle two thirds. */
    static BufferedImage rounded(BufferedImage f, int n) {
        int c = N * 72 / 108, o = (N - c) / 2; BufferedImage q = small(f.getSubimage(o, o, c, c), n), r = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB); Graphics2D g = r.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.fillRoundRect(0, 0, n, n, n * 45 / 100, n * 45 / 100); g.setComposite(AlphaComposite.SrcIn); g.drawImage(q, 0, 0, null); return r;
    }
    static BufferedImage small(BufferedImage f, int n) { while (f.getWidth() > n * 2) f = to(f, f.getWidth() / 2); return to(f, n); }
    static BufferedImage to(BufferedImage f, int n) { BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(f, 0, 0, n, n, null); return o; }
}
