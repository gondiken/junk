package wax.gfx;

import wax.sim.Boat;
import wax.sim.U;

/** Shapes the boats with their sailors, from the numbers the boat sails with. */
public final class Boats {
    /** What a boat looks like between frames: things that follow the sailing with a little weight of their own. */
    public static final class Look {
        public Livery livery;
        float belly, belly2, side = 1, crouch, lean, head, look, blink, reach, wave, bob;
        public float cheer;
        /** How much wind there is for the sail; it loses its colour without. */
        public float power = 1;
        /** Trail of the hull: x, y, age, strength. */
        final float[] trail = new float[72 * 4];
        int trailAt;
        float trailWait;
        final int seed;
        /** How much the sailor turns to whoever is looking on, and where that is from the bow. */
        public float glum, greet, from = U.PI;
        float meet, to;

        public Look(Livery l, int seed) {
            livery = l;
            this.seed = seed;
            blink = 1 + U.hash(seed) * 3;
        }

        public void step(Boat b, float dt, float t) {
            float s = b.felt > 0 ? -1 : 1;
            belly += (s * (0.30f + 0.70f * b.fill) - belly) * U.ease(dt, 0.16f);
            belly2 += (belly - belly2) * U.ease(dt, 0.12f);
            // The sailor sits up to windward, but only once the sail has gone across.
            float want = U.abs(b.felt) > 2.6f ? 0.45f * -s : -s;
            float gap = want - side, v = 1.9f + 0.35f * U.hash(seed + 5);
            side += U.clamp(gap, -v * dt, v * dt);
            crouch += (U.sat(U.abs(gap) * 1.6f) - crouch) * U.ease(dt, 0.12f);
            float hike = U.sat(U.abs(b.heel) * 4.5f - 0.10f) * (b.waiting ? 0 : 1);
            lean += (hike - lean) * U.ease(dt, 0.35f);
            reach += (U.clamp(b.turn * 0.5f, -1, 1) - reach) * U.ease(dt, 0.12f);
            // Eyes go to the bow, the sail, or a neighbour, each sailor in their own time.
            float q = U.noise(t * 0.45f + seed * 3.7f, seed);
            look += (q * 0.9f - look) * U.ease(dt, 0.25f);
            blink -= dt;
            if (blink < -0.14f) blink = 1.4f + 3 * U.hash(seed + (int) (t * 10));
            cheer = Math.max(0, cheer - dt * 0.25f);
            to += (U.clamp(U.wrap(from - b.heading), -1.9f, 1.9f) - to) * U.ease(dt, 0.2f);
            meet += (greet - meet) * U.ease(dt, 0.25f);
            wave = t;
            bob = b.speed;
            trailWait -= dt;
            for (int i = 0; i < 72; i++) trail[i * 4 + 2] += dt;
            if (trailWait <= 0 && !b.waiting) {
                trailWait = 0.11f;
                int o = trailAt * 4;
                trail[o] = b.x - U.sin(b.heading) * 3.0f;
                trail[o + 1] = b.y - U.cos(b.heading) * 3.0f;
                trail[o + 2] = 0;
                trail[o + 3] = U.sat(b.speed / 5);
                trailAt = (trailAt + 1) % 72;
            }
        }

        public void still() { for (int i = 0; i < 72; i++) trail[i * 4 + 3] = 0; }
    }

    private Ink ink, shade;
    private float x0, y0, z0, sh, ch, sr, cr, pitch;
    private float base;
    private boolean fine;
    private final float[] o = new float[3];

    /** From the boat (forward, right, up) to the sea. */
    private void place(float f, float r, float u) {
        float r2 = r * cr + u * sr, u2 = u * cr - r * sr + f * pitch;
        o[0] = x0 + f * sh + r2 * ch;
        o[1] = y0 + f * ch - r2 * sh;
        o[2] = z0 + u2;
    }

    private float[] pts = new float[5 * 400];

