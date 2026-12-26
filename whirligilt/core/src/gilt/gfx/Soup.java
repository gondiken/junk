package gilt.gfx;

/** Many small loose quads, gathered and drawn at once. */
public final class Soup {
    static final int[] PARTS = {3, 2, 4};
    float[] d = new float[9 * 6 * 2000];
    int n;
    float r, g, b, a = 1;
    public Soup color(float r, float g, float b, float a) { this.r = r; this.g = g; this.b = b; this.a = a; return this; }
    void corner(float x, float y, float z, float u, float v, float k) {
        if (n + 9 > d.length) d = java.util.Arrays.copyOf(d, d.length * 2);
        d[n++] = x; d[n++] = y; d[n++] = z; d[n++] = u; d[n++] = v; d[n++] = r; d[n++] = g; d[n++] = b; d[n++] = a * k;
    }
    /** A flat quad given by its corners' x and y. */
    public void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        corner(x0, y0, 0, u0, v0, 1); corner(x1, y0, 0, u1, v0, 1); corner(x1, y1, 0, u1, v1, 1); corner(x0, y0, 0, u0, v0, 1); corner(x1, y1, 0, u1, v1, 1); corner(x0, y1, 0, u0, v1, 1);
    }
    /** A grain at a place in the room, facing the camera, drawn out along (sx, sy, sz). */
    public void grain(float x, float y, float z, float size, float sx, float sy, float sz) {
        float l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz); if (l < 1e-6f) { sx = 1; sy = sz = 0; l = 1; }
        float k = size / l; float ax = sx * k + sx, ay = sy * k + sy, az = sz * k + sz;
        // Across: roughly level and at right angles.
        float cx = -sy, cy = sx, m = (float) Math.sqrt(cx * cx + cy * cy); if (m < 1e-6f) { cx = 1; cy = 0; m = 1; } cx *= size / m; cy *= size / m; float cz = 0;
        corner(x - ax - cx, y - ay - cy, z - az, 0, 0, 1); corner(x + ax - cx, y + ay - cy, z + az, 1, 0, 1); corner(x + ax + cx, y + ay + cy, z + az, 1, 1, 1);
        corner(x - ax - cx, y - ay - cy, z - az, 0, 0, 1); corner(x + ax + cx, y + ay + cy, z + az, 1, 1, 1); corner(x - ax + cx, y - ay + cy, z - az, 0, 1, 1);
    }
    /** One piece of a band lying in the room, from (a) to (b), each given by its two sides. */
    public void piece(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float ex, float ey, float ez, float u0, float u1, float k0, float k1) {
        corner(ax, ay, az, u0, 0, k0); corner(cx, cy, cz, u1, 0, k1); corner(ex, ey, ez, u1, 1, k1); corner(ax, ay, az, u0, 0, k0); corner(ex, ey, ez, u1, 1, k1); corner(bx, by, bz, u0, 1, k0);
    }
    /** A soft stroke between two cuts, each given by its two sides. */
    public void strip(float ax, float ay, float bx, float by, float cx, float cy, float ex, float ey) {
        corner(ax, ay, 0, 0.5f, 0, 1); corner(cx, cy, 0, 0.5f, 0, 1); corner(ex, ey, 0, 0.5f, 1, 1); corner(ax, ay, 0, 0.5f, 0, 1); corner(ex, ey, 0, 0.5f, 1, 1); corner(bx, by, 0, 0.5f, 1, 1);
    }
    /** A round spot lying level in the room. */
    public void lying(float x, float y, float z, float r) {
        corner(x - r, y - r, z, 0, 0, 1); corner(x + r, y - r, z, 1, 0, 1); corner(x + r, y + r, z, 1, 1, 1); corner(x - r, y - r, z, 0, 0, 1); corner(x + r, y + r, z, 1, 1, 1); corner(x - r, y + r, z, 0, 1, 1);
    }
    /** A flat field from strength k0 at the top to k1 at the bottom. */
    public void shade(float x0, float y0, float x1, float y1, float k0, float k1) {
        corner(x0, y0, 0, 0.5f, 0.5f, k0); corner(x1, y0, 0, 0.5f, 0.5f, k0); corner(x1, y1, 0, 0.5f, 0.5f, k1); corner(x0, y0, 0, 0.5f, 0.5f, k0); corner(x1, y1, 0, 0.5f, 0.5f, k1); corner(x0, y1, 0, 0.5f, 0.5f, k1);
    }
    public void clear() { n = 0; }
    public boolean empty() { return n == 0; }
}
