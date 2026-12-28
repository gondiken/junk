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
    /** A loose ball has been out of play: whatever it bounces back off, it stays out. */
    private boolean gone0;
    /** Whoever took a free kick or a corner may not touch the ball again before somebody else has; -1 for nobody. */
    private int taker = -1;
    private float bvx, bvy, bvz;
    /** Running with the ball: steps until the next touch, whether the person decides that one, and where to. */
    private int nudge, pause;
    private boolean last;
    private float runX, runZ;
    /** Who struck it last, when, and which way they were going. */
    private int striker = -1, struck;
    private float goX, goZ;
    /** How the player on the ball stands to it when they decide: heading, speed, metres to the closest rival. */
    private float headed, going, crowd;
    /** The touch the last judged kick would be. */
    public Touch touch;
    /** The ball is on its way to somebody who will play it as it comes; whether that is the decision being waited for; and its last bit of path. */
    private boolean soon, first1;
    /** What the ball in the air asks for when it is played as it comes: Touch.PLAIN, or one of the ways that leave the ground. */
    private int trick;
    private final float[] inX = new float[WIND + LATE + 1], inY = new float[WIND + LATE + 1], inZ = new float[WIND + LATE + 1];
    /** How many steps later than meant a foot may still get to the ball, and how many it is late already. */
    private static final int LATE = 24;
    private int late;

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
        dead = o.dead; taker = o.taker; clock = o.clock; bvx = o.bvx; bvy = o.bvy; bvz = o.bvz; nudge = o.nudge; last = o.last; runX = o.runX; runZ = o.runZ; lunger = rise = -1; striker = o.striker; struck = o.struck; goX = o.goX; goZ = o.goZ;
        acts.clear();
        meant = -1; moving = false; result = NONE; who = -1; step = settle = wind = late = 0; kick = null; free = held = false; over = 0;
        // A keeper who is still on the ground is still on the ground.
        diving = o.diving; parry = o.parry; kMan = o.kMan; kx = o.kx; kz = o.kz; kd = o.kd; kv = o.kv; kzTo = o.kzTo; tPush = o.tPush; tMeet = o.tMeet; upV = o.upV; phi = o.phi; land = o.land; tx = o.tx; ty = o.ty; tz = o.tz; leapt = o.leapt;
        astray = o.astray; seen = o.seen; called = o.called; level = o.level;
        headed = o.headed; going = o.going; crowd = o.crowd; soon = false; first1 = o.first1; trick = o.trick;
        if (first1) for (int i = 0; i < inX.length; i++) { inX[i] = o.inX[i]; inY[i] = o.inY[i]; inZ[i] = o.inZ[i]; }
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
        if (dead) { ballX = h.x; ballZ = h.z; away(); h.x += -ux * 2.3f + uz * 1.0f; h.z += -uz * 2.3f - ux * 1.0f; h.hx = h.x; h.hz = h.z; return; }
        if (h.carry.length > 0) { ux = h.carry[0] - h.x; uz = h.carry[1] - h.z; d = dist(ux, uz); ux /= d; uz /= d; h.face = (float) Math.atan2(ux, -uz); }
        h.vx = ux * 5; h.vz = uz * 5;
        // Those well in front of the last line stay as far in front of it.
        float unit = stands(h.z);
        for (Man m : men) if (!m.ours && !m.keeper && m.hz - unit > 3) m.deep = Math.max(4, Math.min(12, m.hz - unit));
        ballX = h.x + ux * 0.45f; ballZ = h.z + uz * 0.45f;
        for (int i = 0; i < men.length; i++) if (men[i].ours && i != holder && men[i].from <= 1 && men[i].running()) {
            float dx = men[i].route[0] - men[i].x, dz = men[i].route[1] - men[i].z, e = dist(dx, dz);
            men[i].vx = dx / e * 4.5f; men[i].vz = dz / e * 4.5f;
        }
    }

    /** At a free kick or a corner their side keeps its distance until the ball is in play: 9.15 metres, from the ball or from the corner arc. */
    private void away() {
        boolean corner = ballZ < 2 && Math.abs(ballX) > 25;
        float x = corner ? Math.signum(ballX) * Ball.SIDE : ballX, z = corner ? 0 : ballZ, far = corner ? 10.2f : 9.2f;
        for (Man m : men) if (!m.ours && !m.keeper) {
            float dx = m.x - x, dz = m.z - z, d = dist(dx, dz);
            if (d < far) { m.x = x + dx / d * far; m.z = z + dz / d * far; }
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
        step = settle = late = 0;
        free = held = false;
        result = NONE;
        wind = lead();
        call();
        Man h = men[holder];
        float dx = k.tx - ballX, dz = (k.shot ? 0 : k.tz) - ballZ, d = dist(dx, dz), power = Math.min(1, d / 34f + (k.shot ? 0.55f : 0));
        dx /= d; dz /= d;
        striker = holder; struck = clock + wind;
        if (high()) {
            // The leap is under way already; now it is known where to.
            goX = ballGoX = dx; goZ = ballGoZ = dz;
            stance();
            how = manner(k, ballX, ballY, ballZ);
            for (Act a : acts) if (a.man == holder && a.kind == Act.HEAD && a.at == clock) { a.dx = dx; a.dz = dz; a.power = power; }
            contact();
            return;
        }
        stance();
        float x = restX(), z = restZ(), y = first1 ? inY[WIND] : ballY;
        dx = k.tx - x; dz = (k.shot ? 0 : k.tz) - z; d = dist(dx, dz);
        how = manner(k, x, y, z);
        ballGoX = dx / d; ballGoZ = dz / d;
        // The body goes its own way; the ball goes where the foot sends it.
        goX = (float) Math.sin(how.face); goZ = -(float) Math.cos(how.face);
        boolean head = how.how == Touch.HEAD;
        Act a = new Act(holder, head ? Act.HEAD : Act.KICK, clock + wind, x, y, z, dx / d, dz / d, power, how.foot);
        if (!head) a.touch = how;
        acts.add(a);
    }

    private Touch how;
    private boolean striking;
    /** Which way the ball leaves; the body may well go another. */
    private float ballGoX, ballGoZ;

    /** Takes note of how the player on the ball is placed. */
    private void stance() {
        Man h = men[holder];
        going = (float) Math.hypot(h.vx, h.vz);
        headed = going > 1 ? (float) Math.atan2(h.vx, -h.vz) : h.face;
        crowd = 9;
        for (Man m : men) if (!m.ours && !m.keeper && !m.wall && m.beaten <= 6) crowd = Math.min(crowd, (float) Math.hypot(m.x - h.x, m.z - h.z));
    }

    private Touch manner(Kick k, float x, float y, float z) {
        float dx = k.tx - x, dz = (k.shot ? 0 : k.tz) - z, to = (float) Math.atan2(dx, -dz);
        if (first1 && k.shot && (trick == Touch.OVERHEAD || trick == Touch.SCORPION)) {
            Touch t = new Touch();
            boolean over = trick == Touch.OVERHEAD;
            t.form = trick; t.how = over ? Touch.LACES : Touch.HEEL; t.foot = holder % 4 == 2 ? -1 : 1;
            t.face = over ? Touch.wrap(to + (float) Math.PI) : to;
            // Nobody does this for a sure thing.
            t.hard = Math.min(1, (over ? 0.42f : 0.62f) + 0.25f * Math.max(0, 1 - crowd / 2.2f)); t.pace = over ? 0.80f : 0.62f; t.curl = 0.3f;
            return t;
        }
        boolean volley = first1 && trick == Touch.VOLLEY;
        if (y > 0.9f && !volley) {
            Touch t = new Touch();
            t.how = Touch.HEAD; t.face = to;
            t.hard = Math.max(0, Math.min(1, 0.55f * Math.abs(Touch.wrap(to - headed)) / 1.9f + 0.55f * Math.max(0, 1 - crowd / 1.8f) - 0.1f));
            t.pace = 1 - 0.22f * t.hard;
            return t;
        }
        float room = 1;
        if (k.shot) {
            // How much of the goal there is to see from here.
            double open = Math.abs(Touch.wrap((float) (Math.atan2(Flight.GW - x, z) - Math.atan2(-Flight.GW - x, z))));
            room = (float) Math.max(0, Math.min(1, (open - 0.10) / 0.24));
        }
        Touch t = Touch.of(headed, going, crowd, room, first1, dead, holder % 4 == 2 ? -1 : 1, dist(dx, dz), to, y, k, holder * 13 + touches);
        // Met cleanly in the air, a ball comes off the boot harder than off the grass, and is harder to meet cleanly.
        if (volley && k.shot) { t.form = Touch.VOLLEY; t.pace *= 1.06f; t.hard = Math.min(1, t.hard + 0.06f + 0.12f * y); }
        return t;
    }

    /** Who struck the ball last. */
    public int striker() { return striker; }

    /** Up in the air and here already. One that is still on its way down to somebody is not to be touched before they have it. */
    private boolean high() { return ballY > 0.9f && !first1; }
    /** Whether somebody is near enough to the ball to play it: with a foot, the chest or the head, or for a keeper the hands. */
    private static boolean there(Man m, float x, float y, float z) {
        float d = dist(x - m.x, z - m.z);
        return d <= (m.keeper ? 1.15f : y > HEADER ? 0.50f : y > 0.85f ? 0.50f : 0.72f);
    }

    /** The ball a step from now. */
    private float nextX() { return first1 ? inX[WIND + late] : ballX + bvx * DT; }
    private float nextZ() { return first1 ? inZ[WIND + late] : ballZ + bvz * DT; }

    /** Whether somebody will be at the ball in time to play it as it comes, going on as they are and with the weight they have. */
    private boolean gets(Man m) {
        int t = Math.min(when, flight.n - 1);
        Man g = m.copy();
        for (int i = when - step; i > 0; i--) { g.before(); g.arrive(flight.x[t], flight.z[t], i * DT, 0, 0); g.weigh(); }
        return dist(g.x - flight.x[t], g.z - flight.z[t]) < 0.45f;
    }

    /** Bringing the ball of this flight under control at a step of it. */
    private Act trap(int i, int at, int t) {
        t = Math.min(t, flight.n - 1);
        float gd = dist(flight.x[t], flight.z[t]);
        Act a = new Act(i, Act.TRAP, at, flight.x[t], flight.y[t], flight.z[t], -flight.x[t] / gd, -flight.z[t] / gd, 0.6f, 0);
        int b = Math.max(0, t - 3);
        a.touch = Touch.take(flight.x[b] - flight.x[t], flight.z[b] - flight.z[t], odd(i * 3 + touches, clock));
        return a;
    }

    /** Steps from now until a touch asked for now is made. */
    public int lead() { return high() ? 0 : dead ? RUNUP : WIND; }

    /** Where a rolling ball will be when it is struck. */
    private float restX() { return first1 ? inX[WIND] : ballX + bvx * wait(lead()); }
    private float restZ() { return first1 ? inZ[WIND] : ballZ + bvz * wait(lead()); }
    private float wait(int n) { float v = (float) Math.hypot(bvx, bvz), t = n * DT; return v < 0.01f ? 0 : Math.max(0, v * t - 0.5f * SLOW * t * t) / v; }

    /** How everybody will stand when the boot meets the ball. Touches are judged from here. */
    public Field ready() {
        Field f = copy();
        float x = restX(), z = restZ();
        f.asked = copy();
        f.striker = holder;
        f.call();
        f.stance();
        for (f.wind = lead(); f.wind > 0; f.wind--) { f.clock++; f.others(-1); if (!first1) f.roll(); }
        f.ballX = x; f.ballZ = z;
        if (first1) f.ballY = inY[WIND];
        return f;
    }

    /** Whether the ball is still on its way to whoever is to play it. */
    public boolean coming() { return first1; }

    /** Works out what comes of a touch without moving anybody. Only meaningful on a field made by ready(), or at contact. */
    public int judge(Kick k) {
        kick = k;
        touch = striking ? how : manner(k, ballX, ballY, ballZ);
        flight.ease = touch.pace; flight.curl = touch.curl; flight.head = touch.how == Touch.HEAD;
        flight.build(ballX, ballY, ballZ, k, boots);
        decide();
        return result;
    }

    /**
     * Picks between a ball along the ground and one through the air the way a good player would: low unless somebody is in the way
     * or it falls short of the person it is meant for. A line that bows more than grass lets a ball, or one that swings in from the
     * wing, can only be a cross.
     */
    /** The person has said which it is to be, 1 for the air and -1 for the ground; 0 leaves it to choose(). */
    public Kick choose(Kick k, int want) {
        if (want == 0) return choose(k);
        k.lift = want > 0;
        rehearse(k);
        return k;
    }

    public Kick choose(Kick k) {
        if (cross(k)) {
            k.lift = true;
            if (rehearse(k) == RECEIVED || Math.abs(k.bend) > grass(k)) return k;
        }
        k.lift = false;
        int low = rehearse(k), miss = Math.abs(when - flight.end);
        if (k.shot) {
            if (low != CUT) return k;
            k.lift = true;
            if (rehearse(k) == CUT) { k.lift = false; rehearse(k); }
            return k;
        }
        if (low == RECEIVED && miss < 24) return k;
        k.lift = true;
        if (rehearse(k) != RECEIVED || low == RECEIVED && Math.abs(when - flight.end) >= miss) { k.lift = false; rehearse(k); }
        return k;
    }

    private float grass(Kick k) { return Flight.maxBend(dist(k.tx - ballX, k.tz - ballZ), LOW, false, boots); }
    private static final Kick LOW = new Kick();

    /** From out wide into the box with some swing on it, or anywhere with more swing than a ball along the ground can have. */
    private boolean cross(Kick k) {
        float len = dist(k.tx - ballX, k.tz - ballZ), bow = Math.abs(k.bend);
        if (k.shot || len < 12) return false;
        // From the side, not only from the wing itself. The further off, the less it needs to swing to be meant as one.
        boolean wing = Math.abs(ballX) > 9 && ballZ < 34 && Math.abs(k.tx) < 12 && k.tz < 16.5f && Math.abs(ballX - k.tx) > 8;
        return bow > (wing ? Math.max(0, 0.022f * len - 0.05f * Math.max(0, len - 20)) : grass(k));
    }

    /** Whoever of ours the ball is played towards, whatever comes of it; they go for it in any case. */
    private int meant = -1;
    /** For a field made by ready(): how things stood when the person was asked. */
    private Field asked;
    /** For looking through thousands of touches: goes by the reckoning alone, without playing each one through. */
    public boolean quick;
    private int nearest(float x, float z) {
        int by = -1;
        float least = 5;
        for (int i = 0; i < men.length; i++) if (men[i].ours && i != holder && men[i].floor == 0 && !offside(i)) { float d = dist(men[i].x + men[i].vx * 0.5f - x, men[i].z + men[i].vz * 0.5f - z); if (d < least) { least = d; by = i; } }
        return by;
    }

    /**
     * What really comes of a pass that ought to arrive: it is played through with everybody moving, so that nobody is promised a ball which
     * somebody else is about to walk into the way of. Only on a field made by ready().
     */
    private int rehearse(Kick k) {
        if (judge(k) != RECEIVED || k.shot) return result;
        if (asked == null || quick) return result;
        Field f = asked.copy();
        f.strike(k);
        for (int i = 0; i < 400 && f.moving && !f.spill && f.settle == 0; i++) f.tick();
        if (f.result == RECEIVED) { who = f.first1 ? f.holder : f.who; when = Math.max(when, f.step); }
        else { result = f.result; who = f.who; when = f.step; }
        return result;
    }

    private void contact() {
        striking = true;
        judge(kick);
        first1 = striking = false;
        meant = kick.shot ? -1 : finds(flight);
        if (meant < 0 && !kick.shot) meant = nearest(kick.tx, kick.tz);
        touches++;
        taker = dead ? holder : -1;
        dead = false;
        drawn = level; beyond = called; called = null;
        if (result == OFFSIDE) { strayX = stoodX[who]; strayZ = stoodZ[who]; }
        bvx = bvz = 0;
        Man h = men[holder];
        // What they had planned for afterwards starts now.
        h.played(touches);
        boolean down = committed();
        if (diving && !down) stay();
        if (!down && (flight.goal >= 0 || kick.shot)) plan();
        if (down && who == kMan) parry = true;
        // A beaten keeper leaps like any other; the ball is just not there.
        // Those in the way of a shot turn a shoulder to it and make themselves small.
        if (kick.shot) for (Man m : men) if (!m.ours && !m.keeper && !m.wall && dist(m.x - ballX, m.z - ballZ) < 7 && (m.x - ballX) * ballGoX + (m.z - ballZ) * ballGoZ > 0.75f * dist(m.x - ballX, m.z - ballZ)) m.brace = 30;
        if (diving && !down && who != kMan) acts.add(new Act(kMan, phi < 0 ? Act.CATCH : Act.DIVE, leapt + Math.round((kDelay + tMeet) * Flight.RATE), tx, ty, tz, 0, 1, 0.6f, kd > 0 ? 1 : -1));
        slides = soon = glance = false;
        if (how != null && how.form == Touch.OVERHEAD) h.floor = 128; else if (how != null && how.form == Touch.SCORPION) h.floor = 112;
        trick = Touch.PLAIN;
        lunge(ballGoX, ballGoZ, kick.shot ? 3.0f : 1.7f, kick.shot ? 0.6f : 0.2f);
        if (who < 0) return;
        // Whoever gets to the ball knows by now how they will meet it.
        Man m = men[who];
        int t = Math.min(when, flight.n - 1);
        float y = flight.y[t], dx = flight.x[t] - m.x, dz = flight.z[t] - m.z, d = dist(dx, dz), v = d / Math.max(0.2f, when * DT);
        if (m.ours && result == RECEIVED) {
            // A ball about to drop at their feet in front of goal can be met before it does.
            int e = t;
            if (y < 0.30f) while (e > WIND + 8 && t - e < 24 && flight.y[e] < 0.42f) e--;
            if (e < t && flight.y[e] >= 0.42f && flight.y[e] < 0.9f && gets(m, flight, e, 0.12f, RUN, 0.40f) && trick(m, e) == Touch.VOLLEY) { when = t = e; trick = Touch.VOLLEY; } else trick = trick(m, t);
            // One in a great many has the cheek to let a ball from behind come over the shoulder and flick it on with the heel.
            if (trick <= Touch.VOLLEY && odd(who * 11 + touches, clock + 5) < 0.6f) {
                for (e = t; e > WIND + 8 && t - e < 40 && flight.y[e] < 1.05f; ) e--;
                if (flight.y[e] >= 1.05f && gets(m, flight, e, 0.12f, RUN, 0.40f) && trick(m, e) == Touch.SCORPION) { when = t = e; trick = Touch.SCORPION; }
            }
            if (trick == Touch.PLAIN && y > 0.95f && y <= HEADER && when > WIND + 3 && chance(flight.x[t], flight.z[t]) && pressed(flight.x[t], flight.z[t], when * DT) < 5) {
                // Chest high in front of goal is no use to anybody: it is met with the head a moment sooner, or left to drop on to the foot.
                for (e = t; e < flight.n - 1 && e - t < 26 && flight.y[e] > 0.85f; ) e++;
                if (flight.y[e] <= 0.85f && flight.y[e] > 0.25f && flight.z[e] > 1.5f && gets(m, flight, e, 0.12f, RUN, 0.40f)) { when = t = e; y = flight.y[e]; trick = trick(m, e); }
                else {
                    for (e = t; e > WIND + 8 && t - e < 26 && flight.y[e] <= HEADER + 0.05f; ) e--;
                    if (flight.y[e] > HEADER + 0.05f && flight.y[e] < 2.2f && gets(m, flight, e, 0.12f, RUN, 0.40f)) { when = t = e; y = flight.y[e]; }
                }
            }
            if (trick != Touch.PLAIN) { rise = -1; soon = true; return; }
        }
        int kind;
        if (m.keeper) kind = down ? Act.BLOCK : diving ? phi < 0 ? Act.CATCH : Act.DIVE : Act.CATCH;
        else if (y > HEADER) kind = Act.HEAD;
        else if (y > 1.0f) kind = Act.CHEST;
        else if (m.ours) kind = Act.TRAP;
        else if (y < 0.5f && !m.wall && d > 1.6f && v > 3.2f) { kind = Act.SLIDE; slides = true; }
        else kind = Act.BLOCK;
        float gd = dist(flight.x[t], flight.z[t]);
        int side = m.keeper ? dx > 0 ? 1 : -1 : (dx * m.vz - dz * m.vx) > 0 ? -1 : 1;
        rise = -1;
        if (kind == Act.HEAD) contest(m, t);
        if (kind == Act.TRAP && result == RECEIVED) { if (atOnce(m, t)) soon = true; else acts.add(trap(who, clock + when, t)); return; }
        acts.add(new Act(who, kind, clock + (diving && !down && m.keeper ? Math.round((kDelay + tMeet) * Flight.RATE) : when), flight.x[t], y, flight.z[t], m.ours ? -flight.x[t] / gd : dx / d, m.ours ? -flight.z[t] / gd : dz / d, m.keeper && !(kick.shot && diving && parry) ? 1 : 0.6f, kind == Act.TRAP ? 0 : side));
    }

    /** A loose ball brought under control, met from where it comes. */
    private void took(Act a) { a.touch = Touch.take(-bvx, -bvz, odd(first, due)); acts.add(a); }

    /** How near the nearest rival will be to a place by the time the ball is there, those who are out of it for a moment aside. */
    private float pressed(float x, float z, float t) {
        float near = 9;
        for (Man o : men) if (!o.ours && !o.keeper) near = Math.min(near, dist(o.x + o.vx * 0.3f - x, o.z + o.vz * 0.3f - z) - (o.beaten > 0 ? 0 : dSpeed * 0.5f * Math.max(0, t - 0.4f)));
        return near;
    }

    /** Near enough to goal, and not from beside it, to be worth a shot. */
    private static boolean chance(float x, float z) { return dist(x, z) < 18.5f && Math.abs(x) < 12 && z > 1.5f; }

    /**
     * Whether somebody should play the ball as it comes instead of bringing it under control. In front of goal real players hardly ever
     * take a touch first (one in ten), and nobody does with a rival on top of them; only with time and room is it a matter of taste.
     */
    private boolean atOnce(Man m, int t) {
        if (when < WIND + 3 || flight.y[t] > 0.95f) return false;
        float x = flight.x[t], z = flight.z[t], near = pressed(x, z, when * DT);
        if (chance(x, z) && (near < 5 || dist(x, z) < 11)) return true;
        if (m.carry.length > 0) return false;
        return near < 1.9f || near < 3 && dist(x, z) < 22 || odd(who * 5 + touches, clock) < (m.give >= 0 ? 0.55f : near < 4 ? 0.35f : 0.20f);
    }

    /**
     * A chance in the air, and somebody placed for it. At knee to hip height with the goal in front it is volleyed. Up at the head but
     * with the back to goal, close in and with nobody near enough to be hurt, there is only one way to get it on target. And a ball
     * dropping behind somebody already running past it can be met with the heels, which few ever try.
     */
    private int trick(Man m, int t) {
        float x = flight.x[t], y = flight.y[t], z = flight.z[t], g = dist(x, z);
        if (when < WIND + 8 || g > 17 || g < 4 || Math.abs(x) > 11 || z < 3) return Touch.PLAIN;
        float near = 9, by = (flight.x[t] - flight.x[Math.max(0, t - 6)]) / 6 * Flight.RATE, bz = (flight.z[t] - flight.z[Math.max(0, t - 6)]) / 6 * Flight.RATE;
        for (Man o : men) if (!o.ours && !o.keeper) near = Math.min(near, dist(o.x + o.vx * 0.4f - x, o.z + o.vz * 0.4f - z));
        if (y >= 0.30f && y <= 1.0f && near > 0.6f) return Touch.VOLLEY;
        // The way they come to the ball: from the goal's side of it, or on to it.
        float dx = x - m.x, dz = z - m.z, rx = dist(dx, dz) > 1 ? dx : m.vx, rz = dist(dx, dz) > 1 ? dz : m.vz, r = dist(rx, rz);
        boolean away = rz / r > 0.1f || bz > 0.5f && m.vz > -4.2f;
        if (y >= 1.25f && y <= 2.15f && g > 4.5f && g < 14 && Math.abs(x) < 9 && near > 1.3f && away) return Touch.OVERHEAD;
        float bv = dist(by, bz), mv = dist(m.vx, m.vz);
        if (y >= 0.90f && y <= 1.70f && g < 13 && Math.abs(x) < 7 && near > 1.3f && m.vz < -2 && bz < -3 && (by * m.vx + bz * m.vz) / (bv * mv) > 0.70f) return Touch.SCORPION;
        return Touch.PLAIN;
    }

    /** Whoever stands over the ball throws a leg or the whole body at the kick, too late as it turns out, and is out of it for a moment. */
    private void lunge(float gx, float gz, float near, float all) {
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
        boolean down = d > 1.3f && odd(lunger, clock) < all;
        int late = down ? 17 : 13;
        m.beaten = down ? 98 + late : 26;
        // The leg reaches there; the body stops short of it, on its own side, and is not run into.
        float fast = Math.min(6.2f, Math.max(0.3f, d - (down ? 0.7f : 0.55f)) / (late * DT) * 1.1f);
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
            if (o == m || o.ours == m.ours || o.keeper || o.wall) continue;
            float d = dist(o.x - x, o.z - z);
            if (d < near && d < (o.ours ? RUN : dSpeed) * 0.75f * Math.max(0, t * DT - (o.ours ? 0.15f : dDelay)) + 0.6f) { near = d; rise = i; }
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
    public boolean offside(int i) { return called != null ? called[i] : men[i].ours && i != holder && men[i].z < line() - 0.30f; }

    /**
     * Offside is judged at the moment a touch is asked for, not a few steps later when the boot meets the ball: that is the picture
     * whoever draws the pass has before them, and the line, the flags and the players in it have to agree.
     */
    private void call() {
        called = null;
        boolean[] c = new boolean[men.length];
        level = Math.min(line(), restZ());
        stoodX = new float[men.length]; stoodZ = new float[men.length];
        for (int i = 0; i < men.length; i++) { stoodX[i] = men[i].x; stoodZ[i] = men[i].z; c[i] = men[i].ours && i != holder && men[i].z < level - 0.30f; }
        called = c;
    }
    private boolean[] called;
    private float[] stoodX, stoodZ;
    /** Where the line is for the touch being asked for. */
    public float level;

    /** Where the line was when the ball was last played, and where whoever was beyond it stood. */
    public float drawn, strayX, strayZ;

    /** The team-mate who could reach a pass, leaving rivals out of it; -1 for nobody. */
    public int finds(Flight f) { mate(f, 6, f.out >= 0 ? f.out : f.n); return who2; }
    public int when(Flight f, int man) { return man < 0 ? 0 : when2; }
    private int who2, when2;

    private boolean gets(Man m, Flight f, int t, float delay, float top, float room) {
        int s = Math.max(0, t - (int) (delay * Flight.RATE));
        float g = GLIDE[s], dx = f.x[t] - m.x - m.vx * g, dz = f.z[t] - m.z - m.vz * g, r = room + top * (s * DT - g);
        return dx * dx + dz * dz <= r * r;
    }

    /** Coming down over the shoulder of somebody running the same way, a ball cannot be met with the chest: it has to drop in front of them. */
    private static boolean over(Man m, float[] x, float[] y, float[] z, int t) {
        if (y[t] < 0.75f || y[t] > 2.25f) return false;
        int b = Math.max(0, t - 2);
        float dx = x[t] - m.x, dz = z[t] - m.z, vx = x[t] - x[b], vz = z[t] - z[b], d = dist(dx, dz);
        // Close by, what counts is which way they are going already.
        if (d < 1.5f) { dx = m.vx; dz = m.vz; d = dist(dx, dz); if (d < 2.5f) return false; }
        return dx * vx + dz * vz > (y[t] > HEADER ? 0.75f : 0.4f) * d * dist(vx, vz);
    }

    /** Team-mates go for the ball closest to where the line was drawn to, between two steps of its flight. */
    private void mate(Flight f, int start, int stop) {
        who2 = -1;
        float score = 1e9f;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (!m.ours || i == holder || m.floor > 0) continue;
            boolean off = offside(i);
            // One who is offside leaves it to the others if they can; and stays away from a ball coming back off the post.
            if (off && start > 6) continue;
            for (int t = start; t < stop; t++) {
                // A ball has to leave one before the next can have it.
                if (!kick.shot && Math.hypot(f.x[t] - f.x[0], f.z[t] - f.z[0]) < 2.2) continue;
                if (f.y[t] > 2.25f || f.z[t] < 0.25f || over(m, f.x, f.y, f.z, t) || !gets(m, f, t, 0.10f, RUN, 0.48f)) continue;
                float s = Math.abs(t - f.end) + (f.y[t] > 1.2f ? 5 : 0) + 1.5f * (float) Math.hypot(f.x[t] - m.x, f.z[t] - m.z) + (off ? 1000 : 0);
                if (s < score) { score = s; who2 = i; when2 = t; }
            }
        }
    }

    private void decide() {
        Flight f = flight;
        int limit = f.goal >= 0 ? f.goal - 1 : f.out >= 0 ? f.out - 1 : f.n - 1;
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
        if (who2 >= 0) {
            boolean stray = offside(who2);
            int over = stray || f.y[Math.min(when2, f.n - 1)] <= HEADER ? -1 : above(men[who2], who2, when2);
            who = over >= 0 ? over : who2; when = when2;
            result = over >= 0 ? CUT : stray ? OFFSIDE : RECEIVED;
            return;
        }
        if (by >= 0) { result = men[by].keeper ? SAVED : CUT; who = by; when = best; return; }
        who = -1;
        if (f.goal >= 0) { result = GOAL; when = f.goal; }
        else if (f.out >= 0) { result = OUT; when = f.out; }
        else { result = LOOSE; when = Math.max(8, Math.min(f.n - 1, f.end)); }
    }

    /**
     * Two go up for the same ball. Whoever has had time to get under it, comes on to it with a run and is the better in the air gets it;
     * a defender has the easier job, facing the ball with only to get it away. Returns the rival who wins it, or -1.
     */
    private int above(Man a, int k, int t) {
        int best = -1;
        float most = spring(a, k, t);
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.ours || m.keeper || m.wall || m.beaten > t) continue;
            if (!gets(m, flight, t, dDelay * 0.8f, dSpeed, 0.55f)) continue;
            float v = spring(m, i, t) + 0.12f;
            if (v > most) { most = v; best = i; }
        }
        return best;
    }

    /** How well somebody gets up for a ball at a step of its flight. */
    private float spring(Man m, int i, int t) {
        float px = flight.x[t], pz = flight.z[t], d = dist(px - m.x, pz - m.z), top = m.ours ? RUN : dSpeed, wait = m.ours ? 0.08f : dDelay * 0.8f;
        // The time left over once under the ball, as far as that helps; a run of a few metres; and how tall and springy they are.
        float spare = t * DT - wait - Man.LEGS - Math.max(0, d - 0.5f) / top;
        return Math.max(-0.4f, Math.min(0.45f, spare)) + 0.14f * Math.min(1, d / 3.5f) + 0.34f * odd(i + 70, men.length);
    }

    /** How high a wall is off the ground, so many steps after a shot over it was struck: up as the ball is on its way, and down again. */
    private float jump(int t, boolean shot) { float u = (t - 6) / 32f; return dead() && shot && u > 0 && u < 1 ? 1.4f * u * (1 - u) : 0; }
    private boolean dead() { return dead || taker >= 0 && holder == taker; }

    private int reach(Man m, int limit, boolean shot) {
        Flight f = flight;
        for (int t = 2; t <= limit; t++) {
            float up = m.wall ? jump(t, shot) : 0;
            // A wall that is in the air is higher, and open underneath.
            if (f.y[t] > (m.wall ? 1.95f + up : 2.05f) || m.wall && f.y[t] < up - 0.12f) continue;
            if (!m.wall && over(m, f.x, f.y, f.z, t)) continue;
            if (m.wall) { if (Math.hypot(f.x[t] - m.x, f.z[t] - m.z) < 0.38f) return t; }
            // A leg or a slide reaches further along the ground than a body does higher up.
            else if (gets(m, f, t, shot ? dDelay * 0.8f : dDelay, dSpeed * 1.12f, f.y[t] < 0.6f ? 0.85f : 0.5f)) {
                // Nobody has time to move for a ball struck at them, but only a body in the way stops it.
                if (t * DT < dDelay && !inWay(m, f.x[t - 1], f.z[t - 1], f.x[t], f.y[t], f.z[t], t * DT)) continue;
                return t;
            }
        }
        return -1;
    }

    /** A keeper coming for a pass. */
    private int claim(Man m, int limit) {
        Flight f = flight;
        if (diving) return -1;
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

    /** Metres a keeper can go back towards the line, and sideways on the feet, before having to leap. */
    private static float back(float t) { return 3.6f * Math.max(0, t - 0.25f); }
    private static float steps(float t) { return 2.8f * Math.max(0, t - 0.50f); }

    /** In the air or on the grass already. Until then a keeper can still turn to a ball that somebody else has played on. */
    private boolean committed() { return diving && (clock - leapt) * DT - kDelay >= tPush; }

    /** Does not leap after all. */
    private void stay() {
        diving = false;
        men[kMan].roll = men[kMan].loose = 0;
        for (Act a : acts) if (a.man == kMan && (a.kind == Act.DIVE || a.kind == Act.CATCH) && a.at > clock && a.off > clock) a.off = clock;
    }

    private int save(Man m, int limit) {
        Flight f = flight;
        // One who is still down from the last save can only be hit by it, or stick out a hand.
        if (committed()) { for (int t = 1; t <= (land >= 0 ? limit : Math.min(limit, 18)); t++) if (f.y[t] < 1.0f && Math.abs(f.z[t] - m.z) < 0.6f && Math.abs(f.x[t] - m.x) < 0.85f) return t; return -1; }
        // The keeper moves for where the ball seems to be going once it has been seen, so late bend buys a little room.
        int r = Math.max(1, Math.min(limit, (int) ((kDelay + 0.1f) * Flight.RATE)));
        float vz = f.z[r] - f.z[r - 1], guess = Math.abs(vz) < 0.02f ? f.x[limit] : f.x[r] + (f.x[r] - f.x[r - 1]) / vz * (f.z[limit] - f.z[r]);
        float fooled = Math.min(0.55f, Math.max(0, Math.abs(guess - f.x[limit]) - 0.15f) * 0.5f);
        for (int t = 1; t <= limit; t++) {
            float s = t * DT, y = f.y[t], dz = f.z[t] - m.z, dx = Math.abs(f.x[t] - m.x);
            // A ball that hangs gives time to go back for it.
            if (dz < 0) dz = Math.min(0, dz + back(s - kDelay));
            // Arms are only so long, in front as well as to the side.
            if (Math.abs(dz) > 0.75f) continue;
            // Hands are out before the kick, and what comes close to the body is beaten away without thinking.
            float side = Math.max(0.42f + Math.min(0.38f, Math.max(0, s - 0.18f) * 2.2f), span(s - kDelay - (y < 0.5f ? 0.05f : 0)) - fooled), d = (float) Math.sqrt(dx * dx + 0.6f * dz * dz);
            if (d <= side && y <= ceiling(Math.max(0, d - steps(s - kDelay))) && (s > kDelay || y < 1.9f)) return t;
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
                // A ball across the goal is gone for where it comes nearest, not where it is level: that would be away from the goal.
                for (int j = t; j <= Math.min(lim, f.end); j++) if (Math.hypot(f.x[j] - m.x, f.z[j] - m.z) < Math.hypot(f.x[t] - m.x, f.z[t] - m.z)) t = j;
                if (result == CUT && when < lim * 0.6f || result == RECEIVED || Math.abs(f.x[t]) > Flight.GW + 2.2f || f.y[t] > Flight.GH + 1.6f) return;
            }
            float avail = t * DT - kDelay, side = Math.signum(f.x[t] - m.x), d = Math.abs(f.x[t] - m.x), y = f.y[t];
            // Beaten right past the body, they turn after it, never away from their goal.
            if (!saves && d < 0.9f) { float on = f.x[Math.min(f.end, t + 12)] - f.x[t]; if (on != 0) side = Math.signum(on); }
            // Across the front of them to the far side of the goal: that is where they are needed.
            else if (!saves && f.goal >= 0 && (f.x[f.goal] - m.x) * side < 0 && Math.abs(f.x[f.goal] - m.x) > d) { side = -side; d = Math.abs(f.x[f.goal] - m.x); }
            if (!saves) { d = Math.min(d, Math.max(1.35f, span(avail) - 0.22f)); if (d < 1.1f && y < 2.0f) d = 1.1f; y = Math.min(y, ceiling(Math.max(0, d - steps(avail))) - 0.10f); }
            // Beaten or not, a keeper goes at full stretch, if a moment too late.
            if (saves) avail = Math.max(avail, 0.12f);
            diving = true;
            leapt = clock;
            if (!saves) {
                // Nobody waits to see whether it can be reached: a beaten keeper is on the way as early as any, and at full stretch when it goes past.
                int early = Math.max(0, Math.round((kDelay - 0.10f) * 60));
                leapt -= early; avail = Math.max(0.34f, avail + early * DT);
                // Past them before a leg could push: a start and a lean that way is all there is time for.
                if (t * DT < 0.30f) d = Math.min(d, 0.55f);
            }
            kx = m.x; kz = m.z; tMeet = avail; land = -1;
            tx = m.x + side * d; ty = y; tz = Math.max(Math.max(0.12f, m.z - 0.8f - back(avail)), Math.min(m.z + 0.9f, f.z[t]));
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

    /** When the ball was struck that the keeper went for. */
    private int leapt;

    /** The keeper's leap goes on by its own clock until they are back on their feet. */
    private void leap(Man m) {
        float t = (clock - leapt) * DT - kDelay;
        if (result != GOAL && (phi < 0 ? t > tMeet + 0.8f : land >= 0 && t > land + (parry ? 0.30f : 0.8f) + 1.2f)) { diving = false; m.roll = m.loose = 0; return; }
        leap(m, t);
    }

    private void leap(Man m, float t) {
        if (t < 0) { m.hip += (-0.13f - m.hip) * 0.2f; m.vx *= 0.8f; m.vz *= 0.8f; m.hand = 0; return; }
        float ox = m.x, oz = m.z, up = 0;
        if (phi < 0) {
            // Close enough to take standing up: get behind it, crouch or jump as it needs.
            float left = tMeet - t, rise = ty > 1.95f ? ty - 1.95f : ty < 0.8f ? -0.42f * (1 - ty / 0.8f) : -0.05f, up1 = ty > 1.95f ? (float) Math.sqrt(2 * rise / Ball.GRAV) : 0.24f;
            if (left > 0) { m.x += (tx - kd * 0.05f - m.x) * Math.min(1, DT / left * 1.6f); m.z += (Math.min(tz, kz + 0.2f) - m.z) * Math.min(1, DT / left) * (tz < kz - 0.8f ? 1 : 0.5f); }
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
            m.x += kd * v * DT; m.z = Math.max(Math.min(m.z, 0.15f), m.z + kzTo * v / kv * DT);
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
        for (Man m : men) m.before();
        boolean over = play();
        if (dead) away();
        // Nobody runs off the field while there is a game on it.
        for (Man m : men) if (!m.keeper) { if (Math.abs(m.x) > Ball.SIDE - 0.2f && m.vx * m.x > 0) m.vx *= 0.8f; if (m.z < 0.4f && m.vz < 0) m.vz *= 0.8f; }
        for (Man m : men) if (!(m.keeper && diving)) m.weigh();
        return over;
    }

    /** Nothing goes on for ever: whatever this has turned into, the attack is over. */
    void enough() {
        if (ballX != ballX || ballY != ballY || ballZ != ballZ) { ballX = men[0].x; ballY = Flight.R; ballZ = men[0].z; }
        spill = moving = false; settle = wind = 0; who = -1; result = LOOSE;
        loose.x = ballX; loose.y = ballY; loose.z = ballZ; loose.vx = loose.vy = loose.vz = 0; free = true; held = false;
    }

    private boolean play() {
        if (!moving) return true;
        if (spill) { if (!scramble()) return false; moving = false; return true; }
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
            Man h = men[holder];
            windUp(h);
            if (Ball.out(ballX, ballZ)) { for (Act a : acts) if (a.man == holder && a.at >= clock) a.at = -9999; return lost(); }
            if (--wind > 0) return false;
            if (there(h, ballX, ballY, ballZ)) { contact(); return false; }
            // A stride short: the ball runs on and so do they, and the swing waits for it. Nothing is ever struck by somebody who is not there.
            Act mine = null;
            for (Act a : acts) if (a.man == holder && (a.kind == Act.KICK || a.kind == Act.HEAD) && a.at == clock) mine = a;
            if (late++ < LATE) { wind = 1; if (mine != null) { mine.at++; mine.x = nextX(); mine.y = first1 ? inY[WIND + late] : ballY; mine.z = nextZ(); } return false; }
            if (mine != null) mine.at = -9999;
            return lose();
        }
        if (settle > 0) return control();
        step++;
        int i = Math.min(step, flight.n - 1);
        ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i];
        if (step == flight.frame) acts.add(new Act(-1, Act.POST, clock, ballX, ballY, ballZ, 0, 0, 1, 0));
        others(who);
        if (step % 3 == 0) nip();
        if (who >= 0 && !(diving && who == kMan)) meet(men[who], i);
        if (result == RECEIVED && who >= 0 && !soon && step >= when - 14) later();
        if (soon && step >= when - WIND && !gets(men[who]) && !waits(men[who])) {
            // Not without breaking stride: brought under control first.
            soon = false;
            acts.add(trap(who, clock + when - step, when));
        }
        if (soon && step >= when - WIND) {
            // As it comes: this is the moment to say where to.
            soon = false; first1 = true;
            for (int j = 0; j < inX.length; j++) { int q = Math.min(flight.n - 1, i + j); inX[j] = flight.x[q]; inY[j] = Math.max(Flight.R, flight.y[q]); inZ[j] = flight.z[q]; }
            holder = who;
            Man h = men[holder];
            if (h.from != 99) h.at = h.route.length;
            settle = 0;
            moving = false;
            bvx = bvy = bvz = 0;
            return !pass();
        }
        if (step < when && !met(i)) return false;
        if (who >= 0 && !men[who].keeper && !men[who].wall && !glance) {
            // Not there after all, off balance or a stride short: the ball runs on.
            float d = dist(men[who].x - ballX, men[who].z - ballZ);
            if (slides ? d > 1.2f : !there(men[who], ballX, ballY, ballZ)) { acts.add(new Act(who, Act.BLOCK, clock, ballX, ballY, ballZ, (ballX - men[who].x) / d, (ballZ - men[who].z) / d, 0.4f, 1)); forgetOf(who); if (result != OFFSIDE) { who = -1; result = LOOSE; } slides = false; }
        }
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
        if (glance) knock(who); else touched();
        if (result == CUT || result == SAVED || result == LOOSE) { spilt(); return false; }
        moving = false;
        return true;
    }

    /**
     * Nobody of theirs watches a ball go by within a stride of them, whatever was foreseen when it was struck: once they have seen it
     * coming, and before the one it is meant for has it, they step in and stick out a leg, or go up for it.
     */
    private void nip() {
        if (result == OFFSIDE || result == OUT || step * DT < dDelay || who >= 0 && !men[who].ours) return;
        int stop = Math.min(who >= 0 ? when - 6 : flight.n - 1, Math.min(flight.n - 1, step + 30));
        if (flight.goal >= 0) stop = Math.min(stop, flight.goal - 3);
        if (flight.out >= 0) stop = Math.min(stop, flight.out - 3);
        for (int t = step + 7; t < stop; t++) {
            float y = flight.y[t];
            if (y > 2.0f || y > 0.6f && y < 1.5f) continue;
            for (int k = 0; k < men.length; k++) {
                Man m = men[k];
                if (m.ours || m.keeper || m.wall || m.beaten > 0 || k == rise) continue;
                float g = GLIDE[Math.min(GLIDE.length - 1, t - step)], dx = flight.x[t] - m.x - m.vx * g, dz = flight.z[t] - m.z - m.vz * g, far = (y < 0.6f ? 0.65f : 0.35f) + dSpeed * 0.8f * ((t - step) * DT - g);
                if (dx * dx + dz * dz > far * far || over(m, flight.x, flight.y, flight.z, t)) continue;
                forget();
                who = k; when = t; result = CUT;
                soon = glance = false; trick = Touch.PLAIN;
                float ex = flight.x[t] - m.x, ez = flight.z[t] - m.z, e = dist(ex, ez);
                slides = y < 0.5f && e > 1.7f && !kick.shot && e / ((t - step) * DT) > 3.2f;
                acts.add(new Act(k, y > HEADER ? Act.HEAD : slides ? Act.SLIDE : Act.BLOCK, clock + t - step, flight.x[t], y, flight.z[t], ex / e, ez / e, 0.6f, ex * m.vz - ez * m.vx > 0 ? -1 : 1));
                return;
            }
        }
    }

    /** Whether whoever was going to play the ball as it comes gets to it a little further on, and then does it there. */
    private boolean waits(Man m) {
        int stop = Math.min(when + 45, flight.out >= 0 ? flight.out : flight.n - 1), was = when;
        for (when = was + 1; when < stop; when++) if (flight.y[when] <= 0.95f && gets(m)) return true;
        when = was;
        return false;
    }

    /**
     * A loose ball that comes to one of ours in front of goal, or with a rival on top of them, is struck as it comes like any other:
     * this is the moment to say where to. True when it is.
     */
    private boolean pounce() {
        if (held || ends >= 0 || first < 0 || due - clock != WIND || !men[first].ours || stray[first] || gone + WIND + LATE >= known) return false;
        Man m = men[first];
        // Where the ball is now on the way worked out for it.
        int now = gone > 0 && Math.hypot(wx[gone - 1] - ballX, wz[gone - 1] - ballZ) < Math.hypot(wx[gone] - ballX, wz[gone] - ballZ) ? gone - 1 : gone, t = now + WIND;
        if (wy[t] > 0.95f || wz[t] < 0.8f || !chance(wx[t], wz[t]) && pressed(wx[t], wz[t], WIND * DT) > 1.9f) return false;
        Man g = m.copy();
        for (int i = WIND; i > 0; i--) { g.before(); g.arrive(wx[t], wz[t], i * DT, 0, 0); g.weigh(); }
        if (dist(g.x - wx[t], g.z - wz[t]) > 0.45f) return false;
        for (int j = 0; j < inX.length; j++) { int q = Math.min(AHEAD - 1, now + j); inX[j] = wx[q]; inY[j] = Math.max(Flight.R, wy[q]); inZ[j] = wz[q]; }
        forget();
        spill = soon = slides = glance = false; astray = first1 = true;
        holder = who = first; result = RECEIVED;
        striker = -1; settle = 0; free = false; late = 0;
        bvx = bvy = bvz = 0;
        m.route = m.carry = new float[0]; m.give = -1; m.at = m.along = 0;
        for (Man o : men) o.think = 0;
        return true;
    }

    /** The receiver will not be there in time: they do not let it go, but run on and take it where they do get to it. */
    private void later() {
        if (dist(men[who].x - flight.x[Math.min(when, flight.n - 1)], men[who].z - flight.z[Math.min(when, flight.n - 1)]) < 0.7f) return;
        int stop = flight.out >= 0 ? flight.out : flight.n - 1;
        for (int t = Math.max(when, step + 1); t < stop; t += t < when + 24 ? 1 : 3) {
            float y = flight.y[t];
            if (y > 1.0f) continue;
            Man g = men[who].copy();
            for (int i = t - step; i > 0; i--) { g.before(); g.meet(flight.x[t], flight.z[t], i * DT); g.weigh(); }
            if (dist(g.x - flight.x[t], g.z - flight.z[t]) > 0.55f) continue;
            if (t == when) return;
            for (int j = acts.size() - 1; j >= 0 && j >= acts.size() - 12; j--) { Act a = acts.get(j); if (a.man == who && a.at >= clock) a.at = -9999; }
            when = t; rise = -1;
            // Still time to play it as it comes, if that is what it takes.
            if (t - step >= WIND && atOnce(men[who], t)) { soon = true; return; }
            acts.add(trap(who, clock + t - step, t));
            return;
        }
    }

    /** Struck by the ball rather than playing it: no time to do anything but be in the way. */
    private boolean glance;
    /** Who was beyond the last defender when the ball was played. */
    private boolean[] beyond = new boolean[0];

    /**
     * Nothing goes through anybody. Whoever has the ball at their feet or against their body on its way to somebody else plays it, or is
     * hit by it, whatever was foreseen when it was struck. True when that happens at this step.
     */
    private boolean met(int i) {
        for (int k = 0; k < men.length; k++) {
            Man m = men[k];
            if (k == who) {
                // Against them already, before the place where they meant to meet it: then it is now.
                if (when - step < 3 || m.keeper || m.wall || ballY > HEADER || !inWay(m, flight.x[i - 1], flight.z[i - 1], ballX, ballY, ballZ, 0)) continue;
                Act mine = null;
                for (Act a : acts) if (a.man == k && a.at > clock) mine = a;
                if (mine != null && mine.kind == Act.HEAD) continue;
                if (mine == null) acts.add(mine = new Act(k, Act.TRAP, clock, 0, 0, 0, -ballX / dist(ballX, ballZ), -ballZ / dist(ballX, ballZ), 0.6f, 0));
                mine.at = clock; mine.x = ballX; mine.y = ballY; mine.z = ballZ;
                if (m.ours) { mine.kind = ballY > 0.85f ? Act.CHEST : Act.TRAP; if (mine.kind == Act.TRAP && mine.touch == null) mine.touch = Touch.take(flight.x[Math.max(0, i - 3)] - ballX, flight.z[Math.max(0, i - 3)] - ballZ, odd(k * 3 + touches, clock)); }
                when = step; soon = slides = false;
                return true;
            }
            if (k == striker && step < 20 || k == taker || m.wall || m.keeper && diving || m.ours && beyond[k] && ballY < 0.55f) continue;
            float rush = step * DT;
            if (!inWay(m, flight.x[i - 1], flight.z[i - 1], ballX, ballY, ballZ, rush)) continue;
            forget();
            slides = soon = false;
            when = step;
            who = k;
            glance = m.keeper ? false : m.ours || kick.shot || rush < 0.22f || m.beaten > 6;
            float dx = ballX - m.x, dz = ballZ - m.z, d = dist(dx, dz);
            if (m.ours && !kick.shot && !beyond[k]) {
                // It comes to somebody it was not meant for, and they take it.
                result = RECEIVED; glance = false;
                Act a = new Act(k, ballY > 0.85f ? Act.CHEST : Act.TRAP, clock, ballX, ballY, ballZ, -ballX / dist(ballX, ballZ), -ballZ / dist(ballX, ballZ), 0.6f, 0);
                if (a.kind == Act.TRAP) a.touch = Touch.take(flight.x[Math.max(0, i - 3)] - ballX, flight.z[Math.max(0, i - 3)] - ballZ, odd(k * 3 + touches, clock));
                acts.add(a);
                return true;
            }
            result = m.keeper ? SAVED : m.ours ? beyond[k] ? OFFSIDE : LOOSE : CUT;
            if (result == OFFSIDE) { strayX = stoodX[k]; strayZ = stoodZ[k]; free = true; held = false; }
            acts.add(new Act(k, m.keeper ? Act.CATCH : ballY > 0.95f && !glance ? Act.CHEST : Act.BLOCK, clock, ballX, ballY, ballZ, dx / d, dz / d, 0.6f, dx * m.vz - dz * m.vx > 0 ? -1 : 1));
            return true;
        }
        return false;
    }

    /** Whether the ball, on its way from a to b, is within reach of the feet or against the body of somebody; t is how long they have seen it coming. */
    private static boolean inWay(Man m, float ax, float az, float bx, float by, float bz, float t) {
        float ready = m.ours || m.beaten > 6 ? 0 : Math.max(0, Math.min(1, (t - 0.12f) / 0.2f));
        float r = by < 0.55f ? 0.34f + 0.15f * ready : by < 1.62f ? 0.32f + 0.06f * ready : by < 1.90f ? 0.24f : 0;
        float dx = bx - ax, dz = bz - az, l = dx * dx + dz * dz, u = l < 1e-9f ? 0 : Math.max(0, Math.min(1, ((m.x - ax) * dx + (m.z - az) * dz) / l)), ex = ax + dx * u - m.x, ez = az + dz * u - m.z;
        return ex * ex + ez * ez < r * r;
    }

    /** What was about to be done to the ball will not be done any more. */
    private void forget() { for (int j = acts.size() - 1; j >= 0 && j >= acts.size() - 12; j--) { Act a = acts.get(j); if (a.at > clock && !leaps(a)) a.at = -9999; } rise = -1; }

    /** A keeper on the way lands all the same, wherever the ball has gone; only without it. */
    private boolean leaps(Act a) { if (!diving || a.man != kMan || a.kind != Act.DIVE) return false; a.power = Math.min(a.power, 0.6f); return true; }

    private void forgetOf(int k) { for (int j = acts.size() - 2; j >= 0 && j >= acts.size() - 12; j--) { Act a = acts.get(j); if (a.man == k && a.at >= clock && !leaps(a)) a.at = -9999; } }

    /** How far the nearest of ours will be from a place in a moment. */
    private float room(float x, float z, float t) {
        float free = 14;
        for (Man o : men) if (o.ours) free = Math.min(free, dist(o.x + o.vx * t - x, o.z + o.vz * t - z));
        return free;
    }

    /**
     * Where a rival who gets something on the ball turns it, within reach of the way it would come off by itself (ux, uz): away from goal,
     * to the side, and not to the feet of those it was taken from. The best of a few ways goes into awayX and awayZ.
     */
    private void turnAway(Man m, float ux, float uz, float far, float most) {
        float best = -1e9f, u = dist(ux, uz), t = far / 9;
        ux /= u; uz /= u;
        float bx = ballX - m.x, bz = ballZ - m.z, b = dist(bx, bz);
        for (int k = -4; k <= 4; k++) {
            float a = k * most / 4, c = (float) Math.cos(a), s = (float) Math.sin(a), x = ux * c - uz * s, z = uz * c + ux * s;
            float ex = ballX + x * far, ez = ballZ + z * far, out = Math.abs(ex) - Math.abs(ballX);
            float v = Math.min(8, room(ex, ez, t)) + 0.6f * Math.min(5, room(ballX + x * far * 0.5f, ballZ + z * far * 0.5f, t * 0.5f)) + 0.25f * out + 0.15f * (ez - ballZ) - 0.8f * Math.abs(a);
            // Never back towards their own goal, unless it goes well wide of it.
            if (z < 0 && Math.abs(ballX - x / z * ballZ) < 7) v -= 12;
            if (Ball.out(ex, ez)) v += 1;
            // Not through their own body.
            float off = (x * bx + z * bz) / b;
            if (off < 0.45f) v -= 20 * (0.45f - off);
            if (v > best) { best = v; awayX = x; awayZ = z; }
        }
    }

    /** Off somebody's shin or body: back or on, by where it struck them, with most of the pace gone. */
    private void knock(int k) {
        glance = false;
        free = true; held = false;
        Man m = men[k];
        float nx = ballX - m.x, nz = ballZ - m.z, d = dist(nx, nz), in;
        nx /= d; nz /= d;
        in = (bvx - m.vx) * nx + (bvz - m.vz) * nz;
        loose.x = ballX; loose.y = ballY; loose.z = ballZ;
        loose.vx = bvx; loose.vz = bvz; loose.vy = bvy;
        if (in > 0) in = 0;
        loose.vx = (bvx - 1.32f * in * nx) * 0.72f; loose.vz = (bvz - 1.32f * in * nz) * 0.72f;
        loose.vy = bvy * 0.3f + Math.min(3.2f, -in * 0.12f);
        float pace = dist(loose.vx, loose.vz);
        if (!m.ours && !m.keeper && m.beaten == 0 && pace > 1.5f) {
            // Whoever stands in the way on purpose turns the foot or the shoulder, so that it goes off to where nobody waits for it.
            turnAway(m, loose.vx, loose.vz, Math.min(9, 2 + pace * 0.6f), 1.0f);
            loose.vx = awayX * pace; loose.vz = awayZ * pace;
        }
        loose.turn = loose.rise = loose.roll = 0; loose.in = false;
    }

    /** The holder's last stride to the ball. */
    private void windUp(Man h) {
        float x, z;
        if (late > 0) {
            float ax = ballX, ay = ballY, az = ballZ;
            if (first1) { int q = WIND + late; ballX = inX[q]; ballY = inY[q]; ballZ = inZ[q]; bvx = (ballX - ax) / DT; bvy = (ballY - ay) / DT; bvz = (ballZ - az) / DT; } else roll();
            float t = 6 * DT;
            h.go(ballX + bvx * t - goX * 0.25f, ballZ + bvz * t - goZ * 0.25f, RUN);
            return;
        }
        if (first1) { int q = WIND - wind + 1; ballX = inX[q]; ballY = inY[q]; ballZ = inZ[q]; x = inX[WIND]; z = inZ[WIND]; }
        else { roll(); x = ballX + bvx * wait2(wind - 1); z = ballZ + bvz * wait2(wind - 1); }
        // Behind the ball for most ways of kicking it, right over it or past it for the sole and the heel.
        if (how.form == Touch.OVERHEAD || how.form == Touch.SCORPION || how.how == Touch.HEAD) {
            // Under it and falling back, well past it, or straight below.
            float past = how.form == Touch.OVERHEAD ? 0.06f : how.form == Touch.SCORPION ? -0.38f : 0.12f, on = how.form == Touch.OVERHEAD ? -1.3f : how.form == Touch.SCORPION ? 3.4f : 2.2f;
            h.arrive(x - goX * past, z - goZ * past, wind * DT, goX * on, goZ * on);
            h.face = turn(h.face, (float) Math.atan2(goX, -goZ), (how.form == Touch.OVERHEAD ? 17 : 13) * DT);
            return;
        }
        boolean side0 = how.how == Touch.OUTSIDE && how.at < -50;
        float side = how.foot * (side0 ? 0.24f : 0.13f), back = how.how == Touch.HEEL ? -0.17f : how.how == Touch.SOLE ? 0.12f : side0 ? 0.14f : 0.30f, on = how.how == Touch.HEEL ? 3.6f : how.how == Touch.SOLE ? 1.6f : 3.0f;
        h.arrive(x - goX * back + goZ * side, z - goZ * back - goX * side, wind * DT, goX * on, goZ * on);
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
        if (h.realX == h.realX) { h.vx = h.realX; h.vz = h.realZ; }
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
            runX = Math.max(-28, Math.min(28, h.x + vx * 9)); runZ = Math.max(2.0f, h.z + vz * 9);
        }
        float left = dist(runX - h.x, runZ - h.z);
        boolean more = carrying && (h.along * 2 + 2 < h.carry.length || left > 5.2f);
        last = !more;
        boolean quickly = pressed(h.x, h.z, 0) < 2.5f || chance(h.x, h.z);
        int n = more ? 30 : first ? WIND + (quickly ? 8 : 22) : WIND + (quickly ? 8 : 17);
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
        if (carrying && !first) lunge(px / d, pz / d, 1.8f, 0.25f);
    }

    private void dribble(Man h) {
        float dx = runX - h.x, dz = runZ - h.z, d = dist(dx, dz), v = last ? 5.2f : 6.3f;
        for (Man m : men) if (last && !m.ours && Math.hypot(m.x - h.x - dx / d, m.z - h.z - dz / d) < 1.5f) v = 3.6f;
        v = Math.min(v, 1.4f + d * 2);
        h.legs(dx / d * v, dz / d * v);
    }

    /** The ball has got away from whoever had it, and is anybody's. */
    private boolean lose() {
        result = LOOSE; who = -1; first1 = false; glance = slides = soon = false; dead = false;
        settle = 0;
        drawn = line(); beyond = new boolean[men.length];
        for (int i = 0; i < men.length; i++) beyond[i] = men[i].ours && men[i].z < drawn - 0.30f;
        loose.x = ballX; loose.y = ballY; loose.z = ballZ; loose.vx = bvx; loose.vy = bvy; loose.vz = bvz; loose.turn = loose.rise = loose.roll = 0; loose.in = false;
        free = true; held = false;
        spilt();
        return false;
    }

    /** The ball has gone over a line at somebody's feet: into the goal, or out. */
    private boolean lost() {
        if (ballZ > 0 || Math.abs(ballX) >= Ball.GW || ballY >= Ball.GH) return lose();
        loose.x = ballX; loose.y = ballY; loose.z = ballZ; loose.vx = bvx; loose.vy = bvy; loose.vz = bvz; loose.turn = loose.rise = loose.roll = 0; loose.in = true;
        free = true; held = false; settle = wind = 0; first1 = false; moving = false;
        who = -1; result = GOAL;
        return true;
    }

    /** Running with the ball until the person has to say what happens next. */
    private boolean control() {
        Man h = men[holder];
        others(-1);
        dribble(h);
        pose(h);
        float ax = ballX, az = ballZ;
        roll();
        if (kick != null) for (int k = 0; k < men.length; k++) {
            Man m = men[k];
            if (m.ours || m.wall || m.beaten > 0 || m.keeper && diving || !inWay(m, ax, az, ballX, ballY, ballZ, 0.32f)) continue;
            // Robbed.
            forget();
            settle = 0; who = k; slides = false;
            result = m.keeper ? SAVED : CUT;
            float dx = ballX - m.x, dz = ballZ - m.z, d = dist(dx, dz);
            acts.add(new Act(k, m.keeper ? Act.CATCH : Act.BLOCK, clock, ballX, ballY, ballZ, dx / d, dz / d, 0.6f, 1));
            if (m.keeper) { held = true; free = false; } else { knock(k); loose.vx = dx / d * 2.5f + m.vx * 0.6f; loose.vz = dz / d * 2.5f + m.vz * 0.6f + 1; loose.vy = 0; }
            spilt();
            return false;
        }
        // Asked what to do next only with the ball at their feet, or about to be there: nobody is ever left to decide about a ball out of reach.
        boolean near = dist(h.x + h.vx * WIND * DT - restX(), h.z + h.vz * WIND * DT - restZ()) < 1.5f && dist(h.x - ballX, h.z - ballZ) < 3.2f;
        nudge--;
        if (Ball.out(ballX, ballZ)) return lost();
        if (nudge < -40 && !(near && last) || ballZ < 0.4f && Math.abs(ballX) > Ball.GW || ballZ > 57) return lose();
        if (near && last && ballY < 0.16f && (nudge == WIND || nudge <= 1)) {
            settle = 0;
            ballY = Flight.R;
            moving = false;
            return !pass();
        }
        if (nudge <= 0) {
            if (dist(h.x - ballX, h.z - ballZ) > 0.95f && nudge > -40) { h.go(ballX + bvx * 0.15f, ballZ + bvz * 0.15f, RUN); } else push(h);
        }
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
        flight.at(when, loose);
        loose.vx = bvx; loose.vy = bvy; loose.vz = bvz;
        if (who < 0) { free = true; held = false; return; }
        Man m = men[who];
        float v = Math.max(0.01f, (float) Math.sqrt(bvx * bvx + bvz * bvz));
        free = true;
        held = false;
        if (m.keeper) {
            if (kick.shot && diving && parry) {
                // Pushed away: out to the side and up, not to whoever follows in, never back where it was going.
                loose.vx = kd * (4.5f + 0.20f * v); loose.vy = ty > 1.7f ? 2.8f : 2.0f; loose.vz = 0.8f + 0.08f * v;
            } else { held = true; free = false; }
        } else {
            float side = Math.signum((ballX - m.x) * bvz - (ballZ - m.z) * bvx);
            if (m.ours && !kick.shot) return;
            if (kick.shot) {
                loose.vx = -bvx * 0.22f - side * bvz / v * 3; loose.vz = -bvz * 0.22f + side * bvx / v * 3; loose.vy = 2.2f;
                // A block is made to get the ball away, over the line behind if need be.
                if (!m.ours) { float q = Math.max(7, 0.38f * v); turnAway(m, loose.vx, loose.vz, q, 1.5f); loose.vx = awayX * q; loose.vz = awayZ * q; loose.vy = 3; }
            }
            else if (ballY > HEADER) {
                // Headed away, to where the head was turned: up the pitch and out.
                float q = 8.5f + 3.5f * odd(who, clock);
                loose.vy = 4.5f + 2 * odd(who, clock + 1);
                turnAway(m, m.x * 0.05f + side * 0.35f, 1, q * 1.4f, 1.3f);
                loose.vx = awayX * q; loose.vz = awayZ * q;
            } else if (slides) { float q = 4.5f + 3 * odd(who, clock); float ux = m.vx * 0.5f - side * bvz / v * q, uz = m.vz * 0.5f + side * bvx / v * q + 1; q = Math.max(5, dist(ux, uz)); turnAway(m, ux, uz, q, 0.9f); loose.vx = awayX * q; loose.vz = awayZ * q; loose.vy = 1.2f; }
            else {
                // Taken on the foot: with somebody near it is steered out of their reach in the same movement.
                float q = room(ballX, ballZ, 0.3f) < 4 ? 3.2f + 0.08f * v : 0.18f * v;
                turnAway(m, ballX - m.x + m.vx * 0.2f, ballZ - m.z + m.vz * 0.2f + 0.4f, Math.max(2, q), 1.2f);
                loose.vx = awayX * q; loose.vz = awayZ * q; loose.vy = Math.max(0, bvy * -0.2f);
            }
        }
    }

    /** Keeps everybody going after a goal or a lost ball, for show only. */
    public void after() {
        for (Man m : men) m.before();
        ending();
        for (Man m : men) if (!(m.keeper && diving)) m.weigh();
    }

    private void ending() {
        step++;
        clock++;
        over++;
        int i = Math.min(step, flight.n - 1);
        if (step == flight.frame && !free && !held) acts.add(new Act(-1, Act.POST, clock, flight.x[i], flight.y[i], flight.z[i], 0, 0, 1, 0));
        if (spill) { clock--; scramble(); return; }
        if (free) { loose.step(); loose.step(); ballX = loose.x; ballY = loose.y; ballZ = loose.z; }
        else if (!held) { ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i]; }
        for (int k = 0; k < men.length; k++) {
            Man m = men[k];
            if (m.keeper && diving) { leap(m); if (result == GOAL && over > 200) m.mood = Man.HIPS; }
            else if (result == GOAL) joy(m, k);
            else {
                if (k == who && slides) m.legs(0, 0);
                else if (k == who && free && !kick.shot) m.go(ballX - (float) Math.sin(m.face) * 0.35f, ballZ + (float) Math.cos(m.face) * 0.35f, 3);
                else if (k == striker && over < 24) through(m);
                else { if (m.wall && clock - struck > 38) m.wall = false; else if (m.wall) m.hip = jump(clock - struck, kick != null && kick.shot); wind(m, k); }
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
    int held() { return held && clasp < 47 ? who : -1; }

    // ---- A ball that is nobody's -------------------------------------------------------------------------------

    /** After a save, a block or a pass cut out the game goes on: whoever gets there first plays it, and it may come back. */
    private boolean spill;
    /** The attack has had a ball back that it had lost, so what was planned for it no longer holds. */
    public boolean astray;
    /** How things go from here if nobody touches it, how far along that is, who gets there first, when, and who is next from the other side. */
    private final float[] wx = new float[AHEAD], wy = new float[AHEAD], wz = new float[AHEAD];
    /** How many steps of a loose ball's way have been worked out: up to where it goes out or in. */
    private int known;
    private static final int AHEAD = 260, STOP = 0, CLEAR = 1, PASS = 2, KEEP = 3;
    private final Ball guess = new Ball();
    private int clasp, gone, first, due, rivalry, does, toucher, touchedAt, spiltAt, ends, foot2;
    private float awayX, awayZ, bodyX, bodyZ, hardX, hardY;
    private boolean[] stray;

    public boolean scrambling() { return spill; }

    private void spilt() {
        spill = true;
        ends = -1; clasp = 0; gone0 = false;
        if (who >= 0 && who != taker) taker = -1;
        toucher = who; touchedAt = spiltAt = clock;
        // Turned aside before the keeper has left the ground, it is another ball to go for.
        if (diving && toucher != kMan && !committed()) stay();
        stray = new boolean[men.length];
        // Nobody may gain from having been beyond the line when their side last played it.
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            stray[i] = m.ours && i != striker && i < beyond.length && beyond[i];
            if (m.wall) { m.wall = false; m.hx = m.x; m.hz = m.z; m.think = 0; }
        }
        if (who >= 0 && men[who].ours) restray(who);
        if (slides && who >= 0) men[who].beaten = 98;
        if (held) ends = clock + 75; else foresee();
    }

    /** One of ours has touched it: who is offside is judged afresh from this moment. */
    private void restray(int k) {
        float l = line();
        for (int i = 0; i < men.length; i++) { stray[i] = men[i].ours && i != k && men[i].z < l - 0.30f; stoodX[i] = men[i].x; stoodZ[i] = men[i].z; }
    }

    /** Works out where the ball goes, who will be on it first, and what they will do with it. */
    private void foresee() {
        guess.set(loose);
        gone = 0;
        first = rivalry = -1;
        if (gone0) return;
        int n = 0;
        for (; n < AHEAD; n++) {
            wx[n] = guess.x; wy[n] = guess.y; wz[n] = guess.z;
            if (guess.in || Ball.out(guess.x, guess.z)) break;
            guess.step(); guess.step();
        }
        first = rivalry = -1;
        known = n;
        int best = n, other = AHEAD;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (pass == 1 && (first < 0 || m.ours == men[first].ours)) continue;
            if (stray[i] || i == taker || m.keeper && diving) continue;
            int t = soonest(m, i, pass == 0 ? best : other);
            if (t < 0) continue;
            if (pass == 0) { best = t; first = i; } else { other = t; rivalry = i; }
        }
        due = clock + best;
        if (first < 0) return;
        Man m = men[first];
        float x = wx[best], z = wz[best], y = wy[best], gap = other - best, d = dist(x - m.x, z - m.z), fx = (x - m.x) / d, fz = (z - m.z) / d;
        if (m.keeper) { does = STOP; acts.add(new Act(first, Act.CATCH, due, x, y, z, fx, fz, 1, x > m.x ? 1 : -1)); return; }
        if (m.ours) { does = KEEP; took(new Act(first, y > 1 ? Act.CHEST : Act.TRAP, due, x, y, z, -x / dist(x, z), -z / dist(x, z), 0.6f, 0)); return; }
        float chance = odd(first, due), near = dist(x, z);
        boolean own = toucher == first, hurried = gap < 50 || near < 15;
        if (!hurried && !own) { does = KEEP; took(new Act(first, y > 1 ? Act.CHEST : Act.TRAP, due, x, y, z, fx, fz, 0.6f, 0)); return; }
        int to = hurried ? -1 : open(x, z);
        does = to < 0 ? CLEAR : PASS;
        float power;
        if (does == PASS) {
            Man o = men[to];
            float px = o.x + o.vx * 0.6f - x, pz = o.z + o.vz * 0.6f - z, l = dist(px, pz), v = 5.5f + 0.42f * l;
            awayX = px / l; awayZ = pz / l; hardX = v; hardY = 0; power = 0.35f;
        } else {
            // Anywhere but here: up the pitch and to the side, where the fewest of the others stand. With somebody on top of them it comes off the shin.
            boolean poor = gap < 16 ? chance < 0.4f : gap < 30 && chance < 0.15f;
            float reach = poor ? 13 + 8 * odd(first, due + 1) : Math.min(28 + 9 * odd(first, due + 1), Math.max(22, 48 - z)), most = -1e9f, up = 0.62f + 0.12f * chance;
            if (y > 1.05f) reach = Math.min(reach, 14);
            for (int k = -5; k <= 5; k++) {
                float a = k * 0.27f + (x > 0 ? 0.25f : -0.25f), ax = (float) Math.sin(a), az = (float) Math.cos(a), ex = x + ax * reach, ez = z + az * reach, turn = ax * fx + az * fz;
                // Over the side is as good as anywhere for somebody in trouble in front of their own goal.
                float free = Math.abs(ex) > Ball.SIDE ? near < 25 && hurried ? 10 : 5 : room(ex, ez, 1.2f);
                // One straight over the head of somebody close by never gets there.
                for (Man o : men) if (o.ours) { float ox = o.x - x, oz = o.z - z, on = ox * ax + oz * az; if (on > 0 && on < 5 && Math.abs(ox * az - oz * ax) < 0.9f) free -= 6; }
                float v = free * (poor ? 0.7f : 1) + turn * (poor ? 5 : 3) + (Math.abs(ex) - Math.abs(x)) * 0.12f + odd(first + k + 20, due);
                if (v > most) { most = v; awayX = ax; awayZ = az; }
            }
            float v = (float) Math.sqrt(Ball.GRAV * reach / Math.sin(2 * up)) * (1 + 0.006f * reach);
            hardX = v * (float) Math.cos(up); hardY = v * (float) Math.sin(up); power = poor ? 0.6f : 1;
        }
        boolean head = y > 1.05f;
        if (head) { hardX = Math.min(hardX, 11.5f); hardY = Math.min(Math.max(hardY, 4), 6.5f); }
        Act a = new Act(first, head ? Act.HEAD : Act.KICK, due, x, y, z, awayX, awayZ, power, 1);
        bodyX = awayX; bodyZ = awayZ; foot2 = 1;
        if (!head) {
            // The same feet as ours have: whatever part of them suits the way they come to it.
            Kick k = new Kick(x + awayX * 20, 0, z + awayZ * 20, 0, hardY > 0, false);
            a.touch = Touch.of((float) Math.atan2(fx, -fz), 4, gap < 30 ? 1.2f : 3, 1, true, false, first % 4 == 2 ? -1 : 1, does == PASS ? 12 : 24, (float) Math.atan2(awayX, -awayZ), y, k, first * 13 + due);
            a.side = foot2 = a.touch.foot;
            bodyX = (float) Math.sin(a.touch.face); bodyZ = -(float) Math.cos(a.touch.face);
        }
        acts.add(a);
    }

    /** The first step at which somebody could play the ball on its way, before a limit; -1 for never. */
    private int soonest(Man m, int i, int limit) {
        float wait = (m.beaten + m.floor) * DT + (i == toucher ? 0.10f : m.ours ? 0.24f : 0.20f + 0.4f * dDelay * odd(i, 5)), top = m.ours ? RUN * 0.94f : m.keeper ? 5.5f : dSpeed * 1.15f, high = m.keeper ? 2.4f : m.ours ? 1.25f : 2.0f;
        for (int t = Math.max(16, (int) (wait * Flight.RATE)); t < limit; t++) {
            if (wy[t] > high || wz[t] < 0.15f || m.keeper && (wz[t] > 9 || Math.abs(wx[t]) > 9)) continue;
            // Between the knee and the chest there is nothing to play it with.
            if (!m.keeper && wy[t] > 0.55f && wy[t] < (m.ours ? 1.05f : 1.5f)) continue;
            if (over(m, wx, wy, wz, t)) continue;
            int s = t - (int) (wait * Flight.RATE);
            float g = GLIDE[Math.min(s, GLIDE.length - 1)], dx = wx[t] - m.x - m.vx * g, dz = wz[t] - m.z - m.vz * g, r = 0.5f + top * (s * DT - g);
            if (dx * dx + dz * dz <= r * r) return t;
        }
        return -1;
    }

    /** A colleague with room about them and a clear way to them, or -1. */
    private int open(float x, float z) {
        int to = -1;
        float most = 3.2f;
        for (int i = 0; i < men.length; i++) {
            Man o = men[i];
            float dx = o.x - x, dz = o.z - z, l = dist(dx, dz), room = 9;
            if (o.ours || o.keeper || i == first || o.beaten > 0 || l < 5 || l > 28) continue;
            for (Man a : men) if (a.ours) {
                float ox = a.x - x, oz = a.z - z, on = Math.max(0, Math.min(l, (ox * dx + oz * dz) / l));
                room = Math.min(room, dist(ox - dx / l * on, oz - dz / l * on));
            }
            // Out to the side is where there is room, and where a side under pressure looks first.
            float v = room + dz * 0.10f + (Math.abs(o.x) > 13 ? 1.6f : 0) + 0.06f * Math.max(0, Math.abs(o.x) - Math.abs(x));
            if (room > 2.2f && v > most) { most = v; to = i; }
        }
        return to;
    }

    /** One step of the scramble. True when it is settled who has the ball for good. */
    private boolean scramble() {
        clock++; step++;
        if (held) {
            Man m = men[who];
            if (!diving && ++clasp > 34) {
                // Out of the hands and up the pitch.
                if (clasp == 35) {
                    int to = open(m.x, m.z);
                    awayX = to >= 0 ? men[to].x - m.x : (m.x > 0 ? 1 : -1) * (4 + 12 * odd(who, clock)); awayZ = to >= 0 ? men[to].z - m.z : 38;
                    float l = dist(awayX, awayZ);
                    awayX /= l; awayZ /= l;
                    if (to >= 0) l = Math.min(l, 24);
                    hardX = (float) Math.sqrt(Ball.GRAV * l / Math.sin(1.4)) * 0.765f * (1 + 0.006f * l); hardY = hardX * 0.842f; foot2 = 1;
                    acts.add(new Act(who, Act.KICK, clock + 26, m.x + awayX * 1.5f, 0.42f, m.z + awayZ * 1.5f, awayX, awayZ, to >= 0 ? 0.7f : 1, 1));
                }
                // The boot goes to where the ball will drop, as well as can be told by now.
                for (int j = acts.size() - 1; j >= 0 && j > acts.size() - 6; j--) { Act a = acts.get(j); if (a.man == who && a.kind == Act.KICK && a.at >= clock) { float on = (a.at - clock) * DT; a.x = m.x + m.vx * on + awayX * 0.42f - awayZ * 0.10f; a.z = m.z + m.vz * on + awayZ * 0.42f + awayX * 0.10f; } }
                m.legs(awayX * 3.4f, awayZ * 3.4f);
                m.face = turn(m.face, (float) Math.atan2(awayX, -awayZ), 6 * DT);
                m.mood = Man.NONE; m.hip *= 0.85f;
                float u = Math.max(0, (clasp - 47) / 14f), px = m.x + awayX * 0.42f - awayZ * 0.10f, pz = m.z + awayZ * 0.42f + awayX * 0.10f;
                m.hand *= u > 0 ? 0.80f : 1; m.handX = px; m.handZ = pz; m.handY = 1.05f;
                ballX += (px - ballX) * 0.5f; ballZ += (pz - ballZ) * 0.5f; ballY = u > 0 ? 1.0f - 0.58f * u * u : ballY + (1.0f - ballY) * 0.4f;
                if (clasp == 61) {
                    held = false; free = true;
                    loose.x = ballX; loose.y = ballY; loose.z = ballZ; loose.vx = awayX * hardX; loose.vz = awayZ * hardX; loose.vy = hardY; loose.turn = loose.rise = loose.roll = 0; loose.in = false;
                    does = CLEAR; toucher = who; touchedAt = clock;
                    java.util.Arrays.fill(stray, false);
                    m.hand = 0;
                    foresee();
                    if (first >= 0 && men[first].ours) stray[first] = true;
                }
            } else if (!diving) {
                m.hand += (1 - m.hand) * 0.2f; m.vx *= 0.9f; m.vz *= 0.9f; m.hip *= 0.85f;
                m.handX += (m.x + (float) Math.sin(m.face) * 0.30f - m.handX) * 0.12f; m.handY += (1.12f - m.handY) * 0.12f; m.handZ += (m.z - (float) Math.cos(m.face) * 0.30f - m.handZ) * 0.12f;
                m.face = turn(m.face, (float) Math.PI, 2.2f * DT);
            }
            if (held && clasp < 35) {
            ballX += (m.handX - ballX) * 0.5f; ballY += (Math.max(Flight.R, m.handY) - ballY) * 0.5f; ballZ += (m.handZ - ballZ) * 0.5f;
            }
        } else {
            float ax = ballX, az = ballZ;
            loose.step(); boolean wood = loose.wood; loose.step(); wood |= loose.wood;
            gone0 |= !loose.in && Ball.out(loose.x, loose.z);
            if (!loose.in && !gone0) for (int k = 0; k < men.length; k++) {
                Man m = men[k];
                if (k == first || k == taker || k == toucher && clock - touchedAt < 24 || m.keeper && diving || k == striker && clock - struck < 20 || !inWay(m, ax, az, loose.x, loose.y, loose.z, 0) || (loose.vx - m.vx) * (loose.x - m.x) + (loose.vz - m.vz) * (loose.z - m.z) >= 0) continue;
                if (m.ours && stray[k] && ends < 0) {
                    // It comes to somebody who was beyond the line when their side last played it, off the keeper or the post: offside all the same.
                    who = k; strayX = stoodX[k]; strayZ = stoodZ[k];
                    result = OFFSIDE; ends = clock + 30;
                }
                forget();
                ballX = loose.x; ballY = loose.y; ballZ = loose.z; bvx = loose.vx; bvy = loose.vy; bvz = loose.vz;
                float dx = ballX - m.x, dz = ballZ - m.z, d = dist(dx, dz);
                acts.add(new Act(k, ballY > 1.55f ? Act.HEAD : Act.BLOCK, clock, ballX, ballY, ballZ, dx / d, dz / d, 0.5f, 1));
                knock(k);
                toucher = k; touchedAt = clock; taker = -1;
                if (result == OFFSIDE) { first = rivalry = -1; break; }
                if (m.ours) restray(k);
                foresee();
                break;
            }
            // Long grass beyond the lines.
            if (Math.abs(loose.x) > 32 && loose.y < 0.16f) { loose.vx *= 0.95f; loose.vz *= 0.95f; }
            ballX = loose.x; ballY = loose.y; ballZ = loose.z;
            if (wood) acts.add(new Act(-1, Act.POST, clock, ballX, ballY, ballZ, 0, 0, 1, 0));
            if (loose.in && result != OFFSIDE) { result = GOAL; spill = false; return true; }
            // Out of play: whoever was after it lets it go, and that is that.
            if (gone0) { if (first >= 0) { forget(); first = -1; } rivalry = -1; if (ends < 0 || ends > clock + 30) ends = clock + 30; }
        }
        float shift = Math.max(-6, Math.min(14, (ballZ - 20) * 0.45f));
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.keeper && diving) { leap(m); continue; }
            if (held && i == who || clasp > 34 && i == toucher && clock - touchedAt < 24) { if (!held) { m.vx *= 0.95f; m.vz *= 0.95f; m.x += m.vx * DT; m.z += m.vz * DT; } continue; }
            m.brace = 0;
            m.mood = m.keeper ? ballZ < 26 && !held ? Man.KEEPER : Man.NONE : Man.NONE;
            if (!held && i == first) { chase(m); pose(m); if (does != KEEP && due - clock < 17) m.face = turn(m.face, (float) Math.atan2(bodyX, -bodyZ), 9 * DT); continue; }
            if (i == toucher && clock - touchedAt < 20 && !m.keeper && m.beaten == 0 && (does == CLEAR || does == PASS || m.ours)) { m.vx *= 0.96f; m.vz *= 0.96f; m.x += m.vx * DT; m.z += m.vz * DT; }
            else if (m.beaten > 0) rival(m, i);
            else if (m.keeper) mind(m);
            else if (!held && i == rivalry && (ends < 0 || !m.ours || odd(i, 51) < 0.6f)) {
                // Goes for it as well, as far as there is any sense in it.
                int t = Math.max(0, Math.min(AHEAD - 1, due - clock + gone)), q = Math.min(AHEAD - 1, gone + Math.max(0, due - clock));
                m.go(wx[Math.min(t, q)], wz[Math.min(t, q)], m.ours ? 7.2f : dSpeed);
            } else drift(m, i, shift);
            pose(m);
            if (ends >= 0 && m.ours) sigh(m, i);
        }
        gone++;
        if (pounce()) return true;
        // A ball that nobody can get to, or that goes to and fro without end, is given up.
        if (!held && first < 0 && ends < 0 && gone > 200) { foresee(); if (first < 0) ends = clock + 30; }
        if (ends < 0 && clock - spiltAt > 1800) ends = clock + 30;
        apart(first);
        if (!held && first >= 0 && clock >= due && played()) return true;
        // Not while it is still on its way into the goal.
        return ends >= 0 && clock >= ends && (held || result == OFFSIDE || !guess.in || first >= 0 || clock > ends + 240);
    }

    /** Whoever is first to it runs so as to be there when it is. */
    private void chase(Man m) {
        int t = Math.min(AHEAD - 1, gone + Math.max(0, due - clock)), left = due - clock;
        float x = wx[t], z = wz[t];
        if (left <= 0) return;
        if (does == CLEAR || does == PASS) {
            float px = x - bodyX * 0.30f + bodyZ * foot2 * 0.13f, pz = z - bodyZ * 0.30f - bodyX * foot2 * 0.13f;
            if (left < 20) m.arrive(px, pz, left * DT, bodyX * 2.6f, bodyZ * 2.6f); else m.meet(px, pz, left * DT);
            return;
        }
        float dx = x - m.x, dz = z - m.z, d = dist(dx, dz), keep = Math.min(d, 0.38f);
        m.meet(x - dx / d * keep, z - dz / d * keep, left * DT);
        if (m.keeper && left < 12) { m.hand += (1 - m.hand) * 0.25f; m.handX = x; m.handY = wy[t]; m.handZ = z; }
    }

    /** The ball is played. True when that settles it. */
    private boolean played() {
        Man m = men[first];
        if (!there(m, ballX, ballY, ballZ)) {
            // They thought they would be there by now. The ball goes its own way until somebody is.
            forget(); foresee();
            return false;
        }
        toucher = first; touchedAt = clock; taker = -1;
        if (does == STOP) { held = true; free = false; who = first; clasp = 0; if (ends < 0) ends = clock + 60; return false; }
        if (m.ours) {
            if (ends >= 0) { loose.vx *= 0.1f; loose.vz *= 0.1f; first = -1; return false; }
            // Back with the attack: on from here.
            spill = false; astray = true;
            holder = who = first; result = RECEIVED;
            bvx = loose.vx; bvz = loose.vz; bvy = Math.max(-1, loose.vy * -0.1f);
            striker = -1; touches++;
            m.route = m.carry = new float[0]; m.give = -1; m.at = m.along = 0;
            for (Man o : men) o.think = 0;
            settle = 1;
            free = false;
            push(m);
            return false;
        }
        java.util.Arrays.fill(stray, false);
        if (does == KEEP) { float v = dist(m.vx, m.vz); loose.vx = m.vx / v * Math.min(2.4f, v) * 0.9f; loose.vz = m.vz / v * Math.min(2.4f, v) * 0.9f + 0.5f; loose.vy = Math.min(0, loose.vy) * 0.2f; loose.y = Math.min(loose.y, 0.9f); }
        else { loose.vx = awayX * hardX; loose.vz = awayZ * hardX; loose.vy = hardY; loose.roll = hardY == 0 ? hardX : 0; }
        loose.turn = loose.rise = 0;
        int was = does;
        foresee();
        if (ends >= 0) { if (first >= 0 && men[first].ours) stray[first] = true; }
        // Too far from goal for another go, or safely with somebody of theirs: that was it.
        else if (first < 0 || !men[first].ours ? was != KEEP || clock - spiltAt > 300 : wz[Math.min(AHEAD - 1, due - clock)] > 42) ends = clock + (was == CLEAR ? 70 : 45);
        return false;
    }

    /** Everybody else: theirs step out and spread, ours fall back, each in their own time and at their own pace. */
    private void drift(Man m, int i, float shift) {
        if (m.ours && clock - touchedAt < 14 + 26 * odd(i, 52)) { m.legs(m.vx * 0.8f, m.vz * 0.8f); return; }
        if (--m.think <= 0) {
            m.think = 24 + (int) (50 * odd(i, clock));
            float a = odd(i, clock + 1) - 0.5f, b = odd(i, clock + 2) - 0.5f;
            if (!m.ours) { m.tx = m.hx * (held || ends >= 0 ? 1.35f : 0.8f) + ballX * 0.15f + a * 5; m.tz = Math.max(3, m.hz + shift + (held ? 9 : 2) + b * 5); }
            else { m.tx = m.x * 0.97f + a * 6; m.tz = Math.max(line() + 0.4f, ends >= 0 ? m.z + 5 + 5 * b : m.z + (ballZ - m.z) * 0.2f + b * 4); }
            float far = dist(m.tx - m.x, m.tz - m.z);
            m.pace = (far > 9 ? 4.8f : far > 4 ? 3.2f : 1.7f) * (0.8f + 0.4f * odd(i, clock + 3));
        }
        m.head();
    }

    private void sigh(Man m, int i) {
        float own = odd(i, 21), since = clock - ends + 60;
        if (since < 60 * odd(i, 24) || dist(m.vx, m.vz) > 3) return;
        m.mood = i == striker && since < 200 ? Man.HANDS_ON_HEAD : own < 0.35f ? Man.HIPS : Man.NONE;
    }

    private int over;
    private int[] seats = new int[0];
    /** Where the scorer goes, and how they feel about it. */
    public float feastX, feastZ;
    private static final int[] JOY = {Man.WINGS, Man.FISTS, Man.SKY, Man.ARMS_UP};

    private int mates() { int n = -1; for (Man m : men) if (m.ours) n++; return n; }

    private void joy(Man m, int k) {
        // A goal nobody of ours struck, off a defender in the scramble perhaps: whoever is nearest leads the way.
        if (striker < 0) { float d = 1e9f; for (int i = 0; i < men.length; i++) if (men[i].ours) { float q = dist(men[i].x - ballX, men[i].z - ballZ); if (q < d) { d = q; striker = i; } } }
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
            if (over < 26 || m.floor > 0) { through(m); return; }
            m.go(feastX, feastZ, 5.8f);
            if (d > 1.5f) { m.mood = JOY[style]; return; }
            m.mood = style % 2 == 0 ? Man.ARMS_UP : Man.FISTS;
        } else if (m.ours) {
            // Everybody to the scorer: half round behind them, an arm's length apart, leaping; then still, as for a photograph.
            if (over < 14 + 40 * odd(k, 31)) { m.legs(m.vx * 0.6f, m.vz * 0.6f); if (over > 10) m.mood = Man.ARMS_UP; return; }
            int seat = seats[k];
            float ox = new float[]{1.12f, -1.12f, 0.55f, -0.55f, 1.65f, -1.65f, 0, 1.15f}[seat % 8], oz = new float[]{0.20f, 0.28f, 1.00f, 1.05f, 0.85f, 0.95f, 1.80f, 1.75f}[seat % 8], d;
            // Not through them: round the side first.
            if (Math.hypot(m.x - s.x, m.z - s.z) > 2.6f) ox *= 1.6f;
            d = dist(s.x + ox - m.x, s.z - oz - m.z);
            m.go(s.x + ox, s.z - oz, 4.7f + 1.4f * odd(k, 32));
            m.mood = d > 0.9f ? Man.ARMS_UP : new int[]{Man.FISTS, Man.CLAP, Man.ARMS_UP, Man.FISTS, Man.CLAP, Man.ARMS_UP, Man.ARMS_UP, Man.CLAP}[seat % 8];
        } else {
            glum(m, k);
        }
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
        if (m.floor > 0) { m.legs(0, 0); return; }
        m.vx += (goX * 2.8f - m.vx) * 0.12f; m.vz += (goZ * 2.8f - m.vz) * 0.12f;
        m.x += m.vx * DT; m.z += m.vz * DT;
    }

    /** Everyone without a part in this touch keeps their run, mark or place. */
    private void others(int busy) {
        look();
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.keeper && diving && clock > leapt) { leap(m); continue; }
            if (i == busy || (settle > 0 || wind > 0) && i == holder) continue;
            m.mood = m.keeper ? Man.KEEPER : m.wall ? Man.WALL : m.ours ? Man.NONE : m.brace > 0 && step * DT > 0.12f ? Man.BRACE : Man.ALERT;
            if (m.brace > 0) m.brace--;
            if (i == rise && step > 0 && step < when) { m.arrive(riseX, riseZ, (when - step) * DT, 0, 0); pose(m); continue; }
            if (m.ours) {
                // Whoever has just played it follows through before doing anything else.
                if (i == striker && clock - struck < 20) through(m); else mate(m, i);
            } else if (m.keeper) mind(m);
            else if (m.wall) {
                // Up as it is struck at goal; and when it goes anywhere else, or is gone, they turn and run.
                int since = touches > 0 ? clock - struck : -1;
                if (since >= 0 && wind == 0) {
                    m.hip = jump(since, kick != null && kick.shot);
                    if (since > (kick != null && kick.shot ? 46 : 10 + 9 * odd(i, 33))) { m.wall = false; m.hip = 0; m.hx = m.x; m.hz = m.z; m.think = 0; }
                }
            } else rival(m, i);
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
        // The wall looks after its side of the goal, and the keeper after the other, where the ball can be seen.
        if (dead && ballZ > 5) { float side = 0; for (Man o : men) if (o.wall) side += o.x - ballX - (0 - ballX) * (ballZ - o.z) / ballZ; if (side != 0) { m.tx = -Math.signum(side) * 0.9f; m.tz = 0.8f; } }
        // Coming out for somebody at a narrow angle opens the goal behind: from there the near post is held.
        float wide = 3.0f + 0.6f * Math.max(0, m.tz - 2.2f);
        m.tx = Math.max(-wide, Math.min(wide, m.tx));
        m.pace = alone ? 5.6f : 4.6f;
        m.head();
    }

    /** How far from their goal line the last man but one of a back line stands, by how far away the ball is: the middle of two real matches, every player followed. */
    private static final float[] BALL = {0, 5, 10, 16, 25, 35, 46, 60}, STANDS = {3.4f, 4.4f, 6.3f, 11, 15.5f, 20.6f, 26.5f, 32};
    public static float stands(float ball) {
        int i = 1;
        while (i < BALL.length - 1 && ball > BALL[i]) i++;
        return STANDS[i - 1] + (STANDS[i] - STANDS[i - 1]) * Math.max(0, Math.min(1, (ball - BALL[i - 1]) / (BALL[i] - BALL[i - 1])));
    }

    /** Where our forwards take the offside line to be: they look along it all the time, but see it move a moment late. That moment is how they are caught. */
    private float seen = Float.NaN;
    private void look() { float l = line(); if (seen != seen) seen = l; seen += (l - seen) * (l < seen ? 0.12f : 0.045f); }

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
            boolean corner = dead && ballZ < 2 && Math.abs(ballX) > 25;
            int free = dead && !(corner && odd(i, 9) < 0.7f) ? -1 : unmarked(m, t);
            m.near = free;
            m.role = dead ? free >= 0 || m.mark >= 0 && m.mark != holder ? FOLLOW : ZONE : nearer == 0 && mine < 20 ? PRESS : nearer == 1 && mine < 9 && gd < 20 ? COVER : free >= 0 || m.mark >= 0 && men[m.mark] != t ? FOLLOW : nearer == 1 && mine < 16 ? COVER : m.mark >= 0 || free >= 0 ? FOLLOW : ZONE;
            m.swayX = (odd(i + 40, clock) - 0.5f) * 2.4f; m.swayZ = (odd(i + 80, clock) - 0.5f) * 1.8f;
        }
        // One line, across the pitch: up when the ball goes back or nobody can play it forward, down when somebody runs at it.
        float unit = stands(t.z) + Math.max(-1.2f, Math.min(1.6f, t.vz * 0.35f));
        float px, pz, top = dSpeed * (m.z > t.z + 0.5f ? 1.22f : 1), vx = 0, vz = 0, own = odd(i, 3);
        switch (m.role) {
            case PRESS: {
                // Straight at them first, then side-on just out of reach, showing them the way they do not want.
                float close = Math.min(1, Math.max(0, (gd - 8) / 14)), gap = Math.min(gd * 0.35f, 1.1f + 0.3f * own + (0.8f + 0.4f * own) * close), side = (own - 0.5f) * 1.3f * close;
                // Somebody is about to shoot: into the way of it.
                if (kick != null && kick.shot && wind > 0) { gap = Math.min(gap, 1.0f); side = 0; }
                px = t.x + gx * gap - gz * side; pz = t.z + gz * gap + gx * side; vx = t.vx; vz = t.vz;
                break;
            }
            case COVER: { float back = Math.min(gd * 0.55f, 5 + 1.5f * own), in = Math.signum(t.x) * Math.min(1.2f, Math.max(0, gd - 10) * 0.12f); px = t.x + gx * back - in; pz = t.z + gz * back; vx = t.vx * 0.6f; vz = t.vz * 0.6f; break; }
            case FOLLOW: {
                Man a = men[m.near >= 0 ? m.near : m.mark];
                float d = dist(a.x, a.z), bx = t.x - a.x, bz = t.z - a.z, bd = dist(bx, bz), near = Math.min(1, d / 22), gap = 0.9f + 1.3f * near;
                px = a.x - a.x / d * gap + bx / bd * (0.4f + 0.7f * near); pz = a.z - a.z / d * gap + bz / bd * (0.4f + 0.7f * near); vx = a.vx; vz = a.vz;
                // Not beyond the others: a runner who goes too early is left to stand offside. Once the ball is on its way there, it is a race.
                if (!(flying && t == a) && pz < unit - 0.6f) { pz = unit - 0.6f; vz = t.vz * 0.4f; }
                break;
            }
            default:
                // The line shuffles across with the ball, drops when it comes and steps up when it goes back.
                px = m.hx * 0.86f + t.x * 0.24f + m.swayX; pz = m.swayZ * 0.5f + (m.deep > 0 ? Math.min(t.z - 2, unit + m.deep) : unit);
                // For a ball lying still everybody has a place, and stays by it.
                if (dead) { px = m.hx + m.swayX * 0.5f; pz = m.hz + m.swayZ * 0.5f; }
                // With the ball out on the wing the others mind the middle, not the wing.
                if (Math.abs(t.x) > 13 && t.z < 28 && !dead) { float most = 7 + 4 * own; px = Math.max(-most, Math.min(most, px)); }
                if (t.z < pz + 2.5f && !dead) pz = Math.max(1.5f, t.z - 2.5f - own);
        }
        // Two never look after the same patch of grass: whoever is not on a man or the ball moves over.
        if (!dead && (m.role == ZONE || m.role == COVER)) for (Man o : men) if (o != m && !o.ours && !o.keeper && !o.wall && o.beaten == 0 && (o.role != m.role || o.x < m.x)) {
            float ax = m.x - o.x, l = dist(ax, m.z - o.z);
            if (l < 2.6f) px += (ax < 0 ? -1 : 1) * (2.6f - l) * 1.4f;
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

    /**
     * Who a rival should look after near their own goal: the most dangerous of the others whom no colleague is closer to. It is somebody
     * free in front of goal who gets hurt, not a gap in a line. -1 if there is nobody.
     */
    private int unmarked(Man m, Man t) {
        int to = -1;
        float most = 1e9f;
        if (dist(t.x, t.z) > 42) return -1;
        for (int i = 0; i < men.length; i++) {
            Man a = men[i];
            if (!a.ours || a == t || a.floor > 0) continue;
            float g = dist(a.x, a.z), mine = threat(m, a);
            if (g > 26 || mine > 10) continue;
            boolean taken = false;
            for (int j = 0; j < men.length && !taken; j++) { Man o = men[j]; if (o == m || o.ours || o.keeper || o.wall || o.beaten > 0 || o.role == PRESS) continue; float d = threat(o, a); taken = d < mine - 0.3f || o.near == i && d < mine + 1.5f; }
            if (taken) continue;
            float v = mine + g * 0.35f - (i == m.near ? 2 : 0);
            if (v < most) { most = v; to = i; }
        }
        return to;
    }

    /** How far a rival is from being between somebody and the goal. */
    private static float threat(Man m, Man t) {
        float d = dist(t.x, t.z);
        return dist(m.x - t.x * (1 - 1.5f / d), m.z - t.z * (1 - 1.5f / d)) + (m.z > t.z + 1 ? 4 : 0);
    }

    /** A team-mate makes the run that was planned; before and after it they look for room where the ball could reach them. */
    private void mate(Man m, int i) {
        if (i == meant && step > 0 && wind == 0 && settle == 0 && !spill && (who < 0 || !men[who].ours) && touches >= 1) {
            // Meant for me, and somebody else may get there first: at least go for it.
            int q = Math.min(Math.max(step, Math.min(when, flight.n - 1)), flight.n - 1);
            m.go(flight.x[q], flight.z[q], RUN);
            return;
        }
        if (i != meant && step > 8 && wind == 0 && settle == 0 && !spill && flight.y[Math.min(step + 10, flight.n - 1)] < 1.9f) {
            // Not mine: out of its way.
            int a = Math.min(step, flight.n - 2), b = Math.min(Math.min(step + 40, Math.max(a + 1, when)), flight.n - 1);
            float ux = flight.x[b] - flight.x[a], uz = flight.z[b] - flight.z[a], l = dist(ux, uz), on = ((m.x - flight.x[a]) * ux + (m.z - flight.z[a]) * uz) / l, by = ((m.x - flight.x[a]) * uz - (m.z - flight.z[a]) * ux) / l;
            if (on > -0.3f && on < l && Math.abs(by) < 0.85f) { float q = by < 0 ? -3.4f : 3.4f; m.legs(m.vx * 0.7f + uz / l * q, m.vz * 0.7f - ux / l * q); return; }
        }
        boolean begun = touches >= m.from && !(i == holder && kick == null);
        // Nobody crowds the one on the ball.
        if (!spill && holder >= 0 && i != holder && i != meant) {
            float ax = m.x - men[holder].x, az = m.z - men[holder].z, l = dist(ax, az);
            if (l < 3 && l > 0.05f) { m.legs(ax / l * 3.6f, az / l * 3.6f); return; }
        }
        // Nobody waits beyond the last defender but one: that is where the ball may not be played to. Runs come from this side of the line
        // and are timed so that whoever makes them goes through it as the ball is struck; until then they hold, check back and go again.
        boolean rebound = kick != null && kick.shot && step > 0 && settle == 0;
        float own = odd(i, 41 + men.length), hold = rebound ? -99 : seen + 0.5f + 1.1f * own;
        if (begun && m.running()) {
            m.think = 0;
            float rx = m.route[m.at * 2], rz = m.route[m.at * 2 + 1], dx = rx - m.x;
            // Steps until the ball can be played.
            float left = wind > 0 ? 0 : settle > 0 && last ? Math.max(0, nudge - WIND) : 60, go = Math.min(1, left / 32), ready = wind > 0 ? 1.2f * Math.min(1, wind / (float) WIND) : 1.2f + (own < 0.25f ? 1 : 2.2f) * go;
            if (!rebound && rz < seen + ready && m.z < seen + ready + 2.5f) {
                float to = seen + ready + (own < 0.25f ? 0.8f * go : 0), in = left < 32 ? own < 0.25f ? -1.5f : -4 : 0;
                m.legs(Math.max(-5, Math.min(5, dx * 1.2f)), Math.max(m.z < seen ? -1 : -6.5f, Math.min(6, in + (to - m.z) * 3.2f)));
            } else m.run();
            return;
        }
        if (--m.think <= 0) {
            m.think = 22 + (int) (24 * odd(i, clock));
            boolean later = m.running();
            // Somebody whose run is still to come stays about where it begins; the others go along with the play.
            float ax = later ? m.hx : m.x, az = later ? m.hz : Math.max(4, m.z + (ballZ < m.z - 4 ? -3.5f : m.z > 9 ? -1 : 0)), best = -1e9f;
            for (int k = 0; k < 7; k++) {
                float a = k * 1.047f + odd(i, clock + 9), l = k == 6 ? 0 : later ? 1.6f : 2.8f, x = Math.max(-30, Math.min(30, ax + (float) Math.sin(a) * l)), z = Math.max(Math.max(3, hold), az + (float) Math.cos(a) * l), room = 9, lane = 5;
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
        if (m.z < hold + 0.3f || m.tz < hold) m.go(m.tx, Math.max(m.tz, hold + 0.4f), m.z < seen ? 6.2f : Math.max(m.pace, 4.2f)); else m.head();
    }

    /** Nobody runs through anybody: bodies ease each other aside, except whoever is about to play the ball. */
    private void apart(int busy) {
        for (int i = 0; i < men.length; i++) for (int j = 0; j < i; j++) {
            Man a = men[i], b = men[j];
            if (a.wall && b.wall || over > 60 && result == GOAL && a.ours && b.ours) continue;
            boolean ha = i == holder, hb = j == holder, swing = wind > 0 && (ha || hb);
            // During the swing it is the ball that is kept clear of, wherever the kicker steps, so that a touch can be judged before it is asked for.
            float dx = (swing && ha ? ballX : a.x) - (swing && hb ? ballX : b.x), dz = (swing && ha ? ballZ : a.z) - (swing && hb ? ballZ : b.z), d2 = dx * dx + dz * dz;
            // Whoever has the ball keeps their way; once it has been played they step aside like anybody else.
            boolean has = step == 0 || wind > 0 || settle > 0 || spill || moving, fa = i == busy || ha && has || a.wall || a.keeper || a.floor > 0, fb = j == busy || hb && has || b.wall || b.keeper || b.floor > 0;
            float ka = fa ? 0 : fb ? 1 : 0.5f, kb = fb ? 0 : fa ? 1 : 0.5f;
            // Two on their way into each other see it coming and step round, since no body can be stopped from one step to the next.
            float ux = (swing && ha ? bvx : a.vx) - (swing && hb ? bvx : b.vx), uz = (swing && ha ? bvz : a.vz) - (swing && hb ? bvz : b.vz), u2 = ux * ux + uz * uz, near = u2 < 0.5f ? 9 : -(dx * ux + dz * uz) / u2;
            if (near > 0.03f && near < 0.7f && d2 > 1e-6f) {
                float mx = dx + ux * near, mz = dz + uz * near, miss = (float) Math.sqrt(mx * mx + mz * mz), clear = 0.72f;
                if (miss < clear) {
                    if (miss < 0.05f) { float u = (float) Math.sqrt(u2), w = (i + j) % 2 == 0 ? 1 : -1; mx = -uz / u * w; mz = ux / u * w; miss = 1; }
                    float push = Math.min(20, 2 * (clear - Math.min(clear, (float) Math.hypot(dx + ux * near, dz + uz * near))) / (near * near)) * DT;
                    mx *= push / miss; mz *= push / miss;
                    if (a.lungeX != 0 || a.lungeZ != 0) { a.lungeX += mx * ka; a.lungeZ += mz * ka; }
                    if (b.lungeX != 0 || b.lungeZ != 0) { b.lungeX -= mx * kb; b.lungeZ -= mz * kb; }
                    a.vx += mx * ka; a.vz += mz * ka; a.x += mx * ka * DT; a.z += mz * ka * DT;
                    b.vx -= mx * kb; b.vz -= mz * kb; b.x -= mx * kb * DT; b.z -= mz * kb * DT;
                }
            }
            // Somebody lying down takes up more room.
            float room = a.floor > 0 || b.floor > 0 ? 1.35f : 0.85f;
            if (d2 > room * room || d2 < 1e-6f) continue;
            float d = (float) Math.sqrt(d2), p = (room - d) * (d < 0.55f ? 0.5f : 0.22f) / d;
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
            else {
                float vx = bx - ballX, vz = bz - ballZ, v = dist(vx, vz) + 1e-3f;
                boolean high = false;
                for (int t = step; t < w && !high; t += 3) high = flight.y[t] > 0.8f;
                if (m.ours && !slides && by < 0.75f && high && v > 2 && (m.x - ballX) * vx + (m.z - ballZ) * vz > -0.2f * v && Math.abs((m.x - ballX) * -vz + (m.z - ballZ) * vx) < 1.2f * v) {
                    // One that drops from behind is let past the shoulder: they run beside its way, not under it.
                    float to = (m.x - bx) * -vz + (m.z - bz) * vx < 0 ? -0.50f : 0.50f;
                    m.meet(bx - vz / v * to - vx / v * 0.12f, bz + vx / v * to - vz / v * 0.12f, left * DT);
                } else m.meet(bx - dx / d * keep, bz - dz / d * keep, left * DT);
            }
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
        if (!m.keeper && m.mood != Man.LEAP && !m.wall) { m.hip *= 0.85f; m.roll *= 0.85f; }
        if (m.floor > 0) return;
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
