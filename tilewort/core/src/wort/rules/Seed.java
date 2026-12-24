package wort.rules;

/** The kinds of planting. Plain planting is always possible; each of the others works once a match. */
public final class Seed {
    /** A plant on a free tile up to two steps from one's own. */
    public static final int PLAIN = 0;
    /** Two in a straight row away from one's own garden. */
    public static final int CREEPER = 1;
    /** Two plants side by side anywhere, but not beside a rival. */
    public static final int DRIFT = 2;
    /** Takes every rival plant it touches that is not in full bloom, even bigger ones. */
    public static final int BRAMBLE = 3;
    /** A plant that can never be taken or cut. */
    public static final int EVERGREEN = 4;
    /** Takes one touching rival plant that is not in full bloom. */
    public static final int GRAFT = 5;
    /** Removes one touching rival plant of any size, and the turn goes on. */
    public static final int SHEARS = 6;
    /** A plant on a pond. */
    public static final int LILY = 7;
    public static final int COUNT = 8;

    private Seed() { }
}
