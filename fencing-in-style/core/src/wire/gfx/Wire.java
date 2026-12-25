package wire.gfx;

/** Bends wire: turns lines through space into round tubes, ready to draw. A path is begun, given its points, and ended. */
public final class Wire {
    /** Place 3, normal 3, colour 3 and polish. */
    public static final int F = 10; public static final int[] SIZES = {3, 3, 4};
    public float[] v = new float[F * 16384]; public short[] n = new short[65536]; public int verts, count;
    private final float[] q = new float[4 * 700], c = new float[4 * 5600]; private int m;
    private float r = 1, g, b, polish = 0.6f, radius = 0.01f;
    /** Rounds of the tube and steps between two given points. */
    public int sides = 7, sub = 4;
    /** Bends this many times finer, for large pictures. */
    public int fine = 1;
    /** Moves every point before it is bent, for quivers and falls. */
    public interface Warp { void at(float[] p); }
    public Warp warp; private final float[] w3 = new float[3];
    // Buffers on the graphics side, for those who draw.
    int vb = -1, ib = -1, drawn;

    public Wire clear() { verts = count = 0; return this; }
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
        if (m < 2) return; int k = 0, segs = closed ? m : m - 1, s = m == 2 && !closed ? 1 : sub * fine;
        for (int i = 0; i < segs; i++) {
            int a = at(i - 1, closed), b0 = at(i, closed), b1 = at(i + 1, closed), d = at(i + 2, closed);
            for (int j = 0; j < s; j++) { bend(a, b0, b1, d, j / (float) s, k++); }
        }
        if (!closed) { for (int j = 0; j < 4; j++) c[k * 4 + j] = q[(m - 1) * 4 + j]; k++; }
        tube(k, closed);
    }
    /** Straight from point to point, without rounding the corners. */
    public void sharp() { for (int i = 0; i < m * 4; i++) c[i] = q[i]; tube(m, false); }
    private int at(int i, boolean closed) { return (closed ? (i + m) % m : Math.max(0, Math.min(m - 1, i))) * 4; }
    private void bend(int a, int b0, int b1, int d, float t, int k) {
        float t2 = t * t, t3 = t2 * t;
        for (int j = 0; j < 4; j++) { float p0 = q[a + j], p1 = q[b0 + j], p2 = q[b1 + j], p3 = q[d + j]; c[k * 4 + j] = 0.5f * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (3 * p1 - p0 - 3 * p2 + p3) * t3); }
    }
    private void tube(int k, boolean closed) {
        int rings = closed ? k + 1 : k, need = (rings + 2) * (sides + 1);
        if (verts + need > 65000) return;
        while ((verts + need) * F > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        int tris = (rings + 1) * sides * 6; while (count + tris > n.length) n = java.util.Arrays.copyOf(n, n.length * 2);
        float nx = 0, ny = 0, nz = 0; int first = verts; boolean open = !closed;
        for (int i = open ? -1 : 0; i < rings + (open ? 1 : 0); i++) {
            int e = Math.max(0, Math.min(rings - 1, i)); int o = closed ? (e % k) * 4 : e * 4, a = closed ? ((e - 1 + k) % k) * 4 : Math.max(0, e - 1) * 4, b2 = closed ? ((e + 1) % k) * 4 : Math.min(k - 1, e + 1) * 4;
            float tx = c[b2] - c[a], ty = c[b2 + 1] - c[a + 1], tz = c[b2 + 2] - c[a + 2], l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz); if (l < 1e-7f) { tx = 1; l = 1; } tx /= l; ty /= l; tz /= l;
            if (verts == first) { if (Math.abs(tz) < 0.9f) { nx = 0; ny = 0; nz = 1; } else { nx = 0; ny = 1; nz = 0; } }
            float dt = nx * tx + ny * ty + nz * tz; nx -= tx * dt; ny -= ty * dt; nz -= tz * dt; l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-5f) { nx = -ty; ny = tx; nz = 0.01f; l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz); } nx /= l; ny /= l; nz /= l;
            float bx = ty * nz - tz * ny, by = tz * nx - tx * nz, bz = tx * ny - ty * nx; boolean cap = i < 0 || i >= rings; float rad = cap ? 0 : c[o + 3], px = c[o], py = c[o + 1], pz = c[o + 2], end = i < 0 ? -1 : 1;
            if (cap) { px += tx * end * c[o + 3] * 0.6f; py += ty * end * c[o + 3] * 0.6f; pz += tz * end * c[o + 3] * 0.6f; }
            for (int s = 0; s <= sides; s++) {
                float ca = CS[sides][s], sa = SN[sides][s], ux = nx * ca + bx * sa, uy = ny * ca + by * sa, uz = nz * ca + bz * sa; int f = verts++ * F;
                v[f] = px + ux * rad; v[f + 1] = py + uy * rad; v[f + 2] = pz + uz * rad; if (cap) { ux = tx * end; uy = ty * end; uz = tz * end; }
                v[f + 3] = ux; v[f + 4] = uy; v[f + 5] = uz; v[f + 6] = r; v[f + 7] = g; v[f + 8] = b; v[f + 9] = polish;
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
    /** A round bead. */
    public void bead(float x, float y, float z, float size) {
        begin(size); int o = sides; sides = 10; float s = size; for (int i = 0; i <= 6; i++) { float a = i / 6f * 3.14159265f; p(x - COS(a) * s, y, z, Math.max(0.05f, SIN(a))); } int k = m; for (int i = 0; i < k * 4; i++) c[i] = q[i]; int from = verts; tube(k, false); sides = o;
        float cx = x, cy = y, cz = z; if (warp != null) { w3[0] = x; w3[1] = y; w3[2] = z; warp.at(w3); cx = w3[0]; cy = w3[1]; cz = w3[2]; }
        for (int i = from; i < verts; i++) { int f = i * F; float ax = v[f] - cx, ay = v[f + 1] - cy, az = v[f + 2] - cz, l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + 1e-6f; v[f + 3] = ax / l; v[f + 4] = ay / l; v[f + 5] = az / l; }
    }
}
