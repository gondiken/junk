package nose.sim;

/** Something in the air: food, or a part that was knocked off. */
public final class Shot {
    public int from, food, hurt, slot = -1, goal = -1, number; public Part part; public boolean hot, splash, gone, returned, volley, kept;
    public float x0, y0, z0, x1, y1, z1, t, time, arc, bend, lob, size; public float x, y, z;
    void step(float dt) { t += dt; float u = Math.min(1, t / time), w = 4 * u * (1 - u); x = x0 + (x1 - x0) * u + bend * w; y = y0 + (y1 - y0) * u + lob * w; z = z0 + (z1 - z0) * u - arc * w; }
    /** Seen from the front, on the sheet of the rival's face. */
    public float sx() { return x * 13.2f / (13.2f + z); }
    public float sy() { return .35f + (y - .35f) * 13.2f / (13.2f + z); }
    public float left() { return time - t; }
}
