package tub.sim;

/** The house as the rules see it: seven floors of three rooms, what stands in them, and who can go where. Rooms are floor * 3 + column. */
public final class House {
    private House() {}
    public static final int ROOMS = 21, LODGE = 15, ORGAN = 2;
    /** Clues by letter; the order is the order of CLUE. */
    public static final String LETTERS = "LSPKWBCVD";
    public static final String[] CLUE = {"lamp", "board", "picture", "clock", "plant", "tin", "cat", "bird", "lantern"};
    public static final int LANTERN = 8;
    private static final String[] HAS = {"D", "SW", "", "W", "LP", "K", "V", "KS", "B", "P", "WD", "L", "C", "LS", "BV", "", "KP", "B", "", "D", "C"};
    /** Where each clue stands or hangs in its room: across from the room's left edge, up from the floor. */
    private static final float[][] AT = {{295, -152}, {62, 0, 216, -9}, {}, {168, -9}, {58, -256, 62, -190}, {174, -9}, {246, -178}, {36, -9, 78, 0},
        {146, -9}, {156, -214}, {214, -9, 52, -160}, {158, -256}, {180, -9}, {54, -256, 62, 0}, {292, -141, 108, -196}, {}, {38, -9, 80, -190}, {120, -63}, {}, {52, -160}, {196, -9}};
    /** Left and right edge of each column, and the floor lines, in house units. */
    public static final float[] LEFT = {70, 410, 680}, RIGHT = {400, 670, 1010};
    public static final float WIDE = 1080, HIGH = 2042, FLOOR = 270, CEILING = 256;
    public static float floor(int room) { return 130 + FLOOR * (room / 3 + 1) - 14; }

    public static int clues(int room) { return HAS[room].length(); }
    public static int clue(int room, int i) { return LETTERS.indexOf(HAS[room].charAt(i)); }
    public static boolean has(int room, int clue) { return HAS[room].indexOf(LETTERS.charAt(clue)) >= 0; }
    /** Where a clue is, in house units. */
    public static float clueX(int room, int clue) { return LEFT[room % 3] + AT[room][HAS[room].indexOf(LETTERS.charAt(clue)) * 2]; }
    public static float clueY(int room, int clue) { return floor(room) + AT[room][HAS[room].indexOf(LETTERS.charAt(clue)) * 2 + 1]; }

    /** The room at a point in house units, or -1. */
    public static int at(float x, float y) {
        int r = (int) Math.floor((y - 130) / FLOOR);
        if (r < 0 || r > 6 || x < 0 || x > WIDE) return -1;
        return r * 3 + (x < 405 ? 0 : x < 675 ? 1 : 2);
    }
    public static final int NO = 0, DOOR = 1, STAIRS = 2, LADDER = 3, LIFT = 4;
    /** How one gets from a room to the next one, whoever it is. */
    public static int way(int a, int b) {
        int ra = a / 3, rb = b / 3, ca = a % 3, cb = b % 3;
        if (ra == rb) return Math.abs(ca - cb) == 1 ? DOOR : NO;
        if (ca != cb || Math.abs(ra - rb) != 1) return NO;
        if (ca == 1) return STAIRS;
        int top = Math.min(ra, rb), low = top + 1;
        if (ca == 0) return top >= 1 && low <= 4 ? LADDER : NO;
        return top >= 1 ? LIFT : NO;
    }
}
