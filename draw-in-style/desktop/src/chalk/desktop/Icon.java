package chalk.desktop;

import chalk.game.Art;
import chalk.game.Kid;
import chalk.gfx.Chalk;
import chalk.gfx.Ink;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

/** Draws the launcher icon with the game's own chalk and writes it into android/res. */
public final class Icon {
    private static final int BIG = 1296;
    private static final float X = 1.99f, Y = -.58f;
    private static final String[] NAME = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
    private static final float[] SCALE = {1, 1.5f, 2, 3, 4};

    public static void main(String[] a) throws Exception {
        BufferedImage front = paint(true), back = paint(false);
        for (int i = 0; i < NAME.length; i++) {
            File dir = new File("android/res/mipmap-" + NAME[i]);
            dir.mkdirs();
            write(shrink(back, Math.round(108 * SCALE[i])), new File(dir, "icon_back.png"));
            write(shrink(front, Math.round(108 * SCALE[i])), new File(dir, "icon_front.png"));
            write(legacy(front, Math.round(48 * SCALE[i])), new File(dir, "icon.png"));
        }
    }

    /** The launcher shows the middle two thirds of this picture, in a shape of its own choice. */
    private static BufferedImage paint(boolean girl) throws Exception {
        DesktopGl gl = new DesktopGl(BIG, BIG);
        Chalk c = new Chalk(gl);
        c.ppu = BIG / 3.3f;
        gl.viewport(BIG, BIG);
        c.view(1.65f, 1.65f, 1.65f, 1.65f);
        c.bare();
        Ink o = new Ink(30000);
        Art.glow(o, 1.65f, 1.7f, 1.5f, 0x2c4656, .5f);
        o.colour(0x5c6b74, .30f).press(.5f, .8f);
        for (int k = 0; k < 8; k++) o.line(-.2f, .1f + k * .42f, 3.5f, .4f + k * .42f, .2f, k);
        if (girl) {
            Kid k = new Kid();
            k.size = 1.12f;
            k.mood = Kid.GLAD;
            k.look = .35f;
            k.lookUp = .2f;
            k.hair[0] = 7;
            k.hair[1] = 2.5f;
            k.hair[3] = 2;
            Ink away = new Ink(30000);
            for (int i = 0; i < 90; i++) {
                k.draw(away, X, Y);
                k.move(1 / 60f, 0);
                away.clear();
            }
            k.draw(o, X, Y);
        }
        c.ink(o, 0, 0, 1, 1);
        return gl.image();
    }

    private static BufferedImage legacy(BufferedImage front, int size) {
        int cut = BIG * 72 / 108, from = (BIG - cut) / 2;
        BufferedImage in = shrink(front.getSubimage(from, from, cut, cut), size), out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new TexturePaint(in, new Rectangle(0, 0, size, size)));
        g.fill(new RoundRectangle2D.Float(0, 0, size, size, size * .44f, size * .44f));
        return out;
    }

    private static BufferedImage shrink(BufferedImage in, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        out.createGraphics().drawImage(in.getScaledInstance(size, size, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        return out;
    }

    private static void write(BufferedImage p, File f) throws Exception {
        javax.imageio.ImageIO.write(p, "png", f);
    }
}
