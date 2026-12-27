package ashore.gfx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/** Builds things out of boxes, pipes and bent sheets, and strews strokes over them. Each piece may hang on one bone. */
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

    public int vert(float x, float y, float z, float nx, float ny, float nz) {
        if (nv + K > v.length) v = Arrays.copyOf(v, v.length * 2);
        V.app(turn, x, y, z, q, 0); V.app(turn, nx, ny, nz, w, 0); V.unit(w, 0);
        v[nv] = q[0] + ox; v[nv + 1] = q[1] + oy; v[nv + 2] = q[2] + oz; v[nv + 3] = w[0]; v[nv + 4] = w[1]; v[nv + 5] = w[2]; v[nv + 6] = mat; v[nv + 7] = bone; v[nv + 8] = share; nv += K; return nv / K - 1;
    }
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
        Body b = new Body(bones); b.width = width; int[] map = new int[nv / K]; Arrays.fill(map, -1); int n = 0, sv = bones ? 11 : 7; float[] o = new float[list.length * 3 * sv]; b.tris = new short[list.length * 3]; b.nTris = list.length;
        float lx = 1e9f, ly = 1e9f, lz = 1e9f, hx = -1e9f, hy = -1e9f, hz = -1e9f;
        for (int i = 0; i < list.length; i++) for (int k = 0; k < 3; k++) {
            int c = t[list[i] * 3 + k]; if (map[c] < 0) { map[c] = n; System.arraycopy(v, c * K, o, n * sv, 7); if (bones) { o[n * sv + 7] = v[c * K + 7]; o[n * sv + 8] = v[c * K + 8]; o[n * sv + 9] = 1 - v[c * K + 8]; } n++; float x = v[c * K], y = v[c * K + 1], z = v[c * K + 2]; lx = Math.min(lx, x); hx = Math.max(hx, x); ly = Math.min(ly, y); hy = Math.max(hy, y); lz = Math.min(lz, z); hz = Math.max(hz, z); }
            b.tris[i * 3 + k] = (short) map[c];
        }
        if (n > 65000) throw new IllegalStateException("too many corners " + n);
        b.verts = Arrays.copyOf(o, n * sv); b.cx = (lx + hx) / 2; b.cy = (ly + hy) / 2; b.cz = (lz + hz) / 2; b.reach = V.len(hx - lx, hy - ly, hz - lz) / 2;
        // strokes, strewn evenly by area
        java.util.Random r = new java.util.Random(seed * 7919L); int ss = bones ? 17 : 13; float[] s = new float[1024 * ss]; int ns = 0; float carry = 0; float[] e = new float[3], g = new float[3], fn = new float[3];
        HashMap<Long, int[]> edge = new HashMap<Long, int[]>(); float[] fns = new float[list.length * 3];
        for (int i = 0; i < list.length; i++) {
            int k = list[i], a = t[k * 3] * K, c = t[k * 3 + 1] * K, d = t[k * 3 + 2] * K; for (int j = 0; j < 3; j++) { e[j] = v[c + j] - v[a + j]; g[j] = v[d + j] - v[a + j]; } V.cross(e, 0, g, 0, fn, 0); float area = V.len(fn[0], fn[1], fn[2]) / 2; if (area < 1e-9f) continue;
            // the way out is where the corners' own directions say
            float out = 0; for (int j = 0; j < 3; j++) out += fn[j] * (v[a + 3 + j] + v[c + 3 + j] + v[d + 3 + j]); float sg = out < 0 ? -1 : 1; for (int j = 0; j < 3; j++) fns[i * 3 + j] = fn[j] / area / 2 * sg;
            float w1 = width * dir[k * 5 + 3]; carry += area * dir[k * 5 + 4] * cover / (w1 * w1 * 4.4f); int m = (int) carry; carry -= m;
            for (int j = 0; j < m; j++) {
                if ((ns + 1) * ss > s.length) s = Arrays.copyOf(s, s.length * 2); int q = ns++ * ss; float p1 = r.nextFloat(), p2 = r.nextFloat(); if (p1 + p2 > 1) { p1 = 1 - p1; p2 = 1 - p2; } float p0 = 1 - p1 - p2;
                for (int x = 0; x < 6; x++) s[q + x] = v[a + x] * p0 + v[c + x] * p1 + v[d + x] * p2; V.unit(s, q + 3); float dn = V.dot(dir, k * 5, s, q + 3); for (int x = 0; x < 3; x++) s[q + 6 + x] = dir[k * 5 + x] - s[q + 3 + x] * dn; if (V.len(s[q + 6], s[q + 7], s[q + 8]) < 1e-4f) { s[q + 6] = e[0]; s[q + 7] = e[1]; s[q + 8] = e[2]; } V.unit(s, q + 6);
                s[q + 9] = v[a + 6]; s[q + 10] = 200 + 200 * 256 + 200 * 65536; s[q + 11] = dir[k * 5 + 3]; if (bones) { s[q + 13] = v[a + 7]; s[q + 14] = v[a + 8]; s[q + 15] = 1 - v[a + 8]; }
            }
            if (line[k]) for (int j = 0; j < 3; j++) { long x = key(t[k * 3 + j]), y = key(t[k * 3 + (j + 1) % 3]); long id = x < y ? x * 31 + y : y * 31 + x; int[] z = edge.get(id); if (z == null) edge.put(id, new int[]{t[k * 3 + j], t[k * 3 + (j + 1) % 3], i, -1}); else if (z[3] < 0) z[3] = i; }
        }
        // in no order, and numbered so that the first ones alone still cover everything
        for (int i = ns - 1; i > 0; i--) { int j = r.nextInt(i + 1); for (int x = 0; x < ss; x++) { float h = s[i * ss + x]; s[i * ss + x] = s[j * ss + x]; s[j * ss + x] = h; } }
        for (int i = 0; i < ns; i++) s[i * ss + 12] = (i + .5f) / ns;
        b.strokes = Arrays.copyOf(s, Math.max(1, ns) * ss); b.nStrokes = ns;
        int es = bones ? 17 : 13; b.edges = new float[Math.max(1, edge.size()) * es]; int ne = 0;
        for (int[] z : edge.values()) {
            int q = ne * es; float[] E = b.edges; for (int x = 0; x < 3; x++) { E[q + x] = v[z[0] * K + x]; E[q + 3 + x] = v[z[1] * K + x]; E[q + 6 + x] = fns[z[2] * 3 + x]; E[q + 9 + x] = z[3] >= 0 ? fns[z[3] * 3 + x] : -fns[z[2] * 3 + x]; }
            if (z[3] >= 0 && V.dot(E, q + 6, E, q + 9) > .995f) continue;       // flat across: never an edge
            if (bones) { E[q + 13] = v[z[0] * K + 7]; E[q + 14] = v[z[0] * K + 8]; E[q + 15] = 1 - v[z[0] * K + 8]; } ne++;
        }
        b.nEdges = ne; b.edges = Arrays.copyOf(b.edges, Math.max(1, ne) * es); return b;
    }
    private long key(int c) { long x = Math.round(v[c * K] * 200), y = Math.round(v[c * K + 1] * 200), z = Math.round(v[c * K + 2] * 200); return x * 73856093L ^ y * 19349663L * 7 ^ z * 83492791L * 13; }
}
