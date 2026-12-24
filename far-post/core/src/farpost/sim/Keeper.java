package farpost.sim;

import farpost.Rng;
import farpost.U;

/**
 * A goalkeeper. The same body and reach whoever is in charge; only the decisions differ.
 * A dive is a dip and side steps, a push, a real flight of the hips under gravity, then the ground and a short slide.
 */
public final class Keeper {
    public static final int READY = 0, DIVE = 1;
    public static final float Z = 0.42f, REST_Y = 1.02f, HIPS = 0.80f;
    /** Hips to gloves at full stretch, and how high the hips lie once the keeper is down on one side. */
    static final float REACH = 1.22f, DOWN = 0.20f;
    /** The middle of the body: across the goal, and hip height. Then the gloves. */
    public float x, y, hx, hy;
    /** Where the body was when the save began, and where the gloves are going. */
    public float startX, fromX, tx, ty;
    public int state;
    /** Seconds since the save began; when the feet leave the grass; when the gloves are there; when the body lands. */
    public float t, push, arrive, land;
    /** 1 is a sound professional; how wide a ball the gloves still stop. */
    public float agility = 1f, hands = 0.22f;
    public boolean holding, touched, computer = true;
    /** True when the ball is close enough to stop on the feet. */
    public boolean standing;
    /** Seconds with the ball in the gloves: it is drawn in from wherever it was caught. */
    private float held;
    /** Seconds before a computer keeper moves, and how much of a bend is spotted straight away (0..1). */
    public float reaction = 0.3f, read = 0.5f, error = 0.1f;
    /** Metres a second along the line before the save, for the footwork. */
    public float drift;
    private float seen, noiseX, noiseY, strayX, steps, vx, vy, offX, offY, began;
    private boolean decided, level;
    private int looks;
    public float homeX;
    private final float[] hit = new float[3], flat = new float[3];
    private final Ball g = new Ball();

    public void reset(float home, Rng r) {
        homeX = home; x = startX = fromX = hx = tx = home; y = HIPS; hy = ty = REST_Y;
        state = READY; held = t = began = drift = 0; land = 9; holding = touched = decided = level = standing = false; seen = 0;
        noiseX = r.gauss() * error; noiseY = r.gauss() * error * 0.6f; strayX = r.range(-1, 1);
    }

    /** level 0 (gentle) to 1 (as good as it gets). */
    public void skill(float level) {
        reaction = U.lerp(0.40f, 0.24f, level); read = U.lerp(0.10f, 0.70f, level); error = U.lerp(0.46f, 0.16f, level);
        agility = U.lerp(0.80f, 1.04f, level); hands = U.lerp(0.17f, 0.22f, level);
    }

    /** Metres covered on the feet before the push, and the wind of the dive. */
    public float steps() { return steps; }

    /** The quickest this keeper can have the gloves there. */
    float need(float toX, float toY) { plan(toX, toY, x, 0, -1); return arrive; }

    /** Works out the whole save from a body at from. spent: seconds of getting ready already used; left: seconds until the ball is there, or -1. */
    private void plan(float toX, float toY, float from, float spent, float left) {
        float dx = toX - from, span = Math.abs(dx), side = Math.signum(dx + 1e-5f), late = 1 / agility;
        standing = span < 0.72f;
        if (standing) {
            float hop = Math.max(0, toY - 2.0f);
            push = Math.max(0.03f, 0.07f * late - spent);
            arrive = push + (0.12f + 0.16f * span + 0.10f * Math.abs(toY - REST_Y) + 0.12f * U.smooth(0, 0.3f, hop)) * late;
            steps = dx * 0.72f; land = 9;
        } else {
            // The higher the ball, the steeper the body: hips here, gloves a full reach beyond.
            float hip = Math.min(0.26f + 0.50f * toY, 1.36f), oy = U.clamp(toY - hip, -0.5f, REACH * 0.92f), ox = U.sqrt(REACH * REACH - oy * oy);
            float far = Math.max(0.12f, span - ox), fly = Math.min(far, 1.45f);
            offX = side * Math.min(ox, span - 0.12f); offY = oy;
            float air = 0.22f + 0.15f * fly / 1.45f + 0.10f * U.smooth(1.1f, 2.2f, toY);
            steps = side * (far - fly);
            push = Math.max(0.05f, 0.13f * late - spent) + Math.abs(steps) / 2.7f * late;
            air *= U.lerp(1, late, 0.5f);
            if (left > push + air) push = Math.min(left - air, push + 0.40f);
            arrive = push + air;
            vx = side * fly / air; vy = (hip - HIPS - 0.06f + Ball.G / 2 * air * air) / air;
            // When the hips come down to the grass.
            land = push + (vy + U.sqrt(vy * vy + 2 * Ball.G * (HIPS + 0.06f - DOWN))) / Ball.G;
        }
    }

