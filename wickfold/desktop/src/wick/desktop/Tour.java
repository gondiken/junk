package wick.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import wick.audio.Sound;
import wick.game.*;
import wick.sim.*;

/** Drives the whole game by touch and keeps stills. Usage: Tour out.png w h words...; see the switch below. Places are in points, 400 across. */
public final class Tour {
    final Desk desk;
    final App app;
    final DesktopGl gl;
    final int w, h;
    final List<BufferedImage> shots = new ArrayList<BufferedImage>();

    Tour(int w, int h, String save) throws Exception {
        this.w = w;
        this.h = h;
        gl = new DesktopGl(w, h);
        desk = new Desk(save);
        app = new App(desk, new Sound());
        app.resized(w, h);
        app.created(gl);
        app.insets(h * 0.03f, h * 0.012f);
    }

    /** A save with the first n valleys done, wearing the newest things. */
    static String done(int n) {
        Save s = new Save();
        for (int i = 0; i < n; i++) {
            s.done[i] = i % 3 == 1 ? 1 : 2;
            s.worn[Gear.PRIZE[i][0]] = Gear.PRIZE[i][1];
        }
        return s.write();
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

    /** Pictures of the dog, an animal, or a wolf (100 and up), from near, while the shepherd works; from 200 up the wolf, and nobody works. */
    void close(int n, float dt, int size, int who) {
        World v = app.play.world;
        Herder me = new Herder(v, v.dogs.get(0), app.play.land.duel ? 0 : -1, 0.8f);
        boolean alone = who >= 200;
        if (alone) who -= 100;
        for (int k = 0; k < n; k++) {
            gl.skip = true;
            for (int i = 0; i < Math.round(dt * 60) - 1; i++) {
                if (v.over == 0 && !alone) me.step();
                app.frame(1 / 60f);
            }
            gl.skip = false;
            app.frame(1 / 60f);
            float x = who < 0 ? v.dogs.get(0).x : who > 99 ? v.wolves.get(who - 100).x : v.flock.get(who).x, y = who < 0 ? v.dogs.get(0).y : who > 99 ? v.wolves.get(who - 100).y : v.flock.get(who).y;
            int px = Math.max(0, Math.min(w - size, (int) app.play.view.toX(x) - size / 2)), py = Math.max(0, Math.min(h - size, (int) app.play.view.toY(y) - size * 5 / 8));
            BufferedImage c = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
            c.createGraphics().drawImage(gl.image().getSubimage(px, py, size, size), 0, 0, null);
            shots.add(c);
        }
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
            if (r.nextInt(3000) == 0) app.created(gl);
            gl.skip = i % 50 != 0;
            long t = System.nanoTime();
            app.frame(r.nextInt(100) == 0 ? 0.3f : 1 / 60f);
            t = System.nanoTime() - t;
            if (gl.skip) { most = Math.max(most, t); all += t; }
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
        System.out.printf("%.2f ms a frame, %d draws%n", all, gl.calls);
    }

    /** Lets the good shepherd play with the finger's own dog. */
    void herd(float secs) {
        World v = app.play.world;
        Herder me = new Herder(v, v.dogs.get(0), app.play.land.duel ? 0 : -1, 0.8f);
        gl.skip = true;
        for (int i = 0; i < secs * 60; i++) {
            if (v.over == 0) me.step();
            app.frame(1 / 60f);
        }
        gl.skip = false;
    }

    static void sheet(List<BufferedImage> s, int cols, String out) throws Exception {
        int w = s.get(0).getWidth(), h = s.get(0).getHeight();
        cols = Math.min(cols, s.size());
        BufferedImage all = new BufferedImage(w * cols, h * ((s.size() + cols - 1) / cols), BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < s.size(); i++) all.getRaster().setRect(i % cols * w, i / cols * h, s.get(i).getRaster());
        javax.imageio.ImageIO.write(all, "png", new File(out));
    }

    public static void main(String[] a) throws Exception {
        Tour o = new Tour(Integer.parseInt(a[1]), Integer.parseInt(a[2]), System.getProperty("save") == null ? done(Integer.getInteger("done", 0)) : new String(Files.readAllBytes(Paths.get(System.getProperty("save"))), "UTF-8"));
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
                case "land": o.app.begin((int) f[1] - 1); break;
                case "close": o.close((int) f[1], f[2], (int) f[3], p.length > 4 ? (int) f[4] : -1); break;
                case "herd": o.herd(f[1]); break;
                case "film": for (int k = 0; k < f[1]; k++) { o.run(f[2]); o.still(); } break;
                case "bows": o.app.company(); break;
                case "perf": o.perf(); break;
                case "monkey": o.monkey((long) f[1], (int) f[2]); break;
                case "saved": System.out.println(o.desk.stored); break;
                default: throw new RuntimeException(a[i]);
            }
        }
        if (!o.shots.isEmpty()) sheet(o.shots, Integer.getInteger("cols", 5), a[0]);
    }
}
