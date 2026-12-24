package cut.audio;
public final class Sound {
    public static final int RATE = 48000;
    public static final int DART = 0, FLUTTER = 1, SAW = 2, SNAP = 3, STRAND = 4, BUMP = 5, TAP = 6, PAPER = 7, PRESS = 8, CHEER = 9, CROSS = 10, LAUNCH = 11, WEAR = 12, REEL = 13;
    public volatile boolean on = true, music = true, otherMusic, awake = true;
    public void play(int what, float loud, float pitch, float pan) { }
    public void win(boolean all) { }
    public void lose() { }
    public void place(int place, boolean fight, float heat) { }
    public void load(byte[] b) { }
    public void render(short[] out, int n) { }
}
