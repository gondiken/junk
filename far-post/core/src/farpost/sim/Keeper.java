package farpost.sim;

import farpost.Rng;
import farpost.U;

/** A goalkeeper. The same body, reach and speed whoever is in charge; only the decisions differ. */
public final class Keeper {
    public static final int READY = 0, DIVE = 1;
    public static final float Z = 0.42f, REST_Y = 1.12f, REACH = 2.72f;
    /** Where the feet are and where the gloves are. */
    public float x, hx, hy, startX;
    /** Where the gloves are going. */
    public float tx, ty;
    public int state;
    /** Seconds since the dive began, how long the gloves take to arrive. */
    public float t, arrive;
    /** Metres a second for the gloves; how wide a ball they can still stop. */
    public float speed = 5f, hands = 0.27f, hang = 0.12f;
    public boolean holding, touched, computer = true;
    /** Seconds before a computer keeper moves, and how much of a bend is spotted straight away (0..1). */
    public float reaction = 0.3f, read = 0.5f, error = 0.1f;
    private float seen, noiseX, noiseY, strayX;
    private boolean decided, level;
    private int looks;
    /** Steps across the goal before the kick. */
    public float homeX;
    private final float[] hit = new float[3], flat = new float[3];
    private final Ball g = new Ball();

    public void reset(float home, Rng r) {
        homeX = home; x = startX = home; hx = home; hy = REST_Y; tx = home; ty = REST_Y;
        state = READY; t = 0; holding = touched = decided = level = false; seen = 0;
        noiseX = r.gauss() * error; noiseY = r.gauss() * error * 0.7f; strayX = r.range(-1, 1);
    }

    /** level 0 (gentle) to 1 (as good as it gets). */
    public void skill(float level) {
        reaction = U.lerp(0.46f, 0.30f, level); read = U.lerp(0.10f, 0.60f, level); error = U.lerp(0.50f, 0.26f, level);
        speed = U.lerp(2.9f, 4.1f, level); hands = U.lerp(0.19f, 0.24f, level);
    }

    public void dive(float toX, float toY) {
        toY = U.clamp(toY, 0.12f, 2.42f);
        float dx = toX - x, dy = toY - 0.95f, l = U.len(dx, dy * 0.8f);
        if (l > REACH) { dx *= REACH / l; dy *= REACH / l; }
        toX = U.clamp(x + dx, -Goal.HW - 0.25f, Goal.HW + 0.25f); toY = 0.95f + dy;
        if (state == DIVE) {
            // Already going: the arms can still adjust, the body cannot turn round.
            float a = U.clamp(toX - tx, -0.55f, 0.55f), c = U.clamp(toY - ty, -0.5f, 0.5f);
            if (Math.signum(tx - x) != Math.signum(tx + a - x) && Math.abs(tx - x) > 0.5f) a = 0;
            tx += a; ty += c;
        } else {
            state = DIVE; t = 0; startX = x; tx = toX; ty = toY;
            seen = 0;
        }
        arrive = Math.max(0.16f, U.dist(startX, REST_Y, tx, ty) / speed + 0.05f);
    }

    /** A person's keeper: full freedom as the dive begins, then only what the arms can still do. */
    public void steer(float toX, float toY) {
        if (state == READY || t < 0.12f) {
            boolean fresh = state == READY;
            float from = fresh ? x : startX, was = t;
            state = READY; float keep = x; x = from;
            dive(toX, toY);
            x = keep; startX = from; t = fresh ? 0 : was;
        } else if (t < arrive + hang) dive(U.clamp(toX, tx - 0.05f, tx + 0.05f), U.clamp(toY, ty - 0.05f, ty + 0.05f));
    }

    /** A computer keeper watches the ball. since: seconds from the kick. */
    void think(Ball b, float since) {
        if (!computer || b.vz > -2 || touched) return;
        if (since < reaction) return;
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
        g.set(b); g.curl = 0; g.dip *= 0.5f; Strike.follow(g, Z, flat);
        float r = decided ? Math.min(1, read + 0.25f) : read;
        float far = U.clamp(Math.abs(cx - x) / 2.6f, 0.2f, 1);
        cx = U.lerp(flat[0], cx, r) + noiseX * far; cy = U.lerp(flat[1], cy, U.lerp(0.8f, 1, r)) + noiseY * far;
        if (decided) seen = -9;
        else {
            // No need to dive early; waiting shows more of the bend. Better keepers wait longer.
            float need = U.dist(x, REST_Y, cx, cy) / speed + 0.05f;
            if (left > need + 0.12f && since < reaction + 0.5f) { shuffle(cx, 6f); return; }
        }
        if (Math.abs(cx) > Goal.HW + 0.75f || cy > Goal.H + 0.7f) { if (decided) return; }
        decided = true;
        dive(cx, Math.max(0.14f, cy));
    }

