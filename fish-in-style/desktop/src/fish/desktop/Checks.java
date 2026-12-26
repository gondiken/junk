package fish.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;
import fish.game.*;
import fish.sim.*;

/** Checks without a phone: the water stays sane, saves survive, wild fingers break nothing, and no picture jumps from one frame to the next. */
public final class Checks {
    private Checks() { }

    private static int bad;

    private static void check(boolean ok, String what) {
        if (ok) return;
        bad++;
        System.out.println("FAIL " + what);
    }

    static void rules() {
        for (int n = 0; n < Journey.COUNT; n++) for (int type = 0; type < 5; type++) for (float wide : new float[]{6.8f, 10}) {
            Pond p = new Pond(Journey.water(n, 0), wide);
            Rival v = p.tackle.length > 1 ? new Rival(p.tackle[1], p.water.rival, p.W) : null;
            Robot r = new Robot(type, 1);
            String at = "water " + (n + 1) + " " + Robot.NAMES[type] + ": ";
            float[] x = new float[p.fish.length], y = new float[p.fish.length];
            for (int i = 0; i < x.length; i++) { x[i] = p.fish[i].x; y[i] = p.fish[i].y; }
            while (p.over == 0 && p.time < 150) {
                r.play(p, 1 / 60f);
                if (v != null) v.play(p, 1 / 60f);
                p.step(1 / 60f);
                p.events = 0;
                for (int i = 0; i < x.length; i++) {
                    Fish f = p.fish[i];
                    if (f.state == Fish.LANDED || f.state == Fish.EATEN || x[i] < 0 || x[i] > wide) { x[i] = f.x; y[i] = f.y; continue; }
                    if (!(f.x > -2 && f.x < wide + 2 && f.y > -6 && f.y < p.D + 0.5f)) { check(false, at + f.kind.name + " at " + f.x + ", " + f.y); return; }
                    float d = U.len(f.x - x[i], f.y - y[i]);
                    if (d > 0.35f) check(false, at + f.kind.name + " jumps " + d + " in state " + f.state + " at " + p.time);
                    x[i] = f.x;
                    y[i] = f.y;
                }
                for (Tackle t : p.tackle) check(t.lures >= 0 && t.tipX == t.tipX && t.x == t.x, at + "tackle lost its place");
            }
        }
        Save s = new Save();
        s.won[0] = s.won[1] = true;
        s.owned[5] = s.owned[6] = true;
        s.worn[0] = 5;
        s.best[3] = 1.04f;
        s.count[3] = 7;
        s.begun = true;
        Save t = new Save();
        t.read(s.text());
        check(t.text().equals(s.text()), "save does not come back as it went");
        check(t.next() == 2, "the next water is not open");
        Random n = new Random(3);
        for (int i = 0; i < 3000; i++) {
            char[] c = s.text().toCharArray();
            for (int k = 0; k < 4; k++) c[n.nextInt(c.length)] = (char) (32 + n.nextInt(90));
            t = new Save();
            t.read(new String(c));
            for (int k = 0; k < 5; k++) check(t.owned[t.worn[k]] && Gear.ALL[t.worn[k]].type == k, "damaged save wears what is not owned");
        }
        java.util.HashSet<Integer> given = new java.util.HashSet<Integer>();
        for (int p : Journey.PRIZE) if (p >= 0) check(given.add(p), "prize " + p + " is given twice");
        check(given.size() == Gear.ALL.length - Gear.FIRST, "a prize nobody can win");
        boolean[] seen = new boolean[Kind.ALL.length];
        for (int i = 0; i < Journey.COUNT; i++) for (int[] f : Journey.water(i, 0).want) seen[f[0]] = true;
        for (int i = 0; i < seen.length; i++) check(seen[i], Kind.ALL[i].name + " is never asked for");
        System.out.println(bad == 0 ? "waters and saves: all well" : bad + " failed");
    }

    private static String full() {
        Save s = new Save();
        java.util.Arrays.fill(s.won, true);
        java.util.Arrays.fill(s.owned, true);
        java.util.Arrays.fill(s.count, 1);
        java.util.Arrays.fill(s.best, 1);
        s.begun = true;
        return s.text();
    }

    private static App app(DesktopGl gl, int w, int h, final String save) {
        Desk.assets();
        App a = new App(new Platform() {
            String kept = save;
            public String load() { return kept; }
            public void save(String t) { kept = t; }
            public void tick(float s) { }
            public void exit() { }
        });
        a.created(gl);
        a.insets(h * 0.035f, h * 0.015f);
        a.resized(w, h);
        return a;
    }

