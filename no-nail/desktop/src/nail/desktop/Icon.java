package nail.desktop;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import nail.game.*;
import nail.gfx.*;
import nail.sim.*;

/** Draws the app's icon with the game itself: Nail and the filings that hold on. Icon [PREVIEW.png] */
public final class Icon {
    static final int SIDE = 864;
    public static void main(String[] a) throws Exception {
        DesktopGl gl = new DesktopGl(SIDE, SIDE); Box box = new Box(null); Draw d = new Draw(gl); d.size(SIDE, SIDE);
        int[] z = new int[2]; byte[] n = box.picture("things_n.png", z), c = box.picture("things_c.png", z); d.things(n, c, z[0], z[1]);
        // What a launcher may cut away: the outer sixth on each side. So 2.7 units are seen for certain.
        float px = SIDE / 4.0f, cx = 5, cy = 5; View v = new View(d); v.open(new Plate(Plate.PLAIN, 2, 0xF4C63E, 0xF4C63E, 0, 0x1F3F87, 0.0f), 10, SIDE / Field.W, 0, 0); v.move(px, SIDE / 2f - cx * px, SIDE / 2f - cy * px);
        Field f = new Field(10); Pole p = f.captain(Who.NAIL, 0, cx, cy, 44);
        for (int i = 0; i < 60; i++) f.step();
        p.x = cx; p.y = cy; gl.skip = false; v.draw(f, 1, 0); BufferedImage im = gl.image(); if (a.length > 0) ImageIO.write(sized(im, 432), "png", new File(a[0]));
        String[] names = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"}; int[] sides = {48, 72, 96, 144, 192};
        for (int i = 0; i < 5; i++) {
            File dir = new File("android/res/mipmap-" + names[i]); ImageIO.write(sized(im, sides[i] * 9 / 4), "png", new File(dir, "icon_back.png"));
            int s = sides[i]; BufferedImage o = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new java.awt.TexturePaint(sized(im.getSubimage(SIDE / 6, SIDE / 6, SIDE * 2 / 3, SIDE * 2 / 3), s), new java.awt.Rectangle(0, 0, s, s))); g.fill(new RoundRectangle2D.Float(s * 0.03f, s * 0.03f, s * 0.94f, s * 0.94f, s * 0.4f, s * 0.4f));
            g.setColor(new Color(0x1F3F87)); g.setStroke(new java.awt.BasicStroke(s * 0.045f)); g.draw(new RoundRectangle2D.Float(s * 0.05f, s * 0.05f, s * 0.90f, s * 0.90f, s * 0.37f, s * 0.37f)); ImageIO.write(o, "png", new File(dir, "icon.png"));
        }
    }
    static BufferedImage sized(BufferedImage im, int s) { BufferedImage at = im; while (at.getWidth() / 2 >= s) at = once(at, at.getWidth() / 2); return at.getWidth() == s ? at : once(at, s); }
    static BufferedImage once(BufferedImage im, int s) { BufferedImage o = new BufferedImage(s, s, BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(im, 0, 0, s, s, null); return o; }
}
