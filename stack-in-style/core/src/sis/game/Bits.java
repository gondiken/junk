package sis.game;

import sis.gfx.Draw;

/** Scraps of coloured paper: a few from a knock, a shower for a win. */
final class Bits {
    private static final int N = 260;
    private static final int[] COLOUR = {0xe0412f, 0xffc93c, 0x2b78c5, 0x2f9c6d, 0xf4ead2, 0xf2607d, 0x8f4fb0};
    private final float[] x = new float[N], y = new float[N], vx = new float[N], vy = new float[N], a = new float[N], w = new float[N], left = new float[N], size = new float[N], f = new float[N];
    private final int[] c = new int[N];
    private int next;
    private final java.util.Random r = new java.util.Random(3);

    /** Thrown from a point, in pixels; u is the size of the stage's measure. */
    void burst(float px, float py, float u, int n, float speed, boolean pale) {
        for (int i = 0; i < n; i++) {
            float d = r.nextFloat() * 6.283f, v = speed * u * (0.3f + 0.7f * r.nextFloat());
            add(px, py, (float) Math.cos(d) * v, (float) Math.sin(d) * v * 0.8f + speed * u * 0.45f, u * (0.035f + 0.04f * r.nextFloat()), pale && r.nextInt(3) > 0 ? 0xe9e1cc : COLOUR[r.nextInt(COLOUR.length)], 0.7f + 0.5f * r.nextFloat());
        }
    }
    void shower(float wide, float top, float u, int n) {
        for (int i = 0; i < n; i++) add(wide * r.nextFloat(), top + u * 3 * r.nextFloat(), u * (r.nextFloat() - 0.5f), -u * r.nextFloat() * 2, u * (0.07f + 0.06f * r.nextFloat()), COLOUR[r.nextInt(COLOUR.length)], 5);
    }
    private void add(float px, float py, float ux, float uy, float s, int col, float life) {
        int i = next; next = (next + 1) % N;
        x[i] = px; y[i] = py; vx[i] = ux; vy[i] = uy; size[i] = s; c[i] = col; left[i] = life; a[i] = r.nextFloat() * 6; w[i] = (r.nextFloat() - 0.5f) * 9; f[i] = r.nextFloat() * 6;
    }
    void draw(Draw d, float dt, float u) {
        for (int i = 0; i < N; i++) {
            if (left[i] <= 0) continue;
            left[i] -= dt; vy[i] -= 9 * u * dt; float k = 1 - Math.min(1, 2.6f * dt); vx[i] *= k; vy[i] = Math.max(vy[i], -2.4f * u); x[i] += (vx[i] + u * 0.35f * (float) Math.sin(f[i])) * dt; y[i] += vy[i] * dt; a[i] += w[i] * dt; f[i] += 5 * dt;
            float flat = (float) Math.cos(f[i]), cs = (float) Math.cos(a[i]) * size[i], sn = (float) Math.sin(a[i]) * size[i], ox = -sn * flat * 0.7f, oy = cs * flat * 0.7f;
            d.four(x[i] - cs - ox, y[i] - sn - oy, x[i] + cs - ox, y[i] + sn - oy, x[i] + cs + ox, y[i] + sn + oy, x[i] - cs + ox, y[i] - sn + oy, c[i], 0.72f + 0.4f * Math.abs(flat), Math.min(1, left[i] * 3));
        }
        d.flush();
    }
}