    private void shuffle(float to, float v) { x += U.clamp(to - x, -v * Ball.DT, v * Ball.DT); hx = x; }

    /** Swaying on the line before the kick. */
    void wait(float clock) {
        if (state != READY) return;
        float to = homeX + (computer ? U.sin(clock * 0.9f + strayX * 3) * 0.16f : 0);
        shuffle(to, 0.9f);
    }

    void step() {
        if (state == READY) { hx = x; hy = REST_Y; return; }
        t += Ball.DT;
        float k = U.clamp((t - 0.04f) / (arrive - 0.04f), 0, 1), s = 1 - (1 - k) * (1 - k) * (1 - 0.35f * k);
        float gx = U.lerp(startX, tx, s), gy = U.lerp(REST_Y, ty, s);
        float fall = Math.max(0, t - arrive - hang);
        if (Math.abs(tx - startX) > 0.9f) gy = Math.max(0.16f, gy - 5.5f * fall * fall);
        else gy = U.lerp(gy, REST_Y, U.smooth(0.25f, 0.7f, fall));
        hx = gx; hy = gy;
        // The feet follow at about half the distance.
        float slide = Math.abs(tx - startX) > 0.9f ? 0.50f : 0.86f;
        x = U.lerp(startX, tx, s * slide);
    }

    /** Distance from the ball to the gloves, and to the rest of the body. */
    float toHands(Ball b) { return U.dist(b.x, b.y, hx, hy); }

    float toBody(Ball b) {
        // Hips to chest to gloves; hips sink as the keeper stretches out.
        float lean = U.clamp(Math.abs(hx - x) / 1.5f, 0, 1), hipY = U.lerp(0.85f, Math.max(0.3f, hy * 0.72f), lean);
        if (state == READY || lean < 0.35f) {
            return U.segDist(b.x, b.y, x, 0.15f, x, 1.65f);
        }
        return U.segDist(b.x, b.y, x - Math.signum(hx - x) * 0.35f, hipY * 0.75f, hx, hy);
    }

    /** True if the keeper touched the ball in this step. */
    boolean meet(Ball b) {
        // Judged once, as the ball comes level with the gloves.
        if (b.z > Z + 0.1f) { level = false; return false; }
        if (holding || touched || level || b.z < Z - 0.35f) return false;
        level = true;
        float h = toHands(b), v = b.speed();
        if (h < hands + Goal.BALL) {
            touched = true;
            // Clean and not too fast: held. Otherwise pushed away, wide of the goal rather than back in front.
            if (h < (hands + Goal.BALL) * 0.72f && v < 25) { holding = true; b.vx = b.vy = b.vz = 0; b.curl = b.dip = 0; return true; }
            float side = Math.abs(hx - startX) > 0.4f ? Math.signum(hx - startX) : Math.signum(b.x - hx + 1e-4f);
            // Barely fingertips on a fierce shot: slowed and turned, but it may still go in.
            float full = U.clamp((hands + Goal.BALL - h) / 0.10f, 0, 1);
            b.vx = b.vx * 0.35f + side * U.lerp(2.5f, 5.5f, full); b.vy = b.vy * 0.3f + U.lerp(0.4f, 2.2f, full) + (b.y > 1.7f ? 2.4f * full : 0);
            b.vz = U.lerp(b.vz * 0.72f, 3.5f, U.smooth(0, 0.5f, full)); b.curl = b.dip = 0;
            return true;
        }
        if (toBody(b) < 0.19f + Goal.BALL) {
            touched = true;
            b.vz = Math.abs(b.vz) * 0.28f; b.vx = b.vx * 0.4f + (b.x - x) * 4; b.vy = Math.abs(b.vy) * 0.3f + 0.8f; b.curl = b.dip = 0;
            return true;
        }
        return false;
    }
}
