package bone.sim;

import java.util.ArrayList;

/** One match: three skaters and a keeper a side, three short periods, and the next goal wins if it is level after that. */
public final class Match {
    public static final int DRAW = 0, PLAY = 1, GOAL = 2, BREAK = 3, OVER = 4;
    /** Things that happened, for ears and eyes. */
    public static final int PASS = 0, SHOT = 1, CATCH = 2, SAVE = 3, POST = 4, WALL = 5, HIT = 6, STEAL = 7, SCORED = 8, WHISTLE = 9, DROP = 10, FOUL = 11, BACK = 12,
        MISS = 13, BLOCK = 14, HORN = 15, LUNGE = 16, SNOW = 17, STUCK = 18;
    /** Why a shot went in. */
    public static final int SLID = 0, REBOUND = 1, UNSEEN = 2, CLOSE = 3, FAST = 4, EDGE = 5, OTHER = 6, EMPTY = 7;
    public static final int SITS = 14;
    /** As on any pond: seven goals and the match is over. */
    public static final int ENOUGH = 7;
    /** Seconds between a goal and what follows. */
    public static final float GOAL_FOR = 2.6f;

    public static final class Event {
        public int what, side;
        public float x, z, force;
        public Skater who;
    }

    public final Rink rink;
    public final Skater[] all = new Skater[6];
    public final Keeper[] keeper = {new Keeper(0), new Keeper(1)};
    public final Brain[] brain = new Brain[2];
    public final ArrayList<Event> events = new ArrayList<Event>();
    public final int[] score = new int[2];
    public int state = DRAW, period = 1;
    /** Seconds left in the period; below 0 only in the play that finishes it. */
    public float clock;
    /** Seconds in this state. */
    public float time;
    public final float length;
    public boolean sudden;
    /** Still level after one more period: both keepers go home, and the goals are empty. */
    public boolean empty;
    /** The last goal went in while the keeper slid away from where it belonged. */
    public boolean wrongWay;
    /** Stops the match from starting anew after a goal, for lessons. */
    public boolean lesson;
    /** Nobody steers: the computer plays both sides. */
    public boolean alone;

    // The puck.
    public float px, py, pz, pvx, pvy, pvz;
    public Skater carrier, last, goingTo;
    /** The skater a person steers, or null when nobody does. */
    public Skater me;
    /** Seconds since the puck was last played. */
    public float flying = 9;
    /** A queen's pass skims over white ice. */
    public boolean light;
    public float grip = 1;

    // The last shot.
    public boolean shot;
    public int shotSide;
    public Skater shooter;
    public float shotAge = 9, shotFromX, shotFromZ, shotSpeed, shotTo, keeperX, keeperV;
    public boolean shotUnseen, shotFirst;
    private float savedAgo = 9;
    private int savedBy = -1;
    /** Seconds since a pass crossed the middle in front of a goal. */
    public float crossed = 9;
    private float passX;
    public float passWhite;
    public int why = OTHER;
    /** Where the beaten keeper belonged when the shot left. */
    public float standX;
    /** What the shooter did before the shot: 1 a pass, 2 won the puck, 3 skated across the goal. */
    private int shotHow;
    private float clockwork;
    public int scorer;
    /** Every goal of the match: side, reason, name of the piece. */
    public final ArrayList<int[]> goals = new ArrayList<int[]>();
    public final int[] shots = new int[2];

    // Face-off.
    public float dropAt;
    private int drops;
    public float drawEarly;
    private boolean landed;
    private float drawX, drawZ, drawnAt = -1;
    public int drawnBy = -1;

    // A flick made before the puck has come.
    public float readyX, readyZ, readyHard, ready;
    public boolean readyTap;
    /** Where on their goal line a swipe made before the pass arrives is meant to go; the puck may be met a little earlier or later. */
    private float readyGoal;

    private final float[] n = new float[2];
    public int seed;
    public int tick;

    public Match(Rink rink, Kind[] mine, Kind[] theirs, Style home, Style away, float length, int seed) {
        this.rink = rink;
        this.length = length;
        this.seed = seed;
        for (int i = 0; i < 3; i++) {
            all[i] = new Skater(mine[i], 0, i);
            all[3 + i] = new Skater(theirs[i], 1, i);
            all[i].fit = home.feet;
            all[3 + i].fit = away.feet;
        }
        brain[0] = new Brain(this, 0, home);
        brain[1] = new Brain(this, 1, away);
        set(keeper[0], home);
        set(keeper[1], away);
        clock = length;
        faceOff();
    }

    private static void set(Keeper k, Style s) {
        k.quick = s.quick;
        k.glove = s.glove;
        k.read = s.read;
        k.slow = s.slow;
        k.out = s.out;
    }

    public void say(int what, float x, float z, float force, int side, Skater who) {
        Event e = new Event();
        e.what = what;
        e.x = x;
        e.z = z;
        e.force = force;
        e.side = side;
        e.who = who;
        events.add(e);
    }

    public int down(int side) {
        int c = 0;
        for (Skater s : all) if (s.side == side && s.out > 0) c++;
        return c;
    }

    // ---- Face-offs ----

    public void faceOff() {
        state = DRAW;
        time = 0;
        landed = false;
        drawnAt = -1;
        drawnBy = -1;
        drawEarly = 0;
        dropAt = 1.0f + 0.7f * U.hash(seed * 31 + drops++);
        carrier = null;
        goingTo = null;
        shot = false;
        ready = 0;
        light = false;
        px = pz = pvx = pvz = pvy = 0;
        py = 2.4f;
        flying = 9;
        crossed = savedAgo = 9;
        for (Keeper k : keeper) k.reset(rink);
        for (int side = 0; side < 2; side++) {
            float a = side == 0 ? 1 : -1;
            int place = 0;
            float wing = Math.min(4.2f, rink.w * 0.55f);
            for (int i = 0; i < 3; i++) {
                Skater s = all[side * 3 + i];
                s.vx = s.vz = s.lunge = s.slow = s.dizzy = s.blind = s.wantX = s.wantZ = 0;
                s.swing = s.since = 9;
                s.face = side == 0 ? U.PI : 0;
                s.leanX = s.leanZ = 0;
                if (s.out > 0) continue;
                s.x = place == 0 ? 0 : place == 1 ? -wing : wing;
                s.z = place == 0 ? a * 1.25f : a * 4.4f;
                place++;
            }
        }
        me = alone ? null : centre(0);
        brain[0].reset();
        brain[1].reset();
    }

    public Skater centre(int side) {
        for (int i = 0; i < 3; i++) if (all[side * 3 + i].out <= 0) return all[side * 3 + i];
        return all[side * 3];
    }

    public float dropped() { return time - dropAt - 0.42f; }

    private void draw(float dt) {
        if (time > dropAt) {
            float t = (time - dropAt) / 0.42f;
            py = Math.max(0, 2.4f * (1 - t * t));
            if (t >= 1 && !landed) {
                landed = true;
                say(DROP, 0, 0, 1, -1, null);
            }
        }
        for (Skater s : all) s.move(rink, dt, false, px, pz);
        if (!landed) return;
        float since = dropped();
        // A rival waits a little longer after an early swipe of ours cannot happen: that swipe has simply lost it.
        float them = drawEarly > 0 ? 0.05f : brain[1].style.draw * (0.85f + 0.3f * U.hash(seed * 7 + drops));
        if (alone && since > brain[0].style.draw * (0.85f + 0.3f * U.hash(seed * 5 + drops))) win(0, 0, 0);
        else if (drawnAt >= 0) win(0, drawX, drawZ);
        else if (since > them) win(1, 0, 0);
    }

