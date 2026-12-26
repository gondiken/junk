package hoop.desktop;

import hoop.M;
import hoop.gfx.*;
import java.io.File;
import javax.imageio.ImageIO;

/** Cuts the picture for the launcher: a player on the way to the ring. Icon out.png size [share of the picture that is always seen] */
public final class Icon {
    public static void main(String[] a) throws Exception {
        Desk.files();
        int n = Integer.parseInt(a[1]), big = n * 3;
        float seen = a.length > 2 ? Float.parseFloat(a[2]) : 1;
        DesktopGl gl = new DesktopGl(big, big);
        Clip.load();
        Letters.load();
        Paper p = new Paper(gl);
        p.size(big, big);
        p.edge = big * seen * .008f;
        Figure f = new Figure(p);
        // One unit is the part that is always seen; the middle is at 0, 0.
        float u = big * seen, o = big / 2f;
        p.begin(0x23B3A6);
        lay(p, Cut.sheet(3, 3, .02f, 3), o, o, u, .02f, 0x23B3A6, 0, 4);
        lay(p, Cut.sheet(3, .9f, .04f, 3), o, o + .72f * u, u, -.05f, 0x4C3E9A, 1.2f, 1);
        lay(p, Shapes.sun(18, .16f), o + .12f * u, o - .04f * u, u * .56f, .1f, 0xF7C531, 1.2f, 2);
        // Board and ring, from the side of the court.
        float bx = o + .30f * u, by = o + .06f * u;
        lay(p, Cut.sheet(.36f, .27f, .012f, 5), bx + .01f * u, by, u, .04f, 0xFBF4E4, 1.5f, 5);
        lay(p, Cut.sheet(.18f, .13f, .008f, 6), bx - .01f * u, by + .035f * u, u, .04f, 0xE4502F, 0, 6);
        lay(p, Cut.sheet(.135f, .088f, .006f, 7), bx - .01f * u, by + .037f * u, u, .04f, 0xFBF4E4, 0, 7);
        for (int i = 0; i < 5; i++) { float x0 = -.12f + i * .06f; line(p, bx - .03f * u + x0 * u, by + .125f * u, bx - .03f * u + x0 * .62f * u, by + .30f * u, .012f * u, 0xFFFFFF); }
        for (int i = 1; i < 4; i++) line(p, bx - .03f * u - (.12f - i * .013f) * u, by + (.125f + i * .046f) * u, bx - .03f * u + (.12f - i * .013f) * u, by + (.128f + i * .046f) * u, .010f * u, 0xFFFFFF);
        lay(p, Cut.sheet(.29f, .036f, .008f, 9), bx - .03f * u, by + .118f * u, u, .02f, 0xE4502F, .8f, 9);
        // The player, all recorded movement like in the game.
        Look l = new Look();
        l.skin = 0x8A4B2E; l.hair = 0x2A1A2A; l.cut = 3; l.shirt = 0xFBF4E4; l.trim = 0xE4502F; l.shorts = 0x2A1A3C; l.stripe = 0xF7C531; l.number = 7; l.socks = 2; l.sock = 0xFBF4E4; l.shoe = 0xFBF4E4; l.sole = 0xE4502F;
        Eye e = new Eye();
        e.fov = 20;
        e.aim(0, 1.1f, 9, 0, 1.1f, 0);
        e.ready(big, big);
        float[] q = new float[Clip.N], w = new float[Clip.N];
        Clip c = Clip.get(System.getProperty("clip", "layup"));
        c.add(q, c.seconds() * Float.parseFloat(System.getProperty("at", ".6")), 1);
        float yaw = Float.parseFloat(System.getProperty("yaw", "0.9")), fx = M.sin(yaw), fz = M.cos(yaw), size = Float.parseFloat(System.getProperty("tall", "1.70")) * seen;
        float mx = Float.parseFloat(System.getProperty("x", "-.40")) * seen, my = 1.1f + Float.parseFloat(System.getProperty("y", "-2.80")) * seen;
        for (int k = 0; k < Clip.N; k += 3) { w[k] = mx + (fz * q[k] + fx * q[k + 2]) * size; w[k + 1] = my + q[k + 1] * size; w[k + 2] = (-fx * q[k] + fz * q[k + 2]) * size; }
        Figure.Mood m = new Figure.Mood();
        m.mouth = 1;
        m.open = .7f;
        l.tall = size;
        f.draw(e, w, l, m, 0, 0);
        Scene s = new Scene(p);
        float hx = Math.min(f.hand[0], f.hand[2]) , hy = Math.min(f.hand[1], f.hand[3]);
        int hi = f.hand[1] < f.hand[3] ? 0 : 2;
        s.eye.aim(0, 0, 9, 0, 0, 0);
        s.eye.ready(big, big);
        float r = .150f * u, g = .5f;
        s.ball(f.hand[hi] + r * .35f, f.hand[hi + 1] - r * .75f, r, new float[]{M.cos(g), -M.sin(g), 0, M.sin(g) * .8f, M.cos(g) * .8f, -.6f, M.sin(g) * .6f, M.cos(g) * .6f, .8f}, 1);
        p.flush();
        java.awt.image.BufferedImage im = gl.image(), out = new java.awt.image.BufferedImage(n, n, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D d = out.createGraphics();
        d.drawImage(im.getScaledInstance(n, n, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
        ImageIO.write(out, "png", new File(a[0]));
    }

    private static void lay(Paper p, Cut c, float x, float y, float size, float turn, int color, float lift, int seed) {
        p.flat(c, x, y, size, turn, seed);
        if (lift > 0) p.shade(c, size * .010f * lift, size * .016f * lift, size * .016f * lift, 0x1a1330, .40f);
        p.lay(c, color, 1);
    }

    private static void line(Paper p, float x0, float y0, float x1, float y1, float wide, int color) { p.ribbon(new float[]{x0, y0, 1, x1, y1, 1}, 2, wide, wide, color, 1); }
}
