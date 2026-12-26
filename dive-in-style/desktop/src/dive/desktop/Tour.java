package dive.desktop;

import dive.audio.Sound;
import dive.game.*;
import dive.sim.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * Drives the whole game by touch and keeps stills, side by side. Tour out.png w h words...
 * level:n (from 1) opens a dive; dive:k makes k half turns, keeping a still every so often; rival waits for the rival's dive; run:s, still, tap:x:y in
 * hundredths of the screen, screen:n. -Ddone=n starts with n dives won.
 */
public final class Tour {
    final Desk desk;
    final App app;
    final DesktopGl gl;
    final int w, h;
    final List<BufferedImage> shots = new ArrayList<BufferedImage>();

    Tour(int w, int h, String save) {
        this.w = w;
        this.h = h;
        gl = new DesktopGl(w, h);
        desk = new Desk(save);
        app = new App(desk, new Sound());
        app.resized(w, h);
        app.created(gl);
        app.insets(h * 0.03f, h * 0.012f);
    }

    static String done(int n) {
        Save s = new Save();
        for (int i = 0; i < n; i++) {
            s.done[i] = 1;
            s.worn[Gear.PRIZE[i][0]] = Gear.PRIZE[i][1];
        }
        s.worn[Gear.DIVER] = Integer.getInteger("who", 0);
        for (int i = 0; i < Level.PLACES && n > 0; i++) {
            Dive d = new Dive(Level.of(i * 5).spot);
            Pilot p = new Pilot(d);
            p.want = 3 + i / 4;
            p.power = 0.8f;
            Track t = s.best[i];
            while (d.entry < 0) { p.step(1 / 120f); d.step(1 / 120f); t.see(d); }
            t.points = d.points();
        }
        return s.write();
    }

    void run(float s) {
        // The vases are painted once and kept, so nothing may be left out there.
        for (int i = 0; i < s * 60; i++) {
            gl.skip = app.screen != App.SHELF;
            app.frame(1 / 60f);
        }
        gl.skip = false;
    }

    void still() {
        app.frame(1 / 60f);
        shots.add(gl.image());
    }

    void tap(float x, float y) {
        app.touch(App.DOWN, 0, x * w, y * h);
        run(0.05f);
        app.touch(App.UP, 0, x * w, y * h);
        run(0.03f);
    }

    /** Waits for the player's turn, then dives with the test pilot's finger; stills at these moments of the flight. */
    void dive(int halves, float power, float late, int twists, float every, boolean pictures) {
        for (int i = 0; i < 1200 && (app.play.state != Play.READY || app.play.me.state != Dive.READY || app.play.carded() || app.play.t < 0.6f); i++) run(1 / 60f);
        if (pictures) still();
        Dive d = app.play.me, ghost = new Dive(d.spot);
        app.touch(App.DOWN, 0, w * 0.6f, h * 0.5f);
        run(1 / 60f);
        for (int i = 0; i < 200 && d.power < power - 0.02f && !(i > 60 && d.power > 0.9f); i++) run(1 / 60f);
        if (pictures) still();
        app.touch(App.UP, 0, w * 0.6f, h * 0.5f);
        run(1 / 60f);
        ghost.begin(d.start);
        Pilot p = new Pilot(ghost);
        p.want = halves;
        p.late = late;
        p.twists = twists;
        float shot = 0;
        boolean was = false;
        for (int i = 0; i < 400 && d.state == Dive.AIR; i++) {
            // The pilot steers a copy; the finger does what the pilot did.
            boolean before = d.hold;
            ghost.copy(d);
            int tw = p.twists;
            p.step(1 / 60f * 0.62f);
            if (ghost.hold != before) app.touch(ghost.hold ? App.DOWN : App.UP, 0, w * 0.6f, h * 0.5f);
            if (p.twists < tw) {
                app.touch(App.DOWN, 0, w * 0.4f, h * 0.5f);
                app.touch(App.MOVE, 0, w * 0.6f, h * 0.5f);
                app.touch(App.UP, 0, w * 0.6f, h * 0.5f);
            }
            shot += 1 / 60f;
            if (pictures && shot >= every) { still(); shot = 0; } else run(1 / 60f);
        }
        if (d.hold) app.touch(App.UP, 0, w * 0.6f, h * 0.5f);
    }

