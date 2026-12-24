package tide.desktop;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import tide.gfx.*;
import tide.sim.Kind;

/** Draws the app icon with the game's own crab: a front layer, a water layer behind it, and one flat preview. */
public final class Icon {
    static final int S = 1296; // 108 units of the adaptive icon at 12 pixels each

    static BufferedImage crab(DesktopGl gl, World w, float c) {
        gl.viewport(0, 0, S, S);
        gl.clear(c, c, c);
        w.shore = 0;
        w.time = 1;
        w.cam.shift = 0;
        w.cam.look(0, 0.6f, 0, 17.2f, 0.2f, 0, 0.095f, 1);
        Creatures.State s = new Creatures.State();
        s.t = 0.74f;
        w.rig.begin(0, 0, 0, 0, 1, 1, 1);
        Creatures.pose(w.rig, Kind.CRAB, s);
        // Both claws up, holding the pearl.
        w.rig.bone(2, 1, 0.42f, 0.38f, 0.2f, -0.62f, 0.12f, 0.42f, -0.03f, 0.05f, 0, 1.1f, 1.1f, 1.1f);
        w.rig.bone(3, 1, -0.42f, 0.38f, 0.2f, -0.62f, -0.12f, -0.42f, 0.03f, 0.05f, 0, 1.1f, 1.1f, 1.1f);
        w.add(Kind.CRAB, 0, 0xFFD35C, 0, 0, 0);
        w.bodies();
        return gl.image();
    }

    static BufferedImage scaled(BufferedImage i, int s) {
        BufferedImage o = i;
        while (o.getWidth() > s) {
            int n = Math.max(s, o.getWidth() / 2);
            BufferedImage t = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = t.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(o, 0, 0, n, n, null);
            o = t;
        }
        return o;
    }

    public static void main(String[] a) throws Exception {
        DesktopGl gl = new DesktopGl(S, S);
        Sculpt.quality = 3;
        World w = new World(gl, null);
        BufferedImage k = crab(gl, w, 0), l = crab(gl, w, 1), front = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        // The same picture on black and on white tells how solid every pixel is.
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int p = k.getRGB(x, y), q = l.getRGB(x, y), al = 255 - ((q >> 8 & 255) - (p >> 8 & 255));
            if (al <= 0) continue;
            int o = al << 24;
            // A little brighter and warmer than in the pool, to hold its own on a home screen.
            float grey = ((p & 255) + (p >> 8 & 255) + (p >> 16 & 255)) / 3f;
            for (int c = 0; c < 24; c += 8) o |= Math.max(0, Math.min(255, Math.round((grey + ((p >> c & 255) - grey) * 1.22f) * 1.16f * 255 / al))) << c;
            front.setRGB(x, y, o);
        }
        BufferedImage top = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = top.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float px = S * 0.5f, py = S * 0.325f, r = S * 0.083f;
        g.setPaint(new RadialGradientPaint(px, py, r * 2.1f, new float[]{0.35f, 1}, new Color[]{new Color(255, 250, 220, 190), new Color(255, 250, 220, 0)}));
        g.fill(new Ellipse2D.Float(px - r * 2.1f, py - r * 2.1f, r * 4.2f, r * 4.2f));
        g.drawImage(front, 0, 0, null);
        g.setPaint(new RadialGradientPaint(px - r * 0.3f, py - r * 0.35f, r * 1.5f, new float[]{0, 0.55f, 1}, new Color[]{Color.WHITE, new Color(0xFFEFE2), new Color(0xE3B9C6)}));
        g.fill(new Ellipse2D.Float(px - r, py - r, 2 * r, 2 * r));
        g.setPaint(new Color(255, 255, 255, 235));
        g.fill(new Ellipse2D.Float(px - r * 0.55f, py - r * 0.62f, r * 0.42f, r * 0.34f));

        BufferedImage back = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        g = back.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new LinearGradientPaint(0, 0, 0, S, new float[]{0, 0.62f, 1}, new Color[]{new Color(0x6FE0D2), new Color(0x1F9AA3), new Color(0x0F6A80)}));
        g.fillRect(0, 0, S, S);
        // Light falling through the water, and sand rolling along the bottom.
        for (int i = 0; i < 5; i++) {
            Path2D p = new Path2D.Float();
            float x = S * (0.02f + i * 0.23f), ww = S * (0.05f + (i % 2) * 0.05f);
            p.moveTo(x, 0); p.lineTo(x + ww, 0); p.lineTo(x + ww * 1.9f - S * 0.2f, S * 0.8f); p.lineTo(x - S * 0.24f, S * 0.8f); p.closePath();
            g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 230, 75), 0, S * 0.75f, new Color(255, 255, 230, 0)));
            g.fill(p);
        }
        for (int j = 0; j < 2; j++) {
            Path2D p = new Path2D.Float();
            p.moveTo(0, S);
            for (int x = 0; x <= S; x += 12) p.lineTo(x, S * (0.665f + j * 0.06f) + Math.sin(x * 0.0075 + j * 2.2) * S * 0.018f);
            p.lineTo(S, S);
            p.closePath();
            g.setPaint(new Color(j == 0 ? 0xE9C58B : 0xF6DDA8));
            g.fill(p);
        }
        int[] bx = {23, 82, 77, 29, 86}, by = {40, 34, 52, 27, 62}, br = {3, 4, 2, 2, 2};
        for (int i = 0; i < 5; i++) {
            float x = bx[i] * 12, y = by[i] * 12, q = br[i] * 9;
            g.setStroke(new BasicStroke(5));
            g.setPaint(new Color(255, 255, 255, 170));
            g.draw(new Ellipse2D.Float(x - q, y - q, 2 * q, 2 * q));
            g.fill(new Ellipse2D.Float(x - q * 0.5f, y - q * 0.55f, q * 0.4f, q * 0.4f));
        }
        String[] n = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int[] s = {108, 162, 216, 324, 432};
        BufferedImage all = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        g = all.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(back, 0, 0, null);
        g.drawImage(top, 0, 0, null);
        // Launchers show the middle 72 of 108 units.
        BufferedImage flat = new BufferedImage(864, 864, BufferedImage.TYPE_INT_ARGB);
        g = flat.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new TexturePaint(all, new Rectangle(-216, -216, S, S)));
        g.fill(new RoundRectangle2D.Float(0, 0, 864, 864, 400, 400));
        for (int i = 0; i < 5; i++) {
            File d = new File(a[0], "mipmap-" + n[i]);
            d.mkdirs();
            ImageIO.write(scaled(top, s[i]), "png", new File(d, "icon_front.png"));
            ImageIO.write(scaled(back, s[i]), "png", new File(d, "icon_back.png"));
            ImageIO.write(scaled(flat, s[i] * 4 / 9), "png", new File(d, "icon.png"));
        }
        ImageIO.write(scaled(flat, 512), "png", new File(a[1]));
    }
}
