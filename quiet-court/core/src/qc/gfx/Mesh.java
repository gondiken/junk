package qc.gfx;

import java.util.Random;

/** Builds coloured triangles in memory. Each vertex is position, normal, colour, one "sway" value and a place in the picture atlas. */
public final class Mesh {
    public static final int[] LAYOUT = {3, 3, 4, 2};
    public static final int STRIDE = 12;
    /** Texture position that means: no picture, plain colour. */
    private static final float PLAIN = -9;
    public float[] v = new float[STRIDE * 3000];
    public int n; // floats used
    private float r = 1, g = 1, b = 1, sway;
    private float mat = PLAIN;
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
        v[n++] = mat; v[n++] = 0;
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

    /** Surfaces the scenery shader knows how to draw. */
    public static final int PLASTER = 0, PLANKS = 1, TILES = 2, STONE = 3, GLASS = 4, BARK = 5, WOODS = 6, SAND = 7, SNOW = 8, METAL = 9;

    public Mesh mat(int k) {
        mat = PLAIN - k;
        return this;
    }

    /** Pictures of leaves in assets/leaves.bin. */
    public static final int BROAD = 0, SMALL = 1, PINE = 2, FROND = 3, BLOSSOM = 4, GRASS = 5, LAVENDER = 6, FERN = 7, SNOWY = 8, AGAVE = 9, FLOWERS = 10, LONG = 11;

    private void leafy(float x, float y, float z, float nx, float ny, float nz, float k, int cell, float u, float w) {
        float keep = mat;
        put(x, y, z, nx, ny, nz, k);
        mat = keep;
        v[n - 2] = (cell % 4 + 0.012f + 0.976f * u) / 4;
        v[n - 1] = (cell / 4 + 0.012f + 0.976f * w) / 4;
    }

    /** A flat picture from corner a, with edges e (along u) and f (along v, which points down in the picture). */
    public void card(int cell, float ax, float ay, float az, float ex, float ey, float ez, float fx, float fy, float fz,
                     float nx, float ny, float nz, float top, float bottom) {
        leafy(ax + fx, ay + fy, az + fz, nx, ny, nz, bottom, cell, 0, 1);
        leafy(ax + ex + fx, ay + ey + fy, az + ez + fz, nx, ny, nz, bottom, cell, 1, 1);
        leafy(ax + ex, ay + ey, az + ez, nx, ny, nz, top, cell, 1, 0);
        leafy(ax + fx, ay + fy, az + fz, nx, ny, nz, bottom, cell, 0, 1);
        leafy(ax + ex, ay + ey, az + ez, nx, ny, nz, top, cell, 1, 0);
        leafy(ax, ay, az, nx, ny, nz, top, cell, 0, 0);
    }

    /** A rounded mass of leaves: many small pictures facing out, darker inside and underneath. */
    public void crown(int cell, float cx, float cy, float cz, float rx, float ry, float rz, int count, float size) {
        for (int i = 0; i < count; i++) {
            // Even spread over a ball, a little shuffled
            double h = 1 - 2 * (i + 0.5) / count, t = i * 2.39996 + rnd.nextFloat() * 0.6;
            float q = (float) Math.sqrt(Math.max(0, 1 - h * h));
            float nx = q * (float) Math.cos(t), ny = (float) h, nz = q * (float) Math.sin(t);
            float in = 0.62f + 0.38f * (float) Math.sqrt(rnd.nextFloat());
            float x = cx + nx * rx * in, y = cy + ny * ry * in, z = cz + nz * rz * in;
            // The card leans off the surface so that the outline is broken by leaves
            float ax = nx + rand(-0.7f, 0.7f), ay = ny + rand(-0.7f, 0.7f), az = nz + rand(-0.7f, 0.7f);
            float l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + 1e-3f;
            ax /= l; ay /= l; az /= l;
            float ux = az, uy = 0, uz = -ax;
            l = (float) Math.sqrt(ux * ux + uz * uz) + 1e-3f;
            ux /= l; uz /= l;
            float wx = ay * uz - az * uy, wy = az * ux - ax * uz, wz = ax * uy - ay * ux;
            double r = rnd.nextFloat() * 6.283;
            float c = (float) Math.cos(r), s = (float) Math.sin(r), k = size * rand(0.8f, 1.2f);
            float ex = (ux * c + wx * s) * k, ey = (uy * c + wy * s) * k, ez = (uz * c + wz * s) * k;
            float fx = (wx * c - ux * s) * k, fy = (wy * c - uy * s) * k, fz = (wz * c - uz * s) * k;
            float shade = (0.50f + 0.50f * in) * (0.70f + 0.30f * Math.max(-1, ny + 0.35f)) * rand(0.88f, 1.1f);
            card(cell, x - (ex + fx) / 2, y - (ey + fy) / 2, z - (ez + fz) / 2, ex, ey, ez, fx, fy, fz, nx, ny * 0.8f + 0.35f, nz, shade, shade);
        }
    }

