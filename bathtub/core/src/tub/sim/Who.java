package tub.sim;

/** Somebody of the house: what they do without noticing, how they get about, what their feet leave. */
public final class Who {
    public static final int BIG = 0, LONG = 1, HEEL = 2, SMALL = 3, BARE = 4;
    public static final String[] SHOE = {"big", "long", "heel", "small", "bare"};
    public final String id, name, habits;
    public final int home, shoe;
    public final boolean ladder, lift;
    /** Whose drawings are used: some people looked different eleven years ago. */
    public final String look;

    private Who(String id, String name, String look, String habits, String able, int home, int shoe) {
        this.id = id; this.name = name; this.look = look; this.habits = habits; this.home = home; this.shoe = shoe;
        ladder = able.indexOf('n') >= 0; lift = able.indexOf('s') >= 0;
    }
    public boolean does(int clue) { return habits.indexOf(House.LETTERS.charAt(clue)) >= 0; }

    public static final Who[] NOW = {
        new Who("rosa", "Rosa", "rosa", "LWV", "", 3, HEEL),
        new Who("bell", "Mr. Bell", "bell", "", "", 5, BARE),
        new Who("finn", "Captain Finn", "finn", "VCP", "n", 6, BIG),
        new Who("stork", "Mr. Stork", "stork", "LK", "", 8, LONG),
        new Who("ruler", "Miss Ruler", "ruler", "KPW", "", 9, HEEL),
        new Who("otto", "Otto", "otto", "BS", "", 11, BIG),
        new Who("dot", "Dot", "dot", "CB", "ns", 12, SMALL),
        new Who("pickle", "Mrs. Pickle", "pickle", "DB", "s", 14, SMALL),
        new Who("crumb", "Mr. Crumb", "crumb", "SD", "", 17, BIG)};
    /** Eleven years ago. */
    public static final Who[] THEN = {
        new Who("rosa", "Rosa", "rosa2", "WV", "", 3, HEEL),
        new Who("bell", "Mr. Bell", "bell", "", "", 5, BARE),
        new Who("finn", "Captain Finn", "finn2", "VCP", "n", 6, BIG),
        new Who("stork", "Mr. Stork", "stork", "LK", "", 8, LONG),
        new Who("ruler", "Miss Ruler", "ruler", "KPW", "", 9, HEEL),
        new Who("otto", "Otto", "otto2", "BV", "ns", 11, SMALL),
        new Who("pickle", "Mrs. Pickle", "pickle2", "DCW", "", 14, HEEL),
        new Who("crumb", "Mr. Crumb", "crumb2", "DB", "", 17, BIG)};
    public static Who find(boolean then, String id) { for (Who w : then ? THEN : NOW) if (w.id.equals(id)) return w; throw new IllegalArgumentException(id); }
}
