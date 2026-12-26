package rule.gfx;

/**
 * A piece of cloth: a grid of knots that pictures are tied into. Each knot is 0xAARRGGBB, where the alpha tells how it is made:
 * bare warp threads, flat cotton weave or wool pile; 0 is nothing at all.
 */
public final class Cloth {
    public static final int WARP = 0x50, FLAT = 0xA0, PILE = 0xFF;
    public final int w, h;
    public final int[] a;
    /** Clipping, for pictures that are only partly on view. */
    public int left, top, right, bottom;

    public Cloth(int w, int h) { this.w = w; this.h = h; a = new int[w * h]; all(); }
    public void all() { left = top = 0; right = w; bottom = h; }
    public void clip(int x, int y, int cw, int ch) { left = Math.max(0, x); top = Math.max(0, y); right = Math.min(w, x + cw); bottom = Math.min(h, y + ch); }

    public static int wool(int rgb) { return rgb | 0xFF000000; }
    public static int flat(int rgb) { return rgb & 0xFFFFFF | FLAT << 24; }
    public static int warp(int rgb) { return rgb & 0xFFFFFF | WARP << 24; }

    public void clear() { java.util.Arrays.fill(a, 0); }
    public void px(int x, int y, int c) { if (x >= left && y >= top && x < right && y < bottom) a[y * w + x] = c; }
    public void rect(int x, int y, int rw, int rh, int c) {
        int x0 = Math.max(left, x), x1 = Math.min(right, x + rw);
        for (int j = Math.max(top, y); j < Math.min(bottom, y + rh); j++) for (int i = x0, o = j * w + x0; i < x1; i++, o++) a[o] = c;
    }
    /** An outline one knot thick or more, inside the rectangle. */
    public void frame(int x, int y, int rw, int rh, int t, int c) {
        rect(x, y, rw, t, c); rect(x, y + rh - t, rw, t, c); rect(x, y, t, rh, c); rect(x + rw - t, y, t, rh, c);
    }
    public void diamond(int cx, int cy, int r, int c) { for (int j = -r; j <= r; j++) { int k = r - Math.abs(j); rect(cx - k, cy + j, 2 * k + 1, 1, c); } }
    public void line(int x0, int y0, int x1, int y1, int t, int c) {
        int n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= n; i++) rect(Math.round(x0 + (x1 - x0) * i / (float) n) - t / 2, Math.round(y0 + (y1 - y0) * i / (float) n) - t / 2, t, t, c);
    }

    public static int mix(int a, int b, float k) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= Math.max(0, Math.min(255, Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k))) << s;
        return r | a & 0xFF000000;
    }
    /** An order in which knots are tied, 0 to 1: from the bottom row up, a little uneven. */
    public static float order(int x, int y, int h) { return ((h - 1 - y) + ((x * 7 + y * 13) % 11) * 0.22f + ((x / 4 * 5 + y / 5 * 3) % 7) * 0.4f) / (h + 4.6f); }
}
