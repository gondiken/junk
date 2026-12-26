package shine.gfx;

/** A set of stones ready to draw: four corners each, sixteen numbers a corner. */
public final class Mesh {
    static final int F = 16, V = F * 4;
    static final int[] SIZES = {4, 4, 4, 4};
    /** What a stone is made of. */
    public static final int GLASS = 0, GOLD = 1, SILVER = 2, STONE = 3, FIRE = 4, PLASTER = 5, LINE = 6, MORTAR = 7, SHADE = 8, GLOW = 9;
    float[] d;
    public int n;
    int[] buf; int[] cnt;
    /** Lowest and highest place of each piece, to leave out what is off the screen. */
    float[] lo, hi;
    static final int PIECE = 6000;
    private int seed = 7;

    public Mesh(int room) { d = new float[Math.max(16, room) * V]; }

    private float rnd() { seed = seed * 1103515245 + 12345; return ((seed >>> 16) & 0x7fff) / 32767f; }
    public void seed(int s) { seed = s * 7919 + 13; }
    public void clear() { n = 0; }

    /** One stone. order: when it appears; bones as in the art scripts; rough: how unevenly it is cut. */
    public void add(float x, float y, float a, float w, float h, float r, float g, float b, int mat, int group, int b1, int b2, float wt, float order, float rough) {
        if ((n + 1) * V > d.length) d = java.util.Arrays.copyOf(d, d.length * 2);
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a), tx = rnd() + rnd() - 1, ty = rnd() + rnd() - 1;
        int o = n * V;
        for (int k = 0; k < 4; k++) {
            float u = k == 0 || k == 3 ? -1 : 1, v = k < 2 ? -1 : 1;
            float cx = (u * 0.5f + (rnd() - 0.5f) * rough) * w, cy = (v * 0.5f + (rnd() - 0.5f) * rough) * h;
            d[o] = x; d[o + 1] = y; d[o + 2] = order; d[o + 3] = mat + 16 * group;
            d[o + 4] = cx * ca - cy * sa; d[o + 5] = cx * sa + cy * ca; d[o + 6] = b1 + 16 * b2; d[o + 7] = wt;
            d[o + 8] = r; d[o + 9] = g; d[o + 10] = b; d[o + 11] = 1;
            d[o + 12] = u; d[o + 13] = v; d[o + 14] = tx; d[o + 15] = ty;
            o += F;
        }
        n++;
    }
    public void add(float x, float y, float a, float w, float h, int rgb, int mat) {
        add(x, y, a, w, h, lin(rgb >> 16 & 255), lin(rgb >> 8 & 255), lin(rgb & 255), mat, 0, 0, 0, 0, 0, mat == GLOW || mat == SHADE ? 0 : 0.10f);
    }
    /** One plain piece with straight edges, to lay others on. */
    public void bed(float x, float y, float w, float h, int rgb, int mat) { int o = n * V; add(x, y, 0, w, h, lin(rgb >> 16 & 255), lin(rgb >> 8 & 255), lin(rgb & 255), mat, 0, 0, 0, 0, 0, 0); for (int k = 0; k < 4; k++) d[o + k * F + 14] = d[o + k * F + 15] = 0; }
    /** See-through as a whole. */
    public void alpha(float a) { int o = (n - 1) * V; for (int k = 0; k < 4; k++) d[o + k * F + 11] = a; }

    private static final float[] LIN = new float[256];
    static { for (int i = 0; i < 256; i++) LIN[i] = (float) Math.pow(i / 255.0, 2.2); }
    public static float lin(int c) { return LIN[c]; }

    /** Reads stones written by art/pack.py. */
    public static Mesh read(byte[] b, int at, int count, float grow) {
        Mesh m = new Mesh(count); m.seed(count);
        for (int i = 0; i < count; i++, at += 16) {
            float x = s16(b, at) / 1000f, y = s16(b, at + 2) / 1000f, a = s16(b, at + 4) / 10000f;
            float w = (b[at + 6] & 255) / 500f, h = (b[at + 7] & 255) / 500f; int mt = b[at + 11] & 255, mat = mt & 15;
            float cut = mat >= PLASTER ? 1 : grow;
            m.add(x, y, a, w * cut, h * cut, lin(b[at + 8] & 255), lin(b[at + 9] & 255), lin(b[at + 10] & 255), mat, mt >> 4, b[at + 12] & 15, b[at + 13] & 15, (b[at + 14] & 255) / 255f, (b[at + 15] & 255) / 255f, mat >= PLASTER ? 0.05f : 0.10f);
        }
        return m;
    }
    public static int s16(byte[] b, int i) { return b[i] << 8 | b[i + 1] & 255; }
    public static int i32(byte[] b, int i) { return (b[i] & 255) << 24 | (b[i + 1] & 255) << 16 | (b[i + 2] & 255) << 8 | b[i + 3] & 255; }

    /** Adds all stones of another mesh, moved. */
    public void add(Mesh m, float dx, float dy, float s) {
        while ((n + m.n) * V > d.length) d = java.util.Arrays.copyOf(d, d.length * 2);
        System.arraycopy(m.d, 0, d, n * V, m.n * V);
        for (int i = n * 4; i < (n + m.n) * 4; i++) { int o = i * F; d[o] = d[o] * s + dx; d[o + 1] = d[o + 1] * s + dy; d[o + 4] *= s; d[o + 5] *= s; }
        n += m.n;
    }

    /** Gives the stones from place `from` on one colour and material. */
    public void tint(int from, float r, float g, float b, int mat) { for (int i = from * 4; i < n * 4; i++) { int o = i * F; float k = .86f + .28f * (((i / 4) * 7919 & 255) / 255f); d[o + 3] = mat; d[o + 8] = r * k; d[o + 9] = g * k; d[o + 10] = b * k; d[o + 2] = 0; } }
    /** Things on bones carry an order; on the floor it means nothing. */
    void zero(int i) { for (int k = 0; k < 4; k++) d[(i * 4 + k) * F + 3] = d[(i * 4 + k) * F + 3] % 16; }
    /** Turns, sizes (c, s) and moves the stones from `from` on; rgb below 0 keeps their colours. */
    void place(int from, float x, float y, float c, float s, int rgb) { for (int i = from * 4; i < n * 4; i++) { int o = i * F; float a = d[o], b = d[o + 1]; d[o] = x + c * a - s * b; d[o + 1] = y + s * a + c * b; a = d[o + 4]; b = d[o + 5]; d[o + 4] = c * a - s * b; d[o + 5] = s * a + c * b; if (rgb >= 0) { float k = d[o + 10] > .5f ? .3f : 1; d[o + 8] = d[o + 8] * (1 - k) + lin(rgb >> 16 & 255) * k; d[o + 9] = d[o + 9] * (1 - k) + lin(rgb >> 8 & 255) * k; d[o + 10] = d[o + 10] * (1 - k) + lin(rgb & 255) * k; } } }
    /** Things put on a page lose the numbers they carry on bones. */
    public void flat(int from) { for (int i = from; i < n; i++) zero(i); }
    public void recolour(int from, int rgb) { flat(from); place(from, 0, 0, 1, 0, rgb == 0xffc060 ? -1 : rgb); }
    public void fade(int from, float a) { for (int i = from * 4; i < n * 4; i++) d[i * F + 11] *= a; }

    /** Moves the stones to the graphics memory. Must run while drawing. */
    void upload(Gl gl) {
        int k = (n + PIECE - 1) / PIECE; buf = new int[k]; cnt = new int[k]; lo = new float[k]; hi = new float[k];
        for (int i = 0; i < k; i++) {
            int c = Math.min(PIECE, n - i * PIECE); float[] p = java.util.Arrays.copyOfRange(d, i * PIECE * V, (i * PIECE + c) * V);
            lo[i] = 1e9f; hi[i] = -1e9f; for (int j = 1; j < p.length; j += V) { lo[i] = Math.min(lo[i], p[j]); hi[i] = Math.max(hi[i], p[j]); }
            buf[i] = gl.buffer(p, p.length, false); cnt[i] = c;
        }
        if (!keep) d = null;
    }
    boolean keep;
    void free(Gl gl) { if (buf != null) for (int b : buf) gl.delete(b); buf = null; }
}
