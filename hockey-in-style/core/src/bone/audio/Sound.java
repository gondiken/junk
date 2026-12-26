package bone.audio;

public final class Sound {
    public static final int RATE = 32000, PLAY = 0, MENU = 1, PARTY = 2;
    public volatile boolean soundOn = true, musicOn = true, otherMusic, away;
    public void play(String n, float v, float r, float p) { }
    public void music(int t) { }
    public void lively(float v) { }
    public void render(short[] o, int n) { }
}
