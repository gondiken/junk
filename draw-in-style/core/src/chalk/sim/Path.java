package chalk.sim;

/** Something one can stand on: a stretch of ground, a ledge, or a line somebody drew. */
public final class Path {
    public static final int GROUND = 0, LEDGE = 1, LINE = 2, BLOCK = 3, NOTE = 4, MOVER = 5; public static final int WHITE = 0, PINK = 1, BLUE = 2, YELLOW = 3;
    public float[] x, y, s; public int n, kind, col, id; public boolean dead, mine; /** Being drawn at the moment. */ public boolean live; public float born; /** How wet, 0..1. */ public float[] wet;
    /** Movers and notes: where they rest, how they swing. */ public float hx, hy, ax, ay, every, at, sink; public float vx, vy; public boolean trod; /** How long a note has been right down with her on it. */ public float low; /** Trembles when just struck. */ public float ring;
    public Path(int kind, int col, float... p) { this.kind = kind; this.col = col; int m = p.length / 2; x = new float[Math.max(4, m)]; y = new float[x.length]; s = new float[x.length]; for (int i = 0; i < m; i++) add(p[i * 2], p[i * 2 + 1]); if (m > 0) { hx = x[0]; hy = y[0]; } }
    public void add(float a, float b) { if (n == x.length) { x = java.util.Arrays.copyOf(x, n * 2); y = java.util.Arrays.copyOf(y, n * 2); s = java.util.Arrays.copyOf(s, n * 2); if (wet != null) wet = java.util.Arrays.copyOf(wet, n * 2); } x[n] = a; y[n] = b; s[n] = n == 0 ? 0 : s[n - 1] + (float) Math.sqrt((a - x[n - 1]) * (a - x[n - 1]) + (b - y[n - 1]) * (b - y[n - 1])); n++; }
    public float len() { return n == 0 ? 0 : s[n - 1]; }
    public int seg(float t) { int lo = 0, hi = n - 2; while (lo < hi) { int m = (lo + hi + 1) / 2; if (s[m] <= t) lo = m; else hi = m - 1; } return Math.max(0, lo); }
    public float px(float t) { int i = seg(t); float l = s[i + 1] - s[i]; return l < 1e-6f ? x[i] : x[i] + (x[i + 1] - x[i]) * Math.max(0, Math.min(1, (t - s[i]) / l)); }
    public float py(float t) { int i = seg(t); float l = s[i + 1] - s[i]; return l < 1e-6f ? y[i] : y[i] + (y[i + 1] - y[i]) * Math.max(0, Math.min(1, (t - s[i]) / l)); }
    /** The way it runs at t, as a length-one step. */
    public float tx(float t) { int i = seg(t); float l = s[i + 1] - s[i]; return l < 1e-6f ? 1 : (x[i + 1] - x[i]) / l; }
    public float ty(float t) { int i = seg(t); float l = s[i + 1] - s[i]; return l < 1e-6f ? 0 : (y[i + 1] - y[i]) / l; }
    /** Steepness at t averaged over a little stretch. */
    /** A short spring throws the same way all along, however shaky it was drawn; a long one follows its curve. */
    public float even() { return len() < 3.2f ? 9 : .3f; }
    public float sx(float t, float r) { float a = Math.max(0, t - r), b = Math.min(len(), t + r); return (px(b) - px(a)) / Math.max(.001f, b - a); }
    public float sy(float t, float r) { float a = Math.max(0, t - r), b = Math.min(len(), t + r); return (py(b) - py(a)) / Math.max(.001f, b - a); }
    /** The nearest place on it; near holds how far that is. */
    public float near; public float nearest(float a, float b) { float best = 1e9f, at = 0; for (int i = 0; i + 1 < n; i++) { float dx = x[i + 1] - x[i], dy = y[i + 1] - y[i], l = dx * dx + dy * dy, t = l < 1e-9f ? 0 : Math.max(0, Math.min(1, ((a - x[i]) * dx + (b - y[i]) * dy) / l)), ex = x[i] + dx * t - a, ey = y[i] + dy * t - b, d = ex * ex + ey * ey; if (d < best) { best = d; at = s[i] + (s[i + 1] - s[i]) * t; } } near = (float) Math.sqrt(best); return at; }
    /** Where a step from a to b crosses it, or -1. from: 1 only from above, 0 either way. part holds how far along the step. */
    public float part; public float cross(float ax, float ay, float bx, float by, boolean above) {
        float best = 2, at = -1; for (int i = 0; i + 1 < n; i++) { float px = x[i], py = y[i], qx = x[i + 1], qy = y[i + 1]; if (Math.max(px, qx) < Math.min(ax, bx) - .001f || Math.min(px, qx) > Math.max(ax, bx) + .001f || Math.max(py, qy) < Math.min(ay, by) - .001f || Math.min(py, qy) > Math.max(ay, by) + .001f) continue; float dx = bx - ax, dy = by - ay, ex = qx - px, ey = qy - py, k = dx * ey - dy * ex; if (Math.abs(k) < 1e-9f) continue; float t = ((px - ax) * ey - (py - ay) * ex) / k, u = ((px - ax) * dy - (py - ay) * dx) / k; if (t < -1e-4f || t > 1.0001f || u < -1e-4f || u > 1.0001f || t >= best) continue; if (above) { float nx = -ey, ny = ex; if (ny < 0) { nx = -nx; ny = -ny; } if (dx * nx + dy * ny >= 0) continue; } best = t; at = s[i] + (s[i + 1] - s[i]) * u; }
        part = best; return at;
    }
    public void shift(float dx, float dy) { for (int i = 0; i < n; i++) { x[i] += dx; y[i] += dy; } }
    /** How far a swinging one will have moved in t seconds. */
    public float swing(float now, float t) { return kind != MOVER ? 0 : (float) (Math.sin((now + t + at) * 6.2831853f / every) - Math.sin((now + at) * 6.2831853f / every)); }
    /** How far a note that nobody stands on will have risen in t seconds. */
    public float lift(float t) { return kind != NOTE ? 0 : Math.min(hy - y[0], 1.2f * t); }
    public boolean walk() { return !dead && n > 1; }
}
