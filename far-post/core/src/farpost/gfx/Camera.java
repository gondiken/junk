package farpost.gfx;

import farpost.U;

/** Where we look from. Set the wish; the eye glides there. */
public final class Camera {
    public float x, y = 2, z = 20, tx, ty = 1, tz, half = 0.3f, near = 0.3f;
    public float wx, wy, wz, wtx, wty, wtz, wHalf = 0.3f, wNear = 0.3f;
    /** Small shake that dies away. */
    public float shake;
    /** Scenery nearer the camera than this z is left out, so the view from behind the goal is clear. */
    public float cut = -999, wCut = -999;
    private float clock;
    /** How far down the picture sits, for panels at the bottom: 0 centred. */
    public float lift, wLift;

    public void want(float x, float y, float z, float tx, float ty, float tz, float half) { wx = x; wy = y; wz = z; wtx = tx; wty = ty; wtz = tz; wHalf = half; wNear = 0.3f; wCut = -999; wLift = 0; }
    public void cut() { x = wx; y = wy; z = wz; tx = wtx; ty = wty; tz = wtz; half = wHalf; near = wNear; cut = wCut; lift = wLift; }

    public void glide(float rate, float dt) {
        float e = U.ease(rate, dt);
        x += (wx - x) * e; y += (wy - y) * e; z += (wz - z) * e; tx += (wtx - tx) * e; ty += (wty - ty) * e; tz += (wtz - tz) * e; half += (wHalf - half) * e; lift += (wLift - lift) * e;
        near = wNear; cut = wCut;
        clock += dt; shake = Math.max(0, shake - dt * 2.8f);
    }

    /** half is the tangent of half the horizontal angle: what must fit across the screen. aspect is width / height. */
    void matrices(float[] view, float[] proj, float aspect) {
        float s = shake * shake * 0.05f, a = U.sin(clock * 61) * s, b = U.sin(clock * 47 + 1) * s;
        M4.lookAt(view, x + a, y + b, z, tx + a, ty + b, tz);
        M4.perspective(proj, 2 * (float) Math.atan(half / aspect), aspect, near, 900);
        proj[9] = -lift;
    }
}
