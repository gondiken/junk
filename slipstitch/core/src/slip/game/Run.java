package slip.game;

import slip.audio.Sound;
import slip.gfx.Figure;
import slip.gfx.Look;
import slip.gfx.Outfit;
import slip.gfx.Trail;
import slip.gfx.World;
import slip.sim.Course;
import slip.sim.Race;
import slip.sim.Rival;
import slip.sim.Skier;
import slip.sim.U;

/** One time down one mountain, from standing at the top to the look back from above. */
public final class Run {
    /** Number of the race, or -1 - mountain for a free run. */
    public final int id;
    public final Course course;
    public final Race race;
    public final World.Baked baked;
    public final Figure[] figures;
    public final Trail[] trails;
    public final Eye eye = new Eye();
    public boolean going, over;
    /** Seconds since the start, and since the finish. */
    public float since, after;
    /** Hands on the glass: whether, and how far to the side of the skier, -1 (left edge) .. 1. */
    public boolean held;
    public float aim;
    /** -1 pulled right down (plough) .. 1 pushed right up (crouch), and how long this touch has lasted. */
    public float pace, touching = 9;
    public int place;
    public boolean alone;
    private final Sound sound;
    private final Platform device;
    private float[] old;
    private float puffWait;
    private final float[] white;
    /** The way ahead, x and z. */
    private final float[] ahead = new float[2 * 26];
    private int aheadN;
    private float aheadShift, aheadStrong;

    /** Can be made away from the drawing thread. */
    public Run(int id, int level, Outfit you, float wax, String oldLine, Sound sound, Platform device) {
        this.id = id;
        this.sound = sound;
        this.device = device;
        boolean free = id < 0;
        int m = free ? -1 - id : id / Journey.EACH;
        course = new Course(free ? Journey.free(m) : Journey.spec(id));
        baked = new World.Baked(course, Look.ALL[m]);
        Rival[] rivals = free ? new Rival[0] : Journey.rivals(id, level);
        race = new Race(course, rivals);
        race.skiers[0].wax = wax;
        figures = new Figure[race.skiers.length];
        trails = new Trail[figures.length];
        for (int i = 0; i < figures.length; i++) {
            figures[i] = new Figure(i == 0 ? you : Journey.rival(id, i - 1));
            trails[i] = new Trail();
        }
        int s = Look.ALL[m].snow;
        white = new float[]{0.6f + 0.4f * (s >> 16 & 255) / 255f, 0.6f + 0.4f * (s >> 8 & 255) / 255f, 0.6f + 0.4f * (s & 255) / 255f};
        if (oldLine != null) old = unpack(oldLine);
    }

    public int mountain() { return id < 0 ? -1 - id : id / Journey.EACH; }

    /** The same mountain again, from the top. */
    public Run(Run r, float level, Outfit you, float wax, String oldLine) {
        id = r.id;
        sound = r.sound;
        device = r.device;
        course = r.course;
        baked = r.baked;
        for (Course.Thing t : course.things) t.hit = 99;
        race = new Race(course, id < 0 ? new Rival[0] : Journey.rivals(id, level));
        race.skiers[0].wax = wax;
        figures = new Figure[race.skiers.length];
        trails = new Trail[figures.length];
        for (int i = 0; i < figures.length; i++) {
            figures[i] = new Figure(i == 0 ? you : Journey.rival(id, i - 1));
            trails[i] = new Trail();
        }
        white = r.white;
        if (oldLine != null) old = unpack(oldLine);
    }

    public Skier you() { return race.skiers[0]; }

    public void go() {
        if (going) return;
        going = true;
        race.go();
        sound.play("push", 0.7f, 1, 0);
        device.tick(0.5f);
    }

