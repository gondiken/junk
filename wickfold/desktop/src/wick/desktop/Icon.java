package wick.desktop;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import wick.gfx.*;

/** Puts the game's own dog and a sheep in front of the lamp and writes the app's icon in every size. Icon android/res [preview.png] */
public final class Icon {
    static BufferedImage paint() throws Exception {
        int n = 1080;
        DesktopGl gl = new DesktopGl(n, n);
        Desk desk = new Desk(null);
        Art art = new Art(desk.text("art.txt"));
        Brush b = new Brush(gl, gl.texture(Art.WIDE, Art.HIGH, desk.picture("art"), true, false), gl.texture(1024, 1024, desk.picture("tile"), true, true));
        gl.clear(0.45f, 0.13f, 0.05f);
        b.size(n, n);
        // The screen: a warm red cloth, with the lamp as a low moon behind it.
        b.lamp(n * 0.5f, n * 0.47f, n * 0.60f, 0xFFFFFF, 1);
        float m = n * 0.5f;
        b.blur = 3;
        b.wash = 0xFFB8431A;
        disc(b, art, m, m, n * 1.5f);
        b.wash = 0;
        b.flush();
        b.blur = 0;
        for (int i = 0; i < 9; i++) {
            b.alpha = 0.16f;
            b.wash = 0xFFF09A3C;
            disc(b, art, m, n * 0.46f, n * (0.98f - i * 0.035f));
        }
        b.alpha = 1;
        b.own = 0.6f;
        b.wash = 0xFFFFCE73;
        for (int i = 0; i < 7; i++) disc(b, art, m, n * 0.49f, n * (0.88f - i * 0.02f));
        b.own = 0;
        b.wash = 0;
        b.flush();
        Puppet sheep = new Puppet(art, "sheep", 1, 1, 0.3f), dog = new Puppet(art, "collie", 1, 1, 0.1f);
        sheep.turnTo(-1);
        dog.turnTo(1);
        for (int i = 0; i < 40; i++) {
            sheep.watches = true;
            sheep.watchX = -3;
            sheep.step(0, 0, 0, 0, 1 / 60f);
            dog.low01 = 0.2f;
            dog.watches = true;
            dog.watchX = 0.9f;
            dog.step(0, 0, 0, 0, 1 / 60f);
        }
        b.lamp(n * 0.5f, n * 0.30f, n * 0.75f, 0xFFFFFF, 1.12f);
        dog.draw(b, n * 0.055f, n * 0.965f, 0, 0, n * 0.76f);
        sheep.draw(b, n * 0.645f, n * 0.755f, 0, 0, n * 0.27f);
        b.flush();
        return gl.image();
    }

    /** A round piece of light, from the middle of the soft blob. */
    static void disc(Brush b, Art art, float x, float y, float wide) {
        Art.Piece p = art.get("blob");
        b.put(p, x, y, wide / (p.x1 - p.x0));
    }

    public static void main(String[] a) throws Exception {
        BufferedImage big = paint();
        int[] size = {48, 72, 96, 144, 192};
        String[] name = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        for (int i = 0; i < 5; i++) {
            File d = new File(a[0], "mipmap-" + name[i]);
            d.mkdirs();
            javax.imageio.ImageIO.write(fit(big, size[i] * 9 / 4, false), "png", new File(d, "icon_back.png"));
            // Before Android 8 the icon brings its own round shape.
            int cut = big.getWidth() / 6;
            javax.imageio.ImageIO.write(fit(big.getSubimage(cut, cut, cut * 4, cut * 4), size[i], true), "png", new File(d, "icon.png"));
        }
        if (a.length < 2) return;
        BufferedImage s = new BufferedImage(1000, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = s.createGraphics();
        g.setColor(new Color(0xDDE3EA));
        g.fillRect(0, 0, 1000, 600);
        int cut = big.getWidth() / 6;
        g.drawImage(fit(big, 560, false), 20, 20, null);
        g.drawImage(fit(big.getSubimage(cut, cut, cut * 4, cut * 4), 300, true), 620, 20, null);
        g.drawImage(fit(big.getSubimage(cut, cut, cut * 4, cut * 4), 120, true), 620, 380, null);
        g.drawImage(fit(big.getSubimage(cut, cut, cut * 4, cut * 4), 60, true), 780, 400, null);
        javax.imageio.ImageIO.write(s, "png", new File(a[1]));
    }

    static BufferedImage fit(BufferedImage im, int n, boolean round) {
        BufferedImage o = new BufferedImage(n, n, round ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Image half = im.getScaledInstance(n, n, Image.SCALE_AREA_AVERAGING);
        BufferedImage flat = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        flat.createGraphics().drawImage(half, 0, 0, null);
        Graphics2D g = o.createGraphics();
        if (round) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new TexturePaint(flat, new Rectangle(n, n)));
            g.fill(new Ellipse2D.Float(0.5f, 0.5f, n - 1, n - 1));
        } else g.drawImage(flat, 0, 0, null);
        return o;
    }
}
