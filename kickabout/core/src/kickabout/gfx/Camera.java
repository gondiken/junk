package kickabout.gfx;

import kickabout.U;
import kickabout.sim.Pitch;

/** Eye and target, eased between shots so nothing lurches. */
public final class Camera {
    public float x = 0, y = 17, z = 40, tx, ty, tz, fov = 0.5f;
    private float gx, gy, gz, hx, hy, hz, gf = 0.5f;
    private boolean snap = true;
    /** 0 near .. 2 far, from settings. */
    public int zoom = 1;

    public void cut() { snap = true; }

    /** Anyone closer to the lens than this is left out, so nobody blocks the view of a scorer. */
    float clear;

    private void aim(float ex, float ey, float ez, float lx, float ly, float lz, float f) { gx = ex; gy = ey; gz = ez; hx = lx; hy = ly; hz = lz; gf = f; clear = 0; }

    private void ease(float rate, float dt) {
        float e = snap ? 1 : U.ease(rate, dt);
        snap = false;
        x += (gx - x) * e; y += (gy - y) * e; z += (gz - z) * e;
        tx += (hx - tx) * e; ty += (hy - ty) * e; tz += (hz - tz) * e;
        fov += (gf - fov) * e;
    }

    /** Any fixed view; used for the app icon. */
    public void fixed(float ex, float ey, float ez, float lx, float ly, float lz, float f) { aim(ex, ey, ez, lx, ly, lz, f); snap = true; ease(1, 0); }

    /** Broadcast view from the near side, following the ball with a little lead. */
    public void follow(float bx, float bz, float lead, float aspect, float dt) {
        float d = zoom == 0 ? 0.84f : zoom == 1 ? 1f : 1.2f;
        // Narrow screens step back so the same width of pitch stays visible.
        d *= U.clamp(2.0f / aspect, 0.92f, 1.35f);
        float cx = U.clamp(bx + lead, -Pitch.HL + 11 * d, Pitch.HL - (lead > 5 ? 11 - U.clamp(lead - 5, 0, 5) : 11) * d), cz = U.clamp(bz * 0.86f, -17f, 20f);
        // Low enough to see the stand and the sky line, high enough to read the gaps.
        aim(cx * 0.985f, 11.6f * d, cz + 24.2f * d, cx, 0.4f, cz - 2.6f, 0.47f);
        ease(3.4f, dt);
    }

    /** Behind the ball for penalties, looking at the goal. */
    public void penalty(float end, float dt) {
        float s = end;
        aim(s * (Pitch.HL - Pitch.SPOT - 11.5f), 4.6f, 0, s * (Pitch.HL - 2), 0.35f, 0, 0.55f);
        ease(6, dt);
    }

    /** Close on a player, drifting round slowly. */
    public void hero(float px, float pz, float t, float dt) {
        // In front of the player and close to the grass, so the face is seen with the ground behind.
        float a = 1.25f + U.sin(t * 0.4f) * 0.22f, side = px > 0 ? 1 : -1;
        aim(px + side * U.cos(a) * 7.5f, 1.9f, pz + U.sin(a) * 7.8f, px, 1.25f, pz, 0.50f);
        clear = 5;
        ease(4.2f, dt);
    }

    /** Replay: low and close, tracking the ball from near the box. */
    public void replay(float bx, float by, float bz, float end, float dt) {
        aim(U.lerp(bx, end * (Pitch.HL - 13), 0.55f), 3.4f, Math.max(11.5f, bz + 12), U.lerp(bx, end * (Pitch.HL - 3), 0.15f), 0.9f + by * 0.4f, bz * 0.92f, 0.50f);
        clear = 5;
        ease(4, dt);
    }

    /** Slow drift for menus. */
    public void menu(float t, float dt) {
        float a = U.sin(t * 0.045f) * 0.42f;
        aim(U.sin(a) * 40, 13.5f, U.cos(a) * 42 - 2, U.sin(a) * 6, 2.5f, -6, 0.60f);
        ease(3, dt);
    }

    /** Before kick-off: a slow sweep in over the ground. k runs 0..1. */
    public void intro(float k, float aspect, float dt) {
        float e = U.smooth(0, 1, k), d = U.clamp(2.0f / aspect, 0.92f, 1.35f);
        aim(U.lerp(30, 0, e), U.lerp(5.5f, 11.6f * d, e), U.lerp(25, 24.2f * d, e), U.lerp(-6, 0, e), U.lerp(3.2f, 0.4f, e), U.lerp(-14, -2.6f, e), U.lerp(0.62f, 0.47f, e));
        ease(30, dt);
    }

    /** Home screen: the figures stand to the right of the menu. */
    /** middle: where on the screen the figure stands, from -1 at the left to 1 at the right. */
    public void showcase(float cx, float cz, float t, float aspect, float middle) {
        float s = U.sin(t * 0.25f) * 0.5f, shift = 1.78f * middle * aspect;
        aim(cx + s, 1.75f, cz + 7.6f, cx - shift, 1.25f, cz, 0.46f);
        snap = true;
        ease(1, 0);
    }

    private float jolt, joltT;

    /** A small nudge for a hard shot or the woodwork. */
    public void nudge(float v) { jolt = Math.max(jolt, v); }

    void matrices(float[] view, float[] proj, float aspect, float dt) {
        joltT += dt;
        jolt *= 1 - Math.min(1, dt * 7);
        float jx = U.sin(joltT * 61) * jolt, jy = U.sin(joltT * 47 + 1) * jolt;
        M4.lookAt(view, x, y, z, tx + jx, ty + jy, tz);
        M4.perspective(proj, fov * (1 - Math.min(0.03f, jolt * 0.12f)), aspect, 1.0f, 520);
    }
}
