package wort.rules;

import java.util.ArrayList;
import java.util.List;

/**
 * The fixed part of a garden: which tiles there are, which of them are ponds or gilded, and where both sides start.
 * Tiles are numbered from 0 and sets of tiles are kept as bits of a long, so a plot has at most 64 tiles.
 */
public final class Plot {
    /** Steps to the six neighbours: right, down right, down left, left, up left, up right. */
    private static final int[][] STEPS = {{1, 0}, {0, 1}, {-1, 1}, {-1, 0}, {0, -1}, {1, -1}};

    public final int n;
    /** Position of each tile's middle; neighbours are 1 apart. */
    public final float[] x, y;
    public final float left, right, top, bottom;
    public final long all, water, gold;
    final long[] near;
    /** near tile in each of the six directions, or -1. */
    final int[][] next;
    public final long[] start = new long[2];

    /**
     * Reads a drawing: one text line for each row, where every other row sits half a tile further right.
     * . tile, o pond, * gilded tile, a and b the first plants, - nothing.
     */
    public Plot(String... rows) {
        List<int[]> at = new ArrayList<int[]>();
        StringBuilder kinds = new StringBuilder();
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < rows[r].length(); c++)
                if (rows[r].charAt(c) != '-') {
                    at.add(new int[]{c - (r - (r & 1)) / 2, r});
                    kinds.append(rows[r].charAt(c));
                }
        n = at.size();
        if (n > 64) throw new IllegalArgumentException("Too many tiles");
        x = new float[n];
        y = new float[n];
        near = new long[n];
        next = new int[n][6];
        long w = 0, g = 0;
        float l = 99, ri = -99, b = -99;
        for (int i = 0; i < n; i++) {
            int[] p = at.get(i);
            x[i] = p[0] + p[1] * 0.5f;
            y[i] = p[1] * 0.8660254f;
            l = Math.min(l, x[i]);
            ri = Math.max(ri, x[i]);
            b = Math.max(b, y[i]);
            for (int k = 0; k < 6; k++) {
                next[i][k] = -1;
                for (int j = 0; j < n; j++) {
                    int[] q = at.get(j);
                    if (q[0] == p[0] + STEPS[k][0] && q[1] == p[1] + STEPS[k][1]) {
                        next[i][k] = j;
                        near[i] |= 1L << j;
                    }
                }
            }
            char kind = kinds.charAt(i);
            if (kind == 'o') w |= 1L << i;
            if (kind == '*') g |= 1L << i;
            if (kind == 'a') start[0] |= 1L << i;
            if (kind == 'b') start[1] |= 1L << i;
        }
        water = w;
        gold = g;
        left = l;
        right = ri;
        top = 0;
        bottom = b;
        all = n == 64 ? -1 : (1L << n) - 1;
    }

    /** The tiles touching any tile of a set. */
    long around(long set) {
        long out = 0;
        for (; set != 0; set &= set - 1) out |= near[Long.numberOfTrailingZeros(set)];
        return out;
    }

    public boolean touching(int a, int b) {
        return (near[a] >> b & 1) != 0;
    }

    /** The tile touching this one in a direction, or -1. */
    public int neighbour(int tile, int direction) {
        return next[tile][direction];
    }

    /** What the whole plot is worth, with gilded tiles counting three. */
    public int worth() {
        return Long.bitCount(all & ~water) + 2 * Long.bitCount(gold);
    }
}
