package gilt.desktop;

import gilt.game.App;
import gilt.sim.Bout;
import java.awt.image.BufferedImage;

/** Draws every frame of a stretch of play and looks for what blinks or jumps: Glitch folder save. A frame that differs from both neighbours while those agree is a blink; a change far above those around it is a jump. */
public final class Glitch {
    static final int W = 270, H = 585; static int[] a, b, c; static int n, blinks, jumps; static double[] was = new double[8]; static String dir; static double worstBlink, worstJump; static BufferedImage prev, cur;
    static void frame() { Tour.step(); }
    static void look() throws Exception {
        BufferedImage im = Tour.gl.image(); int[] p = im.getRGB(0, 0, W, H, null, 0, W);
        if (b != null) {
            double ab = diff(a, b), bc = diff(b, p), ac = diff(a, p); double mean = 0; for (double q : was) mean += q / was.length;
            double blink = Math.min(ab, bc) / (ac + 0.4), jump = bc / (mean + 0.5);
            if (n > 10 && Math.min(ab, bc) > 0.8 && blink > 1.7) { blinks++; if (blink > worstBlink) { worstBlink = blink; keep("blink", im); } }
            if (n > 10 && bc > 3 && jump > 5) { jumps++; System.out.printf("  jump %.1f at frame %d, %s%n", jump, n, Tour.app.where()); worstJump = Math.max(worstJump, jump); keep("jump" + n, im); }
            was[n % was.length] = bc;
        }
        a = b == null ? p : b; b = p; prev = cur; cur = im; n++;
    }
    static void keep(String k, BufferedImage im) throws Exception { BufferedImage o = new BufferedImage(W * 2 + 4, H, BufferedImage.TYPE_INT_RGB); o.getGraphics().drawImage(cur, 0, 0, null); o.getGraphics().drawImage(im, W + 4, 0, null); javax.imageio.ImageIO.write(o, "png", new java.io.File(dir, k + ".png")); }
    static double diff(int[] x, int[] y) { long s = 0; for (int i = 0; i < x.length; i++) { int p = x[i], q = y[i]; s += Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p & 255) - (q & 255)); } return s / 3.0 / x.length; }
    static void run(double sec) throws Exception { for (int i = 0; i < sec * 60; i++) frame(); }
    public static void main(String[] v) throws Exception {
        dir = v[0]; new java.io.File(dir).mkdirs(); Desk d = new Desk(); d.saved = v[1].replace(';', '\n'); Tour.s = W / 400f; Tour.gl = new DesktopGl(W, H); App app = new App(d); Tour.app = app; app.created(Tour.gl); app.resized(W, H); app.insets(20, 8); Tour.watch = new Runnable() { public void run() { try { look(); } catch (Exception e) { throw new RuntimeException(e); } } };
        run(1); drag(135, 200, 140, 330, 20); run(1); drag(135, 300, 130, 180, 12); run(1); drag(140, 535, 60, 535, 10); run(.6);
        Tour.app.touch(App.DOWN, 0, 135, 535, Tour.clock); run(.05); Tour.app.touch(App.UP, 0, 135, 535, Tour.clock); run(1.5);
        long end = System.currentTimeMillis() + 16000; int over = 0; while (over < 200 && System.currentTimeMillis() < end) { Tour.finger(1); frame(); String w = app.where(); if (w.startsWith("table")) over++; }
        System.out.printf("%s: %d frames, blinks %d (worst %.1f), jumps %d (worst %.1f), ended at %s%n", v[1], n, blinks, worstBlink, jumps, worstJump, app.where());
    }
    static void drag(float x0, float y0, float x1, float y1, int k) throws Exception { Tour.app.touch(App.DOWN, 0, x0, y0, Tour.clock); for (int i = 1; i <= k; i++) { frame(); Tour.app.touch(App.MOVE, 0, x0 + (x1 - x0) * i / k, y0 + (y1 - y0) * i / k, Tour.clock); } frame(); Tour.app.touch(App.UP, 0, x1, y1, Tour.clock); }
}