    /** Goes for a point. left: seconds until the ball gets there, or -1 when nobody knows. */
    public void dive(float toX, float toY, float left) {
        toY = U.clamp(toY, 0.12f, Goal.H + 0.03f); toX = U.clamp(toX, -Goal.HW - 0.22f, Goal.HW + 0.22f);
        if (state == DIVE && t > push - 0.03f || state == DIVE && t + began > 0.16f) {
            // In the air already: only the arms can still adjust.
            if (t > arrive) return;
            float a = U.clamp(toX - tx, -0.34f, 0.34f), c = U.clamp(toY - ty, -0.34f, 0.34f);
            // A body thrown one way cannot reach back past where it left the ground.
            if (!standing) { float side = Math.signum(vx); a = side * Math.max(side * a, Math.min(0, 0.60f - side * (tx - startX))); }
            tx += a; ty += c;
            if (!standing) { offX += a; offY += c; float l = U.len(offX, offY), m = REACH * 1.06f; if (l > m) { tx -= offX * (1 - m / l); ty -= offY * (1 - m / l); offX *= m / l; offY *= m / l; } }
            return;
        }
        if (state == READY) { state = DIVE; began = 0; fromX = x; } else began += t;
        // Nobody gets further than this from where they stood.
        toX = U.clamp(toX, x - 3.75f, x + 3.75f);
        t = 0; startX = x; tx = toX; ty = toY; seen = 0;
        plan(toX, toY, x, began, left);
        if (!standing) { ty = Math.min(ty, 1.36f + REACH * 0.92f); }
    }

    /** A person's keeper: free to change their mind as the dive begins, then only what the arms can still do. */
    public void steer(float toX, float toY, Ball b) {
        float left = -1;
        if (b != null) { g.set(b); Strike.follow(g, Z, hit); left = hit[2]; }
        if (state == DIVE && t + began > 0.16f) dive(U.clamp(toX, tx - 0.03f, tx + 0.03f), U.clamp(toY, ty - 0.03f, ty + 0.03f), left);
        else dive(toX, toY, left);
    }

    /** A computer keeper watches the ball. since: seconds from the kick. */
    void think(Ball b, float since) {
        if (!computer || b.vz > -2 || touched || since < reaction) return;
        if (decided) {
            // One late correction, for a ball that has bent away from where it seemed to be going.
            seen += Ball.DT;
            if (seen < 0.13f || b.z < 2.0f) return;
        }
        // Looking sixty times a second is plenty.
        if ((++looks & 3) != 0) return;
        g.set(b); Strike.follow(g, Z, hit);
        if (hit[2] < 0) return;
        float cx = hit[0], cy = hit[1], left = hit[2];
        g.set(b); g.wx *= 0.4f; g.wz *= 0.4f; g.wy = 0; Strike.follow(g, Z, flat);
        // The nearer the ball, the plainer its path.
        float r = Math.min(1, read + 0.35f * U.smooth(0.7f, 0.25f, left));
        float far = U.clamp(Math.abs(cx - x) / 2.6f, 0.2f, 1);
        cx = U.lerp(flat[0], cx, r) + noiseX * far; cy = U.lerp(flat[1], cy, U.lerp(0.8f, 1, r)) + noiseY * far;
        if (decided) seen = -9;
        else {
            // No need to go early; waiting shows more of the bend. The feet move across meanwhile.
            if (left > need(cx, cy) + 0.05f && since < reaction + 0.7f) { shuffle(U.clamp(cx, x - 1, x + 1), 1.5f * agility); return; }
            if (Math.abs(cx) > Goal.HW + 0.7f || cy > Goal.H + 0.6f) { standing = false; return; }
        }
        decided = true;
        dive(cx, Math.max(0.14f, cy), left);
    }

    private void shuffle(float to, float v) { float d = U.clamp(to - x, -v * Ball.DT, v * Ball.DT); drift += (d / Ball.DT - drift) * 0.05f; x += d; hx = x; }

    /** On the toes, edging along the line before the kick. */
    void wait(float clock) {
        if (state != READY) return;
        shuffle(homeX + (computer ? U.sin(clock * 0.9f + strayX * 3) * 0.16f : 0), 0.9f);
    }

