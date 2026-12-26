package fish.sim;

/** A species: how it looks for food, how it fights. */
public final class Kind {
    /** When a lure is tugged under its nose: a chaser snaps at it, a plain fish backs off and returns, a shy one bolts. */
    public static final int PLAIN = 0, CHASER = 1, SHY = 2;

    public final String name;
    /** Where it lives, from the surface (0) to the bed (1). */
    public final float depth;
    /** Length in units, pull, and how long it lasts. */
    public final float size, power, stamina;
    public final int temper;
    /** Seconds the lure must lie still before it bites. */
    public final float patience;
    /** The lures it takes, as bits. */
    public final int likes;
    /**
     * Its moves on the hook, one letter each, played round and round:
     * A away to the open side, D dive, U up, J leap, C for its cover, Z shakes its head, H sulks on the bed, B charges the boat, r rests.
     */
    public final String moves;
    public final float speed;

    Kind(String name, float depth, float size, float power, float stamina, int temper, float patience, String moves, float speed, int... lures) {
        this.name = name;
        this.depth = depth;
        this.size = size;
        this.power = power;
        this.stamina = stamina;
        this.temper = temper;
        this.patience = patience;
        this.moves = moves;
        this.speed = speed;
        int l = 0;
        for (int i : lures) l |= Lure.bit(i);
        likes = l;
    }

    private static final int W = Lure.WORM, F = Lure.FEATHER, S = Lure.SPOON, M = Lure.MINNOW, T = Lure.STRING, L = Lure.LAMP;

    /** Albums are saved by place: only add at the end. */
    public static final Kind[] ALL = {
        //        name        depth size  pull  lasts temper  wait moves        speed lures
        new Kind("Roach",     0.35f, 1.05f, 0.35f, 0.55f, CHASER, 0.45f, "ArDr",       1.0f, W, F, S),
        new Kind("Perch",     0.50f, 1.25f, 0.55f, 0.75f, CHASER, 0.55f, "ArZrDr",     1.1f, W, S, M),
        new Kind("Carp",      0.80f, 1.95f, 0.85f, 1.15f, SHY,    0.85f, "ArRrCrUr",     0.8f, W),
        new Kind("Trout",     0.15f, 1.45f, 0.75f, 0.85f, PLAIN,  0.45f, "AJrRrAr",      1.4f, F, S),
        new Kind("Grayling",  0.30f, 1.30f, 0.65f, 0.75f, SHY,    0.50f, "ArZrUrDr",     1.2f, F, W),
        new Kind("Salmon",    0.40f, 2.10f, 1.05f, 1.25f, CHASER, 0.70f, "RrJrDAJr",    1.6f, F, S),
        new Kind("Char",      0.45f, 1.50f, 0.80f, 0.90f, PLAIN,  0.50f, "DrRrAZr",      1.2f, S, W),
        new Kind("Burbot",    0.95f, 1.85f, 1.00f, 1.10f, PLAIN,  0.70f, "HrZrRrAr",      0.7f, W, L),
        new Kind("Sturgeon",  0.90f, 2.90f, 1.35f, 1.70f, PLAIN,  0.90f, "RrHrAJr",   1.0f, W),
        new Kind("Eel",       0.92f, 2.00f, 0.80f, 1.10f, PLAIN,  0.55f, "ZCrRrZrRr",      0.9f, W, L),
        new Kind("Catfish",   0.88f, 2.40f, 1.20f, 1.35f, PLAIN,  0.70f, "RrZHrRr",    0.8f, W, L),
        new Kind("Pike",      0.55f, 2.60f, 1.20f, 1.15f, CHASER, 0.80f, "FrRrZrCr",     1.9f, M),
        new Kind("Mackerel",  0.30f, 1.20f, 0.85f, 0.55f, CHASER, 0.45f, "ArArZr",     1.7f, T, F, S),
        new Kind("Bass",      0.35f, 1.70f, 0.95f, 1.00f, CHASER, 0.60f, "RrArCrRrUrZr",    1.5f, M, S),
        new Kind("Flounder",  0.98f, 1.50f, 0.80f, 0.90f, SHY,    0.70f, "HrArZr",      0.9f, W),
        new Kind("Octopus",   0.96f, 1.70f, 1.10f, 1.00f, PLAIN,  0.80f, "HCrRrHr",      0.8f, L, W),
        new Kind("Tuna",      0.40f, 2.50f, 1.50f, 1.50f, CHASER, 0.70f, "RrFrDArUr",  2.0f, S, T),
        new Kind("Swordfish", 0.35f, 3.10f, 1.55f, 1.50f, CHASER, 0.70f, "RrFJrDAJr",   2.1f, M),
        new Kind("Squid",     0.70f, 1.90f, 0.90f, 0.95f, PLAIN,  0.60f, "UrArRrBrDr",      1.4f, L),
        new Kind("Angler",    0.95f, 1.90f, 1.25f, 1.10f, PLAIN,  0.80f, "HDrRrZr",      0.7f, L),
        new Kind("Coelacanth", 0.92f, 2.90f, 1.60f, 1.70f, SHY,   0.90f, "HrRrCArZr",  0.9f, L),
    };
    public static final int ROACH = 0, PERCH = 1, CARP = 2, TROUT = 3, GRAYLING = 4, SALMON = 5, CHAR = 6, BURBOT = 7, STURGEON = 8, EEL = 9, CATFISH = 10,
        PIKE = 11, MACKEREL = 12, BASS = 13, FLOUNDER = 14, OCTOPUS = 15, TUNA = 16, SWORDFISH = 17, SQUID = 18, ANGLER = 19, COELACANTH = 20;
}
