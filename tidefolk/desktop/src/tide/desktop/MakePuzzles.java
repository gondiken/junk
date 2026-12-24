package tide.desktop;

import java.util.*;
import tide.game.*;
import tide.sim.*;

/**
 * Finds puzzles: a crew to beat, a line to pick from and a number of picks, such that few ways of playing work.
 * Prints lines for core/src/tide/game/Puzzle.java.
 */
public final class MakePuzzles {
    static final int[] NONE = {};
    static final int N = 36;

    static boolean play(Random r, Board foe, int[] line, int picks, Board out) {
        Match m = new Match(line, line, NONE, NONE);
        Board b = m.board[0];
        for (int i = 0; i < picks; i++) {
            int c = r.nextInt(3), k = m.line[0][c], s;
            do s = r.nextInt(3) == 0 ? r.nextInt(15) : b.usual(k); while (!b.canPlace(s, k));
            if (r.nextInt(3) == 0) for (int q = 0; q < 15; q++) if (b.kind[q] == k && b.rank[q] < 3) s = q;
            m.pick(0, c, s);
        }
        if (out != null) out.set(b);
        return new Battle(b, foe, NONE, NONE).finishNow().winner == 0;
    }

    static String make(int i) {
        Random r = new Random(1000 + i);
        double want = 0.16 * Math.pow(0.035 / 0.16, i / (N - 1.0));
        int picks = i < 8 ? 3 : i < 20 ? 4 : 5;
        for (int tries = 0; ; tries++) {
            ArrayList<Integer> l = new ArrayList<Integer>();
            for (int k = 0; k < Kind.COUNT; k++) l.add(k);
            Collections.shuffle(l, r);
            int[] line = new int[6];
            for (int k = 0; k < 6; k++) line[k] = l.get(k);
            Board foe = new Board();
            int groups = picks + 1 + r.nextInt(2);
            int[] theme = {l.get(6), l.get(7), l.get(8), l.get(9)};
            for (int k = 0; k < groups; k++) {
                int q = theme[r.nextInt(4)], s = foe.usual(q);
                if (r.nextInt(3) == 0) for (int z = 0; z < 15; z++) if (foe.kind[z] == q && foe.rank[z] < 3) s = z;
                foe.place(s, q);
            }
            int wins = 0, n = 150;
            for (int g = 0; g < n; g++) if (play(r, foe, line, picks, null)) wins++;
            if (wins == 0 || wins / (double) n > want * 1.6) continue;
            n = 1200; wins = 0;
            for (int g = 0; g < n; g++) if (play(r, foe, line, picks, null)) wins++;
            double p = wins / (double) n;
            if (p < want * 0.75 || p > want * 1.3) continue;
            StringBuilder b = new StringBuilder("        \"" + picks + " ");
            for (int k = 0; k < 6; k++) b.append(k > 0 ? "," : "").append(line[k]);
            b.append(" ");
            boolean first = true;
            for (int s = 0; s < 15; s++) if (foe.kind[s] >= 0) { b.append(first ? "" : ",").append(s).append(":").append(foe.kind[s]).append(":").append(foe.rank[s]); first = false; }
            return b + "\", // " + Math.round(p * 1000) / 10.0 + "% of random tries";
        }
    }

    public static void main(String[] a) {
        ArrayList<Integer> l = new ArrayList<Integer>();
        for (int i = 0; i < N; i++) l.add(i);
        final String[] out = new String[N];
        l.parallelStream().forEach(new java.util.function.Consumer<Integer>() {
            public void accept(Integer i) { out[i] = make(i); }
        });
        for (String s : out) System.out.println(s);
    }
}