    private void win(int side, float dx, float dz) {
        drawnBy = side;
        Skater c = centre(side);
        c.swing = 0;
        c.swingHard = 0.4f;
        if (dx == 0 && dz == 0) {
            dx = U.hash(seed + drops * 3) < 0.5f ? -0.6f : 0.6f;
            dz = -c.ahead();
        }
        float l = U.len(dx, dz);
        dx /= l;
        dz /= l;
        // Straight at the rival is no way to win it: it slips past to one side.
        if (dz * c.ahead() > 0.75f) { dx = dx < 0 ? -0.75f : 0.75f; dz = c.ahead() * 0.65f; }
        state = PLAY;
        time = 0;
        py = 0;
        Skater to = null;
        float best = 0.6f;
        for (Skater s : all) {
            if (s.side != side || s == c || s.out > 0) continue;
            float ex = s.x - px, ez = s.z - pz, d = U.len(ex, ez), k = (ex * dx + ez * dz) / d;
            if (k > best) { best = k; to = s; }
        }
        for (int i = 0; i < 3; i++) all[(1 - side) * 3 + i].blind = 0.30f;
        c.blind = 0.25f;
        carrier = null;
        last = c;
        if (to != null) {
            launch(c, to.x - px, to.z - pz, 9.5f, 0);
            goingTo = to;
            if (side == 0 && !alone) me = to;
        } else launch(c, dx, dz, 8.5f, 0);
        say(PASS, px, pz, 0.5f, side, c);
    }

    // ---- What a skater can do ----

    private void launch(Skater from, float dx, float dz, float speed, float up) {
        float l = Math.max(1e-4f, U.len(dx, dz));
        pvx = dx / l * speed;
        pvz = dz / l * speed;
        pvy = up;
        carrier = null;
        goingTo = null;
        last = from;
        from.since = 0;
        flying = 0;
        shot = false;
        light = false;
        passX = px;
    }

    /** Seconds a puck needs from a to b at this starting speed on this ice; 9 if it never gets there. */
    public float travel(float ax, float az, float bx, float bz, float speed, boolean light) {
        float d = U.len(bx - ax, bz - az), v = speed, t = 0;
        if (d < 0.1f) return 0;
        int k = Math.max(3, (int) (d / 0.8f));
        for (int i = 0; i < k; i++) {
            float w = light ? 0 : rink.white(U.mix(ax, bx, (i + 0.5f) / k), U.mix(az, bz, (i + 0.5f) / k));
            float dt = d / k / v;
            v -= drag(v, w) * dt;
            t += dt;
            if (v < 2.0f) return 9;
        }
        return t;
    }

    /** How a puck slows: hardly on black ice, a lot in the white scrapings. */
    static float drag(float v, float white) { return 0.7f + 0.07f * v + white * (45 + 0.9f * v); }

    private float leadX, leadZ;

    /** Where a pass has to go so that it meets somebody who is moving. */
    private void lead(Skater to, float speed, boolean light) {
        float tx = to.bladeX(), tz = to.bladeZ();
        for (int i = 0; i < 4; i++) {
            float t = Math.min(1.3f, travel(px, pz, tx, tz, speed, light));
            tx = to.x + to.vx * t * 0.85f + U.sin(to.face) * 0.6f;
            tz = to.z + to.vz * t * 0.85f + U.cos(to.face) * 0.6f;
            tx = U.clamp(tx, -rink.w + 0.8f, rink.w - 0.8f);
            tz = U.clamp(tz, -rink.l + 0.8f, rink.l - 0.8f);
        }
        leadX = tx;
        leadZ = tz;
    }

    public void pass(Skater from, Skater to, float speed) {
        if (carrier != from) return;
        speed *= from.kind.pass;
        boolean lt = from.kind == Kind.QUEEN;
        lead(to, speed, lt);
        float tx = leadX, tz = leadZ;
        passWhite = lt ? 0 : rink.white(px, pz, tx, tz);
        // Uphill a little, so that the slope brings it there.
        float roll = Math.min(1.3f, travel(px, pz, tx, tz, speed, lt));
        launch(from, tx - px - 0.5f * rink.slopeX * roll * roll, tz - pz - 0.5f * rink.slopeZ * roll * roll, speed, 0);
        light = lt;
        goingTo = to;
        from.swing = 0;
        from.swingHard = 0.45f;
        from.blind = 0.35f;
        if (from.side == 0 && me != null) me = to;
        say(PASS, px, pz, speed / 20, from.side, from);
    }

    /** Off the planks: aims at the mirror image of the team-mate. */
    public boolean bank(Skater from, Skater to, float speed) {
        if (carrier != from || rink.bounce < 0.5f) return false;
        float s = (from.x + to.x) < 0 ? -1 : 1, wall = s * (rink.w - 0.1f);
        float tx = to.x + to.vx * 0.5f, tz = to.z + to.vz * 0.5f;
        float ax = Math.abs(wall - px), bx = Math.abs(wall - tx) / rink.bounce;
        float hit = pz + (tz - pz) * ax / Math.max(0.2f, ax + bx);
        if (Math.abs(hit) > rink.l - rink.corner) return false;
        launch(from, wall - px, hit - pz, speed, 0);
        goingTo = to;
        from.swing = 0;
        from.swingHard = 0.5f;
        from.blind = 0.35f;
        if (from.side == 0 && me != null) me = to;
        say(PASS, px, pz, speed / 20, from.side, from);
        return true;
    }

    public void shoot(Skater from, float tx, float power, boolean first) {
        if (carrier != from) return;
        Keeper k = keeper[1 - from.side];
        float line = k.line(rink), speed = shotSpeed(from, power, first);
        float d = U.len(tx - px, line - pz), t = d / speed;
        // Hard shots rise, soft ones stay on the ice.
        float up = Math.max(0, (0.15f + 0.75f * U.sat(power)) / t + 4.9f * t - 0.2f);
        launch(from, tx - px, line - pz, speed, Math.min(up, 4.2f));
        shot = true;
        shooter = from;
        shotSide = from.side;
        shotAge = 0;
        shotFromX = px;
        shotFromZ = pz;
        shotHow = clockwork - tookAt < 1.2f ? passed ? 1 : 2 : Math.abs(px - tookX) > 1.8f && d < 7 ? 3 : 0;
        shotSpeed = speed;
        shotFirst = first;
        shotTo = tx;
        keeperX = k.x;
        keeperV = k.vx;
        shotUnseen = screened(px, pz, tx, line, from, k);
        k.blinded = shotUnseen ? 0.13f : 0;
        k.shotFor = 0;
        k.shotX = U.mix(px, tx, U.sat(U.abs(pz - k.z) / Math.max(0.4f, U.abs(pz - line))));
        shots[from.side]++;
        from.swing = 0;
        from.swingHard = 0.6f + 0.4f * power;
        from.blind = 0.45f;
        say(SHOT, px, pz, speed / 28, from.side, from);
    }

