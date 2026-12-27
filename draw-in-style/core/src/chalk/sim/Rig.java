package chalk.sim;

/** One creature's pieces in a pose. Each piece turns about its joint. */
public final class Rig implements Cloneable {
    public final Bones.Piece[] p; /** Turn of each piece, extra shift, stretch, and how much of it is left (0 gone). */ public float[] a, dx, dy, sy, left; /** Where each piece ended up: x, y, cos, sin. */ public float[] at; public float s = 1; public boolean flip; private final int[] order;
    public Rig(Bones b, String kind) { p = b.of(kind); int n = p.length; a = new float[n]; dx = new float[n]; dy = new float[n]; sy = new float[n]; left = new float[n]; at = new float[n * 4]; for (int i = 0; i < n; i++) { sy[i] = 1; left[i] = 1; } order = new int[n]; int k = 0; boolean[] did = new boolean[n]; while (k < n) for (int i = 0; i < n; i++) if (!did[i] && (p[i].parent < 0 || did[p[i].parent])) { did[i] = true; order[k++] = i; } }
    public Rig copy() { try { Rig r = (Rig) clone(); r.a = a.clone(); r.dx = dx.clone(); r.dy = dy.clone(); r.sy = sy.clone(); r.left = left.clone(); r.at = at.clone(); return r; } catch (CloneNotSupportedException e) { throw new RuntimeException(e); } }
    public int i(String n) { for (int i = 0; i < p.length; i++) if (p[i].name.equals(n)) return i; return -1; }
    public void set(String n, float v) { int i = i(n); if (i >= 0) a[i] = v; }
    /** Puts the body at x, y, turned by t. Angles turn the way they would for a creature that looks right. */
    public void solve(float x, float y, float t) {
        float f = flip ? -1 : 1; for (int q : order) { Bones.Piece b = p[q]; int o = q * 4; if (b.parent < 0) { at[o] = x + dx[q] * f; at[o + 1] = y + dy[q]; float g = t + a[q]; at[o + 2] = (float) Math.cos(g); at[o + 3] = (float) Math.sin(g); continue; }
            int u = b.parent * 4; float c = at[u + 2], n = at[u + 3], X = (b.ax + dx[q]) * s, Y = (b.ay + dy[q]) * sy[b.parent] * s; at[o] = at[u] + (X * c - Y * n) * f; at[o + 1] = at[u + 1] + X * n + Y * c; float ca = (float) Math.cos(a[q]), sa = (float) Math.sin(a[q]); at[o + 2] = c * ca - n * sa; at[o + 3] = n * ca + c * sa; }
    }
    /** A place in the world as this piece sees it. */
    public float lx(int q, float x, float y) { int o = q * 4; return ((x - at[o]) * (flip ? -1 : 1) * at[o + 2] + (y - at[o + 1]) * at[o + 3]) / s; }
    public float ly(int q, float x, float y) { int o = q * 4; return (-(x - at[o]) * (flip ? -1 : 1) * at[o + 3] + (y - at[o + 1]) * at[o + 2]) / s / sy[q]; }
    public float wx(int q, float x, float y) { int o = q * 4; return at[o] + (x * at[o + 2] - y * sy[q] * at[o + 3]) * s * (flip ? -1 : 1); }
    public float wy(int q, float x, float y) { int o = q * 4; return at[o + 1] + (x * at[o + 3] + y * sy[q] * at[o + 2]) * s; }
    /** Is a finger on this piece? */
    public boolean on(int q, float x, float y, float r) { if (left[q] <= 0) return false; Bones.Piece b = p[q]; float X = lx(q, x, y), Y = ly(q, x, y), m = .12f; r /= s; return X > b.x0 + m - r && X < b.x1 - m + r && Y > b.y0 + m - r && Y < b.y1 - m + r; }
}
