package wort.rules;

import java.util.List;

/**
 * Looks back at a match for the first side: what was taken, the turn that moved most plants, and the one turn that could
 * most clearly have been better. A better move is only named if reading ahead bears it out.
 */
public final class Review {
    public static final int NONE = 0, OPEN = 1, MISSED = 2, WAIT = 3;

    /** Plants taken in the whole match by each side, in points. */
    public final int[] took = new int[2];
    /** The turn on which most changed sides: its number, or -1, whose it was, and how much. */
    public int bigTurn = -1, bigSide, big;
    /** What could have been better: the kind, the turn, the better move, and what each of the two moves won and gave away. */
    public int kind = NONE, turn = -1, better;
    public int won, lost, couldWin, couldLose;

    /** before holds the garden in front of every move; the last garden follows after them. */
    public Review(List<Garden> before, List<Integer> moves, Garden last) {
        int n = moves.size();
        int[] cost = new int[n], other = new int[n], what = new int[n];
        for (int i = 0; i < n; i++) {
            Garden g = before.get(i), t = new Garden(g);
            t.play(moves.get(i));
            int w = Advice.worth(g.plot, t.taken);
            took[g.turn] += w;
            if (w > big) {
                big = w;
                bigTurn = i;
                bigSide = g.turn;
            }
            if (g.turn == 0 && Garden.seed(moves.get(i)) == Seed.PLAIN) judge(g, moves.get(i), t, i + 1 < n && before.get(i + 1).turn == 1 ? moves.get(i + 1) : -1, i, cost, other, what);
        }
        // From the worst on: the first one that also looks worse some moves later is worth showing.
        Mind m = new Mind();
        m.limit = 60000;
        for (int k = 0; k < 10; k++) {
            int i = -1;
            for (int q = 0; q < n; q++) if (cost[q] > 0 && (i < 0 || cost[q] > cost[i])) i = q;
            if (i < 0) return;
            Garden g = before.get(i);
            cost[i] = 0;
            int a = m.value(g, moves.get(i), 5), b = m.value(g, other[i], 5);
            if (a == Integer.MIN_VALUE || b == Integer.MIN_VALUE || b - a < 150) continue;
            kind = what[i];
            turn = i;
            better = other[i];
            Garden t = new Garden(g);
            t.play(moves.get(i));
            won = Advice.worth(g.plot, t.taken);
            if (i + 1 < n && before.get(i + 1).turn == 1) {
                Garden r = new Garden(t);
                r.play(moves.get(i + 1));
                lost = Advice.worth(g.plot, r.taken);
            }
            t.set(g);
            t.play(better);
            couldWin = Advice.worth(g.plot, t.taken);
            couldLose = Advice.back(t, 0);
            return;
        }
    }

    private static void judge(Garden g, int move, Garden after, int reply, int i, int[] cost, int[] other, int[] what) {
        int net = Advice.net(g, move), taken = Advice.worth(g.plot, after.taken), back = Advice.back(after, 0), lost = 0;
        if (reply >= 0) {
            Garden r = new Garden(after);
            r.play(reply);
            lost = Advice.worth(g.plot, r.taken);
        }
        boolean waits = taken == 0 && (Advice.reserve(g, 0) >> Garden.tile(move) & 1) != 0;
        long shared = Advice.reach(g, 0) & Advice.reach(g, 1);
        int best = net + 1, pick = -1, kind = NONE;
        Garden t = new Garden(g);
        for (long q = g.targets(0, Seed.PLAIN); q != 0; q &= q - 1) {
            int m = Garden.move(Seed.PLAIN, Long.numberOfTrailingZeros(q));
            if (m == move) continue;
            t.set(g);
            t.play(m);
            int v = Advice.net(g, m), w = Advice.worth(g.plot, t.taken), b = Advice.back(t, 0);
            int k = lost > 0 && b < lost && b < back && v >= net + 2 ? OPEN : w > taken && v >= net + 3 ? MISSED : waits && (shared >> m & 1) != 0 && v >= net ? WAIT : NONE;
            if (k == NONE) continue;
            if (k == WAIT) v = net + 1;
            if (v > best || pick < 0) {
                best = v;
                pick = m;
                kind = k;
            }
        }
        if (pick < 0) return;
        cost[i] = best - net;
        other[i] = pick;
        what[i] = kind;
    }
}
