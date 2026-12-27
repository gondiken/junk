package heist.gfx;

import java.util.Arrays;

/** Builds things out of boxes, pipes and turned shapes. Each surface knows how much stuff lies behind it: solid stuff by half its thickness, hollow stuff by its wall. */
public final class Thing {
    public static final int FLESH = 0, BONE = 1, TOOTH = 2, ORGAN = 3, HEART = 4, GUT = 5, BLADDER = 6, BRAIN = 7, METAL = 8, PLASTIC = 9, GLASS = 10, DENSE = 11, WALL = 12, WOOD = 13, FOOD = 14, PAPER = 15;
    static final int K = 9;
    float[] v = new float[K * 512]; short[] t = new short[1536]; int nv, nt;
    int vb = -1, ib; Gl owner;
    private int mat; private float solid, wall, gain = 1;
    private float[] turn = V.id3(); private float ox, oy, oz, size = 1; private final float[] q = new float[3], w = new float[3];

    public Thing of(int m) { mat = m; gain = 1; return this; }
    /** The same stuff, but letting more or less through. */
    public Thing of(int m, float g) { mat = m; gain = g; return this; }
    public Thing at(float x, float y, float z) { return at(x, y, z, 0, 0, 0, 1); }
    /** Turned by yaw, pitch and roll (to the right), made s times as big and moved. */
    public Thing at(float x, float y, float z, float yaw, float pitch, float roll, float s) { ox = x; oy = y; oz = z; turn = V.euler(yaw, pitch, roll); size = s; return this; }
    public float X() { return ox; }
    public float Y() { return oy; }
    /** Turned further, about where it stands. */
    public Thing turn(float yaw, float pitch, float roll) { V.mul3(turn, V.euler(yaw, pitch, roll), turn); return this; }
    public boolean empty() { return nt == 0; }
    public void clear() { nv = nt = 0; }

