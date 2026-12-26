package fish.sim;

/** One place to fish: who lives there, what is in the way, what is wanted. */
public final class Water {
    public static final int BOAT = 0, JETTY = 1, ICE = 2;
    public static final int WEEDS = 0, ROOTS = 1, ROCK = 2;

    public String name = "";
    public float width = 6.8f, deep = 9.6f;
    /** Where the player sits, as a share of the width, and what on. */
    public float seat = 0.29f;
    public int on = BOAT;
    /** {kind, how many, scale in hundredths} */
    public int[][] fish = {};
    /** {kind, how many are wanted} */
    public int[][] want = {};
    /** {type, x in hundredths of the width, width and height in tenths} */
    public int[][] cover = {};
    public int lures = 3;
    /** Which lures hang ready here. */
    public int[] box = {Lure.WORM};
    public float flow, swell;
    public boolean night;
    /** Pike here want no lure: they go for what is already on somebody's hook. */
    public boolean thief;
    /** The number of this water on the map. */
    public int place;
    public int crabs, jellies;
    /** A contest: the rival's skill 0..1, and hooks each. */
    public float rival = -1;
    public int hooks = 5;
    /** 0..1: how strong and quick the fish are here. */
    public float hard;
    /** The very first one, where no line breaks. */
    public boolean kind;
    public int seed = 1;

    public boolean contest() { return rival >= 0; }
}
