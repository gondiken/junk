package trip.gfx;

/** Collects quads. Places are in pixels from the top left of whatever is painted into. */
public final class Batch {
    public int[] d = new int[8 * 4 * 512];
    public int n;
    public int one = 0xffffffff, two = 0xffffffff;
    public float ca = 1, sa;

    private static int f(float v) { return Float.floatToRawIntBits(v); }
    public static int rgb(int hex, float a) {
        return (hex >> 16 & 255) | (hex >> 8 & 255) << 8 | (hex & 255) << 16 | Math.max(0, Math.min(255, Math.round(a * 255))) << 24;
    }
    public Batch ink(int hex, float a) { one = rgb(hex, a); return this; }
    public Batch ink2(int hex, float a) { two = rgb(hex, a); return this; }

    public void corner(float x, float y, float u, float v) {
        if ((n + 1) * 8 > d.length) d = java.util.Arrays.copyOf(d, d.length * 2);
        int o = n++ * 8;
        d[o] = f(x); d[o + 1] = f(y); d[o + 2] = f(u); d[o + 3] = f(v); d[o + 4] = f(ca); d[o + 5] = f(sa); d[o + 6] = one; d[o + 7] = two;
    }
    public void box(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        corner(x0, y0, u0, v0); corner(x1, y0, u1, v0); corner(x1, y1, u1, v1); corner(x0, y1, u0, v1);
    }
    /** A turned box: its middle, half sizes along its own axes, and the angle. */
    public void spun(float x, float y, float hw, float hh, float a, float u0, float v0, float u1, float v1) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        corner(x - c * hw + s * hh, y - s * hw - c * hh, u0, v0);
        corner(x + c * hw + s * hh, y + s * hw - c * hh, u1, v0);
        corner(x + c * hw - s * hh, y + s * hw + c * hh, u1, v1);
        corner(x - c * hw - s * hh, y - s * hw + c * hh, u0, v1);
    }
    public void draw(Gl gl) { if (n > 0) gl.quads(d, n); n = 0; one = two = 0xffffffff; ca = 1; sa = 0; }
}
