package shine.gfx;

/** A decoded picture, four bytes a pixel, top row first. */
public final class Pic {
    public final int w, h;
    public final byte[] rgba;
    public Pic(int w, int h, byte[] rgba) { this.w = w; this.h = h; this.rgba = rgba; }
}
