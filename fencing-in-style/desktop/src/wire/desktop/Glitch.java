package wire.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;
import wire.game.App;

/**
 * Three checks through the touch screen.
 * Glitch play folder save seconds: draws every frame while a thinking player fences, and looks for what blinks (a frame unlike both neighbours, while those agree) or jumps (a change far above those around it).
 * Glitch monkey seed seconds: random fingers, also several at once, with pauses, returns and new sizes; it only has to survive and end on a known screen.
 * Glitch elbows save seconds: elbows must swing, not snap.
 */
public final class Glitch {
    static final int W = 480, H = 216; static int[] a, b; static int n, blinks, jumps; static final double[] was = new double[8]; static String dir; static BufferedImage prev, cur;
    static void look() throws Exception {
        BufferedImage im = Tour.gl.image(); int[] p = im.getRGB(0, 0, W, H, null, 0, W);
        if (b != null) {
            double ab = diff(a, b), bc = diff(b, p), ac = diff(a, p), mean = 0; for (double q : was) mean += q / was.length;
            if (n > 10 && Math.min(ab, bc) > 0.8 && Math.min(ab, bc) / (ac + 0.4) > 1.7) { blinks++; keep("blink" + n, im); }
            if (n > 10 && bc > 3 && bc / (mean + 0.5) > 4) { jumps++; System.out.printf("  jump %.1f at frame %d, %s%n", bc / (mean + 0.5), n, Tour.app.where()); keep("jump" + n, im); }
            was[n % was.length] = bc;
        }
        a = b == null ? p : b; b = p; prev = cur; cur = im; n++;
    }
    static void keep(String k, BufferedImage im) throws Exception { BufferedImage o = new BufferedImage(W * 3, H, BufferedImage.TYPE_INT_RGB); o.getGraphics().drawImage(prev, 0, 0, null); o.getGraphics().drawImage(cur, W, 0, null); o.getGraphics().drawImage(im, W * 2, 0, null); ImageIO.write(o, "png", new File(dir, k + ".png")); }
    static double diff(int[] x, int[] y) { long s = 0; for (int i = 0; i < x.length; i++) { int p = x[i], q = y[i]; s += Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p & 255) - (q & 255)); } return s / 3.0 / x.length; }

    static void play(String save, double seconds) throws Exception {
        Tour.open(save, W, H); Tour.watch = new Runnable() { public void run() { try { look(); } catch (Exception e) { throw new RuntimeException(e); } } };
        Tour.run(1); Tour.app.go2(); Tour.run(0.5); Tour.drag(0.7, 0.4, 0.3, 0.4, 0.3); Tour.run(1); Tour.app.fightNext(); Hands h = new Hands(Tour.app, W, H, "thinker", 3); double t0 = Tour.clock;
        while (Tour.clock - t0 < seconds) { h.step(); Tour.step(1 / 60.0); }
        System.out.printf("%s: %d frames, blinks %d, jumps %d, ended at %s%n", save, n, blinks, jumps, Tour.app.where());
    }
    /** Elbows seen from their shoulders: how often one moves further than 13 cm in a sixtieth of a second, and during what. */
    static void elbows(String save, double seconds) throws Exception {
        Tour.open(save, W, H); Tour.gl.skip = true; Tour.run(1); Tour.app.fightNext(); Hands h = new Hands(Tour.app, W, H, "thinker", 3); double t0 = Tour.clock; float[][] was = new float[2][]; String[] act = {"guard", "wind", "thrust", "recover", "parry", "open", "hop", "fall", "struck"}; java.util.TreeMap<String, Integer> far = new java.util.TreeMap<String, Integer>(); float most = 0; int frames = 0;
        while (Tour.clock - t0 < seconds) {
            h.step(); Tour.step(1 / 60.0); wire.sim.Duel d = Tour.app.duel(); if (d.phase == wire.sim.Duel.OVER) { Tour.app.fightNext(); was = new float[2][]; Tour.step(1 / 60.0); continue; } frames++; if (Tour.app.where().endsWith("again")) { was = new float[2][]; continue; }
            for (int k = 0; k < 2; k++) { float[] e = Tour.app.figure(k).seen.clone(); if (was[k] != null) for (int i = 0; i < 4; i += i == 0 ? 3 : 9) { float m = (float) Math.hypot(e[i] - was[k][i], e[i + 1] - was[k][i + 1]); most = Math.max(most, m); if (m > 0.13f) { String n = (i == 0 ? "back arm, " : "sword arm, ") + act[d.f[k].act]; Integer c = far.get(n); far.put(n, c == null ? 1 : c + 1); } } was[k] = e; }
        }
        System.out.printf("%s: elbows in %d frames, furthest %.2f m, too far: %s%n", save, frames, most, far);
    }
    static void monkey(long seed, double seconds) {
        Random r = new Random(seed); Tour.open(r.nextBoolean() ? "" : "seen=1;taught=7;offered=63;won=" + r.nextInt(31), W, H); Tour.gl.skip = true; boolean[] on = new boolean[5]; float[] x = new float[5], y = new float[5]; double t0 = Tour.clock; java.util.TreeMap<String, Integer> seen = new java.util.TreeMap<String, Integer>();
        while (Tour.clock - t0 < seconds) {
            int i = r.nextInt(5); if (!on[i]) { if (r.nextInt(4) == 0) { on[i] = true; x[i] = r.nextFloat() * W; y[i] = r.nextFloat() * H; Tour.app.touch(App.DOWN, i, x[i], y[i], Tour.clock); } } else if (r.nextInt(5) == 0) { on[i] = false; Tour.app.touch(r.nextInt(9) == 0 ? App.CANCEL : App.UP, i, x[i], y[i], Tour.clock); } else { x[i] += (r.nextFloat() - 0.5f) * 90; y[i] += (r.nextFloat() - 0.5f) * 60; Tour.app.touch(App.MOVE, i, x[i], y[i], Tour.clock); }
            int q = r.nextInt(3000); if (q == 0) Tour.app.back(); else if (q == 1) { Tour.app.background(); Tour.step(1 / 60.0); Tour.app.foreground(); } else if (q == 2) Tour.app.created(Tour.gl); else if (q == 3) Tour.app.resized(W, H);
            Tour.step(r.nextInt(50) == 0 ? 0.3 : 1 / 60.0); wire.sim.Duel d = Tour.app.duel(); if (d != null) for (wire.sim.Fencer f : d.f) if (Float.isNaN(f.x) || Math.abs(f.x) > 9) throw new RuntimeException("lost a fencer at " + f.x + " in " + Tour.app.where()); String k = Tour.app.where().split(" ")[0]; Integer c = seen.get(k); seen.put(k, c == null ? 1 : c + 1);
        }
        System.out.println("monkey " + seed + ": " + seen + " wins " + Tour.app.wins());
    }
    public static void main(String[] v) throws Exception { if (v[0].equals("monkey")) monkey(Long.parseLong(v[1]), Double.parseDouble(v[2])); else if (v[0].equals("elbows")) elbows(v[1], Double.parseDouble(v[2])); else { dir = v[1]; new File(dir).mkdirs(); play(v[2], Double.parseDouble(v[3])); } }
}
