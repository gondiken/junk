package wick.sim;

/** What sorts of animals there are, and how each of them takes to a dog. */
public final class Kind {
    public final String name;
    /** How near a dog may come, top speed, how much it wants to be with others, how big it is. */
    public final float flight, fast, herd, size;

    private Kind(String name, float flight, float fast, float herd, float size) {
        this.name = name;
        this.flight = flight;
        this.fast = fast;
        this.herd = herd;
        this.size = size;
    }

    public static final Kind SHEEP = new Kind("sheep", 3.5f, 3.7f, 1, 1), DARK = new Kind("dark", 3.5f, 3.7f, 1, 1),
        LAMB = new Kind("lamb", 3.9f, 3.4f, 1.3f, 0.66f), RAM = new Kind("ram", 1.9f, 2.6f, 0.35f, 1.22f),
        GOAT = new Kind("goat", 3.3f, 4.3f, 0.05f, 1), GOOSE = new Kind("goose", 3.0f, 2.5f, 1.5f, 0.7f);
    public static final Kind[] ALL = {SHEEP, DARK, LAMB, RAM, GOAT, GOOSE};

    public static Kind named(String s) {
        for (Kind k : ALL) if (k.name.equals(s)) return k;
        return null;
    }
}
