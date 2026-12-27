package far.desktop;

import far.game.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;

/** Drives the whole game by touch, as a thumb would, and keeps stills. Script words: see run(). Usage: Tour out.png w h words... */
public final class Tour {
    static String stored;
    final App app;
    final DesktopGl gl;
    final int w, h;
    final java.util.List<BufferedImage> shots = new java.util.ArrayList<BufferedImage>();
    double t;

    Tour(int w, int h, String save) throws Exception {
        this.w = w; this.h = h;
        stored = save;
        gl = new DesktopGl(w, h);
        app = new App(new Platform() {
            public String load() { return stored; }
            public void save(String s) { stored = s; }
            public void tick(float s) { }
            public void exit() { }
            public void width(int n) { }
        }, Files.readAllBytes(Paths.get("assets/font.bin")), Files.readAllBytes(Paths.get("assets/moves.txt")));
        app.created(gl);
        app.resized(w, h);
        app.insets(h * 0.035f, h * 0.012f);
    }

    void run(float secs) { gl.skip = true; for (int i = 0; i < secs * 60; i++) { app.frame(1 / 60f, t); t += 1 / 60.0; } gl.skip = false; }
    void still() { app.frame(1 / 60f, t); shots.add(gl.image()); }
    void tap(float x, float y) { float k = w / 400f; app.touch(App.DOWN, 0, x * k, y * k, t); run(0.05f); app.touch(App.UP, 0, x * k, y * k, t); run(0.05f); }

    /** A drawn line in points: from, over, to. */
    void draw(float ax, float ay, float bx, float by, float cx, float cy, boolean lift) {
        float k = w / 400f;
        app.touch(App.DOWN, 0, ax * k, ay * k, t);
        for (int i = 1; i <= 24; i++) { float u = i / 24f, q = 1 - u; app.touch(App.MOVE, 0, (q * q * ax + 2 * q * u * bx + u * u * cx) * k, (q * q * ay + 2 * q * u * by + u * u * cy) * k, t); if (i % 2 == 0) run(0.017f); }
        if (lift) { run(0.1f); app.touch(App.UP, 0, cx * k, cy * k, t); run(0.02f); }
    }

    /** Two fingers either side of a point, moved from one distance apart to another. */
    void pinch(float x, float y, float from, float to) {
        float k = w / 400f;
        app.touch(App.DOWN, 0, (x - from / 2) * k, y * k, t); app.touch(App.DOWN, 1, (x + from / 2) * k, y * k, t);
        for (int i = 1; i <= 20; i++) { float d = from + (to - from) * i / 20; app.touch(App.MOVE, 0, (x - d / 2) * k, y * k, t); app.touch(App.MOVE, 1, (x + d / 2) * k, y * k, t); run(0.017f); }
        app.touch(App.UP, 1, (x + to / 2) * k, y * k, t); app.touch(App.UP, 0, (x - to / 2) * k, y * k, t); run(0.3f);
    }

