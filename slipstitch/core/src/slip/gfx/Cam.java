package slip.gfx;

import slip.sim.U;

/** Where the picture is taken from. */
public final class Cam {
    public final float[] eye = {0, 5, -10}, dir = {0, -0.3f, 1}, up = {0, 1, 0};
    public float fov = 62;
    /** Shrinks the picture and moves it to a part of the screen (-1..1). */
    public float size = 1, atX, atY;
    public final float[] vp = new float[16];
    private final float[] p = new float[16], v = new float[16];
    /** Rays through the middle, one screen half to the right, one up. */
    final float[] rays = new float[16];
    public float aspect = 0.5f, near = 0.3f, far = 900;

    public void ready(int w, int h) {
        aspect = w / (float) h;
        M4.unit(dir);
        float f = fov * U.PI / 180;
        M4.perspective(p, f, aspect, near, far);
        M4.look(v, eye, dir, up);
        M4.mul(vp, p, v);
        if (size != 1 || atX != 0 || atY != 0) for (int c = 0; c < 4; c++) {
            vp[c * 4] = vp[c * 4] * size + vp[c * 4 + 3] * atX;
            vp[c * 4 + 1] = vp[c * 4 + 1] * size + vp[c * 4 + 3] * atY;
        }
        float t = (float) Math.tan(f / 2);
        for (int i = 0; i < 3; i++) {
            rays[i] = dir[i];
            rays[4 + i] = v[i * 4] * t * aspect;
            rays[8 + i] = v[i * 4 + 1] * t;
        }
    }

    /** Puts a place on the screen, 0..1 from the top left; out[2] is the distance ahead (negative: behind). */
    public void project(float x, float y, float z, float[] out) {
        float a = vp[0] * x + vp[4] * y + vp[8] * z + vp[12], b = vp[1] * x + vp[5] * y + vp[9] * z + vp[13];
        float w = vp[3] * x + vp[7] * y + vp[11] * z + vp[15];
        out[2] = w;
        w = Math.max(0.01f, U.abs(w));
        out[0] = 0.5f + 0.5f * a / w;
        out[1] = 0.5f - 0.5f * b / w;
    }
}
