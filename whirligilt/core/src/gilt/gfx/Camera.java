package gilt.gfx;

/** Looks down at the table. x to the right, y away, z up. */
public final class Camera {
    /** The point looked at, the distance to it, how steeply (radians) and half the width of the view at distance 1. */
    public float x, y, z, far = 1, steep = 1.05f, wide = 0.2f;
    public final float[] vp = new float[16];
    public float ex, ey, ez;
    private int w, h;
    private float ux, uy, uz, fy, fz;

    public void update(int w, int h) {
        this.w = w; this.h = h;
        float c = (float) Math.cos(steep), s = (float) Math.sin(steep);
        fy = c; fz = -s; uy = s; uz = c;
        ex = x; ey = y - fy * far; ez = z - fz * far;
        float a = w / (float) h, t = wide / a, near = far * 0.3f, end = far * 4f;
        float[] v = {1, 0, 0, 0, 0, uy, -fy, 0, 0, uz, -fz, 0, -ex, -(uy * ey + uz * ez), fy * ey + fz * ez, 1}, p = new float[16];
        M4.perspective(p, t, a, near, end);
        M4.mul(vp, p, v);
    }

    /** Pixels from the top left; out[2] is the distance. */
    public void project(float px, float py, float pz, float[] out) {
        float dx = px - ex, dy = py - ey, dz = pz - ez, d = Math.max(0.01f, dy * fy + dz * fz), u = dy * uy + dz * uz;
        out[0] = w / 2f + dx / d / wide * w / 2; out[1] = h / 2f - u / d / wide * w / 2; out[2] = d;
    }

    /** Where a place on the screen meets the level at height at. */
    public void meet(float sx, float sy, float at, float[] out) {
        float a = (sx - w / 2f) / (w / 2f) * wide, b = (h / 2f - sy) / (w / 2f) * wide, dy = fy + uy * b, dz = fz + uz * b, t = dz < -1e-4f ? (at - ez) / dz : 50;
        out[0] = ex + a * t; out[1] = ey + dy * t;
    }

    public void mix(Camera a, Camera b, float t) {
        x = a.x + (b.x - a.x) * t; y = a.y + (b.y - a.y) * t; z = a.z + (b.z - a.z) * t; steep = a.steep + (b.steep - a.steep) * t; wide = a.wide + (b.wide - a.wide) * t;
        far = (float) Math.exp(Math.log(a.far) + (Math.log(b.far) - Math.log(a.far)) * t);
    }
    public void copy(Camera o) { mix(o, o, 0); }
}
