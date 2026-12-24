package wort.rules;

/**
 * One position of a match. Nothing here is random and nothing is hidden.
 *
 * A plant's size is the number of its own kind touching it, up to three. A new plant takes every rival plant it touches
 * that is not bigger than itself. Size three is full bloom and cannot be taken.
 */
public final class Garden {
    public static final int FULL = 3;

    public final Plot plot;
    public final long[] own = new long[2];
    public long evergreen;
    /** Seeds left for each side, one bit for each kind. */
    public final int[] seeds = new int[2];
    public int turn;

    public Garden(Plot plot) {
        this.plot = plot;
        own[0] = plot.start[0];
        own[1] = plot.start[1];
    }

    public Garden(Garden g) {
        plot = g.plot;
        set(g);
    }

    public void set(Garden g) {
        own[0] = g.own[0];
        own[1] = g.own[1];
        evergreen = g.evergreen;
        seeds[0] = g.seeds[0];
        seeds[1] = g.seeds[1];
        turn = g.turn;
    }

    // A move is a tile and a kind of planting in one number.

    public static int move(int seed, int tile) {
        return seed << 6 | tile;
    }

    public static int seed(int move) {
        return move >> 6;
    }

    public static int tile(int move) {
        return move & 63;
    }

    public long free() {
        return plot.all & ~(own[0] | own[1] | plot.water);
    }

    public int owner(int tile) {
        return (own[0] >> tile & 1) != 0 ? 0 : (own[1] >> tile & 1) != 0 ? 1 : -1;
    }

    public int size(int tile) {
        int o = owner(tile);
        return o < 0 ? 0 : size(tile, own[o]);
    }

    private int size(int tile, long friends) {
        if ((evergreen >> tile & 1) != 0) return FULL;
        return Math.min(FULL, Long.bitCount(plot.near[tile] & friends));
    }

    /** Where a side could use a kind of planting, whether or not it still has that seed. */
    public long targets(int side, int seed) {
        long me = own[side], rival = own[1 - side], free = free(), first = plot.around(me) & free;
        switch (seed) {
            case Seed.PLAIN:
            case Seed.BRAMBLE:
            case Seed.EVERGREEN:
                return first | plot.around(first) & free;
            case Seed.DRIFT:
                // Not beside a rival: out of nowhere it could take a whole young garden on the first move.
                return free & ~plot.around(rival);
            case Seed.CREEPER: {
                long out = 0;
                for (long t = free; t != 0; t &= t - 1) if (run(side, Long.numberOfTrailingZeros(t)) != 0) out |= t & -t;
                return out;
            }
            case Seed.GRAFT: {
                long out = 0;
                for (long t = plot.around(me) & rival; t != 0; t &= t - 1)
                    if (size(Long.numberOfTrailingZeros(t), rival) < FULL) out |= t & -t;
                return out;
            }
            case Seed.SHEARS:
                return plot.around(me) & rival & ~evergreen;
            case Seed.LILY:
                return (plot.around(me) | plot.around(first)) & plot.water & ~own[0] & ~own[1];
            default:
                return 0;
        }
    }

    /** The pair of tiles a creeper fills to end at a tile, in a straight row with a plant; nothing if there is none. */
    private long run(int side, int tile) {
        long free = free();
        if ((free >> tile & 1) == 0) return 0;
        for (int d = 0; d < 6; d++) {
            int mid = plot.next[tile][d], root = mid < 0 ? -1 : plot.next[mid][d];
            if (root >= 0 && (free >> mid & 1) != 0 && (own[side] >> root & 1) != 0) return 1L << tile | 1L << mid;
        }
        return 0;
    }

    /** Where drifting seeds come down: on a tile and, if there is one, the free tile beside it with most friends. */
    private long puff(int side, int tile) {
        long bit = 1L << tile, second = 0;
        int most = -1;
        for (long t = plot.near[tile] & targets(side, Seed.DRIFT); t != 0; t &= t - 1) {
            int c = Long.bitCount(plot.near[Long.numberOfTrailingZeros(t)] & own[side]);
            if (c > most) {
                most = c;
                second = t & -t;
            }
        }
        return bit | second;
    }

    public boolean canMove(int side) {
        if (targets(side, Seed.PLAIN) != 0) return true;
        for (int s = 1; s < Seed.COUNT; s++) if ((seeds[side] >> s & 1) != 0 && targets(side, s) != 0) return true;
        return false;
    }

    public boolean over() {
        return !canMove(0) && !canMove(1);
    }

    /** Writes every move of the side to move and returns how many there are. */
    public int moves(int[] out) {
        int n = 0;
        for (int s = 0; s < Seed.COUNT; s++) {
            if (s > 0 && (seeds[turn] >> s & 1) == 0) continue;
            for (long t = targets(turn, s); t != 0; t &= t - 1) out[n++] = move(s, Long.numberOfTrailingZeros(t));
        }
        return n;
    }

    /** What the last call of play did: the tiles planted, and the rival plants that changed sides. */
    public long planted, taken;

    /** Plays a move for the side to move and hands the turn over, unless the other side cannot move. */
    public void play(int move) {
        int s = seed(move), tile = tile(move), side = turn;
        long bit = 1L << tile, me = own[side], rival = own[1 - side];
        planted = 0;
        taken = 0;
        if (s > 0) seeds[side] &= ~(1 << s);
        switch (s) {
            case Seed.SHEARS:
                rival &= ~bit;
                break;
            case Seed.GRAFT:
                taken = bit;
                break;
            default:
                planted = s == Seed.CREEPER ? run(side, tile) : s == Seed.DRIFT ? puff(side, tile) : bit;
                if (s == Seed.EVERGREEN) evergreen |= bit;
                me |= planted;
                for (long p = planted; p != 0; p &= p - 1) {
                    int at = Long.numberOfTrailingZeros(p), mine = s == Seed.BRAMBLE ? FULL : Math.min(FULL, Long.bitCount(plot.near[at] & me));
                    for (long t = plot.near[at] & rival; t != 0; t &= t - 1) {
                        int r = Long.numberOfTrailingZeros(t), his = size(r, rival);
                        if (his < FULL && his <= mine) taken |= t & -t;
                    }
                }
        }
        own[side] = me | taken;
        own[1 - side] = rival & ~taken;
        // A cut does not cost the turn.
        turn = s == Seed.SHEARS ? side : 1 - side;
        if (!canMove(turn)) turn = 1 - turn;
    }

    public int score(int side) {
        return Long.bitCount(own[side]) + 2 * Long.bitCount(own[side] & plot.gold);
    }
}
