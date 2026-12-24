package umber.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import umber.audio.Sound;
import umber.game.*;

/** Drives the whole game by touch and keeps stills. Usage: Tour out.png w h words...; see the switch below. Places are in points, 400 across. */
public final class Tour {
    String stored;
    final App app;
    final DesktopGl gl;
    final int w, h;
    final List<BufferedImage> shots = new ArrayList<BufferedImage>();

    static String start() throws Exception {
        String f = System.getProperty("save");
        return f == null ? null : new String(Files.readAllBytes(Paths.get(f)), "UTF-8");
    }

    Tour(int w, int h, String save) throws Exception {
        this.w = w;
        this.h = h;
        stored = save;
        gl = new DesktopGl(w, h);
        app = new App(new Platform() {
            public String load() { return stored; }
            public void save(String s) { stored = s; }
            public void tick(float s) { }
            public void exit() { }
        }, Files.readAllBytes(Paths.get("assets/strokes.bin")), new String(Files.readAllBytes(Paths.get("assets/routes.txt")), "UTF-8"), new Sound());
        app.resized(w, h);
        app.created(gl);
        app.insets(h * 0.03f, h * 0.012f);
    }

    void run(float s) {
        gl.skip = true;
        for (int i = 0; i < s * 60; i++) app.frame(1 / 60f);
        gl.skip = false;
    }

    void still() {
        app.frame(1 / 60f);
        shots.add(gl.image());
    }

    void touch(int what, float x, float y) { app.touch(what, 0, x * w / 400, y * w / 400); }

    void tap(float x, float y) {
        touch(App.DOWN, x, y);
        run(0.06f);
        touch(App.UP, x, y);
        run(0.05f);
    }

    void drag(float ax, float ay, float bx, float by, float secs, boolean up) {
        touch(App.DOWN, ax, ay);
        int n = Math.max(2, (int) (secs * 60));
        for (int i = 1; i <= n; i++) {
            float t = i / (float) n;
            t = t * t * (3 - 2 * t);
            touch(App.MOVE, ax + (bx - ax) * t, ay + (by - ay) * t);
            run(0.016f);
        }
        if (!up) return;
        touch(App.UP, bx, by);
        run(0.02f);
    }

    /** Fingers anywhere, several at once, and the back button: nothing may break. */
    void monkey(long seed, int n) {
        Random r = new Random(seed);
        boolean[] down = new boolean[4];
        float[] x = new float[4], y = new float[4];
        long most = 0, all = 0;
        for (int i = 0; i < n; i++) {
            int id = r.nextInt(r.nextInt(3) == 0 ? 4 : 1);
            if (!down[id] || r.nextInt(6) == 0) {
                x[id] = r.nextFloat() * w;
                y[id] = r.nextFloat() * h;
                app.touch(down[id] ? App.UP : App.DOWN, id, x[id], y[id]);
                down[id] = !down[id];
            } else {
                x[id] += (r.nextFloat() - 0.5f) * w * 0.3f;
                y[id] += (r.nextFloat() - 0.5f) * w * 0.3f;
                app.touch(r.nextInt(30) == 0 ? App.CANCEL : App.MOVE, id, x[id], y[id]);
            }
            if (r.nextInt(400) == 0) app.back();
            if (r.nextInt(500) == 0) app.tilt(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f);
            if (r.nextInt(3000) == 0) app.created(gl);
            gl.skip = i % 50 != 0;
            long t = System.nanoTime();
            app.frame(r.nextInt(100) == 0 ? 0.3f : 1 / 60f);
            t = System.nanoTime() - t;
            if (gl.skip) { most = Math.max(most, t); all += t; }
            umber.sim.Climber c = Hand.climbing(app) ? Hand.climber(app) : null;
            if (c != null && !(Math.abs(c.cx) < 40 && c.cy > -2 && c.cy < 140 && Math.abs(c.turn) < 4)) throw new RuntimeException("lost at " + c.cx + ", " + c.cy + ", " + c.turn + " after " + i);
        }
        System.out.printf("monkey %d: %d frames, %.2f ms each without drawing, %.0f ms the longest%n", seed, n, all / 1e6 / n, most / 1e6);
    }

    /** The processor's part of a frame, and its step alone. */
    void perf() {
        gl.skip = true;
        for (int i = 0; i < 600; i++) app.frame(1 / 60f);
        long t = System.nanoTime();
        for (int i = 0; i < 600; i++) app.frame(1 / 60f);
        double all = (System.nanoTime() - t) / 6e8;
        t = System.nanoTime();
        if (Hand.climbing(app)) for (int i = 0; i < 600; i++) Hand.climber(app).step(1 / 60f, Hand.route(app).holds);
        System.out.printf("%.2f ms a frame, %.2f of it physics%n", all, (System.nanoTime() - t) / 6e8);
    }

    static void sheet(List<BufferedImage> s, int cols, String out) throws Exception {
        int w = s.get(0).getWidth(), h = s.get(0).getHeight();
        cols = Math.min(cols, s.size());
        BufferedImage all = new BufferedImage(w * cols, h * ((s.size() + cols - 1) / cols), BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < s.size(); i++) all.getRaster().setRect(i % cols * w, i / cols * h, s.get(i).getRaster());
        javax.imageio.ImageIO.write(all, "png", new File(out));
    }

    public static void main(String[] a) throws Exception {
        Tour o = new Tour(Integer.parseInt(a[1]), Integer.parseInt(a[2]), start());
        for (int i = 3; i < a.length; i++) {
            String[] p = a[i].split(":");
            float[] f = new float[p.length];
            for (int k = 1; k < p.length; k++) f[k] = Float.parseFloat(p[k]);
            switch (p[0]) {
                case "run": o.run(f[1]); break;
                case "tap": o.tap(f[1], f[2]); break;
                case "drag": o.drag(f[1], f[2], f[3], f[4], 0.4f, true); break;
                case "hold": o.drag(f[1], f[2], f[3], f[4], 0.4f, false); break;
                case "up": o.touch(App.UP, f[1], f[2]); break;
                case "back": o.app.back(); break;
                case "still": o.still(); break;
                case "climb": Hand.begin(o.app, (int) f[1], (int) f[2]); o.run(2); break;
                case "let": for (umber.sim.Climber.Limb l : Hand.climber(o.app).limbs) Hand.climber(o.app).free(l); break;
                case "crust": for (umber.sim.Climber.Limb l : Hand.climber(o.app).limbs) if (l.on() && l.index < 2) l.hold.trait = umber.sim.Hold.CRUST; break;
                case "tired": for (umber.sim.Climber.Limb l : Hand.climber(o.app).limbs) l.tired = l.index < 2 ? f[1] : 0; break;
                case "film": for (int k = 0; k < f[1]; k++) { o.run(f[2]); o.still(); } break;
                case "perf": o.perf(); break;
                case "monkey": o.monkey((long) f[1], (int) f[2]); break;
                case "saved": System.out.println(o.stored); break;
                default: throw new RuntimeException(a[i]);
            }
        }
        if (!o.shots.isEmpty()) sheet(o.shots, 6, a[0]);
    }
}
