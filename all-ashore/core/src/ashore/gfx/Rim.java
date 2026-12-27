package ashore.gfx;

import java.util.ArrayList;
import java.util.List;

/** The outlines of shapes, traced from a small picture of them, and the rough lines a hand would draw along them. Places are counted in parts of 540 across. */
public final class Rim {
    /** One outline: x, y, x, y... going round. */
    public static final class Loop { public float[] p; public int n; /** Where the points are by now, which parts of a body each one goes with (three of them), and how much. */ public float[] now; int[] with; float[] much; }
    private final int w, h; private final float unit; private final int[] v; private final boolean[] seen;
    public Rim(int w, int h) { this.w = w; this.h = h; unit = 540f / w; v = new int[(w + 2) * (h + 2)]; seen = new boolean[(w + 2) * (h + 2)]; }

    private boolean in(int x, int y) { return v[y * (w + 2) + x] > 127 * 16; }
    /** All outlines in one channel, the picture's first row being the lowest. */
    public List<Loop> trace(byte[] pic, int channel) {
        int W = w + 2; java.util.Arrays.fill(v, 0); java.util.Arrays.fill(seen, false); boolean any = false;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int s = 0; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { int a = x + i, b = y + j; if (a < 0 || b < 0 || a >= w || b >= h) continue; s += (pic[(b * w + a) * 4 + channel] & 255) * (i == 0 ? 2 : 1) * (j == 0 ? 2 : 1); } v[(y + 1) * W + x + 1] = s; if (s > 127 * 16) any = true; }
        List<Loop> o = new ArrayList<Loop>(); if (!any) return o; float[] t = new float[4096];
        for (int y = 0; y < h + 1; y++) for (int x = 0; x < w + 1; x++) {     // starts where the line crosses the lower side of a cell
            if (seen[y * W + x] || in(x, y) == in(x + 1, y)) continue; int cx = x, cy = y, side = 0, n = 0, guard = 0;
            while (guard++ < 20000) {
                if (n + 2 > t.length) t = java.util.Arrays.copyOf(t, t.length * 2); cross(cx, cy, side, t, n); n += 2; if (side == 0) { if (seen[cy * W + cx]) break; seen[cy * W + cx] = true; }
                boolean a = in(cx, cy), b = in(cx + 1, cy), c = in(cx + 1, cy + 1), d = in(cx, cy + 1); boolean[] k = {a != b, b != c, c != d, d != a}; int out = -1; if (k[0] && k[1] && k[2] && k[3]) out = a ? 3 - side : new int[]{1, 0, 3, 2}[side]; else for (int i = 0; i < 4; i++) if (i != side && k[i]) out = i;
                if (out < 0) break; if (out == 0) { if (seen[cy * W + cx]) break; seen[cy * W + cx] = true; cy--; side = 2; } else if (out == 1) { cx++; side = 3; } else if (out == 2) { cy++; side = 0; } else { cx--; side = 1; } if (cx < 0 || cy < 0 || cx > w || cy > h) break;
            }
            if (n < 28) continue; Loop l = new Loop(); l.n = n / 2; l.p = new float[n]; for (int i = 0; i < l.n; i++) { l.p[i * 2] = (t[i * 2] - .5f) * unit; l.p[i * 2 + 1] = (h - t[i * 2 + 1] + .5f) * unit; } smooth(l); o.add(l);
        }
        return o;
    }
    /** A hand does not follow every corner. */
    private static void smooth(Loop l) { float[] a = l.p, b = new float[a.length]; for (int turn = 0; turn < 3; turn++) { for (int i = 0; i < l.n; i++) { int e = (i + l.n - 1) % l.n, d = (i + l.n - 2) % l.n, f = (i + 1) % l.n, g = (i + 2) % l.n; for (int k = 0; k < 2; k++) b[i * 2 + k] = a[i * 2 + k] * .3f + (a[e * 2 + k] + a[f * 2 + k]) * .22f + (a[d * 2 + k] + a[g * 2 + k]) * .13f; } float[] t = a; a = b; b = t; } l.p = a; }
    private void cross(int x, int y, int side, float[] o, int k) { int ax = side == 1 ? x + 1 : x, ay = side == 2 ? y + 1 : y, bx = side == 3 ? x : x + 1, by = side == 0 ? y : y + 1; int a = v[ay * (w + 2) + ax], b = v[by * (w + 2) + bx]; float f = a == b ? .5f : V.clamp((127 * 16 - a) / (float) (b - a), 0, 1); o[k] = ax + (bx - ax) * f; o[k + 1] = ay + (by - ay) * f; }

    /** Finds for every point the three nearest parts of bodies of its kind: a holds x, y for each, kinds what they are. */
    public static void fasten(Loop l, float[] a, int[] kinds, int n, int kind) {
        l.with = new int[l.n * 3]; l.much = new float[l.n * 3]; l.now = l.p.clone();
        for (int i = 0; i < l.n; i++) { float x = l.p[i * 2], y = l.p[i * 2 + 1], d0 = 1e9f, d1 = 1e9f, d2 = 1e9f; int a0 = -1, a1 = -1, a2 = -1; for (int j = 0; j < n; j++) { if (kinds[j] != kind) continue; float dx = a[j * 2] - x, dy = a[j * 2 + 1] - y, d = dx * dx + dy * dy; if (d < d0) { d2 = d1; a2 = a1; d1 = d0; a1 = a0; d0 = d; a0 = j; } else if (d < d1) { d2 = d1; a2 = a1; d1 = d; a1 = j; } else if (d < d2) { d2 = d; a2 = j; } }
            float w0 = 1 / (d0 + 20), w1 = a1 < 0 ? 0 : 1 / (d1 + 20), w2 = a2 < 0 ? 0 : 1 / (d2 + 20), s = w0 + w1 + w2; l.with[i * 3] = a0; l.with[i * 3 + 1] = a1; l.with[i * 3 + 2] = a2; l.much[i * 3] = w0 / s; l.much[i * 3 + 1] = w1 / s; l.much[i * 3 + 2] = w2 / s; }
    }
    /** Carries the points along: move holds how far each part has gone, or NaN where it is out of sight. */
    public static void carry(Loop l, float[] move) {
        for (int i = 0; i < l.n; i++) { float x = 0, y = 0, x0 = 0, y0 = 0, torn = 0; for (int k = 0; k < 3; k++) { int j = l.with[i * 3 + k]; if (j < 0) continue; float m = l.much[i * 3 + k]; x += move[j * 2] * m; y += move[j * 2 + 1] * m; if (k == 0) { x0 = move[j * 2]; y0 = move[j * 2 + 1]; } else if (m > .15f) torn = Math.max(torn, Math.abs(move[j * 2] - x0) + Math.abs(move[j * 2 + 1] - y0)); } if (torn > 16 || Math.abs(x) + Math.abs(y) > 70) x = Float.NaN; l.now[i * 2] = l.p[i * 2] + x; l.now[i * 2 + 1] = l.p[i * 2 + 1] + y; }
    }
    private static float r(int s, int k) { return V.hash(s * 3.77 + k * 17.31 + 5); }
    /** Pieces of line along the outlines; they overshoot, miss each other and leave gaps. scale: pixels for one part of 540. */
    public void draw(Lines l, List<Loop> loops, float scale, float width, int[] ink, int seed, float wobble, int passes, float gap, float grow) {
        float H = h * unit; int sd = seed * 131; float[] q = new float[256];
        for (Loop c : loops) for (int p = 0; p < passes; p++) {
            int i = (int) (r(sd, 1) * 13); sd += 7; float cxm = 0, cym = 0; if (grow != 0) { for (int j = 0; j < c.n; j++) { cxm += c.now[j * 2] / c.n; cym += c.now[j * 2 + 1] / c.n; } }
            while (i < c.n) {
                sd++; int L = Math.min(c.n - 1, 17 + (int) (46 * r(sd, 2))); boolean ok = r(sd, 3) > gap + .12f && L > 9; int m = 0; float jx = (r(sd, 4) + r(sd, 5) - 1) * (.7f + wobble * .5f), jy = (r(sd, 6) + r(sd, 7) - 1) * (.7f + wobble * .5f);
                if (ok) {
                    for (int j = -1; j <= L + 1; j++) { int a = Math.max(0, Math.min(L, j)), g = (i + a) % c.n, f = (i + Math.max(0, a - 2)) % c.n, e = (i + Math.min(L, a + 2)) % c.n; float x = c.now[g * 2], y = c.now[g * 2 + 1], tx = c.now[e * 2] - c.now[f * 2], ty = c.now[e * 2 + 1] - c.now[f * 2 + 1], tl = Math.max(.01f, V.hyp(tx, ty)); if (!(x > 4) || y < 4 || x > 536 || y > H - 4) { ok = false; break; }
                        if (j < 0) { x -= tx / tl * 10 * r(sd, 8); y -= ty / tl * 10 * r(sd, 8); } if (j > L) { x += tx / tl * 10 * r(sd, 9); y += ty / tl * 10 * r(sd, 9); }
                        if (grow != 0) { float ox = x - cxm, oy = y - cym, ol = Math.max(1, V.hyp(ox, oy)); x += ox / ol * grow; y += oy / ol * grow; }
                        float u = m * .13f + sd * 5.7f; x += (soft(u) - .5f) * 3.4f * wobble + jx; y += (soft(u + 71.3f) - .5f) * 3.4f * wobble + jy; q[m * 2] = x * scale; q[m * 2 + 1] = y * scale; m++; }
                    if (ok) { l.ink(ink[(int) (r(sd, 10) * ink.length * .999f)], 1).seed(sd); float fat = r(sd, 11); l.press = r(sd, 13) < .55f ? 1 : 0; float full = width * scale * (1.1f + 2.4f * fat * fat); l.line(q, m, full, 0); if (r(sd, 14) < .45f && m > 5) { int cut = (int) (m * (.25f + .3f * r(sd, 15))), far = m - cut; for (int e = 0; e < far * 2; e++) q[e] = q[e + cut / 2 * 2] + full * (.35f + .3f * r(sd, 16)); l.press = 0; l.line(q, far, full * .55f, 0); } l.press = 0; }
                }
                i += Math.max(4, (int) (L * (.6f + .55f * r(sd, 12))));
            }
        }
    }
    private static float soft(float x) { float i = (float) Math.floor(x), f = x - i; f = f * f * (3 - 2 * f); return V.hash(i * 1.13) * (1 - f) + V.hash((i + 1) * 1.13) * f; }
}
