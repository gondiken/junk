package bone.sim;

/** A keeper is good at standing in front of the puck and bad at crossing the goal in a hurry. */
public final class Keeper {
    public final int side;
    public float x, z, vx, face;
    /** Where it stood when the puck was last looked at. */
    float oldZ;
    /** Reach to either side: the shield and the stick thrown out, 0..1. */
    public float left, right;
    /** How it plays: sideways speed, how long it takes to see things, how far out it stands. */
    public float quick = 3.1f, slow = 0.13f, out = 1.15f;
    public static final float HALF = 0.73f, THROW = 0.44f;

    /** How hard it pushes off: the quicker the keeper, the sooner it has caught up with a pass across. */
    float push() { return 9 * (0.45f + 0.55f * quick / 3); }
    /** How much of its reach holds a puck instead of letting it jump off, 0..1. */
    public float glove = 0.42f;
    /** How well it reads a skater, 0..1: a good one glides along with a puck that is carried, but no one with a pass. */
    public float read;
    /** Holds the puck until it throws it out. */
    public float hold;
    /** How often it has caught the puck again right after throwing it out, and how long ago it last threw. */
    int again;
    float threw = 99;
    /** Has gone home: it stands beside the rink and the goal is empty. */
    public boolean away;
    /** Seconds until it is up again after a shot it could not hold. */
    public float down;
    public float saved = 9, beaten = 9;
    private final float[] seenX = new float[64], seenZ = new float[64];
    private int at;
    /** A shot on its way: how long it has been seen, where it will cross. */
    public float shotFor = -1, shotX;
    public float blinded;

    public Keeper(int side) { this.side = side; }

    public float line(Rink r) { return side == 0 ? r.goal : -r.goal; }

    public void reset(Rink r) {
        x = vx = 0;
        z = oldZ = line(r) - (side == 0 ? out : -out);
        down = 0;
        if (away) { x = side == 0 ? r.w + 1.3f : -r.w - 1.3f; z = oldZ = line(r) * 0.8f; }
        face = side == 0 ? U.PI : 0;
        left = right = hold = 0;
        again = 0;
        threw = 99;
        shotFor = -1;
        for (int i = 0; i < seenX.length; i++) { seenX[i] = 0; seenZ[i] = 0; }
    }

    /** Puts it where it belongs for a puck that has been at px, pz for a while. */
    public void stand(Rink r, float px, float pz) {
        reset(r);
        float line = line(r), d = deep(out, px, Math.abs(line - pz));
        x = place(r, line, out, px, pz, side);
        z = oldZ = line + (side == 0 ? -d : d);
        for (int i = 0; i < seenX.length; i++) { seenX[i] = px; seenZ[i] = pz; }
    }

    /** Where it would like to stand for a puck at px, pz. */
    static float place(Rink r, float line, float out, float px, float pz, int side) {
        float in = side == 0 ? line - pz : pz - line;
        if (in < 0.35f) return U.clamp(px, -1, 1) * 1.0f;
        // Halfway between the lines from the puck to both posts, as far out as it stands.
        return px * Math.min(1, deep(out, px, in) / in);
    }

    /** How far out: less for a puck that is near, and close to the post for one at the side. */
    static float deep(float out, float px, float in) {
        return Math.min(out * U.sat(0.35f + in / 5) * 0.92f, 1.08f * Math.max(0.3f, in) / Math.max(0.01f, U.abs(px)));
    }

    /** ours: its own side has the puck. Then it knows where the puck will go and is in place at once should it be lost. */
    void move(Rink r, float px, float pz, float dt, boolean ours) {
        if (away) {
            face += U.turn(face, U.atan2(px - x, pz - z)) * Math.min(1, 5 * dt);
            beaten += dt;
            return;
        }
        seenX[at] = px;
        seenZ[at] = pz;
        int back = Math.min(63, Math.round((ours ? 0.03f : slow * 1.3f) / dt));
        int i = (at - back + 64) % 64;
        at = (at + 1) % 64;
        float ahead = lead(i, back, dt), sx = seenX[i] + ledX * ahead, sz = seenZ[i] + ledZ * ahead;
        float line = line(r), aim = place(r, line, out, sx, sz, side), reachL = 0, reachR = 0, top = quick * (ours ? 1.7f : 1), push = push() * (ours ? 1.7f : 1);
        saved += dt;
        threw += dt;
        beaten += dt;
        if (shotFor >= 0) {
            shotFor += dt;
            if (shotFor > slow + blinded && down <= 0) {
                aim = U.clamp(shotX, -1.25f, 1.25f);
                top = quick * 1.25f;
                if (aim < x - 0.18f) reachL = 1;
                if (aim > x + 0.18f) reachR = 1;
            } else aim = x;
        }
        if (down > 0) { down -= dt; aim = x; }
        float want = U.clamp((aim - x) * 11, -top, top);
        vx = U.to(vx, want, push * dt);
        x += vx * dt;
        left = U.to(left, reachL, dt * 7);
        right = U.to(right, reachR, dt * 7);
        float deep = deep(out, sx, Math.abs(line - sz));
        z = U.ease(z, line + (side == 0 ? -deep : deep), 9, dt);
        float f = U.atan2(px - x, pz - z), home = side == 0 ? U.PI : 0;
        f = home + U.clamp(U.turn(home, f), -0.9f, 0.9f);
        face += U.turn(face, f) * Math.min(1, 9 * dt);
        if (U.abs(vx) > 0.5f) r.cut(x, z, U.abs(vx) * dt * 0.06f);
    }

