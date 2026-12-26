package farpost.sim;

import farpost.U;

/** Something placed on the pitch for the ball to go through, round or into. */
public final class Thing {
    public static final int RING = 0, DISC = 1, BOX = 2, DUMMY = 3;
    public final int kind;
    /** Middle of the thing; r is the radius of rings and discs, w/h/d are half sizes of boxes. */
    public final float x0, y0, z;
    public final float r, w, h, d;
    /** Slides from side to side (or up and down) by move metres every period seconds. */
    public float moveX, moveY, period = 4;
    public int points = 1;
    /** Boxes and dummies are only in the way. Rings and discs count when the ball goes through. */
    public boolean done;
    public float x, y, flash;
    public int look;

    private Thing(int kind, float x, float y, float z, float r, float w, float h, float d) {
        this.kind = kind; x0 = this.x = x; y0 = this.y = y; this.z = z; this.r = r; this.w = w; this.h = h; this.d = d;
    }

    public static Thing ring(float x, float y, float z, float r) { return new Thing(RING, x, y, z, r, 0, 0, 0); }
    public static Thing disc(float x, float y, float r, int points) { Thing t = new Thing(DISC, x, y, 0, r, 0, 0, 0); t.points = points; return t; }
    public static Thing box(float x, float y, float z, float w, float h, float d) { return new Thing(BOX, x, y, z, 0, w, h, d); }
    public static Thing dummy(float x, float z) { return new Thing(DUMMY, x, 0.9f, z, 0.24f, 0, 0, 0); }
    public Thing moving(float mx, float my, float period) { moveX = mx; moveY = my; this.period = period; return this; }

    public Thing copy() { Thing t = new Thing(kind, x0, y0, z, r, w, h, d); t.moveX = moveX; t.moveY = moveY; t.period = period; t.points = points; t.look = look; return t; }

    /** The same thing on a pitch laid out wider and longer. */
    public Thing spread(float wide, float along) { Thing t = new Thing(kind, x0 * wide, y0, z * along, r, w * wide, h, d); t.moveX = moveX * wide; t.moveY = moveY; t.period = period; t.points = points; t.look = look; return t; }

    public void at(float clock) {
        float s = moveX == 0 && moveY == 0 ? 0 : U.sin(clock * U.TAU / period);
        x = x0 + moveX * s; y = y0 + moveY * s;
    }

    /** Returns 1 when the ball has just gone through, 2 when it hit the thing, otherwise 0. */
    int meet(Ball b, float pz, float px, float py) {
        if (kind == RING || kind == DISC) {
            boolean crossed = pz > z && b.z <= z;
            if (kind == RING) {
                // The rim is solid.
                float dx = b.x - x, dy = b.y - y, q = U.len(dx, dy);
                if (q > 1e-4f) {
                    float ex = dx / q * (q - r), ey = dy / q * (q - r), ez = b.z - z, l = U.sqrt(ex * ex + ey * ey + ez * ez);
                    if (l < 0.05f + Goal.BALL * 0.8f && l > 1e-4f && b.vx * ex + b.vy * ey + b.vz * ez < 0) {
                        // A brush on the way through is forgiven.
                        if (q < r) { if (crossed && !done) { done = true; return 1; } return 0; }
                        b.hit(ex / l, ey / l, ez / l, 0.45f, 0.3f);
                        return 2;
                    }
                }
            }
            if (crossed && !done) {
                float t = (pz - z) / Math.max(1e-6f, pz - b.z), cx = U.lerp(px, b.x, t) - x, cy = U.lerp(py, b.y, t) - y;
                if (cx * cx + cy * cy < r * r) { done = true; return 1; }
            }
            return 0;
        }
        if (kind == DUMMY) return capsule(b, x, z, 0.2f, 1.72f, 0.2f, 0.4f) ? 2 : 0;
        float nx = U.clamp(b.x, x - w, x + w), ny = U.clamp(b.y, y - h, y + h), nz = U.clamp(b.z, z - d, z + d);
        float dx = b.x - nx, dy = b.y - ny, dz = b.z - nz, l = U.sqrt(dx * dx + dy * dy + dz * dz);
        if (l > Goal.BALL) return 0;
        if (l < 1e-4f) { dz = 1; l = 1; dx = dy = 0; }
        if (b.vx * dx + b.vy * dy + b.vz * dz >= 0) return 0;
        b.hit(dx / l, dy / l, dz / l, 0.5f, 0.35f);
        return 2;
    }

    /** An upright post with round ends: people, dummies. */
    static boolean capsule(Ball b, float x, float z, float y0, float y1, float r, float e) {
        float cy = U.clamp(b.y, y0, y1), dx = b.x - x, dy = b.y - cy, dz = b.z - z, l = U.sqrt(dx * dx + dy * dy + dz * dz);
        if (l > r + Goal.BALL || l < 1e-5f || b.vx * dx + b.vy * dy + b.vz * dz >= 0) return false;
        b.hit(dx / l, dy / l, dz / l, e, 0.5f);
        return true;
    }
}
