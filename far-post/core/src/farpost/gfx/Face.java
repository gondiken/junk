package farpost.gfx;

import farpost.U;

/** What a face shows: a mood it slides into, blinking, and eyes that follow what matters. */
final class Face {
    static final int CALM = 0, KEEN = 1, STRAIN = 2, GLAD = 3, SHOUT = 4, SAD = 5, SHOCK = 6, CROSS = 7, SMILE = 8;
    /** For each: smile, mouth open, brows raised, brows tilted (up in the middle is worry), eyes narrowed. */
    private static final float[][] MOOD = {{0.25f, 0, 0.05f, 0.25f, 0}, {0, 0, -0.25f, -0.45f, 0.12f}, {-0.35f, 0.30f, -0.45f, -0.70f, 0.38f}, {1, 0.60f, 0.75f, 0.60f, 0.36f}, {0.75f, 1, 0.95f, 0.45f, 0.42f},
        {-0.75f, 0, 0.10f, 0.85f, 0.22f}, {-0.10f, 0.75f, 1, 0.45f, -0.12f}, {-0.60f, 0.12f, -0.50f, -0.90f, 0.22f}, {0.95f, 0, 0.45f, 0.45f, 0.10f}};
    int mood;
    /** Which way the eyes look, across and up, -1 to 1. */
    float lookX, lookY;
    /** For the shader: blink, smile, open, raise; tilt, eyes across, eyes up, how happy the closed eye bends. */
    final float[] out = new float[8];
    private final float[] v = MOOD[CALM].clone();
    private float next = 1, shut = 9, gx, gy, clock;

    /** No blink for a while, for a picture. */
    void awake() { next = 1; shut = 9; }

    void step(float dt, int seed, boolean snap) {
        float[] to = MOOD[mood];
        // A face changes at once, then settles.
        for (int i = 0; i < 5; i++) v[i] += (to[i] - v[i]) * (snap ? 1 : U.ease(i == 1 ? 13 : 10, dt));
        clock += dt; next -= dt; shut += dt;
        if (next < 0) { shut = 0; next = 1.4f + 3.6f * (0.5f + 0.5f * Acts.drift(clock * 3.7f, seed, 31, 1)); if (seed % 3 == (int) (clock * 7) % 3) next = 0.28f; }
        float b = shut < 0.06f ? shut / 0.06f : U.clamp(1 - (shut - 0.09f) / 0.11f, 0, 1);
        gx += (U.clamp(lookX, -1, 1) - gx) * (snap ? 1 : U.ease(24, dt)); gy += (U.clamp(lookY, -1, 1) - gy) * (snap ? 1 : U.ease(24, dt));
        float n = 0.03f * Acts.drift(clock, seed, 32, 2.3f);
        out[0] = U.clamp(Math.max(v[4], b), -0.2f, 0.93f); out[1] = v[0] + n; out[2] = Math.max(0, v[1] + (v[1] > 0.3f ? 0.12f * Acts.drift(clock, seed, 33, 7) : 0)); out[3] = v[2] + n;
        out[4] = v[3]; out[5] = gx; out[6] = gy; out[7] = U.clamp(v[0], 0, 1);
    }
}
