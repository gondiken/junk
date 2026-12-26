package rule.desktop;

import static rule.sim.Rules.*;
import java.util.ArrayList;
import java.util.Random;
import rule.sim.Land;
import rule.sim.Mind;
import rule.sim.Store;
import rule.sim.World;

/** Computer players against each other: Arena GAMES WIDTH HEIGHT PLAYERS COUNTRY(-1 all) ROWS GOAL [temper]. How games go, who wins and how; with "temper" everybody plays the way of their people. */
public final class Arena {
    static final String[] NAME = {"even", "grow", "spread", "army", "learn", "wonder", "trade", "calm", "careless", "tall"};
    static float[] kind(int k) {
        float[] t = Mind.even();
        if (k == 1) { t[Mind.GROW] = 1.6f; t[Mind.SPREAD] = 0.6f; }
        if (k == 2) { t[Mind.SPREAD] = 1.8f; t[Mind.GROW] = 0.7f; }
        if (k == 3) { t[Mind.ARMY] = 2.2f; t[Mind.BOLD] = 2.2f; }
        if (k == 4) t[Mind.LEARN] = 1.7f;
        if (k == 5) t[Mind.WONDER] = 2;
        if (k == 6) { t[Mind.TRADE] = 2; t[Mind.HONOUR] = 1.5f; }
        if (k == 9) { t[Mind.SPREAD] = 0.5f; t[Mind.GROW] = 0.8f; }
        if (k == 7) { t[Mind.ARMY] = 0.3f; t[Mind.BOLD] = 0.2f; }
        return t;
    }
    static final String[] WHAT = {"turns", "winner's stars", "second", "winner towns", "inventions", "wonders", "honours", "towns taken", "players out", "wars at end", "folk", "dyes", "deals", "blows", "eaten", "within 10%", "led at 2/3", "led at 1/3", "first blow", "town stars", "sights", "wonder st.", "honour st.", "prizes", "friends st.", "goal reached"};

