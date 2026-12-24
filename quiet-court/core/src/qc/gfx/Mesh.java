package qc.gfx;

import java.util.Random;

/** Builds coloured triangles in memory. Each vertex is position, normal, colour and one "sway" value. */
public final class Mesh {
    public static final int[] LAYOUT = {3, 3, 4};
    public static final int STRIDE = 10;
    public float[] v = new float[STRIDE * 3000];
    public int n; // floats used
    private float r = 1, g = 1, b = 1, sway;
    private float ox, oy, oz, cos = 1, sin, scale = 1;
    public final Random rnd;
    private float jitter;

    public Mesh(long seed) {
        rnd = new Random(seed);
    }

    public int count() {
        return n / STRIDE;
    }

    public Mesh color(int rgb) {
        r = (rgb >> 16 & 255) / 255f;
        g = (rgb >> 8 & 255) / 255f;
        b = (rgb & 255) / 255f;
        return this;
    }

    /** Random brightness change per face. */
    public Mesh jitter(float j) {
        jitter = j;
        return this;
    }

    public Mesh sway(float s) {
        sway = s;
        return this;
    }

    public Mesh at(float x, float y, float z, float yaw, float s) {
        ox = x; oy = y; oz = z; scale = s;
        cos = (float) Math.cos(yaw);
        sin = (float) Math.sin(yaw);
        return this;
    }

    public Mesh origin() {
        return at(0, 0, 0, 0, 1);
    }

    public float rand(float a, float c) {
        return a + (c - a) * rnd.nextFloat();
    }

