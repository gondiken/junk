package penny.gfx;

public final class Picture {
    public final int w, h, channels;
    public final byte[] data;

    public Picture(int w, int h, int channels, byte[] data) {
        this.w = w;
        this.h = h;
        this.channels = channels;
        this.data = data;
    }

    /** This picture with one channel of another as its transparency. */
    public Picture with(Picture o, int channel) {
        byte[] d = new byte[w * h * 4];
        for (int i = 0; i < w * h; i++) {
            d[i * 4] = data[i * channels];
            d[i * 4 + 1] = data[i * channels + 1];
            d[i * 4 + 2] = data[i * channels + 2];
            d[i * 4 + 3] = o.data[i * o.channels + channel];
        }
        return new Picture(w, h, 4, d);
    }
}
