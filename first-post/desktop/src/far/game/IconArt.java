package far.game;

import far.desktop.DesktopGl;
import far.gfx.*;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Draws the app icon with the game's own renderer: IconArt res-folder preview.png */
public final class IconArt {
    private static final int SIZE = 864, INK = Art.INK, PAPER = Art.PAPER, RED = Art.RED, NAVY = Art.NAVY;
    private static DesktopGl gl;
    private static Shaders sh;
    private static Ui ui;
    private static Art art;

    public static void main(String[] a) throws Exception {
        gl = new DesktopGl(SIZE, SIZE);
        sh = new Shaders(gl);
        Ui.Font font = new Ui.Font(Files.readAllBytes(Paths.get("assets/font.bin")));
        World w = new World(gl, sh, font);
        w.cam.size(SIZE, SIZE);
        w.ballLook(0, 0xFFFBF0, 0x1E3444, 0);
        w.island(new Island(0));
        w.begin(0.02f);
        w.ballAt(0.17f, 0.2f, 0.42f);
        ui = new Ui(font);
        ui.sheet = w.wardrobe(new Look[0], new Look[0], new int[][]{{0xFFFBF0, 0x1E3444, 0}});
        art = new Art(ui);
        BufferedImage back = draw(-1), dark = draw(0), light = draw(0xFFFFFF), front = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        // What differs between a black and a white ground is how see-through each point is.
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            int d = dark.getRGB(x, y), l = light.getRGB(x, y), alpha = 255 - ((l >> 8 & 255) - (d >> 8 & 255));
            if (alpha <= 2) continue;
            int r = Math.min(255, (d >> 16 & 255) * 255 / alpha), g = Math.min(255, (d >> 8 & 255) * 255 / alpha), b = Math.min(255, (d & 255) * 255 / alpha);
            front.setRGB(x, y, Math.min(255, alpha) << 24 | r << 16 | g << 8 | b);
        }
        String[] name = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int[] px = {108, 162, 216, 324, 432};
        for (int i = 0; i < 5; i++) {
            File f = new File(a[0], "mipmap-" + name[i]);
            f.mkdirs();
            ImageIO.write(small(back, px[i], BufferedImage.TYPE_INT_RGB), "png", new File(f, "icon_back.png"));
            ImageIO.write(small(front, px[i], BufferedImage.TYPE_INT_ARGB), "png", new File(f, "icon_front.png"));
            // For Android 7 and older: the middle, already cut to a circle.
            ImageIO.write(round(back, front, px[i] * 4 / 9), "png", new File(f, "icon.png"));
        }
        BufferedImage p = new BufferedImage(900, 340, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = p.createGraphics();
        g.setColor(new java.awt.Color(0x5C6B73));
        g.fillRect(0, 0, 900, 340);
        g.drawImage(round(back, front, 300), 20, 20, null);
        g.drawImage(round(back, front, 144), 350, 98, null);
        g.drawImage(round(back, front, 72), 520, 134, null);
        g.drawImage(round(back, front, 48), 620, 146, null);
        g.drawImage(small(back, 200, BufferedImage.TYPE_INT_RGB), 690, 70, null);
        g.drawImage(small(front, 200, BufferedImage.TYPE_INT_ARGB), 690, 70, null);
        ImageIO.write(p, "png", new File(a[1]));
    }

    private static BufferedImage small(BufferedImage s, int n, int type) {
        while (s.getWidth() / 2 >= n) s = scale(s, s.getWidth() / 2, type);
        return s.getWidth() == n ? s : scale(s, n, type);
    }

    private static BufferedImage scale(BufferedImage s, int n, int type) {
        BufferedImage o = new BufferedImage(n, n, type);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(s, 0, 0, n, n, null);
        return o;
    }

