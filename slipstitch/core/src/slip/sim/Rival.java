package slip.sim;

/** A computer skier. Has the same body, snow and gates as the person playing; only the hands differ. */
public final class Rival {
    /** 0..1: how true they ski; below 0 also ever more upright and slower. */
    public final float skill;
    public final int seed;
    private Skier me;
    private float slot, wobble, late;

    public Rival(float skill, int seed) {
        this.skill = skill;
        this.seed = seed;
    }

    void join(Skier s, float slot) {
        me = s;
        this.slot = slot;
    }

    public Skier skier() { return me; }

    void think(Race r, float dt) {
        Course c = r.course;
        // Weaker skiers stand up taller and their skis run a little worse; nobody has better kit than you can win.
        // But everyone is fresh at the top, so the pack leaves together; then it shows who can ski.
        float fresh = 0.9f * (1 - U.step(60, 260, me.z));
        me.cloth = U.mix(U.mix(1.60f, 0.97f, skill), 0.97f, fresh);
        me.wax = U.mix(U.mix(1.35f, 0.98f, skill), 0.98f, fresh);
        float v = me.speed(), look = 4 + v * U.mix(0.50f, 0.62f, skill), z = me.z + look;
        // Each has their own way of cutting the line, and strays from it in their own rhythm.
        float stray = U.noise(me.z / 34, seed) * U.mix(3.4f, 0.55f, U.sat(skill)) + U.noise(me.z / 120, seed + 5) * U.mix(2.2f, 0.8f, U.sat(skill));
        float own = U.clamp(slot, -2.2f, 2.2f) * U.mix(1, 0.35f, U.step(10, 120, me.z)) + (me.z < 25 ? slot : 0) * (1 - U.step(5, 25, me.z));
        float tx = c.line(z, me.lane) + stray + own;
        // Round anyone in the way.
        float dodge = 0;
        for (Skier o : r.skiers) {
            if (o == me) continue;
            float dz = o.z - me.z, dx = o.x - me.x;
            if (dz > -1.5f && dz < 7 && U.abs(dx) < 1.9f) dodge += (dx >= 0 ? -1 : 1) * (1.9f - U.abs(dx)) * 0.9f;
        }
        for (Course.Thing t : c.solidNear(me.z + v * 0.6f)) {
            float dz = t.z - me.z;
            if (dz < 0 || dz > 6 + v * 1.0f) continue;
            float ux = me.x + (tx - me.x) * U.sat(dz / look) - t.x, room = t.solid * (t.kind == Course.TREE ? 1 : t.size) + 1.5f;
            if (U.abs(ux) < room) dodge += (ux >= 0 ? 1 : -1) * (room - U.abs(ux)) * 1.4f;
        }
        wobble += (dodge - wobble) * U.ease(dt, 0.12f);
        float to = (float) Math.atan2(tx + wobble - me.x, look);
        late += (to - late) * U.ease(dt, U.mix(0.16f, 0.05f, skill));
        me.brake = check(me, c, U.mix(1.15f, 0.92f, U.sat(skill)));
        me.steering = !me.finished;
        me.want = U.clamp(late, -1.1f, 1.1f);
    }

    /** How much to slow down where the line soon bends more tightly than the edges can hold, 0..1. */
    public static float check(Skier s, Course c, float nerve) {
        if (s.finished) return 0;
        float v = s.speed(), q = s.z + v * 0.9f, bend = U.abs(c.line(q + 12, s.lane) - 2 * c.line(q, s.lane) + c.line(q - 12, s.lane)) / 144;
        return U.sat((v * v * bend / (15.5f * (1 - 0.3f * c.spec.ice)) - nerve) * 2.5f);
    }
}
