package gilt.desktop;

import gilt.game.App;
import gilt.sim.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;

/**
 * Plays the game from a list of steps and puts the stills side by side: Tour out.png width height [save=text] step...
 * go=bowl (from 0, -1 the table)  wait=s  tap=x,y  drag=x0,y0,x1,y1,s  down=x0,y0,x1,y1,s (stays down)  up  play=s (a thinking finger plays)  until=word  shot  film=count,seconds  back   Places are in a screen 400 wide.
 */
public final class Tour {
    static double clock = 100; static App app; static DesktopGl gl; static float s, lastX, lastY;
    /** Called after every frame when set. */
    static Runnable watch;
    static void step() { clock += 1 / 60.0; app.frame(1 / 60f, clock); if (watch != null) watch.run(); }
    // For checks that live beside the game's own classes.
    public static double clock() { return clock; }
    public static void once() { gl.skip = true; step(); }
    public static void open(int w, int h) throws Exception { s = w / 400f; gl = new DesktopGl(w, h); gl.skip = true; }
    public static App start(Desk d, int w, int h) { app = new App(d); app.created(gl); app.resized(w, h); app.insets(30 * s, 12 * s); return app; }
    static void run(float t) { gl.skip = true; for (float k = 0; k < t - 1e-4; k += 1 / 60f) step(); }

