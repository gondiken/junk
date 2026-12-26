package wax.gfx;

import wax.sim.U;

/** The old turtle who teaches sailing: seen from above like the turtles on the cloths, made of one shell, four fins and a head. */
public final class Turtle {
    private static final float[] SKIN = {0.42f, 0.80f, 0.10f}, SHELL = {0.10f, 0.85f, 0.50f};
    /** Where it swims, where it points, and how strongly it beats its fins. */
    public float x, y, heading, beat = 1;
    private float phase, look, blink;
    private boolean placed;

    /** Swims after a place at a limited pace, so that it never jumps. */
    public void follow(float tx, float ty, float th, float dt) {
        if (!placed || (tx - x) * (tx - x) + (ty - y) * (ty - y) > 60 * 60) {
            x = tx;
            y = ty;
            heading = th;
            placed = true;
        }
        float ox = x, oy = y;
        x += (tx - x) * U.ease(dt, 0.45f);
        y += (ty - y) * U.ease(dt, 0.45f);
        float dx = x - ox, dy = y - oy, v = U.sqrt(dx * dx + dy * dy) / Math.max(1e-4f, dt);
        float to = v > 1.5f ? (float) Math.atan2(dx, dy) : th;
        heading = U.wrap(heading + U.clamp(U.wrap(to - heading), -3.4f * dt, 3.4f * dt));
        beat += (U.clamp(0.7f + v * 0.09f, 0.7f, 1.6f) - beat) * U.ease(dt, 0.3f);
        move(dt);
    }

    public void lost() { placed = false; }

    public void move(float dt) {
        phase += dt * 3.1f * beat;
        blink += dt;
        look = 0.22f * U.sin(phase * 0.23f) + 0.10f * U.sin(phase * 0.61f);
    }

    /** r is about half its length; on the water y runs up, on the screen down. grow &gt; 0 lays a pale rim under it. */
    public void draw(Paint p, float x, float y, float z, float r, float heading, boolean screen, float cover) {
        for (int pass = 0; pass < 2; pass++) {
            boolean rim = pass == 0;
            // A long stroke back and a quicker one forward.
            float s = U.sin(phase + 0.45f * U.sin(phase));
            for (int k = -1; k <= 1; k += 2) {
                fin(p, "paddle", x, y, z, r, heading, screen, cover, rim, k * 0.34f, -0.66f, 0.40f, k * (2.30f + 0.28f * U.sin(phase + 1.8f)), k);
                fin(p, "flipper", x, y, z, r, heading, screen, cover, rim, k * 0.42f, 0.46f, 0.66f, k * (1.20f + 0.52f * s), k);
            }
            dye(p, SKIN, cover, rim);
            part(p, "face", x, y, z, r, heading, screen, 0.05f * U.sin(look), 0.98f, 0.42f, look, 1, rim);
            dye(p, SHELL, cover, rim);
            part(p, "shell", x, y, z, r, heading, screen, 0, 0, 0.98f, 0.03f * s, 1, rim);
        }
        // Dark eyes on both sides of the head; now and then they close.
        if (blink % 3.7f < 0.14f) return;
        float c = U.cos(look), t = U.sin(look);
        for (int k = -1; k <= 1; k += 2) {
            float ex = k * 0.155f, ey = 0.10f;
            p.wax(cover).kind(Paint.DISC, 0.1f, 0);
            spot(p, x, y, z, r, heading, screen, ex * c + ey * t, 0.98f + ey * c - ex * t, 0.062f);
            p.dye(1.2f, 0.7f, 0.5f, cover).kind(Paint.DISC, 0.1f, 0);
            spot(p, x, y, z, r, heading, screen, ex * c + ey * t, 0.985f + ey * c - ex * t, 0.040f);
        }
    }

    private static void dye(Paint p, float[] d, float cover, boolean rim) {
        if (rim) p.wax(cover); else p.dye(d[0], d[1], d[2], cover);
    }

    /** A fin of a given length, turned about its root; angles run clockwise from ahead. */
    private static void fin(Paint p, String name, float x, float y, float z, float r, float h, boolean screen, float cover, boolean rim, float rx, float ry, float len, float a, int side) {
        dye(p, SKIN, cover, rim);
        float q = len * 0.80f;
        part(p, name, x, y, z, r, h, screen, rx + U.sin(a) * q, ry + U.cos(a) * q, len, a - side * U.PI / 2, side, rim);
    }

    private static void part(Paint p, String name, float x, float y, float z, float r, float h, boolean screen, float ox, float oy, float size, float turn, int side, boolean rim) {
        float c = U.cos(h), s = U.sin(h), wx = (ox * c + oy * s) * r, wy = (oy * c - ox * s) * r;
        p.piece(name, x + wx, screen ? y - wy : y + wy, z, size * r / 0.86f, h + turn, screen, side < 0, rim ? 0.24f : 0);
    }

    private static void spot(Paint p, float x, float y, float z, float r, float h, boolean screen, float ox, float oy, float size) {
        float c = U.cos(h), s = U.sin(h), wx = (ox * c + oy * s) * r, wy = (oy * c - ox * s) * r;
        p.disc(x + wx, screen ? y - wy : y + wy, z, size * r);
    }
}