    private void put(int i, float f, float r, float u, float s, float t) {
        place(f, r, u);
        if ((i + 1) * 5 > pts.length) pts = java.util.Arrays.copyOf(pts, pts.length * 2);
        pts[i * 5] = o[0];
        pts[i * 5 + 1] = o[1];
        pts[i * 5 + 2] = o[2];
        pts[i * 5 + 3] = s;
        pts[i * 5 + 4] = t;
    }

    private void done(int cols, int rows, boolean shadow) {
        ink.grid(pts, cols, rows);
        if (!shadow || shade == null) return;
        // The same shape pressed onto the water, away from the lamp.
        for (int i = 0; i < cols * rows; i++) {
            float z = Math.max(0, pts[i * 5 + 2]);
            pts[i * 5] += z * 0.42f;
            pts[i * 5 + 1] += z * 0.20f;
            pts[i * 5 + 2] = 0.03f;
        }
        shade.grid(pts, cols, rows);
    }

    private final float[] px = new float[16], py = new float[16], pz = new float[16], pr = new float[16];
    private int pn;

    private void path() { pn = 0; }

    private void to(float f, float r, float u, float radius) {
        px[pn] = f;
        py[pn] = r;
        pz[pn] = u;
        pr[pn++] = radius;
    }

    /** A round tube through the points given, closed at its ends; us and vs scale the pattern on it. */
    private void tube(int sides, float us, float vs, boolean shadow) {
        float ux = 0, uy = 0, uz = 1, len = 0;
        int rows = pn + 2, cols = sides + 1;
        for (int j = 0; j < rows; j++) {
            int k = U2.clampi(j - 1, 0, pn - 1), a = Math.max(0, k - 1), b = Math.min(pn - 1, k + 1);
            float tx = px[b] - px[a], ty = py[b] - py[a], tz = pz[b] - pz[a], l = 1 / Math.max(1e-5f, U.sqrt(tx * tx + ty * ty + tz * tz));
            tx *= l;
            ty *= l;
            tz *= l;
            if (j == 0 && U.abs(tz) > 0.9f) { ux = 1; uz = 0; }
            // Carry the frame along so the tube never twists.
            float d = ux * tx + uy * ty + uz * tz;
            ux -= d * tx;
            uy -= d * ty;
            uz -= d * tz;
            float q = 1 / Math.max(1e-5f, U.sqrt(ux * ux + uy * uy + uz * uz));
            ux *= q;
            uy *= q;
            uz *= q;
            float vx = ty * uz - tz * uy, vy = tz * ux - tx * uz, vz = tx * uy - ty * ux;
            if (k > 0 && j > 1 && j < rows - 1) len += U.sqrt((px[k] - px[k - 1]) * (px[k] - px[k - 1]) + (py[k] - py[k - 1]) * (py[k] - py[k - 1]) + (pz[k] - pz[k - 1]) * (pz[k] - pz[k - 1]));
            float r = j == 0 || j == rows - 1 ? 0 : pr[k];
            float push = j == 0 ? -0.35f * pr[0] : j == rows - 1 ? 0.35f * pr[pn - 1] : 0;
            for (int i = 0; i < cols; i++) {
                float w = 2 * U.PI * i / sides, c = U.cos(w) * r, s = U.sin(w) * r;
                put(j * cols + i, px[k] + ux * c + vx * s + tx * push, py[k] + uy * c + vy * s + ty * push, pz[k] + uz * c + vz * s + tz * push, len * us, i / (float) sides * vs);
            }
        }
        done(cols, rows, shadow);
    }

