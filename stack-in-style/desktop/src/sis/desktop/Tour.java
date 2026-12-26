package sis.desktop;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;
import sis.game.*;
import sis.sim.*;

/**
 * Plays the game from a list of steps and puts the stills side by side: Tour out.png width height [save=text] step...
 * go=stop (100+place how high, 200+place two players)  home=won  page=n  den  school  lesson=n  wait=s  tap=x,y  drag=x0,y0,x1,y1,s  down=... (stays down)  up  turns=n (a thinking finger takes n turns)
 * lazy=n (drops anything anywhere)  finish  win (at once)  shot  film=count,seconds  back   Places are in a screen 400 wide, y down.
 */
public final class Tour {
    static double clock = 100; static App app; static DesktopGl gl; static float s, lastX, lastY; static int H;
    static Runnable watch;
    static void step() { clock += 1 / 60.0; app.frame(1 / 60f, clock); if (watch != null) watch.run(); }
    static void run(float t) { gl.skip = true; for (float k = 0; k < t - 1e-4; k += 1 / 60f) step(); }
    static final Random rnd = new Random(5);
    static void tap(float x, float y) { app.touch(App.DOWN, 0, x, y, clock); run(0.07f); app.touch(App.UP, 0, x, y, clock); run(0.05f); }
    static void swipe(float x0, float y0, float x1, float y1, float sec, boolean up) {
        app.touch(App.DOWN, 0, x0, y0, clock); int n = Math.max(2, (int) (sec * 60)); gl.skip = true;
        for (int k = 1; k <= n; k++) { float t = k / (float) n; t = t * t * (3 - 2 * t); step(); app.touch(App.MOVE, 0, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, clock); }
        step(); step(); if (up) { app.touch(App.UP, 0, x1, y1, clock); step(); } lastX = x1; lastY = y1;
    }
    /** One turn through the touch screen; false when the match is over. */
    static boolean turn(Brain b, boolean release) {
        Play p = app.match(); if (p == null) return false;
        int guard = 0; while (!p.mayPlay() && p.result == 0 && guard++ < 60 * 30) run(1 / 60f);
        if (p.result != 0) return false; if (guard > 60 * 29) throw new RuntimeException("no turn came: " + app.where());
        Brain.Plan q = b.think(p.pile, p.offered(), rnd); float[] at = p.slot(q.slot);
        // Turning comes in eighths, so take the nearest.
        int eighth = Math.round(-(q.a - p.turnOf(q.slot)) / (float) (Math.PI / 4)); eighth = ((eighth % 8) + 8) % 8;
        for (int i = 0; i < eighth; i++) tap(at[0], at[1]);
        Kind k = app.art.kinds[p.offered()[q.slot]]; float a = p.turnOf(q.slot), y = p.pile.world.landing(k.shape, q.x, p.pile.top() + k.shape.reach + .3f, a); float[] to = p.aim(q.x, y + q.lift + .02f);
        swipe(at[0], at[1], to[0], to[1], .5f, release); run(.05f); return true;
    }
    static void start(String[] a, String saved) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]); H = h; s = w / 400f; gl = new DesktopGl(w, h); Desk d = new Desk(); d.saved = saved;
        app = new App(d); app.art.wait = true; app.created(gl); app.resized(w, h); app.insets(30 * s, 12 * s);
    }
    public static void main(String[] a) throws Exception {
        int i = 3; String saved = null; if (a.length > 3 && a[3].startsWith("save=")) { saved = a[3].substring(5).replace(';', '\n'); i++; }
        start(a, saved); int w = Integer.parseInt(a[1]), h = H; List<BufferedImage> out = new ArrayList<BufferedImage>(); Brain good = new Brain(Brain.STEADY, 24, .03, 0), lazy = new Brain(Brain.STEADY, 1, .3, 1);
        for (; i < a.length; i++) {
            String[] p = a[i].split("="); float[] v = new float[0]; if (p.length > 1) { String[] q = p[1].split(","); v = new float[q.length]; for (int k = 0; k < q.length; k++) v[k] = Float.parseFloat(q[k]); }
            if (p[0].equals("wait")) run(v[0]); else if (p[0].equals("back")) { app.back(); run(1); }
            else if (p[0].equals("go")) { app.open((int) v[0]); run(1); }
            else if (p[0].equals("page")) { app.openPage((int) v[0]); run(.6f); }
            else if (p[0].equals("den")) { app.openDen(); run(1.5f); }
            else if (p[0].equals("school")) { app.openSchool(); run(1.5f); }
            else if (p[0].equals("lesson")) { app.openLesson((int) v[0]); run(1.5f); }
            else if (p[0].equals("home")) { app.openHome((int) v[0]); run(1); }
            else if (p[0].equals("tap")) tap(v[0] * s, v[1] * s);
            else if (p[0].equals("drag") || p[0].equals("down")) swipe(v[0] * s, v[1] * s, v[2] * s, v[3] * s, v[4], p[0].equals("drag"));
            else if (p[0].equals("up")) { app.touch(App.UP, 0, lastX, lastY, clock); run(0.05f); }
            else if (p[0].equals("turns")) { for (int k = 0; k < v[0]; k++) turn(good, true); }
            else if (p[0].equals("hold")) turn(good, false);
            else if (p[0].equals("win")) app.match().win();
            else if (p[0].equals("lazy")) { for (int k = 0; k < v[0]; k++) turn(lazy, true); }
            else if (p[0].equals("finish")) { while (turn(v.length > 0 ? lazy : good, true)) { } }
            else if (p[0].equals("film")) { for (int k = 0; k < v[0]; k++) { run(Math.max(0, v[1] - 1 / 60f)); gl.skip = false; step(); out.add(gl.image()); } }
            else if (p[0].equals("shot")) { gl.skip = false; step(); out.add(gl.image()); System.out.println(out.size() + ": " + app.where()); }
        }
        if (out.isEmpty()) return; int cols = Math.min(out.size(), Integer.getInteger("cols", 5)), rows = (out.size() + cols - 1) / cols; BufferedImage im = new BufferedImage(cols * w + (cols - 1) * 8, rows * h + (rows - 1) * 8, BufferedImage.TYPE_INT_RGB); Graphics2D g = im.createGraphics();
        for (int k = 0; k < out.size(); k++) g.drawImage(out.get(k), k % cols * (w + 8), k / cols * (h + 8), null); javax.imageio.ImageIO.write(im, a[0].endsWith("jpg") ? "jpg" : "png", new java.io.File(a[0]));
    }
}
