package kickabout;

/** Sound numbers, in the same order as the files listed in NAMES. */
public final class Sfx {
    private Sfx() {}
    public static final int KICK = 0, SHOT = 1, BOUNCE = 2, POST = 3, NET = 4, SAVE = 5, WHISTLE = 6, WHISTLE_END = 7, CHEER = 8, AWW = 9,
        TACKLE = 10, TAP = 11, BACK = 12, SWITCH = 13, CLAP = 14, STEP = 15;
    public static final String[] NAMES = {"kick", "shot", "bounce", "post", "net", "save", "whistle", "whistle_end", "cheer", "aww", "tackle", "tap", "back", "switch", "clap", "step", "kick_b", "kick_c", "shot_b", "step_b", "step_c"};
    /** Other takes of the same sound, so a run of passes never repeats one recording. */
    private static final int[][] TAKES = {{KICK, KICK, 16, 17}, {SHOT, 18}, {STEP, STEP, 19, 20}};
    private static int turn;

    static int take(int id) {
        for (int[] t : TAKES) if (t[0] == id) { turn = (turn * 5 + 3) & 1023; return t[(turn >> 3) % t.length]; }
        return id;
    }

    public static final String[] LOOPS = {"crowd", "music", "birds"};
}
