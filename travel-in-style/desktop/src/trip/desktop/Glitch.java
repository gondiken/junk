package trip.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import trip.audio.Sound;
import trip.game.App;
import trip.game.Auto;

/**
 * Looks at every frame of a whole journey: holes in the picture, and frames that jump away from their neighbours.
 * JOPT="-Dfrom=4 -Dto=9" looks only between those stops. Glitch out PART WAYS WHO [save] [WIDTH HEIGHT]. Pictures of the worst jumps go to out_N.jpg: four frames, side by side.
 */
public final class Glitch {
    static final int KEEP = 4, CELL = 9;
    public static void main(String[] a) throws Exception {
        final int w = a.length > 5 ? Integer.parseInt(a[5]) : 270, h = a.length > 6 ? Integer.parseInt(a[6]) : 585;
        final String out = a[0];
        final DesktopGl gl = new DesktopGl(w, h);
        gl.pink = true;
        Box box = new Box(a.length > 4 && a[4].length() > 1 ? a[4].replace("/", "\n") : null);
        final App app = new App(box, new Sound());
        app.insets(h > w * 2 ? 70 * w / 1080f : 10, 10); app.resized(w, h); app.created(gl);
        gl.open = false;
        final Auto[] auto = new Auto[1];
        final BufferedImage[] last = new BufferedImage[KEEP];
        final float[][] small = new float[KEEP][];
        final float[] diff = new float[KEEP];
        final int[] n = new int[4], lost = new int[1];
        final String[] when = new String[KEEP];
        final int from = Integer.getInteger("from", 0), to = Integer.getInteger("to", 99);
        auto[0] = new Auto(app, new Runnable() { public void run() { try {
            int at = auto[0] == null || auto[0].trip() == null ? 0 : auto[0].trip().place; boolean look = at >= from && at < to;
            gl.skip = !look; gl.open = true; app.frame(1 / 60f); gl.open = false;
            if (app.covered() || !look) return;
            BufferedImage im = gl.image();
            for (int i = 0; i < KEEP - 1; i++) { last[i] = last[i + 1]; small[i] = small[i + 1]; diff[i] = diff[i + 1]; when[i] = when[i + 1]; }
            int[] p = im.getRGB(0, 0, w, h, null, 0, w);
            int pink = 0; for (int c : p) if ((c >> 16 & 255) > 215 && (c & 255) > 215 && (c >> 8 & 255) < 50) pink++;
            float[] s = new float[(w / CELL) * (h / CELL)];
            for (int y = 0; y < h / CELL * CELL; y++) for (int x = 0; x < w / CELL * CELL; x++) { int c = p[y * w + x]; s[y / CELL * (w / CELL) + x / CELL] += ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3f / CELL / CELL; }
            int q = KEEP - 1; last[q] = im; small[q] = s; diff[q] = 0; when[q] = auto[0] == null ? "" : auto[0].at() + " in " + (auto[0].trip() == null ? "" : auto[0].trip().here());
            // How many cells changed a lot.
            if (small[q - 1] != null) for (int i = 0; i < s.length; i++) if (Math.abs(s[i] - small[q - 1][i]) > 22) diff[q] += 1f / s.length;
            n[0]++;
            String gone = auto[0] == null ? null : auto[0].missing(); if (gone != null && lost[0]++ < 12) System.out.println(gone + " is not to be seen at " + when[q]);
            if (pink > w * h / 800) { n[1]++; if (n[1] % 40 == 1 && n[1] < 400) { ImageIO.write(im, "jpg", new File(out + "_hole" + n[1] + ".jpg")); System.out.println("hole " + pink + " at " + when[q] + ", frame " + n[0]); } }
            // A jump: one step far bigger than the ones before and after it.
            float m = diff[q - 1], around = Math.max(diff[q], diff[q - 2]);
            if (small[0] != null && m > 0.035f && m > around * 3 + 0.02f && !(when[q - 2].startsWith("Say") || when[q - 1].startsWith("Say"))) { n[2]++; if (n[3] < 60) { BufferedImage o = new BufferedImage(w * KEEP, h, BufferedImage.TYPE_INT_RGB); for (int i = 0; i < KEEP; i++) o.createGraphics().drawImage(last[i], i * w, 0, null); ImageIO.write(o, "jpg", new File(String.format("%s_%02d.jpg", out, n[3]++))); System.out.println(String.format("jump %.2f (around %.2f) from [%s] to [%s] -> %d", m, around, when[q - 2], when[q - 1], n[3] - 1)); } }
        } catch (Exception e) { throw new RuntimeException(e); } } });
        auto[0].hurry = true; auto[0].ways = Integer.parseInt(a[2]); auto[0].who = a[3];
        auto[0].start(Integer.parseInt(a[1]));
        long t0 = System.nanoTime(); Object b = null; int stuck = 0;
        while (!auto[0].ended()) { Object now = auto[0].beat(); if (now != b) { b = now; stuck = 0; } else if (stuck++ > 900) throw new Exception("stuck at " + auto[0].at()); auto[0].act(); }
        System.out.println(String.format("part %s: %d frames, %d with holes, %d jumps, %d with somebody missing, %.0f s, %d tickets", a[1], n[0], n[1], n[2], lost[0], (System.nanoTime() - t0) / 1e9, app.savedBest()));
    }
}