    void monkey(long seed, int n) {
        Random r = new Random(seed);
        boolean[] down = new boolean[3];
        float[] x = new float[3], y = new float[3];
        long most = 0, all = 0;
        for (int i = 0; i < n; i++) {
            int id = r.nextInt(r.nextInt(4) == 0 ? 3 : 1);
            if (!down[id] || r.nextInt(9) == 0) {
                if (!down[id]) { x[id] = r.nextFloat() * w; y[id] = r.nextFloat() * h; }
                app.touch(down[id] ? App.UP : App.DOWN, id, x[id], y[id]);
                down[id] = !down[id];
            } else {
                x[id] += (r.nextFloat() - 0.5f) * w * 0.2f;
                y[id] += (r.nextFloat() - 0.5f) * w * 0.2f;
                app.touch(r.nextInt(40) == 0 ? App.CANCEL : App.MOVE, id, x[id], y[id]);
            }
            if (r.nextInt(900) == 0) app.back();
            if (r.nextInt(4000) == 0) app.created(gl);
            gl.skip = i % 60 != 0;
            long t = System.nanoTime();
            app.frame(r.nextInt(100) == 0 ? 0.3f : 1 / 60f);
            t = System.nanoTime() - t;
            if (gl.skip && i > 1000) { most = Math.max(most, t); all += t; }
        }
        gl.skip = false;
        System.out.printf("monkey %d: %d frames, %.2f ms each, worst %.1f ms, won %d%n", seed, n, all / 1e6 / n, most / 1e6, app.save.next());
    }

    public static void main(String[] a) throws Exception {
        Tour t = new Tour(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.getInteger("done", 0) > 0 ? done(Integer.getInteger("done")) : null);
        t.run(0.1f);
        for (int i = 3; i < a.length; i++) {
            String[] p = a[i].split(":");
            float[] n = new float[8];
            for (int k = 1; k < p.length; k++) n[k] = Float.parseFloat(p[k]);
            if (p[0].equals("run")) t.run(n[1]);
            else if (p[0].equals("still")) t.still();
            else if (p[0].equals("tap")) t.tap(n[1] / 100, n[2] / 100);
            else if (p[0].equals("down")) { t.app.touch(App.DOWN, 0, n[1] / 100 * t.w, n[2] / 100 * t.h); }
            else if (p[0].equals("foe")) t.app.play.foeScore = t.app.play.score + (int) n[1];
            else if (p[0].equals("up")) { t.app.touch(App.UP, 0, 0, 0); }
            else if (p[0].equals("screen")) { t.app.jump((int) n[1], (int) n[2] - 1); t.app.frame(1 / 60f); t.run(0.1f); }
            else if (p[0].equals("level")) { t.app.jump(App.PLAY, (int) n[1] - 1); t.run(0.1f); }
            else if (p[0].equals("dive")) t.dive((int) n[1], n[2] == 0 ? 0.8f : n[2], n[3], (int) n[4], n[5] == 0 ? 0.25f : n[5], true);
            else if (p[0].equals("quick")) t.dive((int) n[1], n[2] == 0 ? 0.8f : n[2], n[3], (int) n[4], 9, false);
            else if (p[0].equals("rival")) for (int k = 0; k < n[1]; k++) { t.run(n[2]); t.still(); }
            else if (p[0].equals("monkey")) t.monkey((long) n[1], (int) n[2]);
            else throw new IllegalArgumentException(a[i]);
        }
        if (t.shots.isEmpty()) return;
        int cols = Integer.getInteger("cols", Math.min(6, t.shots.size())), rows = (t.shots.size() + cols - 1) / cols;
        BufferedImage o = new BufferedImage(cols * t.w, rows * t.h, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < t.shots.size(); i++) o.createGraphics().drawImage(t.shots.get(i), i % cols * t.w, i / cols * t.h, null);
        javax.imageio.ImageIO.write(o, a[0].endsWith("jpg") ? "jpg" : "png", new File(a[0]));
        System.out.println(t.shots.size() + " stills, " + t.gl.corners / Math.max(1, t.shots.size()) + " corners each");
    }
}
