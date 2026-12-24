package knot.game;

/** Whom each match is against, which holes it uses, and how well they play. */
public final class Rival {
    private Rival() {}
    public static final int MATCHES = 32;
    /** Names go with the faces, the first being the person's own. */
    public static final String[] NAMES = {"You", "Fenn", "Bramble", "Zuzu", "Orrin", "Gullup", "Delve", "Bosun", "Pip", "Sirocco", "Amber", "Tock", "Bartleby", "Vesper", "Stilt", "Lune", "Argent"};
    private static final int[][] HOLES = {{0, 1, 2}, {3, 4, 0}, {2, 4, 5}, {1, 3, 5}};

    public static int face(int match) { return 1 + match / 4 * 2 + match % 2; }
    public static int world(int match) { return match / 4; }
    public static int hole(int match, int n) { return n < 3 ? HOLES[match % 4][n] : match % 2 == 0 ? 0 : 4; }

    /** Spread of direction in radians. Gentle, even or keen shifts the whole road. */
    public static float aim(int match, int level) { return (0.062f - 0.044f * match / 31f) * (level == 0 ? 1.35f : level == 1 ? 1 : 0.68f); }
    /** Spread of power as a share. */
    public static float power(int match, int level) { return (0.125f - 0.085f * match / 31f) * (level == 0 ? 1.35f : level == 1 ? 1 : 0.68f); }
}
