package gh.gfx;

/** A camera looking down the sheet. x to the right, y up, z toward the house. */
public final class Camera {
    public float x, y, z, pitch, yaw;
    /** Half the width of the view at distance 1. */
    public float wide = 0.2f;
    public final float[] vp = new float[16];
    private final float[] v = new float[16], p = new float[16];
    private float w, h, fx, fy, fz, rx, rz, ux, uy, uz;

    public void set(float x, float y, float z, float pitch, float yaw) { this.x = x; this.y = y; this.z = z; this.pitch = pitch; this.yaw = yaw; }

    public void update(int w, int h) {
        this.w = w; this.h = h;
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch), cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        fx = sy * cp; fy = -sp; fz = cy * cp;
        rx = cy; rz = -sy;
        ux = sy * sp; uy = cp; uz = cy * sp;
        v[0] = rx; v[4] = 0; v[8] = rz; v[12] = -(rx * x + rz * z);
        v[1] = ux; v[5] = uy; v[9] = uz; v[13] = -(ux * x + uy * y + uz * z);
        v[2] = -fx; v[6] = -fy; v[10] = -fz; v[14] = fx * x + fy * y + fz * z;
        v[3] = v[7] = v[11] = 0; v[15] = 1;
        float a = w / (float) h;
        M4.perspective(p, wide / a, a, 0.4f, 60);
        M4.mul(vp, p, v);
    }

    /** Screen place of a point, in pixels from the top left; out[2] is its distance. */
    public void project(float px, float py, float pz, float[] out) {
        float dx = px - x, dy = py - y, dz = pz - z;
        float d = dx * fx + dy * fy + dz * fz, r = dx * rx + dz * rz, u = dx * ux + dy * uy + dz * uz;
        d = Math.max(d, 0.01f);
        out[0] = w / 2 + r / d / wide * w / 2;
        out[1] = h / 2 - u / d / wide * w / 2;
        out[2] = d;
    }

    /** The point of the ice under a place on the screen. */
    public void ice(float sx, float sy, float[] out) {
        float a = (sx - w / 2) / (w / 2) * wide, b = (h / 2 - sy) / (w / 2) * wide;
        float dx = fx + rx * a + ux * b, dy = fy + uy * b, dz = fz + rz * a + uz * b;
        float t = dy < -1e-4f ? -y / dy : 100;
        out[0] = x + dx * t; out[1] = z + dz * t;
    }

    /** Stands where the ice at z0 appears at height s0 of the screen and z1 at s1 (1 is the top edge, -1 the bottom), on the middle line. */
    public void frame(float z0, float s0, float z1, float s1, float pitch, int w, int h) {
        this.pitch = pitch; yaw = 0; x = 0;
        double t = wide * h / w;
        double a0 = pitch - Math.atan(s0 * t), a1 = pitch - Math.atan(s1 * t);
        // y = (z0 - z) tan a0 = (z1 - z) tan a1
        double k0 = Math.tan(a0), k1 = Math.tan(a1);
        z = (float) ((z0 * k0 - z1 * k1) / (k0 - k1));
        y = (float) ((z0 - z) * k0);
    }

    public void mix(Camera a, Camera b, float t) {
        x = a.x + (b.x - a.x) * t; y = a.y + (b.y - a.y) * t; z = a.z + (b.z - a.z) * t;
        pitch = a.pitch + (b.pitch - a.pitch) * t; yaw = a.yaw + (b.yaw - a.yaw) * t; wide = a.wide + (b.wide - a.wide) * t;
    }

    public void copy(Camera o) { mix(o, o, 0); }
}
