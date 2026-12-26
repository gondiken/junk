package dive.game;

/** What each dive gives. Saves keep things by their place here: only add at the end. */
public final class Gear {
    public static final int DIVER = 0, HAT = 1, WRAP = 2, TRAIL = 3, KINDS = 4;
    /** How many of each kind there are, the first of which everybody has. */
    public static final int[] COUNT = {8, 16, 14, 6};
    /** Kind and item for each dive. Most rivals who are beaten join you. */
    public static final int[][] PRIZE = {
        {WRAP, 1}, {HAT, 1}, {WRAP, 2}, {HAT, 2}, {DIVER, 1},
        {WRAP, 3}, {HAT, 3}, {TRAIL, 2}, {HAT, 11}, {DIVER, 3},
        {HAT, 4}, {WRAP, 4}, {HAT, 7}, {WRAP, 5}, {TRAIL, 1},
        {TRAIL, 3}, {HAT, 13}, {WRAP, 6}, {HAT, 5}, {DIVER, 2},
        {HAT, 8}, {WRAP, 7}, {HAT, 9}, {WRAP, 8}, {DIVER, 5},
        {HAT, 6}, {TRAIL, 4}, {WRAP, 9}, {HAT, 14}, {DIVER, 4},
        {WRAP, 10}, {HAT, 10}, {WRAP, 11}, {TRAIL, 5}, {DIVER, 6},
        {WRAP, 12}, {HAT, 12}, {WRAP, 13}, {HAT, 15}, {DIVER, 7},
    };

    private Gear() { }

    public static int level(int kind, int item) {
        for (int i = 0; i < PRIZE.length; i++) if (PRIZE[i][0] == kind && PRIZE[i][1] == item) return i;
        return -1;
    }
}
