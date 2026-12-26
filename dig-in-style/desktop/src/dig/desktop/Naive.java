package dig.desktop;

import dig.sim.Level;
import dig.sim.Sim;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;

/**
 * A robot that plays sensibly without thinking ahead: for one plant after the other it digs the shortest way that water can run, round
 * stones, foxes and coal, and up from coal for steam. It tries every order. Naive FILE [first last]. A puzzle should cost it flowers.
 */
public final class Naive {
    private static final int W = Sim.W, H = Sim.H, N = Sim.N;

    static final class Path { ArrayList<String[]> rubs = new ArrayList<String[]>(); float cost; }

    /** Cells a finger should keep away from. */
    private static boolean[] shut(Sim s, Sim.Plant p) {
        boolean[] o = new boolean[N];
        for (int i = 0; i < N; i++) {
            byte m = s.mat[i];
            int r = m == Sim.WALL ? 2 : m == Sim.FOX ? 12 : m == Sim.SLAB || m == Sim.GATE || m == Sim.MOSS || m == Sim.BALL || m == Sim.EMBER || m == Sim.LAVA || m == Sim.GLASS ? 6 : m == Sim.POT ? 5 : 0;
            if (r == 0) continue;
            int x = i % W, y = i / W;
            if (m == Sim.POT && Math.abs(x - p.x) < 12 && Math.abs(y - p.y) < 12) continue;
            for (int j = Math.max(0, y - r); j <= Math.min(H - 1, y + r); j++) for (int k = Math.max(0, x - r); k <= Math.min(W - 1, x + r); k++) if ((j - y) * (j - y) + (k - x) * (k - x) <= r * r) o[j * W + k] = true;
        }
        return o;
    }

    /** The cheapest way from any of the starts to an end, going along `down`; bend: also up again, but never above its start. */
    private static int[] way(Sim s, boolean[] shut, boolean[] from, boolean[] to, int down, boolean bend) {
        float[] d = new float[N];
        // Pale sand would run into the way.
        boolean[] near = new boolean[N];
        for (int i = W * 7; i < N - W * 7; i++) if (s.mat[i] == Sim.LOOSE) for (int j = -6; j <= 6; j += 2) for (int k = -6; k <= 6; k += 2) near[i + j * W + k] = true;
        int[] prev = new int[N], top = new int[N];
        Arrays.fill(d, 1e9f);
        PriorityQueue<long[]> q = new PriorityQueue<long[]>(1000, new Comparator<long[]>() { public int compare(long[] a, long[] b) { return Long.compare(a[0], b[0]); } });
        for (int i = 0; i < N; i++) if (from[i]) { d[i] = 0; prev[i] = -1; top[i] = i / W; q.add(new long[]{0, i}); }
        while (!q.isEmpty()) {
            long[] e = q.poll();
            int i = (int) e[1];
            if (e[0] > (long) (d[i] * 1000) + 1) continue;
            if (to[i]) {
                ArrayList<Integer> l = new ArrayList<Integer>();
                for (int k = i; k >= 0; k = prev[k]) l.add(0, k);
                int[] r = new int[l.size()];
                for (int k = 0; k < r.length; k++) r[k] = l.get(k);
                return r;
            }
            int x = i % W, y = i / W;
            for (int k = 0; k < 8; k++) {
                int dx = k == 0 || k == 3 || k == 6 ? 0 : k == 1 || k == 4 || k == 7 ? 1 : -1, dy = (k < 3 ? 1 : k < 5 || k > 5 && k != 6 && false ? 0 : -1) * down;
                if (k == 3) { dx = 1; dy = 0; } else if (k == 4) { dx = -1; dy = 0; } else if (k == 5) { dx = 0; dy = -down; } else if (k == 6) { dx = 1; dy = -down; } else if (k == 7) { dx = -1; dy = -down; }
                if (dy == -down && !bend) continue;
                int n = (y + dy) * W + x + dx;
                if (n < W || n >= N - W || x + dx < 1 || x + dx > W - 2 || shut[n] && !to[n] && !from[i]) continue;
                if (dy == -down && (y + dy - top[i]) * down < 6) continue;
                byte m = s.mat[n];
                float c = (m == Sim.PACK && !near[n] ? 1 : near[n] ? 4 : m == Sim.LOOSE ? 1.5f : 0.15f) * (dx != 0 && dy != 0 ? 1.42f : 1) + (dy == 0 ? 0.3f : 0);
                if (d[i] + c < d[n] - 1e-4f) { d[n] = d[i] + c; prev[n] = i; top[n] = top[i]; q.add(new long[]{(long) (d[n] * 1000), n}); }
            }
        }
        return null;
    }