    private final float[] later = new float[2];

    /** Where it will be, and how fast it will slide, when the puck gets from one place to another in t seconds. */
    float[] after(Rink r, float ax, float az, float bx, float bz, float t) {
        float line = line(r), p = x, v = vx, dt = 1 / 60f, behind = slow * 1.3f;
        int now = (at + 63) % 64;
        for (float s = 0; s < t; s += dt) {
            // It still sees what happened a moment ago.
            float f = s - behind, sx, sz;
            if (f < 0) { int i = (now - Math.min(63, Math.round(-f * HZ)) + 64) % 64; sx = seenX[i]; sz = seenZ[i]; }
            else { sx = U.mix(ax, bx, f / t); sz = U.mix(az, bz, f / t); }
            float aim = s < down ? p : place(r, line, out, sx, sz, side);
            v = U.to(v, U.clamp((aim - p) * 11, -quick, quick), push() * dt);
            p += v * dt;
        }
        later[0] = p;
        later[1] = v;
        return later;
    }

    private static final int HZ = 120;

    private float ledX, ledZ;

    /** How long ahead of what it sees it thinks, and which way a carried puck goes. */
    private float lead(int i, int back, float dt) {
        if (read <= 0) return 0;
        int j = (i + 58) % 64;
        ledX = (seenX[i] - seenX[j]) / (6 * dt);
        ledZ = (seenZ[i] - seenZ[j]) / (6 * dt);
        return 1.6f * read * back * dt * U.sat((10.5f - U.len(ledX, ledZ)) / 2);
    }

    /** How far it covers to a side (-1 or 1) at this moment. */
    public float cover(int to) { return HALF + THROW * (to < 0 ? left : right); }

    /**
     * Would a shot that starts now at sx, sz and goes to tx on the goal line get past? The room left over in metres;
     * below 0 it would be stopped. Works out what this keeper will do, exactly as move() does it.
     */
    public float room(Rink r, float sx, float sz, float tx, float speed) { return room(r, sx, sz, tx, speed, x, vx); }

    public float room(Rink r, float sx, float sz, float tx, float speed, float x, float vx) {
        if (away) return 9;
        float line = line(r), in = side == 0 ? 1 : -1, t = U.abs(sz - z) / Math.max(0.5f, U.abs(sz - line)), aim = U.mix(sx, tx, U.sat(t));
        float way = U.len(tx - sx, line - sz), dx = (tx - sx) / way * speed, dz = (line - sz) / way * speed;
        float react = Math.max(slow, down), push = push(), behind = slow * 1.3f;
        float v = vx, p = x, deep = z, arm = 0, qx = sx, dt = 1 / 120f;
        for (float s = dt; s < 1.5f; s += dt) {
            // Until it sees the shot it can only stop its slide.
            boolean sees = s > react;
            v = U.to(v, sees ? U.clamp((U.clamp(aim, -1.25f, 1.25f) - p) * 11, -quick * 1.25f, quick * 1.25f) : 0, push * dt);
            p += v * dt;
            if (sees && U.abs(aim - p) > 0.18f) arm = Math.min(1, arm + 7 * dt);
            // From the side it also comes out to meet the puck, and that is where the two cross.
            float seen = Math.max(0, s - behind);
            deep = U.ease(deep, line - in * deep(out, sx + dx * seen, U.abs(line - sz - dz * seen)), 9, dt);
            qx = sx + dx * s;
            if ((sz + dz * s - deep) * in >= 0) break;
        }
        return U.abs(qx - p) - HALF - THROW * arm - 0.09f;
    }
}
