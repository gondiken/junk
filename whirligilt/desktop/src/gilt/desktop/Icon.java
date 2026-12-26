package gilt.desktop;

import gilt.gfx.*;
import gilt.sim.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Draws the app's icon with the game's own lacquer: Icon android/res [preview.png]. A vermilion top at the heart of the golden line it has drawn. */
public final class Icon {
    static final int N = 1728;
    static Stage s; static DesktopGl gl; static Dish d; static Stage.Bowl bowl; static int[] line; static Design top = Design.ALL[30];
    static BufferedImage draw(boolean ground, boolean body, float r, float g, float b) {
        s.cam.x = 0.004f; s.cam.y = -0.0005f; s.cam.z = 0.020f; s.cam.far = 1.2f; s.cam.steep = 0.70f; s.cam.wide = 0.0640f;
        s.begin(N, N, r, g, b); s.noShade(); double[] a = {0.20, -0.10, 0}; a[2] = Math.sqrt(1 - a[0] * a[0] - a[1] * a[1]); double z = d.height(0, 0) + 0.001;
        s.shade[0] = 0.004f; s.shade[1] = 0; s.shade[2] = 0.026f; s.shade[3] = 0.030f;
        if (ground) s.dish(bowl, 0, 0, line, 0, 1.0f);
        if (body) s.top(top, 0, 0, -0.004, z, a, 0.35, 0, 1.2f, true, null, 1.55f, 1);
        return gl.image();
    }
    public static void main(String[] v) throws Exception {
        gl = new DesktopGl(N, N); s = new Stage(new Desk()); s.created(gl); d = new Dish(); d.radius = 0.2; d.depth = 0.03; d.build(); bowl = s.bowl(d, 2, true); s.w = s.h = N; line = s.trail(2048);
        for (int pass = 0; pass < 2; pass++) { Soup q = new Soup(); q.color(pass, 1 - pass, 0, 1); double x0 = 0, y0 = 0, o0 = 0; int n = 420;
            for (int i = 0; i <= n; i++) { double t = i / (double) n, th = 0.3 + pass * Math.PI + t * 6.6, r = 0.020 + 0.062 * Math.pow(t, 0.9), x = r * Math.cos(th) / Stage.TRAIL, y = r * Math.sin(th) * 1.0 / Stage.TRAIL, w = (0.0052 * Math.sin(Math.PI * Math.min(1, t * 1.02)) + 0.0004) / Stage.TRAIL;
                double nx = Math.cos(th), ny = Math.sin(th); if (i > 0) q.strip((float) (x0 - nx * o0), (float) (y0 - ny * o0), (float) (x0 + nx * o0), (float) (y0 + ny * o0), (float) (x - nx * w), (float) (y - ny * w), (float) (x + nx * w), (float) (y + ny * w)); x0 = x; y0 = y; o0 = w; }
            s.mark(line, 2048, q, 0); }
        BufferedImage back = draw(true, false, 0, 0, 0), full = draw(true, true, 0, 0, 0), dark = draw(false, true, 0, 0, 0), light = draw(false, true, 1, 1, 1), front = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) { int p = dark.getRGB(x, y), q = light.getRGB(x, y), a = 255 - ((q >> 8 & 255) - (p >> 8 & 255)); a = Math.max(0, Math.min(255, a)); if (a < 6) { front.setRGB(x, y, 0); continue; } int c = a << 24; for (int k = 0; k < 24; k += 8) c |= Math.min(255, (p >> k & 255) * 255 / a) << k; front.setRGB(x, y, c); }
        String[] name = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"}; int[] size = {108, 162, 216, 324, 432};
        for (int i = 0; i < 5; i++) { File o = new File(v[0], "mipmap-" + name[i]); o.mkdirs(); ImageIO.write(small(back, size[i]), "png", new File(o, "icon_back.png")); ImageIO.write(small(front, size[i]), "png", new File(o, "icon_front.png")); ImageIO.write(rounded(full, size[i] * 48 / 108), "png", new File(o, "icon.png")); }
        if (v.length > 1) { BufferedImage p = new BufferedImage(1100, 560, BufferedImage.TYPE_INT_RGB); Graphics2D g = p.createGraphics(); g.setColor(new Color(0x5d7886)); g.fillRect(0, 0, 1100, 560); g.drawImage(rounded(full, 512), 24, 24, null); g.drawImage(rounded(full, 192), 570, 24, null); g.drawImage(rounded(full, 96), 790, 24, null); g.drawImage(rounded(full, 48), 910, 24, null); ImageIO.write(p, "png", new File(v[1])); ImageIO.write(rounded(full, 512), "png", new File(new File(v[1]).getParentFile(), "icon-512.png")); }
    }
    /** What a round-cornered launcher shows: the middle two thirds. */
    static BufferedImage rounded(BufferedImage f, int n) {
        int c = N * 72 / 108, o = (N - c) / 2; BufferedImage q = small(f.getSubimage(o, o, c, c), n), r = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB); Graphics2D g = r.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.fillRoundRect(0, 0, n, n, n * 45 / 100, n * 45 / 100); g.setComposite(AlphaComposite.SrcIn); g.drawImage(q, 0, 0, null); return r;
    }
    static BufferedImage small(BufferedImage f, int n) {
        while (f.getWidth() > n * 2) f = to(f, f.getWidth() / 2); return to(f, n);
    }
    static BufferedImage to(BufferedImage f, int n) { BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(f, 0, 0, n, n, null); return o; }
}