    private int vert(float x, float y, float z, float nx, float ny, float nz) {
        if (nv + K > v.length) v = Arrays.copyOf(v, v.length * 2);
        V.app(turn, x, y, z, q, 0); V.app(turn, nx, ny, nz, w, 0); V.unit(w, 0);
        v[nv] = q[0] * size + ox; v[nv + 1] = q[1] * size + oy; v[nv + 2] = q[2] * size + oz; v[nv + 3] = w[0]; v[nv + 4] = w[1]; v[nv + 5] = w[2]; v[nv + 6] = mat; v[nv + 7] = solid * size * gain; v[nv + 8] = wall * gain; nv += K; return nv / K - 1;
    }
    private void tri(int a, int b, int c) { if (nt + 3 > t.length) t = Arrays.copyOf(t, t.length * 2); if (nv / K > 65000) throw new IllegalStateException("too many corners"); t[nt++] = (short) a; t[nt++] = (short) b; t[nt++] = (short) c; }
    private void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz) { int i = vert(ax, ay, az, nx, ny, nz); vert(bx, by, bz, nx, ny, nz); vert(cx, cy, cz, nx, ny, nz); vert(dx, dy, dz, nx, ny, nz); tri(i, i + 1, i + 2); tri(i, i + 2, i + 3); }

    /** A solid box round its middle. */
    public Thing box(float x, float y, float z, float sx, float sy, float sz) { return box(x, y, z, sx, sy, sz, 0); }
    /** A box round its middle; with a wall it is hollow. */
    public Thing box(float x, float y, float z, float sx, float sy, float sz, float thick) {
        float a = sx / 2, b = sy / 2, c = sz / 2; wall = thick; boolean h = thick > 0;
        solid = h ? 0 : c; quad(x - a, y - b, z + c, x + a, y - b, z + c, x + a, y + b, z + c, x - a, y + b, z + c, 0, 0, 1); quad(x - a, y - b, z - c, x + a, y - b, z - c, x + a, y + b, z - c, x - a, y + b, z - c, 0, 0, -1);
        solid = h ? 0 : b; quad(x - a, y + b, z - c, x + a, y + b, z - c, x + a, y + b, z + c, x - a, y + b, z + c, 0, 1, 0); quad(x - a, y - b, z - c, x + a, y - b, z - c, x + a, y - b, z + c, x - a, y - b, z + c, 0, -1, 0);
        solid = h ? 0 : a; quad(x + a, y - b, z - c, x + a, y + b, z - c, x + a, y + b, z + c, x + a, y - b, z + c, 1, 0, 0); quad(x - a, y - b, z - c, x - a, y + b, z - c, x - a, y + b, z + c, x - a, y - b, z + c, -1, 0, 0);
        solid = wall = 0; return this;
    }
    /** A shape turned about an upright line: radius, height, radius, height... Hollow if thick is above 0. */
    public Thing turned(float x, float y, float z, int sides, float thick, float... p) {
        int m = p.length / 2, first = nv / K; wall = thick;
        for (int i = 0; i < m; i++) {
            int a = Math.max(0, i - 1), b = Math.min(m - 1, i + 1); float dr = p[b * 2] - p[a * 2], dy = p[b * 2 + 1] - p[a * 2 + 1]; solid = thick > 0 ? 0 : p[i * 2];
            for (int j = 0; j <= sides; j++) { float c = V.cos(j * 2 * Math.PI / sides), s = V.sin(j * 2 * Math.PI / sides); vert(x + p[i * 2] * c, y + p[i * 2 + 1], z + p[i * 2] * s, c * dy, -dr, s * dy); if (i > 0 && j > 0) { int o = first + (i - 1) * (sides + 1) + j - 1; tri(o, o + 1, o + sides + 2); tri(o, o + sides + 2, o + sides + 1); } }
        }
        solid = wall = 0; return this;
    }
    /** A funnel along z: from z0, r0 to z1, r1. */
    public Thing turnedZ(float z0, float r0, float z1, float r1, float thick) {
        int first = nv / K, n = 14; wall = thick; for (int j = 0; j <= n; j++) { float c = V.cos(j * 2 * Math.PI / n), s = V.sin(j * 2 * Math.PI / n), k = (r0 - r1) / (z1 - z0); vert(r0 * c, r0 * s, z0, c, s, k); vert(r1 * c, r1 * s, z1, c, s, k); if (j > 0) { int o = first + j * 2 - 2; tri(o, o + 1, o + 3); tri(o, o + 3, o + 2); } } wall = 0; return this;
    }
    /** A ball or egg. */
    public Thing ball(float x, float y, float z, float rx, float ry, float rz, float thick) {
        int n = 10, m = 7, first = nv / K; wall = thick; solid = thick > 0 ? 0 : (rx + ry + rz) / 3;
        for (int i = 0; i <= m; i++) { float a = (float) Math.PI * i / m, sy = -V.cos(a), r = V.sin(a); for (int j = 0; j <= n; j++) { float c = V.cos(j * 2 * Math.PI / n) * r, s = V.sin(j * 2 * Math.PI / n) * r; vert(x + c * rx, y + sy * ry, z + s * rz, c / rx, sy / ry, s / rz); if (i > 0 && j > 0) { int o = first + (i - 1) * (n + 1) + j - 1; tri(o, o + 1, o + n + 2); tri(o, o + n + 2, o + n + 1); } } }
        solid = wall = 0; return this;
    }
    /** A solid pipe or wire along points x, y, z, x, y, z... */
    public Thing rod(float r, float... c) { return hose(r, 0, c); }
    public Thing hose(float r, float thick, float... c) {
        int m = c.length / 3, n = r < .012f ? 4 : 8, first = nv / K; float[] d = new float[3], u = new float[3], b = new float[3], old = null; wall = thick; solid = thick > 0 ? 0 : r;
        for (int i = 0; i < m; i++) {
            int a = Math.max(0, i - 1), e = Math.min(m - 1, i + 1); for (int k = 0; k < 3; k++) d[k] = c[e * 3 + k] - c[a * 3 + k]; V.unit(d, 0);
            if (old == null) { float[] h = Math.abs(d[1]) > .9f ? new float[]{1, 0, 0} : new float[]{0, 1, 0}; V.cross(h, 0, d, 0, u, 0); } else { float g = V.dot(old, 0, d, 0); for (int k = 0; k < 3; k++) u[k] = old[k] - d[k] * g; } V.unit(u, 0); old = u.clone(); V.cross(d, 0, u, 0, b, 0);
            for (int j = 0; j <= n; j++) { float cs = V.cos(j * 2 * Math.PI / n), sn = V.sin(j * 2 * Math.PI / n), nx = u[0] * cs + b[0] * sn, ny = u[1] * cs + b[1] * sn, nz = u[2] * cs + b[2] * sn; vert(c[i * 3] + nx * r, c[i * 3 + 1] + ny * r, c[i * 3 + 2] + nz * r, nx, ny, nz); if (i > 0 && j > 0) { int o = first + (i - 1) * (n + 1) + j - 1; tri(o, o + 1, o + n + 2); tri(o, o + n + 2, o + n + 1); } }
        }
        solid = wall = 0; return this;
    }
    /** A flat ring facing us: from radius a to b, d thick; teeth cut into the outside when there are any. */
    public Thing disc(float x, float y, float z, float a, float b, float d, int n, int teeth) {
        int first = nv / K; solid = d / 2; if (teeth > 0) n = teeth * 4;
        for (int j = 0; j <= n; j++) { float an = (float) (j * 2 * Math.PI / n), c = V.cos(an), s = V.sin(an), o = teeth > 0 && j % 4 >= 2 ? b * .86f : b; vert(x + a * c, y + a * s, z, 0, 0, 1); vert(x + o * c, y + o * s, z, 0, 0, 1); if (j > 0) { int k = first + j * 2 - 2; tri(k, k + 1, k + 3); tri(k, k + 3, k + 2); tri(k, k + 1, k + 3); tri(k, k + 3, k + 2); } }
        solid = 0; return this;
    }
    /** A soft patch facing us, low thick at the bottom and high thick at the top. */
    public Thing veil(float x0, float y0, float x1, float y1, float z, float low, float high) { int i; solid = low / 2; i = vert(x0, y0, z, 0, 0, 1); vert(x1, y0, z, 0, 0, 1); solid = high / 2; vert(x1, y1, z, 0, 0, 1); vert(x0, y1, z, 0, 0, 1); solid = 0; tri(i, i + 1, i + 2); tri(i, i + 2, i + 3); tri(i, i + 1, i + 2); tri(i, i + 2, i + 3); return this; }
    /** A toothed wheel with five holes. */
    public Thing gear(float x, float y, float z, float r, int teeth, float d, float turnBy) {
        disc(x, y, z, r * .72f, r, d, 0, teeth); disc(x, y, z, r * .13f, r * .30f, d, 14, 0); for (int i = 0; i < 5; i++) { float a = turnBy + i * 2 * (float) Math.PI / 5, c = V.cos(a), s = V.sin(a), h = r * .13f; flat(d, x + c * r * .26f - s * h, y + s * r * .26f + c * h, x + c * r * .26f + s * h, y + s * r * .26f - c * h, x + c * r * .76f + s * h, y + s * r * .76f - c * h, x + c * r * .76f - s * h, y + s * r * .76f + c * h); } return this;
    }
    /** A flat plate facing us, d thick, bulging outwards as seen from its first corner. */
    public Thing flat(float d, float... p) { int i = nv / K, n = p.length / 2; solid = d / 2; for (int k = 0; k < n; k++) vert(p[k * 2], p[k * 2 + 1], 0, 0, 0, 1); for (int k = 2; k < n; k++) { tri(i, i + k - 1, i + k); tri(i, i + k - 1, i + k); } solid = 0; return this; }

    void ready(Gl gl) { if (owner == gl) return; owner = gl; vb = gl.buffer(v, nv, false); ib = gl.places(t, nt); }
    public void free(Gl gl) { if (owner == gl) { gl.delete(vb); gl.delete(ib); owner = null; } }
}