    /** Skating sideways takes the force out of a shot; one who stands, or meets a pass, has all of it. */
    public float shotSpeed(Skater from, float power, boolean first) { return (18.5f + 6.5f * U.sat(power)) * from.kind.shot * (first ? 0.96f : lesson ? 1 : 1 - 0.5f * U.sat((U.abs(from.vx) - 2) / 3.5f)); }

    /** Someone stands between the puck and the keeper's eyes. */
    public boolean screened(float x, float z, float tx, float line, Skater from, Keeper k) {
        for (Skater s : all) {
            if (s == from || s.out > 0) continue;
            float d = U.abs(s.z - k.z), way = U.abs(z - k.z);
            if (d < 0.6f || d > 5.5f || (s.z - k.z) * (z - k.z) < 0 || d > way - 1.2f) continue;
            if (U.line(s.x, s.z, x, z, k.x, k.z) < 0.42f) return true;
        }
        return false;
    }

    public void lunge(Skater s, float dx, float dz) {
        if (s.lunge > 0 || s.slow > 0.1f || !s.free()) return;
        float l = Math.max(1e-4f, U.len(dx, dz));
        s.lunge = 0.26f;
        float v = 9.2f * (0.7f + 0.3f * s.kind.speed / 7) * (0.5f + 0.5f * s.fit);
        s.lungeX = dx / l * v;
        s.lungeZ = dz / l * v;
        s.swing = 0;
        s.swingHard = 0.5f;
        say(LUNGE, s.x, s.z, 0.5f, s.side, s);
        swerve(s);
    }

    /** From too far away a lunge is seen coming: the one with the puck cuts to the side. The better the team, the more often. */
    private void swerve(Skater s) {
        Skater c = carrier;
        if (c == null || c.side == s.side || c == me || lesson || !c.free()) return;
        float dx = c.x - s.x, dz = c.z - s.z, d = Math.max(0.1f, U.len(dx, dz));
        boolean slips = brain[c.side].style.slips;
        if (d < (slips ? 0.95f : 1.25f) || d > 3.4f || !slips && U.hash(seed + tick) > brain[c.side].style.eyes) return;
        dx /= d;
        dz /= d;
        // To the side it is already going, unless the planks are there.
        float to = c.vx * -dz + c.vz * dx >= 0 ? 1 : -1;
        if (Math.abs(c.x - dz * to * 2) > rink.w - 0.5f) to = -to;
        c.vx = c.vx * 0.5f - dz * to * 4.6f;
        c.vz = c.vz * 0.5f + dx * to * 4.6f;
    }

    // ---- A person's finger ----

    /** Where the finger steers; 0, 0 when it does not. */
    public float steerX, steerZ;

    /** A swipe: with the puck it sends it, without it is a lunge. hard is 0..1. */
    public void flick(float dx, float dz, float hard) {
        float l = U.len(dx, dz);
        if (l < 1e-4f || me == null) return;
        idle = 0;
        dx /= l;
        dz /= l;
        if (state == DRAW) {
            if (time < 0.25f || drawnAt >= 0 || drawEarly > 0) return;
            if (!landed) { drawEarly = Math.max(0.01f, time); return; }
            drawnAt = time;
            drawX = dx;
            drawZ = dz;
            return;
        }
        if (state != PLAY) return;
        if (carrier == me) { play(me, dx, dz, hard, false); return; }
        if (coming()) {
            // Before the pass arrives: it will be played on at first touch.
            readyX = dx;
            readyZ = dz;
            readyHard = hard;
            readyTap = false;
            float line = keeper[1].line(rink), cross = dz < 0 ? me.x + dx * (line - me.z) / dz : 99;
            readyGoal = Math.abs(cross) < Rink.MOUTH + 1 && me.z - line < 13 ? cross : 99;
            ready = 1.4f;
            return;
        }
        // A little help towards the puck if the swipe is nearly at it.
        float ex = px - me.x, ez = pz - me.z, d = U.len(ex, ez);
        if (carrier != null && carrier.side == 1) {
            float t = Math.min(0.3f, d / 9);
            ex = px + carrier.vx * t - me.x;
            ez = pz + carrier.vz * t - me.z;
            float e = Math.max(1e-4f, U.len(ex, ez));
            if (d < 3.6f && (ex * dx + ez * dz) / e > 0.72f) { dx = ex / e; dz = ez / e; }
        } else if (carrier == null && d < 3.0f && (ex * dx + ez * dz) / Math.max(d, 1e-4f) > 0.7f) { dx = ex / d; dz = ez / d; }
        lunge(me, dx, dz);
    }

    /** Less room than this between a pass and the nearest rival, and it will probably be cut out. */
    public static final float FREE = 0.6f;

    /** Metres to spare past the rivals for a pass from where the puck is to s, on this ice, with each of them stepping in as fast as he can. */
    public float room(Skater s) {
        Skater c = carrier;
        if (c == null) return 3;
        float speed = 17 * c.kind.pass, worst = 3, t = 0, v = speed;
        boolean lt = c.kind == Kind.QUEEN;
        lead(s, speed, lt);
        float dx = leadX - px, dz = leadZ - pz, d = Math.max(0.1f, U.len(dx, dz));
        int k = Math.max(4, (int) (d / 0.5f));
        for (int i = 1; i <= k; i++) {
            float x = px + dx * i / k, z = pz + dz * i / k, dt = d / k / v;
            v -= drag(v, lt ? 0 : rink.white(x, z)) * dt;
            t += dt;
            if (v < 2) return -1;
            for (Skater o : all) {
                if (o.side == c.side || !o.free() || t < 0.05f) continue;
                float reach = (o.speed() < 4.5f ? SR : 0.80f) * (v > 15 ? 0.82f : 1) * o.kind.reach, step = Math.max(0, t - 0.12f);
                worst = Math.min(worst, U.len(o.x + o.vx * t - x, o.z + o.vz * t - z) - reach - 4 * step * step * o.fit);
            }
            for (float[] q : rink.rocks) worst = Math.min(worst, U.len(q[0] - x, q[1] - z) - q[2] - 0.1f);
        }
        return worst;
    }

    /** Whether a pass to s will probably get there. */
    public boolean free(Skater s) { return room(s) >= FREE; }

    /** The pass on its way is meant for the skater under the finger. */
    public boolean coming() { return state == PLAY && carrier == null && goingTo != null && goingTo == me; }