    void step() {
        if (state == READY) { hx = x; hy = REST_Y; y = HIPS; return; }
        t += Ball.DT; if (holding) held += Ball.DT;
        if (standing) {
            float k = U.smooth(push * 0.4f, arrive, t), back = holding ? 0 : U.smooth(arrive + 0.22f, arrive + 0.75f, t);
            x = startX + steps * k;
            float hop = Math.max(0, ty - 2.0f), q = (t - push) / Math.max(0.1f, arrive - push);
            y = HIPS + (ty > 1.4f ? 0.12f * k * (1 - back) : 0) - 0.30f * U.smooth(0.9f, 0.2f, ty) * k * (1 - back) + (q > 0 && q < 2 ? hop * q * (2 - q) : 0);
            hx = U.lerp(U.lerp(startX, tx, k), x, back); hy = U.lerp(U.lerp(REST_Y, ty, k), REST_Y, back);
            if (holding) { float h = U.smooth(0, 0.7f, held); hx = U.lerp(hx, x, h * 0.8f); hy = U.lerp(hy, 1.12f, h); y = U.lerp(y, HIPS + 0.08f, h); }
            return;
        }
        if (t < push) {
            // Sinking on to the near foot, sliding across, coming up into the push.
            float u = t / push;
            x = startX + steps * u * u * (1.6f - 0.6f * u);
            y = HIPS - 0.12f * U.sin(U.PI * Math.min(1, u * 1.15f)) * (1 - u * 0.2f) + 0.06f * u * u;
        } else if (t < land) {
            float q = t - push;
            // Arms at full length take some of the way off.
            x = startX + steps + vx * (q - 0.45f * Math.max(0, t - arrive)); y = Math.max(DOWN, HIPS + 0.06f + vy * q - Ball.G / 2 * q * q);
        } else {
            float q = t - land;
            x = startX + steps + vx * (land - push - 0.45f * Math.max(0, land - arrive)) + vx * 0.35f * (1 - (float) Math.exp(-6.5f * q)) / 6.5f; y = DOWN + 0.05f * U.sin(Math.min(1, q / 0.16f) * U.PI);
        }
        // Arms: from in front of the chest to full stretch, then down with the body.
        float k = U.clamp((t - push * 0.55f) / Math.max(0.08f, arrive - push * 0.55f), 0, 1); k = k * (2 - k) * (0.4f + 0.6f * k);
        float side = Math.signum(vx), ox = U.lerp(side * 0.12f, offX, k), oy = U.lerp(REST_Y - HIPS, offY, k);
        if (t > arrive) { float d = U.smooth(arrive, land + 0.05f, t); ox = U.lerp(ox, side * 1.12f, d); oy = U.lerp(oy, -0.04f, d); if (holding) { float c = Math.min(U.smooth(land - 0.05f, land + 0.35f, t), U.smooth(0, 0.4f, held)); ox = U.lerp(ox, side * 0.55f, c); oy = U.lerp(oy, 0.02f, c); } }
        hx = x + ox; hy = Math.max(0.13f, y + oy);
    }

    /** Distance from the ball to the gloves, and to the rest of the body. */
    float toHands(Ball b) { return U.dist(b.x, b.y, hx, hy); }

    float toBody(Ball b) {
        if (state == READY || standing || t < push) return U.segDist(b.x, b.y, x, y - 0.65f, x, y + 0.72f);
        // Shoulder to knee, along the line the body makes.
        float ox = hx - x, oy = hy - y, l = Math.max(0.2f, U.len(ox, oy));
        ox /= l; oy /= l;
        return U.segDist(b.x, b.y, x - ox * 0.55f, Math.max(0.12f, y - oy * 0.55f), x + ox * 0.55f, y + oy * 0.55f);
    }

    /** True if the keeper touched the ball in this step. */
    boolean meet(Ball b) {
        // Judged once, as the ball comes level with the gloves.
        if (b.z > Z + 0.1f) { level = false; return false; }
        if (holding || touched || level || b.z < Z - 0.35f || b.vz > 0) return false;
        level = true;
        float h = toHands(b), v = b.speed(), reach = hands + Goal.BALL;
        boolean flying = state == DIVE && !standing;
        if (h < reach) {
            touched = true;
            // Clean, and not too fast for how stretched the arms are: held.
            if (h < reach * 0.70f && v < (flying ? 17 : 25)) { holding = true; b.vx = b.vy = b.vz = 0; b.deaden(0); return true; }
            float side = flying ? Math.signum(vx) : Math.signum(b.x - hx + 1e-4f), full = U.clamp((reach - h) / 0.10f, 0, 1);
            // Strong palms turn it away, wide and up. Fingertips only take some of the pace and shift it a little.
            float over = U.smooth(1.7f, 2.2f, b.y);
            b.vx = b.vx * U.lerp(0.75f, 0.30f, full) + side * U.lerp(1.4f, 5.2f, full);
            b.vy = b.vy * U.lerp(0.7f, 0.25f, full) + U.lerp(0.3f, 1.6f, full) + over * 3.0f * full;
            b.vz = U.lerp(b.vz * 0.72f, U.lerp(3.2f, -1.5f, over), U.smooth(0, 0.6f, full)); b.deaden(0.3f);
            return true;
        }
        if (toBody(b) < 0.18f + Goal.BALL) {
            touched = true;
            b.vz = Math.abs(b.vz) * 0.28f; b.vx = b.vx * 0.4f + (b.x - x) * 4; b.vy = Math.abs(b.vy) * 0.3f + 0.8f; b.deaden(0.3f);
            return true;
        }
        return false;
    }
}
