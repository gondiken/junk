package dive.gfx;

/** The brush: turns outlines and strokes into triangles with soft edges, in any scale and turn, and paints them in one go. */
public final class Pen {
    private static final String VERTEX = "attribute vec2 aAt; attribute vec4 aTwo; varying vec4 vC; uniform vec4 uSize;\n"
        + "void main() { vC = aTwo; gl_Position = vec4(aAt.x * uSize.x - 1.0, 1.0 - aAt.y * uSize.y, 0.0, 1.0); }";
    private static final String FRAGMENT = "precision mediump float; varying vec4 vC; void main() { gl_FragColor = vC; }";

    private final Gl gl;
    private final int program, uSize;
    private int[] data = new int[3 * 30000];
    private int n, w = 1, h = 1;
    /** From the picture's own units to pixels: x' = a x + c y + e, y' = b x + d y + f. */
    public float a = 1, b, c, d = 1, e, f;
    /** Everything is laid on this thin, 0 to 1. */
    public float alpha = 1;

    public Pen(Gl gl) {
        this.gl = gl;
        program = gl.program(VERTEX, FRAGMENT);
        uSize = gl.uniform(program, "uSize");
    }

    public void size(int w, int h) {
        this.w = w;
        this.h = h;
    }

    public void flush() {
        if (n == 0) return;
        gl.use(program);
        gl.set4(uSize, 2f / w, 2f / h, 0, 0);
        gl.paint(data, n / 3);
        n = 0;
    }

    // ---- Where things go -------------------------------------------------------------------------------------------------

    private final float[] kept = new float[6 * 24];
    private int depth;

    public void push() {
        float[] k = kept;
        int o = depth++ * 6;
        k[o] = a; k[o + 1] = b; k[o + 2] = c; k[o + 3] = d; k[o + 4] = e; k[o + 5] = f;
    }

    public void pop() {
        float[] k = kept;
        int o = --depth * 6;
        a = k[o]; b = k[o + 1]; c = k[o + 2]; d = k[o + 3]; e = k[o + 4]; f = k[o + 5];
    }

    public void plain() {
        a = d = 1;
        b = c = e = f = 0;
    }

    public void move(float x, float y) {
        e += a * x + c * y;
        f += b * x + d * y;
    }

    public void scale(float x, float y) {
        a *= x;
        b *= x;
        c *= y;
        d *= y;
    }

    /** Turns from x towards y. */
    public void turn(float r) {
        float k = (float) Math.cos(r), s = (float) Math.sin(r), p = a * k + c * s, q = b * k + d * s;
        c = c * k - a * s;
        d = d * k - b * s;
        a = p;
        b = q;
    }

    public float toX(float x, float y) { return a * x + c * y + e; }
    public float toY(float x, float y) { return b * x + d * y + f; }
    /** Pixels to a unit. */
    public float unit() { return (float) Math.sqrt(Math.abs(a * d - b * c)); }

    // ---- Triangles -------------------------------------------------------------------------------------------------------

    private void need(int corners) {
        if (n + corners * 3 > data.length) data = java.util.Arrays.copyOf(data, Math.max(data.length * 2, n + corners * 3));
    }

    private void corner(float x, float y, int col) {
        int[] v = data;
        v[n] = Float.floatToRawIntBits(x);
        v[n + 1] = Float.floatToRawIntBits(y);
        v[n + 2] = col;
        n += 3;
    }

    /** ARGB to ABGR with alpha multiplied in. */
    private int ink(int argb, float k) {
        float q = (argb >>> 24) / 255f * alpha * k;
        if (q <= 0) return 0;
        if (q > 1) q = 1;
        int r = (int) ((argb >> 16 & 255) * q + 0.5f), g = (int) ((argb >> 8 & 255) * q + 0.5f), l = (int) ((argb & 255) * q + 0.5f);
        return (int) (q * 255 + 0.5f) << 24 | l << 16 | g << 8 | r;
    }

    // ---- Shapes ----------------------------------------------------------------------------------------------------------

    private static final int MOST = 512;
    private final float[] lx = new float[MOST], ly = new float[MOST], rx = new float[MOST], ry = new float[MOST];
    private final float[] ox = new float[MOST * 2 + 4], oy = new float[MOST * 2 + 4], nx = new float[MOST * 2 + 4], ny = new float[MOST * 2 + 4];

