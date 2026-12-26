package rule.audio;
public final class Sound {
    public volatile boolean on = true, music = true, otherMusic, awake = true;
    public static final int RATE = 48000;
    public void load(byte[] b) { }
    public void play(int w, float l, float p, float pan) { }
    public void place(int p, float far) { }
    public void render(short[] out, int n) { }
}
