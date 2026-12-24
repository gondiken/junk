package far.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * The state of a move and its rules. There is no randomness here: the moment the ball is struck, the outcome is decided by asking
 * who can reach its path first, given how people really speed up, and the players then act that out.
 */
public final class Field {
    public static final int NONE = 0, GOAL = 1, SAVED = 2, CUT = 3, OUT = 4, RECEIVED = 5, LOOSE = 6, OFFSIDE = 7;
    /** Steps between letting go of a line and the boot meeting the ball: the last stride and the swing, or the whole run-up to a dead ball. */
    public static final int WIND = 17, RUNUP = 42;
    private static final float DT = Flight.DT, RUN = 8.2f;
    /** Ground covered and speed caught up after each number of steps; see Man.reaches. */
    private static final float[] GLIDE = new float[Flight.MAX + 1];
    static { for (int i = 0; i < GLIDE.length; i++) GLIDE[i] = Man.glide(i * DT); }

    public Man[] men;
    public int holder, touches;
    public float ballX, ballY = Flight.R, ballZ;
    /** Defender pace and delay; keeper quickness and delay. */
    public float dSpeed = 5.4f, dDelay = 0.34f, kSpeed = 4.4f, kDelay = 0.30f;
    public Boots boots = Boots.PLAIN;

    // The touch being played out.
    public final Flight flight = new Flight();
    public Kick kick;
    public int result, who = -1, when, step, settle, wind;
    public boolean moving;
    /** The ball lies still and the first touch is taken with a run-up. */
    public boolean dead;
    /** Steps since the move began, and everything anybody has done to the ball since then. */
    public int clock;
    public final List<Act> acts = new ArrayList<Act>();
    /** The ball once somebody has touched it and it is nobody's. */
    private final Ball loose = new Ball();
    private boolean free, held;
    private float bvx, bvy, bvz;
    /** Running with the ball: steps until the next touch, whether the person decides that one, and where to. */
    private int nudge, pause;
    private boolean last;
    private float runX, runZ;
    /** Who struck it last, when, and which way they were going. */
    private int striker = -1, struck;
    private float goX, goZ;

    public Field copy() {
        Field f = new Field();
        f.set(this);
        return f;
    }

    /** Copies everything except a touch in progress. */
    public void set(Field o) {
        men = new Man[o.men.length];
        for (int i = 0; i < men.length; i++) men[i] = o.men[i].copy();
        holder = o.holder; touches = o.touches; ballX = o.ballX; ballY = o.ballY; ballZ = o.ballZ;
        dSpeed = o.dSpeed; dDelay = o.dDelay; kSpeed = o.kSpeed; kDelay = o.kDelay; boots = o.boots;
        dead = o.dead; clock = o.clock; bvx = o.bvx; bvy = o.bvy; bvz = o.bvz; nudge = o.nudge; last = o.last; runX = o.runX; runZ = o.runZ; lunger = rise = -1; striker = o.striker; struck = o.struck; goX = o.goX; goZ = o.goZ;
        acts.clear();
        moving = false; result = NONE; who = -1; step = settle = wind = 0; kick = null; free = held = false; diving = false; over = 0;
    }

    public Man keeper() {
        for (Man m : men) if (m.keeper) return m;
        return null;
    }

    /** Sets the first scene: a dead ball waiting for its taker, or somebody already running with it and everybody on the move. */
    public void place() {
        Man h = men[holder];
        float d = dist(h.x, h.z), ux = -h.x / d, uz = -h.z / d;
        ballY = Flight.R;
        h.face = (float) Math.atan2(-h.x, h.z);
        clock = 0;
        if (dead) { ballX = h.x; ballZ = h.z; h.x += -ux * 2.3f + uz * 1.0f; h.z += -uz * 2.3f - ux * 1.0f; h.hx = h.x; h.hz = h.z; return; }
        if (h.carry.length > 0) { ux = h.carry[0] - h.x; uz = h.carry[1] - h.z; d = dist(ux, uz); ux /= d; uz /= d; h.face = (float) Math.atan2(ux, -uz); }
        h.vx = ux * 5; h.vz = uz * 5;
        ballX = h.x + ux * 0.45f; ballZ = h.z + uz * 0.45f;
        for (int i = 0; i < men.length; i++) if (men[i].ours && i != holder && men[i].from <= 1 && men[i].running()) {
            float dx = men[i].route[0] - men[i].x, dz = men[i].route[1] - men[i].z, e = dist(dx, dz);
            men[i].vx = dx / e * 4.5f; men[i].vz = dz / e * 4.5f;
        }
    }

    /** Lets the attack build up by itself to the first moment that is the person's. Call tick() until it says so. */
    public void open() {
        result = RECEIVED;
        moving = true;
        if (dead) { pause = 60; return; }
        settle = 1;
        push(men[holder]);
    }

    // ---- Deciding ----------------------------------------------------------------------------------------------

    /** Starts a touch: the last stride and the swing first, then contact. */
    public void strike(Kick k) {
        kick = k;
        moving = true;
        step = settle = 0;
        free = held = false;
        result = NONE;
        wind = lead();
        Man h = men[holder];
        float dx = k.tx - ballX, dz = (k.shot ? 0 : k.tz) - ballZ, d = dist(dx, dz), power = Math.min(1, d / 34f + (k.shot ? 0.55f : 0));
        dx /= d; dz /= d;
        striker = holder; struck = clock + wind;
        if (high()) {
            // The leap is under way already; now it is known where to.
            goX = dx; goZ = dz;
            for (Act a : acts) if (a.man == holder && a.kind == Act.HEAD && a.at == clock) { a.dx = dx; a.dz = dz; a.power = power; }
            contact();
            return;
        }
        // Which foot: whichever lets the body keep going round the way it runs.
        float sp = (float) Math.hypot(h.vx, h.vz), way = sp > 1 ? (float) Math.atan2(h.vx, -h.vz) : h.face, to = (float) Math.atan2(dx, -dz), swing = turn(way, to, 9) - way;
        int side = swing < -0.4f ? 1 : swing > 0.4f ? -1 : holder % 4 == 2 ? -1 : 1;
        // A ball played behind is hooked round, the body only turns so far.
        to = way + Math.max(-1.9f, Math.min(1.9f, swing));
        goX = (float) Math.sin(to); goZ = -(float) Math.cos(to);
        acts.add(new Act(holder, Act.KICK, clock + wind, restX(), ballY, restZ(), goX, goZ, power, side));
        foot = side;
    }

    private int foot;
    /** Who struck the ball last. */
    public int striker() { return striker; }

    private boolean high() { return ballY > 0.9f; }
    /** Steps from now until a touch asked for now is made. */
    public int lead() { return high() ? 0 : dead ? RUNUP : WIND; }

    /** Where a rolling ball will be when it is struck. */
    private float restX() { return ballX + bvx * wait(lead()); }
    private float restZ() { return ballZ + bvz * wait(lead()); }
    private float wait(int n) { float v = (float) Math.hypot(bvx, bvz), t = n * DT; return v < 0.01f ? 0 : Math.max(0, v * t - 0.5f * SLOW * t * t) / v; }

    /** How everybody will stand when the boot meets the ball. Touches are judged from here. */
    public Field ready() {
        Field f = copy();
        float x = restX(), z = restZ();
        f.striker = holder;
        for (f.wind = lead(); f.wind > 0; f.wind--) { f.clock++; f.others(-1); f.roll(); }
        f.ballX = x; f.ballZ = z;
        return f;
    }

    /** Works out what comes of a touch without moving anybody. Only meaningful on a field made by ready(), or at contact. */
    public int judge(Kick k) {
        kick = k;
        flight.build(ballX, ballY, ballZ, k, boots);
        decide();
        return result;
    }

