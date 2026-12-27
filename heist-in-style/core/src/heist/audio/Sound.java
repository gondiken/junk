package heist.audio;

import heist.gfx.Files;

/** Stand-in until the sounds are made. */
public final class Sound {
    public static final int RATE = 48000; public static final int MENU = 0, PLAN = 1, FILM = 2, TALE = 3, WON = 4;
    public volatile boolean otherMusic;
    public void load(Files f) { }
    public void on(boolean s, boolean m) { }
    public void quiet(boolean q) { }
    public void scene(int s, int house) { }
    public void event(int e, float pan) { }
    public void render(short[] out, int n) { java.util.Arrays.fill(out, 0, n * 2, (short) 0); }
}
