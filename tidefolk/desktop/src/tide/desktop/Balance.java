package tide.desktop;

import java.util.Random;
import tide.sim.*;

/** Plays many mirrored battles between random boards and reports how much each creature adds. */
public final class Balance {
    static final int[] NONE = {};

    static Board random(Random r, int picks, int forced) {
        Board b = new Board();
        int[] crew = new int[6];
        for (int i = 0; i < 6; i++) crew[i] = r.nextInt(Kind.COUNT);
        for (int i = 0; i < picks; i++) {
            int k = i == 0 && forced >= 0 ? forced : crew[r.nextInt(6)];
            int at = b.usual(k);
            for (int s = 0; s < Board.SLOTS; s++) if (b.kind[s] == k && b.rank[s] < 3 && r.nextInt(3) == 0) at = s;
            if (at >= 0) b.place(at, k);
        }
        return b;
    }

    public static void main(String[] a) {
        int games = a.length > 0 ? Integer.parseInt(a[0]) : 20000;
        Random r = new Random(5);
        long t0 = System.nanoTime();
        double[] win = new double[Kind.COUNT], n = new double[Kind.COUNT];
        double[][] early = new double[Kind.COUNT][2];
        double secs = 0; int draws = 0, unfair = 0; float longest = 0;
        for (int g = 0; g < games; g++) {
            int[] sizes = {3, 5, 7, 9};
            int picks = sizes[g % 4];
            Board x = random(r, picks, g % Kind.COUNT), y = random(r, picks, -1);
            Battle b = new Battle(x, y, NONE, NONE).finishNow();
            if (g < 1500) {
                Battle m = new Battle(y, x, NONE, NONE).finishNow();
                int w = m.winner < 0 ? -1 : 1 - m.winner;
                if (w != b.winner || m.time != b.time) unfair++;
            }
            secs += b.time; longest = Math.max(longest, b.time);
            if (b.winner < 0) draws++;
            for (int s = 0; s < 2; s++) {
                double sc = b.winner < 0 ? 0.5 : b.winner == s ? 1 : 0;
                boolean[] seen = new boolean[Kind.COUNT];
                Board q = s == 0 ? x : y;
                for (int i = 0; i < Board.SLOTS; i++) if (q.kind[i] >= 0) seen[q.kind[i]] = true;
                for (int k = 0; k < Kind.COUNT; k++) if (seen[k]) {
                    win[k] += sc; n[k]++;
                    if (picks == 3) { early[k][0] += sc; early[k][1]++; }
                }
            }
        }
        System.out.printf("%d battles, %.1f s average, %.1f longest, %d draws, %d unfair, %.2f ms each%n", games, secs / games, longest, draws, unfair, (System.nanoTime() - t0) / 1e6 / games);
        for (int k = 0; k < Kind.COUNT; k++) System.out.printf("%-17s %4.1f%%   first round %4.1f%%%n", Kind.ALL[k].name, 100 * win[k] / n[k], 100 * early[k][0] / early[k][1]);
        // One more group against growing one, for every creature that attacks: which is better against mixed boards?
        double grow = 0; int gn = 0;
        for (int g = 0; g < 4000; g++) {
            Board base = random(r, 5, -1), y = random(r, 6, -1);
            int s = -1;
            for (int i = 0; i < Board.SLOTS; i++) if (base.kind[i] >= 0 && base.rank[i] < 3) s = i;
            if (s < 0) continue;
            Board up = base.copy(), wide = base.copy();
            up.rank[s]++;
            if (wide.usual(base.kind[s]) < 0) continue;
            wide.place(wide.usual(base.kind[s]), base.kind[s]);
            grow += new Battle(up, y, NONE, NONE).finishNow().margin() - new Battle(wide, y, NONE, NONE).finishNow().margin();
            gn++;
        }
        System.out.printf("growing instead of adding: %+.3f margin%n", grow / gn);
    }
}
