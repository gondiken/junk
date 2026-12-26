package wort.desktop;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import wort.game.Journey;
import wort.gfx.Painter;
import wort.gfx.Sheet;

/** Makes the launcher icon with the game's own tiles: your red tile in bloom, pushing into the rival's blue. */
public final class Icon {
    private static final int SIZE = 1080;

    public static void main(String[] a) throws IOException {
        DesktopGl gl = new DesktopGl(SIZE, SIZE * 2);
        FileAssets files = new FileAssets("assets");
        Painter p = new Painter(gl, files);
        Sheet bloom = new Sheet(gl, files, a[1], 4, 2);
        p.size(SIZE, SIZE * 2);
        p.set(Painter.MINE, 0xd8401f, 0x7a120c);
        p.set(Painter.THEIRS, 0x2a6cc0, 0x0a1f58);
        p.gilding = 1;
        p.tiltX = p.tiltY = 0;
        p.mortar(0xe9dcc0);
        p.begin(3);
        p.table(0xd6cbb2, 0, SIZE * 2, 0);
        float s = 580, x = 540, y = SIZE;
        float[][] at = {{-s, 0}, {s, 0}, {-s / 2, -s * .866f}, {s / 2, -s * .866f}, {-s / 2, s * .866f}, {s / 2, s * .866f}};
        for (float[] o : at) p.bed(x + o[0], y + o[1], s);
        p.bed(x, y, s);
        for (int i = 0; i < 6; i++) p.tile(x + at[i][0], y + at[i][1], s, Painter.THEIRS, Painter.THEIRS, 1, 1, 0, 3 + i, false, 0, false);
        p.tile(x, y, s, Painter.MINE, Painter.MINE, 1, 1, 0, 6, false, 0, true);
        for (int cell : new int[]{4, 3, 5}) p.motif(bloom, cell, x, y, s * .92f, .12f, 1, 1, .6f);
        p.end();
        BufferedImage art = gl.image().getSubimage(0, SIZE / 2, SIZE, SIZE);
        ImageIO.write(art, "png", new File(a[0], "icon.png"));
        String[] names = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        float[] scale = {1, 1.5f, 2, 3, 4};
        for (int i = 0; i < 5; i++) {
            File dir = new File("android/res/mipmap-" + names[i]);
            dir.mkdirs();
            ImageIO.write(small(art, 0, SIZE, Math.round(108 * scale[i]), 0), "png", new File(dir, "icon_back.png"));
            // Older launchers show the middle part, with round corners of its own.
            ImageIO.write(small(art, SIZE / 6, SIZE * 2 / 3, Math.round(48 * scale[i]), .22f), "png", new File(dir, "icon.png"));
        }
    }

    private static BufferedImage small(BufferedImage from, int at, int size, int to, float round) {
        BufferedImage im = from.getSubimage(at, at, size, size);
        // Halving step by step keeps fine lines smooth.
        while (im.getWidth() > to * 2) im = scaled(im, im.getWidth() / 2, 0);
        return scaled(im, to, round);
    }

    private static BufferedImage scaled(BufferedImage from, int to, float round) {
        BufferedImage out = new BufferedImage(to, to, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (round > 0) {
            g.fill(new RoundRectangle2D.Float(0, 0, to, to, to * round * 2, to * round * 2));
            g.setComposite(AlphaComposite.SrcIn);
        }
        g.drawImage(from, 0, 0, to, to, null);
        g.dispose();
        return out;
    }
}
