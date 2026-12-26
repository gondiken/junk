package penny.desktop;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import penny.gfx.*;

/** Draws the launcher icon with the game's own tin engine: ./run.sh Icon folder-with-ground android/res preview.png */
final class Icon {
    public static void main(String[] a) throws Exception {
        System.loadLibrary("glshim");
        int n = 1728;
        DesktopGl.init(n, n);
        final Files files = new Files();
        Stage s = new Stage(new DesktopGl(), files);
        s.size(n, n);
        Toys t = new Toys(files.text("parts.txt"));
        s.board(Stage.solid(Files.read(new File(a[0], "icon_ink.png"))), Files.read(new File(a[0], "icon_press.png")));
        // Straight from above for the ground, so that it fills the square; the engine leans towards the viewer by itself.
        float d = 9, half = 1;
        s.view.perspective(2 * (float) Math.atan(half / d), 1, 1, 40).move(0, 0, -d).rx(1.5708f);
        s.eyeX = 0;
        s.eyeY = d;
        s.eyeZ = .01f;
        s.light(0, 0, 1.6f);
        M4 m = new M4();
        Mesh ground = new Mesh();
        ground.quad(Mesh.v(-1, 0, -1), Mesh.v(1, 0, -1), Mesh.v(1, 0, 1), Mesh.v(-1, 0, 1), new float[] {0, 0, 1, 1});
        s.part(ground, m.id(), null, Stage.BOARD, 0, .5f, false);
        s.spot(t.spot, m.id().move(.05f, .02f, .16f).ry(.62f).scale(.5f, 1, .26f), .03f, .02f, .01f, .6f, 0, .35f, 0);
        float k = 1.12f;
        m.id().move(.035f, .3f, .02f).ry(.38f).rx(-.80f).ry(-.42f).scale(k, k, k).move(.02f, -.18f, 0);
        M4 q = new M4();
        s.part(t.engine(0), m, Toys.TINT[0]);
        s.part(t.emblem(0), q.set(m).move(Toys.roofAt(0), Toys.roof(0), 0).scale(.128f, .128f, .128f), Toys.TINT[0]);
        s.part(t.key(0), q.set(m).move(-.02f, .27f, .22f).rx(1.45f).ry(.75f).scale(.2f, .2f, .2f), null, Stage.PARTS, .9f, 1, true);
        s.world(true);
        BufferedImage all = Files.shot(n, n);
        n /= 2;
        String[] dirs = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int[] size = {48, 72, 96, 144, 192};
        for (int i = 0; i < 5; i++) {
            File dir = new File(a[1], "mipmap-" + dirs[i]);
            dir.mkdirs();
            ImageIO.write(shrink(all, 0, n, size[i] * 108 / 48), "png", new File(dir, "icon_back.png"));
            ImageIO.write(round(shrink(all, n / 6, n * 2 / 3, size[i] * 4), size[i], .22f), "png", new File(dir, "icon.png"));
        }
        BufferedImage o = new BufferedImage(1200, 440, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        g.drawImage(round(shrink(all, n / 6, n * 2 / 3, 1600), 400, .22f), 20, 20, null);
        g.drawImage(round(shrink(all, n / 6, n * 2 / 3, 1600), 400, .5f), 440, 20, null);
        g.drawImage(round(shrink(all, n / 6, n * 2 / 3, 400), 96, .5f), 880, 40, null);
        g.drawImage(round(shrink(all, n / 6, n * 2 / 3, 400), 48, .5f), 1000, 60, null);
        ImageIO.write(o, "png", new File(a[2]));
    }

    private static BufferedImage shrink(BufferedImage b, int from, int size, int to) {
        BufferedImage o = b.getSubimage(from, from, size, size);
        // By halves, so that every pixel counts.
        while (o.getWidth() > to * 2) o = draw(o, o.getWidth() / 2);
        return draw(o, to);
    }

    private static BufferedImage draw(BufferedImage b, int to) {
        BufferedImage o = new BufferedImage(to, to, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(b, 0, 0, to, to, null);
        return o;
    }

    private static BufferedImage round(BufferedImage b, int to, float r) {
        BufferedImage o = new BufferedImage(to, to, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setPaint(new java.awt.TexturePaint(shrink2(b, to), new java.awt.Rectangle(to, to)));
        g.fill(r > .49f ? new Ellipse2D.Float(0, 0, to, to) : new RoundRectangle2D.Float(0, 0, to, to, to * r * 2, to * r * 2));
        return o;
    }

    private static BufferedImage shrink2(BufferedImage b, int to) {
        return shrink(b, 0, b.getWidth(), to);
    }
}
