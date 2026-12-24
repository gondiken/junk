package umber.audio;

public final class Sound {
    public static final int GRAB = 0, STEP = 1, SLIP = 2, CATCH = 3, CLIP = 4, KNIFE = 5, TAP = 6, CLOTH = 7, CREAK = 8, WEAR = 9;
    public volatile boolean on = true, music = true, otherMusic;
    public void play(int what, float loud, float pitch, float pan) { }
    public void win(boolean clean) { }
    public void chord(int step) { }
    public void place(int place, float height, boolean climbing) { }
}