    /** Sends the puck the way of a swipe: at the goal, to a team-mate, or just there. */
    void play(Skater s, float dx, float dz, float hard, boolean first) {
        Keeper k = keeper[1 - s.side];
        float line = k.line(rink), in = (line - pz) / (dz == 0 ? 1e-4f : dz);
        float cross = px + dx * in, dist = Math.abs(line - pz);
        boolean at = in > 0 && dist < 17 && Math.abs(cross) < 6 + dist;
        // How far, in angle, the swipe misses the mouth of the goal.
        float off = 9, near = U.clamp(cross, -Rink.MOUTH, Rink.MOUTH);
        if (at) off = Math.abs(U.turn(U.atan2(dx, dz), U.atan2(near - px, line - pz)));
        Skater to = null;
        float best = 0.45f;
        for (Skater m : all) {
            if (m.side != s.side || m == s || m.out > 0) continue;
            float t = Math.min(0.8f, U.len(m.x - px, m.z - pz) / 15);
            float a = Math.abs(U.turn(U.atan2(dx, dz), U.atan2(m.x + m.vx * t - px, m.z + m.vz * t - pz)));
            if (a < best) { best = a; to = m; }
        }
        if (at && off < 0.02f && !(to != null && best < 0.10f && U.len(to.x - px, to.z - pz) < dist * 0.8f && Math.abs(cross) > Rink.MOUTH * 0.75f)) to = null;
        else if (at && to != null && off < 0.17f && off < best) to = null;
        if (to != null) { pass(s, to, 14 + 7 * hard); return; }
        if (at && off < 0.24f) {
            float edge = Rink.MOUTH - 0.20f;
            // From far out a swipe cannot be that exact: anything near a side goes to that side.
            float t = U.clamp(cross, -edge, edge);
            if (Math.abs(cross) > 0.35f) t = U.mix(t, Math.signum(cross) * edge, 0.7f);
            shoot(s, t, hard, first);
            return;
        }
        launch(s, dx, dz, 11 + 11 * hard, 0);
        s.swing = 0;
        s.swingHard = 0.5f;
        s.blind = 0.4f;
        say(PASS, px, pz, 0.7f, s.side, s);
    }

    /** A tap: to the team-mate nearest to it. Without the puck, take that one over. */
    public void tap(float x, float z) {
        if (state != PLAY || me == null) return;
        idle = 0;
        Skater to = null;
        float best = 1e9f;
        for (Skater m : all) {
            if (m.side != 0 || m == me || m.out > 0) continue;
            float d = U.len(m.x - x, m.z - z);
            if (d < best) { best = d; to = m; }
        }
        if (to == null) return;
        if (carrier == me) pass(me, to, 17);
        else if (coming()) {
            ready = 1.4f;
            readyTap = true;
            readyX = to.number;
        } else if (U.len(me.x - x, me.z - z) > best) { me = to; chosen = 0; }
    }

    private float chosen;

    // ---- Time ----

    private float left;

    public void run(float dt) {
        left += dt;
        while (left >= 1 / 120f) {
            left -= 1 / 120f;
            step(1 / 120f);
        }
    }

    public void step(float dt) {
        rink.gentle = state != PLAY;
        time += dt;
        tick++;
        if (state == DRAW) {
            draw(dt);
            for (Keeper k : keeper) k.move(rink, px, pz, dt, !lesson && (carrier != null ? carrier.side : goingTo != null ? goingTo.side : last != null ? last.side : -1) == k.side);
            return;
        }
        if (state == BREAK || state == OVER) {
            for (Skater s : all) { s.wantX = s.wantZ = 0; if (s.out <= 0) s.move(rink, dt, false, px, pz); }
            return;
        }
        boolean live = state == PLAY;
        if (live) {
            clock -= dt;
            chosen += dt;
            for (Skater s : all) {
                if (s.out <= 0) continue;
                s.out -= dt;
                if (s.out <= 0) comeBack(s);
            }
            if (clock <= 0 && !(shot && shotAge < 1.2f) && !(savedAgo < 0.5f)) {
                endPeriod();
                return;
            }
        }
        brain[1].run(dt);
        brain[0].run(dt);
        if (me != null) steer();
        flying += dt;
        shotAge += dt;
        idle += dt;
        unsteered = holding ? 0 : unsteered + dt;
        savedAgo += dt;
        crossed += dt;
        clockwork += dt;
        ready -= dt;
        for (Skater s : all) if (s.out <= 0) s.move(rink, dt, s == carrier, px, pz);
        bodies();
        if (carrier != null) carry(dt);
        else { fly(dt / 2); if (carrier == null) fly(dt / 2); }
        for (Keeper k : keeper) {
            if (!shot) k.shotFor = -1;
            if (carrier != null) k.oldZ = k.z;
            k.move(rink, px, pz, dt, !lesson && (carrier != null ? carrier.side : goingTo != null ? goingTo.side : last != null ? last.side : -1) == k.side);
            if (k.hold > 0 && live) hold(k, dt);
        }
        if (live && keeper[0].hold <= 0 && keeper[1].hold <= 0) {
            if (carrier == null) grab();
            else contest(dt);
        }
        if (live && carrier == null && flying > 7 && keeper[0].hold <= 0 && keeper[1].hold <= 0) { flying = 0; pvx -= px * 0.4f; pvz -= pz * 0.15f; }
        if (state == GOAL && time > GOAL_FOR && !lesson) {
            if (sudden || score[0] >= ENOUGH || score[1] >= ENOUGH) finish();
            else if (clock <= 0) endPeriod();
            else faceOff();
        }
    }

    private void endPeriod() {
        say(HORN, 0, 0, 1, -1, null);
        time = 0;
        carrier = null;
        goingTo = null;
        shot = false;
        if (period >= 3 && score[0] != score[1]) { finish(); return; }
        state = BREAK;
        if (period >= 3) sudden = true;
    }

    private void finish() {
        state = OVER;
        time = 0;
        carrier = null;
    }

    /** From a break into the next period, on freshly swept ice. */
    public void next() {
        if (state != BREAK) return;
        period++;
        if (period >= 5) { empty = true; for (Keeper k : keeper) k.away = true; }
        clock = length;
        rink.sweep();
        faceOff();
    }

    private void comeBack(Skater s) {
        s.out = 0;
        s.x = s.side == 0 ? -rink.w + 0.9f : rink.w - 0.9f;
        s.z = 0;
        s.vx = s.vz = 0;
        s.since = 9;
        say(BACK, s.x, s.z, 1, s.side, s);
    }

    /** Seconds since a finger last did anything, and since it last steered. */
    public float idle, unsteered;
    /** A finger lies on the glass. */
    public boolean holding;

    /** With no finger on the glass the piece drifts on slowly by itself, so that nobody stands frozen; all that wins a match is left to the finger. */
    public boolean resting() { return unsteered > 0.3f && !holding && !lesson; }

    /** The finger's skater. It changes by itself only when it would be silly not to. */
    private void steer() {
        if (state == PLAY) {
            if (me.out > 0) me = nearest(0, null);
            if (carrier != null && carrier.side == 0) me = carrier;
            else if (goingTo != null && goingTo.side == 0 && carrier == null) me = goingTo;
            else {
                Skater s = nearest(0, null);
                float a = reach(me), b = reach(s);
                // Under a finger, or stopped in a pass, a piece stays the player's until it is clearly out of play. Lifting the finger gives the nearest.
                boolean kept = holding || unsteered < 1.5f && inPass(me);
                if (s != me && (kept ? chosen > 1.6f && a > KEEP && a > b + 4 && !inPass(me) : chosen > 0.35f && a > b + 0.8f)) { me = s; chosen = 0; }
            }
        }
        float l = U.len(steerX, steerZ);
        if (l > 0.08f) idle = unsteered = 0;
        else if (state == PLAY && resting()) return;
        if (l > 0.08f) {
            me.wantX = steerX / Math.max(1, l);
            me.wantZ = steerZ / Math.max(1, l);
        } else if (state == PLAY && coming()) brain[0].meet(me);
        else me.wantX = me.wantZ = 0;
    }

    private static final float KEEP = 9;

