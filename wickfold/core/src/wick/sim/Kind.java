package wick.sim;

/** What sorts of animals there are, and how each of them takes to a dog. */
public final class Kind {
    public final String name;
    /** How near a dog may come, top speed, how much it wants to be with others, how big it is. */
    public final float flight, fast, herd, size;

    /** Whose puppet it uses, a colour over it, and what it counts in a contest. */
    public String art;
    public int wash, worth = 1;

    private Kind(String name, float flight, float fast, float herd, float size) {
        this.name = art = name;
        this.flight = flight;
        this.fast = fast;
        this.herd = herd;
        this.size = size;
    }

    public static final Kind SHEEP = new Kind("sheep", 3.5f, 3.7f, 1, 1), DARK = new Kind("dark", 3.5f, 3.7f, 1, 1),
        LAMB = new Kind("lamb", 3.9f, 3.4f, 1.3f, 0.66f), RAM = new Kind("ram", 1.9f, 2.6f, 0.35f, 1.22f),
        GOAT = new Kind("goat", 3.3f, 4.3f, 0.05f, 1), GOOSE = new Kind("goose", 3.0f, 2.5f, 1.5f, 0.7f),
        FURY = new Kind("fury", 0, 7.6f, 0, 1.34f).looks("ram", 0x70C01C08, 1), GOLD = new Kind("gold", 3.9f, 4.2f, 0.45f, 1.06f).looks("sheep", 0x7CFFB400, 3),
        BELL = new Kind("bell", 3.9f, 4.2f, 0.45f, 1.16f).looks("sheep", 0x74D030B0, 1);
    public static final Kind[] ALL = {SHEEP, DARK, LAMB, RAM, GOAT, GOOSE, FURY, GOLD, BELL};

    private Kind looks(String art, int wash, int worth) {
        this.art = art;
        this.wash = wash;
        this.worth = worth;
        return this;
    }

    public static Kind named(String s) {
        for (Kind k : ALL) if (k.name.equals(s)) return k;
        return null;
    }
}
