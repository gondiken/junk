package cut.game;

import cut.sim.Kite;

/** Everything that can be won. Gear is saved by its place in these lists: only add at the end. */
public final class Gear {
    /** Kites: speed, turning, grip on the wind, length of glass line, bite, toughness. */
    static final float[][] KITE = {
        {12, 9, 6.5f, 5.5f, 1, 1},          // the diamond
        {13.6f, 11, 6, 5, 1, 0.85f},        // the swallow: quick and light
        {10.6f, 7, 6, 5.5f, 1.15f, 1.4f},   // the six-sided: slow and strong
        {12.6f, 8.5f, 6.5f, 6.8f, 1, 1},    // the square: a long bite
        {11.2f, 14, 10, 5.2f, 1, 1},        // the moth: turns on the spot
        {15, 7.5f, 7, 5.2f, 1, 1},          // the ray: the fastest
        {10.8f, 8.5f, 7, 5.5f, 1, 1.7f},    // the shield: hardly parts
        {13, 11, 8, 6.4f, 1.1f, 1.1f},      // the moon
    };
    /** Lines: colour, and what it adds to the length of its glass, its bite and its toughness. */
    static final int[] LINE = {0xd8452f, 0xe39a1c, 0x3f8f63, 0xb23a72, 0x3d6fc0, 0x8a55b8, 0xf0ece0};
    static final float[][] LINES = {{0, 1, 1}, {1.2f, 1, 1}, {0, 1, 1.18f}, {-0.6f, 1.2f, 1}, {2.2f, 0.95f, 1}, {0.6f, 1.1f, 1.08f}, {1, 1.12f, 1.12f}};
    static final int TAILS = 6;
    /** Papers 0 to 15 are sheets of papers.jpg; from 16 on they are your own prints, one for each place. */
    static final int PAPERS = 22;
    static final int[] ACCENT = {0xf3c46a, 0xe9b25a, 0x6b2a1c, 0xf2cdb8, 0xf1e6b0, 0x9c2a2c, 0xf2d58a, 0xc8372d, 0x5b2140, 0x35553f, 0xe8b04a, 0x5a1a34, 0xc8372d, 0xe39a1c, 0x5a3b1e, 0xa5392e,
        0xc8372d, 0xd8b13c, 0xc8372d, 0xe39a1c, 0x7a2e4d, 0xe8b04a};

    static final int SHAPE = 0, PAPER = 1, THREAD = 2, TAIL = 3;
    /** What each rival gives up: kind and number. */
    static final int[][] PRIZE = {
        {TAIL, 1}, {PAPER, 2}, {THREAD, 1}, {PAPER, 4}, {SHAPE, 1},
        {PAPER, 6}, {TAIL, 2}, {THREAD, 2}, {PAPER, 11}, {SHAPE, 4},
        {PAPER, 9}, {THREAD, 3}, {TAIL, 3}, {PAPER, 5}, {SHAPE, 2},
        {PAPER, 7}, {THREAD, 4}, {PAPER, 3}, {TAIL, 4}, {SHAPE, 6},
        {PAPER, 8}, {THREAD, 5}, {PAPER, 14}, {SHAPE, 3}, {SHAPE, 5},
        {PAPER, 10}, {TAIL, 5}, {PAPER, 13}, {THREAD, 6}, {SHAPE, 7},
    };

    static void fit(Kite k, int shape, int line) {
        float[] s = KITE[shape], l = LINES[line];
        k.fast = s[0]; k.turn = s[1]; k.grip = s[2]; k.coat = s[3] + l[0]; k.bite = s[4] * l[1]; k.tough = s[5] * l[2];
    }

    private Gear() { }
}
