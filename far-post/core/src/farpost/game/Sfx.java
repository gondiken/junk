package farpost.game;

/** Sound numbers, in the same order as the files listed in NAMES. */
public final class Sfx {
    private Sfx() {}
    public static final int KICK = 0, SHOT = 1, BOUNCE = 2, POST = 3, NET = 4, GLOVES = 5, BODY = 6, WHISTLE = 7, CHEER = 8, AWW = 9, CLAP = 10, TAP = 11, BACK = 12, SWITCH = 13, RING = 14, WOOD = 15, BOARDS = 16, WIN = 17, PUFF = 18;
    public static final String[] NAMES = {"kick", "shot", "bounce", "post", "net", "gloves", "body", "whistle", "cheer", "aww", "clap", "tap", "back", "switch", "ring", "wood", "boards", "win", "puff",
        "kick2", "kick3", "shot2", "shot3", "bounce2", "bounce3", "net2", "net3", "post2", "cheer2", "tap2", "puff2", "puff3"};
    /** Other takes of a sound, so the same one is not heard twice running. */
    private static final int[][] MORE = new int[NAMES.length][];
    static { for (int i = 0; i < NAMES.length; i++) { int n = 0; for (int j = i + 1; j < NAMES.length; j++) if (NAMES[j].startsWith(NAMES[i]) && NAMES[j].length() == NAMES[i].length() + 1) n++; MORE[i] = new int[n + 1]; MORE[i][0] = i; n = 1; for (int j = i + 1; j < NAMES.length; j++) if (NAMES[j].startsWith(NAMES[i]) && NAMES[j].length() == NAMES[i].length() + 1) MORE[i][n++] = j; } }
    /** Which take to play the nth time. */
    static int take(int id, int n) { int[] m = MORE[id]; return m[(n * 7 + n / 3) % m.length]; }
    public static final String[] LOOPS = {"crowd", "music", "birds", "waves", "music2", "music3", "beat"};
    /** The tunes for the menus, and what is left of the band during a match. */
    public static final int[] TUNES = {1, 4, 5};
    /** Seconds each of them lasts. */
    static final float[] LASTS = {32.54f, 30.48f, 37.65f};
    public static final int BEAT = 6;
    public static boolean music(int layer) { return layer == 1 || layer > 3; }
}