    /** A finger that plays through the touch screen, with a person's unsteady aim, strength and timing: keeps near the middle, lets go to rest, and flicks once the edge has been lit for a moment behind the rival. */
    static final Random rnd = new Random(5); static boolean held; static double next, flick, lit;
    static void finger(double skill) {
        Bout b = app.fight(); if (b == null) return;
        if (b.state == Bout.READY) { if (held) { app.touch(App.UP, 0, lastX, lastY, clock); held = false; } next -= 1 / 60.0; if (next <= 0) { next = 0.6; float[] m = app.spot(-1); swipe(m[0], m[1] + 200 * s, m[0] + (float) (rnd.nextGaussian() * 40) * s, m[1], 6); } return; }
        if (b.state != Bout.RUN) { if (held) { app.touch(App.UP, 0, lastX, lastY, clock); held = false; } return; }
        next -= 1 / 60.0; flick -= 1 / 60.0; Top me = b.world.tops[0]; int foe = -1; double best = 9; for (int i = 1; i < b.world.tops.length; i++) if (!b.gone(i)) { double d = Math.hypot(b.world.tops[i].p[0] - me.p[0], b.world.tops[i].p[1] - me.p[1]); if (d < best) { best = d; foe = i; } }
        if (foe < 0) return; float[] f = app.spot(foe), o = app.spot(0), c = app.spot(-1);
        lit = app.lit() ? lit + 1 / 60.0 : 0;
        if (lit > 0.10 && best < 0.15 && flick <= 0) { flick = 1.2 + 0.7 * rnd.nextDouble(); if (held) { app.touch(App.UP, 0, lastX, lastY, clock); held = false; } double dx = f[0] - o[0], dy = f[1] - o[1], e = Math.atan2(dy, dx) + rnd.nextGaussian() * 0.22, l = (100 + 70 * rnd.nextDouble()) * s; swipe(o[0], o[1], (float) (o[0] + Math.cos(e) * l), (float) (o[1] + Math.sin(e) * l), 5); return; }
        double q = Math.hypot(me.p[0], me.p[1]); if (q < 0.055) { if (held) { app.touch(App.UP, 0, lastX, lastY, clock); held = false; } return; }
        float x = c[0], y = c[1];
        if (!held) { app.touch(App.DOWN, 0, x, y, clock); held = true; lastX = x; lastY = y; } else { lastX += (x - lastX) * 0.08f; lastY += (y - lastY) * 0.08f; app.touch(App.MOVE, 0, lastX, lastY, clock); }
    }
    static void swipe(float x0, float y0, float x1, float y1, int n) { app.touch(App.DOWN, 0, x0, y0, clock); for (int k = 1; k <= n; k++) { step(); app.touch(App.MOVE, 0, x0 + (x1 - x0) * k / n, y0 + (y1 - y0) * k / n, clock); } step(); app.touch(App.UP, 0, x1, y1, clock); }

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]); s = w / 400f; gl = new DesktopGl(w, h); Desk d = new Desk(); List<BufferedImage> out = new ArrayList<BufferedImage>(); int i = 3;
        if (a.length > 3 && a[3].startsWith("save=")) { d.saved = a[3].substring(5).replace(';', '\n'); i++; }
        app = new App(d); app.created(gl); app.resized(w, h); app.insets(30 * s, 12 * s);
        for (; i < a.length; i++) {
            String[] p = a[i].split("="); float[] v = new float[0]; if (p.length > 1 && !p[0].equals("until")) { String[] q = p[1].split(","); v = new float[q.length]; for (int k = 0; k < q.length; k++) v[k] = Float.parseFloat(q[k]); }
            if (p[0].equals("wait")) run(v[0]); else if (p[0].equals("go")) app.go((int) v[0]); else if (p[0].equals("back")) { app.back(); run(0.6f); }
            else if (p[0].equals("tap")) { app.touch(App.DOWN, 0, v[0] * s, v[1] * s, clock); run(0.07f); app.touch(App.UP, 0, v[0] * s, v[1] * s, clock); run(0.05f); }
            else if (p[0].equals("drag") || p[0].equals("down")) { app.touch(App.DOWN, 0, v[0] * s, v[1] * s, clock); int n = Math.max(2, (int) (v[4] * 60)); gl.skip = true; for (int k = 1; k <= n; k++) { float t = k / (float) n; step(); app.touch(App.MOVE, 0, (v[0] + (v[2] - v[0]) * t) * s, (v[1] + (v[3] - v[1]) * t) * s, clock); } step(); if (p[0].equals("drag")) { app.touch(App.UP, 0, v[2] * s, v[3] * s, clock); step(); } else { lastX = v[2] * s; lastY = v[3] * s; } }
            else if (p[0].equals("up")) { app.touch(App.UP, 0, lastX, lastY, clock); run(0.05f); }
            else if (p[0].equals("play")) { gl.skip = true; for (int k = 0; k < v[0] * 60; k++) { finger(1); step(); } if (held) { app.touch(App.UP, 0, lastX, lastY, clock); held = false; } }
            else if (p[0].equals("until")) { gl.skip = true; int k = 0; for (; k < 60 * 120 && !app.where().contains(p[1]); k++) { finger(1); step(); } if (held) { app.touch(App.UP, 0, lastX, lastY, clock); held = false; } System.out.printf("until %s: %.1f s, %s%n", p[1], k / 60.0, app.where()); }
            else if (p[0].equals("film")) { for (int k = 0; k < v[0]; k++) { gl.skip = true; for (int q = 0; q < Math.round(v[1] * 60) - 1; q++) { if (v.length > 2) finger(1); step(); } gl.skip = false; if (v.length > 2) finger(1); step(); out.add(gl.image()); } System.out.println(app.where()); }
            else if (p[0].equals("shot")) { gl.skip = false; step(); out.add(gl.image()); System.out.println(out.size() + ": " + app.where()); }
            else if (p[0].equals("save")) System.out.println(d.saved == null ? "nothing saved" : d.saved.length() > 300 ? d.saved.substring(0, 300) : d.saved);
        }
        if (out.isEmpty()) return; int cols = Math.min(out.size(), 6), rows = (out.size() + cols - 1) / cols; BufferedImage im = new BufferedImage(cols * w + (cols - 1) * 8, rows * h + (rows - 1) * 8, BufferedImage.TYPE_INT_RGB); Graphics2D g = im.createGraphics();
        for (int k = 0; k < out.size(); k++) g.drawImage(out.get(k), k % cols * (w + 8), k / cols * (h + 8), null); javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0]));
    }
}
