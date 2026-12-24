package umber.desktop;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import umber.gfx.Figure;
import umber.gfx.Look;
import umber.gfx.Paint;
import umber.gfx.Props;

/** Paints the app's icon with the game's own knife and writes it in every size. Icon android/res [preview.png] */
public final class Icon {
    static Paint p;

    static void s(int cell, double x, double y, double deg, double len, double wide, int a, int b, double relief) {
        p.stroke(cell, (float) x, (float) y, (float) Math.toRadians(deg), (float) len, (float) wide, a, b, 1, (float) relief);
    }

    static BufferedImage paint() throws Exception {
        int n = 1296;
        DesktopGl gl = new DesktopGl(n, n);
        p = new Paint(gl, Files.readAllBytes(Paths.get("assets/strokes.bin")));
        gl.into(-1, 0, 0);
        gl.clear(0.10f, 0.42f, 0.50f, 1);
        p.look(0, 0, 1, 1);
        java.util.Random r = new java.util.Random(12);
        // Sky with a low sun, then the cliff leaning over it.
        int[] sky = {0x0F5468, 0x166F80, 0x248C96, 0x4FB0AC};
        for (int i = 0; i < 46; i++) {
            double x = -1.1 + r.nextDouble() * 2.2, t = i / 46.0, y = 1.1 - t * 2.2;
            int k = Math.min(3, (int) (t * 2.6 + r.nextDouble() * 1.1));
            s(Paint.KNIFE + i % 8, x, y, -10 + r.nextDouble() * 14, 0.95, 0.30, sky[k], sky[Math.min(3, k + 1)], 0.45);
        }
        p.lay();
        int[] rock = {0x8A3320, 0xB84D1C, 0xD5651F, 0xEB8230, 0xF6A24A};
        for (int i = 0; i < 84; i++) {
            double y = -1.2 + r.nextDouble() * 2.5, edge = 0.22 - 0.42 * y, x = edge + 0.16 + r.nextDouble() * 1.7;
            int k = x < edge + 0.42 ? 3 : (int) (r.nextDouble() * 3.2);
            s(Paint.KNIFE + i % 8, x, y, 108 + r.nextDouble() * 16, 0.85, 0.44, rock[k], rock[Math.min(4, k + 1)], 0.6);
        }
        p.lay();
        // The climber, by one hand, reaching for the next hold.
        umber.sim.Hold have = new umber.sim.Hold(0, 0.20f, 1.02f, 0, 1, 0.11f, 3), next = new umber.sim.Hold(0, -0.42f, 1.26f, 0, 1, 0.11f, 5);
        umber.sim.Hold low = new umber.sim.Hold(0, 0.42f, -0.62f, 0, 1, 0.10f, 8), side = new umber.sim.Hold(0, 0.02f, -0.92f, 0, 1, 0.10f, 9);
        umber.sim.Climber c = new umber.sim.Climber();
        c.place(new umber.sim.Hold[]{null, have, side, low}, 0.05f, 0.12f);
        java.util.List<umber.sim.Hold> all = java.util.Arrays.asList(have, next, low, side);
        c.drag(c.limbs[0]);
        c.limbs[0].wantX = next.x + 0.05f;
        c.limbs[0].wantY = next.y - 0.12f;
        for (int k = 0; k < 90; k++) c.step(1 / 60f, all);
        float half = 1.80f, mx = -0.03f, my = 0.17f;
        p.look(mx, my, half, half);
        Props q = new Props(p);
        q.look = Look.of(0);
        for (umber.sim.Hold h : all) q.hold(h, 0, 0, 0);
        p.lay();
        Figure f = new Figure(p);
        f.wear.head = 1;
        f.wear.hat = 0xF7C52C;
        f.wear.hatBand = 0xFFF1CC;
        f.wear.hair = 0x9A4420;
        f.wear.top = 0xE23A2A;
        f.wear.topMark = 0xFFE9BE;
        f.wear.pattern = 1;
        f.wear.legs = 0xF1E2C2;
        f.wear.shoes = 0xE23A2A;
        for (int k = 0; k < 30; k++) {
            p.drop();
            f.draw(c, 0.03f, 1, next.x, next.y);
        }
        p.lay();
        return gl.image();
    }

    static BufferedImage size(BufferedImage a, int n, boolean round) {
        // By halves, so that small icons stay clean.
        BufferedImage b = a;
        while (b.getWidth() / 2 >= n) b = one(b, b.getWidth() / 2, false);
        return one(b, n, round);
    }

    static BufferedImage one(BufferedImage a, int n, boolean round) {
        BufferedImage o = new BufferedImage(n, n, round ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (round) {
            g.setPaint(new TexturePaint(one(a, n, false), new Rectangle(n, n)));
            g.fill(new Ellipse2D.Float(n * 0.02f, n * 0.02f, n * 0.96f, n * 0.96f));
        } else g.drawImage(a, 0, 0, n, n, null);
        g.dispose();
        return o;
    }

    public static void main(String[] a) throws Exception {
        BufferedImage all = paint(), middle = all.getSubimage(216, 216, 864, 864);
        String[] names = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int[] of = {48, 72, 96, 144, 192};
        for (int i = 0; i < 5; i++) {
            File d = new File(a[0], "mipmap-" + names[i]);
            d.mkdirs();
            javax.imageio.ImageIO.write(size(middle, of[i], true), "png", new File(d, "icon.png"));
            javax.imageio.ImageIO.write(size(all, of[i] * 9 / 4, false), "png", new File(d, "icon_back.png"));
        }
        if (a.length < 2) return;
        BufferedImage v = new BufferedImage(1100, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = v.createGraphics();
        g.setColor(new Color(0xE8E8EC));
        g.fillRect(0, 0, 1100, 560);
        g.drawImage(size(middle, 520, true), 20, 20, null);
        g.drawImage(size(middle, 192, true), 580, 30, null);
        g.drawImage(size(middle, 96, true), 800, 30, null);
        g.drawImage(size(middle, 48, true), 920, 30, null);
        g.drawImage(size(all, 260, false), 580, 270, null);
        javax.imageio.ImageIO.write(v, "png", new File(a[1]));
    }
}