    public static void main(String[] a) throws Exception {
        final int games = i(a[0]), w = i(a[1]), h = i(a[2]), n = i(a[3]), land = i(a[4]), rows = i(a[5]), goal = i(a[6]);
        // KINDS=1,2,0 lets only these kinds play, in turn.
        final String[] only = System.getenv("KINDS") == null ? null : System.getenv("KINDS").split(",");
        final boolean temper = a.length > 7;
        final int[] won = new int[NAME.length], sat = new int[NAME.length], folkWon = new int[6], folkSat = new int[6];
        final double[] sums = new double[WHAT.length];
        final int[] knew = new int[LEARNINGS], chose = new int[WAYS], choseWon = new int[WAYS], line = new int[6], lineWon = new int[6], crafts = new int[4], craftsWon = new int[4];
        final double[][] by = new double[NAME.length][10];
        final double[][] curve = new double[24][9];
        Thread[] ts = new Thread[4];
        for (int c = 0; c < 4; c++) {
            final int core = c;
            ts[c] = new Thread() { public void run() {
                for (int g = core; g < games; g += 4) {
                    Random r = new Random(g * 31L + 5);
                    World o = Land.make(w, h, n, land < 0 ? g % 6 : land, g + 1, rows, goal, 0);
                    Mind[] m = new Mind[n];
                    int[] k = new int[n];
                    for (int i = 0; i < n; i++) { o.p[i].people = (g + i * (1 + g / 6 % 2 * 4)) % 6; k[i] = only == null ? r.nextInt(NAME.length) : Integer.parseInt(only[(g + i) % only.length]); m[i] = new Mind(i, temper ? Mind.temper(o.p[i].people) : kind(k[i]), k[i] == 8 && !temper ? 0.4f : 1, g + i); }
                    o.start();
                    o.news = new ArrayList<int[]>();
                    double[] s = new double[WHAT.length];
                    double[][] cv = new double[24][9];
                    ArrayList<int[]> lead = new ArrayList<int[]>();
                    while (o.winner < 0) {
                        int t = o.turn, steps = 0;
                        while (m[o.now].step(o)) if (++steps > 500) { System.out.println("STUCK game " + g + " turn " + t); break; }
                        if (o.now == 0 && t / 5 < 24) { double[] v = cv[t / 5]; World.Player q = o.p[0]; v[0]++; v[1] += q.stars; v[2] += o.count(0); v[3] += q.income; v[4] += q.threads; v[5] += o.army(0); v[6] += q.inventions(); v[7] += q.ideas; v[8] += q.food; }
                        o.end();
                        for (int[] e : o.news) { if (e[0] == World.N_HIT) { s[13]++; if (s[18] == 0) s[18] = t; } if (e[0] == World.N_TAKEN) s[7]++; if (e[0] == World.N_EATEN) s[14]++; if (e[0] == World.N_DEAL) s[12]++; }
                        o.news.clear();
                        if (g % 20 == 0 && o.now == 0) { String x = Store.write(o); World z = Store.read(x); if (!x.equals(Store.write(z))) System.out.println("STORE differs"); z.news = o.news; o = z; }
                        if (o.turn != t) { int[] v = new int[n]; for (int i = 0; i < n; i++) v[i] = o.p[i].stars; lead.add(v); }
                    }
                    int q = o.winner, second = 0;
                    for (int i = 0; i < n; i++) if (i != q) second = Math.max(second, o.p[i].stars);
                    s[0] = o.turn; s[1] = o.p[q].stars; s[2] = second; s[3] = o.count(q); s[4] = o.p[q].inventions();
                    for (int x : o.wonderBy) if (x == q) s[5]++;
                    for (int x : o.honour) if (x == q) s[6]++;
                    for (int i = 0; i < n; i++) { if (!o.p[i].alive) s[8]++; for (int j = 0; j < i; j++) if (o.p[i].alive && o.p[j].alive && o.war(i, j)) s[9]++; }
                    s[10] = o.p[q].folk; s[11] = o.p[q].dyes(); s[15] = second > s[1] * 0.9 ? 1 : 0;
                    s[16] = top(lead.get(lead.size() * 2 / 3)) == q ? 1 : 0; s[17] = top(lead.get(lead.size() / 3)) == q ? 1 : 0;
                    int[] f = o.sources(q); for (int i = 0; i < 6; i++) s[19 + i] = f[i];
                    s[25] = o.stop > 0 ? 1 : 0;
                    synchronized (sums) {
                        for (int i = 0; i < s.length; i++) sums[i] += s[i];
                        for (int i = 0; i < n; i++) { sat[k[i]]++; folkSat[o.p[i].people]++; }
                        for (int i = 0; i < n; i++) {
                            for (int x = 0; x < LEARNINGS; x++) if (o.p[i].knows(x)) knew[x]++;
                            for (int x = 0; x < WAYS; x++) if (o.p[i].way[x]) { chose[x]++; if (i == q) choseWon[x]++; }
                            for (int x = 0; x < 6; x++) if (o.p[i].knows(x * 6 + 3)) { line[x]++; if (i == q) lineWon[x]++; }
                            for (World.Town v : o.towns) if (v.owner == i) { crafts[v.craft & 3]++; if (i == q) craftsWon[v.craft & 3]++; }
                        }
                        for (int i = 0; i < n; i++) { double[] v = by[k[i]]; int[] z = o.sources(i); for (int x = 0; x < 6; x++) v[x] += z[x]; v[6] += o.count(i); for (World.Town y : o.towns) if (y.owner == i) v[7] += y.size; v[8] += o.p[i].inventions(); v[9] += o.p[i].festivals; }
                        won[k[q]]++; folkWon[o.p[q].people]++;
                        for (int t = 0; t < 24; t++) for (int i = 0; i < 9; i++) curve[t][i] += cv[t][i];
                    }
                }
            } };
            ts[c].start();
        }
        for (Thread t : ts) t.join();
        for (int i = 0; i < WHAT.length; i++) System.out.printf("%s %.2f%s", WHAT[i], sums[i] / games, i % 7 == 6 ? "\n" : "; ");
        System.out.println();
        if (!temper) { for (int k = 0; k < NAME.length; k++) System.out.printf("%s %d%%  ", NAME[k], sat[k] == 0 ? 0 : 100 * won[k] / sat[k]); System.out.println("(even share " + 100 / n + "%)"); }
        for (int k = 0; k < 6; k++) System.out.printf("%s %d%%  ", new String[]{"fox", "ram", "crane", "turtle", "wolf", "peacock"}[k], folkSat[k] == 0 ? 0 : 100 * folkWon[k] / folkSat[k]);
        System.out.println();
        for (int k = 0; k < NAME.length && !temper; k++) if (sat[k] > 0) { System.out.printf("  %-9s", NAME[k]); String[] x = {"towns", "sights", "wonders", "honours", "prizes", "friends", "count", "size", "inventions", "festivals"}; for (int i = 0; i < 10; i++) System.out.printf("%s %.1f  ", x[i], by[k][i] / (i == 7 ? by[k][6] : sat[k])); System.out.println(); }
        System.out.println("known at the end, % of players:");
        for (int l = 0; l < 6; l++) { for (int x = 0; x < 6; x++) System.out.printf("%4d", 100 * knew[l * 6 + x] / games / n); System.out.printf("   won %d%% of those who went on%n", line[l] == 0 ? 0 : 100 * lineWon[l] / line[l]); }
        System.out.print("ways, chosen and won: ");
        for (int x = 0; x < WAYS; x++) System.out.printf("%d %d%%  ", chose[x], chose[x] == 0 ? 0 : 100 * choseWon[x] / chose[x]);
        System.out.println();
        System.out.println("turn  stars towns income threads-left army inventions ideas food");
        for (int t = 0; t < 24; t++) if (curve[t][0] > 0) { System.out.printf("%4d ", t * 5); for (int i = 1; i < 9; i++) System.out.printf("%7.1f", curve[t][i] / curve[t][0]); System.out.println(); }
    }
    static int top(int[] v) { int b = 0; for (int i = 1; i < v.length; i++) if (v[i] > v[b]) b = i; return b; }
    static int i(String s) { return Integer.parseInt(s); }
}