    /** Upright pictures standing on the ground, crossed so that they look full from every side. */
    public void tuft(int cell, float x, float y, float z, float w, float h, int cards) {
        float a = rnd.nextFloat() * 3.14f;
        for (int i = 0; i < cards; i++) {
            float t = a + 3.14159f * i / cards, ex = (float) Math.cos(t) * w, ez = (float) Math.sin(t) * w;
            card(cell, x - ex / 2, y + h, z - ez / 2, ex, 0, ez, 0, -h, 0, 0, 1, 0, 1.05f, 0.55f);
        }
    }

    /** A leaf that arches out from a point: bends down by droop along its length and folds into a shallow V. */
    public void frond(int cell, float x, float y, float z, float angle, float length, float width, float rise, float droop, int parts) {
        float ca = (float) Math.cos(angle), sa = (float) Math.sin(angle), px = x, py = y, pz = z, pitch = rise;
        float base = sway;
        for (int i = 0; i < parts; i++) {
            float u0 = i / (float) parts, u1 = (i + 1f) / parts, st = length / parts;
            float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
            float qx = px + ca * cp * st, qy = py + sp * st, qz = pz + sa * cp * st;
            float nx = -ca * sp, ny = cp, nz = -sa * sp, sag = width * 0.22f;
            for (int s = -1; s <= 1; s += 2) {
                float ox = -sa * width / 2 * s, oz = ca * width / 2 * s, v1 = 0.5f + 0.5f * s;
                float k = s > 0 ? 1.0f : 0.84f, k0 = k * (0.55f + 0.45f * u0), k1 = k * (0.55f + 0.45f * u1);
                float mx = nx - sa * s * 0.35f, mz = nz + ca * s * 0.35f;
                sway = base * u0;
                leafy(px, py, pz, mx, ny, mz, k0, cell, u0, 0.5f);
                leafy(px + ox, py - sag, pz + oz, mx, ny, mz, k0, cell, u0, v1);
                sway = base * u1;
                leafy(qx + ox, qy - sag, qz + oz, mx, ny, mz, k1, cell, u1, v1);
                leafy(qx, qy, qz, mx, ny, mz, k1, cell, u1, 0.5f);
                sway = base * u0;
                leafy(px, py, pz, mx, ny, mz, k0, cell, u0, 0.5f);
                sway = base * u1;
                leafy(qx + ox, qy - sag, qz + oz, mx, ny, mz, k1, cell, u1, v1);
            }
            px = qx; py = qy; pz = qz;
            pitch -= droop / parts;
        }
        sway = base;
    }

    /** A sculpted piece placed as part of the scenery, with a colour for each material. */
    public void piece(Models.Piece p, int[] colors) {
        Models.Builder b = new Models.Builder();
        b.add(p, null);
        for (int i = 0; i < b.faces; i++) {
            int o = (b.f[i] & 65535) * Models.Builder.STRIDE, m = (int) b.v[o + 6];
            color(colors[m]);
            put(b.v[o], b.v[o + 1], b.v[o + 2], b.v[o + 3], b.v[o + 4], b.v[o + 5], 1);
        }
    }
}