    /**
     * Picks between a ball along the ground and one through the air the way a good player would: low unless somebody is in the way
     * or it falls short of the person it is meant for.
     */
    public Kick choose(Kick k) {
        k.lift = false;
        int low = judge(k), miss = Math.abs(when - flight.end);
        if (k.shot) {
            if (low != CUT) return k;
            k.lift = true;
            if (judge(k) == CUT) { k.lift = false; judge(k); }
            return k;
        }
        if (low == RECEIVED && miss < 24) return k;
        k.lift = true;
        if (judge(k) != RECEIVED || low == RECEIVED && Math.abs(when - flight.end) >= miss) { k.lift = false; judge(k); }
        return k;
    }

    private void contact() {
        judge(kick);
        touches++;
        dead = false;
        drawn = line();
        if (result == OFFSIDE) { strayX = men[who].x; strayZ = men[who].z; }
        bvx = bvz = 0;
        Man h = men[holder];
        // What they had planned for afterwards starts now.
        h.played(touches);
        if (flight.goal >= 0 || kick.shot) plan();
        // A beaten keeper leaps like any other; the ball is just not there.
        // Those in the way of a shot turn a shoulder to it and make themselves small.
        if (kick.shot) for (Man m : men) if (!m.ours && !m.keeper && !m.wall && dist(m.x - ballX, m.z - ballZ) < 7 && (m.x - ballX) * goX + (m.z - ballZ) * goZ > 0.75f * dist(m.x - ballX, m.z - ballZ)) m.brace = 30;
        if (diving && who != kMan) acts.add(new Act(kMan, phi < 0 ? Act.CATCH : Act.DIVE, clock + Math.round((kDelay + tMeet) * Flight.RATE), tx, ty, tz, 0, 1, 0.6f, kd > 0 ? 1 : -1));
        slides = false;
        lunge(goX, goZ, 3.0f);
        if (who < 0) return;
        // Whoever gets to the ball knows by now how they will meet it.
        Man m = men[who];
        int t = Math.min(when, flight.n - 1);
        float y = flight.y[t], dx = flight.x[t] - m.x, dz = flight.z[t] - m.z, d = dist(dx, dz), v = d / Math.max(0.2f, when * DT);
        int kind;
        if (m.keeper) kind = diving ? phi < 0 ? Act.CATCH : Act.DIVE : Act.CATCH;
        else if (y > HEADER) kind = Act.HEAD;
        else if (y > 1.0f) kind = Act.CHEST;
        else if (m.ours) kind = Act.TRAP;
        else if (y < 0.5f && !m.wall && d > 1.6f && v > 3.2f) { kind = Act.SLIDE; slides = true; }
        else kind = Act.BLOCK;
        float gd = dist(flight.x[t], flight.z[t]);
        int side = m.keeper ? dx > 0 ? 1 : -1 : (dx * m.vz - dz * m.vx) > 0 ? -1 : 1;
        rise = -1;
        if (kind == Act.HEAD && m.ours) contest(m, t);
        acts.add(new Act(who, kind, clock + (diving && m.keeper ? Math.round((kDelay + tMeet) * Flight.RATE) : when), flight.x[t], y, flight.z[t], m.ours ? -flight.x[t] / gd : dx / d, m.ours ? -flight.z[t] / gd : dz / d, m.keeper && !(kick.shot && diving && parry) ? 1 : 0.6f, kind == Act.TRAP ? 0 : side));
    }

