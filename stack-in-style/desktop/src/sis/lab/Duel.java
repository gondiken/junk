package sis.lab;

import sis.sim.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Robots play whole matches with the real animals: Duel games base set... */
public final class Duel {
    static Kind[] kinds; static int woke;
    static String text() throws Exception { return new String(Files.readAllBytes(Paths.get("assets/art/models.txt")), "UTF-8"); }
    static Brain lazy() { return new Brain(Brain.STEADY, 1, .15, 1); }
    static Brain middling() { return new Brain(Brain.STEADY, 8, .08, .3); }
    static Brain good() { return new Brain(Brain.STEADY, 30, .05, .05); }
    static Brain leaner() { return new Brain(Brain.LEANER, 30, .05, .05); }
    static final class Tray {
        final int[] set; final Random r; final int[] slot = {-1, -1, -1}; final List<Integer> bag = new ArrayList<>();
        Tray(int[] set, Random r) { this.set = set; this.r = r; fill(); }
        void fill() { for (int i = 0; i < 3; i++) if (slot[i] < 0) { if (bag.isEmpty()) { for (int k : set) bag.add(k); Collections.shuffle(bag, r); } slot[i] = bag.remove(0); } }
    }
    /** Winner (or -1), drops, drops before the first fall, tallest. */
    static double[] game(int base, int[] set, Brain[] b, long seed, float rock) {
        Random r = new Random(seed); Pile p = new Pile(kinds, base, b.length); Tray t = new Tray(set, r); p.turn = r.nextInt(b.length);
        if (rock > 0) p.world.base.most = rock;
        int first = -1; double tall = 0; long steps = 0;
        while (p.phase != Pile.OVER && p.dropped < 80) {
            Brain.Plan q = b[p.turn].think(p, t.slot, r); int k = t.slot[q.slot]; t.slot[q.slot] = -1; t.fill();
            Shape s = kinds[k].shape; p.drop(k, q.x, p.world.landing(s, q.x, p.top() + s.reach + .3f, q.a) + q.lift, q.a);
            while (p.phase != Pile.READY && p.phase != Pile.OVER) { p.step(); steps++; if (steps > 200000) throw new RuntimeException("stuck"); }
            tall = Math.max(tall, p.top());
            if (first < 0 && p.fallen[0] + p.fallen[1] + p.fallen[2] > 0) first = p.dropped;
        }
        synchronized (Duel.class) { woke += p.woke[0] + p.woke[1]; }
        return new double[]{p.loser < 0 ? -1 : 1 - p.loser, p.dropped, first < 0 ? p.dropped : first, tall, steps / 60. / p.dropped};
    }
    static String run(ExecutorService ex, int games, int base, int[] set, float rock, Brain... b) throws Exception {
        List<Future<double[]>> f = new ArrayList<>();
        for (int i = 0; i < games; i++) { final long s = i; f.add(ex.submit(() -> game(base, set, b, s, rock))); }
        int win = 0, draw = 0; double first = 0, tall = 0, settle = 0; double[] len = new double[games];
        for (int i = 0; i < games; i++) { double[] g = f.get(i).get(); if (g[0] == 0) win++; if (g[0] < 0) draw++; len[i] = g[1]; first += g[2] / games; tall += g[3] / games; settle += g[4] / games; }
        Arrays.sort(len);
        return String.format("left wins %3d%% (%d unfinished) drops %.0f..%.0f..%.0f first fall %.1f tallest %.1f settle %.1fs", win * 100 / games, draw, len[games / 10], len[games / 2], len[games * 9 / 10], first, tall, settle);
    }
    public static void main(String[] a) throws Exception {
        kinds = Kind.all(text()); int games = Integer.parseInt(a[0]);
        ExecutorService ex = Executors.newFixedThreadPool(4);
        int[] plain = {0, 1, 2, 3, 4, 5}, all = new int[Kind.COUNT]; for (int i = 0; i < all.length; i++) all[i] = i;
        if (a.length > 2) for (String s : a[2].split(";")) {
            String[] q = s.split(","); Pile.WAKE = Float.parseFloat(q[0]); Pile.UP = Float.parseFloat(q[1]); Pile.ASIDE = Float.parseFloat(q[2]); woke = 0; Brain z = good(); z.tries = 16; Brain y = good(); y.tries = 16; y.rascal = 4;
            Brain g = good(); g.tries = 16;
            System.out.println(s + " good-good   " + run(ex, games, 0, all, 0, g, z) + " woken a match " + woke / games); woke = 0;
            System.out.println(s + " rascal-good " + run(ex, games, 0, all, 0, y, z) + " woken a match " + woke / games);
        }
        else for (String s : a[1].split(",")) {
            String[] q = s.split(":"); int base = Integer.parseInt(q[0]); float rock = q.length > 2 ? Float.parseFloat(q[2]) : 0; int[] set = q[1].equals("a") ? all : plain;
            long t0 = System.nanoTime();
            System.out.println(s + " good-good   " + run(ex, games, base, set, rock, good(), good()));
            System.out.println(s + " good-mid    " + run(ex, games, base, set, rock, good(), middling()));
            System.out.println(s + " mid-lazy    " + run(ex, games, base, set, rock, middling(), lazy()));
            System.out.println(s + " leaner-good " + run(ex, games, base, set, rock, leaner(), good()));
            System.out.printf("%.0fs%n", (System.nanoTime() - t0) / 1e9);
        }
        ex.shutdown();
    }
}
