package qc.sim;

/** One player's body, energy and current stroke. */
public final class Athlete {
    public static final int FOREHAND = 0, BACKHAND = 1, FORE_VOLLEY = 2, BACK_VOLLEY = 3, SMASH = 4, SERVE = 5;
    /** Seconds of backswing before contact and follow-through after it. */
    public static final float WIND = 0.34f, FOLLOW = 0.55f;

    public final int side;       // +1 near, -1 far
    public final int hand;       // +1 right-handed, -1 left-handed
    public Stats stats;
    public float x, z, vx, vz, tx, tz;
    public float energy = 1;
    /** Scales top speed for assisted movement. */
    public float hurry = 1;

    public boolean armed;
    public final Shot shot = new Shot();
    public float armedAt;

    /** Stroke clock: negative before contact, positive after, NaN-free; idle when stroking is false. */
    public boolean stroking;
    public float strokeT;
    public int stroke;
    public float hitX, hitY, hitZ;

    public Athlete(int side, int hand, Stats stats) {
        this.side = side;
        this.hand = hand;
        this.stats = stats;
    }

    public float reach() {
        return 1.45f + 0.25f * stats.v[Stats.AGILITY] + (z * side < 5.5f ? 0.15f + 0.25f * stats.v[Stats.VOLLEY] : 0);
    }

    public float topSpeed() {
        return (3.4f + 1.5f * stats.v[Stats.AGILITY]) * (0.78f + 0.22f * Math.min(1, energy * 2.2f)) * hurry;
    }

    public void go(float x, float z) {
        float minZ = 1.1f, maxZ = 16.5f;
        tx = Math.max(-7.5f, Math.min(7.5f, x));
        tz = side * Math.max(minZ, Math.min(maxZ, z * side));
    }

    public void move(float dt, Surface s) {
        float dx = tx - x, dz = tz - z;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        float acc = (10f + 5f * stats.v[Stats.AGILITY]) * s.footing;
        // Fastest speed that can still stop on the target.
        float want = Math.min(topSpeed(), (float) Math.sqrt(2 * acc * 0.8f * d));
        if (stroking && strokeT > -0.10f && strokeT < 0.16f) want *= 0.35f;
        if (d < 0.02f) want = 0;
        float wx = d > 1e-4f ? dx / d * want : 0, wz = d > 1e-4f ? dz / d * want : 0;
        float ex = wx - vx, ez = wz - vz;
        float e = (float) Math.sqrt(ex * ex + ez * ez), m = acc * 1.5f * dt;
        if (e > m) {
            ex *= m / e;
            ez *= m / e;
        }
        vx += ex;
        vz += ez;
        x += vx * dt;
        z += vz * dt;
        float sp = (float) Math.sqrt(vx * vx + vz * vz);
        float st = stats.v[Stats.STAMINA];
        if (sp > 1.5f) energy = Math.max(0, energy - sp * dt * (0.0075f - 0.0050f * st));
        else energy = Math.min(1, energy + dt * 0.006f);
        if (stroking) {
            strokeT += dt;
            if (strokeT > FOLLOW) stroking = false;
        }
    }

    public float skill(int stroke) {
        switch (stroke) {
            case FOREHAND: return stats.v[Stats.FOREHAND];
            case BACKHAND: return stats.v[Stats.BACKHAND];
            case SERVE: return stats.v[Stats.SERVE];
            case SMASH: return 0.5f * stats.v[Stats.VOLLEY] + 0.5f * stats.v[Stats.FOREHAND];
            default: return stats.v[Stats.VOLLEY];
        }
    }
}
