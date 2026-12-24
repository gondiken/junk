package wax.game;

import wax.gfx.Livery;

/** What can be won: sails, hulls and clothes. Saved by position, so new things go at the end. */
public final class Gear {
    public static final int SAIL = 0, HULL = 1, WEAR = 2;

    public final int kind, pattern, hat;
    public final float[] a, b, c;

    private Gear(int kind, int pattern, float[] a, float[] b, int hat, float[] c) {
        this.kind = kind;
        this.pattern = pattern;
        this.a = a;
        this.b = b;
        this.hat = hat;
        this.c = c;
    }

    private static Gear sail(int p, float[] second) { return new Gear(SAIL, p, Livery.RED, second, 0, null); }
    private static Gear hull(int p, float[] a, float[] b) { return new Gear(HULL, p, a, b, 0, null); }
    private static Gear wear(int p, float[] a, float[] b, int hat, float[] c) { return new Gear(WEAR, p, a, b, hat, c); }

    private static final float[] G = Livery.GOLD, N = Livery.NIGHT, P = Livery.PALE, S = Livery.SEA, B = Livery.BROWN, T = Livery.STRAW, L = Livery.LEAF, M = Livery.PLUM, U = Livery.RUST, R = Livery.RED;

    /** The first three are there from the start; number 3 + r is the prize of race r. */
    public static final Gear[] ALL = {
        sail(0, G), hull(20, B, G), wear(5, P, N, 0, T),
        // Lantern Bay
        sail(7, G), hull(11, G, R), sail(9, P), wear(7, S, G, 1, T), sail(1, G), hull(6, N, G),
        // Turtle Stones
        sail(6, N), wear(10, L, G, 2, G), sail(23, G), hull(19, L, G), sail(2, N), wear(8, P, N, 1, B),
        // Market Roads
        sail(16, G), hull(13, P, N), sail(12, N), wear(12, U, N, 3, L), sail(10, G), hull(18, G, N),
        // River Mouth
        sail(15, P), wear(15, S, P, 0, P), sail(19, G), hull(9, S, P), sail(17, N), wear(16, M, G, 2, R),
        // Crane Strait
        sail(3, S), hull(7, M, G), sail(13, G), wear(1, N, G, 0, G), sail(18, G), hull(2, R, G),
        // Long Swell
        sail(14, G), wear(14, R, G, 2, P), sail(8, N), hull(3, N, P), wear(3, N, P, 3, G), sail(4, G),
    };

    public static int prize(int race) { return 3 + race; }
    public static int race(int item) { return item - 3; }

    public static Livery livery(int sail, int hull, int wear) {
        Gear s = ALL[sail], h = ALL[hull], w = ALL[wear];
        return new Livery(s.pattern, s.a, s.b, h.pattern, h.a, h.b, w.pattern, w.a, w.b, w.hat, w.c);
    }
}
