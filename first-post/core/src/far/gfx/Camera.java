package far.gfx;

/** Perspective camera with helpers to go between the screen and the court. */
public final class Camera {
    public float x, y, z, yaw, pitch, tanV = 0.7f;
    public int w = 1, h = 1;
    public final float[] vp = new float[16];
    private final float[] v = new float[16], p = new float[16];
    public final float[] out = new float[3];

    public void size(int w, int h) {
        this.w = w;
        this.h = h;
    }

    public float aspect() {
        return w / (float) h;
    }

    public void update() {
        M4.view(v, x, y, z, yaw, pitch);
        M4.perspective(p, tanV, aspect(), 0.6f, 900);
        M4.mul(vp, p, v);
    }

    public float[] right() {
        out[0] = v[0]; out[1] = v[4]; out[2] = v[8];
        return out;
    }

    public float[] up() {
        out[0] = v[1]; out[1] = v[5]; out[2] = v[9];
        return out;
    }

    /** World point to pixels; out[2] is the clip w (positive in front of the camera). */
    public float[] project(float px, float py, float pz) {
        float cx = vp[0] * px + vp[4] * py + vp[8] * pz + vp[12];
        float cy = vp[1] * px + vp[5] * py + vp[9] * pz + vp[13];
        float cw = vp[3] * px + vp[7] * py + vp[11] * pz + vp[15];
        out[0] = (cx / cw * 0.5f + 0.5f) * w;
        out[1] = (0.5f - cy / cw * 0.5f) * h;
        out[2] = cw;
        return out;
    }

    /** Pixels to the point on the ground; out[0] = x, out[1] = z. Returns false above the horizon. */
    public boolean ground(float sx, float sy) {
        float nx = (sx / w * 2 - 1) * tanV * aspect(), ny = (1 - sy / h * 2) * tanV;
        float dx = v[0] * nx + v[1] * ny - v[2];
        float dy = v[4] * nx + v[5] * ny - v[6];
        float dz = v[8] * nx + v[9] * ny - v[10];
        if (dy > -0.01f) return false;
        float t = -y / dy;
        out[0] = x + dx * t;
        out[1] = z + dz * t;
        return true;
    }

    /** Direction of the line of sight through a pixel, into out. */
    public float[] ray(float sx, float sy) {
        float nx = (sx / w * 2 - 1) * tanV * aspect(), ny = (1 - sy / h * 2) * tanV;
        out[0] = v[0] * nx + v[1] * ny - v[2];
        out[1] = v[4] * nx + v[5] * ny - v[6];
        out[2] = v[8] * nx + v[9] * ny - v[10];
        return out;
    }
}