    /** Taps, drags, second fingers, the back button and leaving the app, all at random. */
    void monkey(long seed, int n) {
        java.util.Random r = new java.util.Random(seed);
        gl.skip = true;
        int worst = 0;
        for (int i = 0; i < n; i++) {
            int act = r.nextInt(20);
            if (act < 9) tap(r.nextFloat() * 400, r.nextFloat() * h / w * 400);
            else if (act < 17) draw(r.nextFloat() * 400, r.nextFloat() * h / w * 400, r.nextFloat() * 400, r.nextFloat() * h / w * 400, r.nextFloat() * 400, r.nextFloat() * h / w * 400, r.nextInt(8) > 0);
            else if (act == 17) { app.back(); }
            else if (act == 18) { app.touch(App.DOWN, 1 + r.nextInt(3), r.nextFloat() * w, r.nextFloat() * h, t); if (r.nextBoolean()) app.touch(App.CANCEL, 1, 0, 0, t); }
            else { app.background(); app.foreground(); if (r.nextInt(6) == 0) app.created(gl); }
            gl.skip = true;
            for (int k = r.nextInt(50); k > 0; k--) { app.frame(r.nextInt(30) == 0 ? 0.1f : 1 / 60f, t); t += 1 / 60.0; }
        }
        gl.skip = false;
        System.out.println("monkey " + seed + ": " + n + " gestures; saved: " + (stored == null ? "nothing" : stored.split("\n").length + " lines"));
    }

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        String save = System.getProperty("save") == null ? null : new String(Files.readAllBytes(Paths.get(System.getProperty("save"))), "UTF-8");
        Tour o = new Tour(w, h, save);
        o.run(1);
        for (int i = 3; i < a.length; i++) {
            String[] p = a[i].split(":");
            float[] f = new float[p.length];
            for (int k = 1; k < p.length; k++) f[k] = Float.parseFloat(p[k]);
            switch (p[0]) {
                case "run": o.run(f[1]); break;
                case "tap": o.tap(f[1], f[2]); break;
                case "hold": o.draw(f[1], f[2], f[3], f[4], f[5], f[6], false); break;
                case "draw": o.draw(f[1], f[2], f[3], f[4], f[5], f[6], true); break;
                case "pinch": o.pinch(f[1], f[2], f[3], f[4]); break;
                case "finish": {
                    // A number keeps a still every so many frames on the way; a second one stops after so many touches.
                    final int every = f.length > 1 ? (int) f[1] : 0;
                    final Tour me = o;
                    o.gl.skip = true;
                    far.game.Checks.finish(o.app, f.length > 2 ? (int) f[2] : 99, new Runnable() { int n; public void run() { if (every > 0 && ++n % every == 0) { me.gl.skip = false; me.still(); me.gl.skip = true; } else me.app.frame(1 / 60f, me.t); me.t += 1 / 60.0; } });
                    o.gl.skip = false; break;
                }
                // kick:x:z or kick:x:height:1 for a shot, then stills at an interval in seconds and how many.
                case "kick": far.game.Checks.kick(o.app, f[1], f[2], f[3] > 0); for (int k = 0; k < f[5]; k++) { o.run(f[4]); o.still(); } break;
                case "level": far.game.Checks.level(o.app, (int) f[1]); break;
                // stamps:how many:which menu
                case "stamps": far.game.Checks.stamps(o.app, (int) f[1], (int) f[2]); break;
                // look:x:z:yaw:pitch:height puts the camera somewhere.
                case "look": far.game.Checks.look(o.app, f); break;
                case "way": o.gl.skip = true; far.game.Checks.hold(o.app); o.gl.skip = false; break;
                // Runs until there is a line to draw.
                case "ready": for (int k = 0; k < 900 && !far.game.Checks.aiming(o.app); k++) o.run(1 / 60f); break;
                case "flick": { float[] b = far.game.Checks.ball(o.app).clone(); float k = w / 400f; o.tap(b[0] / k, b[1] / k); break; }
                case "aim": { float[] b = far.game.Checks.ball(o.app).clone(), e = far.game.Checks.spot(o.app, f[1], f[2]).clone(); float k = w / 400f; o.draw(b[0] / k, b[1] / k, (b[0] + e[0]) / 2 / k, (b[1] + e[1]) / 2 / k, e[0] / k, e[1] / k, f.length > 3 && f[3] > 0); break; }
                // watch:frames between stills:how many stills:seed plays on as somebody might who does not know the way, for looking at whole attacks; seed -1 knows the way.
                case "watch": {
                    java.util.Random r = f[3] < 0 ? null : new java.util.Random((long) f[3]);
                    for (int k = 0; k < f[2]; k++) {
                        o.gl.skip = true;
                        for (int q = 1; q < f[1]; q++) { far.game.Checks.guess(o.app, r); o.app.frame(1 / 60f, o.t); o.t += 1 / 60.0; }
                        o.gl.skip = false;
                        o.still(); o.t += 1 / 60.0;
                    }
                    break;
                }
                case "stray": far.game.Checks.stray(o.app); break;
                case "saved": System.out.println(o.stored); break;
                case "monkey": o.monkey((long) f[1], (int) f[2]); break;
                case "still": o.still(); break;
                default: throw new RuntimeException(a[i]);
            }
        }
        if (o.shots.isEmpty()) return;
        int n = o.shots.size(), cols = Math.min(5, n);
        BufferedImage all = new BufferedImage(w * cols, h * ((n + cols - 1) / cols), BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < n; i++) all.getRaster().setRect(i % cols * w, i / cols * h, o.shots.get(i).getRaster());
        javax.imageio.ImageIO.write(all, "png", new File(a[0]));
    }
}
