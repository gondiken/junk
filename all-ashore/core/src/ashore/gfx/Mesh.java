package ashore.gfx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/** Builds things out of boxes, pipes and bent sheets. Each piece may hang on one bone or between two. */
public final class Mesh {
    private float[] v = new float[4096]; private int nv;            // x y z, normal, material, bone or two bones, share of the first
    private int[] t = new int[4096]; private int nt;                // three corners
    private float[] dir = new float[4096];                          // for each triangle: stroke direction, thickness of the strokes over it
    private static final int K = 9;
    public int mat = Mat.PLANK, bone; private float share = 1; public float fine = 1, dense = 1; public boolean lines = true;
    private boolean[] line = new boolean[1024];
    /** Everything added is turned and moved by this first. */
    public float[] turn = V.id3(); public float ox, oy, oz;
    private final float[] q = new float[3], w = new float[3];

    public Mesh at(float x, float y, float z) { ox = x; oy = y; oz = z; turn = V.id3(); return this; }
    public Mesh at(float x, float y, float z, float yaw, float pitch, float roll) { ox = x; oy = y; oz = z; turn = V.euler(yaw, pitch, roll); return this; }
    public Mesh of(int m) { mat = m; return this; }
    public Mesh on(int b) { bone = b; share = 1; return this; }
    /** Hangs on a chain of bones: 2.5 is halfway between bones 2 and 3. */
    public Mesh along(float b) { int a = (int) b; float f = b - a; if (f < .02f) return on(a); bone = a + (a + 1) * 64; share = 1 - f; return this; }
    /** For a pipe: the place of each ring on the chain. */
    public float[] rings;
    public int size() { return nt / 3; }

