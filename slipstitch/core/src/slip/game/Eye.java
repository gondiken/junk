package slip.game;

import slip.gfx.Cam;
import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/**
 * Where we watch from. On the way down: behind and above, turning less than the skier so that the slope stays calm to look
 * at. Before the start: in front of the skiers. After the finish: high up, looking back at the whole mountain.
 */
public final class Eye {
    public float yaw;
    /** 0 in front of the skier, 1 behind. */
    public float swing;
    /** How far the look back from above has come, 0..1. */
    public float rise;
    /** For the view from the front: turn, distance, height of the eye and of the point looked at, sideways shift. */
    public float turn = 0.35f, near = 4.6f, eyeHigh = 1.35f, lookHigh = 1.05f, frontFov = 40, aside;
    private float x, y, z, wide, rush, slope = -0.2f, dipY;
    private boolean fresh = true;
    private final float[] g = new float[3];

    public void reset() { fresh = true; rise = 0; }

    public void step(Skier s, Course c, float dt) {
        float v = s.speed();
        float run = (float) Math.atan(c.midSlope(s.z + 6 + v * 0.7f)), aim = run * 0.70f + U.clamp(s.heading, -0.9f, 0.9f) * 0.30f;
        c.height(s.x, s.z + 6, g);
        float sl = U.clamp(g[2], -0.55f, 0.1f);
        if (fresh) { yaw = aim; x = s.x; y = s.y; z = s.z; slope = sl; wide = 0; dipY = 0; fresh = false; }
        yaw += (aim - yaw) * U.ease(dt, 0.42f);
        slope += (sl - slope) * U.ease(dt, 0.5f);
        // The eye drifts a little behind sideways, and rides out bumps and jumps instead of copying them.
        x += s.vx * dt + (s.x - x) * U.ease(dt, 0.5f) - s.vx * dt * 0.12f;
        x = s.x + U.clamp(x - s.x, -1.4f, 1.4f);
        z = s.z;
        float ground = c.height(s.x, s.z, null);
        dipY += (s.y - ground - dipY) * U.ease(dt, 0.25f);
        y = ground + dipY * 0.75f;
        wide += (U.sat((v - 9) / 24) - wide) * U.ease(dt, 0.5f);
        rush += (U.sat(s.boost * 2) - rush) * U.ease(dt, 0.12f);
    }

    public void apply(Cam c, Course course) {
        float k = swing * swing * (3 - 2 * swing);
        float back = 6.1f + 1.5f * wide - 0.5f * rush, high = 3.35f + 0.25f * wide;
        // Turning round the skier from the front to the back.
        float a = yaw * k + (1 - k) * (U.PI + turn), dist = U.mix(near, back, k), sn = U.sin(a), cs = U.cos(a);
        float ground = y - slope * dist * cs * 0.92f * k;
        c.eye[0] = x - sn * dist + aside * (1 - k);
        c.eye[2] = z - cs * dist;
        c.eye[1] = U.mix(Math.max(y + eyeHigh, course.height(c.eye[0], c.eye[2], null) + 0.35f), ground + high, k);
        float far = 11.5f, tx = x + (sn * far) * k + aside * (1 - k), tz = z + cs * far * k, ty = U.mix(y + lookHigh, y + slope * far + 0.75f, k);
        c.fov = U.mix(frontFov, 60 + 17 * wide + 7 * rush, k);
        c.near = 0.3f;
        c.far = 900;
        if (rise > 0) {
            float r = rise * rise * rise * (rise * (6 * rise - 15) + 10), L = course.length, bottom = course.height(course.mid(L), L, null), top = course.height(course.mid(0), 0, null);
            float span = L, ex = course.mid(L * 0.45f) * 0.8f, ey = bottom + span * 0.50f, ez = L + span * 0.44f;
            float lx = course.mid(L * 0.5f) * 0.8f, ly = U.mix(bottom, top, 0.52f), lz = L * 0.50f;
            float q = r * r;
            c.eye[0] = U.mix(c.eye[0], ex, r);
            c.eye[1] = U.mix(c.eye[1], ey, r) + 40 * r * (1 - r);
            c.eye[2] = U.mix(c.eye[2], ez, q);
            tx = U.mix(tx, lx, r);
            ty = U.mix(ty, ly, r);
            tz = U.mix(tz, lz, r);
            c.fov = U.mix(c.fov, 41, r);
            c.near = U.clamp((c.eye[1] - course.height(c.eye[0], c.eye[2], null)) * 0.2f, 0.3f, 30);
            c.far = U.mix(900, L * 3.2f, r);
        }
        c.dir[0] = tx - c.eye[0];
        c.dir[1] = ty - c.eye[1];
        c.dir[2] = tz - c.eye[2];
    }
}