    private void put(float x, float y, float z, float nx, float ny, float nz, float k) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        v[n++] = ox + (x * cos + z * sin) * scale;
        v[n++] = oy + y * scale;
        v[n++] = oz + (z * cos - x * sin) * scale;
        v[n++] = nx * cos + nz * sin;
        v[n++] = ny;
        v[n++] = nz * cos - nx * sin;
        v[n++] = r * k; v[n++] = g * k; v[n++] = b * k;
        v[n++] = sway;
    }

    public void tri(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz) {
        float ux = bx - ax, uy = by - ay, uz = bz - az, wx = cx - ax, wy = cy - ay, wz = cz - az;
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f;
        nx /= l; ny /= l; nz /= l;
        float k = 1 + (rnd.nextFloat() - 0.5f) * jitter;
        put(ax, ay, az, nx, ny, nz, k);
        put(bx, by, bz, nx, ny, nz, k);
        put(cx, cy, cz, nx, ny, nz, k);
    }

    public void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                     float dx, float dy, float dz) {
        tri(ax, ay, az, bx, by, bz, cx, cy, cz);
        tri(ax, ay, az, cx, cy, cz, dx, dy, dz);
    }

    /** Flat rectangle on the ground. */
    public void floor(float x0, float z0, float x1, float z1, float y) {
        quad(x0, y, z1, x1, y, z1, x1, y, z0, x0, y, z0);
    }

    public void box(float cx, float y0, float cz, float w, float h, float d) {
        float a = cx - w / 2, c = cx + w / 2, e = cz - d / 2, f = cz + d / 2, t = y0 + h;
        quad(a, y0, f, c, y0, f, c, t, f, a, t, f);
        quad(c, y0, e, a, y0, e, a, t, e, c, t, e);
        quad(c, y0, f, c, y0, e, c, t, e, c, t, f);
        quad(a, y0, e, a, y0, f, a, t, f, a, t, e);
        quad(a, t, f, c, t, f, c, t, e, a, t, e);
        quad(a, y0, e, c, y0, e, c, y0, f, a, y0, f);
    }

    /** Upright tapered tube; r1 = 0 gives a cone. */
    public void cone(float cx, float y0, float cz, float r0, float r1, float h, int sides) {
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides, c = 2 * Math.PI * (i + 1) / sides;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cc = (float) Math.cos(c), sc = (float) Math.sin(c);
            float ax = cx + ca * r0, az = cz + sa * r0, bx = cx + cc * r0, bz = cz + sc * r0;
            float dx = cx + ca * r1, dz = cz + sa * r1, ex = cx + cc * r1, ez = cz + sc * r1;
            tri(ax, y0, az, dx, y0 + h, dz, bx, y0, bz);
            if (r1 > 0) {
                tri(bx, y0, bz, dx, y0 + h, dz, ex, y0 + h, ez);
                tri(cx, y0 + h, cz, ex, y0 + h, ez, dx, y0 + h, dz);
            }
        }
    }

    /** A straight tube between two points. */
    public void bar(float ax, float ay, float az, float bx, float by, float bz, float rad, int sides) {
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l; dy /= l; dz /= l;
        float hx = Math.abs(dy) > 0.9f ? 1 : 0, hy = hx == 0 ? 1 : 0;
        float px = dy * 0 - dz * hy, py = dz * hx - dx * 0, pz = dx * hy - dy * hx;
        float pl = (float) Math.sqrt(px * px + py * py + pz * pz);
        px /= pl; py /= pl; pz /= pl;
        float qx = dy * pz - dz * py, qy = dz * px - dx * pz, qz = dx * py - dy * px;
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides, c = 2 * Math.PI * (i + 1) / sides;
            float ca = (float) Math.cos(a) * rad, sa = (float) Math.sin(a) * rad, cc = (float) Math.cos(c) * rad, sc = (float) Math.sin(c) * rad;
            float x0 = px * ca + qx * sa, y0 = py * ca + qy * sa, z0 = pz * ca + qz * sa;
            float x1 = px * cc + qx * sc, y1 = py * cc + qy * sc, z1 = pz * cc + qz * sc;
            quad(ax + x0, ay + y0, az + z0, ax + x1, ay + y1, az + z1, bx + x1, by + y1, bz + z1, bx + x0, by + y0, bz + z0);
        }
    }

    /** Rounded blob with smooth normals; rough moves the points for a leafy or rocky look. */
    public void blob(float cx, float cy, float cz, float rx, float ry, float rz, int rows, int cols, float rough) {
        float[][][] p = new float[rows + 1][cols + 1][3];
        for (int i = 0; i <= rows; i++) {
            double a = Math.PI * i / rows;
            for (int j = 0; j <= cols; j++) {
                double c = 2 * Math.PI * j / cols;
                float k = 1 + (rnd.nextFloat() - 0.5f) * rough;
                if (j == cols) {
                    p[i][j] = p[i][0];
                    continue;
                }
                p[i][j][0] = (float) (Math.sin(a) * Math.cos(c)) * rx * k;
                p[i][j][1] = (float) Math.cos(a) * ry * k;
                p[i][j][2] = (float) (Math.sin(a) * Math.sin(c)) * rz * k;
            }
        }
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) {
                float k = 1 + (rnd.nextFloat() - 0.5f) * jitter;
                float[] a = p[i][j], c = p[i][j + 1], d = p[i + 1][j + 1], e = p[i + 1][j];
                if (i > 0) smooth(a, c, d, cx, cy, cz, rx, ry, rz, k);
                if (i < rows - 1) smooth(a, d, e, cx, cy, cz, rx, ry, rz, k);
            }
    }

    private void smooth(float[] a, float[] c, float[] d, float cx, float cy, float cz, float rx, float ry, float rz, float k) {
        sp(a, cx, cy, cz, rx, ry, rz, k);
        sp(c, cx, cy, cz, rx, ry, rz, k);
        sp(d, cx, cy, cz, rx, ry, rz, k);
    }

    private void sp(float[] a, float cx, float cy, float cz, float rx, float ry, float rz, float k) {
        float nx = a[0] / (rx * rx), ny = a[1] / (ry * ry), nz = a[2] / (rz * rz);
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f;
        put(cx + a[0], cy + a[1], cz + a[2], nx / l, ny / l, nz / l, k);
    }

    /** Height field between two depths, for hills and dunes. */
    public interface Height {
        float y(float x, float z);
    }

    public void terrain(float x0, float x1, float z0, float z1, int nx, int nz, Height h) {
        for (int i = 0; i < nx; i++)
            for (int j = 0; j < nz; j++) {
                float a = x0 + (x1 - x0) * i / nx, c = x0 + (x1 - x0) * (i + 1) / nx;
                float d = z0 + (z1 - z0) * j / nz, e = z0 + (z1 - z0) * (j + 1) / nz;
                quad(a, h.y(a, e), e, c, h.y(c, e), e, c, h.y(c, d), d, a, h.y(a, d), d);
            }
    }

    /** Darkens surfaces near the ground, as if less light reached them there. Glowing parts are left alone. */
    public void groundShade(int first) {
        for (int i = first; i < n; i += STRIDE) {
            if (v[i + 9] < -0.5f) continue;
            float k = Math.max(0, Math.min(1, v[i + 1] / 1.6f));
            k = 0.74f + 0.26f * (float) Math.sqrt(k);
            v[i + 6] *= k; v[i + 7] *= k; v[i + 8] *= k;
        }
    }

    public static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 16; s += 8) r |= Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return r;
    }

    /** Appends the shadow that this mesh's triangles from first onwards cast on the ground along the light. */
    public void shadowOnto(Mesh out, int firstFloat, float lx, float ly, float lz, float y, float limit) {
        int end = n;
        for (int i = firstFloat; i < end; i += STRIDE * 3) {
            float[] q = new float[6];
            boolean ok = true;
            for (int k = 0; k < 3; k++) {
                int o = i + k * STRIDE;
                float t = (v[o + 1] - y) / ly;
                q[k * 2] = v[o] - lx * t;
                q[k * 2 + 1] = v[o + 2] - lz * t;
                if (v[o + 1] < y - 0.02f || Math.abs(q[k * 2]) > limit || Math.abs(q[k * 2 + 1]) > limit) ok = false;
            }
            if (ok) out.tri(q[0], y, q[1], q[2], y, q[3], q[4], y, q[5]);
        }
    }
}