    private float dent, dents = 1;
    /** Everything round that is added from now on is dented: how deep, and how many dents to a metre. */
    public Mesh bump(float deep, float many) { dent = deep; dents = many; return this; }
    private static float lump(float x, float y, float z) { float i = (float) Math.floor(x), j = (float) Math.floor(y), k = (float) Math.floor(z), u = x - i, v = y - j, w = z - k; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); w = w * w * (3 - 2 * w); float o = 0; for (int a = 0; a < 8; a++) o += V.hash((i + (a & 1)) * 1.37 + (j + (a >> 1 & 1)) * 7.91 + (k + (a >> 2)) * 3.33) * ((a & 1) == 0 ? 1 - u : u) * ((a >> 1 & 1) == 0 ? 1 - v : v) * ((a >> 2) == 0 ? 1 - w : w); return o - .5f; }
    public int vert(float x, float y, float z, float nx, float ny, float nz) {
        if (dent > 0) { float l = Math.max(1e-5f, V.len(nx, ny, nz)), a = x * dents, b = y * dents, c = z * dents, e = .25f, d = lump(a, b, c), g = dent * dents / e; nx /= l; ny /= l; nz /= l; float gx = (lump(a + e, b, c) - d) * g, gy = (lump(a, b + e, c) - d) * g, gz = (lump(a, b, c + e) - d) * g, t = gx * nx + gy * ny + gz * nz; x += nx * d * dent * 2; y += ny * d * dent * 2; z += nz * d * dent * 2; nx -= 2 * (gx - nx * t); ny -= 2 * (gy - ny * t); nz -= 2 * (gz - nz * t); }
        if (nv + K > v.length) v = Arrays.copyOf(v, v.length * 2);
        V.app(turn, x, y, z, q, 0); V.app(turn, nx, ny, nz, w, 0); V.unit(w, 0);
        v[nv] = q[0] + ox; v[nv + 1] = q[1] + oy; v[nv + 2] = q[2] + oz; v[nv + 3] = w[0]; v[nv + 4] = w[1]; v[nv + 5] = w[2]; v[nv + 6] = mat; v[nv + 7] = bone; v[nv + 8] = share; nv += K; return nv / K - 1;
    }
    /** Everything of another mesh, turned and moved the way this one is now. */
    public Mesh add(Mesh o) { int first = nv / K; int keep = mat; float d = dent; dent = 0; for (int i = 0; i < o.nv; i += K) { mat = (int) o.v[i + 6]; vert(o.v[i], o.v[i + 1], o.v[i + 2], o.v[i + 3], o.v[i + 4], o.v[i + 5]); } for (int i = 0; i < o.nt; i += 3) tri(first + o.t[i], first + o.t[i + 1], first + o.t[i + 2], 1, 0, 0); mat = keep; dent = d; return this; }
    /** Breaks its back: everything sinks the more the farther it is from z0. */
    public Mesh fold(float z0, float fall) { for (int i = 0; i < nv; i += K) v[i + 1] -= Math.abs(v[i + 2] - z0) * fall; return this; }
    /** d: which way strokes run on it, before turning. */
    public void tri(int a, int b, int c, float dx, float dy, float dz) {
        if (nt + 3 > t.length) t = Arrays.copyOf(t, t.length * 2);
        int k = nt / 3; if ((k + 1) * 5 > dir.length) dir = Arrays.copyOf(dir, dir.length * 2); if (k >= line.length) line = Arrays.copyOf(line, line.length * 2);
        V.app(turn, dx, dy, dz, q, 0); dir[k * 5] = q[0]; dir[k * 5 + 1] = q[1]; dir[k * 5 + 2] = q[2]; dir[k * 5 + 3] = fine; dir[k * 5 + 4] = dense; line[k] = lines; t[nt] = a; t[nt + 1] = b; t[nt + 2] = c; nt += 3;
    }
    public void quad(float[] a, float[] b, float[] c, float[] d, float dx, float dy, float dz) {
        float[] e = {b[0] - a[0], b[1] - a[1], b[2] - a[2]}, f = {d[0] - a[0], d[1] - a[1], d[2] - a[2]}, n = new float[3]; V.cross(e, 0, f, 0, n, 0);
        int i = vert(a[0], a[1], a[2], n[0], n[1], n[2]); vert(b[0], b[1], b[2], n[0], n[1], n[2]); vert(c[0], c[1], c[2], n[0], n[1], n[2]); vert(d[0], d[1], d[2], n[0], n[1], n[2]); tri(i, i + 1, i + 2, dx, dy, dz); tri(i, i + 2, i + 3, dx, dy, dz);
    }
    private static float[] f(float x, float y, float z) { return new float[]{x, y, z}; }

    /** A box round its middle, w wide, h high, d deep; strokes run along the longest side of each face. */
    public Mesh box(float x, float y, float z, float w, float h, float d) {
        float a = w / 2, b = h / 2, c = d / 2; float[][] p = new float[8][]; for (int i = 0; i < 8; i++) p[i] = f(x + ((i & 1) == 0 ? -a : a), y + ((i & 2) == 0 ? -b : b), z + ((i & 4) == 0 ? -c : c));
        float lx = w >= d ? 1 : 0, lz = 1 - lx; quad(p[2], p[6], p[7], p[3], lx, 0, lz); quad(p[0], p[1], p[5], p[4], lx, 0, lz);
        float fx = w >= h ? 1 : 0, fz = d >= h ? 1 : 0; quad(p[0], p[2], p[3], p[1], fx, 1 - fx, 0); quad(p[4], p[5], p[7], p[6], fx, 1 - fx, 0); quad(p[0], p[4], p[6], p[2], 0, 1 - fz, fz); quad(p[1], p[3], p[7], p[5], 0, 1 - fz, fz); return this;
    }
    /** A pipe along points (x, y, z, x, y, z...) with a radius for each; closed at the ends. squash flattens it. */
    public Mesh pipe(float[] c, float[] r, int sides, float squash) {
        int k = c.length / 3; if (k > 2 && k < 10 && r.length == k) { int m = (k - 1) * 4 + 1; float[] a = new float[m * 3], b = new float[m], g = rings == null ? null : new float[m]; for (int i = 0; i < m; i++) { int j = Math.min(k - 2, i / 4); float t = i / 4f - j; for (int q = 0; q < 3; q++) a[i * 3 + q] = curve(c, 3, q, j, t, k); b[i] = curve(r, 1, 0, j, t, k); if (g != null) g[i] = rings[Math.min(j, rings.length - 1)] * (1 - t) + rings[Math.min(j + 1, rings.length - 1)] * t; } float[] old = rings; rings = g; tube(a, b, Math.max(sides, sides < 6 ? 6 : 10), squash); rings = old; return this; }
        return tube(c, r, sides, squash);
    }
    /** A smooth way through points that never swings past them. */
    private static float curve(float[] p, int step, int o, int j, float t, int k) { float a = p[j * step + o], b = p[(j + 1) * step + o], d = b - a, l = j == 0 ? d : p[j * step + o] - p[(j - 1) * step + o], n = j + 2 >= k ? d : p[(j + 2) * step + o] - b, m0 = l * d <= 0 ? 0 : 2 * l * d / (l + d), m1 = n * d <= 0 ? 0 : 2 * n * d / (n + d); if (j == 0) m0 = (3 * d - m1) / 2; if (j + 2 >= k) m1 = (3 * d - m0) / 2; float t2 = t * t, t3 = t2 * t; return a * (2 * t3 - 3 * t2 + 1) + m0 * (t3 - 2 * t2 + t) + b * (3 * t2 - 2 * t3) + m1 * (t3 - t2); }
    private Mesh tube(float[] c, float[] r, int sides, float squash) {
        int m = c.length / 3; float[] d = new float[3], u = {0, 0, 0}, n = new float[3], old = null; int first = nv / K;
        for (int i = 0; i < m; i++) {
            int a = Math.max(0, i - 1), b = Math.min(m - 1, i + 1); for (int k = 0; k < 3; k++) d[k] = c[b * 3 + k] - c[a * 3 + k]; V.unit(d, 0);
            if (old == null) { float[] h = Math.abs(d[1]) > .9f ? f(1, 0, 0) : f(0, 1, 0); V.cross(h, 0, d, 0, u, 0); V.unit(u, 0); }
            else { float g = V.dot(old, 0, d, 0); for (int k = 0; k < 3; k++) u[k] = old[k] - d[k] * g; V.unit(u, 0); }
            old = u.clone(); V.cross(d, 0, u, 0, n, 0); float rr = r[Math.min(i, r.length - 1)]; if (rings != null) along(rings[Math.min(i, rings.length - 1)]);
            for (int j = 0; j < sides; j++) { double an = j * 2 * Math.PI / sides; float cs = V.cos(an), sn = V.sin(an); float x = u[0] * cs + n[0] * sn * squash, y = u[1] * cs + n[1] * sn * squash, z = u[2] * cs + n[2] * sn * squash; vert(c[i * 3] + x * rr, c[i * 3 + 1] + y * rr, c[i * 3 + 2] + z * rr, u[0] * cs * squash + n[0] * sn, u[1] * cs * squash + n[1] * sn, u[2] * cs * squash + n[2] * sn); }
            if (i > 0) for (int j = 0; j < sides; j++) { int o = first + (i - 1) * sides, k = (j + 1) % sides; tri(o + j, o + k, o + sides + k, d[0], d[1], d[2]); tri(o + j, o + sides + k, o + sides + j, d[0], d[1], d[2]); }
        }
        for (int e = 0; e < 2; e++) { int o = first + (e == 0 ? 0 : (m - 1) * sides), i = e == 0 ? 0 : m - 1; float s = e == 0 ? -1 : 1; if (r[Math.min(i, r.length - 1)] < .01f) continue; if (rings != null) along(rings[Math.min(i, rings.length - 1)]); int k = vert(c[i * 3], c[i * 3 + 1], c[i * 3 + 2], d[0] * s, d[1] * s, d[2] * s); for (int j = 0; j < sides; j++) { int g = (j + 1) % sides; if (e == 0) tri(k, o + g, o + j, u[0], u[1], u[2]); else tri(k, o + j, o + g, u[0], u[1], u[2]); } }
        return this;
    }
    public Mesh pipe(float r, int sides, float... c) { return pipe(c, new float[]{r}, sides, 1); }
    /** A straight rod that may get thinner. */
    public Mesh rod(float x0, float y0, float z0, float x1, float y1, float z1, float r0, float r1, int sides) { return pipe(new float[]{x0, y0, z0, x1, y1, z1}, new float[]{r0, r1}, sides, 1); }
    public Mesh ball(float x, float y, float z, float rx, float ry, float rz, int n) { return ball(x, y, z, rx, ry, rz, n, 0, 1); }
    /** Part of a ball: from a to b of the way from its lowest to its highest point. */
    public Mesh ball(float x, float y, float z, float rx, float ry, float rz, int n, float a, float b) {
        int m = n, k = n + n / 2, first = nv / K;
        for (int i = 0; i <= m; i++) { double p = Math.PI * (a + (b - a) * i / m); float sy = -V.cos(p), r = V.sin(p); for (int j = 0; j <= k; j++) { double q = j * 2 * Math.PI / k; float cx = V.cos(q) * r, cz = V.sin(q) * r; vert(x + cx * rx, y + sy * ry, z + cz * rz, cx / rx, sy / ry, cz / rz); if (i > 0 && j > 0) { int o = first + (i - 1) * (k + 1) + j - 1; float dx = -V.sin(q), dz = V.cos(q); tri(o, o + k + 1, o + k + 2, dx, .4f, dz); tri(o, o + k + 2, o + 1, dx, .4f, dz); } } }
        return this;
    }
    /** A sheet over a grid of points: p[row][column] = {x, y, z}; strokes run along the columns' direction when along is true. */
    public Mesh sheet(float[][][] p, boolean along) {
        int m = p.length, k = p[0].length, first = nv / K; float[] a = new float[3], b = new float[3], n = new float[3];
        for (int i = 0; i < m; i++) for (int j = 0; j < k; j++) { if (rings != null) along(rings[Math.min(i, rings.length - 1)]); float[] u0 = p[Math.max(0, i - 1)][j], u1 = p[Math.min(m - 1, i + 1)][j], w0 = p[i][Math.max(0, j - 1)], w1 = p[i][Math.min(k - 1, j + 1)]; for (int c = 0; c < 3; c++) { a[c] = u1[c] - u0[c]; b[c] = w1[c] - w0[c]; } V.cross(b, 0, a, 0, n, 0); vert(p[i][j][0], p[i][j][1], p[i][j][2], n[0], n[1], n[2]); }
        for (int i = 1; i < m; i++) for (int j = 1; j < k; j++) { int o = first + (i - 1) * k + j - 1; float[] u = p[i - 1][j - 1], w = along ? p[i - 1][j] : p[i][j - 1]; float dx = w[0] - u[0], dy = w[1] - u[1], dz = w[2] - u[2]; tri(o, o + 1, o + k + 1, dx, dy, dz); tri(o, o + k + 1, o + k, dx, dy, dz); }
        return this;
    }
    /** The same sheet seen from behind too. */
    public Mesh both(float[][][] p, boolean along, int behind) { sheet(p, along); int m = mat; mat = behind; float[][][] q = new float[p.length][][]; for (int i = 0; i < p.length; i++) { q[i] = new float[p[i].length][]; for (int j = 0; j < p[i].length; j++) q[i][j] = p[i][p[i].length - 1 - j]; } dense *= .6f; sheet(q, along); dense /= .6f; mat = m; return this; }

    // ---- ready to draw ------------------------------------------------------------------------------------------------

    /** One thing with bones, or with none. width: usual stroke in metres; cover: how many layers of strokes. */
    public Body body(boolean bones, float width, float cover, int seed) { int[] all = new int[nt / 3]; for (int i = 0; i < all.length; i++) all[i] = i; return part(all, bones, width, cover, seed); }

    /** Scenery cut into squares, so that what is out of view costs nothing. */
    public List<Body> chunks(float size, float width, float cover) {
        HashMap<Long, List<Integer>> m = new HashMap<Long, List<Integer>>();
        for (int i = 0; i < nt / 3; i++) { float x = 0, z = 0; int e = i & ~1; for (int k = 0; k < 3; k++) { x += v[t[e * 3 + k] * K] / 3; z += v[t[e * 3 + k] * K + 2] / 3; } long key = (long) Math.floor(z / size) * 100003 + (long) Math.floor(x / size); List<Integer> l = m.get(key); if (l == null) m.put(key, l = new ArrayList<Integer>()); l.add(i); }
        List<Body> o = new ArrayList<Body>(); int s = 0; for (List<Integer> l : m.values()) { for (int from = 0; from < l.size(); from += 8000) { int n = Math.min(8000, l.size() - from); int[] p = new int[n]; for (int i = 0; i < n; i++) p[i] = l.get(from + i); o.add(part(p, false, width, cover, ++s)); } }
        return o;
    }

    private Body part(int[] list, boolean bones, float width, float cover, int seed) {
        Body b = new Body(bones); int[] map = new int[nv / K]; Arrays.fill(map, -1); int n = 0, sv = bones ? Body.FB : Body.F; float[] o = new float[list.length * 3 * sv]; b.tris = new short[list.length * 3]; b.nTris = list.length;
        float lx = 1e9f, ly = 1e9f, lz = 1e9f, hx = -1e9f, hy = -1e9f, hz = -1e9f;
        for (int i = 0; i < list.length; i++) for (int k = 0; k < 3; k++) {
            int c = t[list[i] * 3 + k]; if (map[c] < 0) { map[c] = n; System.arraycopy(v, c * K, o, n * sv, 7); if (bones) { o[n * sv + 7] = v[c * K + 7]; o[n * sv + 8] = v[c * K + 8]; o[n * sv + 9] = 1 - v[c * K + 8]; } n++; float x = v[c * K], y = v[c * K + 1], z = v[c * K + 2]; lx = Math.min(lx, x); hx = Math.max(hx, x); ly = Math.min(ly, y); hy = Math.max(hy, y); lz = Math.min(lz, z); hz = Math.max(hz, z); }
            b.tris[i * 3 + k] = (short) map[c];
        }
        if (n > 65000) throw new IllegalStateException("too many corners " + n);
        b.verts = Arrays.copyOf(o, n * sv); b.cx = (lx + hx) / 2; b.cy = (ly + hy) / 2; b.cz = (lz + hz) / 2; b.reach = V.len(hx - lx, hy - ly, hz - lz) / 2;
        return b;
    }
}
