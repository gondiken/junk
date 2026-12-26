package hoop.sim;

/** Something that happened in a match, for sound, pictures and words. */
public final class Event {
    public static final int SCORE = 1, MISS = 2, BLOCK = 3, STEAL = 4, SHOT = 5, REBOUND = 6, CROSS = 7, STUMBLE = 8, FAKED = 9, PASS = 10, CATCH = 11, CLEARED = 12, MUST_CLEAR = 13, OUT = 14, CHECK = 15, START = 16, END = 17, JUMP = 18, LAND = 19, BOUNCE = 20, SQUEAK = 21, REACHED = 22, WHIFF = 23, CUT_OFF = 24, RIM = 25, BOARD = 26;
    public final int what;
    public final Man who;
    public int value, why;
    public Court.Sheet sheet;
    public float force;

    Event(int what, Man who) {
        this.what = what;
        this.who = who;
    }
}