    /** The outline in ox, oy: finds the outward directions and lays a soft rim one pixel wide. Leaves the solid edge half a pixel in. */
    private void rim(int m, int ink) {
        float area = 0;
        for (int i = 0, j = m - 1; i < m; j = i++) area += ox[j] * oy[i] - ox[i] * oy[j];
        float s = area > 0 ? 1 : -1;
        for (int i = 0; i < m; i++) {
            int p = i == 0 ? m - 1 : i - 1, q = i == m - 1 ? 0 : i + 1;
            float ax = ox[i] - ox[p], ay = oy[i] - oy[p], bx = ox[q] - ox[i], by = oy[q] - oy[i];
            float al = (float) Math.sqrt(ax * ax + ay * ay), bl = (float) Math.sqrt(bx * bx + by * by);
            if (al > 1e-4f) { ax /= al; ay /= al; } else { ax = ay = 0; }
            if (bl > 1e-4f) { bx /= bl; by /= bl; } else { bx = by = 0; }
            float x = ay + by, y = -(ax + bx), l = x * x + y * y;
            // Long points are cut short, as a brush does.
            float k = l < 1e-4f ? 0 : Math.min(2 / l, 1.4f / (float) Math.sqrt(l)) * s * 0.5f;
            nx[i] = x * k;
            ny[i] = y * k;
        }
        need(m * 6);
        for (int i = 0, j = m - 1; i < m; j = i++) {
            float x0 = ox[j] - nx[j], y0 = oy[j] - ny[j], x1 = ox[i] - nx[i], y1 = oy[i] - ny[i];
            float x2 = ox[i] + nx[i], y2 = oy[i] + ny[i], x3 = ox[j] + nx[j], y3 = oy[j] + ny[j];
            corner(x0, y0, ink); corner(x1, y1, ink); corner(x2, y2, 0);
            corner(x0, y0, ink); corner(x2, y2, 0); corner(x3, y3, 0);
        }
    }

    private boolean away(int m) {
        float x0 = 1e9f, y0 = 1e9f, x1 = -1e9f, y1 = -1e9f;
        for (int i = 0; i < m; i++) {
            x0 = Math.min(x0, ox[i]); x1 = Math.max(x1, ox[i]);
            y0 = Math.min(y0, oy[i]); y1 = Math.max(y1, oy[i]);
        }
        return x1 < -2 || y1 < -2 || x0 > w + 2 || y0 > h + 2;
    }

    /** A shape between two sides, given from one end to the other. */
    public void strip(float[] ax, float[] ay, float[] bx, float[] by, int m, int col) {
        int q = m * 2;
        for (int i = 0; i < m; i++) {
            ox[i] = toX(ax[i], ay[i]);
            oy[i] = toY(ax[i], ay[i]);
            ox[q - 1 - i] = toX(bx[i], by[i]);
            oy[q - 1 - i] = toY(bx[i], by[i]);
        }
        if (away(q)) return;
        int ink = ink(col, 1);
        rim(q, ink);
        need(m * 6);
        for (int i = 1; i < m; i++) {
            int p = i - 1, u = q - 1 - i, v = q - i;
            float x0 = ox[p] - nx[p], y0 = oy[p] - ny[p], x1 = ox[i] - nx[i], y1 = oy[i] - ny[i];
            float x2 = ox[u] - nx[u], y2 = oy[u] - ny[u], x3 = ox[v] - nx[v], y3 = oy[v] - ny[v];
            corner(x0, y0, ink); corner(x1, y1, ink); corner(x2, y2, ink);
            corner(x0, y0, ink); corner(x2, y2, ink); corner(x3, y3, ink);
        }
    }

    /** A closed shape every part of whose edge can be seen from (cx, cy). */
    public void fan(float cx, float cy, float[] x, float[] y, int m, int col) {
        for (int i = 0; i < m; i++) {
            ox[i] = toX(x[i], y[i]);
            oy[i] = toY(x[i], y[i]);
        }
        if (away(m)) return;
        int ink = ink(col, 1);
        rim(m, ink);
        need(m * 3);
        float mx = toX(cx, cy), my = toY(cx, cy);
        for (int i = 0, j = m - 1; i < m; j = i++) {
            corner(mx, my, ink);
            corner(ox[j] - nx[j], oy[j] - ny[j], ink);
            corner(ox[i] - nx[i], oy[i] - ny[i], ink);
        }
    }

    /** Points x0, y0, x1, y1... of a closed shape, rounded between the points when smooth. */
    public void shape(float cx, float cy, float[] xy, boolean smooth, int col) {
        int m = smooth ? round(xy, xy.length / 2, true) : flat(xy);
        fan(cx, cy, lx, ly, m, col);
    }

    private int flat(float[] xy) {
        int m = xy.length / 2;
        for (int i = 0; i < m; i++) {
            lx[i] = xy[i * 2];
            ly[i] = xy[i * 2 + 1];
        }
        return m;
    }

    /** A soft curve through points into lx, ly. */
    private int round(float[] xy, int m, boolean closed) {
        int k = 0, each = m > 40 ? 2 : 4, last = closed ? m : m - 1;
        for (int i = 0; i < last; i++) {
            int p = closed ? (i + m - 1) % m : Math.max(0, i - 1), q = closed ? (i + 1) % m : i + 1, r = closed ? (i + 2) % m : Math.min(m - 1, i + 2);
            for (int j = 0; j < each; j++) {
                float t = j / (float) each;
                lx[k] = curve(xy[p * 2], xy[i * 2], xy[q * 2], xy[r * 2], t);
                ly[k++] = curve(xy[p * 2 + 1], xy[i * 2 + 1], xy[q * 2 + 1], xy[r * 2 + 1], t);
            }
        }
        if (!closed) {
            lx[k] = xy[m * 2 - 2];
            ly[k++] = xy[m * 2 - 1];
        }
        return k;
    }

