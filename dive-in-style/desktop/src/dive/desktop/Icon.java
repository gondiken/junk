package dive.desktop;

import dive.gfx.*;
import dive.sim.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;

/** Paints the app's icon with the game's own brush, fires it, and writes every size. Icon android/res [preview.png] */
public final class Icon {
    static BufferedImage paint() {
        int n = 1080;
        DesktopGl gl = new DesktopGl(n, n);
        Pen p = new Pen(gl);
        Pot pot = new Pot(gl);
        int[] sheet = gl.sheet(n, n);
        p.size(n, n);
        gl.onto(sheet, n, n);
        gl.clear(0.08f, 0.06f, 0.05f);
        Look k = Look.DAY;
        float m = n * 0.5f, r = n * 0.318f;
        // The inside of a cup: a round field of clay with a key border.
        p.dot(m, m, r * 1.03f, Look.CLAY);
        p.ring(m, m, r * 0.965f, r * 0.025f, Look.BLACK);
        // The sea.
        float sea = m + r * 0.40f;
        float[] o = new float[2 * 42];
        for (int i = 0; i < 42; i++) {
            double a = Math.asin(0.40 / 0.945) + (Math.PI - 2 * Math.asin(0.40 / 0.945)) * i / 41;
            o[i * 2] = m + (float) Math.cos(a) * r * 0.945f;
            o[i * 2 + 1] = m + (float) Math.sin(a) * r * 0.945f;
        }
        p.shape(m, m + r * 0.7f, o, false, Look.BLACK);
        p.plain();
        p.scale(1, -1);
        for (int i = 0; i < 4; i++) Deco.curl(p, m - r * 0.84f + i * r * 0.42f, -sea - r * 0.02f, r * 0.42f, r * 0.27f, r * 0.09f, Look.BLACK);
        for (int i = 0; i < 3; i++) Deco.curl(p, m - r * 0.58f + i * r * 0.40f, -sea - r * 0.30f, r * 0.34f, r * 0.15f, r * 0.045f, Look.CREAM);
        p.plain();
        // The diver, in one bold shape.
        Body b = new Body();
        b.set(Body.HANDS);
        Figure f = new Figure();
        f.time = 1.2f;
        f.wrap = 4;
        p.push();
        p.move(m + r * 0.02f, m - r * 0.26f);
        p.scale(r * 0.74f, -r * 0.74f);
        p.turn(-2.42f);
        p.move(-b.cx, -b.cy);
        f.draw(p, k, false, b, 0);
        p.pop();
        p.flush();
        gl.onto(null, n, n);
        pot.window = -0.42f;
        pot.fill(sheet, n, n, 0, 0, 2.2f);
        // The turn of the pot widens the middle; the round field is made round again.
        BufferedImage im = gl.image(), o2 = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        int more = n * 9 / 100;
        Graphics2D g = o2.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(im, 0, -more / 2, n, n + more, null);
        return o2;
    }

    public static void main(String[] a) throws Exception {
        BufferedImage big = paint();
        int[] size = {48, 72, 96, 144, 192};
        String[] name = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int cut = big.getWidth() / 6;
        BufferedImage mid = big.getSubimage(cut, cut, cut * 4, cut * 4);
        for (int i = 0; i < 5; i++) {
            File d = new File(a[0], "mipmap-" + name[i]);
            d.mkdirs();
            javax.imageio.ImageIO.write(fit(big, size[i] * 9 / 4, false), "png", new File(d, "icon_back.png"));
            // Before Android 8 the icon brings its own round shape.
            javax.imageio.ImageIO.write(fit(mid, size[i], true), "png", new File(d, "icon.png"));
        }
        if (a.length < 2) return;
        BufferedImage s = new BufferedImage(1000, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = s.createGraphics();
        g.setColor(new Color(0xDDE3EA));
        g.fillRect(0, 0, 1000, 600);
        g.drawImage(fit(big, 560, false), 20, 20, null);
        g.drawImage(fit(mid, 300, true), 620, 20, null);
        g.drawImage(fit(mid, 120, true), 620, 380, null);
        g.drawImage(fit(mid, 60, true), 780, 400, null);
        javax.imageio.ImageIO.write(s, "png", new File(a[1]));
    }

    static BufferedImage fit(BufferedImage im, int n, boolean round) {
        Image small = im.getScaledInstance(n, n, Image.SCALE_AREA_AVERAGING);
        BufferedImage flat = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        flat.createGraphics().drawImage(small, 0, 0, null);
        if (!round) return flat;
        BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new TexturePaint(flat, new Rectangle(n, n)));
        g.fill(new Ellipse2D.Float(0.5f, 0.5f, n - 1, n - 1));
        return o;
    }
}
