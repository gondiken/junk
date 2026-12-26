package farpost.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import farpost.U;

/** Builds static coloured geometry: position, normal, colour. Alpha marks what the vertex is (see World shader). */
public final class Mesher {
    static final int STRIDE = 20;
    private float[] v = new float[1 << 14];
    private int[] col = new int[1 << 12];
    private int[] ix = new int[1 << 13];
    int nv, ni;
    /** Turns colours into the pigments of a place, or null to keep them. */
    Tone tone;
    private int lastIn = -1, lastOut;
    /** Vertex kind written to alpha: 255 plain, 200 glowing, 100 swaying foliage, 0..63 crowd phase. */
    public int kind = 255;
    /** What it is made of, for the surface pattern: see WORLD_F. */
    public int mat;
    private byte[] mats = new byte[1 << 12];

    int vert(float x, float y, float z, float nx, float ny, float nz, int rgb) {
        if (nv * 6 + 6 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        if (nv + 1 > col.length) col = java.util.Arrays.copyOf(col, col.length * 2);
        int o = nv * 6;
        v[o] = x; v[o + 1] = y; v[o + 2] = z; v[o + 3] = nx; v[o + 4] = ny; v[o + 5] = nz;
        if (nv + 1 > mats.length) mats = java.util.Arrays.copyOf(mats, mats.length * 2);
        mats[nv] = (byte) mat;
        if (tone != null && kind > 63) { if (rgb != lastIn) { lastIn = rgb; lastOut = tone.lay(rgb); } rgb = lastOut; }
        col[nv] = (kind << 24) | (rgb & 0xFFFFFF);
        return nv++;
    }

    void tri(int a, int b, int c) {
        if (ni + 3 > ix.length) ix = java.util.Arrays.copyOf(ix, ix.length * 2);
        ix[ni++] = a; ix[ni++] = b; ix[ni++] = c;
    }

    /** Flat quad, counter-clockwise seen from its front. */
    public void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int rgb, int rgbTop) {
        float ux = bx - ax, uy = by - ay, uz = bz - az, wx = dx - ax, wy = dy - ay, wz = dz - az;
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        float l = 1f / Math.max(1e-6f, U.sqrt(nx * nx + ny * ny + nz * nz));
        nx *= l; ny *= l; nz *= l;
        int a = vert(ax, ay, az, nx, ny, nz, rgb), b = vert(bx, by, bz, nx, ny, nz, rgb);
        int c = vert(cx, cy, cz, nx, ny, nz, rgbTop), d = vert(dx, dy, dz, nx, ny, nz, rgbTop);
        tri(a, b, c); tri(a, c, d);
    }

    public void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) { box(x0, y0, z0, x1, y1, z1, rgb, rgb); }

    public void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int top) {
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, rgb, rgb);
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, rgb, rgb);
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, rgb, rgb);
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, rgb, rgb);
        quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, top, top);
    }

    /** Smooth lathe around the y axis: rings of {y, radius}. */
    public void lathe(float x, float y, float z, int seg, int rgb, int rgbTop, float... rings) {
        int n = rings.length / 2, base = nv;
        for (int i = 0; i < n; i++) {
            float r = rings[i * 2 + 1], yy = rings[i * 2];
            int p = Math.max(0, i - 1), q = Math.min(n - 1, i + 1);
            float dy = rings[q * 2] - rings[p * 2], dr = rings[q * 2 + 1] - rings[p * 2 + 1];
            float l = Math.max(1e-5f, U.len(dy, dr)), nr = dy / l, ny = -dr / l;
            int c = U.mix(rgb, rgbTop, n == 1 ? 0 : i / (float) (n - 1));
            for (int k = 0; k <= seg; k++) {
                float a = k * U.TAU / seg;
                vert(x + U.cos(a) * r, y + yy, z + U.sin(a) * r, U.cos(a) * nr, ny, U.sin(a) * nr, c);
            }
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < seg; k++) {
            int a = base + i * (seg + 1) + k, b = a + seg + 1;
            tri(a, b, a + 1); tri(b, b + 1, a + 1);
        }
    }

    public void blob(float x, float y, float z, float r, float squash, int seg, int rgb, int top) {
        float s = r * squash;
        lathe(x, y, z, seg, rgb, top, -s, 0, -s * 0.75f, r * 0.66f, -s * 0.2f, r * 0.97f, s * 0.35f, r * 0.92f, s * 0.8f, r * 0.58f, s, 0);
    }

    /** Thin pole between two points. */
    public void pole(float x0, float y0, float z0, float x1, float y1, float z1, float r, int seg, int rgb) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, l = U.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l; dy /= l; dz /= l;
        float ax = Math.abs(dy) > 0.9f ? 1 : 0, ay = Math.abs(dy) > 0.9f ? 0 : 1;
        float ux = dy * 0 - dz * ay, uy = dz * ax, uz = dx * ay - dy * ax;
        l = U.sqrt(ux * ux + uy * uy + uz * uz); ux /= l; uy /= l; uz /= l;
        float wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
        int base = nv;
        for (int k = 0; k <= seg; k++) {
            float a = k * U.TAU / seg, c = U.cos(a), s = U.sin(a);
            float nx = ux * c + wx * s, ny = uy * c + wy * s, nz = uz * c + wz * s;
            vert(x0 + nx * r, y0 + ny * r, z0 + nz * r, nx, ny, nz, rgb);
            vert(x1 + nx * r, y1 + ny * r, z1 + nz * r, nx, ny, nz, rgb);
        }
        for (int k = 0; k < seg; k++) { int a = base + k * 2; tri(a, a + 2, a + 1); tri(a + 1, a + 2, a + 3); }
    }

    ByteBuffer verts() {
        ByteBuffer b = ByteBuffer.allocateDirect(nv * STRIDE).order(ByteOrder.nativeOrder());
        for (int i = 0; i < nv; i++) {
            int o = i * 6;
            b.putFloat(v[o]).putFloat(v[o + 1]).putFloat(v[o + 2]);
            b.put((byte) (v[o + 3] * 127)).put((byte) (v[o + 4] * 127)).put((byte) (v[o + 5] * 127)).put(mats[i]);
            int c = col[i];
            b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
        }
        b.flip();
        return b;
    }

    ByteBuffer indices() {
        ByteBuffer b = ByteBuffer.allocateDirect(ni * 4).order(ByteOrder.nativeOrder());
        for (int i = 0; i < ni; i++) b.putInt(ix[i]);
        b.flip();
        return b;
    }

    /** Uploads and returns {vao, vbo, ibo, indexCount}. */
    public int[] build(Gl gl) {
        int[] m = gl.mesh(STRIDE, new int[][]{{3, 0, 0}, {4, 2, 12}, {4, 1, 16}});
        gl.upload(m, verts(), nv * STRIDE, indices(), ni * 4, false);
        return new int[]{m[0], m[1], m[2], ni};
    }
}