    /** Whether somebody stands between the rival with the puck and the goal or one of his mates, or in the way of a pass that is under way. */
    private boolean inPass(Skater s) {
        if (U.line(s.x, s.z, px, pz, 0, keeper[s.side].line(rink)) < 1.4f) return true;
        if (carrier == null) return goingTo != null && goingTo.side != s.side && U.line(s.x, s.z, px, pz, goingTo.x, goingTo.z) < 1.4f;
        for (Skater o : all) if (o.side == carrier.side && o != carrier && o.out <= 0 && U.line(s.x, s.z, px, pz, o.x, o.z) < 1.4f) return true;
        return false;
    }

    private float reach(Skater s) { return U.len(s.x + s.vx * 0.3f - px - pvx * 0.25f, s.z + s.vz * 0.3f - pz - pvz * 0.25f); }

    public Skater nearest(int side, Skater not) {
        Skater b = null;
        float best = 1e9f;
        for (Skater s : all) {
            if (s.side != side || s.out > 0 || s == not) continue;
            float d = reach(s) + (s.dizzy > 0 ? 3 : 0);
            if (d < best) { best = d; b = s; }
        }
        return b;
    }

    // ---- Bodies ----

    private void bodies() {
        for (int i = 0; i < 6; i++) {
            Skater a = all[i];
            if (a.out > 0) continue;
            for (int j = i + 1; j < 6; j++) {
                Skater b = all[j];
                if (b.out > 0) continue;
                float dx = b.x - a.x, dz = b.z - a.z, d = U.len(dx, dz), r = 0.92f;
                boolean charge = a.side != b.side && (a.lunge > 0 || b.lunge > 0);
                if (d >= (charge ? 1.02f : r) || d < 1e-4f) continue;
                if (charge) {
                    Skater h = a.lunge > 0 ? a : b, v = h == a ? b : a;
                    if (h.lunge > 0 && v.dizzy <= 0) strike(h, v);
                }
                if (d >= r) continue;
                dx /= d;
                dz /= d;
                float wa = b.kind.weight / (a.kind.weight + b.kind.weight), in = r - d;
                a.x -= dx * in * wa;
                a.z -= dz * in * wa;
                b.x += dx * in * (1 - wa);
                b.z += dz * in * (1 - wa);
                float v = (b.vx - a.vx) * dx + (b.vz - a.vz) * dz;
                if (v < 0) {
                    a.vx += dx * v * wa * 1.1f;
                    a.vz += dz * v * wa * 1.1f;
                    b.vx -= dx * v * (1 - wa) * 1.1f;
                    b.vz -= dz * v * (1 - wa) * 1.1f;
                }
            }
            inside(a);
        }
    }

    private void inside(Skater a) {
        float e = rink.edge(a.x, a.z, n);
        if (e < 0.5f) {
            a.x += n[0] * (0.5f - e);
            a.z += n[1] * (0.5f - e);
            float v = a.vx * n[0] + a.vz * n[1];
            if (v < 0) { a.vx -= n[0] * v; a.vz -= n[1] * v; }
        }
        for (float[] q : rink.rocks) push(a, q[0], q[1], q[2] + 0.45f);
        for (Keeper k : keeper) {
            if (!k.away) push(a, k.x, k.z, 0.92f);
            // The goal itself.
            float g = k.line(rink), back = g + (k.side == 0 ? Rink.DEEP : -Rink.DEEP), lo = Math.min(g, back) - 0.45f, hi = Math.max(g, back) + 0.45f, w = Rink.MOUTH + 0.45f;
            if (Math.abs(a.x) < w && a.z > lo && a.z < hi) {
                float sx = w - Math.abs(a.x), s0 = a.z - lo, s1 = hi - a.z, m = Math.min(sx, Math.min(s0, s1));
                if (m == sx) { a.x = a.x < 0 ? -w : w; a.vx = 0; }
                else if (m == s0) { a.z = lo; a.vz = Math.min(0, a.vz); }
                else { a.z = hi; a.vz = Math.max(0, a.vz); }
            }
        }
    }

    private void push(Skater a, float x, float z, float r) {
        float dx = a.x - x, dz = a.z - z, d = U.len(dx, dz);
        if (d >= r || d < 1e-4f) return;
        dx /= d;
        dz /= d;
        a.x = x + dx * r;
        a.z = z + dz * r;
        float v = a.vx * dx + a.vz * dz;
        if (v < 0) { a.vx -= dx * v; a.vz -= dz * v; }
    }

    /** A lunge has reached somebody. */
    private void strike(Skater h, Skater v) {
        float l = Math.max(1e-4f, U.len(h.lungeX, h.lungeZ)), dx = h.lungeX / l, dz = h.lungeZ / l;
        boolean had = v == carrier, fair = had || v.since < 0.55f || U.len(px - v.x, pz - v.z) < 1.5f && carrier == null;
        h.lunge = 0;
        h.slow = 0.18f;
        h.vx *= 0.35f;
        h.vz *= 0.35f;
        if (state != PLAY) return;
        float toX = px - h.x, toZ = pz - h.z, to = Math.max(0.1f, U.len(toX, toZ));
        if (!fair && !lesson && to < 4 && (toX * dx + toZ * dz) / to > 0.7f) {
            // He went for the puck and somebody was in the way: a bump, nobody falls and nobody is sent off.
            v.vx += dx * 1.6f;
            v.vz += dz * 1.6f;
            say(HIT, v.x, v.z, 0.3f, h.side, v);
            return;
        }
        v.knocks++;
        v.knocked = 0;
        if (fair && v.knocks < v.kind.stands) {
            // It rocks on its base but stays where it is.
            v.vx = v.vx * 0.4f + dx * 1.5f;
            v.vz = v.vz * 0.4f + dz * 1.5f;
            h.slow = 0.7f;
            h.vx = -dx * 2.5f;
            h.vz = -dz * 2.5f;
            say(HIT, v.x, v.z, 0.5f, h.side, v);
            return;
        }
        v.knocks = 0;
        v.dizzy = fair ? 0.65f : 0.9f;
        v.vx = v.vx * 0.3f + dx * 4.2f / v.kind.weight;
        v.vz = v.vz * 0.3f + dz * 4.2f / v.kind.weight;
        say(HIT, v.x, v.z, 1, h.side, v);
        if (had) {
            carrier = null;
            last = h;
            goingTo = null;
            v.since = 0;
            v.blind = 0.7f;
            flying = 0;
            shot = false;
            // The puck stops near the one who won it.
            pvx = dx * 2.2f + h.vx * 0.3f;
            pvz = dz * 2.2f + h.vz * 0.3f;
            pvy = 0;
            h.slow = 0;
            say(STEAL, px, pz, 1, h.side, h);
        }
        if (!fair && down(h.side) == 0 && !lesson) {
            h.out = SITS;
            h.x = h.side == 0 ? -rink.w - 1.3f : rink.w + 1.3f;
            h.z = h.side == 0 ? 1.2f : -1.2f;
            h.vx = h.vz = h.lunge = h.slow = 0;
            h.face = h.side == 0 ? U.PI / 2 : -U.PI / 2;
            if (me == h) { me = nearest(0, h); chosen = 0; }
            say(FOUL, h.x, h.z, 1, h.side, h);
        }
    }

    // ---- The puck ----