    private static String[] rub(int[] p) {
        ArrayList<String> w = new ArrayList<String>();
        w.add("rub");
        for (int k = 0; k < p.length; k += 7) { w.add("" + p[k] % W); w.add("" + p[k] / W); }
        w.add("" + p[p.length - 1] % W); w.add("" + p[p.length - 1] / W);
        return w.toArray(new String[0]);
    }

    private static boolean[] water(Sim s, byte hue) {
        boolean[] o = new boolean[N];
        for (int i = W * 3; i < N - W * 3; i++) if ((s.mat[i] == Sim.WATER || s.mat[i] == Sim.ICE) && s.hue[i] == hue) {
            // From inside the water, unless it is only a puddle.
            boolean deep = true;
            for (int k = 1; k <= 3; k++) deep &= s.mat[i + k * W] == s.mat[i] || s.mat[i - k * W] == s.mat[i];
            o[i] = deep;
        }
        return o;
    }

    static List<String[]> plan(Sim s, Sim.Plant p, boolean bend) {
        byte[] hues = p.hue <= Sim.YELLOW ? new byte[]{p.hue} : p.hue == Sim.MIX ? new byte[]{Sim.RED, Sim.YELLOW} : p.hue == Sim.GREEN ? new byte[]{Sim.BLUE, Sim.YELLOW} : new byte[]{Sim.BLUE, Sim.RED};
        boolean[] shut = shut(s, p), to = new boolean[N];
        for (int i = -4; i <= 4; i++) for (int j = 2; j < 10; j++) to[(p.y - j * p.up) * W + p.x + i] = true;
        List<String[]> out = new ArrayList<String[]>();
        for (byte h : hues) {
            boolean[] w = water(s, h);
            int[] r = way(s, shut, w, to, s.down, bend);
            if (r != null) {
                out.add(rub(r));
                if (s.mat[r[0]] == Sim.ICE) melt(s, r[0], out);
                continue;
            }
            // Over coal, as steam.
            boolean[] hot = new boolean[N];
            boolean any = false;
            for (int i = W * 8; i < N - W * 8; i++) if (s.mat[i] == Sim.EMBER || s.mat[i] == Sim.LAVA) for (int k = 5; k < 8; k++) { int n = i - k * W * s.down; if (s.mat[n] == Sim.PACK || s.mat[n] == Sim.AIR) { hot[n] = true; any = true; } }
            if (!any) return null;
            boolean[] open = shut.clone();
            for (int i = 0; i < N; i++) if (hot[i]) open[i] = false;
            int[] a = way(s, open, w, hot, s.down, bend), b = way(s, open, hot, to, -s.down, false);
            if (a == null || b == null) return null;
            out.add(rub(b)); out.add(rub(a));
        }
        return out;
    }

