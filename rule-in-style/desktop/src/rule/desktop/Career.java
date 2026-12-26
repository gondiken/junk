package rule.desktop;

import static rule.sim.Rules.*;
import java.util.ArrayList;
import java.util.Random;
import rule.game.Worlds;
import rule.sim.Mind;
import rule.sim.Rules;
import rule.sim.World;

/** How often different kinds of players win each world of the journey: Career GAMES [from] [to]. */
public final class Career {
    static String[] WHO = {"good", "fair", "weak", "random", "homebody", "warrior"};

    static float[] traits(int k) {
        float[] t = Mind.even();
        if (k == 4) { t[Mind.SPREAD] = 0; t[Mind.EXPLORE] = 0.1f; t[Mind.BOLD] = 0; }
        if (k == 5) { t[Mind.ARMY] = 2; t[Mind.BOLD] = 2.4f; }
        return t;
    }

    /** Takes whatever is offered, without thinking. */
    private static void presents(World w, Random r) {
        World.Player q = w.p[0];
        while (!q.gifts.isEmpty()) { int[] g = w.gifts(0, q.gifts.get(0)[1]); w.take(0, g[r.nextInt(g.length)]); }
        while (!q.ages.isEmpty()) w.choose(0, r.nextInt(3));
        while (!q.offers.isEmpty()) w.answer(0, r.nextBoolean());
        if (q.study < 0) { ArrayList<Integer> l = new ArrayList<Integer>(); for (int k = 0; k < LEARNINGS; k++) if (w.mayLearn(0, k)) l.add(k); if (!l.isEmpty()) w.study(0, l.get(r.nextInt(l.size()))); }
    }

    /** Somebody who presses whatever can be pressed. */
    static void random(World w, Random r) {
        World.Player q = w.p[0];
        presents(w, r);
        for (World.Unit u : new ArrayList<World.Unit>(w.units)) {
            if (u.owner != 0 || w.byId(u.id) == null || r.nextInt(4) == 0) continue;
            int[] l = w.walk(u);
            ArrayList<Integer> to = new ArrayList<Integer>();
            for (int i = 0; i < l.length; i++) if (l[i] != 0) to.add(i);
            if (!to.isEmpty()) w.move(u, to.get(r.nextInt(to.size())));
            if (w.byId(u.id) != null && u.kind == FOUNDER && w.mayFound(0, u.at) && r.nextInt(2) == 0) { w.settle(0, u); continue; }
            for (World.Unit v : new ArrayList<World.Unit>(w.units)) if (w.byId(u.id) != null && w.byId(v.id) != null && v.owner != 0 && w.war(0, v.owner) && w.mayHit(u, v)) w.strike(u, v);
        }
        for (int n = 0; n < 40 && q.threads > 0; n++) {
            ArrayList<int[]> l = new ArrayList<int[]>();
            for (int i = 0; i < w.land.length; i++) if (w.owner(i) == 0 || w.p[0].knows(ROADS) && w.p[0].seen[i]) for (int k = 1; k < UNIT + UNITS; k++) { if (k == RICH + 2) k = Rules.WONDER; if (w.may(0, i, k)) l.add(new int[]{i, k}); }
            if (l.isEmpty()) return;
            // A child tends to finish what it has begun.
            int[] c = l.get(r.nextInt(l.size()));
            for (int[] o : l) if (w.plan[o[0]] == o[1] && r.nextInt(2) == 0) c = o;
            w.weave(0, c[0], c[1]);
            presents(w, r);
        }
    }

    public static void main(String[] a) throws Exception {
        final int games = Integer.parseInt(a[0]), from = a.length > 1 ? Integer.parseInt(a[1]) - 1 : 0, to = a.length > 2 ? Integer.parseInt(a[2]) : Worlds.ALL.length, kinds = a.length > 3 ? Integer.parseInt(a[3]) : WHO.length;
        final double[][][] s = new double[Worlds.ALL.length][WHO.length][8];
        Thread[] ts = new Thread[4];
        final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger();
        for (int c = 0; c < 4; c++) {
            ts[c] = new Thread() { public void run() {
                for (int job = next.getAndIncrement(); job < (to - from) * kinds * games; job = next.getAndIncrement()) {
                    // The longest worlds first, so that no core is left with one at the end.
                    int g = job % games, k = job / games % kinds, n = to - 1 - job / games / kinds;
                    Worlds.Plan q = Worlds.ALL[n];
                    World w = Worlds.make(q, g % 6);
                    Mind[] m = Worlds.minds(q, w);
                    Random r = new Random(g * 77 + n);
                    m[0] = new Mind(0, traits(k), k == 1 ? 0.5f : k == 2 ? 0.1f : 1, g * 13 + n);
                    while (w.winner < 0) {
                        int who = w.now;
                        if (who == 0 && k == 3) random(w, r);
                        else for (int i = 0; i < 400 && w.winner < 0 && m[who].step(w); i++) { }
                        if (w.winner < 0) w.end();
                    }
                    int top = 0;
                    for (int i = 1; i < w.players; i++) top = Math.max(top, w.p[i].stars);
                    double[] v = s[n][k];
                    synchronized (v) { if (w.winner == 0) v[0]++; v[1] += w.turn; v[2] += w.p[0].stars; v[3] += top; if (!w.p[0].alive) v[4]++; }
                }
            } };
            ts[c].start();
        }
        for (Thread t : ts) t.join();
        System.out.printf("%-20s", "");
        for (String n : WHO) System.out.printf("%-18s", n);
        System.out.println("(won %, turns, stars mine-best rival)");
        for (int n = from; n < to; n++) {
            System.out.printf("%2d %-17s", n + 1, Worlds.ALL[n].name);
            for (int k = 0; k < kinds; k++) { double[] v = s[n][k]; System.out.printf("%3.0f%% %2.0f %2.0f-%2.0f     ", 100 * v[0] / games, v[1] / games, v[2] / games, v[3] / games); }
            System.out.println();
        }
    }
}