    public void step(float dt) {
        Skier me = you();
        me.steering = going && held && !me.finished;
        // The skis turn towards the finger: straight below or above it means straight on.
        float a = U.abs(aim), k = a < 0.05f ? 0 : (a - 0.05f) / 0.95f;
        // A quick tap is a jump, not a turn: the skis take a moment to believe a new finger.
        touching = held ? touching + dt : 0;
        k *= 0.25f + 0.75f * U.step(0.04f, 0.15f, touching);
        me.pace = me.steering ? pace : 0;
        me.want = eye.yaw - Math.signum(aim) * 1.22f * (float) Math.pow(U.sat(k), 0.92);
        // Out among the trees the skis lean towards home, the further the more.
        float off = me.x - course.mid(me.z), deep = U.abs(off) - course.half(me.z) + (id >= 0 && id < 6 ? 4 : -1);
        // On marked runs the skis run a little by themselves along the track, as in a groove; more so on the very first runs, even without a finger.
        if (id >= 0 && going && !me.finished && me.nextGate < course.gates.size()) {
            float look = 6 + me.speed() * 0.7f, to = (float) Math.atan2(course.line(me.z + look, me.lane) - me.x, look), away = U.wrap(to - me.want);
            if (held && id < REIN.length && U.abs(aim) > 0.05f) me.want = to - U.clamp(away, -REIN[id], REIN[id]);
            away = U.wrap(to - me.want);
            if (held) me.want += away * U.mix(0.50f, 0.20f, U.sat(id / 12f)) * U.sat((U.abs(aim) - 0.05f) * 6) * (1 - U.step(0.6f, 1.1f, U.abs(away)));
            else if (id < GROOVE.length) {
                me.steering = true;
                me.want = U.mix(U.clamp((float) Math.atan2(-me.ground[1], Math.max(0.05f, -me.ground[2])), -0.6f, 0.6f), to, GROOVE[id]);
            }
        }
        if (deep > 0 && going && !me.finished) {
            float ahead = 7 + me.speed() * 0.4f, home = (float) Math.atan2(course.line(me.z + ahead, me.lane) - me.x, ahead), k2 = U.sat(deep / 7);
            if (Math.signum(U.wrap(me.want - home)) == Math.signum(off)) me.want = U.mix(me.want, home, k2);
            me.steering = true;
        }
        idleFor = held || !going ? 0 : idleFor + dt;
        // Never so far across that the skis would point up the hill.
        me.want = U.clamp(me.want + help(me), -1.42f, 1.42f);
        // The legs check their speed before a bend by themselves, as anyone's do, though later than a cautious rival's.
        me.brake = going && race.course.gates.size() > 0 ? Rival.check(me, course, 1.25f) * (1 - U.sat(pace * 2)) : 0;
        int n = Math.max(1, Math.round(dt / Race.DT));
        race.dt = dt / n;
        boolean gate = false, miss = false, land = false, fall = false, brush = false, jump = false, boost = false, bounce = false, trick = false, trip = false, splash = false, rail = false;
        float hard = 0;
        Course.Thing thing = null;
        for (int i = 0; i < n; i++) {
            race.step();
            for (int j = 0; j < race.skiers.length; j++) if (race.skiers[j].eThing != null) knock(race.skiers[j], j == 0);
            gate |= me.eGate; miss |= me.eMiss; land |= me.eLand; fall |= me.eTumble; brush |= me.eBrush;
            jump |= me.eJump; boost |= me.eBoost; bounce |= me.eBounce; trick |= me.eTrick; trip |= me.eTrip; splash |= me.eSplash; rail |= me.eRail;
            if (me.eLand || me.eTumble || me.eBrush) hard = Math.max(hard, me.eStrength);
        }
        if (jump) { sound.play("push", 0.5f, 1.35f, 0); device.tick(0.35f); burst(me, 5, 1.6f); }
        if (boost) { sound.play("boost", 0.8f, 1, 0); device.tick(0.6f); }
        if (bounce) { sound.play("boing", 0.9f, 1, 0); device.tick(0.8f); }
        if (rail) { sound.play("rail", 0.7f, 1, 0); device.tick(0.5f); }
        if (splash) { sound.play("splash", 0.8f, 1, 0); device.tick(0.6f); burst(me, 22, 4.5f); }
        if (trip) { sound.play("thump", 0.7f, 1.15f, 0); device.tick(0.9f); burst(me, 10, 2.5f); }
        if (trick) { sound.trick(me.landed); device.tick(0.7f); burst(me, 14, 3.2f); landed = me.landed; landedFor = 0; }
        landedFor += dt;
        if (gate) { sound.gate(me.run); device.tick(0.25f); }
        if (land) { sound.play("land", U.clamp(0.25f + hard * 0.07f, 0, 0.9f), 1, 0); device.tick(U.clamp(hard / 9, 0.15f, 0.9f)); burst(me, 9, 2.0f); }
        if (fall) { sound.play("thump", 0.9f, 1, 0); device.tick(1); burst(me, 16, 3.5f); }
        else if (brush) { sound.play("brush", U.clamp(0.3f + hard * 0.08f, 0, 0.9f), 1, 0); device.tick(0.4f); }
        for (int i = 0; i < figures.length; i++) {
            Skier s = race.skiers[i];
            // Those far off need no moving about.
            if (i == 0 || U.abs(s.z - me.z) < 160 || !going) figures[i].step(s, course, dt);
            trails[i].step(s, course);
        }
        // Second of two is a duel lost.
        figures[0].cheer = me.finished && (alone() || place > 0 && place <= (figures.length == 2 ? 1 : 3)) && after > 0.3f ? 1 : 0;
        for (int i = 1; i < figures.length; i++) figures[i].cheer = race.skiers[i].finished && race.order[0] == i ? 1 : 0;
        eye.step(me, course, dt);
        spray(dt);
        if (going) {
            since += dt;
            if (!over) eye.swing = Math.min(1, eye.swing + dt / 1.1f);
            else if (after > 0.25f) {
                // Round to the front: this is the moment to see a face.
                eye.turn = turned; eye.near = 4.4f; eye.eyeHigh = 1.25f; eye.lookHigh = 1.62f; eye.frontFov = 44; eye.aside = 0;
                eye.swing = Math.max(0, eye.swing - dt / 1.3f);
            }
        }
        if (me.finished && place == 0) {
            place = race.place(me);
            over = true;
            sound.play(place == 1 && !alone() ? "win" : "done", 0.9f, 1, 0);
        }
        if (over) {
            after += dt;
            // Everyone gets down before the look back.
            if (after > 4.2f) eye.rise = Math.min(1, eye.rise + dt / 3.0f);
        }
        guess(me);
        sound.ski(going && !over || after < 4 && over ? me : null, course, dt);
    }