    private void carry(float dt) {
        Skater c = carrier;
        float t = tick / 120f, s = c.speed();
        // Small touches from side to side as it skates.
        float k = U.sin(t * 9) * 0.13f * U.sat(s / 5);
        float tx = c.bladeX() + U.cos(c.face) * k, tz = c.bladeZ() - U.sin(c.face) * k;
        float ox = px, oz = pz;
        px = U.ease(px + c.vx * dt, tx, 16, dt);
        pz = U.ease(pz + c.vz * dt, tz, 16, dt);
        py = U.to(py, 0, 4 * dt);
        // Not through the planks, nor through the net from outside.
        float e = rink.edge(px, pz, n);
        if (e < 0.12f) { px += n[0] * (0.12f - e); pz += n[1] * (0.12f - e); }
        for (Keeper q : keeper) {
            float g = q.line(rink), a = q.side == 0 ? pz - g : g - pz;
            if (a > -0.08f && a < Rink.DEEP + 0.1f && Math.abs(px) < Rink.MOUTH + 0.1f) {
                if (Math.abs(px) > Rink.MOUTH - 0.35f) px = Math.signum(px) * (Rink.MOUTH + 0.1f);
                else pz = a > Rink.DEEP * 0.6f ? g + (q.side == 0 ? 1 : -1) * (Rink.DEEP + 0.1f) : g - (q.side == 0 ? 1 : -1) * 0.1f;
            }
        }
        pvx = (px - ox) / dt;
        pvz = (pz - oz) / dt;
        c.since = 0;
        flying = 0;
        if (ready > 0 && c == me) {
            ready = 0;
            if (readyTap) { Skater m = all[(int) readyX]; if (m != c && m.out <= 0) pass(c, m, 17); }
            else {
                float dx = readyX, dz = readyZ, line = keeper[1].line(rink);
                if (readyGoal < 90) { dx = readyGoal - px; dz = line - pz; float l = Math.max(1e-4f, U.len(dx, dz)); dx /= l; dz /= l; }
                play(c, dx, dz, readyHard, true);
            }
        }
    }

    /** A rival close to the puck works it loose. */
    private void contest(float dt) {
        Skater c = carrier, by = null;
        float worst = 0;
        for (Skater s : all) {
            if (s.side == c.side || !s.free() || s.slow > 0.25f) continue;
            float d = Math.min(U.len(s.x - px, s.z - pz), U.len(s.bladeX() - px, s.bladeZ() - pz) + 0.25f), r = 0.95f * (0.75f + 0.25f * s.kind.reach);
            if (d < r && 1 - d / r + 0.25f > worst) { worst = 1 - d / r + 0.25f; by = s; }
        }
        for (Keeper k : keeper) if (!k.away && k.side != c.side && U.len(px - k.x, pz - k.z) < 1.3f) {
            // Skating into the keeper hands it the puck.
            catchIt(k);
            return;
        }
        if (by == null) { grip = Math.min(1, grip + dt * 1.6f); return; }
        // A back between him and the puck keeps it safe: turning away works against sticks too.
        float bx = by.x - c.x, bz = by.z - c.z, bl = Math.max(0.1f, U.len(bx, bz)), before = (bx * U.sin(c.face) + bz * U.cos(c.face)) / bl;
        grip -= dt * (0.3f + 0.75f * worst) * U.mix(0.35f, 1, U.step(-0.5f, 0.5f, before)) * (by == me ? 0.6f : 0.45f + 1.1f * brain[by.side].style.press) / (c.kind.stands > 1 ? 1.2f : 1);
        if (grip > 0) return;
        c.blind = 0.55f;
        c.slow = 0.2f;
        take(by);
        say(STEAL, px, pz, 0.6f, by.side, by);
    }

    /** How the one with the puck came by it, since when and where. */
    private float tookAt, tookX;
    private boolean passed;

    /** Seconds the one with the puck has had it. */
    float heldFor() { return clockwork - tookAt; }

    private void take(Skater s) {
        passed = last != null && last != s && last.side == s.side && flying < 2;
        tookAt = clockwork;
        tookX = px;
        carrier = s;
        last = s;
        goingTo = null;
        shot = false;
        light = false;
        grip = 1;
        pvy = 0;
        flying = 0;
        s.since = 0;
        brain[s.side].got();
        if (s.side == 0 && me != null) { me = s; chosen = 0; }
    }

    /** Whoever stands ready in a pass reaches further than one rushing by. */
    static final float SR = 1.4f;
    /** The one under the finger, stopped in a pass of the rivals, holds his stick right out. */
    static final float WIDE = 2.4f;

    public boolean standsReady(Skater s) {
        return s == me && !lesson && s.speed() < 3 && s.lunge <= 0 && s.free() && (carrier != null ? carrier.side == 1 : last != null && last.side == 1 && !shot);
    }

    private void grab() {
        if (py > 0.55f) return;
        float v = U.len(pvx, pvz);
        Skater best = null;
        float near = 1e9f;
        for (Skater s : all) {
            if (s.out > 0 || s.dizzy > 0 || s.blind > 0) continue;
            float d = Math.min(U.len(s.x - px, s.z - pz), U.len(s.bladeX() - px, s.bladeZ() - pz));
            boolean mine = s == goingTo;
            float r = mine ? 1.0f * Math.max(1, s.kind.reach * 0.8f) : (!lesson && s.speed() < 4.5f && s.swing > 0.5f && !(s.side == 0 && s != me) ? standsReady(s) ? WIDE : SR : 0.80f) * s.kind.reach;
            // A hard shot is not caught, only blocked by a body in its way.
            if (shot) {
                if (s.side != shotSide && U.len(s.x - px, s.z - pz) < BODY && shotAge > 0.04f) {
                    say(BLOCK, px, pz, v / 25, s.side, s);
                    pvx = -pvx * 0.22f + s.vx * 0.4f;
                    pvz = -pvz * 0.22f + s.vz * 0.4f;
                    pvy = 0.5f;
                    shot = false;
                    s.blind = 0.25f;
                    return;
                }
                if (v > 12) continue;
            }
            if (s.side != last.side && v > 15) r *= 0.82f;
            if (s.side != last.side && flying < 0.07f) continue;
            if (d < r && d / r < near) { near = d / r; best = s; }
        }
        if (best == null) return;
        boolean pass = best.side == last.side && best != last;
        if (pass && passX * px < 0 && Math.abs(passX - px) > 2.5f && best.x * best.x + sq(best.z - keeper[1 - best.side].line(rink)) < 170) crossed = 0;
        int from = last.side;
        take(best);
        if (best.side != from) say(STEAL, px, pz, 0.4f, best.side, best);
        else say(CATCH, px, pz, U.sat(v / 20), best.side, best);
    }

    private static float sq(float v) { return v * v; }

