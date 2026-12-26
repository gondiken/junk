package wort.rules;

/**
 * What a good gardener looks at before planting: what a move wins, what the rival could take back, and which tiles can
 * wait because nobody else gets there. The coach's lessons, marks and words all rest on these counts.
 */
public final class Advice {
    private Advice() { }

    /** The worth of some tiles in the final count. */
    public static int worth(Plot plot, long tiles) {
        return Long.bitCount(tiles) + 2 * Long.bitCount(tiles & plot.gold);
    }

    /** The free tiles a side could get to by plain planting, turn after turn, if nobody came in between. */
    public static long reach(Garden g, int side) {
        long free = g.free(), at = g.own[side];
        while (true) {
            long first = g.plot.around(at) & free, all = at | first | g.plot.around(first) & free;
            if (all == at) return at & free;
            at = all;
        }
    }

    /** The free tiles only this side can get to: they stay its own, so they can wait. */
    public static long reserve(Garden g, int side) {
        return reach(g, side) & ~reach(g, 1 - side);
    }

    /** The plants of a side that some plain planting of the other side would take at once. */
    public static long exposed(Garden g, int side) {
        long out = 0;
        if (g.turn == side) return 0;
        Garden t = new Garden(g);
        for (long q = g.targets(1 - side, Seed.PLAIN); q != 0; q &= q - 1) {
            t.set(g);
            t.play(Garden.move(Seed.PLAIN, Long.numberOfTrailingZeros(q)));
            out |= t.taken;
        }
        return out;
    }

    /** The plain planting with which the side to move takes most, or -1 when it can take nothing. */
    public static int strike(Garden g) {
        int best = -1, most = 0;
        Garden t = new Garden(g);
        for (long q = g.targets(g.turn, Seed.PLAIN); q != 0; q &= q - 1) {
            int m = Garden.move(Seed.PLAIN, Long.numberOfTrailingZeros(q));
            t.set(g);
            t.play(m);
            int w = worth(g.plot, t.taken);
            if (w > most) {
                most = w;
                best = m;
            }
        }
        return best;
    }

    /** What the rival can take back at most, right after a move of this side. */
    public static int back(Garden after, int side) {
        if (after.turn == side) return 0;
        int m = strike(after);
        if (m < 0) return 0;
        Garden t = new Garden(after);
        t.play(m);
        return worth(after.plot, t.taken);
    }

    /** What a move changes in the count by the end of the rival's best answer: a plant that changes sides counts twice. */
    public static int net(Garden g, int move) {
        int side = g.turn;
        Garden t = new Garden(g);
        t.play(move);
        int cut = Garden.seed(move) == Seed.SHEARS ? worth(g.plot, 1L << Garden.tile(move)) : 0;
        return 2 * worth(g.plot, t.taken) + worth(g.plot, t.planted) + cut - 2 * back(t, side);
    }
}
