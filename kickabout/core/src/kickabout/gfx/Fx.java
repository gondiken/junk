package kickabout.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import kickabout.U;

/** Flat markers on the grass and soft sprites: control ring, pass target, trail, dust, net. Rebuilt every frame. */
final class Fx {
    static final int MAX = 1500, STRIDE = 28;
    static final int RING = 0, DISC = 1, ARROW = 2, PLAIN = 3;
    private final ByteBuffer vb = ByteBuffer.allocateDirect(MAX * 4 * STRIDE).order(ByteOrder.nativeOrder());
    private final int[] mesh;
    private int n;

    Fx(Gl gl) {
        mesh = gl.mesh(STRIDE, new int[][]{{3, 0, 0}, {3, 0, 12}, {4, 1, 24}});
        ByteBuffer ib = ByteBuffer.allocateDirect(MAX * 24).order(ByteOrder.nativeOrder());
        for (int i = 0; i < MAX; i++) { int b = i * 4; ib.putInt(b).putInt(b + 1).putInt(b + 2).putInt(b).putInt(b + 2).putInt(b + 3); }
        ib.flip();
        gl.upload(mesh, null, vb.capacity(), ib, MAX * 24, true);
    }

    void begin() { n = 0; vb.clear(); }

    private void v(float x, float y, float z, float u, float w, float k, int argb) {
        vb.putFloat(x).putFloat(y).putFloat(z).putFloat(u).putFloat(w).putFloat(k);
        vb.put((byte) (argb >> 16)).put((byte) (argb >> 8)).put((byte) argb).put((byte) (argb >>> 24));
    }

    static int a(int rgb, float alpha) { return ((int) (U.clamp(alpha, 0, 1) * 255) << 24) | (rgb & 0xFFFFFF); }

    /** Decal on the ground, turned by ang. */
    void ground(float x, float z, float r, float ang, int kind, float param, int argb) {
        if (n >= MAX) return;
        float c = U.cos(ang) * r, s = U.sin(ang) * r, k = kind + param * 0.9f, y = 0.03f;
        v(x - c + s, y, z - s - c, -1, -1, k, argb); v(x + c + s, y, z + s - c, 1, -1, k, argb);
        v(x + c - s, y, z + s + c, 1, 1, k, argb); v(x - c - s, y, z - s + c, -1, 1, k, argb);
        n++;
    }

    /** Camera-facing sprite. */
    void sprite(World w, float x, float y, float z, float r, int kind, float param, int argb) {
        if (n >= MAX) return;
        float[] m = w.view;
        float rx = m[0] * r, ry = m[4] * r, rz = m[8] * r, ux = m[1] * r, uy = m[5] * r, uz = m[9] * r, k = kind + param * 0.9f;
        v(x - rx - ux, y - ry - uy, z - rz - uz, -1, -1, k, argb); v(x + rx - ux, y + ry - uy, z + rz - uz, 1, -1, k, argb);
        v(x + rx + ux, y + ry + uy, z + rz + uz, 1, 1, k, argb); v(x - rx + ux, y - ry + uy, z - rz + uz, -1, 1, k, argb);
        n++;
    }

    /** A tumbling scrap of paper. */
    void flake(float x, float y, float z, float r, float turn, float spin, int argb) {
        if (n >= MAX) return;
        float k = PLAIN, c = U.cos(turn) * r, s = U.sin(turn) * r, h = U.cos(spin) * r * 0.7f, d = U.sin(spin) * r * 0.7f;
        v(x - c, y - h, z - s - d, 0, 0, k, argb); v(x + c, y - h, z + s - d, 0, 0, k, argb); v(x + c, y + h, z + s + d, 0, 0, k, argb); v(x - c, y + h, z - s + d, 0, 0, k, argb);
        n++;
    }

    void strip(float x0, float y0, float z0, float x1, float y1, float z1, float w, int argb0, int argb1) {
        if (n >= MAX) return;
        float k = PLAIN;
        v(x0, y0 - w, z0, 0, 0, k, argb0); v(x1, y1 - w, z1, 0, 0, k, argb1); v(x1, y1 + w, z1, 0, 0, k, argb1); v(x0, y0 + w, z0, 0, 0, k, argb0);
        n++;
    }

    void flush(Gl gl) {
        if (n == 0) return;
        vb.flip();
        gl.upload(mesh, vb, n * 4 * STRIDE, null, 0, true);
        gl.draw(mesh, 0, n * 6);
    }
}