    private void fly(float dt) {
        float v = U.len(pvx, pvz);
        for (Keeper k : keeper) if (k.hold > 0) return;
        if (py <= 0.001f && pvy <= 0) {
            float w = light ? 0 : rink.white(px, pz);
            if (v > 0) {
                float d = Math.min(v, drag(v, w) * dt);
                pvx -= pvx / v * d;
                pvz -= pvz / v * d;
            }
            pvx += rink.slopeX * dt;
            pvz += rink.slopeZ * dt;
            py = 0;
        } else {
            pvy -= 9.8f * dt;
            py += pvy * dt;
            if (py < 0) { py = 0; pvy = pvy < -1.5f ? -pvy * 0.3f : 0; }
        }
        float ox = px, oz = pz;
        px += pvx * dt;
        pz += pvz * dt;
        if (state == GOAL) { inNet(); return; }
        for (Keeper k : keeper) {
            if (meets(k, ox, oz, v)) return;
            if (goal(k, ox, oz)) return;
        }
        for (float[] q : rink.rocks) round(q[0], q[1], q[2] + 0.1f, 0.55f, false);
        float e = rink.edge(px, pz, n);
        if (e < 0.1f) {
            px += n[0] * (0.1f - e);
            pz += n[1] * (0.1f - e);
            float a = pvx * n[0] + pvz * n[1];
            if (a < 0) {
                float tx = pvx - n[0] * a, tz = pvz - n[1] * a, b = rink.bounce, keep = 0.55f + 0.4f * b;
                pvx = tx * keep - n[0] * a * b;
                pvz = tz * keep - n[1] * a * b;
                if (a < -2) say(b > 0.5f ? WALL : SNOW, px, pz, U.sat(-a / 18), -1, null);
                if (shot) missed();
                if (goingTo != null && flying > 0.9f) goingTo = null;
            }
        }
        if (goingTo != null && (flying > 1.9f || v < 1.5f && flying > 0.4f)) goingTo = null;
    }

    private void missed() {
        if (shot) say(MISS, px, pz, 1, shotSide, shooter);
        shot = false;
        for (Keeper k : keeper) k.shotFor = -1;
    }

    /** Bounces off something round. */
    private boolean round(float x, float z, float r, float lively, boolean post) {
        float dx = px - x, dz = pz - z, d = U.len(dx, dz);
        if (d >= r || d < 1e-5f) return false;
        dx /= d;
        dz /= d;
        px = x + dx * r;
        pz = z + dz * r;
        float a = pvx * dx + pvz * dz;
        if (a < 0) {
            pvx -= dx * a * (1 + lively);
            pvz -= dz * a * (1 + lively);
            say(post ? POST : WALL, px, pz, U.sat(-a / 14), -1, null);
            if (post && shot) missed();
        }
        return true;
    }

    private static final float DOWN = 0.6f;

    /** The puck reaches a keeper. */
    private boolean meets(Keeper k, float ox, float oz, float v) {
        if (k.away) return false;
        boolean towards = k.side == 0 ? pvz > 0 : pvz < 0;
        float a = k.z, was = k.oldZ;
        k.oldZ = a;
        // The keeper steps in and out itself, so where it stood before counts for where the puck was before.
        boolean through = (oz - was) * (pz - a) <= 0 && towards;
        if (!through) {
            // A slow puck at its feet is simply picked up.
            if (state == PLAY && v < 9 && U.len(px - k.x, pz - k.z) < 0.75f && py < 0.9f && flying > 0.12f) { catchIt(k); return true; }
            return false;
        }
        float t = Math.abs(pz - oz) < 1e-6f ? 0 : U.sat((a - oz) / (pz - oz)), x = ox + (px - ox) * t, off = x - k.x;
        if (py > 1.5f || Math.abs(off) > k.cover(off < 0 ? -1 : 1) + 0.09f) return false;
        if (shot) { k.saved = 0; savedAgo = 0; savedBy = k.side; }
        px = x;
        pz = a + (k.side == 0 ? -0.12f : 0.12f);
        float wide = off / (Keeper.HALF + Keeper.THROW);
        // A shot from far away is seen coming for so long that it is held, not only stopped.
        float far = lesson || !shot ? 0 : 0.9f * U.sat((U.len(shotFromX, k.line(rink) - shotFromZ) - 8) / 4);
        if (v < 13 || Math.abs(wide) < k.glove + far) {
            catchIt(k);
            return true;
        }
        say(SAVE, px, pz, U.sat(v / 26), k.side, null);
        // It takes a moment to get up again: the time to be there first.
        k.down = DOWN;
        // Off the shield or the pad, out to that side.
        float hard = U.clamp(v / 24, 0.6f, 1.25f);
        pvx = Math.signum(off) * (4.4f + 5.0f * Math.abs(wide)) * hard;
        pvz = (k.side == 0 ? -1 : 1) * (4.2f - 2.0f * Math.abs(wide)) * hard;
        pvy = 0.8f;
        last = nearest(k.side, null) == null ? last : last;
        shot = false;
        goingTo = null;
        flying = 0;
        k.shotFor = -1;
        return true;
    }

    private void catchIt(Keeper k) {
        if (carrier != null) { carrier.blind = 0.8f; carrier = null; }
        say(SAVE, px, pz, 0.35f, k.side, null);
        k.hold = 0.75f;
        k.again = k.threw < 3.5f ? k.again + 1 : 0;
        k.shotFor = -1;
        k.saved = 0;
        savedAgo = 9;
        shot = false;
        goingTo = null;
        pvx = pvz = pvy = 0;
        flying = 0;
    }

    private void hold(Keeper k, float dt) {
        k.hold -= dt;
        float in = k.side == 0 ? -1 : 1;
        px = U.ease(px, k.x + 0.15f, 14, dt);
        pz = U.ease(pz, k.z + in * 0.45f, 14, dt);
        py = 0;
        if (k.hold > 0) return;
        // Out to the team-mate with the most room round the way there.
        Skater to = null;
        float best = -9;
        for (Skater s : all) {
            if (s.side != k.side || s.out > 0) continue;
            float room = 3;
            for (Skater o : all) if (o.side != k.side && o.out <= 0) room = Math.min(room, U.line(o.x, o.z, px, pz, s.x, s.z));
            float d = U.len(s.x - px, s.z - pz), q = room - Math.abs(d - 7) * 0.12f - rink.white(px, pz, s.x, s.z);
            q -= room < 1.2f ? 3 * (1.2f - room) : 0;
            if (q > best) { best = q; to = s; }
        }
        if (to == null) return;
        if (k.again > 0) { clear(k, in); return; }
        // Nobody free: it waits a little longer for someone to get away.
        if (best < -0.4f && k.saved < 2.2f) { k.hold = 0.12f; return; }
        float d = U.len(to.x + to.vx * 0.4f - px, to.z + to.vz * 0.4f - pz);
        Skater f = to;
        launch(f, to.x + to.vx * 0.4f - px, to.z + to.vz * 0.4f - pz, U.clamp(9 + d * 0.55f, 10, 17), 0);
        f.since = 9;
        goingTo = to;
        for (Skater o : all) if (o.side != k.side && U.len(o.x - k.x, o.z - k.z) < 5) o.blind = Math.max(o.blind, 0.55f);
        if (k.side == 0 && me != null) me = to;
        k.threw = 0;
        say(PASS, px, pz, 0.5f, k.side, null);
    }

    /** Crowded in twice running, a keeper lifts the puck over everybody, far up the ice on the emptier side. */
    private void clear(Keeper k, float in) {
        float left = 0;
        Skater from = null;
        for (Skater s : all) {
            if (s.out > 0) continue;
            if (s.side != k.side) left += s.x;
            else if (from == null || Math.abs(s.z - k.z) > Math.abs(from.z - k.z)) from = s;
        }
        launch(from, (left > 0 ? -1 : 1) * rink.w * 0.55f - px, in * rink.goal * 1.1f, 15, 4.6f);
        from.since = 9;
        for (Skater o : all) if (o.side != k.side && U.len(o.x - k.x, o.z - k.z) < 5) o.blind = Math.max(o.blind, 0.55f);
        k.again = 0;
        k.threw = 0;
        say(PASS, px, pz, 0.9f, k.side, null);
    }

