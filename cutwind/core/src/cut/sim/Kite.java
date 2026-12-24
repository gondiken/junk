package cut.sim;

/**
 * One kite on one line. A fighter kite has no rudder: with the line taut it shoots where its nose points, with the line slack it
 * floats and swings its nose around. The finger does both: held, it pulls and turns the nose; lifted, it lets the line run out.
 * Units: the sky is 10 wide; seconds.
 */
public final class Kite {
    /** What this kite is like; see Gear. */
    public float fast = 12, turn = 9, grip = 6.5f, coat = 5.5f, bite = 1, tough = 1;
    public int team;
    /** The spool on the ground. */
    public float hx, hy;
    public float x, y, vx, vy;
    /** Where the nose points, in radians; up is half pi. */
    public float a = (float) Math.PI / 2;
    /** How taut the line is, 0 to 1. */
    public float taut;
    /** How hard the wind pulls up here: a high kite's line is strong and bites, a low one's is weak. */
    public float lift = 1;
    /** What is left of the line: three strands. */
    public float strands = 3;
    public boolean cut;
    /** How far its line has run one way over the other's; the tenth part counts the way back. */
    public float run;
    /** How hard its line is drawn: 1 under a finger, less when a tap only sent the kite off. */
    public float firm = 1;
    /** Turns made one way, in radians: they twist the line, and circling on and on makes the kite dizzy and slow; turning back untwists it. */
    public float spin;
    /** Never gets dizzy: a newcomer's kite. */
    public boolean steady;
    public float dizzy() { return steady ? 0 : clamp((Math.abs(spin) - 7.5f) / 6, 0, 1); }
    /** Seconds of tumbling after touching the ground. */
    public float stun;
    public float sway;
    /** The finger: held or not, and the way it is dragged, at most 1 long. */
    public boolean hold;
    public float cx, cy;

    /** The line as points from the spool to the kite, and the length up to each. */
    public static final int N = 13;
    public final float[] lx = new float[N], ly = new float[N], ll = new float[N];

    public void set(Kite k) {
        fast = k.fast; turn = k.turn; grip = k.grip; coat = k.coat; bite = k.bite; tough = k.tough; team = k.team;
        hx = k.hx; hy = k.hy; x = k.x; y = k.y; vx = k.vx; vy = k.vy; a = k.a; taut = k.taut; strands = k.strands; cut = k.cut;
        stun = k.stun; run = k.run; spin = k.spin; firm = k.firm; steady = k.steady; lift = k.lift; sway = k.sway; hold = k.hold; cx = k.cx; cy = k.cy;
    }

    public float speed() { return (float) Math.sqrt(vx * vx + vy * vy); }
    public float length() { return ll[N - 1]; }
    /** How much of the line has glass, from the kite down: about half, whatever its length. */
    public float glass() { return coat * 0.09f * length(); }

    static float wrap(float a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }

    static float clamp(float v, float lo, float hi) { return v < lo ? lo : v > hi ? hi : v; }

    void step(Duel d, float dt) {
        sway += dt * (1.6f + 0.05f * hx);
        float wx = d.windX(x, y), wy = d.windY(x, y);
        if (cut) {
            // Loose: it tumbles away with the wind, off to the nearer side.
            float way = x < d.wide / 2 ? -1 : 1;
            vx += (wx * 1.2f + way * (2.2f + 1.6f * (float) Math.sin(sway * 2.6f)) - vx) * dt * 2.2f;
            vy += (3.4f + (float) Math.sin(sway * 3.4f) * 3 - vy) * dt * 2.2f;
            a += (float) Math.sin(sway * 2.1f) * 3.2f * dt;
            x += vx * dt;
            y += vy * dt;
            taut = 0;
            return;
        }
        lift = clamp(0.45f + (y - d.ground - 1) * 0.07f, 0.45f, 1.1f);
        if (stun > 0) stun -= dt;
        float c = (float) Math.sqrt(cx * cx + cy * cy), pull = 0, sp = speed();
        boolean on = hold && stun <= 0;
        float before = a;
        spin *= 1 - 0.07f * dt;
        if (on) {
            pull = clamp(c, 0, 1);
            float err = c > 0.12f ? wrap((float) Math.atan2(cy, cx) - a) : 0;
            float most = turn * (1 - 0.42f * Math.min(1, sp / fast));
            a += clamp(err * 16, -most, most) * dt;
            pull *= Math.max(0, (float) Math.cos(err));
        } else {
            float err = wrap((float) Math.PI / 2 + 0.35f * (float) Math.sin(sway * 1.7f) - a);
            a += clamp(err * 3, -3.2f, 3.2f) * dt * (stun > 0 ? 0.3f : 1);
        }
        float by = a - before;
        spin += spin * by < 0 ? by * 3 : by;
        taut += ((on ? 1 : 0) - taut) * Math.min(1, dt * 11);
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        float along = vx * ca + vy * sa, side = -vx * sa + vy * ca;
        float quick = 5.2f;
        // Near the ground the wind is weak, and so is the kite.
        float air = clamp(0.62f + (y - d.ground) * 0.1f, 0.62f, 1);
        along += (pull * fast * (1 - 0.7f * dizzy()) * air - along) * dt * (pull > 0 ? quick : 2.4f);
        side -= side * Math.min(1, dt * (on ? grip : 2.4f));
        vx = along * ca - side * sa;
        vy = along * sa + side * ca;
        float light = on ? 1.1f : 2.4f;
        vx += wx * light * dt;
        vy += (wy + (on ? 0 : 0.55f * clamp(d.top - 2 - y, -1, 1))) * light * dt;
        // The edges of the wind.
        if (x < 0.9f) vx += (0.9f - x) * 90 * dt;
        if (x > d.wide - 0.9f) vx -= (x - d.wide + 0.9f) * 90 * dt;
        if (y > d.top) vy -= (y - d.top) * 90 * dt;
        x += vx * dt;
        y += vy * dt;
        x = clamp(x, 0.85f, d.wide - 0.85f);
        float low = d.ground + 0.75f;
        if (y < low) {
            y = low;
            if (vy < -3.5f && stun <= 0) {
                stun = 0.75f;
                d.crashed(this);
            }
            vy = Math.max(1.5f, -vy * 0.45f);
            vx *= 0.5f;
        }
        lay();
    }

    /** Lays the line: nearly straight when taut, hanging in a bow when slack. */
    public void lay() {
        float dx = x - hx, dy = y - hy, l = (float) Math.sqrt(dx * dx + dy * dy);
        float bow = l * (0.015f + 0.085f * (1 - taut) + 0.055f * Math.max(0, 1 - lift));
        float mx = (x + hx) / 2, my = (y + hy) / 2 - 2 * bow;
        // A steep line bows sideways, downwind, not down.
        float steep = l < 0.01f ? 0 : Math.abs(dy) / l;
        mx += (hx < 5 ? -1 : 1) * bow * 1.2f * steep;
        my += bow * 1.2f * steep;
        float px = hx, py = hy, s = 0;
        for (int i = 0; i < N; i++) {
            float t = i / (N - 1f), q = 1 - t;
            lx[i] = q * q * hx + 2 * q * t * mx + t * t * x;
            ly[i] = q * q * hy + 2 * q * t * my + t * t * y;
            s += (float) Math.sqrt((lx[i] - px) * (lx[i] - px) + (ly[i] - py) * (ly[i] - py));
            ll[i] = s;
            px = lx[i];
            py = ly[i];
        }
    }
}
