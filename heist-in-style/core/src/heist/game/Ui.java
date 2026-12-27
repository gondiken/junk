package heist.game;

import heist.gfx.*;

/** The dark edge of the film, windows of light in it, and touch places. */
final class Ui {
    static final int FILM = 0x0D1420, DIM = 0x7F93A6; static final int[] INKS = {Pen.RED, 0x8A1FC4, 0x04756B, 0x5A3415};
    final Pen p; float w, h, u, top, foot; private final float[] at = new float[4 * 96]; private final int[] id = new int[96]; private int n;
    Ui(Pen p) { this.p = p; }
    void size(float w, float h, float top, float foot) { this.w = w; this.h = h; u = Math.min(w / 1080f, h / 1800f); this.top = top; this.foot = foot; }
    void clear() { n = 0; }
    /** Keeps only the places from number k up to k + 9. */
    void clear0(int k) { int m = 0; for (int i = 0; i < n; i++) if (id[i] >= k && id[i] < k + 10) { id[m] = id[i]; System.arraycopy(at, i * 4, at, m * 4, 4); m++; } n = m; }
    void spot(int k, float x, float y, float w, float h) { if (n >= 96) return; int o = n * 4; at[o] = x; at[o + 1] = y; at[o + 2] = w; at[o + 3] = h; id[n++] = k; }
    /** The middle of a touch place, for checks; null if it is not there. */ float[] middle(int k) { for (int i = n - 1; i >= 0; i--) if (id[i] == k) return new float[]{at[i * 4] + at[i * 4 + 2] / 2, at[i * 4 + 1] + at[i * 4 + 3] / 2}; return null; }
    /** What lies under a finger, the topmost first, or -1. */
    int hit(float x, float y) { float near = 24 * u; for (int i = n - 1; i >= 0; i--) { int o = i * 4; if (x >= at[o] && y >= at[o + 1] && x < at[o] + at[o + 2] && y < at[o + 1] + at[o + 3]) return id[i]; } int best = -1; for (int i = n - 1; i >= 0; i--) { int o = i * 4; float dx = Math.max(at[o] - x, x - at[o] - at[o + 2]), dy = Math.max(at[o + 1] - y, y - at[o + 1] - at[o + 3]), d = Math.max(dx, dy); if (d < near) { near = d; best = id[i]; } } return best; }
    /** Dark film from y0 to y1, with windows: x, y, width, height each, side by side. */
    void band(float y0, float y1, float... win) {
        p.ink(FILM, 1); float x = 0; for (int i = 0; i + 3 < win.length; i += 4) { p.box(x, y0, win[i] - x, y1 - y0); p.box(win[i], y0, win[i + 2], win[i + 1] - y0); p.box(win[i], win[i + 1] + win[i + 3], win[i + 2], y1 - win[i + 1] - win[i + 3]); x = win[i] + win[i + 2]; } p.box(x, y0, w - x, y1 - y0);
    }
    /** Little holes along an edge of the film. */
    void holes(float y, float a) { p.ink(Pen.PALE, a); float g = 54 * u; for (float x = g * .4f; x < w; x += g) p.box(x, y, 26 * u, 13 * u); }
    void word(String s, float x, float y, float size, float align, int ink) { p.ink(ink, 1).text(s, x, y, size * u, align); }
    /** An arrow bent back. */
    void undo(float x, float y, float r, int ink, float a) { p.ink(ink, a); float[] q = new float[24]; for (int i = 0; i < 12; i++) { float t = 2.6f + i * .42f; q[i * 2] = x + r * V.cos(t); q[i * 2 + 1] = y + r * .85f * V.sin(t); } p.line(q, 12, 7 * u, 1, 3); p.head(q[4], q[5] + r * .2f, q[0], q[1] + r * .1f, r * .7f, 7 * u); }
    void star(float x, float y, float r, boolean full, int ink, float a) { p.ink(ink, a); float[] q = new float[22]; for (int i = 0; i < 11; i++) { double t = -Math.PI / 2 + i * Math.PI / 5; float k = i % 2 == 0 ? r : r * .45f; q[i * 2] = x + k * V.cos(t); q[i * 2 + 1] = y + k * V.sin(t); } if (full) for (int i = 0; i < 5; i++) { int e = i * 4, b = (e + 18) % 20; p.quad(q[b], q[b + 1], q[e], q[e + 1], q[e + 2], q[e + 3], x, y); } p.line(q, 11, r * .2f, 0, 1); }
}
