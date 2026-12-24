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
                case "saved": System.out.println(o.stored); break;
                default: throw new RuntimeException(a[i]);
            }
        }
        if (!o.shots.isEmpty()) sheet(o.shots, 6, a[0]);
    }
}