    /** Tricks in the last clean landing, and how long ago it was. */
    public int landed;
    public float landedFor = 9;

    /** A tap or a flick up: jumps, or in the air goes over backwards when there is height enough. */
    public void tap() {
        Skier me = you();
        if (!going || me.finished) return;
        if (me.air && me.airTime > 0.10f && trick(3)) return;
        me.jump();
    }

    /** A swipe in the air: 1 left, 2 right, 3 down (over backwards), 4 up (forwards). */
    public boolean trick(int kind) {
        if (!you().trick(course, kind)) return false;
        sound.play("flip", 0.7f, 1, 0);
        device.tick(0.3f);
        return true;
    }

    /** How much of the music plays: the beat from the first push, more with speed, gates in a row and good landings. High in the air it holds its breath. */
    public float music() {
        Skier me = you();
        sound.airy(me.air && me.airTime > 0.35f && !over ? 0.92f : 0);
        return over ? 0.45f : 0.30f + 0.35f * U.sat((me.speed() - 10) / 14) + 0.25f * U.sat(me.run / 5f) + (me.boost > 0 ? 0.3f : 0);
    }

    /** How far a finger can turn the skis off the track on the very first runs. */
    private static final float[] REIN = {0.16f, 0.26f, 0.42f, 0.6f, 0.75f};
    private static final float[] GROOVE = {0.85f, 0.6f, 0.45f, 0.3f};
    /** Seconds without a finger on the way down. */
    public float idleFor;

    /** A finger that nearly points through the next gate is taken to mean it. */
    private float help(Skier me) {
        float v = me.speed();
        for (int i = me.nextGate; i < course.gates.size(); i++) {
            Course.Gate g = course.gates.get(i);
            if (g.lane != 0 && g.lane != me.lane || g.z - me.z < 4) continue;
            float dz = g.z - me.z;
            if (dz > 10 + v * 1.4f) return 0;
            float room = g.wide * 0.5f - 0.9f, a = (float) Math.atan2(g.x - room - me.x, dz), b = (float) Math.atan2(g.x + room - me.x, dz);
            float off = me.want < a ? a - me.want : me.want > b ? b - me.want : 0, u = U.abs(off) / 0.17f;
            // Only a finger that points somewhere is helped; one resting in the middle goes straight on.
            return u >= 1 ? 0 : off * 0.75f * (1 - u * u) * U.sat((U.abs(aim) - 0.05f) * 6);
        }
        return 0;
    }

    /** From which side the finish is watched: the emptier one. */
    private float turned = 0.5f;

    public boolean alone() { return race.skiers.length == 1; }

