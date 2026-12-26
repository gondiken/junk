package rule.gfx;

/** How a live figure of cord is standing: where, how large, and how it stretches, strides, winds up or comes undone. */
public final class Bend {
    /** Where its feet are, and how large one unit is. */
    public float x, y, k = 1;
    public boolean flip;
    /** Walking: where in the step, and how strongly. */
    public float phase, stride;
    public float lean, stretch, loose, clock;
    /** How much of the cord is laid already. */
    public float wound = 1;
    public float alpha = 1, shadow = 0.42f;
    /** How far a light edge stands out all round. */
    public float edge;
    /** Mixes every colour towards this one. */
    public int wash;
    public float washed;

    public Bend at(float x, float y, float k) {
        this.x = x; this.y = y; this.k = k;
        flip = false; phase = stride = lean = stretch = loose = clock = washed = edge = 0; wound = alpha = 1; shadow = 0.42f;
        return this;
    }

    /** Where a point of the drawing goes. */
    void put(float px, float py, float along, float[] out) {
        float u = px - 50, v = 96 - py;
        if (stride > 0) {
            if (v < 28) {
                float t = (28 - v) / 28, s = phase + (((int) Math.floor((px + 200) / 13)) % 2 == 0 ? 0 : 3.1416f);
                u += (float) Math.sin(s) * 10 * t * stride;
                v += Math.max(0, (float) Math.cos(s)) * 8 * t * stride;
            } else v += Math.abs((float) Math.sin(phase)) * 4 * stride;
        }
        u *= 1 - stretch * 0.6f;
        v *= 1 + stretch;
        u += lean * v;
        if (loose > 0) {
            u += (float) Math.sin(along * 0.10f + clock * 6) * loose * 16;
            v = v * (1 - loose * 0.85f) + (float) Math.sin(along * 0.07f + 1) * loose * 7;
        }
        out[0] = x + (flip ? -u : u) * k;
        out[1] = y - v * k;
    }
}
