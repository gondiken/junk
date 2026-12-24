package tide.desktop;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import tide.gfx.*;
import tide.sim.Kind;

/** Prints the app icon with the game's own crab, ink and paper: a front layer, a page behind it, and one flat preview. */
public final class Icon {
    static final int S = 1296; // 108 units of the adaptive icon at 12 pixels each
    static Ui ui;

    /** The crab, both claws raised, pressed in vermilion. */
    static BufferedImage crab(DesktopGl gl, World w, float c) {
        gl.viewport(0, 0, S, S);
        gl.clear(c, c, c);
        w.cam.shift = 0;
        w.cam.look(0, 0.52f, 0, 17.2f, 0.42f, 0, 0.092f, 1);
        Creatures.State s = new Creatures.State();
        s.t = 0.74f;
        w.rig.begin(0, 0, 0, 0, 1, 1, 1);
        Creatures.pose(w.rig, Kind.CRAB, s);
        w.rig.bone(2, 1, 0.42f, 0.38f, 0.2f, -0.62f, 0.02f, 0.42f, 0.0f, 0.05f, 0, 1.12f, 1.12f, 1.12f);
        w.rig.bone(3, 1, -0.42f, 0.38f, 0.2f, -0.62f, -0.02f, -0.42f, 0.0f, 0.05f, 0, 1.12f, 1.12f, 1.12f);
        w.add(Kind.CRAB, 0, World.PENNANT[0], 0, 0, 0);
        w.bodies();
        return gl.image();
    }

    /** Paper, a wash of the sea, and a ring in one turn of the brush. */
    static BufferedImage page(DesktopGl gl, World w) {
        gl.viewport(0, 0, S, S);
        gl.clear(1, 1, 1);
        ui.begin(S, S);
        ui.sheet(-20, -20, 440, 440, 0xF6EDDA, 1, 0);
        ui.stroke(-30, 262, 470, 74, 0x7FB5A5, 1, 0.83f, 1);
        ui.stroke(-60, 306, 520, 120, 0x4F8C7C, 1, 1.4f, 1);
        ui.enso(200, 194, 98, 19, 0x1C171A, 1, 2.2f, 1);
        ui.flush(gl, w.sh);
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
        Ui.Font f = new Ui.Font(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/font.bin")));
        World w = new World(gl, f, java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/paper.bin")));
        ui = new Ui(f);
        w.shore = 0;
        w.time = 1;
        w.point = 3.2f;
        w.height = 230;
        BufferedImage k = crab(gl, w, 0), l = crab(gl, w, 1), front = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB), page = page(gl, w);
        // The same picture on black and on white tells how solid every pixel is.
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int p = k.getRGB(x, y), q = l.getRGB(x, y), al = 255 - ((q >> 8 & 255) - (p >> 8 & 255));
            if (al <= 0) continue;
            int o = al << 24;
            for (int c = 0; c < 24; c += 8) o |= Math.max(0, Math.min(255, Math.round((p >> c & 255) * 255f / al))) << c;
            front.setRGB(x, y, o);
        }
        BufferedImage top = front, back = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = back.createGraphics();
        g.drawImage(page, 0, 0, null);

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
