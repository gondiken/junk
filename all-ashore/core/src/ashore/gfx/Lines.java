package ashore.gfx;

import java.util.Arrays;

/** Lines pulled with a brush or chalk, and letters: all in pixels, some behind things in the world. */
public final class Lines {
    static final int[] KIND = {3, 2, 4}; static final int F = 9;
    float[] v = new float[9 * 6 * 4096]; int n;
    private int buf = -1; private Gl owner;
    public float red = 1, green = 1, blue = 1, alpha = 1;
    private double seed = 1;
    /** How a line is pressed: 0 hardest in the middle, 1 less and less, 2 evenly, 3 evenly and only slightly less at the ends. */ public int press;
    /** Depth of what follows, as the graphics count it; -1 lies over everything. */
    public float depth = -1;

    public void clear() { n = 0; depth = -1; }
    public Lines ink(int rgb, float a) { red = (rgb >> 16 & 255) / 255f; green = (rgb >> 8 & 255) / 255f; blue = (rgb & 255) / 255f; alpha = a; return this; }
    /** The colour of what is painted at another place of the picture, 0 to 1 from the left and from below (only for wild lines). */
    public Lines from(float x, float y, float a) { red = -1 - x; green = y; blue = 0; alpha = a; return this; }
    /** The same seed draws the same wobble. */
    public Lines seed(double s) { seed = s * 1.618 + .5; return this; }
    private float r() { seed += 1; return V.hash(seed); }

    void corner(float x, float y, float z, float u, float w) { if (n + F > v.length) v = Arrays.copyOf(v, v.length * 2); v[n] = x; v[n + 1] = y; v[n + 2] = z; v[n + 3] = u; v[n + 4] = w; v[n + 5] = red; v[n + 6] = green; v[n + 7] = blue; v[n + 8] = alpha; n += F; }
    void four(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float z0, float z1, float u0, float u1, float w0, float w1) { corner(x0, y0, z0, u0, w0); corner(x1, y1, z0, u0, w1); corner(x2, y2, z1, u1, w1); corner(x0, y0, z0, u0, w0); corner(x2, y2, z1, u1, w1); corner(x3, y3, z1, u1, w0); }

    /** A line through m points (x, y, x, y...), pressed hardest in the middle unless even; z may hold a depth for each point. */
    public void line(float[] p, float[] z, int m, float width, float wobble, boolean even) {
        if (m < 2) return; int k = (int) (r() * 11.99f); float s0 = r() * 40, ax = 0, ay = 0, bx = 0, by = 0, px = 0, py = 0;
        for (int i = 0; i < m; i++) {
            int a = Math.max(0, i - 1), b = Math.min(m - 1, i + 1); float dx = p[b * 2] - p[a * 2], dy = p[b * 2 + 1] - p[a * 2 + 1], l = Math.max(1e-4f, V.hyp(dx, dy)); float t = i / (float) (m - 1);
            float w = width * (press == 1 ? V.clamp(1.15f - t, .1f, 1) : press == 2 ? 1 : even ? 1 : .35f + .65f * (float) Math.pow(Math.sin(Math.PI * V.clamp(t * .92f + .06f, 0, 1)), .6)) * (1 + .3f * (noise(s0 + t * 7) - .5f)) / 2, x = p[i * 2] + (noise(s0 + 9 + i * .31f) - .5f) * wobble * 2, y = p[i * 2 + 1] + (noise(s0 + 77 + i * .31f) - .5f) * wobble * 2;
            float cx = x - dy / l * w, cy = y + dx / l * w, ex = x + dy / l * w, ey = y - dx / l * w;
            if (i > 0) four(ax, ay, bx, by, ex, ey, cx, cy, z == null ? depth : z[i - 1], z == null ? depth : z[i], px, t * .92f + .04f, (k + .06f) / 12, (k + .94f) / 12);
            ax = cx; ay = cy; bx = ex; by = ey; px = t * .92f + .04f;
        }
    }
    public void line(float[] p, int m, float width, float wobble) { line(p, null, m, width, wobble, false); }
    private final float[] tmp = new float[400];
    public void straight(float x0, float y0, float x1, float y1, float width, float wobble) { int m = 9; for (int i = 0; i < m; i++) { float t = i / (float) (m - 1); tmp[i * 2] = x0 + (x1 - x0) * t; tmp[i * 2 + 1] = y0 + (y1 - y0) * t; } line(tmp, null, m, width, wobble, false); }
    /** Round and round: turns may be more than one. */
    public void ring(float x, float y, float rx, float ry, float from, float turns, float width, float wobble) { int m = Math.min(190, Math.max(8, (int) (Math.abs(turns) * 22))); float g = r() * .12f; for (int i = 0; i < m; i++) { float t = i / (float) (m - 1), a = from + t * turns * 6.2832f, q = 1 + g * V.sin(a * 2.3f + g * 50) + .05f * t; tmp[i * 2] = x + V.cos(a) * rx * q; tmp[i * 2 + 1] = y + V.sin(a) * ry * q; } line(tmp, null, m, width, wobble, turns > 1); }
    /** One broad dab. */
    public void dab(float x, float y, float an, float len, float width) { float c = V.cos(an) * len / 2, s = V.sin(an) * len / 2, b = (r() - .5f) * len * .12f; tmp[0] = x - c; tmp[1] = y - s; tmp[2] = x - c * .3f - s * b / len; tmp[3] = y - s * .3f + c * b / len; tmp[4] = x + c * .4f; tmp[5] = y + s * .4f; tmp[6] = x + c; tmp[7] = y + s; line(tmp, null, 4, width, 0, true); }
    /** Fills a field with broad strokes, a painted ground for letters. */
    public void field(float x, float y, float w, float h, double s) { seed(s); int m = Math.max(2, Math.round(h / Math.max(h / 6, 26))); float t = h / m; for (int k = 0; k < 2; k++) for (int i = 0; i < m; i++) { float o = (r() - .5f) * t * .5f, e = w * (.02f + .05f * r()); dab(x + w / 2 + (r() - .5f) * e, y + t * (i + .5f) + o, (r() - .5f) * .05f, w + e * (r() - .1f), t * 1.75f); } }
    static float noise(float x) { float i = (float) Math.floor(x), f = x - i; f = f * f * (3 - 2 * f); return V.hash(i * .731) * (1 - f) + V.hash((i + 1) * .731) * f; }

    int send(Gl g) { if (owner != g) { owner = g; buf = g.buffer(v, Math.max(F, n), true); } else g.update(buf, v, Math.max(F, n)); return buf; }
}
