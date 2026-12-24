package tide.sim;

/** Keepsakes: things found on the shore that change a crew a little. A player carries up to two. */
public final class Charm {
    public static final int PEBBLE = 0, HOOK = 1, GLASS = 2, BELL = 3, SPOON = 4, CORK = 5, BUTTON = 6, BOTTLE = 7,
            ANCHOR = 8, TABLE = 9, NET = 10, LANTERN = 11, COUNT = 12;
    public static final String[] NAME = {"Smooth Pebble", "Bent Hook", "Sea Glass", "Old Bell", "Silver Spoon", "Cork",
        "Brass Button", "Bottle Letter", "Little Anchor", "Tide Table", "Knotted Net", "Lamp Shell"};
    public static final String[] ABOUT = {
        "Your front row has 12% more health.",
        "Your close fighters do 10% more damage.",
        "Your shooters reach a little farther.",
        "Your crew acts 25% faster for the first 5 seconds.",
        "All mending on your side is 35% stronger.",
        "Your back row takes 15% less damage.",
        "Grown creatures gain a further 8% health and damage.",
        "You choose from four cards instead of three.",
        "Nothing can push or pull your crew, and it has 5% more health.",
        "You always pick last.",
        "Groups of two or more do 10% more damage.",
        "Friends gain 8% speed for each neighbour that falls, up to 24%.",
    };
}
