package sis.lab;

import sis.sim.*;
import java.util.*;
import java.util.concurrent.*;

/** Robots stack rough animals, to find a base and rules where care wins and piles grow tall. */
public final class Rules {
    static double R = 6, HALF = 1.9, MOST = .22, GRIP = .85, ROLL = .03, BASEM = 3, SPRING = 0, DRAG = 1.0, SCALE = 1, LIP = 0;
    static Shape[] kinds;

    static World start() {
        World w = new World();
        w.roll = (float) ROLL;
        float h = (float) HALF, d = .34f, l = (float) LIP;
        Shape s = LIP == 0 ? new Shape(new float[][]{{-h, 0, -h * .5f, -d * .75f, 0, -d, h * .5f, -d * .75f, h, 0, h, .06f, -h, .06f}})
          : new Shape(new float[][]{{-h, 0, -h * .5f, -d * .75f, 0, -d, h * .5f, -d * .75f, h, 0, h, .06f, -h, .06f}, {-h, 0, -h*.45f, .05f, -h*.45f, .06f, -h, l}, {h*.45f, .05f, h, 0, h, l, h*.45f, .06f}});
        Body b = new Body(s, (float) (BASEM / s.area));
        b.grip = (float) GRIP;
        Base g = new Base();
        g.body = b; g.type = Base.ROCK; g.radius = (float) R; g.most = (float) MOST; g.spring = (float) SPRING; g.drag = (float) DRAG;
        float bottom = -d - s.cy;
        g.above = (float) R + bottom;
        g.py = .8f; b.y = g.py - bottom; b.x = 0;
        w.base = g; w.add(b);
        return w;
    }
    static Body make(int k) { Body b = new Body(kinds[k], 1); b.kind = k; b.grip = (float) GRIP; return b; }
    static float top(World w) { float t = 0; for (Body b : w.bodies) t = Math.max(t, b.y + b.shape.reach); return t; }
    static boolean fell(World w) { for (Body b : w.bodies) if (b != w.base.body && (b.touchedGround || b.y < .5)) return true; return false; }
    static boolean settle(World w, float max) {
        int calm = 0;
        for (int i = 0; i < max * 60; i++) { w.step(); if (fell(w)) return true; calm = w.quiet(.08f) ? calm + 1 : 0; if (calm > 15) break; }
        return false;
    }
    static boolean drop(World w, int k, float x, float a, float above) {
        Body b = make(k); float y = w.landing(b.shape, x, top(w) + b.shape.reach + .3f, a);
        b.x = x; b.y = y + above; b.a = a; w.add(b);
        return settle(w, 5);
    }
    /** skill 0 random, 1 sloppy human (looks for support, no foresight), 2 careful (imagines the drop), 3 trickster. */
    static boolean turn(World w, int[] tray, int skill, Random r, double shake) {
        float bx = 0, ba = 0; int bk = 0; double best = -1e9;
        int tries = skill == 0 ? 1 : skill == 1 ? 10 : 45;
        float bt = w.base.body.a;
        for (int t = 0; t < tries; t++) {
            int s = r.nextInt(tray.length), k = tray[s]; float x = (float) ((r.nextDouble() * 2 - 1) * HALF * .8), a = skill == 0 ? 0 : r.nextInt(8) * (float) Math.PI / 4;
            if (skill > 0 && r.nextInt(2) == 0) a = 0;
            double score = 0;
            if (skill > 0) {
                Shape sh = kinds[k]; float y = w.landing(sh, x, top(w) + sh.reach + .3f, a);
                if (y < .8f) continue;
                if (skill == 1) score = -y * .7 - Math.abs(x + bt * 6) * .3 + r.nextDouble() * .5;
                else {
                    World c = w.copy(); Body b = make(k); b.x = x; b.y = y + .05f; b.a = a; c.add(b);
                    if (settle(c, 2.2f)) score = -100;
                    else {
                        double move = Math.abs(b.a - a) + Math.hypot(b.x - x, b.y - y) + b.speed();
                        score = -move * 2 - Math.abs(c.base.body.a) * (skill == 3 ? -4 : 6) - top(c) * .35;
                    }
                }
            }
            if (score > best) { best = score; bx = x; ba = a; bk = s; }
        }
        int k = tray[bk]; tray[bk] = -1;
        return drop(w, k, bx + (float) (r.nextGaussian() * shake), ba + (float) (r.nextGaussian() * shake * .6), .06f + (float) Math.abs(r.nextGaussian() * shake));
    }
    static double SEATS = 3, DIP = 0;
    static int[] game(int s0, int s1, long seed) {
        Random r = new Random(seed); World w = start(); int n = 0; int[] tray = {-1, -1, -1}; List<Integer> order = new ArrayList<>();
        int first = r.nextInt(2), firstFall = -1; int[] lost = new int[2];
        while (n < 60) {
            for (int i = 0; i < 3; i++) if (tray[i] < 0) { if (order.isEmpty()) { for (int j = 0; j < kinds.length; j++) order.add(j); Collections.shuffle(order, r); } tray[i] = order.remove(0); }
            int who = (n + first) % 2;
            if (turn(w, tray, who == 0 ? s0 : s1, r, SH)) {
                if (firstFall < 0) firstFall = n;
                for (int i = 0; i < 90; i++) { w.step(); clear(w, lost, who); }
                settle2(w, lost, who);
                if (lost[who] >= SEATS) return new int[]{1 - who, n, firstFall};
            }
            n++;
        }
        return new int[]{-1, n, firstFall};
    }
    static void clear(World w, int[] lost, int who) {
        for (int i = w.bodies.size() - 1; i > 0; i--) { Body b = w.bodies.get(i); if (b.touchedGround || b.y < .5) { w.remove(b); lost[who]++; } }
    }
    static void settle2(World w, int[] lost, int who) { for (int i = 0; i < 180 && !w.quiet(.08f); i++) { w.step(); clear(w, lost, who); } }
    static int[] game1(int s0, int s1, long seed) {
        Random r = new Random(seed); World w = start(); int n = 0; int[] tray = {-1, -1, -1}; int bag = 0; List<Integer> order = new ArrayList<>();
        int first = r.nextInt(2);
        while (n < 30) {
            for (int i = 0; i < 3; i++) if (tray[i] < 0) { if (order.isEmpty()) { for (int j = 0; j < kinds.length; j++) order.add(j); Collections.shuffle(order, r); } tray[i] = order.remove(0); }
            int who = (n + first) % 2;
            if (turn(w, tray, who == 0 ? s0 : s1, r, SH)) return new int[]{1 - who, n};
            n++;
        }
        return new int[]{-1, n};
    }
    static double SH = .06;
    static void report(String what, int s0, int s1, int games, ExecutorService ex) throws Exception {
        List<Future<int[]>> f = new ArrayList<>();
        for (int i = 0; i < games; i++) { final long s = i; f.add(ex.submit(() -> game(s0, s1, s))); }
        int win = 0; double ff = 0; int[] len = new int[games];
        for (int i = 0; i < games; i++) { int[] g = f.get(i).get(); if (g[0] == 0) win++; len[i] = g[1]; ff += g[2]; }
        Arrays.sort(len);
        System.out.printf("%-30s %d-%d  left wins %3d%%  pile median %d (10%% %d, 90%% %d) first fall %.1f%n", what, s0, s1, win * 100 / games, len[games / 2], len[games / 10], len[games * 9 / 10], ff / games);
    }
    public static void main(String[] a) throws Exception {
        kinds = Rough.all(1);
        ExecutorService ex = Executors.newFixedThreadPool(4);
        World t = start(); long n0 = System.nanoTime();
        for (int i = 0; i < 6; i++) drop(t, new int[]{0, 1, 2, 3, 8, 6}[i], i % 2 == 0 ? -.5f : .5f, 0, .05f);
        n0 = System.nanoTime(); for (int i = 0; i < 600; i++) t.step();
        System.out.printf("step %.1f us, bodies %d touches, tilt %.3f fell %b%n", (System.nanoTime() - n0) / 600e3, t.bodies.size(), t.base.body.a, fell(t));
        int g = Integer.getInteger("g", 32);
        for (String s : a) {
            for (String kv : s.split(",")) { String[] q = kv.split("="); Rules.class.getDeclaredField(q[0]).setDouble(null, Double.parseDouble(q[1])); }
            kinds = Rough.all(SCALE); report(s, 0, 0, g, ex); report(s, 2, 2, g, ex); report(s, 2, 1, g, ex); report(s, 3, 2, g, ex);
        }
        ex.shutdown();
    }
}
