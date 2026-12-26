package farpost.gfx;

import java.nio.ByteBuffer;

import farpost.U;

/** Sculpted people for the touchlines and stands, copied into the scenery in their own colours. */
final class Crowd {
    static final int POSES = 6;
    /** First index and count for each pose and level of detail. */
    private final int[][] range = new int[POSES * 2][2];
    private final float[][] v = new float[POSES * 2][];
    private final int[][] ix = new int[POSES * 2][];

    void part(String name, int lod, int from, int count) { int k = Integer.parseInt(name.substring(3)) * 2 + lod; range[k][0] = from; range[k][1] = count; }

    /** Takes copies out of the shared model: position, normal, shade, slot. */
    void keep(ByteBuffer vb, ByteBuffer ib) {
        for (int k = 0; k < v.length; k++) {
            int n = range[k][1], lo = Integer.MAX_VALUE, hi = 0;
            ix[k] = new int[n];
            for (int i = 0; i < n; i++) { int q = ix[k][i] = ib.getInt((range[k][0] + i) * 4); lo = Math.min(lo, q); hi = Math.max(hi, q); }
            for (int i = 0; i < n; i++) ix[k][i] -= lo;
            v[k] = new float[n == 0 ? 0 : (hi - lo + 1) * 8];
            for (int i = 0; i * 8 < v[k].length; i++) {
                int o = (lo + i) * Figure.STRIDE;
                for (int c = 0; c < 3; c++) { v[k][i * 8 + c] = vb.getFloat(o + c * 4); v[k][i * 8 + 3 + c] = vb.get(o + 12 + c) / 127f; }
                v[k][i * 8 + 6] = vb.get(o + 15) / 127f; v[k][i * 8 + 7] = vb.get(o + 19);
            }
        }
    }

    /** cols: skin, hair, top, trousers, shoes, scarf. */
    void add(Mesher m, int pose, int lod, float x, float y, float z, float turn, float size, int... cols) {
        int k = pose * 2 + lod, first = m.nv;
        float c = U.cos(turn) * size, s = U.sin(turn) * size;
        float[] p = v[k];
        for (int i = 0; i < p.length; i += 8) {
            float px = p[i], pz = p[i + 2], nx = p[i + 3], nz = p[i + 5];
            m.vert(x + px * c + pz * s, y + p[i + 1] * size, z - px * s + pz * c, (nx * c + nz * s) / size, p[i + 4], (-nx * s + nz * c) / size, U.mix(0x14161E, cols[(int) p[i + 7]], 0.35f + 0.65f * p[i + 6]));
        }
        for (int i = 0; i < ix[k].length; i += 3) m.tri(first + ix[k][i], first + ix[k][i + 1], first + ix[k][i + 2]);
    }
}