    /** Random fingers, back keys and interruptions; anything thrown ends the run. */
    static void careless(int seed, float secs) throws Exception {
        int w = 180, h = 400;
        DesktopGl gl = new DesktopGl(w, h);
        App a = app(gl, w, h, seed % 2 == 0 ? null : full());
        Random n = new Random(seed);
        boolean[] down = new boolean[4];
        float[] x = new float[4], y = new float[4];
        int[] pages = new int[6];
        Robot r = null;
        Pond of = null;
        short[] ear = new short[1070];
        for (int f = 0; f < secs * 60; f++) {
            // Every page and many waters get their share. In some waters the fingers rest until a page follows.
            boolean rest = a.at == App.WATER && f / 1200 % 3 == 1;
            if (f % 1200 == 0 && seed % 2 == 1) { if (f / 1200 % 3 == 2) a.open(new int[]{App.MAP, App.ALBUM, App.BOX}[f / 3600 % 3]); else a.start(f / 1200 % 3 == 1 ? 0 : n.nextInt(36)); }
            for (int i = 0; i < 4; i++) {
                if (rest) { if (down[i]) a.touch(App.UP, i, x[i], y[i]); down[i] = false; }
                else if (!down[i] && n.nextFloat() < 0.03f / (1 + 4 * i)) {
                    down[i] = true;
                    a.touch(App.DOWN, i, x[i] = n.nextFloat() * w, y[i] = n.nextFloat() * h);
                } else if (down[i]) {
                    x[i] += (n.nextFloat() - 0.5f) * 20;
                    y[i] += (n.nextFloat() - 0.5f) * 20;
                    float q = n.nextFloat();
                    if (q < 0.7f) a.touch(App.MOVE, i, x[i], y[i]);
                    else if (q < 0.76f) { a.touch(App.UP, i, x[i], y[i]); down[i] = false; }
                    else if (q < 0.763f) { a.touch(App.CANCEL, i, 0, 0); down[i] = false; }
                }
            }
            // A robot helps, so that fish are caught and waters end.
            if (a.at == App.WATER && f % 1200 > 100) {
                if (of != a.pond) { of = a.pond; r = new Robot(Robot.GOOD, f); }
                r.play(a.pond, 1 / 60f);
            }
            float q = n.nextFloat();
            if (q < 0.0003f) a.back();
            else if (q < 0.0012f) { a.background(); a.foreground(); }
            else if (q < 0.0014f) { a.created(gl); a.resized(w, h); }
            a.frame(n.nextFloat() < 0.02f ? 0.2f : 1 / 40f);
            gl.skip = f % 6 != 0;
            a.sound.render(ear, 535);
            pages[a.at]++;
            if (a.pond != null) for (Fish q1 : a.pond.fish) if (!(q1.x == q1.x && q1.y == q1.y)) throw new IllegalStateException("a fish has no place");
        }
        System.out.println("careless " + secs + " s, frames on map, water, print, result, album, box: " + java.util.Arrays.toString(pages));
    }

    /** A robot thumb plays from the first launch to the last water on the glass alone, pressing the signs a person would. */
    static String slow(Pond p) {
        String s = String.format("  slow at %.0f s:", p.time);
        for (int i = 0; i < p.tackle.length; i++) {
            fish.sim.Tackle t = p.tackle[i];
            s += String.format(" [%d state %d lure %d at %.1f %.1f hooks %d%s]", i, t.state, t.lure, t.x, t.y, t.lures,
                t.fish == null ? "" : String.format(" %s v%.2f at %.1f %.1f", t.fish.kind.name, t.fish.vigour, t.fish.x, t.fish.y));
        }
        return s;
    }

    static void journey(int from, int to, int type) throws Exception {
        int w = 360, h = 800;
        DesktopGl gl = new DesktopGl(w, h);
        Save s = new Save();
        for (int i = 0; i < from; i++) {
            s.won[i] = true;
            int g = Journey.PRIZE[i];
            if (g >= 0) { s.owned[g] = true; s.worn[Gear.ALL[g].type] = g; }
            for (int[] f : Journey.water(i, 0).want) s.count[f[0]] = 1;
        }
        s.begun = from > 0;
        App a = app(gl, w, h, s.text());
        gl.skip = true;
        Robot r = null;
        Pond of = null;
        int tries = 0, was = -1, stuck = 0;
        float time = 0;
        if (from > 0) a.start(from);
        for (int f = 0; f < 60 * 60 * 40 && a.save.next() < to && !a.save.won[35]; f++) {
            a.frame(1 / 60f);
            time += 1 / 60f;
            stuck = a.at == was ? stuck + 1 : 0;
            was = a.at;
            if (stuck > 60 * 100 && stuck % 300 == 0 && a.at == App.WATER) System.out.println(slow(a.pond));
            if (stuck > 60 * 500) { check(false, "stuck on page " + a.at + " at water " + (a.number + 1)); break; }
            if (a.at == App.WATER) {
                if (of != a.pond) { of = a.pond; r = new Robot(type, 1 + tries); r.glass = a; tries++; }
                if (a.pond.time > 0.3f + 0.4f * (tries % 5)) r.play(a.pond, 1 / 60f);
            } else if (stuck == 80) {
                float[] c = a.at == App.PRINT ? new float[]{w * 0.5f, h * 0.5f} : a.at == App.RESULT ? a.signOf(a.pond.over == 1 ? 100 : 102) : a.signOf(1100 + a.save.next());
                if (c == null) c = new float[]{w * 0.5f, h * 0.3f};
                a.touch(App.DOWN, 1, c[0], c[1]);
                a.touch(App.UP, 1, c[0], c[1]);
                if (a.at != App.MAP || a.number + 1 == to) stuck = 0;
            }
            if (a.at == App.RESULT && stuck == 2 && a.pond.over == 1) {
                System.out.printf("water %d won after %d tries, %.0f s%n", a.number + 1, tries, time);
                tries = 0;
                time = 0;
            }
        }
        check(a.save.next() >= to || a.save.won[35], "the journey ended at water " + (a.save.next() + 1));
    }