    private void knock(Skier s, boolean mine) {
        Course.Thing t = s.eThing;
        float d = U.abs(t.z - you().z);
        if (d > 90) return;
        if (t.kind == Course.PAD || t.kind == Course.BUTTON || t.kind == Course.STREAM) return;
        int n = t.kind == Course.SNOWMAN ? 26 : 9;
        for (int i = 0; i < n; i++) {
            float a = U.hash(i * 7 + t.id) * 6.28f, h = U.hash(i * 13 + t.id), v = 1 + 3 * U.hash(i * 17 + t.id);
            World w = world;
            if (w == null) return;
            float y = t.kind == Course.SNOWMAN ? 0.2f + 1.5f * h : 1 + h * t.size * 0.7f, r = t.kind == Course.TREE ? (1 - h) * t.size * 0.2f : 0.35f;
            w.tuft(t.x + U.cos(a) * r, t.y + y, t.z + U.sin(a) * r, U.cos(a) * v + s.vx * 0.25f, 1.2f + 2 * h, U.sin(a) * v + s.vz * 0.25f, 0.8f + 0.7f * h, 0.16f + 0.16f * U.hash(i), white);
        }
        if (mine) sound.play(t.kind == Course.SNOWMAN ? "poof" : t.kind == Course.PENGUIN ? "squeak" : t.kind == Course.TREE ? "tree" : "thump", 0.7f, 1, 0);
    }

    World world;
    /** After a crash whatever stands in the way of seeing it opens up. */
    private float dazed;

    private void burst(Skier s, int n, float v) {
        if (world == null) return;
        for (int i = 0; i < n; i++) {
            float a = U.hash(i * 7 + (int) (s.z * 10)) * 6.28f, h = U.hash(i * 11 + 5);
            world.tuft(s.x + U.cos(a) * 0.3f, s.y + 0.1f, s.z + U.sin(a) * 0.3f, U.cos(a) * v + s.vx * 0.6f, 1 + v * 0.7f * h, U.sin(a) * v + s.vz * 0.6f, 0.5f + 0.5f * h, 0.10f + 0.12f * h, white);
        }
    }

    /** Fluff thrown up by the edges. */
    private void spray(float dt) {
        puffWait -= dt;
        if (puffWait > 0 || world == null) return;
        puffWait = 0.022f;
        // Loose fluff hangs in the air, so that speed shows by how it rushes past.
        Skier y = you();
        float fast = U.sat((y.speed() - 12) / 16);
        if (going && !over && U.hash((int) (y.z * 71) + 3) < 0.35f + 0.65f * fast) {
            float a = U.hash((int) (y.z * 37)) * 2 - 1, b = U.hash((int) (y.z * 59) + 1), d = 22 + 26 * U.hash((int) (y.z * 83) + 2), yaw = eye.yaw;
            float fx = y.x + U.sin(yaw) * d + U.cos(yaw) * a * 9, fz = y.z + U.cos(yaw) * d - U.sin(yaw) * a * 9;
            world.tuft(fx, course.height(fx, fz, null) + 1.0f + 4.5f * b, fz, 0, 1.4f, 0, 2.2f, 0.030f + 0.025f * b, white);
        }
        for (int i = 0; i < race.skiers.length; i++) {
            Skier s = race.skiers[i];
            if (s.air || s.state != Skier.RIDE || U.abs(s.z - eye(0)) > 60 && i > 0) continue;
            float v = s.speed(), p = course.powder(s.x, s.z), much = U.sat((s.boost > 0 ? 0.5f : 0) + s.skid * 1.6f + U.sat(U.abs(s.lean) - 0.62f) * 1.3f + p * 0.5f) * U.sat((v - 5) / 8);
            float roll = U.hash((int) (s.z * 97) + i * 31);
            if (roll > much) continue;
            float side = s.lean > 0 ? -1 : 1, fx = U.sin(s.heading), fz = U.cos(s.heading), h = U.hash((int) (s.z * 53) + 7);
            // From the outer ski, away from the turn.
            float ox = s.x + fz * 0.22f * side - fx * 0.5f, oz = s.z - fx * 0.22f * side - fz * 0.5f;
            world.tuft(ox, s.ground[0] + 0.06f, oz, s.vx * 0.45f + fz * side * (1.2f + 2.6f * s.skid + h), 0.9f + 1.7f * h * (0.5f + much), s.vz * 0.45f - fx * side * (1.2f + 2.6f * s.skid + h),
                0.35f + 0.4f * h, 0.07f + 0.14f * h * (0.6f + much), white);
        }
    }