    /** Whoever stands over the ball throws a leg or the whole body at the kick, too late as it turns out, and is out of it for a moment. */
    private void lunge(float gx, float gz, float near) {
        lunger = -1;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.ours || m.keeper || m.wall || i == who || m.beaten > 0) continue;
            float dx = m.x - ballX, dz = m.z - ballZ, d = dist(dx, dz);
            if (d < near && dx * gx + dz * gz > -0.3f * d) { near = d; lunger = i; }
        }
        if (lunger < 0) return;
        Man m = men[lunger];
        // To where the ball has just been, a little to the side of the man.
        float x = ballX + gx * 0.55f, z = ballZ + gz * 0.55f, dx = x - m.x, dz = z - m.z, d = dist(dx, dz);
        boolean down = d > 1.5f && odd(lunger, clock) < 0.6f;
        int late = down ? 17 : 13;
        m.beaten = down ? 88 : 26;
        float fast = Math.min(6.2f, d / (late * DT) * 1.1f);
        m.lungeX = dx / d * fast; m.lungeZ = dz / d * fast;
        acts.add(new Act(lunger, down ? Act.SLIDE : Act.BLOCK, clock + late, m.x + dx * 0.9f, Flight.R, m.z + dz * 0.9f, dx / d, dz / d, 0.5f, dx * gz - dz * gx > 0 ? 1 : -1));
    }
    private int lunger = -1;

    /** From this height up a ball is played with the head. */
    private static final float HEADER = 1.42f;
    private boolean slides;
    /** Who goes up for a header as well, without getting there first. */
    private int rise = -1;
    private float riseX, riseZ;

    private void contest(Man m, int t) {
        float near = 1e9f, x = flight.x[t], z = flight.z[t];
        for (int i = 0; i < men.length; i++) {
            Man o = men[i];
            if (o.ours || o.keeper || o.wall) continue;
            float d = dist(o.x - x, o.z - z);
            if (d < near && d < dSpeed * 0.75f * Math.max(0, t * DT - dDelay) + 0.6f) { near = d; rise = i; }
        }
        if (rise < 0) return;
        // Shoulder to shoulder, on the side they come from.
        Man o = men[rise];
        float gd = dist(x, z), side = Math.signum((o.x - x) * -z / gd + (o.z - z) * x / gd);
        if (side == 0) side = 1;
        riseX = x - z / gd * side * 0.62f; riseZ = z + x / gd * side * 0.62f;
        o.beaten = 0; o.lungeX = o.lungeZ = 0;
        acts.add(new Act(rise, Act.HEAD, clock + t + 3, riseX - x / gd * 0.1f, Math.min(flight.y[t], 2.15f), riseZ - z / gd * 0.1f, x / gd, z / gd, 0.3f, 0));
    }

    /**
     * The offside line: level with the last rival but one, the keeper counting as any other, or with the ball when that is nearer to
     * the goal; nobody is offside in their own half.
     */
    public float line() {
        float a = 1e9f, b = 1e9f;
        for (Man m : men) if (!m.ours) { if (m.z < a) { b = a; a = m.z; } else if (m.z < b) b = m.z; }
        return Math.min(Math.min(b, ballZ), 47);
    }

    /** Whether somebody would be offside if the ball were played to them now. Level is not. */
    public boolean offside(int i) { return men[i].ours && i != holder && men[i].z < line() - 0.30f; }

    /** Where the line was when the ball was last played, and where whoever was beyond it stood. */
    public float drawn, strayX, strayZ;

    /** The team-mate who could reach a pass, leaving rivals out of it; -1 for nobody. */
    public int finds(Flight f) { mate(f, 6, Math.min(f.out >= 0 ? f.out : f.n - 1, f.n - 1) + 1); return who2; }
    public int when(Flight f, int man) { return man < 0 ? 0 : when2; }
    private int who2, when2;

    private boolean gets(Man m, Flight f, int t, float delay, float top, float room) {
        int s = Math.max(0, t - (int) (delay * Flight.RATE));
        float g = GLIDE[s], dx = f.x[t] - m.x - m.vx * g, dz = f.z[t] - m.z - m.vz * g, r = room + top * (s * DT - g);
        return dx * dx + dz * dz <= r * r;
    }

    /** Team-mates go for the ball closest to where the line was drawn to, between two steps of its flight. */
    private void mate(Flight f, int start, int stop) {
        who2 = -1;
        float score = 1e9f, level = line() - 0.30f;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (!m.ours || i == holder) continue;
            boolean off = m.z < level;
            // One who is offside leaves it to the others if they can; and stays away from a ball coming back off the post.
            if (off && start > 6) continue;
            for (int t = start; t < stop; t++) {
                if (f.y[t] > 2.25f || !gets(m, f, t, 0.08f, RUN, 0.65f)) continue;
                float s = Math.abs(t - f.end) + (f.y[t] > 1.2f ? 5 : 0) + 1.5f * (float) Math.hypot(f.x[t] - m.x, f.z[t] - m.z) + (off ? 1000 : 0);
                if (s < score) { score = s; who2 = i; when2 = t; }
            }
        }
    }

    private void decide() {
        Flight f = flight;
        int limit = f.goal >= 0 ? f.goal : f.out >= 0 ? f.out : f.n - 1;
        int best = limit + 1, by = -1;
        boolean toGoal = f.goal >= 0 || kick.shot;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.ours) continue;
            int t = m.keeper ? toGoal ? save(m, limit) : claim(m, limit) : reach(m, limit, toGoal && f.frame < 0);
            if (t >= 0 && t < best) { best = t; by = i; }
        }
        // Team-mates only get it if they are there before any opponent.
        mate(f, toGoal ? f.frame >= 0 ? f.frame + 8 : limit + 1 : 6, Math.min(best, limit + 1));
        if (who2 >= 0) { result = offside(who2) ? OFFSIDE : RECEIVED; who = who2; when = when2; return; }
        if (by >= 0) { result = men[by].keeper ? SAVED : CUT; who = by; when = best; return; }
        who = -1;
        if (f.goal >= 0) { result = GOAL; when = f.goal; }
        else if (f.out >= 0) { result = OUT; when = f.out; }
        else { result = LOOSE; when = Math.min(f.n - 1, f.end + 60); }
    }

    private int reach(Man m, int limit, boolean shot) {
        Flight f = flight;
        for (int t = 2; t <= limit; t++) {
            if (f.y[t] > (m.wall ? 1.95f : 2.05f)) continue;
            if (m.wall) { if (Math.hypot(f.x[t] - m.x, f.z[t] - m.z) < 0.38f) return t; }
            // A leg or a slide reaches further along the ground than a body does higher up.
            else if (gets(m, f, t, shot ? dDelay * 0.8f : dDelay, dSpeed * 1.12f, f.y[t] < 0.6f ? 0.85f : 0.5f)) {
                // Nobody has time to move for a ball struck at them, but only a body in the way stops it.
                if (t * DT < dDelay && Math.hypot(f.x[t] - m.x, f.z[t] - m.z) > 0.42f) continue;
                return t;
            }
        }
        return -1;
    }

    /** A keeper coming for a pass. */
    private int claim(Man m, int limit) {
        Flight f = flight;
        for (int t = 2; t <= limit; t++) {
            if (f.y[t] > 2.6f || f.z[t] > 11 || f.z[t] < 0.1f || Math.abs(f.x[t]) > 10) continue;
            if (gets(m, f, t, kDelay + 0.05f, 3.4f + 0.45f * kSpeed, 0.85f)) return t;
        }
        return -1;
    }

    // ---- The keeper --------------------------------------------------------------------------------------------

    /** How far to the side a keeper's hands can be after seeing the ball for t seconds. */
    private float span(float t) {
        if (t <= 0) return 0.5f;
        return 0.5f + 0.80f * Math.min(1, t / 0.26f) + (1.5f + 0.40f * kSpeed) * Math.max(0, t - 0.13f);
    }

    /** The highest and, for a ball near the ground, the slowest places to get to. */
    private static float ceiling(float side) { return side < 0.7f ? 2.72f : 2.72f - 0.21f * (side - 0.7f); }

    private int save(Man m, int limit) {
        Flight f = flight;
        // The keeper moves for where the ball seems to be going once it has been seen, so late bend buys a little room.
        int r = Math.max(1, Math.min(limit, (int) ((kDelay + 0.1f) * Flight.RATE)));
        float vz = f.z[r] - f.z[r - 1], guess = Math.abs(vz) < 0.02f ? f.x[limit] : f.x[r] + (f.x[r] - f.x[r - 1]) / vz * (f.z[limit] - f.z[r]);
        float fooled = Math.min(0.55f, Math.max(0, Math.abs(guess - f.x[limit]) - 0.15f) * 0.5f);
        for (int t = 1; t <= limit; t++) {
            float s = t * DT, y = f.y[t], dz = f.z[t] - m.z, dx = Math.abs(f.x[t] - m.x);
            if (Math.abs(dz) > 1.3f) continue;
            float side = Math.max(0.42f, span(s - kDelay - (y < 0.5f ? 0.05f : 0)) - fooled), d = (float) Math.sqrt(dx * dx + 0.6f * dz * dz);
            if (d <= side && y <= ceiling(d) && (s > kDelay || y < 1.9f)) return t;
        }
        return -1;
    }

    /** A keeper's leap: two quick steps, a push, a flight that gravity decides, a landing and a slide. Times count from when the ball was seen. */
    private boolean diving, parry;
    private int kMan;
    private float kx, kz, kd, kv, kzTo, tPush, tMeet, upV, phi, land, tx, ty, tz;
    private static final float ARMS = 1.20f, STAND = 0.97f, LEAP = 0.82f;

    private void plan() {
        Flight f = flight;
        diving = false;
        for (int i = 0; i < men.length; i++) if (men[i].keeper) {
            Man m = men[i];
            kMan = i;
            boolean saves = result == SAVED && who == i;
            int t = when;
            if (!saves) {
                // Goes for it all the same: to wherever the hands can get by the time the ball is level.
                int lim = f.goal >= 0 ? f.goal : f.out >= 0 ? f.out : f.n - 1;
                t = Math.min(lim, f.end);
                while (t > 1 && f.z[t] < m.z) t--;
                if (result == CUT && when < lim * 0.6f || result == RECEIVED || Math.abs(f.x[t]) > Flight.GW + 2.2f || f.y[t] > Flight.GH + 1.6f) return;
            }
            float avail = t * DT - kDelay, side = Math.signum(f.x[t] - m.x), d = Math.abs(f.x[t] - m.x), y = f.y[t];
            if (!saves) { d = Math.min(d, Math.max(1.35f, span(avail) - 0.22f)); if (d < 1.1f && y < 2.0f) d = 1.1f; y = Math.min(y, ceiling(d) - 0.10f); }
            // Beaten or not, a keeper goes at full stretch, if a moment too late.
            avail = Math.max(avail, saves ? 0.12f : 0.34f);
            diving = true;
            kx = m.x; kz = m.z; tMeet = avail; land = -1;
            tx = m.x + side * d; ty = y; tz = Math.max(m.z - 0.8f, Math.min(m.z + 0.9f, f.z[t]));
            parry = d > 1.75f || d > 0.9f && f.speed(t) > 23 || y > 2.4f;
            kd = side;
            if (d < 0.8f) { phi = -1; return; }
            // Off the ground well before the ball is there, and with a real spring for anything above the knees, so that the body is
            // at full stretch and still in the air as it passes.
            float air = Math.min(avail * 0.55f, 0.15f + 0.07f * Math.min(1, Math.max(0, d - 0.9f)) + 0.06f * Math.min(2, y)), drop = 0.5f * Ball.GRAV * air * air;
            upV = 0.55f + 1.95f * Math.min(1, Math.max(0, y - 0.15f) / 1.5f);
            float hy = LEAP + upV * air - drop;
            if (y - hy > ARMS * 0.95f) hy = y - ARMS * 0.95f;
            if (y - hy < -0.30f) hy = Math.max(0.42f, y + 0.30f);
            upV = Math.max(-0.4f, (hy - LEAP + drop) / air);
            hy = LEAP + upV * air - drop;
            float v = Math.max(-0.6f, Math.min(ARMS * 0.97f, y - hy)), flat = (float) Math.sqrt(ARMS * ARMS - v * v), hx = d - flat;
            phi = Math.max(0.10f, (float) Math.atan2(v, flat));
            tPush = avail - air;
            kv = Math.max(0.6f, hx) / (tPush * 0.5f + air);
            kzTo = (tz + 0.15f - m.z) / (tPush * 0.5f + air);
            return;
        }
    }

    private void leap(Man m, float t) {
        if (t < 0) { m.hip += (-0.13f - m.hip) * 0.2f; m.vx *= 0.8f; m.vz *= 0.8f; m.hand = 0; return; }
        float ox = m.x, oz = m.z, up = 0;
        if (phi < 0) {
            // Close enough to take standing up: get behind it, crouch or jump as it needs.
            float left = tMeet - t, rise = ty > 1.95f ? ty - 1.95f : ty < 0.8f ? -0.42f * (1 - ty / 0.8f) : -0.05f, up1 = ty > 1.95f ? (float) Math.sqrt(2 * rise / Ball.GRAV) : 0.24f;
            if (left > 0) { m.x += (tx - kd * 0.05f - m.x) * Math.min(1, DT / left * 1.6f); m.z += (Math.min(tz, kz + 0.2f) - m.z) * Math.min(1, DT / left) * 0.5f; }
            // A jump goes up and comes down as gravity has it, with a bend of the knees before and after.
            if (ty > 1.95f) { float q = left / up1; m.hip = q > 1 ? -0.16f * (float) Math.sin(Math.PI * Math.min(1, Math.max(0, (1.9f - q) / 0.9f))) : q > -1 ? rise * (1 - q * q) : -0.14f * (float) Math.sin(Math.PI * Math.min(1, (-1 - q) / 1.4f)); }
            else m.hip += (rise * (left > 0 ? Math.max(0, 1 - left / 0.24f) : 1) - m.hip) * 0.45f;
            m.hand += (1 - m.hand) * 0.25f;
        } else {
            float lean = 1.5708f - phi, v = kv, y;
            if (t < tPush) {
                float u = t / tPush, last = Math.min(0.26f, tPush), q = Math.max(0, (t - tPush + last) / last);
                v = kv * u;
                // Quick steps if there is time for them, then down on to the near leg and a drive up off it.
                y = STAND - 0.13f + (LEAP - STAND + 0.13f) * q - 0.17f * (float) Math.sin(Math.PI * Math.min(1, q * 1.12f));
                m.roll = 0.34f * lean * q * q;
                m.hand = Math.max(0, q - 0.55f);
            } else {
                float a = t - tPush, whole = tMeet - tPush, q = a / whole;
                y = LEAP + upV * a - 0.5f * Ball.GRAV * a * a;
                m.roll = q < 1 ? lean * (0.34f + 0.66f * q) : Math.min(1.52f, lean + (a - whole) * 1.4f);
                m.hand = Math.min(1, 0.45f + q);
                // From here on the body falls and lands by itself.
                m.loose = a > whole + 0.03f ? 1 : 0;
                if (land < 0 && y < 0.21f && (upV - Ball.GRAV * a < 0)) land = t;
                if (land >= 0) {
                    float s = t - land;
                    // A thump, a little give, and a slide to a stop.
                    y = 0.19f + 0.05f * (float) (Math.sin(Math.min(1, s / 0.22f) * Math.PI));
                    v = Math.max(0, kv - 7.5f * s);
                    m.roll = Math.min(1.52f, m.roll);
                    // Beaten, there is no hurry to get up.
                    float down = result == GOAL ? 1.5f : parry ? 0.30f : 0.8f;
                    if (s > down) { float g = Math.min(1, (s - down) / 1.15f); m.loose = Math.max(0, 1 - g * 3.5f); m.roll *= 1 - g; y += (STAND - 0.06f - y) * g; up = g; if (!(result == SAVED && !parry)) m.hand = Math.max(0, 1 - g * 6); }
                }
            }
            m.x += kd * v * DT; m.z += kzTo * v / kv * DT;
            m.hip = y - STAND;
        }
        m.vx = (m.x - ox) * Flight.RATE; m.vz = (m.z - oz) * Flight.RATE;
        if (t <= tMeet) { m.handX = tx; m.handY = ty; m.handZ = tz; }
        else if (phi >= 0) {
            float e = 1.5708f - m.roll;
            // From where they met the ball over to where the falling body takes them.
            float g = Math.min(1, 0.12f + (t - tMeet) * 4), hx = m.x + kd * ARMS * (float) Math.cos(e), hy = Math.max(0.14f, m.hip + STAND + ARMS * (float) Math.sin(e) * 0.9f), hz = m.z + 0.15f;
            m.handX += m.vx * DT + (hx - m.handX - m.vx * DT) * g; m.handY += (hy - m.handY) * g; m.handZ += m.vz * DT + (hz - m.handZ - m.vz * DT) * g;
            if (up > 0) {
                // Up again with the ball held to the chest.
                m.handX += (m.x + (float) Math.sin(m.face) * 0.30f - m.handX) * up; m.handY += (m.hip + STAND + 0.12f - m.handY) * up; m.handZ += (m.z - (float) Math.cos(m.face) * 0.30f - m.handZ) * up;
            }
        } else if (result == SAVED && !parry) {
            // Gathered in to the chest.
            m.handX += (m.x + (float) Math.sin(m.face) * 0.30f - m.handX) * 0.10f; m.handY += (1.12f - m.handY) * 0.10f; m.handZ += (m.z - (float) Math.cos(m.face) * 0.30f - m.handZ) * 0.10f;
            m.hip *= 0.93f;
        } else m.hand *= 0.92f;
    }

    /** How far a defender's body covers; drawn as the ground at their feet. */
    public float cover() { return 0.5f + dSpeed * 0.35f; }

    // ---- Playing out -------------------------------------------------------------------------------------------

    /** One sixtieth of a second. Returns true when the touch is over and somebody has to decide. */
    public boolean tick() {
        if (!moving) return true;
        clock++;
        if (pause > 0) {
            // Everybody takes up their place while the ball waits.
            others(holder);
            men[holder].legs(0, 0);
            pose(men[holder]);
            moving = --pause > 0;
            return !moving;
        }
        if (wind > 0) {
            others(-1);
            windUp(men[holder]);
            if (--wind == 0) contact();
            return false;
        }
        if (settle > 0) return control();
        step++;
        int i = Math.min(step, flight.n - 1);
        ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i];
        if (step == flight.frame) acts.add(new Act(-1, Act.POST, clock, ballX, ballY, ballZ, 0, 0, 1, 0));
        others(who);
        if (who >= 0 && !(diving && who == kMan)) meet(men[who], i);
        if (step < when) return false;
        bvx = (flight.x[i] - flight.x[i - 1]) * Flight.RATE; bvy = (flight.y[i] - flight.y[i - 1]) * Flight.RATE; bvz = (flight.z[i] - flight.z[i - 1]) * Flight.RATE;
        if (result == RECEIVED) {
            holder = who;
            Man h = men[holder];
            if (h.from != 99) h.at = h.route.length;
            if (ballY > HEADER) {
                // Up in the air: the next touch is made there and then.
                moving = false;
                bvx = bvy = bvz = 0;
                return true;
            }
            settle = 1;
            bvy = Math.max(-1, bvy * -0.1f);
            push(h);
            return false;
        }
        moving = false;
        touched();
        return true;
    }

    /** The holder's last stride to the ball. */
    private void windUp(Man h) {
        roll();
        float side = foot * 0.13f, x = ballX + bvx * wait2(wind - 1), z = ballZ + bvz * wait2(wind - 1);
        h.arrive(x - goX * 0.30f + goZ * side, z - goZ * 0.30f - goX * side, wind * DT, goX * 3.0f, goZ * 3.0f);
        h.face = turn(h.face, (float) Math.atan2(goX, -goZ), 13 * DT);
    }
    private float wait2(int n) { return wait(Math.max(0, n)); }

    /** Grass under a ball that is being run with. */
    private static final float SLOW = 1.3f;

    private void roll() {
        float v = (float) Math.hypot(bvx, bvz), k = v > SLOW * DT ? (v - SLOW * DT * 0.5f) / v : 0;
        ballX += bvx * k * DT; ballZ += bvz * k * DT;
        k = v > SLOW * DT ? (v - SLOW * DT) / v : 0;
        bvx *= k; bvz *= k;
        if (ballY > Flight.R || bvy > 0) {
            bvy -= Ball.GRAV * DT; ballY += bvy * DT;
            if (ballY < Flight.R) { ballY = Flight.R; bvy = bvy < -1.5f ? -0.3f * bvy : 0; }
        }
    }

    /** A touch ahead while running: works out where the runner will be next time and sends the ball there. */
    private void push(Man h) {
        boolean first = settle == 1;
        settle = 2;
        float gd = dist(h.x, h.z), gx = -h.x / gd, gz = -h.z / gd, sp = (float) Math.hypot(h.vx, h.vz);
        while (h.along * 2 < h.carry.length && Math.hypot(h.carry[h.along * 2] - h.x, h.carry[h.along * 2 + 1] - h.z) < 1.6f) h.along++;
        boolean carrying = h.along * 2 < h.carry.length;
        if (carrying) { runX = h.carry[h.along * 2]; runZ = h.carry[h.along * 2 + 1]; }
        else {
            // On the way things were going, bending towards goal, and round whoever stands there.
            float k = Math.min(1, sp / 5) * 0.8f, ux = gx * 0.8f + (sp > 0.1f ? h.vx / sp * k : 0), uz = gz * 0.8f + (sp > 0.1f ? h.vz / sp * k : 0), u = dist(ux, uz);
            ux /= u; uz /= u;
            float off = 0;
            for (Man m : men) if (!m.ours) {
                float dx = m.x - h.x, dz = m.z - h.z, on = dx * ux + dz * uz, by = dx * -uz + dz * ux;
                if (on > 0 && on < 3.8f && Math.abs(by) < 1.5f) off = (by > 0 ? -1 : 1) * 0.95f;
            }
            float c = (float) Math.cos(off), s = (float) Math.sin(off), vx = ux * c - uz * s, vz = uz * c + ux * s;
            if (h.z < 5 && vz < -0.2f) vz = -0.1f;
            runX = Math.max(-31, Math.min(31, h.x + vx * 9)); runZ = Math.max(2.0f, h.z + vz * 9);
        }
        float left = dist(runX - h.x, runZ - h.z);
        boolean more = carrying && (h.along * 2 + 2 < h.carry.length || left > 5.2f);
        last = !more;
        int n = more ? 30 : first ? WIND + 22 : WIND + 17;
        // The same legs over the same ground, to see where they get to.
        Man g = h.copy();
        for (int i = 0; i < n; i++) dribble(g);
        float vx = g.x - h.x, vz = g.z - h.z, v = dist(g.vx, g.vz), px = g.x + g.vx / v * 0.42f - ballX, pz = g.z + g.vz / v * 0.42f - ballZ, d = dist(px, pz), t = n * DT, q = d / t + 0.5f * SLOW * t;
        // A ball too gently pushed would stop on the way.
        if (q < SLOW * t) q = (float) Math.sqrt(2 * SLOW * d);
        bvx = px / d * q; bvz = pz / d * q;
        if (!first) acts.add(new Act(holder, Act.NUDGE, clock, ballX, ballY, ballZ, px / d, pz / d, 0.3f, 0));
        nudge = n;
        // Going past somebody: they stick a leg out and are left behind.
        if (carrying && !first) lunge(px / d, pz / d, 2.4f);
    }

    private void dribble(Man h) {
        float dx = runX - h.x, dz = runZ - h.z, d = dist(dx, dz), v = last ? 5.2f : 6.3f;
        for (Man m : men) if (last && !m.ours && Math.hypot(m.x - h.x - dx / d, m.z - h.z - dz / d) < 1.5f) v = 3.6f;
        v = Math.min(v, 1.4f + d * 2);
        h.legs(dx / d * v, dz / d * v);
    }

    /** Running with the ball until the person has to say what happens next. */
    private boolean control() {
        Man h = men[holder];
        others(-1);
        dribble(h);
        pose(h);
        roll();
        if (--nudge == WIND && last && ballY < 0.16f || nudge <= 1 && last) {
            settle = 0;
            ballY = Flight.R;
            moving = false;
            return !pass();
        }
        if (nudge == 0) push(h);
        return false;
    }

    /** Passing on without being asked, when that is how the attack goes and it can be done. */
    private boolean pass() {
        int g = men[holder].give;
        if (g < 0 || g == holder) return false;
        Field f = ready();
        Man m = f.men[g].copy();
        boolean begun = f.touches + 1 >= m.from && m.running();
        Kick best = null;
        float least = 0.30f;
        for (int i = 1; i <= 110; i++) {
            if (begun && m.running()) m.run(); else m.legs(0, 0);
            if (i < 24 || i % 6 != 0) continue;
            Kick k = new Kick(m.x, 0, m.z, 0, false, false).snap();
            f.choose(k);
            if (f.result != RECEIVED || f.who != g || f.flight.y[f.when] > 1.2f) continue;
            float miss = Math.abs(f.when - i) * DT + 0.0015f * i;
            if (miss < least) { least = miss; best = k; }
        }
        if (best == null) return false;
        strike(best);
        return true;
    }

    private static float dist(float a, float b) { return Math.max(0.1f, (float) Math.hypot(a, b)); }

    /** What a rival's touch does to the ball. */
    private void touched() {
        if (who < 0) return;
        Man m = men[who];
        flight.at(when, loose);
        loose.vx = bvx; loose.vy = bvy; loose.vz = bvz;
        float v = (float) Math.sqrt(bvx * bvx + bvz * bvz);
        free = true;
        held = false;
        if (m.keeper) {
            if (kick.shot && diving && parry) {
                // Pushed away: outwards and up, never back where it was going.
                loose.vx = kd * (3.0f + 0.16f * v); loose.vy = ty > 1.7f ? 2.6f : 1.7f; loose.vz = 1.2f + 0.13f * v;
            } else { held = true; free = false; }
        } else {
            float side = Math.signum((ballX - m.x) * bvz - (ballZ - m.z) * bvx);
            if (kick.shot) { loose.vx = -bvx * 0.22f - side * bvz / v * 3; loose.vz = -bvz * 0.22f + side * bvx / v * 3; loose.vy = 2.2f; }
            else { loose.vx = bvx * 0.18f; loose.vz = bvz * 0.18f; loose.vy = Math.max(0, bvy * -0.2f); }
        }
    }

    /** Keeps everybody going after a goal or a lost ball, for show only. */
    public void after() {
        step++;
        clock++;
        over++;
        int i = Math.min(step, flight.n - 1);
        if (step == flight.frame && !free && !held) acts.add(new Act(-1, Act.POST, clock, flight.x[i], flight.y[i], flight.z[i], 0, 0, 1, 0));
        if (free) { loose.step(); loose.step(); ballX = loose.x; ballY = loose.y; ballZ = loose.z; }
        else if (!held) { ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i]; }
        for (int k = 0; k < men.length; k++) {
            Man m = men[k];
            if (m.keeper && diving) { leap(m, step * DT - kDelay); if (result == GOAL && over > 200) m.mood = Man.HIPS; }
            else if (result == GOAL) joy(m, k);
            else {
                if (k == who && slides) m.legs(0, 0);
                else if (k == who && free && !kick.shot) m.go(ballX - (float) Math.sin(m.face) * 0.35f, ballZ + (float) Math.cos(m.face) * 0.35f, 3);
                else if (k == striker && over < 24) through(m);
                else wind(m, k);
                float own = odd(k, 21);
                if (m.ours && over > 14 + 50 * own) m.mood = k == striker ? Man.HANDS_ON_HEAD : own < 0.4f ? Man.HIPS : own < 0.6f ? Man.KNEES : Man.NONE;
                else if (!m.ours && !m.keeper && over > 30 + 60 * own && k != who) m.mood = own < 0.3f ? Man.CLAP : own > 0.8f ? Man.FISTS : Man.NONE;
            }
            if (!(m.keeper && diving)) pose(m);
        }
        apart(who);
        if (held) {
            Man m = men[who];
            if (!diving) {
                m.hand += (1 - m.hand) * 0.2f;
                m.handX += (m.x + (float) Math.sin(m.face) * 0.30f - m.handX) * 0.12f; m.handY += (1.12f - m.handY) * 0.12f; m.handZ += (m.z - (float) Math.cos(m.face) * 0.30f - m.handZ) * 0.12f;
            }
            ballX += (m.handX - ballX) * 0.5f; ballY += (Math.max(Flight.R, m.handY) - ballY) * 0.5f; ballZ += (m.handZ - ballZ) * 0.5f;
        }
    }

    /** Who has the ball in their arms, or -1. */
    int held() { return held ? who : -1; }

    private int over;
    private int[] seats = new int[0];
    /** Where the scorer goes, and how they feel about it. */
    public float feastX, feastZ;
    private static final int[] JOY = {Man.WINGS, Man.FISTS, Man.SKY, Man.ARMS_UP};

    private int mates() { int n = -1; for (Man m : men) if (m.ours) n++; return n; }

    private void joy(Man m, int k) {
        Man s = men[striker];
        if (over == 1 && k == 0) {
            // Round in a curve and back up the pitch, towards everybody else.
            float side = Math.abs(goX) > 0.15f ? Math.signum(goX) : s.x > 0 ? 1 : -1;
            feastX = Math.max(-24, Math.min(24, s.x + side * 4.5f)); feastZ = Math.max(11, Math.min(27, s.z + 3.5f));
            // Whoever will be there first has the place at the shoulder.
            seats = new int[men.length];
            for (int i = 0; i < men.length; i++) for (int j = 0; j < men.length; j++) {
                float a = dist(men[i].x - feastX, men[i].z - feastZ) + 9 * odd(i, 31), b = dist(men[j].x - feastX, men[j].z - feastZ) + 9 * odd(j, 31);
                if (men[j].ours && j != striker && j != i && (b < a || b == a && j < i)) seats[i]++;
            }
        }
        int style = Math.abs((int) (flight.x[0] * 10) + touches) % 4;
        if (k == striker) {
            float d = dist(feastX - m.x, feastZ - m.z);
            if (over < 26) { through(m); return; }
            m.go(feastX, feastZ, 6.4f);
            if (d > 1.5f) { m.mood = JOY[style]; return; }
            boolean mobbed = false;
            for (Man o : men) mobbed |= o.ours && o != m && dist(o.x - m.x, o.z - m.z) < 1.6f;
            m.mood = mobbed && over < 330 ? Man.LEAP : style % 2 == 0 ? Man.ARMS_UP : Man.FISTS;
            bounce(m, k, m.mood == Man.LEAP);
        } else if (m.ours) {
            // Everybody to the scorer: half round behind them, an arm's length apart, leaping; then still, as for a photograph.
            if (over < 14 + 40 * odd(k, 31)) { m.legs(m.vx * 0.6f, m.vz * 0.6f); if (over > 10) m.mood = Man.ARMS_UP; return; }
            int seat = seats[k];
            float ox = new float[]{1.12f, -1.12f, 0.55f, -0.55f, 1.65f, -1.65f, 0, 1.15f}[seat % 8], oz = new float[]{0.20f, 0.28f, 1.00f, 1.05f, 0.85f, 0.95f, 1.80f, 1.75f}[seat % 8], d;
            // Not through them: round the side first.
            if (Math.hypot(m.x - s.x, m.z - s.z) > 2.6f) ox *= 1.6f;
            d = dist(s.x + ox - m.x, s.z - oz - m.z);
            m.go(s.x + ox, s.z - oz, 5.6f + 1.8f * odd(k, 32));
            m.mood = d > 0.9f ? Man.ARMS_UP : over < 330 ? Man.LEAP : new int[]{Man.FISTS, Man.CLAP, Man.ARMS_UP, Man.FISTS, Man.CLAP, Man.ARMS_UP, Man.ARMS_UP, Man.CLAP}[seat % 8];
            bounce(m, k, m.mood == Man.LEAP && d < 0.5f && Math.hypot(m.vx, m.vz) < 1);
        } else {
            glum(m, k);
        }
    }

    /** Up and down, each a little out of time: down into the knees first, and whoever is in the air comes down before anything else. */
    private void bounce(Man m, int k, boolean on) {
        if (m.beat < 0) { if (!on) return; m.beat = 0.62f; }
        float was = m.beat;
        m.beat += DT * (2.0f + 0.35f * odd(k, 33));
        if (m.beat >= 1) { m.beat -= 1; if (!on) m.beat = -1; }
        else if (!on && was < 0.62f && m.beat >= 0.62f) m.beat = -1;
        if (m.beat < 0) return;
        m.mood = Man.LEAP;
        float q = m.beat / 0.62f;
        m.hip = q < 1 ? 0.19f * 4 * q * (1 - q) : -0.07f * (float) Math.sin(Math.PI * (m.beat - 0.62f) / 0.38f);
    }

    /** The move is over: a few more steps of whatever they were doing, then a stroll of their own. */
    private void wind(Man m, int k) {
        if (over < 20 + 40 * odd(k, 22)) { m.legs(m.vx * 0.7f, m.vz * 0.7f); return; }
        if (--m.think <= 0) { m.think = 70 + (int) (90 * odd(k, clock)); float a = 6.28f * odd(k, clock + 1); m.tx = m.x + (float) Math.sin(a) * 3; m.tz = Math.max(2, m.z + (float) Math.cos(a) * 3 + (m.ours ? 2 : 0)); m.pace = odd(k, clock + 2) < 0.35f ? 0 : 1.1f + 0.7f * odd(k, clock + 3); }
        m.head();
    }

    /** Everyone takes a goal against them in their own way and in their own time. */
    private void glum(Man m, int k) {
        float own = odd(k, 23), when = 12 + 60 * odd(k, 24);
        if (over < when) { m.legs(m.vx * 0.75f, m.vz * 0.75f); return; }
        int kind = m.keeper ? 5 : (int) (own * 5);
        float stay = 60 + 150 * odd(k, 25), since = over - when, away = m.x - feastX, side = away < 0 ? -1 : 1;
        if (m.beaten > 0 && since < m.beaten) { m.legs(0, 0); return; }
        // Out of the way of the celebration and of the view of it.
        if (Math.abs(away) < 5.5f && m.z > feastZ - 3 && !m.keeper) { m.legs(side * (1.8f + own), 0.4f * (odd(k, 26) - 0.5f)); m.mood = kind == 1 ? Man.HANDS_ON_HEAD : Man.NONE; return; }
        if (since < stay) {
            // Some fold up on the spot, some wander off with their hands on their heads, some just stand and look.
            if (kind == 1 || kind == 3) { float a = 6.28f * odd(k, 27); m.legs((float) Math.sin(a) * (0.7f + 0.5f * own), (float) Math.cos(a) * 0.8f); } else m.legs(0, 0);
            m.mood = new int[]{Man.KNEES, Man.HANDS_ON_HEAD, Man.HIPS, Man.NONE, Man.HANDS_ON_HEAD, Man.HIPS}[kind];
            return;
        }
        m.mood = own < 0.25f ? Man.HIPS : Man.NONE;
        if (m.keeper) { m.legs(0, 0); return; }
        float wide = side * Math.max(6 + 5 * own, Math.abs(away)), tx = feastX + wide, tz = 30 + 14 * odd(k, 28), d = dist(tx - m.x, tz - m.z), v = Math.min(d, 1.0f + 0.9f * odd(k, 29));
        m.legs((tx - m.x) / d * v, (tz - m.z) / d * v);
    }

    /** Carried on by the swing, the way the ball went. */
    private void through(Man m) {
        m.vx += (goX * 2.8f - m.vx) * 0.12f; m.vz += (goZ * 2.8f - m.vz) * 0.12f;
        m.x += m.vx * DT; m.z += m.vz * DT;
    }

    /** Everyone without a part in this touch keeps their run, mark or place. */
    private void others(int busy) {
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.keeper && diving && step > 0) { leap(m, step * DT - kDelay); continue; }
            if (i == busy || (settle > 0 || wind > 0) && i == holder) continue;
            m.mood = m.keeper ? Man.KEEPER : m.wall ? Man.WALL : m.ours ? Man.NONE : m.brace > 0 && step * DT > 0.12f ? Man.BRACE : Man.ALERT;
            if (m.brace > 0) m.brace--;
            if (i == rise && step > 0 && step < when) { m.arrive(riseX, riseZ, (when - step) * DT, 0, 0); pose(m); continue; }
            if (m.ours) {
                // Whoever has just played it follows through before doing anything else.
                if (i == striker && clock - struck < 20) through(m); else mate(m, i);
            } else if (m.keeper) mind(m);
            else if (!m.wall) rival(m, i);
            pose(m);
        }
        apart(busy);
    }

    // ---- What everybody has in mind ------------------------------------------------------------------------------

    /** A number from 0 to 1 that is always the same for the same two numbers: people differ, and the game still repeats exactly. */
    private static float odd(int a, int b) { int h = a * 374761393 + b * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535f; }

    /** What the defence is about: the ball at somebody's feet, or once it is seen where a pass is going, whoever it is for. */
    private Man danger() { return who >= 0 && step > 0 && wind == 0 && settle == 0 && men[who].ours ? men[who] : men[holder]; }

    /** The keeper keeps between the ball and the goal, on the toes, a little late to every change. */
    private void mind(Man m) {
        if (wind > 0 && wind <= 26 && kick != null && (kick.shot || !dead)) {
            // Somebody is about to strike it: stop, a little hop, and down on both feet as the boot meets the ball.
            m.legs(0, 0);
            if (kick.shot) m.hip = wind <= 13 ? 0.075f * (float) Math.sin(Math.PI * (13 - wind) / 13f) : -0.05f * (float) Math.sin(Math.PI * (26 - wind) / 13f);
            return;
        }
        m.hip *= 0.8f;
        float d = dist(ballX, ballZ), off = Math.max(0.6f, Math.min(4.0f, 0.5f + (d - 6) * 0.15f));
        boolean alone = settle > 0 && !dead && d < 21 && men[holder].ours;
        for (Man o : men) if (alone && !o.ours && !o.keeper && o.beaten == 0 && dist(o.x, o.z) < d && Math.abs(o.x * ballZ - o.z * ballX) / d < 2.6f) alone = false;
        // Nobody else left: out to make the goal small.
        if (alone) off = Math.max(off, Math.min(6.0f, (d - 6.5f) * 0.55f));
        m.tx = ballX / d * off; if (off < 4) m.tx = Math.max(-3.1f, Math.min(3.1f, m.tx * 1.15f));
        m.tz = Math.max(0.5f, ballZ / d * off);
        m.pace = alone ? 5.6f : 4.6f;
        m.head();
    }

    private static final int ZONE = 0, PRESS = 1, COVER = 2, FOLLOW = 3;

    /** A rival thinks a few times a second, each in their own time, and looks after the ball, a colleague's back, a man or a place. */
    private void rival(Man m, int i) {
        if (m.beaten > 0) {
            m.beaten--;
            float l = dist(m.lungeX, m.lungeZ);
            if (l > 0.2f) {
                // Throws themselves into it, up to speed within a step or two.
                m.vx += (m.lungeX - m.vx) * 0.22f; m.vz += (m.lungeZ - m.vz) * 0.22f; m.x += m.vx * DT; m.z += m.vz * DT;
                if (dist(m.vx, m.vz) > l * 0.85f) m.lungeX = m.lungeZ = 0;
                return;
            }
            m.legs(m.vx * 0.55f, m.vz * 0.55f); return; }
        boolean flying = step > 0 && wind == 0 && settle == 0;
        float slow = 0.7f + 0.6f * odd(i, 7);
        Man t = danger();
        float gd = dist(t.x, t.z), gx = -t.x / gd, gz = -t.z / gd;
        // A pass is only answered once it has been seen.
        if (--m.think <= 0 && !(flying && step * DT < dDelay * slow)) {
            m.think = 10 + (int) (16 * odd(i, clock));
            int nearer = 0;
            float mine = threat(m, t);
            for (Man o : men) if (o != m && !o.ours && !o.keeper && !o.wall && o.beaten == 0 && threat(o, t) < mine) nearer++;
            // Nobody may crowd a corner or a free kick.
            m.role = dead ? m.mark >= 0 && m.mark != holder ? FOLLOW : ZONE : nearer == 0 && mine < 20 ? PRESS : m.mark >= 0 && men[m.mark] != t ? FOLLOW : nearer == 1 && mine < 16 ? COVER : m.mark >= 0 ? FOLLOW : ZONE;
            m.swayX = (odd(i + 40, clock) - 0.5f) * 2.4f; m.swayZ = (odd(i + 80, clock) - 0.5f) * 1.8f;
        }
        float px, pz, top = dSpeed * (m.z > t.z + 0.5f ? 1.22f : 1), vx = 0, vz = 0, own = odd(i, 3);
        switch (m.role) {
            case PRESS: {
                // Straight at them first, then side-on just out of reach, showing them the way they do not want.
                float gap = Math.min(gd * 0.4f, 1.9f + 0.7f * own), side = (own - 0.5f) * 1.3f;
                px = t.x + gx * gap - gz * side; pz = t.z + gz * gap + gx * side; vx = t.vx; vz = t.vz;
                break;
            }
            case COVER: px = t.x + gx * (5 + 1.5f * own) - Math.signum(t.x) * 1.2f; pz = t.z + gz * (5 + 1.5f * own); vx = t.vx * 0.6f; vz = t.vz * 0.6f; break;
            case FOLLOW: {
                Man a = men[m.mark];
                float d = dist(a.x, a.z), bx = t.x - a.x, bz = t.z - a.z, bd = dist(bx, bz), near = Math.min(1, d / 22), gap = 0.9f + 1.3f * near;
                px = a.x - a.x / d * gap + bx / bd * (0.4f + 0.7f * near); pz = a.z - a.z / d * gap + bz / bd * (0.4f + 0.7f * near); vx = a.vx; vz = a.vz;
                break;
            }
            default:
                // The line shuffles across with the ball, drops when it comes and steps up when it goes back.
                px = m.hx * 0.86f + t.x * 0.24f + m.swayX; pz = m.swayZ * 0.35f + Math.max(2, Math.min(m.hz + 2, m.hz + (t.z - 24) * 0.30f));
                if (t.z < pz + 3 && !dead) pz = Math.max(1.5f, t.z - 3 - own);
        }
        if (dead) { float bx = px - ballX, bz = pz - ballZ, bd = dist(bx, bz); if (bd < 9.3f) { px = ballX + bx / bd * 9.3f; pz = ballZ + bz / bd * 9.3f; } }
        float dx = px - m.x, dz = pz - m.z, d = dist(dx, dz);
        if (m.role == ZONE) {
            // Nobody moves for half a step; further away they jog, and run when it is far.
            float v = d < 0.7f ? 0 : d < 2.5f ? 2.4f : d < 5 ? 4.4f : top * 0.92f;
            m.legs(dx / d * v, dz / d * v);
        } else {
            float wx = vx + dx * 2.4f, wz = vz + dz * 2.4f, w = dist(wx, wz), v = Math.min(w, top);
            m.legs(wx / w * v, wz / w * v);
        }
    }

    /** How far a rival is from being between somebody and the goal. */
    private static float threat(Man m, Man t) {
        float d = dist(t.x, t.z);
        return dist(m.x - t.x * (1 - 1.5f / d), m.z - t.z * (1 - 1.5f / d)) + (m.z > t.z + 1 ? 4 : 0);
    }

    /** A team-mate makes the run that was planned; before and after it they look for room where the ball could reach them. */
    private void mate(Man m, int i) {
        boolean begun = touches >= m.from && !(i == holder && kick == null);
        // Until the ball is played nobody wants to be beyond the last defender: runs bend along the line and go through it with the
        // pass. A few are too eager for their own good.
        float hold = settle > 0 || wind > 0 || pause > 0 ? line() + (odd(i, 41 + men.length) < 0.42f ? -1.5f : 0.45f) : -99;
        if (begun && m.running()) {
            m.think = 0;
            if (m.z < hold + 1.0f && m.route[m.at * 2 + 1] < m.z + 0.5f) {
                float dx = m.route[m.at * 2] - m.x;
                m.legs(Math.max(-4.5f, Math.min(4.5f, dx * 1.2f)), Math.max(-3, Math.min(5.5f, (hold + 0.2f - m.z) * 2.5f)));
            } else m.run();
            return;
        }
        if (--m.think <= 0) {
            m.think = 22 + (int) (24 * odd(i, clock));
            boolean later = m.running();
            // Somebody whose run is still to come stays about where it begins; the others go along with the play.
            float ax = later ? m.hx : m.x, az = later ? m.hz : Math.max(4, m.z + (ballZ < m.z - 4 ? -3.5f : m.z > 9 ? -1 : 0)), best = -1e9f;
            for (int k = 0; k < 7; k++) {
                float a = k * 1.047f + odd(i, clock + 9), l = k == 6 ? 0 : later ? 1.6f : 2.8f, x = Math.max(-30, Math.min(30, ax + (float) Math.sin(a) * l)), z = Math.max(3, az + (float) Math.cos(a) * l), room = 9, lane = 5;
                float bx = x - ballX, bz = z - ballZ, bd = dist(bx, bz);
                for (int j = 0; j < men.length; j++) if (j != i) {
                    Man o = men[j];
                    float d = dist(o.x - x, o.z - z);
                    if (o.ours) { room = Math.min(room, d * 0.8f); continue; }
                    room = Math.min(room, d);
                    float on = ((o.x - ballX) * bx + (o.z - ballZ) * bz) / bd;
                    if (on > 0 && on < bd) lane = Math.min(lane, Math.abs((o.x - ballX) * bz - (o.z - ballZ) * bx) / bd);
                }
                float v = room + lane * 0.8f - dist(x - m.x, z - m.z) * 0.15f;
                if (v > best) { best = v; m.tx = x; m.tz = z; }
            }
            m.pace = later ? 2.6f : 3.4f + 2 * odd(i, clock + 5);
        }
        if (m.z < hold + 0.5f || m.tz < hold) m.go(m.tx, Math.max(m.tz, hold + 0.3f), Math.max(m.pace, 4.2f)); else m.head();
    }

    /** Nobody runs through anybody: bodies ease each other aside, except whoever is about to play the ball. */
    private void apart(int busy) {
        for (int i = 0; i < men.length; i++) for (int j = 0; j < i; j++) {
            Man a = men[i], b = men[j];
            // During the swing only the ball is minded, so that a touch can be judged before it is asked for.
            if (a.wall && b.wall || wind > 0 && (i == holder || j == holder) || over > 60 && result == GOAL && a.ours && b.ours) continue;
            float dx = a.x - b.x, dz = a.z - b.z, d2 = dx * dx + dz * dz;
            if (d2 > 0.72f || d2 < 1e-6f) continue;
            float d = (float) Math.sqrt(d2), p = (0.85f - d) * 0.22f / d;
            boolean fa = i == busy || i == holder || a.wall || a.keeper, fb = j == busy || j == holder || b.wall || b.keeper;
            float ka = fa ? 0 : fb ? 1 : 0.5f, kb = fb ? 0 : fa ? 1 : 0.5f;
            // Slides round to the side rather than being pushed straight back.
            float sx = -dz * 0.6f, sz = dx * 0.6f;
            a.x += (dx + sx) * p * ka; a.z += (dz + sz) * p * ka; b.x -= (dx + sx) * p * kb; b.z -= (dz + sz) * p * kb;
        }
    }

    /** Brings the player who reaches the ball to it on time. */
    private void meet(Man m, int i) {
        int left = when - step, w = Math.min(when, flight.n - 1);
        float bx = flight.x[w], bz = flight.z[w], by = flight.y[w], wait = m.ours ? 0.08f : m.keeper ? kDelay : dDelay;
        if (left > 0 && step * DT >= Math.min(wait, when * DT * 0.6f)) {
            // Stop short of it: the ball is met with the foot, the chest, the head or the hands.
            float dx = bx - m.x, dz = bz - m.z, d = dist(dx, dz), keep = Math.min(d, m.keeper ? 0.40f : by > HEADER ? 0.20f : slides ? 0.86f : m.ours ? 0.36f : 0.42f);
            float gx = -bx, gz = -bz, g = dist(gx, gz);
            // A ball in the air is attacked: hang back for it, then come on to it with some speed towards goal.
            if (m.ours && by > HEADER && d < 4 * left * DT) m.arrive(bx - gx / g * 0.20f, bz - gz / g * 0.20f, left * DT, gx / g * 3.0f, gz / g * 3.0f);
            else m.meet(bx - dx / d * keep, bz - dz / d * keep, left * DT);
        } else if (m.ours) mate(m, who); else m.legs(m.vx * 0.5f, m.vz * 0.5f);
        m.mood = m.keeper ? Man.KEEPER : Man.NONE;
        if (m.keeper && left < 12) { m.hand += (1 - m.hand) * 0.25f; m.handX = bx; m.handY = by; m.handZ = bz; if (by > 2) m.hip += (by - 1.95f - m.hip) * 0.2f; }
        pose(m);
        if (left < 16 && !slides) {
            // Turning to meet it, already half looking where to go next.
            float ex = ballX - m.x, ez = ballZ - m.z, e = dist(ex, ez), gd = dist(m.x, m.z), on = m.ours ? by > HEADER ? 0.9f : 0.7f : 0;
            m.face = turn(m.face, (float) Math.atan2(ex / e - m.x / gd * on, -(ez / e - m.z / gd * on)), 8 * DT);
        } else if (slides && left < 16) m.face = turn(m.face, (float) Math.atan2(bx - m.x, -(bz - m.z)), 10 * DT);
    }

    static float turn(float a, float b, float max) {
        float d = b - a;
        while (d > Math.PI) d -= 2 * Math.PI;
        while (d < -Math.PI) d += 2 * Math.PI;
        return a + Math.max(-max, Math.min(max, d));
    }

    /** People face where they run, and the ball when they are not running far. */
    private void pose(Man m) {
        float sp = (float) Math.sqrt(m.vx * m.vx + m.vz * m.vz);
        if (!m.keeper && m.mood != Man.LEAP) { m.hip *= 0.85f; m.roll *= 0.85f; }
        if (m.wall || m == men[who < 0 ? 0 : who] && slides && result == CUT && !moving) return;
        if (m == men[Math.max(0, striker)] && clock - struck < 14 && !moving && over == 0) return;
        float ball = (float) Math.atan2(ballX - m.x, -(ballZ - m.z));
        if (result == GOAL && over > 0) {
            Man s = men[Math.max(0, striker)];
            // Towards somebody a step in front of the scorer, so that they close round without standing in the way.
            ball = m == s ? (float) Math.PI : m.ours ? (float) Math.atan2(s.x - m.x, -(s.z + 0.55f - m.z)) : m.face;
        }
        // Defenders go sideways and backwards with their eyes on the ball, and only turn their backs on it to sprint.
        float look = sp > (m.ours ? 1.6f : 4.1f) && !m.keeper ? (float) Math.atan2(m.vx, -m.vz) : ball;
        m.face = turn(m.face, look, (sp > 2.2f ? 7 : 4.5f) * DT);
    }
}
