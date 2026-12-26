package slip.gfx;

import slip.sim.U;

/** Sews simple shapes together: 15 numbers a corner (place, facing, thread, texture, colour). */
final class Mesh {
    static final int[] SIZES = {3, 3, 3, 2, 4};
    static final int N = 15;
    float[] v = new float[N * 1024];
    int[] ix = new int[4096];
    int n, m;
    /** Colour number, brightness and cloth for what follows. */
    int col = 0;
    float dark = 1;
    int cloth = 0;

    Mesh with(int col, float dark, int cloth) { this.col = col; this.dark = dark; this.cloth = cloth; return this; }

    int point(float x, float y, float z, float nx, float ny, float nz, float tx, float ty, float tz, float u, float w) {
        if ((n + 1) * N > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        int o = n * N;
        float l = 1 / Math.max(1e-6f, U.sqrt(nx * nx + ny * ny + nz * nz));
        v[o] = x; v[o + 1] = y; v[o + 2] = z;
        v[o + 3] = nx * l; v[o + 4] = ny * l; v[o + 5] = nz * l;
        l = 1 / Math.max(1e-6f, U.sqrt(tx * tx + ty * ty + tz * tz));
        v[o + 6] = tx * l; v[o + 7] = ty * l; v[o + 8] = tz * l;
        v[o + 9] = u; v[o + 10] = w;
        v[o + 11] = col; v[o + 12] = dark; v[o + 13] = cloth; v[o + 14] = 0;
        return n++;
    }

    void tri(int a, int b, int c) {
        if (m + 3 > ix.length) ix = java.util.Arrays.copyOf(ix, ix.length * 2);
        ix[m++] = a; ix[m++] = b; ix[m++] = c;
    }

    void quad(int a, int b, int c, int d) { tri(a, b, c); tri(a, c, d); }

    /** A round rod; threads are wound round it. */
    void rod(float ax, float ay, float az, float bx, float by, float bz, float ra, float rb, int seg) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, L = U.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= L; dy /= L; dz /= L;
        float px = U.abs(dy) > 0.9f ? 1 : 0, py = U.abs(dy) > 0.9f ? 0 : 1;
        float ux = py * dz, uy = -px * dz, uz = px * dy - py * dx;
        float l = 1 / U.sqrt(ux * ux + uy * uy + uz * uz);
        ux *= l; uy *= l; uz *= l;
        float wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
        int first = n;
        for (int i = 0; i <= seg; i++) {
            float a = i * 2 * U.PI / seg, c = U.cos(a), s = U.sin(a);
            float nx = ux * c + wx * s, ny = uy * c + wy * s, nz = uz * c + wz * s;
            float tx = -ux * s + wx * c, ty = -uy * s + wy * c, tz = -uz * s + wz * c;
            point(ax + nx * ra, ay + ny * ra, az + nz * ra, nx, ny, nz, tx, ty, tz, i * 2f / seg, 0);
            point(bx + nx * rb, by + ny * rb, bz + nz * rb, nx, ny, nz, tx, ty, tz, i * 2f / seg, L * 3.4f);
        }
        for (int i = 0; i < seg; i++) { int o = first + i * 2; quad(o, o + 2, o + 3, o + 1); }
        int cap = point(bx, by, bz, dx, dy, dz, ux, uy, uz, 0, 0);
        for (int i = 0; i < seg; i++) tri(cap, first + i * 2 + 1, first + i * 2 + 3);
    }