    private float eye(int i) { return you().z; }

    /** Where the skis will take you in the next second or so. */
    private void guess(Skier s) {
        aheadN = 0;
        boolean show = going && !over && s.state == Skier.RIDE;
        aheadStrong += ((show ? held ? 0.85f : 0.45f : 0) - aheadStrong) * 0.12f;
        if (aheadStrong < 0.02f) return;
        float x = s.x + U.sin(s.heading) * 1.1f, z = s.z + U.cos(s.heading) * 1.1f, h = s.heading, r = s.yawRate, v = Math.max(5, s.speed()), dt = 0.055f;
        if (s.air) { aheadStrong *= 0.8f; return; }
        float to = held ? s.want : U.clamp((float) Math.atan2(-s.ground[1], Math.max(0.05f, -s.ground[2])), -0.6f, 0.6f);
        aheadShift = -s.z * 1f;
        for (int i = 0; i < 26; i++) {
            ahead[i * 2] = x;
            ahead[i * 2 + 1] = z;
            float err = U.wrap(to - h), a = U.clamp((held ? 3.6f : 1.5f) * err * v, -15.5f, 15.5f) / v;
            r += (a - r) * U.ease(dt, 0.12f);
            h += r * dt;
            x += U.sin(h) * v * dt;
            z += U.cos(h) * v * dt;
        }
        aheadN = 26;
    }

    public void draw(World w, int width, int height, float dt, boolean others) {
        world = w;
        eye.apply(w.cam, course);
        w.up = U.step(0.20f, 0.55f, eye.rise);
        w.high = w.up > 0;
        dazed += ((you().state == Skier.TUMBLE ? 1 : 0) - dazed) * U.ease(dt, 0.15f);
        w.round = eye.swing < 1;
        w.clear[0] = you().x;
        w.clear[1] = you().y + 1;
        w.clear[2] = you().z;
        w.clear[3] = eye.rise > 0 || !going ? 0 : 1.9f + 1.6f * dazed;
        w.begin(width, height, dt);
        w.ground();
        Skier me = you();
        if (!w.high) {
            if (old != null && going) w.ghost(old, figures[0].outfit.thread, me.z - 6, me.z + 90);
            for (int i = others ? figures.length - 1 : 0; i >= 0; i--) if (U.abs(race.skiers[i].z - me.z) < 260) w.trail(trails[i], figures[i].outfit.thread, 150, 1, 1);
            if (aheadN > 0) w.tack(ahead, aheadN, aheadShift, figures[0].outfit.thread, aheadStrong);
        } else {
            // The lines swell from what the skis left to broad cords; yours is sewn over once more, from the top.
            float sewn = U.sat((eye.rise - 0.45f) / 0.55f);
            for (int i = figures.length - 1; i >= 0; i--) w.embroider(trails[i], figures[i].outfit.thread, U.mix(0.46f, 3.0f, w.up), U.mix(1, 1.7f, w.up), 1, course.length + 160);
            if (sewn > 0) w.embroider(trails[0], figures[0].outfit.thread, 5.2f, 1.9f, sewn, course.length + 30);
        }
        w.things(me.nextGate, me.lane);
        if (!w.high || eye.rise < 0.6f) for (int i = 0; i < figures.length; i++) {
            Skier s = race.skiers[i];
            float dz = s.z - me.z;
            if (i > 0 && (!others || dz > 260 || dz < -14 && eye.swing > 0.9f && eye.rise == 0)) continue;
            w.rivals = i > 0;
            w.skier(figures[i], s);
        }
        w.stepTufts(dt);
        w.tufts();
    }

    // ---- A line kept as text: metres from the middle every 8 m ---------------------------------------------------------

    public String pack() {
        Trail t = trails[0];
        StringBuilder b = new StringBuilder();
        int k = 0;
        for (float z = 0; z < course.length; z += 8) {
            while (k < t.n - 1 && t.p[k * Trail.F + 2] < z) k++;
            float d = t.p[k * Trail.F] - course.mid(t.p[k * Trail.F + 2]);
            b.append((char) (40 + Math.round(U.clamp(d + 32, 0, 64) * 1.28f)));
        }
        return b.toString();
    }

    private float[] unpack(String s) {
        float[] o = new float[s.length()];
        for (int i = 0; i < o.length; i++) o[i] = course.mid(i * 8) + (s.charAt(i) - 40) / 1.28f - 32;
        return o;
    }
}
