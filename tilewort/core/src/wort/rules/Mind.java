package wort.rules;

/**
 * The computer opponent. It sees exactly what the player sees and always plays the same move in the same position;
 * weaker rivals look fewer moves ahead.
 */
public final class Mind {
    private static final int WIN = 100000, BOUND = 10000000;
    /** What a rival cares for besides tiles: full blooms, room to grow, and keeping seeds for later. */
    public int bloom = 60, room = 12, thrift = 140;
    /** Positions it may look at before it settles for the best move so far. */
    public int limit = 800000;
    private int seen;
    private boolean out;
    public volatile boolean cancel;
    private final Garden[] stack = new Garden[40];
    private final int[][] moves = new int[40][600];
    private final int[][] order = new int[40][600];

    /** The move of a rival of this depth and slack; keen is what the player set: 0 gentle, 1 even, 2 keen. */
    public int answer(Garden g, int depth, int slack, int keen) {
        if (keen == 0) {
            slack += 80;
            depth = Math.max(1, Math.min(4, depth - 1));
        } else if (keen == 2) {
            if (slack == 0) depth++;
            slack /= 4;
        }
        return slack > 0 ? stroll(g, depth, slack) : choose(g, depth);
    }

    /**
     * A lenient rival: of the moves that look at most slack points worse than the best, it takes the least good one.
     * A tile counts for 100 points.
     */
    public int stroll(Garden g, int depth, int slack) {
        for (int i = 0; i < stack.length; i++) stack[i] = new Garden(g);
        Garden root = stack[0];
        int[] list = moves[0];
        int n = root.moves(list);
        rate(root, 0, n);
        int[] v = new int[n];
        for (int d = depth; d > 0; d--) {
            seen = 0;
            out = false;
            int best = -BOUND, pick = -1, worst = BOUND;
            for (int i = 0; i < n && !out; i++) {
                // Moves far below the best need no exact value.
                v[i] = child(1, root, list[i], d - 1, Math.max(-BOUND, best - slack - 1), BOUND);
                best = Math.max(best, v[i]);
            }
            if (out && d > 1 && !cancel) continue;
            for (int i = 0; i < n; i++) if (v[i] >= best - slack && v[i] < worst) {
                worst = v[i];
                pick = list[i];
            }
            return pick;
        }
        return -1;
    }

    /** The best move for the side to move, looking at most depth moves ahead. */
    public int choose(Garden g, int depth) {
        for (int i = 0; i < stack.length; i++) stack[i] = new Garden(g);
        Garden root = stack[0];
        int[] list = moves[0], value = order[0];
        int n = root.moves(list);
        if (n == 0) return -1;
        rate(root, 0, n);
        seen = 0;
        out = false;
        for (int d = 1; d <= depth; d++) {
            int best = -BOUND, alpha = -BOUND;
            int[] v = new int[n];
            int done = 0;
            for (int i = 0; i < n; i++) {
                int s = child(1, root, list[i], d - 1, alpha, BOUND);
                if (out || cancel) break;
                // Later moves only prove that they are not better, so rank them just below.
                v[i] = s > best ? s : best - 1 - i;
                best = Math.max(best, s);
                alpha = Math.max(alpha, best);
                done++;
            }
            if (done < n) {
                if (done > 0) sort(list, v, done);
                break;
            }
            sort(list, v, n);
            if (best > WIN / 2 && depth < 30) break;
        }
        return list[0];
    }

    /** The value of a move for the side that makes it, reading some moves on; the smallest number if there was too much to read. */
    public int value(Garden g, int move, int depth) {
        for (int i = 0; i < stack.length; i++) stack[i] = new Garden(g);
        seen = 0;
        out = false;
        int s = child(1, stack[0], move, depth, -BOUND, BOUND);
        return out ? Integer.MIN_VALUE : s;
    }

    /** The value of the position for the side to move, in points of the final count, if it can be read to the end. */
    public int solve(Garden g, int depth) {
        for (int i = 0; i < stack.length; i++) stack[i] = new Garden(g);
        seen = 0;
        out = false;
        int s = search(1, depth, -BOUND, BOUND);
        return out ? Integer.MIN_VALUE : s;
    }

    private static void sort(int[] list, int[] v, int n) {
        for (int i = 1; i < n; i++) {
            int m = list[i], s = v[i], j = i - 1;
            for (; j >= 0 && v[j] < s; j--) {
                v[j + 1] = v[j];
                list[j + 1] = list[j];
            }
            v[j + 1] = s;
            list[j + 1] = m;
        }
    }

    /** Puts the likely good moves first, which lets the search skip most of the others. */
    private void rate(Garden g, int ply, int n) {
        int[] list = moves[ply], v = order[ply];
        Garden t = stack[ply + 1];
        for (int i = 0; i < n; i++) {
            t.set(g);
            t.play(list[i]);
            v[i] = 12 * Long.bitCount(t.taken) + 10 * Long.bitCount(t.planted) - (Garden.seed(list[i]) > 0 ? 14 : 0)
                + 2 * Long.bitCount(g.plot.near[Garden.tile(list[i])] & (g.own[0] | g.own[1]))
                + ((g.plot.gold >> Garden.tile(list[i]) & 1) != 0 ? 20 : 0);
        }
        sort(list, v, n);
    }

    private int child(int ply, Garden from, int move, int depth, int alpha, int beta) {
        if (++seen > limit || cancel) {
            out = true;
            return 0;
        }
        Garden t = stack[ply];
        t.set(from);
        t.play(move);
        return t.turn == from.turn ? search(ply, depth, alpha, beta) : -search(ply, depth, -beta, -alpha);
    }

    private int search(int ply, int depth, int alpha, int beta) {
        Garden g = stack[ply];
        if (depth <= 0 || ply > 37) {
            if (g.over()) return finished(g);
            return judge(g);
        }
        int n = g.moves(moves[ply]);
        if (n == 0) return finished(g);
        if (depth > 1) rate(g, ply, n);
        int best = -BOUND;
        for (int i = 0; i < n; i++) {
            int s = child(ply + 1, g, moves[ply][i], depth - 1, alpha, beta);
            if (out) return 0;
            if (s > best) best = s;
            if (s > alpha) alpha = s;
            if (alpha >= beta) break;
        }
        return best;
    }

    private static int finished(Garden g) {
        int d = g.score(g.turn) - g.score(1 - g.turn);
        return d == 0 ? 0 : d * 1000 + (d > 0 ? WIN : -WIN);
    }

    private int judge(Garden g) {
        int me = g.turn, he = 1 - me;
        int s = 100 * (g.score(me) - g.score(he)) + bloom * (blooms(g, me) - blooms(g, he));
        s += room * (Long.bitCount(g.targets(me, Seed.PLAIN)) - Long.bitCount(g.targets(he, Seed.PLAIN)));
        s += thrift * (Integer.bitCount(g.seeds[me]) - Integer.bitCount(g.seeds[he]));
        return s;
    }

    private static int blooms(Garden g, int side) {
        int c = 0;
        long own = g.own[side];
        for (long t = own; t != 0; t &= t - 1)
            if (Long.bitCount(g.plot.near[Long.numberOfTrailingZeros(t)] & own) >= Garden.FULL) c++;
        return c;
    }
}
