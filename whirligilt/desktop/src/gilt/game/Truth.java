package gilt.game;

import gilt.sim.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Asks of every reason the coach gives for a fall whether it is true: takes the fight back to just before the blow (or the leap) it blames, leaves that
 * out, and sees whether the top would have gone over the rim all the same. Prints how often each reason came up and how often the fall would have come without its cause. Truth [games a bowl].
 */
final class Truth {
    static final class Shot { double[][] v; double age; int by; }
    static double[] keep(Top t) { return new double[]{t.p[0], t.p[1], t.p[2], t.v[0], t.v[1], t.v[2], t.a[0], t.a[1], t.a[2], t.l[0], t.l[1], t.l[2], t.strain, t.tired, t.dazed, t.steer ? 1 : 0, t.tx, t.ty, t.age}; }
    static void put(Top t, double[] v) { t.place(0, 0, 0, 0, 0, 0); for (int i = 0; i < 3; i++) { t.p[i] = v[i]; t.v[i] = v[3 + i]; t.a[i] = v[6 + i]; t.l[i] = v[9 + i]; } t.strain = v[12]; t.tired = v[13]; t.dazed = v[14]; t.steer = v[15] > 0; t.tx = v[16]; t.ty = v[17]; t.age = v[18]; }

    public static void main(String[] a) throws Exception {
        final int games = a.length > 0 ? Integer.parseInt(a[0]) : 10; final int[] n = new int[9], same = new int[9], open = new int[9], uncounted = new int[1]; ExecutorService ex = Executors.newFixedThreadPool(4);
        for (int m = 0; m < 30; m++) for (int g = 0; g < games; g++) { final int mm = m, gg = g; ex.submit(new Runnable() { public void run() { try {
            Random r = new Random(gg * 101 + mm); Match M = Match.ROAD[mm]; Bout b = new Bout(M, Design.ALL[mm], gg * 3 + 1, 0); Robot.Finger f = new Robot.Finger(gg % 2 == 0 ? 8 : gg % 4 == 1 ? 7 : 6, r); b.launch((r.nextDouble() - .5) * .8, 1, .5 + .5 * r.nextDouble()); f.fresh();
            // One state for each tenth of a second over the last seconds.
            ArrayDeque<double[][]> past = new ArrayDeque<double[][]>(); double t = 0; int k = b.world.tops.length;
            while (b.state == Bout.RUN && t < 90) { double[][] s = new double[k][]; for (int i = 0; i < k; i++) s[i] = keep(b.world.tops[i]); past.addLast(s); if (past.size() > 200) past.removeFirst(); f.run(b, 1 / 60.0); b.run(1 / 60.0); t += 1 / 60.0; }
            if (b.state != Bout.OVER) return; int why = Coach.why(b, b.lastWon); Top o = b.world.tops[0]; if (b.lastWon) { o = null; for (int i = 1; i < k; i++) if (o == null || b.world.tops[i].goneAt > o.goneAt) o = b.world.tops[i]; }
            synchronized (n) { n[why]++; if (why == Coach.GOLD && b.world.tops[0].golden == 0) uncounted[0]++; } if (!o.out) return;
            boolean leap = why == Coach.LEAPT || why == Coach.ITSELF && o.goneAt - o.leaptAt < 0.9; double cause = leap ? o.leaptAt : o.struckAt; if (cause < 0) return;
            double[][] from = null; for (double[][] s : past) if (s[o.id][18] < cause - 0.02) from = s; if (from == null) return;
            // The one that fell, alone from there on, keeping the lean it had: does it go over without the blow?
            Top c = b.design[o.id].top(); World w = new World(M.dish, c); put(c, from[o.id]); if (leap) c.dazed = 0; double q = 0; while (q < 1.6 && !c.out) { w.run(1 / 60.0); q += 1 / 60.0; }
            synchronized (n) { open[why]++; if (c.out) same[why]++; }
        } catch (Throwable e) { e.printStackTrace(); } } }); }
        ex.shutdown(); ex.awaitTermination(1, TimeUnit.HOURS); String[] s = {"struck on gold", "pushed", "flew by itself", "you spun longer", "struck on red", "pushed (you)", "you flew", "you ran", "your spin ran out"};
        for (int i = 0; i < 9; i++) System.out.printf("%-18s %5d times, looked into %4d, would have fallen anyway %d%n", s[i], n[i], open[i], same[i]);
        System.out.println("knock-outs on gold that the count of strikes on gold misses: " + uncounted[0]); if (uncounted[0] > 0) System.exit(1);
    }
}