    private static BufferedImage round(BufferedImage back, BufferedImage front, int n) {
        int full = SIZE * 2 / 3, off = SIZE / 6;
        BufferedImage o = new BufferedImage(full, full, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.fill(new Ellipse2D.Float(0, 0, full, full));
        g.setComposite(java.awt.AlphaComposite.SrcAtop);
        g.drawImage(back, -off, -off, null);
        g.drawImage(front, -off, -off, null);
        return small(o, n, BufferedImage.TYPE_INT_ARGB);
    }

    /** ground -1 draws the back layer; otherwise the front layer over a plain colour. */
    private static BufferedImage draw(int ground) {
        gl.into(-1);
        gl.viewport(SIZE, SIZE);
        gl.clear((ground >> 16 & 255) / 255f, (ground >> 8 & 255) / 255f, (ground & 255) / 255f);
        ui.begin(SIZE, SIZE);
        if (ground < 0) {
            ui.rect(0, 0, 400, 400, 0, RED, 1);
            ui.hatch(0, 0, 400, 400, 5.4f, 0.10f, 0.55f, 0x7A1C22, 0.55f);
            ui.rosette(200, 200, 96, 250, 30, 0, 0.55f, 0xFFD9A8, 0.30f);
        } else {
            // One big stamp, a little askew, with the ball flying out of its picture on an airmail ribbon.
            ui.spin(-0.10f, 200, 200);
            float x = 104, y = 96, w = 192, h = 208;
            ui.teeth(x + 4, y + 7, w, h, 16, 0x4A1018, 0.45f);
            ui.teeth(x, y, w, h, 16, PAPER, 1);
            float ix = x + 17, iy = y + 17, iw = w - 34, ih = h - 34;
            ui.rect(ix, iy, iw, ih, 0, 0x2F7F86, 1);
            ui.hatch(ix, iy, iw, ih * 0.62f, 5.2f, 0.62f, 0.10f, INK, 0.75f);
            ui.rect(ix, iy + ih * 0.62f, iw, ih * 0.38f, 0, 0x8CBF6A, 1);
            ui.hatch(ix, iy + ih * 0.62f, iw, ih * 0.38f, 5.2f, 0.10f, 0.45f, INK, 0.7f);
            // The far post, with its net.
            float gx = ix + 22, gy = iy + 30, base = iy + ih * 0.70f;
            for (int i = 1; i < 9; i++) ui.line(gx + i * 15, gy, gx + i * 15, base - 4, 1.3f, PAPER, 0.75f);
            for (int i = 1; i < 6; i++) ui.line(gx, gy + i * 14, ix + iw, gy + i * 14, 1.3f, PAPER, 0.75f);
            for (int k = 0; k < 2; k++) {
                int c = k == 0 ? INK : PAPER;
                float q = k == 0 ? 11.5f : 7.5f;
                ui.line(gx, gy, gx, base, q, c, 1); ui.line(gx - (k == 0 ? 5.7f : 3.7f), gy, ix + iw, gy, q, c, 1);
            }
            ui.rule(ix - 2, iy - 2, iw + 4, ih + 4, 3, INK, 1);
            ui.spin(0, 0, 0);
            float bx = 214, by = 206, r = 62;
            float[] a = {52, 330, 120, 352, 196, 330, bx, by};
            float px = 0, py = 0;
            for (int pass = 0; pass < 2; pass++) for (int i = 0; i <= 72; i++) {
                float t = i / 72f, q = 1 - t, X = q * q * q * a[0] + 3 * q * q * t * a[2] + 3 * q * t * t * a[4] + t * t * t * a[6], Y = q * q * q * a[1] + 3 * q * q * t * a[3] + 3 * q * t * t * a[5] + t * t * t * a[7];
                if (i > 0) ui.line(px, py, X, Y, (pass == 0 ? 9 : 0) + 14 + 26 * t, pass == 0 ? INK : i / 5 % 4 == 0 ? RED : i / 5 % 4 == 2 ? NAVY : PAPER, 1);
                px = X; py = Y;
            }
            ui.circle(bx + 3, by + 5, r + 5, INK, 1);
            ui.circle(bx, by, r + 4, INK, 1);
            float k = r / 0.86f;
            ui.picture(bx - k, by - k + 5, k * 2, k * 2, 0, 0, 1f / World.WARD, 1f / World.WARD, 1);
        }
        ui.flush(gl, sh);
        return gl.image();
    }
}
