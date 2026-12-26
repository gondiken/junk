package rule.desktop;

import java.util.ArrayList;
import java.util.Random;
import rule.game.Worlds;
import rule.sim.Mind;
import rule.sim.World;

/** How often different kinds of players win each world of the journey: Career GAMES [from] [to]. */
public final class Career {
    static final String[] WHO = {"good", "fair", "weak", "random", "homebody", "warrior"};

    static float[] traits(int k) {
        float[] t = Mind.even();
        if (k == 4) { t[Mind.SPREAD] = 0; t[Mind.EXPLORE] = 0.1f; t[Mind.BOLD] = 0; }
        if (k == 5) { t[Mind.ARMY] = 2; t[Mind.BOLD] = 2.4f; }
        return t;
    }

    /** Somebody who presses whatever can be pressed. */
    static void random(World w, Random r) {
        World.Player q = w.p[0];
        while (!q.gifts.isEmpty()) w.take(0, r.nextInt(2));
        for (World.Unit u : new ArrayList<World.Unit>(w.units)) {
            if (u.owner != 0 || w.byId(u.id) == null || r.nextInt(4) == 0) continue;
            int[] l = w.walk(u);
            ArrayList<Integer> to = new ArrayList<Integer>();
            for (int i = 0; i < l.length; i++) if (l[i] != 0) to.add(i);
            if (!to.isEmpty()) w.move(u, to.get(r.nextInt(to.size())));
        }
        for (int n = 0; n < 40 && q.threads > 0; n++) {
            ArrayList<int[]> l = new ArrayList<int[]>();
            for (int i = 0; i < w.land.length; i++) for (int k = 1; k < 45; k++) if (w.may(0, i, k)) l.add(new int[]{i, k});
            for (int k = 0; k < World.LEARNINGS; k++) if (w.mayLearn(0, k)) l.add(new int[]{-1, k});
            if (l.isEmpty()) return;
            // A child tends to finish what it has begun.
            int[] c = l.get(r.nextInt(l.size()));
            for (int[] o : l) if ((o[0] < 0 ? q.learn[o[1]] > 0 : w.plan[o[0]] == o[1]) && r.nextInt(2) == 0) c = o;
            for (int t = 0; t < 12 && q.threads > 0; t++) if (!(c[0] < 0 ? w.mayLearn(0, c[1]) && w.learn(0, c[1]) : w.may(0, c[0], c[1]) && w.weave(0, c[0], c[1]))) break;
            while (!q.gifts.isEmpty()) w.take(0, r.nextInt(2));
        }
    }

    public static void main(String[] a) throws Exception {
        final int games = Integer.parseInt(a[0]), from = a.length > 1 ? Integer.parseInt(a[1]) - 1 : 0, to = a.length > 2 ? Integer.parseInt(a[2]) : Worlds.ALL.length;
        final double[][][] s = new double[Worlds.ALL.length][WHO.length][8];
        Thread[] ts = new Thread[4];
        for (int c = 0; c < 4; c++) {
            final int core = c;
            ts[c] = new Thread() { public void run() {
                int job = 0;
                for (int n = from; n < to; n++) for (int k = 0; k < WHO.length; k++) for (int g = 0; g < games; g++) {
                    if (job++ % 4 != core) continue;
                    Worlds.Plan q = Worlds.ALL[n];
                    World w = Worlds.make(q, g % 6);
                    Mind[] m = Worlds.minds(q);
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
            for (int k = 0; k < WHO.length; k++) { double[] v = s[n][k]; System.out.printf("%3.0f%% %2.0f %2.0f-%2.0f     ", 100 * v[0] / games, v[1] / games, v[2] / games, v[3] / games); }
            System.out.println();
        }
    }
}
