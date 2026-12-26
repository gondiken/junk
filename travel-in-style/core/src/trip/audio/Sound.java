package trip.audio;

public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, PAPER = 1, HORN = 2, PUNCH = 3, SIT = 4, PICK = 5, NO = 6, HELP = 7, WASH = 8, RUB = 9, CRANK = 10, ENGINE = 11, ROPE = 12, CHALK = 13, STAMP = 14, SNOW = 15, MEH = 16, BELL = 17, DOOR = 18, GULL = 19, MATCH = 20;
    public volatile boolean on = true, music = true, otherMusic, awake = true;
    public void load(byte[] b) { }
    public void play(int what, float loud, float pitch, float pan) { }
    /** One syllable of somebody's voice, played on their own instrument. */
    public void say(int who, int syllable) { }
    /** Who is on board: each adds an instrument. busy: 0 for thinking, 1 for driving, 2 for the last dance. */
    public void band(int riders, int land, int busy) { }
    public void render(short[] out, int n) { }
}
