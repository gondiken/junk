package wax.gfx;

import wax.sim.U;

/** Looks down on the sea from the south at a fixed slant, so that the wind always comes from the top of the screen. */
public final class Cam {
    public float x, y, width = 35, slant = 0.80f;
    /** Turns the view about its middle; used only for the portrait of the boat at home. */
    public float around;
    public final float[] view = new float[16];
    private final float[] p = new float[16], l = new float[16], eye = new float[3], f = new float[3], right = new float[3], up = new float[3];
    private static final float FOV = 0.50f;
    private float tx, ty;
    public int w = 1, h = 1;

    public void set(int w, int h) {
        this.w = w;
        this.h = h;
        ty = (float) Math.tan(FOV / 2);
        tx = ty * w / h;
        float d = width / 2 / tx;
        float c = U.cos(slant), s = U.sin(slant), sa = U.sin(around), ca = U.cos(around);
        f[0] = sa * c;
        f[1] = ca * c;
        f[2] = -s;
        eye[0] = x - f[0] * d;
        eye[1] = y - f[1] * d;
        eye[2] = s * d;
        float[] u = {sa * s, ca * s, c};
        M4.perspective(p, FOV, w / (float) h, Math.max(1, d * 0.4f), d * 2.6f);
        M4.look(l, eye, f.clone(), u);
        M4.mul(view, p, l);
        right[0] = ca;
        right[1] = -sa;
        right[2] = 0;
        System.arraycopy(u, 0, up, 0, 3);
    }

    /** The place on the water under a point of the screen. */
    public void water(float sx, float sy, float[] out) {
        float a = (sx / w * 2 - 1) * tx, b = (1 - sy / h * 2) * ty;
        float dx = f[0] + right[0] * a + up[0] * b, dy = f[1] + right[1] * a + up[1] * b, dz = f[2] + right[2] * a + up[2] * b;
        float t = -eye[2] / Math.min(-0.02f, dz);
        out[0] = eye[0] + dx * t;
        out[1] = eye[1] + dy * t;
    }

    /** Where a place at sea appears on the screen. */
    public void screen(float wx, float wy, float wz, float[] out) {
        float cx = view[0] * wx + view[4] * wy + view[8] * wz + view[12], cy = view[1] * wx + view[5] * wy + view[9] * wz + view[13];
        float cw = view[3] * wx + view[7] * wy + view[11] * wz + view[15];
        out[0] = (cx / cw * 0.5f + 0.5f) * w;
        out[1] = (0.5f - cy / cw * 0.5f) * h;
    }
}
