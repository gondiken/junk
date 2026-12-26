package wire.gfx;

/** Bends wire: turns lines through space into round tubes, ready to draw. A path is begun, given its points, and ended. */
public final class Wire {
    /** Place 3, normal 3, colour 3 and polish, then how far along the wire (in its own thicknesses) and how far round it. */
    public static final int F = 12; public static final int[] SIZES = {3, 3, 4, 2};
    public float[] v = new float[F * 16384]; public short[] n = new short[65536]; public int verts, count;
    private final float[] q = new float[4 * 700], c = new float[4 * 5600]; private int m;
    private float r = 1, g, b, polish = 0.6f, radius = 0.01f;
    /** Rounds of the tube and steps between two given points. */
    public int sides = 7, sub = 4;
    /** Bends this many times finer, for large pictures. */
    public int fine = 1;
    /** How unevenly it is bent by hand: 0 is straight from the factory. seed picks the kinks; it moves on with each path, so set it where a part begins. */
    public float rough = 0; public int seed;
    /** Moves every point before it is bent, for quivers and falls. */
    public interface Warp { void at(float[] p); }
    public Warp warp; private final float[] w3 = new float[3];
    // Buffers on the graphics side, for those who draw.
    int vb = -1, ib = -1, drawn;

    public Wire clear() { verts = count = 0; seed = 0; rough = 0; return this; }
    public Wire color(float r, float g, float b, float polish) { this.r = r; this.g = g; this.b = b; this.polish = polish; return this; }
    public Wire color(int rgb, float polish) { return color(lin(rgb >> 16), lin(rgb >> 8), lin(rgb), polish); }
    static float lin(int c) { return (float) Math.pow((c & 255) / 255.0, 2.2); }
    public Wire begin(float radius) { this.radius = radius; m = 0; return this; }
    public Wire p(float x, float y, float z) { return p(x, y, z, 1); }
    public Wire p(float x, float y, float z, float thick) {
        if (m >= 698) return this;
        if (warp != null) { w3[0] = x; w3[1] = y; w3[2] = z; warp.at(w3); x = w3[0]; y = w3[1]; z = w3[2]; }
        int o = m++ * 4; q[o] = x; q[o + 1] = y; q[o + 2] = z; q[o + 3] = radius * thick; return this;
    }
    /** Ends the path. A closed one goes back to its first point. */
    public void end(boolean closed) {
        if (m < 2) return; int k = 0, segs = closed ? m : m - 1, s = m == 2 && !closed ? (rough > 0 ? pieces(0, 4) : 1) : sub * fine;
        for (int i = 0; i < segs; i++) {
            int a = at(i - 1, closed), b0 = at(i, closed), b1 = at(i + 1, closed), d = at(i + 2, closed);
            for (int j = 0; j < s; j++) { bend(a, b0, b1, d, j / (float) s, k++); }
        }
        if (!closed) { for (int j = 0; j < 4; j++) c[k * 4 + j] = q[(m - 1) * 4 + j]; k++; }
        tube(k, closed);
    }
    /** Straight from point to point, without rounding the corners. */
    public void sharp() {
        if (rough <= 0) { for (int i = 0; i < m * 4; i++) c[i] = q[i]; tube(m, false); return; }
        // Pliers never make a perfect corner: each is a small tight turn, and the lengths between are a little off true.
        int k = 0; for (int i = 0; i < m; i++) { int o = i * 4;
            if (i == 0 || i == m - 1) k = put(o, o, 0, k); else { k = put(o, o - 4, turn(o, o - 4), k); k = put(o, o, 0, k); for (int j = 0; j < 3; j++) { int e = (k - 1) * 4 + j; c[e] = c[e] * 0.6f + (c[e - 4] + q[o + j] + (q[o + 4 + j] - q[o + j]) * turn(o, o + 4)) * 0.2f; } k = put(o, o + 4, turn(o, o + 4), k); }
            if (i < m - 1) { int n = pieces(o, o + 4); for (int j = 1; j < n; j++) k = put(o, o + 4, 0.12f + 0.76f * j / n, k); } }
        tube(k, false);
    }
    private float turn(int a, int b) { return Math.min(0.12f, radius * 2.2f / (length(a, b) + 1e-5f)); }
    private float length(int a, int b) { float x = q[b] - q[a], y = q[b + 1] - q[a + 1], z = q[b + 2] - q[a + 2]; return (float) Math.sqrt(x * x + y * y + z * z); }
    private int pieces(int a, int b) { return Math.max(1, Math.min(12, Math.round(length(a, b) / 0.075f))); }
    private int put(int a, int b, float t, int k) { if (k > 5500) return k; for (int j = 0; j < 4; j++) c[k * 4 + j] = q[a + j] + (q[b + j] - q[a + j]) * t; return k + 1; }
    private static float rnd(int a) { a = (a ^ 0x5bd1e995) * 0x27d4eb2d; a ^= a >>> 15; a *= 0x2c1b3c6d; a ^= a >>> 13; return (a & 0xffff) / 32767.5f - 1; }
    /** Small kinks where the wire was bent, and thickness that is never quite the same. They belong to the wire, so they move with it. */
    private void kink(int k, boolean closed) {
        int nodes = Math.max(2, Math.round(k / 2.6f)); for (int i = 0; i < k; i++) {
            float u = i * nodes / (float) k; int e = (int) u; u -= e; int e1 = e + 1; float in = Math.min(1, Math.min(i, closed ? k - i : k - 1 - i) / 2.5f), a = rough * c[i * 4 + 3] * in; int h = seed * 7919;
            for (int j = 0; j < 3; j++) c[i * 4 + j] += a * 0.62f * (rnd(h + e * 5 + j) * (1 - u) + rnd(h + e1 * 5 + j) * u);
            c[i * 4 + 3] *= 1 + rough * 0.13f * (rnd(h + e * 5 + 3) * (1 - u) + rnd(h + e1 * 5 + 3) * u);
        }
    }
    private int at(int i, boolean closed) { return (closed ? (i + m) % m : Math.max(0, Math.min(m - 1, i))) * 4; }
    private void bend(int a, int b0, int b1, int d, float t, int k) {
        float t2 = t * t, t3 = t2 * t;
        for (int j = 0; j < 4; j++) { float p0 = q[a + j], p1 = q[b0 + j], p2 = q[b1 + j], p3 = q[d + j]; c[k * 4 + j] = 0.5f * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (3 * p1 - p0 - 3 * p2 + p3) * t3); }
    }
    private void tube(int k, boolean closed) {
        int rings = closed ? k + 1 : k, need = (rings + 2) * (sides + 1);
        if (verts + need > 65000) return; if (rough > 0) kink(k, closed); float run = (rough > 0 ? seed++ : m * 17) % 61 * 53; int was = -1;
        while ((verts + need) * F > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        int tris = (rings + 1) * sides * 6; while (count + tris > n.length) n = java.util.Arrays.copyOf(n, n.length * 2);
        float nx = 0, ny = 0, nz = 0; int first = verts; boolean open = !closed;
        for (int i = open ? -1 : 0; i < rings + (open ? 1 : 0); i++) {
            int e = Math.max(0, Math.min(rings - 1, i)); int o = closed ? (e % k) * 4 : e * 4, a = closed ? ((e - 1 + k) % k) * 4 : Math.max(0, e - 1) * 4, b2 = closed ? ((e + 1) % k) * 4 : Math.min(k - 1, e + 1) * 4;
            float tx = c[b2] - c[a], ty = c[b2 + 1] - c[a + 1], tz = c[b2 + 2] - c[a + 2], l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz); if (l < 1e-7f) { tx = 1; l = 1; } tx /= l; ty /= l; tz /= l;
            if (verts == first) { if (Math.abs(tz) < 0.9f) { nx = 0; ny = 0; nz = 1; } else { nx = 0; ny = 1; nz = 0; } }
            float dt = nx * tx + ny * ty + nz * tz; nx -= tx * dt; ny -= ty * dt; nz -= tz * dt; l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-5f) { nx = -ty; ny = tx; nz = 0.01f; l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz); } nx /= l; ny /= l; nz /= l;
            float bx = ty * nz - tz * ny, by = tz * nx - tx * nz, bz = tx * ny - ty * nx; if (was >= 0) { float ax = c[o] - c[was], ay = c[o + 1] - c[was + 1], az = c[o + 2] - c[was + 2]; run += (float) Math.sqrt(ax * ax + ay * ay + az * az) / Math.max(0.002f, radius); } was = o; boolean cap = i < 0 || i >= rings; float rad = cap ? 0 : c[o + 3], px = c[o], py = c[o + 1], pz = c[o + 2], end = i < 0 ? -1 : 1;
            if (cap) { px += tx * end * c[o + 3] * 0.6f; py += ty * end * c[o + 3] * 0.6f; pz += tz * end * c[o + 3] * 0.6f; }
            for (int s = 0; s <= sides; s++) {
                float ca = CS[sides][s], sa = SN[sides][s], ux = nx * ca + bx * sa, uy = ny * ca + by * sa, uz = nz * ca + bz * sa; int f = verts++ * F;
                v[f] = px + ux * rad; v[f + 1] = py + uy * rad; v[f + 2] = pz + uz * rad; if (cap) { ux = tx * end; uy = ty * end; uz = tz * end; }
                v[f + 3] = ux; v[f + 4] = uy; v[f + 5] = uz; v[f + 6] = r; v[f + 7] = g; v[f + 8] = b; v[f + 9] = polish; v[f + 10] = run; v[f + 11] = s * 6.2831853f / sides;
            }
        }
        int all = (verts - first) / (sides + 1);
        for (int i = 0; i + 1 < all; i++) for (int s = 0; s < sides; s++) { int a = first + i * (sides + 1) + s, b0 = a + sides + 1; n[count++] = (short) a; n[count++] = (short) (a + 1); n[count++] = (short) b0; n[count++] = (short) b0; n[count++] = (short) (a + 1); n[count++] = (short) (b0 + 1); }
    }
    private static final float[][] CS = new float[13][], SN = new float[13][];
    static { for (int k = 3; k < 13; k++) { CS[k] = new float[k + 1]; SN[k] = new float[k + 1]; for (int i = 0; i <= k; i++) { CS[k][i] = COS(i * 6.2831853f / k); SN[k][i] = SIN(i * 6.2831853f / k); } } }
    private static float COS(float a) { return (float) Math.cos(a); }
    private static float SIN(float a) { return (float) Math.sin(a); }

    // ---- Common bends -------------------------------------------------------------------------------------------------
    /** A ring facing the viewer, or tilted about the upright by turn and about the level by lean. */
    public void ring(float x, float y, float z, float size, float thick, float turn, float lean) {
        begin(thick); int k = 10; float ct = COS(turn), st = SIN(turn), cl = COS(lean), sl = SIN(lean);
        for (int i = 0; i < k; i++) { float a = i * 6.2831853f / k, u = COS(a) * size, w = SIN(a) * size, y1 = w * cl, z1 = w * sl; p(x + u * ct + z1 * st, y + y1, z - u * st + z1 * ct); } int o = sub; sub = size > 0.05f ? 3 : 2; end(true); sub = o;
    }
    /** Wire wound tightly round another that runs from a to b. */
    public void wrap(float ax, float ay, float az, float bx, float by, float bz, float size, float thick, float turns) {
        float tx = bx - ax, ty = by - ay, tz = bz - az, l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz) + 1e-6f; tx /= l; ty /= l; tz /= l; float ux, uy, uz; if (Math.abs(tz) < 0.9f) { ux = ty; uy = -tx; uz = 0; } else { ux = 0; uy = tz; uz = -ty; } l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6f; ux /= l; uy /= l; uz /= l; float wx = ty * uz - tz * uy, wy = tz * ux - tx * uz, wz = tx * uy - ty * ux;
        begin(thick); int k = Math.max(4, Math.round(turns * 7)); for (int i = 0; i <= k; i++) { float t = i / (float) k, a = t * turns * 6.2831853f, ca = COS(a) * size, sa = SIN(a) * size; p(ax + (bx - ax) * t + ux * ca + wx * sa, ay + (by - ay) * t + uy * ca + wy * sa, az + (bz - az) * t + uz * ca + wz * sa); } int o = sub, d = sides; sub = 1; sides = 5; end(false); sub = o; sides = d;
    }
    /** Two ends of wire spliced: a tight coil from a to b, and the cut end that sticks out. */
    public void splice(float ax, float ay, float az, float bx, float by, float bz, float r) {
        float o = rough; rough = 0.25f; wrap(ax, ay, az, bx, by, bz, r * 1.28f, r * 0.50f, 5); rough = 0; begin(r * 0.46f); float dx = bx - ax, dy = by - ay; p(bx, by, bz + r * 1.2f); p(bx - dy * 0.22f + dx * 0.05f, by + dx * 0.22f + dy * 0.05f, bz + r * 2.0f); p(bx - dy * 0.42f + dx * 0.22f, by + dx * 0.42f + dy * 0.22f, bz + r * 1.8f); int d = sub; sub = 2; end(false); sub = d; rough = o;
    }
    /** A round bead. */
    /** A stiff card that faces the room, with its corners cut. */
    public void card(float x0, float y0, float x1, float y1, float z) {
        if (verts + 9 > 65000) return; while ((verts + 9) * F > v.length) v = java.util.Arrays.copyOf(v, v.length * 2); while (count + 24 > n.length) n = java.util.Arrays.copyOf(n, n.length * 2);
        float e = 0.035f; float[] xs = {(x0 + x1) / 2, x0 + e, x1 - e, x1, x1, x1 - e, x0 + e, x0, x0}, ys = {(y0 + y1) / 2, y0, y0, y0 + e, y1 - e, y1, y1, y1 - e, y0 + e}; int first = verts;
        for (int i = 0; i < 9; i++) { int f = verts++ * F; v[f] = xs[i]; v[f + 1] = ys[i]; v[f + 2] = z; v[f + 3] = 0; v[f + 4] = 0; v[f + 5] = 1; v[f + 6] = r; v[f + 7] = g; v[f + 8] = b; v[f + 9] = 0; v[f + 10] = 0; v[f + 11] = 0; }
        for (int i = 1; i < 9; i++) { n[count++] = (short) first; n[count++] = (short) (first + i); n[count++] = (short) (first + (i == 8 ? 1 : i + 1)); }
    }
    public void bead(float x, float y, float z, float size) {
        begin(size); int o = sides; float rg = rough; rough = 0; sides = 10; float s = size; for (int i = 0; i <= 6; i++) { float a = i / 6f * 3.14159265f; p(x - COS(a) * s, y, z, Math.max(0.05f, SIN(a))); } int k = m; for (int i = 0; i < k * 4; i++) c[i] = q[i]; int from = verts; tube(k, false); sides = o; rough = rg;
        float cx = x, cy = y, cz = z; if (warp != null) { w3[0] = x; w3[1] = y; w3[2] = z; warp.at(w3); cx = w3[0]; cy = w3[1]; cz = w3[2]; }
        for (int i = from; i < verts; i++) { int f = i * F; float ax = v[f] - cx, ay = v[f + 1] - cy, az = v[f + 2] - cz, l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + 1e-6f; v[f + 3] = ax / l; v[f + 4] = ay / l; v[f + 5] = az / l; }
    }
}
