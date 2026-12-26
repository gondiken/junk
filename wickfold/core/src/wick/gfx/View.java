package wick.gfx;

/** Where the screen is over the land. The land is seen a little from the side: a step down is shorter than a step across. */
public final class View {
    public static final float FLAT = 0.82f;
    public int w = 1, h = 1;
    /** The middle, in units, and pixels to a unit. */
    public float x, y, s = 80;

    public float toX(float wx) { return (wx - x) * s + w * 0.5f; }
    public float toY(float wy) { return (wy - y) * s * FLAT + h * 0.5f; }
    public float toWorldX(float px) { return (px - w * 0.5f) / s + x; }
    public float toWorldY(float py) { return (py - h * 0.5f) / (s * FLAT) + y; }
}
