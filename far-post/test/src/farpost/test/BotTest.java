package farpost.test;

import java.lang.reflect.*;
import java.util.Random;

import farpost.game.App;
import farpost.gfx.Gl;

/** Plays the real game through its touch screen, without pictures: whole duels, cups, puzzles and a monkey on the menus. */
public final class BotTest {
    static Gl blind() {
        return (Gl) Proxy.newProxyInstance(Gl.class.getClassLoader(), new Class<?>[]{Gl.class}, new InvocationHandler() {
            int n = 1;
            public Object invoke(Object o, Method m, Object[] a) {
                Class<?> r = m.getReturnType();
                return r == int.class ? (Object) (n++) : r == int[].class ? new int[]{n++, n++, n++, 0} : null;
            }
        });
    }

    final Desk os = new Desk();
    App app; final int w, h; final float dt; float now; final Random r;
    BotTest(int w, int h, float hz, long seed) { this.w = w; this.h = h; dt = 1 / hz; r = new Random(seed); app = new App(os); app.attach(blind()); app.resize(w, h, 60, 40); run(0.3f); }
    final int[] mine = new int[6], theirs = new int[6];
    void step() { app.frame(dt * (0.9f + 0.2f * r.nextFloat())); now += dt; }
    void run(float s) { for (float t = 0; t < s; t += dt) step(); }
    void tap(float x, float y) { app.down(1, x, y, now); step(); app.up(1, x, y, now); step(); }
    void swipe(float x0, float y0, float x1, float y1, float bow, float secs) {
        app.down(3, x0 * w, y0 * h, now);
        for (float t = dt; t < secs; t += dt) { step(); float q = t / secs; app.move(3, (x0 + (x1 - x0) * q + bow * 4 * q * (1 - q)) * w, (y0 + (y1 - y0) * q) * h, now); }
        now += dt; app.up(3, x1 * w, y1 * h, now); step();
    }

    /** Plays kicks until the match is over. good: how well. Returns seconds taken. */
    float play(float good) {
        float t0 = now; boolean counted = false;
        for (int i = 0; i < 1500; i++) {
            String s = app.where();
            if (s.endsWith(".4") || s.startsWith("menu")) return now - t0;
            if (s.endsWith(".0")) {
                if (app.kicking()) { float[] g = app.goalAt((app.open() != 0 && r.nextFloat() < 0.8f ? app.open() : r.nextBoolean() ? 1 : -1) * (1.5f + good * 1.0f) + (float) r.nextGaussian() * (1 - good), 0.8f + 1.1f * r.nextFloat()); swipe(0.5f + 0.1f * r.nextFloat(), 0.8f, g[0], g[1], (r.nextFloat() - 0.5f) * 0.25f, 0.13f + 0.12f * r.nextFloat()); }
                else {
                    run(0.3f); app.down(2, w * 0.5f, h * 0.7f, now);
                    for (int j = 0; j < 600 && app.shot() == null; j++) step();
                    float[] q = app.shot();
                    if (q != null) { run(0.35f); if (r.nextFloat() < 0.3f + 0.7f * good) for (int j = 1; j <= 6; j++) { app.move(2, w * 0.5f + q[0] * w * j / 6, h * 0.7f + q[1] * w * j / 6, now); step(); } }
                    run(0.5f); app.up(2, w * 0.5f, h * 0.7f, now);
                }
            }
            boolean over = app.last() >= 0;
            if (over && !counted) (app.kicking() ? mine : theirs)[app.last()]++;
            counted = over;
            run(0.25f);
        }
        throw new RuntimeException("never finished: " + app.where());
    }

    static void need(boolean b, String s) { if (!b) throw new RuntimeException(s); }

    public static void main(String[] a) throws Exception {
        if (a.length > 0) { System.out.println(ladder(Float.parseFloat(a[0]), 5)); return; }
        final int[][] shapes = {{1080, 2400}, {1080, 1920}, {1440, 3120}, {1600, 2560}, {1812, 2176}};
        final Throwable[] bad = new Throwable[1];
        Thread[] th = new Thread[7];
        for (int i = 0; i < th.length; i++) {
            final int n = i;
            th[i] = new Thread() { public void run() { try { if (n == 6) newcomer(); else if (n < 5) matches(shapes[n], new float[]{60, 120, 90, 30, 144}[n], n); else monkey(); } catch (Throwable e) { e.printStackTrace(); bad[0] = e; } } };
            th[i].start();
        }
        for (Thread t : th) t.join();
        if (bad[0] != null) System.exit(1);
        System.out.println("bot ok");
    }

    /** How many of the first, middle and last rivals someone of this skill beats. */
    static String ladder(float skill, int seed) {
        BotTest b = new BotTest(1080, 2340, 60, seed); StringBuilder o = new StringBuilder();
        for (int from : new int[]{0, 4, 12, 20, 28}) {
            int won = 0;
            for (int i = 0; i < 16; i++) { b.app.test("duel", from + i % 4); b.play(skill); if (b.app.won()) won++; b.app.back(); b.run(0.1f); }
            o.append("  ").append(from).append("+: ").append(won).append(" of 16");
        }
        return String.format("skill %.2f beats rivals from", skill) + o + "  kicks " + java.util.Arrays.toString(b.mine) + " faced " + java.util.Arrays.toString(b.theirs);
    }

