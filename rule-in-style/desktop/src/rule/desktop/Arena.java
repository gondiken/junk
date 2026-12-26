package rule.desktop;

import java.util.Arrays;
import rule.sim.Land;
import rule.sim.Mind;
import rule.sim.World;

/** Computer players against each other: Arena GAMES WIDTH HEIGHT PLAYERS ROWS GOAL [COUNTRY]. How long games last, who wins and how. */
public final class Arena {
    static final String[] NAME = {"even", "grow", "spread", "army", "learn", "wonder", "trade", "calm", "careless"};
    static float[] kind(int k) {
        float[] t = Mind.even();
        if (k == 1) { t[Mind.GROW] = 1.6f; t[Mind.SPREAD] = 0.6f; }
        if (k == 2) { t[Mind.SPREAD] = 1.8f; t[Mind.GROW] = 0.7f; }
        if (k == 3) { t[Mind.ARMY] = 2.2f; t[Mind.BOLD] = 2.2f; }
        if (k == 4) { t[Mind.LEARN] = 1.7f; }
        if (k == 5) { t[Mind.WONDER] = 2; }
        if (k == 6) { t[Mind.TRADE] = 2; t[Mind.HONOUR] = 1.5f; }
        if (k == 7) { t[Mind.ARMY] = 0.3f; t[Mind.BOLD] = 0.2f; }
        return t;
    }

    public static void main(String[] a) throws Exception {
        final int games = i(a[0]), w = i(a[1]), h = i(a[2]), n = i(a[3]), rows = i(a[4]), goal = i(a[5]), land = a.length > 6 ? i(a[6]) : -1;
        final int[] won = new int[NAME.length], sat = new int[NAME.length], ends = new int[64], seat = new int[4];
        final double[] sums = new double[40];
        final double[][] curve = new double[64][4];
        final int[] live = new int[64];
        Thread[] ts = new Thread[4];
        for (int c = 0; c < 4; c++) {
            final int core = c;
            ts[c] = new Thread() { public void run() {
                for (int g = core; g < games; g += 4) {
                    java.util.Random r = new java.util.Random(g * 31L + 5);
                    World o = Land.make(w, h, n, land < 0 ? g % 6 : land, g + 1, rows, goal);
                    for (int i = 0; i < n; i++) o.p[i].people = (int) ((g / 9 + i * (1 + g % 5 / 4)) % 6);
                    o.start();
                    if (g % 20 == 0) { String t = rule.sim.Store.write(o); if (!t.equals(rule.sim.Store.write(rule.sim.Store.read(t)))) System.out.println("STORE differs"); }
                    Mind[] m = new Mind[n];
                    int[] k = new int[n];
                    for (int i = 0; i < n; i++) { k[i] = r.nextInt(NAME.length); m[i] = new Mind(i, kind(k[i]), k[i] == 8 ? 0.4f : 1, g + i); }
                    double[] s = new double[40];
                    double[][] cv = new double[64][4];
                    int guard = 0;
                    while (o.winner < 0) {
                        int t = o.turn, who = o.now;
                        int steps = 0;
                        while (m[who].step(o)) if (++steps > 400) { System.out.println("STUCK game " + g + " turn " + t); break; }
                        o.end();
                        if (g % 25 == 0) { String x = rule.sim.Store.write(o); World c = rule.sim.Store.read(x); if (!x.equals(rule.sim.Store.write(c)) || !x.equals(rule.sim.Store.write(o.copy()))) System.out.println("STORE differs"); o = c; }
                        if (o.turn != t && o.winner < 0 && t < 64) { double[] v = order(o); cv[t][0] += v[0]; cv[t][1] += v[1]; cv[t][2] += o.p[0].income; cv[t][3] += o.army(0); }
                        if (++guard > 400) throw new RuntimeException("endless");
                    }
                    double[] v = order(o);
                    s[0] = o.turn; s[1] = v[0]; s[2] = v[1];
                    int q = o.winner;
                    s[3] = o.count(q); s[4] = Integer.bitCount(o.p[q].known);
                    for (int x : o.wonderBy) if (x == q) s[5]++; else if (x >= 0) s[6]++;
                    for (int x : o.honour) if (x == q) s[7]++;
                    for (int[] d : o.deeds) if (d[0] == World.N_TAKEN) s[8]++; else if (d[0] == World.N_OUT) s[9]++;
                    s[10] = o.p[q].income;
                    for (World.Town t : o.towns) if (t.owner == q) s[11] = Math.max(s[11], t.size);
                    s[12] = v[0] >= goal ? 1 : 0;
                    s[13] = v[0] - v[1] <= 3 ? 1 : 0;
                    for (int x = 0; x < o.players; x++) for (int y = 0; y < x; y++) { if (o.war(x, y)) s[14]++; if (o.p[x].trade[y]) s[15]++; }
                    // Whether whoever led two thirds of the way in also won.
                    int[] mid = o.story.get(o.story.size() * 2 / 3); int lead = 0; for (int i = 0; i < n; i++) if (mid[i] > mid[lead]) lead = i;
                    s[16] = lead == q ? 1 : 0;
                    mid = o.story.get(o.story.size() / 3); lead = 0; for (int i = 0; i < n; i++) if (mid[i] > mid[lead]) lead = i;
                    s[17] = lead == q ? 1 : 0;
                    int springs = 0; for (byte b : o.item) if (b == World.SPRING) springs++; s[18] = springs;
                    synchronized (sums) {
                        for (int i = 0; i < 40; i++) sums[i] += s[i];
                        for (int i = 0; i < n; i++) sat[k[i]]++;
                        won[k[q]]++; seat[q]++; ends[o.turn]++;
                        for (int t = 1; t < o.turn && t < 64; t++) { live[t]++; for (int i = 0; i < 4; i++) curve[t][i] += cv[t][i]; }
                    }
                }
            } };
            ts[c].start();
        }
        for (Thread t : ts) t.join();
        String[] what = {"turns", "winner stars", "second stars", "winner towns", "winner patterns", "winner wonders", "others' wonders", "winner honours", "towns taken", "players out", "winner income", "largest town", "reached goal", "within 3 stars", "wars at end", "trades at end", "led at 2/3", "led at 1/3", "springs left"};
        for (int i = 0; i < what.length; i++) System.out.printf("%s %.2f%s", what[i], sums[i] / games, i % 6 == 5 ? "\n" : "; ");
        System.out.println("\nseats " + Arrays.toString(seat));
        for (int k = 0; k < NAME.length; k++) System.out.printf("%s %d%%  ", NAME[k], sat[k] == 0 ? 0 : 100 * won[k] / sat[k]);
        System.out.println("(even share " + 100 / n + "%)");
        System.out.println("ends at " + Arrays.toString(Arrays.copyOf(ends, rows + 1)));
        for (int t = 1; t < rows; t += 3) if (live[t] > 0) System.out.printf("t%d: %.0f-%.0f in %.1f army %.1f | ", t, curve[t][0] / live[t], curve[t][1] / live[t], curve[t][2] / live[t], curve[t][3] / live[t]);
        System.out.println();
    }
    static double[] order(World o) { double a = 0, b = 0; for (int i = 0; i < o.players; i++) { int s = o.p[i].stars; if (s > a) { b = a; a = s; } else if (s > b) b = s; } return new double[]{a, b}; }
    static int i(String s) { return Integer.parseInt(s); }
}
