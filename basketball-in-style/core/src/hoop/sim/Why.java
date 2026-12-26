package hoop.sim;

/** What decided a basket or a miss. */
public final class Why {
    public static final int SPACE = 0, PAST = 1, FAKE = 2, CROSS = 3, PASS = 4, BOARD = 5, STEAL = 6, TOUGH = 7, EARLY = 8, LATE = 9, CROWDED = 10, BLOCKED = 11, FAR = 12, COUNT = 13;

    private Why() {}

    /** A few words for a basket or miss of our side. */
    public static final String[] OURS = {"Lots of space", "Ran past", "The fake worked", "Wrong-footed them", "Good pass", "Second try", "Stole it", "Tough shot!", "Let go early", "Let go late", "No space", "Blocked", "Too far"};
    /** The same for theirs, said to us. */
    public static final String[] THEIRS = {"You gave space", "They ran past", "You jumped at a fake", "You were wrong-footed", "Nobody at the pass", "Their second try", "They stole it", "Tough shot", "They were early", "They were late", "You crowded them", "Your block!", "Too far out"};
}
