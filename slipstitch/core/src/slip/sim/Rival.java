package slip.sim;

/** A computer skier. Has the same body, snow and gates as the person playing; only the hands differ. */
public final class Rival {
    /** 0..1: how true they ski; below 0 also ever more upright and slower. */
    public final float skill;
    public final int seed;
    private Skier me;
    private float slot, wobble, late;
    /** Sticks with the person playing: makes up ground when left behind, waits a little when away. */
    public boolean chase;
    /** How far they let themselves drop back when away from the person playing. */
    public float wait = 0.6f;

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
        float skill = this.skill;
        if (chase) {
            float gap = r.skiers[0].z - me.z;
            skill += U.sat((gap - 6) / 30) * Math.max(0, 0.95f - skill) - U.sat((-gap - 14) / 40) * wait;
        }
        // Weaker skiers stand up taller and their skis run a little worse; nobody has better kit than you can win.
        // But everyone is fresh at the top, so the pack leaves together; then it shows who can ski.
        float fresh = 0.9f * (1 - U.step(60, 260, me.z));
        me.cloth = U.mix(U.mix(1.45f, 0.97f, skill), 0.97f, fresh);
        me.wax = U.mix(U.mix(1.3f, 0.98f, skill), 0.98f, fresh);
        float v = me.speed(), look = 4 + v * U.mix(0.50f, 0.62f, skill), z = me.z + look;
        // Each has their own way of cutting the line, and strays from it in their own rhythm.
        float stray = U.noise(me.z / 34, seed) * U.mix(3.4f, 0.55f, U.sat(skill)) + U.noise(me.z / 120, seed + 5) * U.mix(2.2f, 0.8f, U.sat(skill));
        float own = U.clamp(slot, -2.2f, 2.2f) * U.mix(1, 0.35f, U.step(10, 120, me.z)) + (me.z < 25 ? slot : 0) * (1 - U.step(5, 25, me.z));
        float tx = c.line(z, me.lane) + stray + own;
        tx += works(c, v, tx, z);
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
        if (chase && wait > 1) me.brake += U.sat((me.z - r.skiers[0].z + 14) / 25) * U.step(200, 500, me.z) * (wait > 2 ? 2 : 0.7f);
        me.steering = !me.finished;
        me.want = U.clamp(late, -1.1f, 1.1f);
    }

    private static boolean dodges(int k) { return k == Course.LOG || k == Course.STREAM || k == Course.BALL || k == Course.PENGUIN || k == Course.POM; }

    /** Hops over what lies in the way, though not always in time, and heads for what helps. Returns how far to shift the aim. */
    private float works(Course c, float v, float tx, float z) {
        float shift = 0, skill = Math.max(this.skill, chase ? 0.3f : -9);
        for (int k = 0; k < 3; k++) for (Course.Thing t : c.worksNear(me.z + k * 24)) {
            float dz = t.z - me.z;
            if (dz < -1 || dz > 60) continue;
            float luck = U.hash(seed * 31 + t.id * 7);
            if (dodges(t.kind)) {
                if (dz > 0.5f && dz < v * (0.24f + 0.12f * luck) && luck < 0.52f + 0.46f * skill && U.abs(Course.across(t, me.x, me.z)) < t.wide / 2 + 2 && !me.air) me.jump();
            } else if (t.kind != Course.RAMP && dz > 2 && luck < 0.15f + 0.75f * skill && U.abs(t.z - z) < 12) shift = (t.x - tx) * U.sat(1.2f - U.abs(t.z - z) / 14);
        }
        if (me.air && me.trick == 0 && me.airTime > 0.12f && !me.finished) {
            float a = U.hash(seed * 17 + (int) (me.z / 30));
            if (a < 0.10f + 0.65f * skill && me.left(c) > 0.85f) me.trick(c, 1 + (int) (a * 97) % 4);
        }
        // Brave ones crouch wherever the line is straight enough.
        float bend = U.abs(c.line(me.z + v * 0.8f + 10, me.lane) - 2 * c.line(me.z + v * 0.8f, me.lane) + c.line(me.z + v * 0.8f - 10, me.lane)) / 100;
        me.pace = v * v * bend < 9 ? U.mix(0.1f, 0.95f, U.sat(skill)) : 0;
        return shift;
    }

    /** How much to slow down where the line soon bends more tightly than the edges can hold, 0..1. */
    public static float check(Skier s, Course c, float nerve) {
        if (s.finished) return 0;
        float v = s.speed(), q = s.z + v * 0.9f, bend = U.abs(c.line(q + 12, s.lane) - 2 * c.line(q, s.lane) + c.line(q - 12, s.lane)) / 144;
        return U.sat((v * v * bend / (15.5f * (1 - 0.3f * c.spec.ice)) - nerve) * 2.5f);
    }
}
