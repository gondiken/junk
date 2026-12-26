package fish.sim;

/** What hangs on the line. Each one moves in its own way, and that decides which fish ever see it. */
public final class Lure {
    /** Saved and named by place: only add at the end. */
    public static final int WORM = 0, FEATHER = 1, SPOON = 2, MINNOW = 3, STRING = 4, LAMP = 5;
    public static final int COUNT = 6;

    /** How fast each sinks, in units a second. The feather floats, the minnow hangs where it is left. */
    static final float[] SINK = {2.8f, -1, 3.4f, 0.12f, 2.8f, 2.8f};
    static final float[] SIZE = {0.24f, 0.26f, 0.30f, 0.38f, 0.5f, 0.34f};

    private Lure() { }

    public static int bit(int lure) { return 1 << lure; }
}