    static void matches(int[] s, float hz, int seed) {
        BotTest b = new BotTest(s[0], s[1], hz, seed);
        int won = 0; float secs = 0; StringBuilder log = new StringBuilder();
        for (int i = 0; i < 32; i += 3) {
            b.app.test("duel", i); need(b.app.where().startsWith("play0"), "duel starts");
            secs += b.play(0.55f + 0.1f * seed); need(b.app.where().equals("play0.4"), b.app.where());
            boolean w = b.app.won(); if (w) won++; log.append(" ").append(b.app.tally());
            need(b.app.checkDuel(), "score adds up"); b.run(0.5f);
            b.app.back(); b.run(0.2f); need(b.app.where().startsWith("menu"), "back to the menu");
        }
        System.out.println("  my kicks goal/saved/wide/wall/frame " + java.util.Arrays.toString(b.mine) + ", theirs " + java.util.Arrays.toString(b.theirs));
        // Cups to the end, with the game closed and opened again between rounds.
        for (int c = 0; c < 3; c++) {
            b.app.test("cup", c);
            for (int k = 0; k < 3 && b.app.test("cupduel", 0); k++) { b.play(0.95f); b.app.back(); b.run(0.1f); String was = b.app.state(); b.app = new App(b.os); b.app.attach(blind()); b.app.resize(s[0], s[1], 60, 40); need(was.equals(b.app.state()), "state kept\n" + was + "\n" + b.app.state()); }
        }
        for (int i = seed; i < 48; i += 9) { b.app.test("piece", i); for (int k = 0; k < 6 && !b.app.where().endsWith(".4"); k++) { b.swipe(0.5f, 0.8f, 0.3f + 0.4f * b.r.nextFloat(), 0.42f, 0, 0.2f); b.run(3f); } b.app.back(); b.app.back(); b.app.test("leave", 0); }
        b.app.test("targets", seed); b.play(0.8f); b.app.back();
        System.out.printf("%dx%d at %.0f Hz, skill %.2f: won %d of 11 duels, %.0f s each:%s%n", s[0], s[1], hz, 0.55f + 0.1f * seed, won, secs / 11, log);
    }

    /** Someone who has never seen the game: it opens on a pitch, a short flick is a real shot, and touching the goal makes a save. */
    static void newcomer() {
        int on = 0, saves = 0;
        for (int i = 0; i < 24; i++) {
            BotTest b = new BotTest(1080, 2340, 60, 300 + i);
            need(b.app.where().equals("play0.0") && b.app.kicking(), "opens on the pitch: " + b.app.where());
            b.run(0.5f); float[] g = b.app.goalAt(0.5f - 0.2f * (i % 6), 1.2f); float q = 0.32f; b.swipe(0.5f, 0.80f, 0.5f + (g[0] - 0.5f) * q, 0.80f + (g[1] - 0.80f) * q, 0, 0.09f);
            for (int j = 0; j < 400 && b.app.last() < 0; j++) b.step();
            int r = b.app.last(); if (r == farpost.sim.Kick.GOAL || r == farpost.sim.Kick.SAVED || r == farpost.sim.Kick.FRAME) on++;
            for (int j = 0; j < 600 && !(b.app.where().equals("play0.0") && !b.app.kicking()); j++) b.step();
            b.run(1.5f); b.tap(0.5f * b.w, 0.8f * b.h);
            for (int j = 0; j < 400 && b.app.ring() == null; j++) b.step();
            b.run(1.0f); float[] m = b.app.ring(); b.app.down(1, m[0] * b.w, m[1] * b.h, b.now); b.run(0.2f); b.app.up(1, m[0] * b.w, m[1] * b.h, b.now);
            for (int j = 0; j < 900 && b.app.last() < 0; j++) b.step();
            if (b.app.last() != farpost.sim.Kick.GOAL) saves++;
        }
        System.out.println("newcomer: short flicks on goal " + on + " of 24, first shots kept out by touching the ring " + saves + " of 24");
        need(on >= 20 && saves >= 14, "a newcomer gets on");
    }

    /** Presses anything, anywhere, for a long time. */
    static void monkey() {
        BotTest b = new BotTest(1080, 2340, 60, 91);
        java.util.TreeMap<String, Integer> seen = new java.util.TreeMap<>();
        for (int i = 0; i < 9000; i++) {
            float q = b.r.nextFloat();
            if (q < 0.6f) b.tap(b.r.nextFloat() * b.w, b.r.nextFloat() * b.h);
            else if (q < 0.8f) b.swipe(b.r.nextFloat(), b.r.nextFloat(), b.r.nextFloat(), b.r.nextFloat(), 0.2f * b.r.nextFloat(), 0.15f);
            else if (q < 0.84f) b.app.back();
            else if (q < 0.86f) { b.app.focus(false); b.app.focus(true); }
            else if (q < 0.87f) { b.app.attach(blind()); }
            else if (q < 0.88f) b.app.cancelTouches();
            else if (q < 0.90f) { b.app.down(7, b.r.nextFloat() * b.w, b.r.nextFloat() * b.h, b.now); b.app.down(8, b.r.nextFloat() * b.w, b.r.nextFloat() * b.h, b.now); b.step(); b.app.up(8, 5, 5, b.now); b.app.up(7, 9, 9, b.now); }
            else b.run(b.r.nextFloat());
            seen.merge(b.app.where(), 1, Integer::sum);
        }
        System.out.println("monkey saw " + seen);
        for (int m = 0; m <= 10; m++) need(seen.containsKey("menu" + m), "never reached menu " + m);
        for (int m = 0; m <= 4; m++) need(seen.containsKey("play" + m + ".1"), "never played mode " + m);
    }
}
