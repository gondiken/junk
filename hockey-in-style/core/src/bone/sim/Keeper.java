package bone.sim;

/** A keeper is good at standing in front of the puck and bad at crossing the goal in a hurry. */
public final class Keeper {
    public final int side;
    public float x, z, vx, face;
    /** Reach to either side: the shield and the stick thrown out, 0..1. */
    public float left, right;
    /** How it plays: sideways speed, how long it takes to see things, how far out it stands. */
    public float quick = 3.1f, slow = 0.13f, out = 1.15f;
    public static final float HALF = 0.60f, THROW = 0.42f, PUSH = 17f;
    /** Holds the puck until it throws it out. */
    public float hold;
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
        z = line(r) - (side == 0 ? out : -out);
        face = side == 0 ? U.PI : 0;
        left = right = hold = 0;
        shotFor = -1;
        for (int i = 0; i < seenX.length; i++) { seenX[i] = 0; seenZ[i] = 0; }
    }

    /** Where it would like to stand for a puck at px, pz. */
    static float place(Rink r, float line, float out, float px, float pz, int side) {
        float in = side == 0 ? line - pz : pz - line;
        if (in < 0.35f) return U.clamp(px, -1, 1) * 0.92f;
        float d = U.len(px, in);
        // In front of the middle of the net, a little towards the near post.
        return U.clamp(px / d * (out + 0.12f) * 1.02f, -0.95f, 0.95f);
    }

    void move(Rink r, float px, float pz, float dt) {
        seenX[at] = px;
        seenZ[at] = pz;
        int back = Math.min(63, Math.round((slow * 0.7f) / dt));
        int i = (at - back + 64) % 64;
        at = (at + 1) % 64;
        float line = line(r), aim = place(r, line, out, seenX[i], seenZ[i], side), reachL = 0, reachR = 0, top = quick;
        saved += dt;
        beaten += dt;
        if (shotFor >= 0) {
            shotFor += dt;
            if (shotFor > slow + blinded) {
                aim = U.clamp(shotX, -1.25f, 1.25f);
                top = quick * 1.25f;
                if (aim < x - 0.18f) reachL = 1;
                if (aim > x + 0.18f) reachR = 1;
            } else aim = x;
        }
        float want = U.clamp((aim - x) * 11, -top, top);
        vx = U.to(vx, want, PUSH * dt);
        x += vx * dt;
        left = U.to(left, reachL, dt * 7);
        right = U.to(right, reachR, dt * 7);
        float in = Math.abs(line - pz), deep = out * U.sat(0.35f + in / 5) * U.cos(U.clamp(x, -1, 1) * 0.75f);
        z = U.ease(z, line + (side == 0 ? -deep : deep), 9, dt);
        float f = U.atan2(px - x, pz - z), home = side == 0 ? U.PI : 0;
        f = home + U.clamp(U.turn(home, f), -0.9f, 0.9f);
        face += U.turn(face, f) * Math.min(1, 9 * dt);
        if (U.abs(vx) > 0.5f) r.cut(x, z, U.abs(vx) * dt * 0.06f);
    }

    /** How far it covers to a side (-1 or 1) at this moment. */
    public float cover(int to) { return HALF + THROW * (to < 0 ? left : right); }

    /**
     * Would a shot that starts now at sx, sz and goes to tx on the goal line get past? The room left over in metres;
     * below 0 it would be stopped. Works out what this keeper will do, exactly as move() does it.
     */
    public float room(Rink r, float sx, float sz, float tx, float speed) { return room(r, sx, sz, tx, speed, x, vx); }

    public float room(Rink r, float sx, float sz, float tx, float speed, float x, float vx) {
        float line = line(r), t = U.abs(sz - z) / Math.max(0.5f, U.abs(sz - line)), cx = U.mix(sx, tx, U.sat(t));
        float time = U.len(cx - sx, z - sz) / speed, react = slow;
        // Until it sees the shot it can only stop its slide.
        float a = Math.min(time, react), v = vx, p = x, dt = 1 / 120f;
        for (float s = 0; s < a; s += dt) { v = U.to(v, 0, PUSH * dt); p += v * dt; }
        float arm = 0;
        for (float s = a; s < time; s += dt) {
            v = U.to(v, U.clamp((cx - p) * 11, -quick * 1.25f, quick * 1.25f), PUSH * dt);
            p += v * dt;
            arm = Math.min(1, arm + 7 * dt);
        }
        return U.abs(cx - p) - HALF - THROW * arm - 0.09f;
    }
}
