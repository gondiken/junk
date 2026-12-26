package tide.desktop;

import java.util.*;
import tide.game.*;
import tide.sim.*;

/**
 * Finds puzzles: a crew to beat and a hand to place, such that few ways of placing it win. Prints lines for
 * core/src/tide/game/Puzzle.java.
 */
public final class MakePuzzles {
    static final int[] NONE = {};
    static final int N = 36;

    /** Plays a hand in random places, though mostly where such creatures usually stand. */
    static boolean play(Random r, Board foe, int[] hand, Board out) {
        Board b = new Board();
        for (int k : hand) {
            int s;
            do s = r.nextInt(3) > 0 ? r.nextInt(Board.SLOTS) : b.usual(k); while (!b.canPlace(s, k));
            if (r.nextInt(3) == 0) for (int q = 0; q < Board.SLOTS; q++) if (b.kind[q] == k && b.rank[q] < 3) s = q;
            b.place(s, k);
        }
        if (out != null) out.set(b);
        return new Battle(b, foe, NONE, NONE).finishNow().winner == 0;
    }

    static String make(int i) {
        Random r = new Random(1000 + i);
        double want = 0.20 * Math.pow(0.03 / 0.20, i / (N - 1.0));
        int cards = i < 6 ? 3 : i < 20 ? 4 : 5;
        while (true) {
            ArrayList<Integer> l = new ArrayList<Integer>();
            for (int k = 0; k < Kind.COUNT; k++) l.add(k);
            // The first ones keep to creatures that everyone knows by then.
            if (i < 6) { l.clear(); for (int k : Shore.START) l.add(k); }
            Collections.shuffle(l, r);
            int[] hand = new int[cards];
            for (int k = 0; k < cards; k++) hand[k] = k == cards - 1 && r.nextInt(3) == 0 ? hand[0] : l.get(k);
            Board foe = new Board();
            int groups = cards + r.nextInt(2);
            int[] theme = {l.get(5), l.get(6), l.get(7), l.get(i < 6 ? 4 : 8)};
            for (int k = 0; k < groups; k++) {
                int q = theme[r.nextInt(4)], s = r.nextInt(3) == 0 ? foe.natural(q) : foe.usual(q);
                foe.place(s, q);
            }
            int wins = 0, n = 150;
            for (int g = 0; g < n; g++) if (play(r, foe, hand, null)) wins++;
            if (wins == 0 || wins / (double) n > want * 1.6) continue;
            n = 1200; wins = 0;
            for (int g = 0; g < n; g++) if (play(r, foe, hand, null)) wins++;
            double p = wins / (double) n;
            if (p < want * 0.75 || p > want * 1.3) continue;
            StringBuilder b = new StringBuilder("        \"");
            for (int k = 0; k < cards; k++) b.append(k > 0 ? "," : "").append(hand[k]);
            b.append(" ");
            boolean first = true;
            for (int s = 0; s < Board.SLOTS; s++) if (foe.kind[s] >= 0) { b.append(first ? "" : ",").append(s).append(":").append(foe.kind[s]).append(":").append(foe.rank[s]); first = false; }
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
