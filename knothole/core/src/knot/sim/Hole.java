package knot.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * The land of one hole. Places are given as x (metres to the right) and d (metres down the hole from the tee); in the
 * world, z is minus d. Heights sit on a one-metre net and are read through a smooth curve, so the ball rolls evenly.
 */
public final class Hole {
    public static final int ROUGH = 0, FAIRWAY = 1, GREEN = 2, SAND = 3, WATER = 4, SMOOTH = 5, DISC = 6, ROCK = 7;
    /** Net lines behind the tee, and half the width. */
    public static final int BACK = 34;

    public final int world, par;
    public final int half, length, nx, nd;
    /** What the wild land was grown from. */
    public int seed;
    /** Heights on the net. */
    public final float[] h;
    /** Signed distances in metres on a half-metre net, positive inside: fairway, green, sand, smooth ground. */
    public final float[][] area = new float[4][];
    public final int ax, ad;
    public float water = -1000;
    public float cupX, cupY, cupZ, teeX, teeY, teeZ;
    /** Wind over the ground, metres a second. */
    public float windX, windZ;
    public float gravity = 9.81f, air = 1;
    public final List<Prop> props = new ArrayList<Prop>();
    /** Turning plates: x, z, radius, turn rate (radians a second), height. */
    public final List<float[]> discs = new ArrayList<float[]>();
    /** Columns of rising air: x, z, radius, speed, foot, top. */
    public final List<float[]> lifts = new ArrayList<float[]>();
    /** The way to play it: x, z of each point worth aiming for, tee first and cup last. */
    public final List<float[]> route = new ArrayList<float[]>();

    public Hole(int world, int par, int half, int length) {
        this.world = world; this.par = par; this.half = half; this.length = length;
        nx = half * 2 + 1;
        nd = length + BACK + 1;
        h = new float[nx * nd];
        ax = (nx - 1) * 2 + 1;
        ad = (nd - 1) * 2 + 1;
        for (int i = 0; i < 4; i++) {
            area[i] = new float[ax * ad];
            java.util.Arrays.fill(area[i], -50);
        }
    }

    // ---- Reading the land ------------------------------------------------------------------------------------

    /** Height and slope at a place: out gets y, dy/dx, dy/dz. */
    public void ground(float x, float z, float[] out) {
        float u = x + half, v = -z + BACK;
        u = u < 1 ? 1 : u > nx - 2.001f ? nx - 2.001f : u;
        v = v < 1 ? 1 : v > nd - 2.001f ? nd - 2.001f : v;
        int i = (int) u, j = (int) v;
        float a = u - i, b = v - j;
        if (i > nx - 3) { i = nx - 3; a = u - i; }
        if (j > nd - 3) { j = nd - 3; b = v - j; }
        float a1 = 1 - a, b1 = 1 - b;
        float wa0 = a1 * a1 * a1 / 6, wa3 = a * a * a / 6, wa1 = (3 * a * a * a - 6 * a * a + 4) / 6, wa2 = 1 - wa0 - wa1 - wa3;
        float wb0 = b1 * b1 * b1 / 6, wb3 = b * b * b / 6, wb1 = (3 * b * b * b - 6 * b * b + 4) / 6, wb2 = 1 - wb0 - wb1 - wb3;
        float da0 = -a1 * a1 / 2, da3 = a * a / 2, da1 = (3 * a * a - 4 * a) / 2, da2 = -da0 - da1 - da3;
        float db0 = -b1 * b1 / 2, db3 = b * b / 2, db1 = (3 * b * b - 4 * b) / 2, db2 = -db0 - db1 - db3;
        int o = (j - 1) * nx + i - 1;
        float y = 0, dx = 0, dd = 0;
        for (int r = 0; r < 4; r++, o += nx) {
            float p = h[o] * wa0 + h[o + 1] * wa1 + h[o + 2] * wa2 + h[o + 3] * wa3;
            float q = h[o] * da0 + h[o + 1] * da1 + h[o + 2] * da2 + h[o + 3] * da3;
            float w = r == 0 ? wb0 : r == 1 ? wb1 : r == 2 ? wb2 : wb3;
            y += p * w;
            dx += q * w;
            dd += p * (r == 0 ? db0 : r == 1 ? db1 : r == 2 ? db2 : db3);
        }
        out[0] = y;
        out[1] = dx;
        out[2] = -dd;
    }

    private final float[] tmp = new float[3];

    public synchronized float height(float x, float z) {
        ground(x, z, tmp);
        return tmp[0];
    }

    public float inside(int which, float x, float z) {
        float u = (x + half) * 2, v = (-z + BACK) * 2;
        if (u < 0 || v < 0 || u >= ax - 1 || v >= ad - 1) return -50;
        int i = (int) u, j = (int) v;
        float a = u - i, b = v - j;
        float[] s = area[which];
        int o = j * ax + i;
        return (s[o] * (1 - a) + s[o + 1] * a) * (1 - b) + (s[o + ax] * (1 - a) + s[o + ax + 1] * a) * b;
    }

    /** What the ground is made of; y and slope are those from ground(). */
    public int surface(float x, float z, float y, float slope) {
        if (y < water) return WATER;
        if (inside(1, x, z) > 0) return GREEN;
        if (inside(2, x, z) > 0) return SAND;
        for (int i = 0; i < discs.size(); i++) {
            float[] q = discs.get(i);
            float dx = x - q[0], dz = z - q[1];
            if (dx * dx + dz * dz < q[2] * q[2]) return DISC;
        }
        if (slope > 0.9f) return ROCK;
        if (inside(0, x, z) > 0) return FAIRWAY;
        if (inside(3, x, z) > 0) return SMOOTH;
        return ROUGH;
    }

    public boolean outside(float x, float z) {
        return x < -half + 2 || x > half - 2 || -z < -BACK + 2 || -z > length - 2;
    }
}
