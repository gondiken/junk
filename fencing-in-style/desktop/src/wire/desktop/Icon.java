package wire.desktop;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import wire.gfx.*;

/** Draws the app's icon with the game's own wire, plaster and shadow: Icon android/res [preview.png]. A fencer's head behind the mask, chin up. */
public final class Icon {
    static final int N = 1296; static Stage s; static DesktopGl gl;
    static final float X = -0.06f, Y = 1.36f, K = 3.7f;
    static void head(Wire v) {
        Look l = new Look(); l.nose = 1; l.hair = 6; l.color = 0xd8402a; l.stout = 1; v.warp = null; v.sides = 12; v.fine = 3; v.color(0x1d1a1c, 0.7f); final float R = 0.043f;
        Face.bend(v, new Face.Put() { public void p(Wire w, float x, float y, float z) { w.p(X + x * K, Y + y * K, 0.30f + z * 1.2f); } public void bead(Wire w, float x, float y, float z, float r) { w.bead(X + x * K, Y + y * K, 0.30f + z * 1.2f, r); } }, l, 0.35f, 0, R);
        // The collar, and the blade held up before the face.
        v.color(0xd8402a, 0.6f); v.wrap(X - 0.13f, Y - 0.40f, 0.30f, X - 0.17f, Y - 0.92f, 0.30f, 0.20f, 0.046f, 5);
    }
    static void sword(Wire v) { float x = 0.56f; v.warp = null; v.sides = 12; v.fine = 3; v.sub = 3; v.color(0xcfd4d8, 0.9f); v.begin(0.028f); v.p(x, Y - 0.46f, 0.42f); v.p(x + 0.01f, Y, 0.42f); v.p(x - 0.05f, Y + 0.62f, 0.42f); v.end(false); v.color(0xd8402a, 0.6f); v.bead(x - 0.05f, Y + 0.62f, 0.42f, 0.075f); v.color(0xd9a02a, 0.8f); v.wrap(x, Y - 0.47f, 0.42f, x, Y - 0.40f, 0.42f, 0.13f, 0.036f, 2); v.color(0x1d1a1c, 0.7f); v.wrap(x, Y - 0.74f, 0.42f, x, Y - 0.50f, 0.42f, 0.030f, 0.028f, 4); }
    static BufferedImage draw(boolean shadow, boolean body) {
        s.place(0); s.wide = 2.65f; s.cx = 0; s.cy = Y - 0.02f; s.eyeUp = 0; s.winX = 50; s.left = 50; s.right = 51; s.lampX = -0.4f; s.begin(); Wire v = body ? s.hang : s.ghost; if (shadow || body) { head(v); sword(v); } s.end(); return gl.image();
    }
    public static void main(String[] v) throws Exception {
        gl = new DesktopGl(N, N); s = new Stage(new Desk()); s.created(gl); s.size(N, N); BufferedImage back = draw(true, false), full = draw(true, true), front = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        // The wire alone: wherever the two pictures differ.
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) { int p = back.getRGB(x, y), q = full.getRGB(x, y), d = Math.max(Math.abs((p >> 16 & 255) - (q >> 16 & 255)), Math.max(Math.abs((p >> 8 & 255) - (q >> 8 & 255)), Math.abs((p & 255) - (q & 255)))); if (d > 5) front.setRGB(x, y, Math.min(255, d * 9) << 24 | q & 0xffffff); }
        String[] name = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"}; int[] size = {108, 162, 216, 324, 432};
        for (int i = 0; i < 5; i++) { File o = new File(v[0], "mipmap-" + name[i]); o.mkdirs(); ImageIO.write(small(back, size[i]), "png", new File(o, "icon_back.png")); ImageIO.write(small(front, size[i]), "png", new File(o, "icon_front.png")); ImageIO.write(rounded(full, size[i] * 48 / 108), "png", new File(o, "icon.png")); }
        if (v.length > 1) { BufferedImage p = new BufferedImage(1000, 560, BufferedImage.TYPE_INT_RGB); Graphics2D g = p.createGraphics(); g.setColor(new Color(0x5d7886)); g.fillRect(0, 0, 1000, 560); g.drawImage(rounded(full, 512), 24, 24, null); g.drawImage(rounded(full, 192), 570, 24, null); g.drawImage(rounded(full, 96), 790, 24, null); g.drawImage(rounded(full, 48), 910, 24, null); ImageIO.write(p, "png", new File(v[1])); ImageIO.write(rounded(full, 512), "png", new File(new File(v[1]).getParentFile(), "icon-512.png")); }
    }
    /** What a round-cornered launcher shows: the middle two thirds. */
    static BufferedImage rounded(BufferedImage f, int n) {
        int c = N * 72 / 108, o = (N - c) / 2; BufferedImage q = small(f.getSubimage(o, o, c, c), n), r = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB); Graphics2D g = r.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.fillRoundRect(0, 0, n, n, n * 45 / 100, n * 45 / 100); g.setComposite(AlphaComposite.SrcIn); g.drawImage(q, 0, 0, null); return r;
    }
    static BufferedImage small(BufferedImage f, int n) { while (f.getWidth() > n * 2) f = to(f, f.getWidth() / 2); return to(f, n); }
    static BufferedImage to(BufferedImage f, int n) { BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(f, 0, 0, n, n, null); return o; }
}
