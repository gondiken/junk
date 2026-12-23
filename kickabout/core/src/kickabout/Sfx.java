package kickabout;

/** Sound numbers, in the same order as the files listed in NAMES. */
public final class Sfx {
    private Sfx() {}
    public static final int KICK = 0, SHOT = 1, BOUNCE = 2, POST = 3, NET = 4, SAVE = 5, WHISTLE = 6, WHISTLE_END = 7, CHEER = 8, AWW = 9,
        TACKLE = 10, TAP = 11, BACK = 12, SWITCH = 13, CLAP = 14;
    public static final String[] NAMES = {"kick", "shot", "bounce", "post", "net", "save", "whistle", "whistle_end", "cheer", "aww", "tackle", "tap", "back", "switch", "clap"};
    public static final String[] LOOPS = {"crowd", "music", "birds"};
}