    /** An egg with axes along the boat's own directions, turned about the vertical. */
    private void egg(float f, float r, float u, float af, float ar, float au, float turn, int sides) {
        int cols = sides + 1, rows = sides / 2 + 1;
        float c = U.cos(turn), s = U.sin(turn);
        for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
            float p = U.PI * j / (rows - 1), w = 2 * U.PI * i / sides;
            float a = U.sin(p) * U.cos(w) * af, b = U.sin(p) * U.sin(w) * ar;
            put(j * cols + i, f + a * c - b * s, r + a * s + b * c, u - U.cos(p) * au, i / (float) sides, j / (float) (rows - 1));
        }
        done(cols, rows, false);
    }

    /** Adds one boat. shade may be null. number keeps the areas of boats apart; fine draws faces and fingers. */
    public void add(Ink ink, Ink shade, Boat b, Look l, int number, boolean fine) {
        this.ink = ink;
        this.shade = shade;
        this.fine = fine;
        base = 10 + number * 24;
        x0 = b.x;
        y0 = b.y;
        z0 = b.lift + 0.05f * U.sin(l.wave * 1.7f + l.seed);
        sh = U.sin(b.heading);
        ch = U.cos(b.heading);
        float heel = b.heel + 0.012f * U.sin(l.wave * 1.3f + l.seed * 2);
        sr = U.sin(heel);
        cr = U.cos(heel);
        pitch = b.pitch + 0.012f * U.sin(l.wave * 2.1f + l.seed) + 0.006f * U.clamp(b.speed - 3, 0, 5);
        Livery v = l.livery;
        hull(v);
        rig(b, l, v);
        Sailor.add(this, b, l, v);
    }

    private static float width(float q) { return 0.46f * (float) Math.pow(Math.max(0, 1 - Math.pow(U.abs(q), 2.6)), 0.8) + 0.035f; }
    private static float sheer(float q) { return 0.46f + 0.10f * q * q + (q > 0 ? 0.95f : 0.62f) * (float) Math.pow(U.abs(q), 5); }
    private static float keel(float q) { return -0.22f + 0.95f * (float) Math.pow(U.abs(q), 4.5) * (q > 0 ? 1.15f : 0.9f); }

    private void hull(Livery v) {
        int rows = 19, cols = 9;
        // Topsides with their painted strake.
        ink.dye(v.hull).with(v.hullPattern, v.hull2).area(base);
        for (int j = 0; j < rows; j++) {
            float q = j / (rows - 1f) * 2 - 1, f = q * 3.25f, w = width(q), s = sheer(q), k = keel(q);
            for (int i = 0; i < cols; i++) {
                float a = (i / (cols - 1f) * 2 - 1), c = (float) Math.pow(U.abs(a), 0.55) * Math.signum(a), h = (float) Math.pow(U.abs(a), 2.2);
                put(j * cols + i, f, c * w, k + (s - k) * h, f * 0.30f, U.abs(a) * 0.42f);
            }
        }
        done(cols, rows, true);
        // The inside, a shade darker, then the rail.
        ink.dye(0.35f, 0.95f, 0.45f).with(20, 0.7f, 1.0f, 0.5f).area(base + 1);
        for (int j = 0; j < rows; j++) {
            float q = j / (rows - 1f) * 2 - 1, f = q * 3.18f, w = width(q) * 0.86f, s = sheer(q);
            for (int i = 0; i < 5; i++) {
                float a = i / 2f - 1;
                put(j * 5 + i, f, a * w, s - 0.03f - 0.16f * (1 - a * a), f * 0.35f, a * 0.2f);
            }
        }
        done(5, rows, false);
        // Beak and stern curl.
        ink.dye(v.hull2).area(base + 2);
        path();
        to(3.0f, 0, 1.05f, 0.10f);
        to(3.32f, 0, 1.52f, 0.085f);
        to(3.42f, 0, 1.95f, 0.07f);
        to(3.28f, 0, 2.22f, 0.055f);
        to(3.06f, 0, 2.22f, 0.04f);
        tube(6, 1, 1, false);
        path();
        to(-3.05f, 0, 0.92f, 0.09f);
        to(-3.38f, 0, 1.25f, 0.07f);
        to(-3.55f, 0, 1.60f, 0.045f);
        tube(6, 1, 1, false);
        // Two bent beams carry a float on either side.
        ink.dye(0.05f, 0.80f, 0.12f).with(20, 0.5f, 1.0f, 0.3f).area(base + 3);
        for (int e = 0; e < 2; e++) {
            float f = e == 0 ? 1.25f : -0.82f;
            path();
            for (int i = 0; i <= 8; i++) {
                float a = i / 4f - 1, r = a * 2.02f;
                to(f + 0.12f * a * a, r, 0.74f - 0.66f * (float) Math.pow(U.abs(a), 2.6), 0.055f);
            }
            tube(6, 0.4f, 0.3f, true);
        }
        for (int s = -1; s <= 1; s += 2) {
            ink.dye(0.04f, 0.55f, 0.06f).with(20, 0.4f, 1.0f, 0.2f).area(base + 4);
            path();
            to(-2.35f, s * 2.0f, 0.16f, 0.05f);
            to(-1.9f, s * 2.03f, 0.04f, 0.115f);
            to(0, s * 2.05f, 0.0f, 0.13f);
            to(1.7f, s * 2.03f, 0.05f, 0.115f);
            to(2.35f, s * 1.98f, 0.26f, 0.05f);
            tube(7, 0.35f, 0.5f, true);
        }
    }

    // ---- The sail: a yard and a boom meeting at the tack, turning round the mast --------------------------------

    private static final float MAST = 0.85f, TACK = 1.25f, YARD = 6.35f, BOOM = 5.1f;
    private float bs, bc;

    /** From the sail (aft of the mast, sideways, up) to the boat. */
    private void rigged(int i, float aft, float side, float u, float s, float t) { put(i, MAST - aft * bc + side * bs, aft * bs + side * bc, u, s, t); }

    float sheetF, sheetR, sheetU;

    private void rig(Boat b, Look l, Livery v) {
        bs = U.sin(b.boom);
        bc = U.cos(b.boom);
        ink.dye(0.1f, 0.85f, 0.2f).with(20, 0.6f, 1, 0.4f).area(base + 5);
        path();
        to(MAST, 0, 0.3f, 0.08f);
        to(MAST, 0, 2.0f, 0.075f);
        to(MAST, 0, 3.25f, 0.06f);
        tube(6, 0.4f, 0.3f, false);
        float shake = b.waiting ? 0.75f : b.shake, t = l.wave, air = U.sat(b.airSpeed / 8);
        int cols = 11, rows = 13;
        // u goes from the boom (0) up to the yard (1), r out from the tack.
        for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
            float u = i / (cols - 1f), r = j / (rows - 1f);
            sail(u, r, l, shake, t, air);
            // The field of the sail is one cloth; the pattern lies straight on it.
            rigged(j * cols + i, sa, ss, su, sa / 3.1f + 0.1f, su / 3.1f);
        }
        float full = 0.30f + 0.70f * l.power;
        ink.dye(v.sail[0] * full, v.sail[1] * full, v.sail[2] * full).with(v.sailPattern, v.sail2[0] * full, v.sail2[1] * full, v.sail2[2] * full).area(base + 6);
        done(cols, rows, true);
        // A hem of spears along the free edge, sewn on just beyond the cloth.
        ink.dye(v.sail2).with(4, v.sail).area(base + 7);
        for (int j = 0; j < 2; j++) for (int i = 0; i < 17; i++) {
            float u = i / 16f;
            sail(u, 1 + j * 0.115f, l, shake, t, air);
            rigged(j * 17 + i, sa, ss, su, u * 2.5f, 1 - j * 0.97f);
        }
        done(17, 2, true);
        ink.dye(0.05f, 0.75f, 0.12f).with(20, 0.6f, 1, 0.4f).area(base + 8);
        for (int e = 0; e < 2; e++) {
            path();
            for (int i = 0; i <= 8; i++) {
                sail(e, i / 8f * 1.10f, l, shake, t, air);
                float f = MAST - sa * bc + ss * bs, r = sa * bs + ss * bc;
                to(f, r, su, 0.068f - 0.004f * i);
                if (e == 0 && i == 5) {
                    sheetF = f;
                    sheetR = r;
                    sheetU = su;
                }
            }
            tube(6, 0.4f, 0.3f, false);
        }
        // A ribbon at the peak shows the wind, and that the red boat is yours.
        sail(1, 1.10f, l, shake, t, air);
        float f = MAST - sa * bc + ss * bs, r = sa * bs + ss * bc, u0 = su;
        place(f, r, u0);
        float X = o[0], Y = o[1], Z = o[2], dx = -U.sin(b.heading + b.felt), dy = -U.cos(b.heading + b.felt), len = number(b) * (0.6f + 0.05f * b.feltSpeed);
        ink.dye(v.sail).area(base + 9);
        for (int i = 0; i < 9; i++) {
            float q = i / 8f, w = 0.26f * U.sin(t * 9 - q * 7 + l.seed) * q, h = 0.13f * (1 - q * 0.7f);
            for (int k = 0; k < 2; k++) {
                int p = (i * 2 + k) * 5;
                pts[p] = X + dx * q * len - dy * w;
                pts[p + 1] = Y + dy * q * len + dx * w;
                pts[p + 2] = Z + (k * 2 - 1) * h - q * q * 0.25f;
                pts[p + 3] = q;
                pts[p + 4] = k;
            }
        }
        ink.grid(pts, 2, 9);
    }

    private float number(Boat b) { return base < 30 ? 2.6f : 1.4f; }

    private float sa, ss, su;

    /** One point of the sail: aft, sideways and up; u between boom and yard, r out from the tack. */
    private void sail(float u, float r, Look l, float shake, float t, float air) {
        // Free edge cut in a hollow curve.
        float hollow = 1 - 0.17f * U.sin(U.PI * u), len = U.mix(BOOM, YARD, u) * hollow * r;
        float lift = 0.16f + 0.90f * u + 0.03f * U.sin(U.PI * r) * (u - 0.5f);
        sa = -TACK + U.cos(lift) * len;
        su = 0.92f + U.sin(lift) * len;
        float across = U.sin(U.PI * (0.04f + 0.92f * u)), along = U.sin(U.PI * (float) Math.pow(Math.min(1, r) * 0.93f + 0.05f, 0.75));
        float b = U.mix(l.belly, l.belly2, r);
        ss = b * (across * along * 1.05f + 0.22f * r * r * u + 0.10f * along) * (1 - 0.75f * shake);
        // A sail without wind in it flaps: waves run from the yard to the free edge.
        float w = U.sin(r * 6.5f - t * (7 + 6 * air) + u * 2.2f + l.seed) + 0.5f * U.sin(r * 11 - t * 15 + l.seed);
        ss += shake * (0.10f + 0.34f * air) * w * r * across;
        ss += 0.022f * U.sin(r * 9 - t * 11 + u * 4) * r * across;
        ss = ss * (r > 1 ? 1 : 1);
    }

    // ---- For the sailor -----------------------------------------------------------------------------------------

    Ink ink() { return ink; }
    float base() { return base; }
    boolean fine() { return fine; }
    void start() { path(); }
    void via(float f, float r, float u, float radius) { to(f, r, u, radius); }
    void limb(int sides, float us, float vs) { tube(sides, us, vs, false); }
    void cast(int sides, float us, float vs) { tube(sides, us, vs, true); }
    void ball(float f, float r, float u, float af, float ar, float au, float turn, int sides) { egg(f, r, u, af, ar, au, turn, sides); }
    void point(int i, float f, float r, float u, float s, float t) { put(i, f, r, u, s, t); }
    void sheet(int cols, int rows, boolean shadow) { done(cols, rows, shadow); }

    private static final class U2 {
        static int clampi(int v, int a, int b) { return v < a ? a : v > b ? b : v; }
    }
}