    /** Films at 60 pictures a second and names moments when much of the picture changes at once. */
    static void glitches(String dir, int from, int to) throws Exception {
        final int w = 270, h = 600;
        new File(dir).mkdirs();
        DesktopGl gl = new DesktopGl(w, h);
        App a = app(gl, w, h, full());
        Robot r = null;
        Pond of = null;
        String[] scenes = {"map", "album", "box", "water 1", "water 9", "water 15", "water 18", "water 23", "water 25", "water 28", "water 33", "water 36"};
        for (int k = from; k < to; k++) {
            if (k < 3) a.open(new int[]{App.MAP, App.ALBUM, App.BOX}[k]);
            else a.start(Integer.parseInt(scenes[k].substring(6)) - 1);
            for (int i = 0; i < 40; i++) a.frame(1 / 60f);
            // A jump is one picture that differs from the last far more than its neighbours in time do.
            BufferedImage last = null, older = null;
            float mean = 0, d1 = 0, d2 = 0;
            int pops = 0;
            for (int f = 0; f < (k < 3 ? 400 : 560); f++) {
                if (k < 2 && f % 200 == 60) a.touch(App.DOWN, 1, w * 0.5f, h * 0.8f);
                if (k < 2 && f % 200 > 60 && f % 200 < 80) a.touch(App.MOVE, 1, w * 0.5f, h * (0.8f - 0.02f * (f % 200 - 60)));
                if (k < 2 && f % 200 == 80) a.touch(App.UP, 1, w * 0.5f, h * 0.4f);
                if (k > 2 && a.at == App.WATER) {
                    if (of != a.pond) { of = a.pond; r = new Robot(Robot.GOOD, k); }
                    r.play(a.pond, 1 / 60f);
                }
                int was = a.at;
                a.frame(1 / 60f);
                BufferedImage now = gl.image();
                float d = last == null || was != a.at ? 1 : change(last, now);
                if (older != null && d2 < 1 && d1 > Math.max(d, d2) * 2 + 0.010f) {
                    if (pops++ < 4) {
                        String at = scenes[k].replace(' ', '-') + "-" + f;
                        ImageIO.write(older, "png", new File(dir, at + "-a.png"));
                        ImageIO.write(last, "png", new File(dir, at + "-b.png"));
                        System.out.printf("  %s frame %d: %.3f between %.3f and %.3f%n", scenes[k], f - 1, d1, d2, d);
                    }
                }
                mean += d / 900;
                d2 = d1;
                d1 = d;
                older = last;
                last = now;
            }
            System.out.printf("%s: usual change %.3f, jumps %d%n", scenes[k], mean, pops);
        }
    }

    /** The share of the picture's small tiles whose colour changed clearly. */
    private static float change(BufferedImage a, BufferedImage b) {
        int w = a.getWidth(), h = a.getHeight(), q = 6, n = 0, all = 0;
        for (int y = 0; y + q <= h; y += q) for (int x = 0; x + q <= w; x += q) {
            int d = 0;
            for (int j = 0; j < q; j += 2) for (int i = 0; i < q; i += 2) {
                int p = a.getRGB(x + i, y + j), r = b.getRGB(x + i, y + j);
                d += Math.abs((p >> 16 & 255) - (r >> 16 & 255)) + Math.abs((p >> 8 & 255) - (r >> 8 & 255)) + Math.abs((p & 255) - (r & 255));
            }
            all++;
            if (d > 9 * 45) n++;
        }
        return n / (float) all;
    }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("careless")) careless(Integer.parseInt(a[1]), Float.parseFloat(a[2]));
        else if (a[0].equals("glitches")) glitches(a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]));
        else if (a[0].equals("journey")) journey(Integer.parseInt(a[1]), Integer.parseInt(a[2]), a.length > 3 ? Integer.parseInt(a[3]) : Robot.NOVICE);
        else rules();
        if (bad > 0) System.exit(1);
    }
}
