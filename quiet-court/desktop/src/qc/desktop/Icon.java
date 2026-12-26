package qc.desktop;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import javax.imageio.ImageIO;
import qc.gfx.*;

/** Draws the app icon with the game's own lettering, light and ball. Usage: Icon android/res [large.png] */
public final class Icon {
    public static void main(String[] a) throws Exception {
        int n = 1296;
        DesktopGl gl = new DesktopGl(n, n);
        Shaders s = new Shaders(gl);
        Ui.Font font = new Ui.Font(Files.readAllBytes(Paths.get("assets/font.bin")));
        World w = new World(gl, s, font);
        w.setVenue(Venue.ALL[0]);
        w.cam.size(n, n);
        gl.into(null);
        gl.viewport(n, n);
        Ui ui = new Ui(font);
        ui.begin(n, n);
        w.lend(ui);
        // 400 points stand for the 108 of an Android icon; the middle two thirds are always visible
        ui.rect(0, 0, 400, 400, 0, 0x0B2C3E, 1);
        ui.soft(-60, 210, 520, 330, 160, 0x1E8C94, 0.75f, 130);
        ui.soft(150, 60, 220, 200, 100, 0xF0906C, 0.38f, 100);
        qc.game.Logo.write(ui, "T", 108, 282, 108, 0.155f, 4, 1, 0xFFFAF0, 0xFFB565);
        // The ball has just bounced, and a flashing lamp has caught it on the way
        for (int i = 0; i < 9; i++) {
            float u = i / 9f, x = 200 + 68 * u, y = 284 - 88 * (1 - (1 - u) * (1 - u));
            ui.circle(x, y, 15 + 12 * u, 0xEDF56A, 0.12f + 0.42f * u * u);
        }
        ui.soft(222, 150, 92, 92, 46, 0xF2FF90, 0.45f, 30);
        ui.flush(gl, s);
        w.itemBall(0xEAF25A, 0xEAF25A, 0xFFF9EA);
        w.item(ui, World.BALL, null, 268, 196, 76, 0.5f, 1);
        BufferedImage im = gl.image();
        if (a.length > 1) ImageIO.write(cut(im, 1024), "png", new File(a[1]));
        ImageIO.write(size(im, 432), "png", new File(a[0], "drawable-xxxhdpi/icon_back.png"));
        ImageIO.write(cut(im, 192), "png", new File(a[0], "mipmap-xxxhdpi/icon.png"));
    }

    private static BufferedImage size(Image im, int n) {
        BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.drawImage(im.getScaledInstance(n, n, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        return o;
    }

    /** The visible middle with round corners, for older phones and for showing around. */
    private static BufferedImage cut(BufferedImage im, int n) {
        int e = im.getWidth() / 6, m = im.getWidth() - 2 * e;
        BufferedImage small = size(im.getSubimage(e, e, m, m), n), o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new TexturePaint(small, new Rectangle(n, n)));
        g.fill(new RoundRectangle2D.Float(0, 0, n, n, n * 0.44f, n * 0.44f));
        return o;
    }
}