    public static float curve(float p, float a, float b, float q, float t) {
        return a + 0.5f * t * (b - p + t * (2 * p - 5 * a + 4 * b - q + t * (3 * (a - b) + q - p)));
    }

    private final float[] sx = new float[MOST], sy = new float[MOST];

    /** One stroke of the brush along points; wide at `from`, `mid` and `to` of its length, in units. */
    public void stroke(float[] xy, int m, boolean smooth, float from, float mid, float to, int col) {
        int k = smooth ? round(xy, m, false) : m;
        if (smooth) {
            System.arraycopy(lx, 0, sx, 0, k);
            System.arraycopy(ly, 0, sy, 0, k);
        } else for (int i = 0; i < m; i++) {
            sx[i] = xy[i * 2];
            sy[i] = xy[i * 2 + 1];
        }
        along(sx, sy, k, from, mid, to, col);
    }

    public void stroke(float[] xy, float from, float mid, float to, int col) { stroke(xy, xy.length / 2, true, from, mid, to, col); }

    /** Lines thinner than a pixel are painted a pixel wide, but fainter. */
    public void along(float[] x, float[] y, int k, float from, float mid, float to, int col) {
        float u = unit(), least = 1.1f / Math.max(1e-3f, u), was = alpha, top = Math.max(from, Math.max(mid, to));
        if (top < least) {
            float q = least / Math.max(1e-6f, top);
            alpha *= Math.max(0.25f, 1 / q);
            from *= q;
            mid *= q;
            to *= q;
        }
        for (int i = 0; i < k; i++) {
            int p = Math.max(0, i - 1), q = Math.min(k - 1, i + 1);
            float dx = x[q] - x[p], dy = y[q] - y[p], l = (float) Math.sqrt(dx * dx + dy * dy);
            if (l < 1e-6f) l = 1;
            float t = i / (float) (k - 1), v = t < 0.5f ? from + (mid - from) * ease(t * 2) : mid + (to - mid) * ease(t * 2 - 1);
            v *= 0.5f;
            lx[i] = x[i] + dy / l * v;
            ly[i] = y[i] - dx / l * v;
            rx[i] = x[i] - dy / l * v;
            ry[i] = y[i] + dx / l * v;
        }
        strip(lx, ly, rx, ry, k, col);
        alpha = was;
    }

    private static float ease(float t) { return t * (2 - t); }

    private final float[] two = new float[4];

    public void line(float x0, float y0, float x1, float y1, float wide, int col) {
        two[0] = x0;
        two[1] = y0;
        two[2] = x1;
        two[3] = y1;
        stroke(two, 2, false, wide, wide, wide, col);
    }

    public void box(float x0, float y0, float x1, float y1, int col) {
        lx[0] = x0; ly[0] = y0; rx[0] = x0; ry[0] = y1;
        lx[1] = x1; ly[1] = y0; rx[1] = x1; ry[1] = y1;
        strip(lx, ly, rx, ry, 2, col);
    }

    public void oval(float x, float y, float hw, float hh, int col) {
        int m = Math.max(10, Math.min(72, (int) (Math.sqrt(Math.max(hw, hh) * unit()) * 4.5f)));
        for (int i = 0; i < m; i++) {
            double t = i * Math.PI * 2 / m;
            lx[i] = x + hw * (float) Math.cos(t);
            ly[i] = y + hh * (float) Math.sin(t);
        }
        fan(x, y, lx, ly, m, col);
    }

    public void dot(float x, float y, float r, int col) { oval(x, y, r, r, col); }

    /** Part of a ring, from one angle to another. */
    public void arc(float x, float y, float hw, float hh, double from, double to, float wide, int col) {
        int m = Math.max(6, Math.min(90, (int) (Math.sqrt(Math.max(hw, hh) * unit()) * 5 * Math.abs(to - from) / 6.28) + 4));
        for (int i = 0; i < m; i++) {
            double t = from + (to - from) * i / (m - 1);
            sx[i] = x + hw * (float) Math.cos(t);
            sy[i] = y + hh * (float) Math.sin(t);
        }
        along(sx, sy, m, wide, wide, wide, col);
    }

    public void ring(float x, float y, float r, float wide, int col) { arc(x, y, r, r, 0, Math.PI * 2, wide, col); }

    /** A leaf from (x, y) pointing along `turn`. */
    public void leaf(float x, float y, float turn, float long_, float wide, int col) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        int m = 9;
        for (int i = 0; i < m; i++) {
            float t = i / (float) (m - 1), v = wide * 0.5f * (float) Math.pow(Math.sin(Math.PI * Math.pow(t, 0.8)), 0.85), u = t * long_;
            lx[i] = x + c * u - s * v;
            ly[i] = y + s * u + c * v;
            rx[i] = x + c * u + s * v;
            ry[i] = y + s * u - c * v;
        }
        strip(lx, ly, rx, ry, m, col);
    }
}
