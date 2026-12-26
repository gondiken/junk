package wort.desktop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Plot;
import wort.rules.Seed;

/** Draws many symmetrical boards, plays each against itself, and prints the fair and lively ones. */
public final class MakePlots {
    private final Random dice;

    private MakePlots(long seed) {
        dice = new Random(seed);
    }

    /** kind: 0 plain, 1 ponds, 2 gilded, 3 both. */
    private String[] draw(int rows, int from, int to, int kind) {
        int odd = rows % 4 == 3 ? 1 : 0;       // the rows that are seven wide
        char[][] g = new char[rows][8];
        double corner = 1.6 + dice.nextDouble() * 1.6, waist = dice.nextInt(3) == 0 ? .5 + dice.nextDouble() * .5 : 0;
        double wide = 2.1 + dice.nextInt(3) * .5;
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < 8; c++) {
                double x = c + (r & 1) * .5 - (odd == 1 ? 3.5 : 3), y = (r - (rows - 1) / 2.) * .866;
                double reach = Math.min(wide + .55, corner + wide - Math.abs(y) * .62 + (waist > 0 ? (Math.abs(y) * .9 - 1.1) * waist : 0));
                g[r][c] = Math.abs(x) <= Math.min(3.01, reach) ? '.' : '-';
            }
        int[][] all = new int[rows * 8][];
        int n = 0;
        for (int r = 0; r < rows; r++) for (int c = 0; c < 8; c++) if (g[r][c] == '.') all[n++] = new int[]{r, c};
        int cut = dice.nextInt(4);
        for (int i = 0; i < cut + 4 && n > 0; i++) {
            int[] p = all[dice.nextInt(n)], q = across(p, rows, odd);
            if (g[p[0]][p[1]] != '.' || p[0] == q[0] && p[1] == q[1]) continue;
            char k = i < cut ? '-' : kind == 1 ? 'o' : kind == 2 ? '*' : kind == 3 ? (i % 2 == 0 ? 'o' : '*') : '.';
            if (i >= cut + (kind == 3 ? 4 : 2 + dice.nextInt(2))) continue;
            g[p[0]][p[1]] = k;
            g[q[0]][q[1]] = k;
        }
        if (kind == 2 && dice.nextBoolean()) g[rows / 2][3] = '*';
        // One or two plants each, yours near the lower edge.
        int start = 1 + dice.nextInt(2);
        for (int t = 0; t < 60 && start > 0; t++) {
            int[] p = all[dice.nextInt(n)], q = across(p, rows, odd);
            if (p[0] < rows - 1 - rows / 4 || g[p[0]][p[1]] != '.') continue;
            g[p[0]][p[1]] = 'a';
            g[q[0]][q[1]] = 'b';
            start--;
        }
        String[] out = new String[rows];
        for (int r = 0; r < rows; r++) out[r] = new String(g[r]);
        Plot p = new Plot(out);
        int land = Long.bitCount(p.all & ~p.water);
        if (start > 0 || land < from || land > to || land % 2 == 0) return null;
        // Every free tile must be within reach of a plant.
        long reach = p.start[0] | p.start[1];
        for (int i = 0; i < 40; i++)
            for (int a = 0; a < p.n; a++)
                if ((reach >> a & 1) != 0)
                    for (int d = 0; d < 6; d++) {
                        int b = p.neighbour(a, d);
                        if (b >= 0 && (p.water >> b & 1) == 0) reach |= 1L << b;
                    }
        return reach == (p.all & ~p.water) ? out : null;
    }

    private static int[] across(int[] p, int rows, int odd) {
        int r = rows - 1 - p[0];
        return new int[]{r, (p[0] & 1) == odd ? 6 - p[1] : (odd == 1 ? 7 : 5) - p[1]};
    }

    /** Share of wins for whoever starts, mean margin, changes of the lead and tiles taken, over a few matches. */
    private double[] play(Plot p, int games, int seeds) {
        int[] list = new int[600];
        double first = 0, margin = 0, lead = 0, taken = 0;
        Mind m = new Mind();
        m.limit = 30000;
        for (int i = 0; i < games; i++) {
            Garden g = new Garden(p);
            g.seeds[0] = g.seeds[1] = seeds;
            int was = 0;
            for (int k = 0; !g.over(); k++) {
                int n = g.moves(list), pick;
                if (k < 2) do pick = list[dice.nextInt(n)]; while (Garden.seed(pick) != Seed.PLAIN);
                else pick = m.choose(g, 3);
                g.play(pick);
                taken += Long.bitCount(g.taken);
                int now = Integer.signum(g.score(0) - g.score(1));
                if (now != 0 && was != 0 && now != was && k > 4) lead++;
                if (now != 0) was = now;
            }
            int d = g.score(0) - g.score(1);
            first += d > 0 ? 1 : d == 0 ? .5 : 0;
            margin += Math.abs(d);
        }
        return new double[]{first / games, margin / games, lead / games, taken / games};
    }

    public static void main(String[] args) {
        MakePlots m = new MakePlots(Long.parseLong(args[0]));
        int from = Integer.parseInt(args[1]), to = Integer.parseInt(args[2]), kind = Integer.parseInt(args[3]), want = Integer.parseInt(args[4]);
        int seeds = kind == 1 || kind == 3 ? 1 << Seed.LILY : 0;
        List<String> found = new ArrayList<String>();
        for (int t = 0; t < 4000 && found.size() < want; t++) {
            int rows = to < 27 ? 5 + 2 * m.dice.nextInt(2) : 7 + 2 * m.dice.nextInt(2);
            String[] d = m.draw(rows, from, to, kind);
            if (d == null) continue;
            Plot p = new Plot(d);
            double[] r = m.play(p, 8, seeds);
            if (r[0] < .25 || r[0] > .75 || r[1] > 10 || r[2] < 1.5) continue;
            r = m.play(p, 30, seeds);
            if (r[0] < .4 || r[0] > .64 || r[1] > 9 || r[2] < 1.7) continue;
            StringBuilder s = new StringBuilder();
            for (String q : d) s.append(s.length() > 0 ? "/" : "").append(q);
            found.add(s.toString());
            System.out.printf("%s first %.2f margin %.1f lead %.1f taken %.1f land %d%n", s, r[0], r[1], r[2], r[3], Long.bitCount(p.all & ~p.water));
        }
    }
}
