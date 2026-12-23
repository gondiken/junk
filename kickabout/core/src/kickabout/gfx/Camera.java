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

    private void aim(float ex, float ey, float ez, float lx, float ly, float lz, float f) { gx = ex; gy = ey; gz = ez; hx = lx; hy = ly; hz = lz; gf = f; }

    private void ease(float rate, float dt) {
        float e = snap ? 1 : U.ease(rate, dt);
        snap = false;
        x += (gx - x) * e; y += (gy - y) * e; z += (gz - z) * e;
        tx += (hx - tx) * e; ty += (hy - ty) * e; tz += (hz - tz) * e;
        fov += (gf - fov) * e;
    }

    /** Broadcast view from the near side, following the ball with a little lead. */
    public void follow(float bx, float bz, float lead, float aspect, float dt) {
        float d = zoom == 0 ? 0.84f : zoom == 1 ? 1f : 1.2f;
        // Narrow screens step back so the same width of pitch stays visible.
        d *= U.clamp(2.0f / aspect, 0.92f, 1.35f);
        float cx = U.clamp(bx + lead, -Pitch.HL + 11 * d, Pitch.HL - 11 * d), cz = U.clamp(bz * 0.72f, -15f, 13.5f);
        aim(cx * 0.985f, 14.2f * d, cz + 26.5f * d, cx, 0.4f, cz - 2.2f, 0.47f);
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
        float a = 1.15f + U.sin(t * 0.35f) * 0.35f, side = px > 0 ? -1 : 1;
        aim(px + side * U.cos(a) * 9, 3.4f, pz + U.sin(a) * 9.5f, px, 1.2f, pz, 0.50f);
        ease(3.2f, dt);
    }

    /** Replay: low and close, tracking the ball from near the box. */
    public void replay(float bx, float by, float bz, float end, float dt) {
        aim(U.lerp(bx, end * (Pitch.HL - 13), 0.72f), 5.4f, Math.max(17.5f, bz + 15), U.lerp(bx, end * (Pitch.HL - 3), 0.24f), 0.9f + by * 0.3f, bz * 0.85f, 0.52f);
        ease(4, dt);
    }

    /** Slow drift for menus. */
    public void menu(float t, float dt) {
        float a = U.sin(t * 0.045f) * 0.42f;
        aim(U.sin(a) * 40, 13.5f, U.cos(a) * 42 - 2, U.sin(a) * 6, 2.5f, -6, 0.60f);
        ease(3, dt);
    }

    void matrices(float[] view, float[] proj, float aspect) {
        M4.lookAt(view, x, y, z, tx, ty, tz);
        M4.perspective(proj, fov, aspect, 1.0f, 520);
    }
}