    /** A stuffed ball; lump makes it uneven. */
    void ball(float cx, float cy, float cz, float rx, float ry, float rz, int seg, float lump, int seed) {
        int rows = seg / 2, first = n;
        for (int j = 0; j <= rows; j++) for (int i = 0; i <= seg; i++) {
            float a = i * 2 * U.PI / seg, b = j * U.PI / rows, s = U.sin(b);
            float nx = s * U.cos(a), ny = U.cos(b), nz = s * U.sin(a);
            float k = 1 + lump * U.noise(U.cos(a) * s * 1.7f + 9, ny * 1.7f + nz * 1.1f + 5, seed);
            point(cx + nx * rx * k, cy + ny * ry * k, cz + nz * rz * k, nx / rx, ny / ry, nz / rz, -U.sin(a), 0, U.cos(a), i * 3f / seg, b * Math.max(rx, ry) * 2.2f);
        }
        for (int j = 0; j < rows; j++) for (int i = 0; i < seg; i++) {
            int o = first + j * (seg + 1) + i;
            quad(o, o + 1, o + seg + 2, o + seg + 1);
        }
    }

    /** A flat piece of cloth, four corners in order round it, threads from a to b; seen from both sides. */
    void sheet(float[] a, float[] b, float[] c, float[] d, float scale) {
        float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], wx = d[0] - a[0], wy = d[1] - a[1], wz = d[2] - a[2];
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        float lu = U.sqrt(ux * ux + uy * uy + uz * uz) * scale, lw = U.sqrt(wx * wx + wy * wy + wz * wz) * scale;
        int p = point(a[0], a[1], a[2], nx, ny, nz, ux, uy, uz, 0, 0);
        point(b[0], b[1], b[2], nx, ny, nz, ux, uy, uz, lu, 0);
        point(c[0], c[1], c[2], nx, ny, nz, ux, uy, uz, lu, lw);
        point(d[0], d[1], d[2], nx, ny, nz, ux, uy, uz, 0, lw);
        quad(p, p + 1, p + 2, p + 3);
    }

    /** One fat stitch from a to b, bowed upwards, wide in the middle. */
    void stitch(float ax, float ay, float az, float bx, float by, float bz, float wide, float bow, int parts) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, L = U.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= L; dy /= L; dz /= L;
        // Sideways, level with the ground.
        float sx = dz, sz = -dx, l = U.sqrt(sx * sx + sz * sz);
        if (l < 1e-3f) { sx = 1; sz = 0; l = 1; }
        sx /= l; sz /= l;
        float ux = -dy * sz, uy = dz * sx - dx * sz, uz = dy * sx;
        if (uy > 0 == false) { ux = -ux; uy = -uy; uz = -uz; }
        ux = dy * sz * -1; uz = dy * sx; uy = dx * sz - dz * sx;
        if (uy < 0) { ux = -ux; uy = -uy; uz = -uz; }
        int first = n;
        for (int i = 0; i <= parts; i++) {
            float t = i / (float) parts, w = wide * (0.42f + 0.58f * U.sin(U.PI * U.clamp(t * 0.8f + 0.12f, 0, 1))) * (i == parts ? 0.35f : 1), h = bow * 4 * t * (1 - t);
            float x = ax + dx * L * t + ux * h, y = ay + dy * L * t + uy * h, z = az + dz * L * t + uz * h;
            float b = (0.5f - t) * 1.1f;
            point(x - sx * w, y, z - sz * w, ux * 0.55f - sx - dx * b, uy * 0.55f - dy * b, uz * 0.55f - sz - dz * b, dx, dy, dz, t * L * 0.6f, 0.0f);
            point(x + ux * w * 0.75f, y + uy * w * 0.75f, z + uz * w * 0.75f, ux - dx * b, uy - dy * b, uz - dz * b, dx, dy, dz, t * L * 0.6f, 0.19f);
            point(x + sx * w, y, z + sz * w, ux * 0.55f + sx - dx * b, uy * 0.55f - dy * b, uz * 0.55f + sz - dz * b, dx, dy, dz, t * L * 0.6f, 0.38f);
        }
        for (int i = 0; i < parts; i++) {
            int o = first + i * 3;
            quad(o, o + 1, o + 4, o + 3);
            quad(o + 1, o + 2, o + 5, o + 4);
        }
    }

    int vbo = -1, ibo = -1;

    void upload(Gl gl) {
        vbo = gl.buffer(v, n * N, false);
        ibo = gl.indices(java.util.Arrays.copyOf(ix, m));
    }
}