    private boolean goal(Keeper k, float ox, float oz) {
        float g = k.line(rink), s = k.side == 0 ? 1 : -1;
        float a0 = (oz - g) * s, a1 = (pz - g) * s;
        for (int i = -1; i <= 1; i += 2) if (py < Rink.HIGH) round(i * Rink.MOUTH, g, Rink.POST + 0.09f, 0.6f, true);
        if (a0 < 0 && a1 >= 0) {
            float t = a0 / (a0 - a1), x = ox + (px - ox) * t;
            if (Math.abs(x) < Rink.MOUTH && py < Rink.HIGH) {
                if (state != PLAY) return false;
                scored(1 - k.side);
                return true;
            }
            if (Math.abs(x) < Rink.MOUTH && py < Rink.HIGH + 0.16f) {
                pvz = -pvz * 0.4f;
                pvy = 1;
                say(POST, px, pz, 1, -1, null);
                missed();
                return true;
            }
        }
        // The outside of the net.
        float a = (pz - g) * s;
        if (a > 0 && a < Rink.DEEP && Math.abs(px) < Rink.MOUTH && py < Rink.HIGH) {
            if (Math.abs(ox) >= Rink.MOUTH) { px = Math.signum(ox) * Rink.MOUTH; pvx *= -0.25f; pvz *= 0.7f; }
            else { pz = g + s * Rink.DEEP; pvz *= -0.25f; pvx *= 0.7f; }
            if (shot) missed();
        }
        return false;
    }

    /** What truly let it in: play the same shot again against a keeper who stood where he should, still, and saw it. */
    private int reason(Keeper k) {
        wrongWay = false;
        if (k.away) return EMPTY;
        if (savedAgo < 1.6f && savedBy == k.side) return REBOUND;
        if (!shot && shotAge > 1.5f) return OTHER;
        float line = k.line(rink), stand = Keeper.place(rink, line, k.out, shotFromX, shotFromZ, k.side);
        float set = k.room(rink, shotFromX, shotFromZ, shotTo, shotSpeed, stand, 0), was = k.room(rink, shotFromX, shotFromZ, shotTo, shotSpeed, keeperX, keeperV);
        standX = stand;
        wrongWay = keeperV * (stand - keeperX) < 0;
        // Late means that it can be seen to be late: still on its way, or a good step from where it belongs.
        if (set < 0.03f && was > 0) return U.abs(keeperV) > 0.7f || U.abs(keeperX - stand) > 0.28f ? SLID : EDGE;
        if (set < 0.03f && shotUnseen) return UNSEEN;
        if (set > 0 && k.room(rink, shotFromX, shotFromZ, shotTo, Math.min(shotSpeed, 21.5f), stand, 0) < 0) return FAST;
        // The sums say it should have been held and it went in all the same: say what could be seen.
        return set > 0 ? CLOSE : !shot ? OTHER : U.abs(keeperV) > 0.7f || U.abs(keeperX - stand) > 0.28f ? SLID : EDGE;
    }

    private void scored(int side) {
        Keeper k = keeper[1 - side];
        why = reason(k);
        k.beaten = 0;
        k.shotFor = -1;
        score[side]++;
        scorer = side;
        state = GOAL;
        time = 0;
        Skater by = shooter != null && shooter.side == side && shotAge < 3 ? shooter : last != null && last.side == side ? last : nearest(side, null);
        shooter = by;
        goals.add(new int[]{side, why, by == null ? 0 : by.kind.ordinal(), period, crossed - Math.min(shotAge, 1.5f) < 1.3f ? 1 : 0, shotHow});
        shot = false;
        carrier = null;
        goingTo = null;
        say(SCORED, px, pz, 1, side, by);
    }

    private void inNet() {
        Keeper k = keeper[1 - scorer];
        float g = k.line(rink), s = k.side == 0 ? 1 : -1, back = g + s * (Rink.DEEP - 0.12f);
        if ((pz - back) * s > 0) { pz = back; pvz *= -0.12f; pvx *= 0.4f; pvy *= 0.3f; }
        if ((pz - g) * s < 0.1f) { pz = g + s * 0.1f; pvz = 0; }
        if (Math.abs(px) > Rink.MOUTH - 0.1f) { px = Math.signum(px) * (Rink.MOUTH - 0.1f); pvx *= -0.2f; }
        if (py > Rink.HIGH - 0.1f) { py = Rink.HIGH - 0.1f; pvy = 0; }
        pvx *= 0.985f;
        pvz *= 0.985f;
    }

    // ---- What a person sees ----

    /**
     * How open the left (-1) or right (1) side of the goal is for whoever has the puck, 0..1. It lights only when a shot now
     * and one a blink later would both go in, so that there is time to see it and swipe. While a pass is on its way: what a
     * shot at first touch will do.
     */
    public float open(int side, int part) {
        Skater s = carrier != null ? carrier : goingTo;
        if (state != PLAY || s == null || s.side != side) return 0;
        Keeper k = keeper[1 - side];
        float room;
        if (carrier != null || k.away) {
            room = roomFrom(s, k, part, px, pz, k.x, k.vx);
            if (room > 0 && !k.away) {
                float x = px + s.vx * BLINK, z = pz + s.vz * BLINK;
                float[] on = k.after(rink, px, pz, x, z, BLINK);
                room = Math.min(room, roomFrom(s, k, part, x, z, on[0], on[1]));
            }
        } else {
            float speed = Math.max(4, U.len(pvx, pvz)), left = Math.min(1.2f, U.len(s.bladeX() - px, s.bladeZ() - pz) / speed), x = px + pvx * left, z = pz + pvz * left;
            float[] on = k.after(rink, px, pz, x, z, left);
            room = roomFrom(s, k, part, x, z, on[0], on[1]);
        }
        return U.sat((room - 0.01f) / 0.10f);
    }

    /** How long a gap must last to be worth showing, about the time a hand needs. */
    private static final float BLINK = 0.2f;

    /** How near a body stops a shot, and how much room the gold asks for beside one. */
    private static final float BODY = 0.68f, LANE = 0.9f;

    /** What a shot from x, z has to spare past a keeper at kx sliding at kv; below 0 it is stopped, or there is no shot from there. */
    private float roomFrom(Skater s, Keeper k, int part, float x, float z, float kx, float kv) {
        float line = k.line(rink), d = Math.abs(line - z);
        if (d < 0.7f || d > (k.away ? 17 : 13) || (line - z) * s.ahead() < 0) return -1;
        float tx = part * (Rink.MOUTH - 0.20f), near = Math.signum(x) * Rink.MOUTH;
        // From the side the near post is in the way of the near corner.
        if (Math.abs(x) > Rink.MOUTH && Math.abs(tx - near) * d / U.len(tx - x, d) < 0.125f) return -1;
        // Nor is there a way through somebody's body or stick.
        for (Skater o : all) if (o.side != s.side && o.free() && (o.z - z) * s.ahead() > 0 && U.line(o.x, o.z, x, z, tx, line) < LANE) return -1;
        float room = k.room(rink, x, z, tx, shotSpeed(s, 0.7f, carrier == null), kx, kv);
        return screened(x, z, tx, line, s, k) ? room + 0.16f : room;
    }
}
