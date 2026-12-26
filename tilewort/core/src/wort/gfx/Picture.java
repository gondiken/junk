package wort.gfx;

/** Raw channels of a picture, top row first. */
public final class Picture {
    public final int w, h, channels;
    public final byte[] data;

    public Picture(int w, int h, int channels, byte[] data) {
        this.w = w;
        this.h = h;
        this.channels = channels;
        this.data = data;
    }
}
