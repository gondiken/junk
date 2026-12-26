package wick.game;

/** What each valley gives. Saves keep things by their place here: only add at the end. */
public final class Gear {
    public static final int DOG = 0, NECK = 1, WEAR = 2, LAMP = 3, CLOTH = 4, KINDS = 5;
    /** How many of each kind there are, the first of which everybody has. */
    public static final int[] COUNT = {7, 12, 9, 7, 6};
    public static final String[] DOGS = {"collie", "pup", "kelpie", "shag", "heeler", "swift", "bear"};
    public static final float[] LEGS = {1, 0.62f, 1, 1, 0.88f, 1.14f, 1.02f};
    public static final int[] LAMPS = {0xFFF0D2, 0xFFDFAE, 0xD2E2FF, 0xFFCFD2, 0xDDFBCB, 0xE8D2FF, 0xFFEBB4};
    /** Kind and item for each valley. */
    public static final int[][] PRIZE = {
        {NECK, 1}, {WEAR, 1}, {NECK, 2}, {LAMP, 1}, {WEAR, 2}, {DOG, 1},
        {NECK, 3}, {WEAR, 3}, {CLOTH, 1}, {NECK, 4}, {LAMP, 2}, {DOG, 2},
        {WEAR, 4}, {NECK, 5}, {CLOTH, 2}, {NECK, 6}, {LAMP, 3}, {DOG, 3},
        {WEAR, 5}, {NECK, 7}, {LAMP, 4}, {CLOTH, 3}, {NECK, 8}, {DOG, 4},
        {NECK, 9}, {WEAR, 7}, {LAMP, 5}, {CLOTH, 4}, {WEAR, 8}, {DOG, 5},
        {NECK, 10}, {LAMP, 6}, {NECK, 11}, {CLOTH, 5}, {WEAR, 6}, {DOG, 6},
    };

    private Gear() { }

    public static int valley(int kind, int item) {
        for (int i = 0; i < PRIZE.length; i++) if (PRIZE[i][0] == kind && PRIZE[i][1] == item) return i;
        return -1;
    }
}