    /** Rubs over all of a piece of ice. */
    private static void melt(Sim s, int at, List<String[]> out) {
        boolean[] in = new boolean[N];
        ArrayDeque<Integer> q = new ArrayDeque<Integer>();
        q.add(at); in[at] = true;
        while (!q.isEmpty()) { int i = q.poll(); for (int n : new int[]{i - 1, i + 1, i - W, i + W}) if (!in[n] && s.mat[n] == Sim.ICE) { in[n] = true; q.add(n); } }
        for (int y = 5; y < H; y += 9) {
            int a = -1, b = -1;
            for (int x = 0; x < W; x++) if (in[y * W + x]) { if (a < 0) a = x; b = x; }
            if (a >= 0) out.add(new String[]{"rub", "" + Math.min(b, a + 5), "" + y, "" + Math.max(a, b - 5), "" + y});
        }
    }

    static int[] play(Level l, int[] order, boolean bend) {
        Sim s = l.build();
        int steps = 0;
        boolean turned = false;
        int[] tried = new int[order.length];
        for (int round = 0; round < 12 && !s.bloomed(); round++) {
            boolean acted = false;
            for (int k : order) {
                Sim.Plant p = s.plants[k];
                if (p.full() || tried[k] >= 3) continue;
                // A plant that hangs is served when the bottle stands on its head.
                if (p.up != s.down) continue;
                List<String[]> plan = plan(s, p, bend);
                if (plan == null) continue;
                tried[k]++;
                acted = true;
                Hand h = new Hand(s, plan, 0, 1);
                int t = 0;
                while (t < 2600 && !(h.done() && (s.still > 60 || p.full()))) { h.act(); s.step(); t++; steps++; if (s.woken()) return new int[]{0, s.dug}; }
                break;
            }
            if (!acted) {
                if (!l.turns || turned && round > 9) break;
                s.turnOver(); turned = true;
                for (int t = 0; t < 1500 && s.still < 60 || t < 30; t++) { s.step(); if (s.woken()) return new int[]{0, s.dug}; }
            }
        }
        for (int t = 0; t < 300; t++) s.step();
        return new int[]{s.bloomed() && !s.woken() ? l.stars(s.dug) : 0, s.dug};
    }

    static List<int[]> orders(int n) {
        List<int[]> o = new ArrayList<int[]>();
        if (n == 1) { o.add(new int[]{0}); return o; }
        for (int[] a : orders(n - 1)) for (int k = 0; k < n; k++) {
            int[] b = new int[n];
            for (int i = 0, j = 0; i < n; i++) b[i] = i == k ? n - 1 : a[j++];
            o.add(b);
        }
        return o;
    }

    /** The most flowers it gets, and how many of its games it wins. */
    static String score(final Level l, ExecutorService ex) throws Exception {
        List<Future<int[]>> f = new ArrayList<Future<int[]>>();
        for (final int[] o : orders(l.build().plants.length)) for (int b = 0; b < 2; b++) { final boolean bend = b == 1; f.add(ex.submit(new Callable<int[]>() { public int[] call() { return play(l, o, bend); } })); }
        int best = 0, won = 0, least = 99999;
        for (Future<int[]> q : f) { int[] r = q.get(); if (r[0] > 0) { won++; least = Math.min(least, r[1]); } best = Math.max(best, r[0]); }
        return best + "* wins " + won + "/" + f.size() + (won > 0 ? " dug " + least : "");
    }

    public static void main(String[] a) throws Exception {
        List<Level> all = Level.read(new String(Files.readAllBytes(new File(a[0]).toPath()), "UTF-8"));
        ExecutorService ex = Executors.newFixedThreadPool(4);
        int[] n = new int[4];
        for (int i = a.length > 1 ? Integer.parseInt(a[1]) - 1 : 0, e = a.length > 2 ? Integer.parseInt(a[2]) : all.size(); i < e; i++) {
            String s = score(all.get(i), ex);
            n[s.charAt(0) - '0']++;
            System.out.println((i + 1) + ": naive " + s + "  best " + all.get(i).best);
        }
        ex.shutdown();
        System.out.println("no flowers " + n[0] + ", one " + n[1] + ", two " + n[2] + ", three " + n[3]);
    }
}
