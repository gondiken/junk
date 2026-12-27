package chalk.gfx;

/** Chalk marks waiting to be drawn. Positions are in units of the board, y up; every mark is a ribbon that knows how wide it is and how far along it one is. */
public final class Ink {
    public static final int V = 12, PIECE = 16000; public static final int[] SIZES = {4, 4, 4};
    public float[] d; public int n; /* quads */ int[] buf, cnt; private float seed = 1;
    public Ink(int quads) { d = new float[quads * 4 * V]; }
    public void clear() { n = 0; }
    private void room() { if ((n + 1) * 4 * V > d.length) d = java.util.Arrays.copyOf(d, d.length * 2); }
    private int put(int o, float x, float y, float a, float l, float pr, float so, float hw, float r, float g, float b, float al) { d[o] = x; d[o + 1] = y; d[o + 2] = a; d[o + 3] = l; d[o + 4] = pr; d[o + 5] = so; d[o + 6] = hw; d[o + 7] = seed; d[o + 8] = r; d[o + 9] = g; d[o + 10] = b; d[o + 11] = al; return o + V; }
    // the mark being drawn
    private float r, g, b, al, press, soft, px, py, pw, len, nx, ny; private boolean first, joined;
    public Ink colour(int rgb, float alpha) { r = (rgb >> 16 & 255) / 255f; g = (rgb >> 8 & 255) / 255f; b = (rgb & 255) / 255f; al = alpha; return this; }
    public Ink colour(float r, float g, float b, float alpha) { this.r = r; this.g = g; this.b = b; al = alpha; return this; }
    public Ink press(float p, float s) { press = p; soft = s; return this; }
    /** Starts a mark; the seed keeps its small faults the same from picture to picture. */
    public void start(float x, float y, float w, float seed) { px = x; py = y; pw = w; this.seed = seed; len = 0; first = true; }
    /** On to the next point; w is the whole width there. */
    public void to(float x, float y, float w) {
        float dx = x - px, dy = y - py, l = (float) Math.sqrt(dx * dx + dy * dy); if (l < 1e-4f) return; float ax = -dy / l, ay = dx / l; if (first) { nx = ax; ny = ay; first = false; }
        // The corner is shared: the last edge leans half way into the new one.
        float mx = nx + ax, my = ny + ay, m = (float) Math.sqrt(mx * mx + my * my); if (m < .5f) { mx = ax; my = ay; } else { mx /= m; my /= m; if (len > 0) fix(mx, my); }
        room(); int o = n * 4 * V; float a = pw * .5f + .012f, c = w * .5f + .012f; if (len == 0) { mx = ax; my = ay; }
        o = put(o, px + mx * a, py + my * a, 1, len, press, soft, a, r, g, b, al); o = put(o, px - mx * a, py - my * a, -1, len, press, soft, a, r, g, b, al);
        o = put(o, x - ax * c, y - ay * c, -1, len + l, press, soft, c, r, g, b, al); put(o, x + ax * c, y + ay * c, 1, len + l, press, soft, c, r, g, b, al); n++; len += l; px = x; py = y; pw = w; nx = ax; ny = ay;
    }
    private void fix(float mx, float my) { int o = (n - 1) * 4 * V + 2 * V; float c = pw * .5f + .012f; d[o] = px - mx * c; d[o + 1] = py - my * c; d[o + V] = px + mx * c; d[o + V + 1] = py + my * c; }
    public void line(float x0, float y0, float x1, float y1, float w, float seed) { start(x0, y0, w * .7f, seed); float mx = (x0 + x1) / 2, my = (y0 + y1) / 2; to(mx, my, w); to(x1, y1, w * .7f); }
    /** Points as x, y, x, y ...; thin at the ends when tap is above 0. */
    public void path(float[] p, int k, float w, float tap, float seed) { start(p[0], p[1], w * (1 - .5f * tap), seed); for (int i = 1; i < k; i++) { float u = i / (float) (k - 1), e = Math.min(1, Math.min(u, 1 - u) * 6); to(p[i * 2], p[i * 2 + 1], w * (1 - .5f * tap * (1 - e))); } }
    /** A round patch. */
    public void dot(float x, float y, float r, float seed) { this.seed = seed; room(); int o = n * 4 * V; float q = r + .012f; o = put(o, x - q, y - q, -2, -1, press, soft, q, r0(), g, b, al); o = put(o, x + q, y - q, -2, -1, press, soft, q, r0(), g, b, al); o = put(o, x + q, y + q, -2, -1, press, soft, q, r0(), g, b, al); put(o, x - q, y + q, -2, -1, press, soft, q, r0(), g, b, al); disc(); n++; }
    private float r0() { return r; }
    /** Patches say where they are by corner: across holds -2 plus the corner, which the shader takes apart. */
    private void disc() { int o = n * 4 * V; float[][] c = {{-3, -1}, {-5, -1}, {-5, 1}, {-3, 1}}; for (int i = 0; i < 4; i++) { d[o + i * V + 2] = c[i][0] == -3 ? -11 : -9; d[o + i * V + 3] = c[i][1]; } }
    /** A flat four-cornered patch with a colour at each corner (cover included), all soft powder. */
    public void patch(float x0, float y0, float x1, float y1, float[] c, int i00, int i10, int i11, int i01) {
        room(); seed = 0; int o = n * 4 * V; int[] q = {i00, i10, i11, i01}; float[] X = {x0, x1, x1, x0}, Y = {y0, y0, y1, y1}; for (int i = 0; i < 4; i++) { int k = q[i]; o = put(o, X[i], Y[i], 0, 0, .5f, 2, 1, c[k], c[k + 1], c[k + 2], c[k + 3]); } n++;
    }
    /** Any four corners filled with the present colour. */
    public void quad(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, float seed) { this.seed = seed; room(); int o = n * 4 * V; o = put(o, ax, ay, 0, ax, press, soft, 1, r, g, b, al); o = put(o, bx, by, 0, bx, press, soft, 1, r, g, b, al); o = put(o, cx, cy, 0, cx, press, soft, 1, r, g, b, al); put(o, dx, dy, 0, dx, press, soft, 1, r, g, b, al); n++; }
    /** Fills a shape given as points with flat bands, so any outline will do. */
    public void fill(float[] p, int k, float seed) { float lo = 1e9f, hi = -1e9f; for (int i = 0; i < k; i++) { lo = Math.min(lo, p[i * 2 + 1]); hi = Math.max(hi, p[i * 2 + 1]); } int m = Math.max(8, Math.min(44, (int) ((hi - lo) / .022f))); float[] a = new float[2], b = new float[2]; float st = (hi - lo) / m; boolean ha = span(p, k, lo + st * .02f, a); for (int i = 0; i < m; i++) { float y0 = lo + i * st, y1 = y0 + st; boolean hb = span(p, k, i == m - 1 ? y1 - st * .02f : y1, b); if (ha && hb) quad(a[0], y0, a[1], y0, b[1], y1, b[0], y1, seed); float t = a[0]; a[0] = b[0]; a[1] = b[1]; ha = hb; } }
    private static boolean span(float[] p, int k, float y, float[] o) { float l = 1e9f, h = -1e9f; for (int i = 0, j = k - 1; i < k; j = i++) { float a = p[i * 2 + 1], b = p[j * 2 + 1]; if (a > y != b > y) { float x = p[i * 2] + (p[j * 2] - p[i * 2]) * (y - a) / (b - a); l = Math.min(l, x); h = Math.max(h, x); } } o[0] = l; o[1] = h; return h > l; }
}
