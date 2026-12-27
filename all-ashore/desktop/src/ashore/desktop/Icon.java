package ashore.desktop;

import ashore.gfx.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Paints the icon with the game's own brush: her hook on its rope, against the evening, over the water. Icon [res folder]. */
final class Icon {
    static final int N = 864; static float m(float v) { return u(50 + (v - 48) * .70f); } static float z(float v) { return u(v * .74f); }
    static float u(float v) { return v * N / 100; }
    public static void main(String[] a) throws Exception {
        DesktopGl g = new DesktopGl(N, N); ashore.gfx.Paint p = new ashore.gfx.Paint(Zoo.files()); p.created(g); p.size(N, N); p.clearLines(); p.top.clear(); Lines l = p.over;
        int[] sky = {0x4a2f8a, 0x7a3a9a, 0xc4508a, 0xf0685a, 0xff8a3c, 0xffb43a, 0xffd050}; for (int i = 0; i < 90; i++) { float y = -4 + i * 1.02f + 4 * V.hash(i), k = V.clamp(y / 74 + .1f * (V.hash(i + 7) - .5f), 0, .999f); l.ink(sky[(int) (k * 7)], 1).seed(i); l.dab(u(110 * V.hash(i * 3.7f)), u(y), -.35f + .2f * V.hash(i + 2), u(70), u(11)); }
        int[] sea = {0x0d3f58, 0x12728a, 0x1aa6a8, 0x35e0d2}; for (int r = 0; r < 5; r++) for (int i = 0; i < 16; i++) { float x = i * 7.4f - 5 + r * 3, y = 71 + r * 6.5f - 5 * V.sin(x * .085f + .4f + r * .3f); l.ink(sea[(i * 3 + r) % 7 % 4], 1).seed(i + 200 + r * 40); l.dab(u(x), u(y + 4), -.38f * V.cos(x * .085f + .4f + r * .3f), u(26), u(9)); } for (int i = 0; i < 13; i++) { float x = i * 8.6f - 2, y = 71.5f - 5 * V.sin(x * .085f + .4f); l.ink(0xf6ecd4, 1).seed(i + 300); l.dab(u(x), u(y), -.38f * V.cos(x * .085f + .4f), u(14), u(2.6f)); }
        float[][] c = {{1.7f, 1.0f, 0xff4a38}, {-1.7f, -1.0f, 0x35e0d2}, {0, 0, 0x14101c}, {0, 0, 0xf6ecd4}}; for (int k = 0; k < 4; k++) { float dx = c[k][0], dy = c[k][1], w = k < 3 ? 13.5f : 7.6f; if (k == 2) w = 14.5f; if (k < 2) w = 13.5f; l.ink((int) c[k][2], 1);
            rope(l, dx, dy, k == 3 ? 0xffc83a : (int) c[k][2], k < 3 ? 9 : 4.4f); l.ink((int) c[k][2], 1); l.seed(21).straight(m(50 + dx), m(31 + dy), m(50 + dx), m(60 + dy), z(w), 0); for (int q = -1; q <= 1; q += 2) { float[] pt = new float[2 * 9]; for (int i = 0; i < 9; i++) { float f = i / 8f, an = (float) Math.PI * f * 1.12f; pt[i * 2] = m(50 + dx + q * (13 - 13 * V.cos(an))); pt[i * 2 + 1] = m(56 + dy + 13 * V.sin(an)); } l.seed(30 + q); l.line(pt, null, 9, z(w * .82f), 0, false); float ex = 50 + dx + q * 26, ey = 45 + dy; }
            l.seed(40).ring(m(50 + dx), m(25 + dy), z(6.2f), z(6.2f), 0, 1.15f, z(w * .52f), 0); }
        p.frameFlat(); BufferedImage im = g.image(); ImageIO.write(im, "png", new File("build/icon.png")); if (a.length > 0) { String[] d = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"}; int[] s = {48, 72, 96, 144, 192}; for (int i = 0; i < 5; i++) { save(im, 0, N, s[i] * 9 / 4, 0, new File(a[0] + "/mipmap-" + d[i] + "/icon_back.png")); save(im, N / 6, N * 2 / 3, s[i], s[i] * .22f, new File(a[0] + "/mipmap-" + d[i] + "/icon.png")); } save(im, N / 6, N * 2 / 3, 512, 0, new File("build/icon-512.png")); }
    }
    private static void rope(Lines l, float dx, float dy, int rgb, float w) { l.ink(rgb, 1); float[] q = new float[2 * 14]; for (int i = 0; i < 14; i++) { float f = i / 13f; q[i * 2] = m(50 + dx + 2 + f * 46 + 7 * V.sin(f * 5)); q[i * 2 + 1] = m(19 + dy - f * 26 + 5 * V.sin(f * 4)); } l.seed(9); l.line(q, null, 14, z(w), 0, false); }
    private static void save(BufferedImage im, int off, int size, int px, float round, File f) throws Exception { BufferedImage o = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB); BufferedImage s = im.getSubimage(off, off, size, size); while (s.getWidth() > px * 2) { int h = s.getWidth() / 2; BufferedImage t = new BufferedImage(h, h, BufferedImage.TYPE_INT_RGB); Graphics2D q = t.createGraphics(); q.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); q.drawImage(s, 0, 0, h, h, null); s = t; } Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); if (round > 0) { TexturePaint tp = new TexturePaint(scaled(s, px), new Rectangle(0, 0, px, px)); g.setPaint(tp); g.fill(new RoundRectangle2D.Float(0, 0, px, px, round * 2, round * 2)); } else g.drawImage(s, 0, 0, px, px, null); ImageIO.write(o, "png", f); }
    private static BufferedImage scaled(BufferedImage s, int px) { BufferedImage t = new BufferedImage(px, px, BufferedImage.TYPE_INT_RGB); Graphics2D q = t.createGraphics(); q.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); q.drawImage(s, 0, 0, px, px, null); return t; }
}
