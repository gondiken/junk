package kickabout.sim;

import java.util.ArrayList;
import java.util.List;

import kickabout.Rng;
import kickabout.U;
import kickabout.data.Club;

import static kickabout.sim.Pitch.*;

/** A whole match: rules, physics, control and scoring. Runs at a fixed 120 steps a second and knows nothing about drawing. */
public final class Match {
    public static final float DT = 1 / 120f;

    /** Phases. */
    public static final int PLAY = 0, DEAD = 1, RESTART = 2, GOAL = 3, HALFTIME = 4, FULLTIME = 5, PENALTY = 6;
    /** Restart kinds. */
    public static final int KICKOFF = 0, THROW = 1, CORNER = 2, GOALKICK = 3, FREEKICK = 4, SPOTKICK = 5;
    /** Event kinds. */
    public static final int E_KICK = 1, E_SHOT = 2, E_BOUNCE = 3, E_POST = 4, E_NET = 5, E_SAVE = 6, E_GOAL = 7, E_WHISTLE = 8,
        E_WHISTLE_END = 9, E_TACKLE = 10, E_CARD = 11, E_CUT = 12, E_MISS = 13, E_SWITCH = 14, E_FOUL = 15, E_CATCH = 16, E_NEAR = 17, E_HOP = 18;

    public static final class Event {
        public int kind, side;
        public float v;
        public Player p;
    }

    public static final class Goal {
        public int side, minute;
        public String name;
        public boolean own, pen;
        /** Why it went in (see Watch), how many seconds earlier that was decided, and whom to look at. */
        public int why = Watch.SPOT;
        public float before;
        public Player look;
    }

    public final MatchConfig cfg;
    public final Team[] teams = new Team[2];
    public final Ball ball = new Ball();
    public final Rng rng;
    public final List<Event> events = new ArrayList<Event>();
    public final List<Goal> goals = new ArrayList<Goal>();
    final Brain brain;
    public final Watch watch = new Watch(this);
    /** One of the coach's lessons, or null in a real match. */
    public Drill drill;

    public int phase, restart, restartSide;
    public float phaseT;
    public Player owner, taker, controlled, scorer;
    /** Intended receiver of the ball in flight. */
    public Player receiver;
    Player lastTouch, lastKicker;
    public int lastSide;
    /** Match clock in real seconds of play. */
    public float clock;
    /** 0 first half, 1 second half, 2 golden goal, 3 shootout. */
    public int period;
    public boolean goldenGoal;
    float sinceKick = 9, sinceOwner, switchCd, restartX, restartZ, addedT;
    boolean shotLive, shotCounted;
    int shotSide;
    private int kickoffSide, firstKickoff;
    private int deadNext;

    /** Penalties. aim is -1..1 across the goal, aimY 0..1 up. */
    public final List<Boolean>[] pens;
    public float penAim, penAimY, penPower;
    public boolean penCharging, penStruck;
    /** Goal end used for the current penalty. */
    public float penEnd = 1;
    public Player penTaker, penKeeper;
    private float penKick, penDiveZ, penDiveY, penWait;
    private boolean penDone;

    /** Hold-to-power value for the person's current shot or lofted pass, 0..1, or -1. */
    public float charge = -1;
    public boolean chargeShot;

    @SuppressWarnings("unchecked")
    public Match(MatchConfig cfg) {
        this.cfg = cfg;
        rng = new Rng(cfg.seed);
        Club h = cfg.home, a = cfg.away;
        if (Club.clash(h, a)) {
            if (cfg.human == 1) h = h.inAwayKit(a.shirt); else a = a.inAwayKit(h.shirt);
        }
        for (int s = 0; s < 2; s++) {
            Skill sk = cfg.human >= 0 && s == cfg.human ? Skill.MATES : cfg.grade >= 0 ? Skill.at(cfg.grade) : Skill.LEVELS[cfg.level];
            teams[s] = new Team(s, s == 0 ? h : a, sk);
            teams[s].human = s == cfg.human;
        }
        pens = new List[]{new ArrayList<Boolean>(), new ArrayList<Boolean>()};
        brain = new Brain(this);
        if (cfg.practice) for (Player p : teams[1].p) if (!p.keeper()) p.off = true;
        // The person always has the first touch of a match; the other side starts the second half.
        int toss = rng.i(2);
        firstKickoff = kickoffSide = cfg.practice ? 0 : cfg.human >= 0 ? cfg.human : toss;
        if (cfg.drill >= 0) {
            drill = new Drill(this, cfg.drill);
            drill.begin();
        } else if (cfg.shootoutOnly) {
            period = 3;
            place(KICKOFF, 0, 0, 0);
            startPenalty(kickoffSide, true);
        } else {
            place(KICKOFF, kickoffSide, 0, 0);
            snap();
            phase = RESTART;
        }
    }

    // ---------------------------------------------------------------- helpers

    public Team human() { return cfg.human >= 0 ? teams[cfg.human] : null; }
    Team other(Team t) { return teams[1 - t.side]; }
    Team team(Player p) { return teams[p.side]; }

    void emit(int kind, int side, float v, Player p) {
        Event e = new Event();
        e.kind = kind; e.side = side; e.v = v; e.p = p;
        events.add(e);
    }

    /** Whether the person's side has the ball, or it is on its way to them. Decides what the buttons mean. */
    public boolean attacking() {
        if (cfg.human < 0) return false;
        if (phase == RESTART || phase == DEAD) return restartSide == cfg.human;
        if (owner != null) return owner.side == cfg.human;
        if (receiver != null) return receiver.side == cfg.human;
        return lastSide == cfg.human;
    }

    /** How far out a shot is still worth pointing at the goal for. */
    public static final float SHOT_RANGE = 27;
    private float kickoffRun;
    private int ticks;
    /** Steps taken since the match began. */
    public int ticks() { return ticks; }

    public boolean isPens() { return phase == PENALTY; }
    public boolean over() { return phase == FULLTIME; }

    /** Displayed minute. */
    public int minute() {
        float half = cfg.length / 2;
        if (period == 0) return (int) Math.min(45, clock / half * 45);
        if (period == 1) return (int) Math.min(90, 45 + clock / half * 45);
        return (int) Math.min(120, 90 + clock / (half * 2 / 3) * 30);
    }

    public float half() { return period == 2 ? cfg.length / 3 : cfg.length / 2; }

    /** Side that won, counting penalties, or -1 for a draw. */
    public int winner() {
        if (teams[0].score != teams[1].score) return teams[0].score > teams[1].score ? 0 : 1;
        int a = penScore(0), b = penScore(1);
        return a == b ? -1 : a > b ? 0 : 1;
    }

    public int penScore(int s) { int n = 0; for (Boolean b : pens[s]) if (b) n++; return n; }

    Player nearest(Team t, float x, float z, boolean keeper) {
        Player best = null;
        float bd = 1e9f;
        for (Player p : t.p) {
            if (p.off || (p.keeper() && !keeper)) continue;
            float d = U.dist(p.x, p.z, x, z);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    float nearestDist(Team t, float x, float z) {
        Player p = nearest(t, x, z, true);
        return p == null ? 99 : U.dist(p.x, p.z, x, z);
    }

    boolean inBox(float x, float z, float dirOfDefence) {
        return x * -dirOfDefence > HL - BOX_D && Math.abs(z) < BOX_W && Math.abs(x) < HL + 0.5f;
    }

    // ---------------------------------------------------------------- main step

    /** Advance one fixed step. pad may be null when nobody is playing. */
    public void step(Pad pad) {
        play(pad);
        if (drill != null) drill.judge(DT);
    }

    private void play(Pad pad) {
        float dt = DT;
        ticks++;
        phaseT += dt;
        watch.step(dt);
        switchCd -= dt;
        sinceKick += dt;
        charge = -1;
        if (pad != null) pad.begin(drill != null ? dt / drill.slow() : dt);
        switch (phase) {
            case PENALTY: stepPenalty(pad, dt); return;
            case FULLTIME: case HALFTIME: idleAll(dt); return;
            case GOAL:
                ball.step(dt);
                ballEvents();
                celebrate(dt);
                if (phaseT > 3.2f && drill == null) endGoal();
                return;
            case DEAD:
                ball.step(dt);
                ballEvents();
                brain.think(dt);
                moveAll(null, dt);
                if (phaseT > deadLen() && drill == null) beginRestart();
                return;
            case RESTART: stepRestart(pad, dt); return;
            default: stepPlay(pad, dt);
        }
    }

    private float deadLen() { return restart == FREEKICK || restart == SPOTKICK ? 1.5f : restart == THROW ? 0.55f : 1.0f; }

    private void stepPlay(Pad pad, float dt) {
        if (!cfg.practice) clock += dt;
        sinceOwner = owner != null ? 0 : sinceOwner + dt;
        brain.think(dt);
        pickControlled(pad);
        if (pad != null) control(pad, dt);
        moveAll(pad, dt);
        moveBall(dt);
        if (phase != PLAY) return;
        contacts(dt);
        if (phase != PLAY) return;
        if (owner != null) teams[owner.side].possession += dt;
        else teams[lastSide].possession += dt;
        checkOut();
        if (phase != PLAY) return;
        checkClock(dt);
    }

    private void checkClock(float dt) {
        if (cfg.practice || clock < half()) return;
        addedT += dt;
        boolean danger = Math.abs(ball.x) > HL - 15 || shotLive;
        if (danger && addedT < 5) return;
        addedT = 0;
        if (period == 0) {
            emit(E_WHISTLE, -1, 1, null);
            setPhase(HALFTIME);
        } else if (period == 1) {
            if (cfg.knockout && teams[0].score == teams[1].score) {
                emit(E_WHISTLE, -1, 1, null);
                setPhase(HALFTIME);
            } else finish();
        } else {
            emit(E_WHISTLE, -1, 1, null);
            setPhase(HALFTIME);
        }
        owner = null;
    }

    private void finish() {
        emit(E_WHISTLE_END, -1, 1, null);
        owner = null;
        int w = winner();
        for (Team t : teams) for (Player p : t.p) if (!p.off) p.set(w < 0 ? Player.NORMAL : t.side == w ? Player.CELEBRATE : Player.SAD, 0);
        setPhase(FULLTIME);
    }

    /** Leave the break screen and start whatever comes next. */
    public void resume() {
        if (phase != HALFTIME) return;
        clock = 0;
        period++;
        emit(E_CUT, -1, 0, null);
        if (period == 3) {
            startPenalty(rng.i(2), true);
            return;
        }
        goldenGoal = period == 2;
        kickoffSide = period == 1 ? 1 - firstKickoff : rng.i(2);
        place(KICKOFF, kickoffSide, 0, 0);
        snap();
        setPhase(RESTART);
    }

    /** Stop a watched or abandoned match where it stands. */
    public void abandon() { if (phase != FULLTIME) finish(); }

    void setPhase(int p) { phase = p; phaseT = 0; }

    // ---------------------------------------------------------------- controlled player

    private void pickControlled(Pad pad) {
        Team t = human();
        if (t == null) { controlled = null; return; }
        if (controlled != null && controlled.off) controlled = null;
        if (owner != null && owner.side == t.side) { controlled = owner; return; }
        if (receiver != null && receiver.side == t.side && !receiver.off && owner == null) { controlled = receiver; return; }
        if (controlled == null) controlled = bestDefender(t, null);
        if (!cfg.autoSwitch || switchCd > 0 || pad == null) return;
        if (controlled.state == Player.SLIDE) return;
        Player b = bestDefender(t, null);
        if (b == null || b == controlled) return;
        float mine = defendScore(controlled), his = defendScore(b);
        // Only move the person when it clearly helps, so control never flickers.
        float margin = pad.mag() > 0.2f ? 5.5f : 2.5f;
        if (his + margin < mine) {
            controlled = b;
            switchCd = 1.0f;
            emit(E_SWITCH, t.side, 0, b);
        }
    }

    private float defendScore(Player p) {
        Team t = team(p);
        float bx = ball.x + ball.vx * 0.35f, bz = ball.z + ball.vz * 0.35f;
        float d = U.dist(p.x, p.z, bx, bz);
        float ahead = (p.x - bx) * t.dir;
        if (ahead > 0) d += ahead * 0.8f;
        if (p.keeper()) d += 30;
        if (p.state == Player.FALL || p.state == Player.SLIDE) d += 6;
        return d;
    }

    private Player bestDefender(Team t, Player not) {
        Player best = null;
        float bd = 1e9f;
        for (Player p : t.p) {
            if (p.off || p == not || p.keeper()) continue;
            float d = defendScore(p);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    private void control(Pad pad, float dt) {
        Team t = human();
        Player c = controlled;
        if (t == null || c == null) return;
        boolean att = attacking();
        if (!att) {
            if (pad.passDown) {
                Player b = bestDefender(t, c);
                if (b != null) { controlled = b; switchCd = 1.6f; emit(E_SWITCH, t.side, 1, b); }
                pad.passAgo = 9;
            }
            if (pad.shootDown && c.free() && !c.keeper()) slide(c, pad);
            // A press that began while defending must not turn into a shot when the ball is won.
            pad.shootAgo = 9; pad.passAgo = 9; pad.shootT = Math.min(pad.shootT, 0.0f); pad.passT = Math.min(pad.passT, 0.0f);
            return;
        }
        boolean mine = owner == c;
        if (pad.shoot) { charge = U.clamp(pad.shootT / 0.75f, 0, 1); chargeShot = true; }
        else if (pad.pass && pad.passT > 0.18f) { charge = U.clamp((pad.passT - 0.18f) / 0.5f, 0, 1); chargeShot = false; }
        if (!mine) return;
        if (c.state == Player.HOLD) {
            if (pad.passUp || (pad.pass && pad.passT > 0.68f)) { keeperPass(c, pad.mx, pad.mz, true); used(pad); }
            else if (pad.shootUp || (pad.shoot && pad.shootT > 0.75f)) { punt(c, pad.mx, pad.mz); used(pad); }
            return;
        }
        if (!c.free()) return;
        boolean first = c.holdTime < 0.12f;
        if (pad.shootUp || pad.shootT >= 0.95f && pad.shoot || (first && pad.shootAgo < 0.45f)) {
            float hold = pad.shoot ? pad.shootT : pad.shootHeld;
            humanShot(c, pad, U.clamp(hold / 0.75f, 0, 1), first);
            used(pad);
        } else if (pad.passUp || pad.passT > 0.68f && pad.pass || (first && pad.passAgo < 0.4f)) {
            float hold = pad.pass ? pad.passT : pad.passHeld;
            humanPass(c, pad, hold);
            used(pad);
        }
    }

    private void used(Pad pad) {
        pad.passAgo = pad.shootAgo = 9;
        pad.passT = pad.shootT = -99;
        charge = -1;
    }

    // ---------------------------------------------------------------- kicking

    void strike(Player p, float vx, float vy, float vz, float curl, float power) {
        owner = null;
        ball.vx = vx; ball.vy = U.clamp(vy, -14, 21); ball.vz = vz; ball.curl = curl;
        if (ball.y < BALL_R) ball.y = BALL_R;
        p.noTouch = 0.32f;
        p.heading = U.atan2(vz, vx);
        p.power = power;
        if (p.state != Player.THROW && p.state != Player.HEADER) p.set(Player.KICK, 0.34f);
        lastTouch = lastKicker = p;
        lastSide = p.side;
        sinceKick = 0;
        shotLive = false; passing = false;
        receiver = null;
        emit(E_KICK, p.side, power, p);
        for (Player q : teams[1 - p.side].p) q.react = -1;
    }

    /** Ground (or driven) pass to a point, for a chosen receiver. */
    void pass(Player p, Player to, float tx, float tz, float arrive) {
        float d = U.dist(ball.x, ball.z, tx, tz);
        Skill sk = team(p).skill;
        float v = Math.min(Ball.groundSpeed(d, arrive), 25);
        float err = (0.050f - p.info.passing * 0.00042f) * (p == controlled ? 0.5f : sk.error);
        float a = U.atan2(tz - ball.z, tx - ball.x) + rng.gauss() * err;
        v *= 1 + rng.gauss() * err;
        strike(p, U.cos(a) * v, d > 14 ? 0.9f : 0.2f, U.sin(a) * v, 0, U.clamp(v / 26, 0.2f, 0.7f));
        receiver = to;
        teams[p.side].passes++;
        watch.passed(p, false); passing = true;
        if (drill != null) drill.kicked(p, true, false);
    }

    void loft(Player p, Player to, float tx, float tz, float low) {
        float d = Math.max(3, U.dist(ball.x, ball.z, tx, tz));
        Skill sk = team(p).skill;
        float err = (0.060f - p.info.passing * 0.00048f) * sk.error;
        float T = (0.62f + d * 0.026f) * (1 - low * 0.22f);
        float a = U.atan2(tz - ball.z, tx - ball.x) + rng.gauss() * err;
        float v = d / T * (1 + Ball.DRAG_AIR * T * 0.5f) * (1 + rng.gauss() * err);
        float vy = 0.5f * GRAVITY * T + (0.9f - ball.y) / T;
        strike(p, U.cos(a) * v, vy, U.sin(a) * v, 0, 0.75f);
        receiver = to;
        teams[p.side].passes++;
        watch.passed(p, true); passing = true;
        if (drill != null) drill.kicked(p, true, true);
    }

    /** aim is -1..1 across the goal (world z), power 0..1. */
    void shoot(Player p, float aim, float power, float errScale) {
        Team t = team(p);
        float gx = t.dir * HL;
        float d = U.dist(ball.x, ball.z, gx, aim * GW * 0.84f);
        float press = nearestDist(other(t), p.x, p.z) < 1.4f ? 0.02f : 0;
        float err = (0.074f - p.info.shooting * 0.00052f + press) * t.skill.error * errScale;
        float speed = 16.5f + power * 10.5f + p.info.shooting * 0.045f;
        float ty = 0.25f + (float) Math.pow(power, 1.7f) * 2.35f + rng.gauss() * err * d * 0.38f;
        if (ty < 0.15f) ty = 0.15f;
        float tz = aim * GW * 0.84f;
        // From a step out the sums would ask for an impossible lift, so assume a little distance.
        float T = Math.max(0.16f, d / speed);
        // A gentle bend towards the chosen side; aim is corrected so the ball still ends up where intended.
        float curl = Math.abs(ball.z) > 3 || Math.abs(aim) > 0.5f ? aim * t.dir * 0.22f : 0;
        float a = U.atan2(tz - ball.z, gx - ball.x) + rng.gauss() * err + curl * T * 0.5f;
        float vy = (ty - ball.y) / T + 0.5f * GRAVITY * T;
        strike(p, U.cos(a) * speed, vy, U.sin(a) * speed, curl, 0.6f + power * 0.4f);
        startShot(p);
    }

    private void startShot(Player p) {
        shotLive = true;
        shotCounted = false;
        shotSide = p.side;
        teams[p.side].shots++;
        emit(E_SHOT, p.side, ball.speed(), p);
        watch.shot(p);
    }

    private void humanShot(Player c, Pad pad, float power, boolean first) {
        Team t = team(c);
        float gx = t.dir * HL;
        float d = U.dist(c.x, c.z, gx, 0);
        float m = pad.mag();
        // Stick clearly away from goal and a long way out: hoof it where they point.
        if (m > 0.4f && pad.mx * t.dir < -0.35f && d > 16) {
            float s = 12 + power * 13;
            strike(c, pad.mx / m * s, 3 + power * 5, pad.mz / m * s, 0, power);
            return;
        }
        shoot(c, humanAim(c, pad), U.clamp(0.12f + power * 0.92f, 0, 1.04f), first ? 1.15f : 0.8f);
    }

    /** Up and down on the stick picks the far or near corner; no direction picks the open side. */
    private float humanAim(Player c, Pad pad) {
        Team t = team(c);
        if (Math.abs(pad.mz) > 0.18f) return Math.signum(pad.mz) * U.clamp(0.45f + Math.abs(pad.mz) * 0.6f, 0, 0.98f);
        Player k = other(t).p[0];
        return (k.z > ball.z * 0.15f ? -1 : 1) * 0.6f;
    }

    /** Seconds by which a ball along the grass from the carrier to a point beats every opponent to the line; below zero it is cut out. */
    public float lane(Player from, float x, float z) { return brain.lane(from.side, ball.x, ball.z, x, z, 14); }

    /** Distance to the nearest opponent. */
    public float space(Player p) { return nearestDist(teams[1 - p.side], p.x, p.z); }

    /** The carrier's last touch has run away from the feet: the moment to slide. Happens to anyone running flat out. */
    public boolean loose() { return owner != null && owner.state != Player.HOLD && U.dist(owner.x, owner.z, ball.x, ball.z) > LOOSE; }
    private static final float LOOSE = 0.95f, GUARDED = 0.1f;

    /** A team-mate with room to turn and nobody on the way: the pass that is safe. */
    public static final float FREE_ROOM = 3.2f;
    public boolean open(Player from, Player q) { return space(q) > FREE_ROOM && lane(from, q.x + q.vx * 0.4f, q.z + q.vz * 0.4f) > 0.02f; }

    /** Who would probably cut out a low pass from the ball to x, z: cutAt says how far along, 0 to 1. Null when the way is clear. */
    public Player cutter(Player from, float x, float z) {
        float dx = x - ball.x, dz = z - ball.z, len = U.len(dx, dz);
        if (len < 0.5f) return null;
        dx /= len; dz /= len;
        Player who = null;
        float at = 1e9f;
        for (Player o : teams[1 - from.side].p) {
            if (o.off || o.state == Player.FALL) continue;
            float rx = o.x + o.vx * 0.15f - ball.x, rz = o.z + o.vz * 0.15f - ball.z, s = rx * dx + rz * dz;
            if (s < -0.5f || s > len + 1) continue;
            float s0 = U.clamp(s, 0.6f, len), perp = U.dist(rx, rz, dx * s0, dz * s0);
            if ((perp - 0.8f) / 6.8f + 0.06f - s0 / 14 < CUT && s0 < at) { at = s0; who = o; }
        }
        cutAt = who == null ? 1 : at / len;
        return who;
    }
    public float cutAt = 1;
    /** Set by CutTest: of the passes shown as cut out about seven in ten are lost, of the others two in ten. */
    private static final float CUT = -0.05f;

    /** Who a pass would go to now: whoever the stick points at, or with the stick at rest whoever is easiest to find. */
    public Player meant(Player c, Pad pad, float reach, boolean high) {
        float m = pad.mag(), h = m > 0.2f ? U.atan2(pad.mz, pad.mx) : c.heading;
        Player to = aimMate(c, U.cos(h), U.sin(h), reach, high);
        if (to != null || m > 0.2f) return to;
        float bd = 1e9f;
        for (int i = 1; i < 8; i++) {
            Player q = aimMate(c, U.cos(h + i * U.PI / 4), U.sin(h + i * U.PI / 4), reach, high);
            if (q != null && !q.keeper() && U.dist(q.x, q.z, c.x, c.z) < bd) { bd = U.dist(q.x, q.z, c.x, c.z); to = q; }
        }
        return to;
    }

    /** Where the ball would cross the line if it were shot now: world z and height. False when no shot is on. */
    public boolean aimShot(Pad pad, float[] out) {
        Player c = controlled;
        if (c == null || pad == null || !(owner == c && c.state != Player.HOLD || phase == RESTART && taker == c && restart == FREEKICK)) return false;
        float dir = team(c).dir;
        if (U.dist(c.x, c.z, dir * HL, 0) > SHOT_RANGE || pad.mag() > 0.4f && pad.mx / pad.mag() * dir < -0.35f && U.dist(c.x, c.z, dir * HL, 0) > 16) return false;
        float power = U.clamp(0.12f + (chargeShot ? Math.max(0, charge) : 0) * 0.92f, 0, 1.04f);
        out[0] = humanAim(c, pad) * GW * 0.84f; out[1] = 0.25f + (float) Math.pow(power, 1.7f) * 2.35f;
        return true;
    }

    /** Who the switch button would give the person next. */
    public Player nextDefender() { return cfg.human < 0 || controlled == null ? null : bestDefender(human(), controlled); }

    /** Where a penalty dive would go with the stick held like this: world z and height. */
    public void aimDive(Pad pad, float[] out) {
        float sx = pad.mx, sy = -pad.mz;
        boolean side = Math.abs(sx) >= 0.28f;
        out[0] = side ? penRight() * U.clamp(sx, -1, 1) * GW * 0.85f : 0; out[1] = U.clamp(side ? 0.95f + sy * 1.1f : 1.1f + sy, 0.35f, 2.0f);
    }

    private void humanPass(Player c, Pad pad, float hold) {
        boolean high = hold > 0.24f;
        float m = pad.mag();
        float dx = m > 0.2f ? pad.mx / m : U.cos(c.heading), dz = m > 0.2f ? pad.mz / m : U.sin(c.heading);
        float reach = high ? 14 + U.clamp((hold - 0.2f) / 0.48f, 0, 1) * 24 : 13;
        Player to = meant(c, pad, reach, high);
        if (to == null) {
            float d = high ? reach : 12;
            float px = U.clamp(c.x + dx * d, -HL + 1, HL - 1), pz = U.clamp(c.z + dz * d, -HW + 1, HW - 1);
            Player n = null;
            float bd = 14;
            for (Player q : team(c).p) if (q != c && !q.off && U.dist(q.x, q.z, px, pz) < bd) { bd = U.dist(q.x, q.z, px, pz); n = q; }
            if (high) loft(c, n, px, pz, 0); else pass(c, n, px, pz, 3);
            return;
        }
        passTo(c, to, high, 1);
    }

    /** Pass to a team-mate, leading them into space. */
    void passTo(Player c, Player to, boolean high, float lead) {
        float d = U.dist(c.x, c.z, to.x, to.z);
        float T = high ? 0.62f + d * 0.026f : Math.min(Ball.groundTime(Ball.groundSpeed(d, 6.5f), d), 2.2f);
        float l = T * 0.85f * lead;
        float tx = to.x + to.vx * l, tz = to.z + to.vz * l;
        float run = U.len(to.vx, to.vz);
        if (run > 4 && to.vx * team(c).dir > 2) tx += team(c).dir * 1.0f * lead;
        tx = U.clamp(tx, -HL + 1.5f, HL - 1.5f);
        tz = U.clamp(tz, -HW + 1.2f, HW - 1.2f);
        if (high) loft(c, to, tx, tz, 0); else pass(c, to, tx, tz, 6.5f);
    }

    /** The team-mate the person most likely means, given where the stick points. */
    public Player aimMate(Player c, float dx, float dz, float reach, boolean high) {
        Player best = null;
        float bs = 0.0f;
        for (Player q : team(c).p) {
            if (q == c || q.off) continue;
            float ex = q.x + q.vx * 0.4f - c.x, ez = q.z + q.vz * 0.4f - c.z;
            float d = U.len(ex, ez);
            if (d < 2.2f || d > (high ? 44 : 34)) continue;
            float cos = (ex * dx + ez * dz) / d;
            if (cos < 0.72f) continue;
            float s = (cos - 0.72f) / 0.28f * 1.5f + 0.4f - Math.abs(d - reach) / (high ? 14f : 34f);
            if (!high) s += 0.55f * U.clamp(brain.lane(c.side, c.x, c.z, q.x, q.z, 15) * 3f, -1, 0.6f);
            if (q.keeper()) s -= 0.7f;
            if (s > bs) { bs = s; best = q; }
        }
        return best;
    }

    void keeperPass(Player k, float mx, float mz, boolean human) {
        Player to = null;
        float m = U.len(mx, mz);
        if (m > 0.25f) to = aimMate(k, mx / m, mz / m, 14, false);
        if (to == null) {
            float bs = -99;
            for (Player q : team(k).p) {
                if (q == k || q.off) continue;
                float d = U.dist(q.x, q.z, k.x, k.z);
                if (d < 4 || d > 26) continue;
                float s = Math.min(nearestDist(other(team(k)), q.x, q.z), 8) + 3 * U.clamp(brain.lane(k.side, k.x, k.z, q.x, q.z, 14), -1, 1) - d * 0.12f;
                if (s > bs) { bs = s; to = q; }
            }
        }
        if (to == null) { punt(k, mx, mz); return; }
        k.set(Player.THROW, 0.4f);
        ball.set(k.x + team(k).dir * 0.5f, 1.2f, k.z);
        float d = U.dist(k.x, k.z, to.x, to.z);
        if (d > 15) loft(k, to, to.x + to.vx * 0.6f, to.z + to.vz * 0.6f, 0.4f);
        else pass(k, to, to.x + to.vx * 0.4f, to.z + to.vz * 0.4f, 6);
        k.heading = U.atan2(to.z - k.z, to.x - k.x);
    }

    void punt(Player k, float mx, float mz) {
        Team t = team(k);
        float tx = k.x + t.dir * rng.range(34, 42), tz = U.clamp(mz * 18 + rng.range(-5, 5), -HW + 4, HW - 4);
        Player to = nearest(t, tx, tz, false);
        ball.set(k.x + t.dir * 0.6f, 0.7f, k.z);
        k.set(Player.KICK, 0.34f);
        if (to != null && U.dist(to.x, to.z, tx, tz) < 12) { tx = U.lerp(tx, to.x, 0.6f); tz = U.lerp(tz, to.z, 0.6f); }
        loft(k, to, tx, tz, 0);
        ball.vy *= 1.08f;
        t.passes--;
    }

    void slide(Player p, Pad pad) {
        float a = p.heading;
        if (pad != null && pad.mag() > 0.25f) a = U.atan2(pad.mz, pad.mx);
        // Help the slide find the ball when it is roughly the right way.
        float ta = U.atan2(ball.z + ball.vz * 0.18f - p.z, ball.x + ball.vx * 0.18f - p.x);
        if (Math.abs(U.wrap(ta - a)) < 0.9f && U.dist(p.x, p.z, ball.x, ball.z) < 6) a = U.wrap(a + U.wrap(ta - a) * 0.75f);
        p.heading = a;
        float s = 10.2f * cfg.tempo;
        p.vx = U.cos(a) * s; p.vz = U.sin(a) * s;
        p.slideHit = false;
        p.slideOn = owner == null || loose();
        watch.slid(p);
        p.set(Player.SLIDE, 0.85f);
    }

    // ---------------------------------------------------------------- movement

    private void moveAll(Pad pad, float dt) {
        for (Team t : teams) for (Player p : t.p) {
            if (p.off) continue;
            timers(p, dt);
            move(p, pad, dt);
        }
        separate();
    }

    private void timers(Player p, float dt) {
        p.t += dt;
        p.noTouch -= dt; p.tackleCd -= dt; p.slow -= dt;
        if (p.dur > 0 && p.t >= p.dur) {
            boolean dived = p.state == Player.DIVE;
            p.set(Player.NORMAL, 0);
            p.y = 0;
            if (dived) p.slow = 0.25f;
        }
        if (owner == p) p.holdTime += dt; else p.holdTime = 0;
    }

    private void move(Player p, Pad pad, float dt) {
        Skill sk = team(p).skill;
        float max = p.runSpeed() * sk.speed * cfg.tempo;
        if (drill != null) max = 6.5f * drill.pace(p);
        float dx = 0, dz = 0, k = 9;
        p.sprinting = false;
        switch (p.state) {
            case Player.SLIDE: {
                float f = p.t < 0.42f ? 0.8f : 7f;
                p.vx *= 1 - f * dt; p.vz *= 1 - f * dt;
                integrate(p, dt);
                return;
            }
            case Player.FALL:
                p.vx *= 1 - 5 * dt; p.vz *= 1 - 5 * dt;
                integrate(p, dt);
                return;
            case Player.DIVE: {
                float f = p.t < 0.45f ? 0.6f : 8f;
                p.vz *= 1 - f * dt; p.vx *= 1 - 6 * dt;
                p.y = p.t < 0.62f ? Math.max(0, p.diveV * p.t - 0.5f * GRAVITY * p.t * p.t) : 0;
                integrate(p, dt);
                return;
            }
            case Player.HEADER:
                p.y = Math.max(0, 3.6f * p.t - 0.5f * GRAVITY * p.t * p.t * 0.95f);
                p.vx *= 1 - 1.5f * dt; p.vz *= 1 - 1.5f * dt;
                integrate(p, dt);
                return;
            case Player.THROW_READY: case Player.THROW:
                p.vx = p.vz = 0;
                return;
            default:
        }
        boolean user = pad != null && p == controlled && phase == PLAY;
        if (user && (pad.mag() > 0.12f || (owner == p && p.state != Player.HOLD))) {
            float m = Math.min(1, pad.mag());
            if (m > 0.12f) {
                float f = m > 0.7f ? 1 : 0.35f + 0.65f * m / 0.7f;
                dx = pad.mx / pad.mag() * max * f; dz = pad.mz / pad.mag() * max * f;
                if (pad.sprint && p.energy > 0.02f) { dx *= 1.3f; dz *= 1.3f; p.sprinting = true; }
            }
            k = 13;
            if (owner == null && receiver == p) {
                // Help the receiver meet the ball: the stick bends the run rather than losing the pass.
                float ex = p.tx - p.x, ez = p.tz - p.z, d = U.len(ex, ez);
                if (d > 0.3f) {
                    float s = Math.min(max * 1.15f, d * 5);
                    dx = U.lerp(dx, ex / d * s, 0.72f); dz = U.lerp(dz, ez / d * s, 0.72f);
                }
            }
        } else {
            float ex = p.tx - p.x, ez = p.tz - p.z, d = U.len(ex, ez);
            if (d > 0.12f && p.effort > 0) {
                float s = max * (p.effort == 2 ? 1 : 0.92f);
                if (p.effort == 2 && p.energy > 0.1f && d > 2.5f) { s *= 1.27f; p.sprinting = true; }
                if (p.effort == 1 && phase != PLAY) s *= 1.15f;
                // Nobody sprints a yard: players away from the ball stroll the last few steps into place.
                boolean busy = p == team(p).chaser || p == receiver || p == team(p).presser || p == team(p).second || p.keeper() || p == owner;
                s = Math.min(s, busy || phase != PLAY ? d * 4.5f : 0.9f + d * 1.9f);
                if (!busy && d < 0.7f && U.len(p.vx, p.vz) < 0.4f) s = 0;
                dx = ex / d * s; dz = ez / d * s;
            }
        }
        if (owner == p) { dx *= 0.92f; dz *= 0.92f; }
        if (p.slow > 0) { dx *= 0.45f; dz *= 0.45f; }
        if (p.state == Player.KICK) { dx *= 0.55f; dz *= 0.55f; }
        if (p.state == Player.HOLD) { dx *= 0.5f; dz *= 0.5f; p.sprinting = false; }
        p.energy = U.clamp(p.energy + (p.sprinting ? -dt / 7f : dt / 8f), 0, 1);
        float e = U.ease(k, dt);
        p.vx += (dx - p.vx) * e; p.vz += (dz - p.vz) * e;
        if (p.state != Player.KICK) {
            float sp = U.len(p.vx, p.vz);
            float want;
            // Slow steps are taken facing the ball, backwards or sideways if need be.
            float turnAt = p == owner || p == controlled && team(p).human ? 1.6f : 3.1f;
            if (sp > turnAt && !(p.keeper() && owner != p)) want = U.atan2(p.vz, p.vx);
            else want = p == owner ? p.heading : U.atan2(ball.z - p.z, ball.x - p.x);
            p.heading = U.turn(p.heading, want, (owner == p ? 11 : 9) * dt);
        }
        integrate(p, dt);
    }

    private void integrate(Player p, float dt) {
        p.x += p.vx * dt; p.z += p.vz * dt;
        float lx = HL + 1.6f, lz = HW + 1.4f;
        p.x = U.clamp(p.x, -lx, lx); p.z = U.clamp(p.z, -lz, lz);
        // Stay out of the goal net sides.
        if (Math.abs(p.x) > HL + 0.2f && Math.abs(p.z) < GW + 0.4f && !p.keeper()) p.x = Math.signum(p.x) * (HL + 0.2f);
        if (p.state == Player.HOLD && phase == PLAY) {
            float d = -team(p).dir;
            p.x = U.clamp(p.x * d, HL - BOX_D + 0.6f, HL - 0.7f) * d;
            p.z = U.clamp(p.z, -BOX_W + 0.6f, BOX_W - 0.6f);
        }
        p.stride += U.len(p.vx, p.vz) * dt;
    }

    private void separate() {
        for (int i = 0; i < 22; i++) {
            Player a = teams[i / 11].p[i % 11];
            if (a.off) continue;
            for (int j = i + 1; j < 22; j++) {
                Player b = teams[j / 11].p[j % 11];
                if (b.off) continue;
                float dx = b.x - a.x, dz = b.z - a.z, d2 = dx * dx + dz * dz;
                if (d2 > 0.62f || d2 < 1e-6f) continue;
                if (a.state == Player.SLIDE || b.state == Player.SLIDE || a.state == Player.FALL || b.state == Player.FALL) continue;
                float d = U.sqrt(d2), push = (0.787f - d) * 0.5f;
                float wa = a == owner ? 0.35f : 1, wb = b == owner ? 0.35f : 1;
                dx /= d; dz /= d;
                a.x -= dx * push * wa; a.z -= dz * push * wa;
                b.x += dx * push * wb; b.z += dz * push * wb;
            }
        }
    }

    // ---------------------------------------------------------------- ball

    private void moveBall(float dt) {
        if (owner != null) {
            Player o = owner;
            if (o.state == Player.HOLD) {
                ball.set(o.x + U.cos(o.heading) * 0.42f, 1.0f, o.z + U.sin(o.heading) * 0.42f);
                ball.vx = o.vx; ball.vz = o.vz;
                return;
            }
            float sp = U.len(o.vx, o.vz);
            float touch = 0.5f + 0.5f * U.sin(o.stride * 1.9f);
            float reach = 0.55f + sp * (o.sprinting ? 0.055f : 0.03f) * (0.5f + touch);
            float gx = o.x + U.cos(o.heading) * reach, gz = o.z + U.sin(o.heading) * reach;
            float e = U.ease(20, dt), px = ball.x, pz = ball.z;
            ball.x += (gx - ball.x) * e + o.vx * dt * (1 - e);
            ball.z += (gz - ball.z) * e + o.vz * dt * (1 - e);
            ball.vx = (ball.x - px) / dt; ball.vz = (ball.z - pz) / dt;
            ball.vy -= GRAVITY * dt;
            ball.y += ball.vy * dt;
            if (ball.y < BALL_R) { ball.y = BALL_R; ball.vy = 0; }
            lastTouch = o; lastSide = o.side;
            return;
        }
        ball.step(dt);
        ballEvents();
    }

    private void ballEvents() {
        if (ball.bounced > 1.2f) emit(E_BOUNCE, -1, ball.bounced, null);
        if (ball.hitPost) { watch.rebound(); emit(E_POST, -1, ball.speed(), null); }
        if (ball.hitNet) emit(E_NET, -1, ball.speed(), null);
    }

    /** Whether the ball is on its way as a pass. */
    private boolean passing;

    void gain(Player p) {
        if (receiver != null && receiver.side == p.side && lastKicker != null && lastKicker.side == p.side && lastKicker != p)
            teams[p.side].passesDone++;
        watch.gained(p, lastKicker, sinceKick < 4 && passing);
        passing = false;
        owner = p;
        receiver = null;
        lastTouch = p; lastSide = p.side;
        p.holdTime = 0;
        p.think = 0.10f + 0.5f * team(p).skill.think;
        ball.curl = 0;
        shotLive = false;
        if (p.keeper() && inBox(p.x, p.z, team(p).dir)) {
            p.set(Player.HOLD, 0);
            p.y = 0;
            p.think = rng.range(0.9f, 1.5f);
        }
    }

    private void contacts(float dt) {
        // Slides first: they can win the ball from anyone.
        for (Team t : teams) for (Player p : t.p) if (!p.off && p.state == Player.SLIDE && p.t < 0.5f) slideContact(p);
        if (phase != PLAY) return;
        if (owner != null) {
            if (owner.state == Player.HOLD) return;
            Team d = teams[1 - owner.side];
            for (Player q : d.p) {
                if (q.off || owner == null || q.state != Player.NORMAL || q.tackleCd > 0) continue;
                float dist = U.dist(q.x, q.z, ball.x, ball.z);
                if (q.keeper()) {
                    if (dist < 1.25f && inBox(q.x, q.z, d.dir)) {
                        q.tackleCd = 0.5f;
                        if (rng.chance(0.62f)) { stumble(owner); emit(E_CATCH, q.side, 0, q); q.noTouch = 0; d.saves++; gain(q); }
                    }
                    continue;
                }
                if (dist > 0.95f) continue;
                tackle(q, d);
            }
            return;
        }
        // Loose ball: the closest eligible player takes it.
        Player best = null;
        float bd = 1e9f;
        for (Team t : teams) for (Player p : t.p) {
            if (p.off || p.noTouch > 0 || drill != null && drill.cannotReach(p)) continue;
            if (p.state == Player.DIVE || (p.keeper() && shotLive && shotSide != p.side)) { if (keeperTouch(p)) return; continue; }
            if (p.state != Player.NORMAL && !(p.state == Player.KICK && p.t > 0.2f)) continue;
            float d = U.dist(p.x, p.z, ball.x, ball.z);
            float reach = p == receiver ? 1.05f : p.keeper() ? 1.1f : 0.85f;
            if (d > reach) continue;
            // A ball struck right past someone's feet is through them before they can react.
            if (sinceKick < 0.22f && lastKicker != null && p.side != lastKicker.side && (ball.speed() > 9) && d > 0.45f) continue;
            if (ball.vy > 2 && ball.y > 0.8f && !p.keeper()) continue;
            float hi = p.keeper() && inBox(p.x, p.z, team(p).dir) ? 2.7f : 2.55f;
            if (ball.y > hi) continue;
            if (d < bd) { bd = d; best = p; }
        }
        if (best != null) touch(best);
    }

    private void touch(Player p) {
        Team t = team(p);
        boolean kp = p.keeper() && inBox(p.x, p.z, t.dir);
        if (kp) {
            boolean save = shotLive && shotSide != p.side;
            if (save) countSave(p);
            emit(E_CATCH, p.side, ball.speed(), p);
            gain(p);
            return;
        }
        if (ball.y > 1.35f) { header(p); return; }
        float rel = U.len(ball.vx - p.vx, ball.vz - p.vz);
        float limit = 15 + p.info.passing * 0.07f + (p == receiver ? 6 : 0);
        if (shotLive && shotSide != p.side) limit = 11;
        if (rel < limit) {
            if (ball.y > 0.6f) ball.vy = -1;
            gain(p);
            return;
        }
        // Too hot to control: it ricochets.
        p.noTouch = 0.35f;
        float a = U.atan2(ball.z - p.z, ball.x - p.x) + rng.gauss() * 0.5f;
        float s = ball.speed() * rng.range(0.25f, 0.45f);
        ball.vx = U.cos(a) * s; ball.vz = U.sin(a) * s; ball.vy = rng.range(0.5f, 3.5f); ball.curl = 0;
        lastTouch = p; lastSide = p.side;
        if (shotLive && shotSide != p.side) shotLive = false;
        receiver = null;
        emit(E_KICK, p.side, 0.3f, p);
    }

    private void header(Player p) {
        Team t = team(p);
        float gd = U.dist(p.x, p.z, t.dir * HL, 0);
        boolean near = gd < 13 && p.x * t.dir > 0;
        boolean user = p.side == cfg.human && !cfg.practice || cfg.practice && p.side == 0;
        // A mid-height ball to a player with time is brought down instead.
        float space = nearestDist(other(t), p.x, p.z);
        if (!near && ball.speed() < 21 && (space > 1.5f || p == receiver && rng.chance(0.55f))) { ball.vy = -3; gain(p); return; }
        p.set(Player.HEADER, 0.5f);
        p.noTouch = 0.45f;
        if (receiver == p && lastKicker != null && lastKicker.side == p.side) t.passesDone++;
        if (near) {
            float aim = user && pad0 != null && Math.abs(pad0.mz) > 0.18f ? Math.signum(pad0.mz) * 0.75f : rng.range(-0.85f, 0.85f);
            float tz = aim * GW, s = rng.range(13.5f, 17f), d = U.dist(ball.x, ball.z, t.dir * HL, tz), T = Math.max(0.16f, d / s);
            float err = (0.11f - p.info.shooting * 0.0006f) * t.skill.error;
            float a = U.atan2(tz - ball.z, t.dir * HL - ball.x) + rng.gauss() * err;
            float ty = rng.range(0.4f, 2.0f) + rng.gauss() * err * d * 0.35f;
            strike(p, U.cos(a) * s, (ty - ball.y) / T + 0.5f * GRAVITY * T, U.sin(a) * s, 0, 0.6f);
            startShot(p);
            return;
        }
        Player to = null;
        float bs = -99;
        for (Player q : t.p) {
            if (q == p || q.off || q.keeper()) continue;
            float d = U.dist(p.x, p.z, q.x, q.z);
            if (d < 3 || d > 15) continue;
            float s = Math.min(nearestDist(other(t), q.x, q.z), 6) + (q.x - p.x) * t.dir * 0.15f;
            if (s > bs) { bs = s; to = q; }
        }
        float a, s;
        if (to != null) { a = U.atan2(to.z - p.z, to.x - p.x); s = U.clamp(U.dist(p.x, p.z, to.x, to.z) * 0.95f, 6, 12); }
        else { a = t.dir > 0 ? 0 : U.PI; s = 10; }
        strike(p, U.cos(a) * s, 2.2f, U.sin(a) * s, 0, 0.3f);
        receiver = to;
    }

    /** Remembered for headers and penalties, which are resolved away from the button code. */
    Pad pad0;
    public void setPad(Pad p) { pad0 = p; }

    private void tackle(Player q, Team d) {
        q.tackleCd = 0.38f;
        float def = q.info.tackling, att = owner.info.passing * 0.5f + owner.info.pace * 0.5f;
        float pr = 0.36f * d.skill.tackle * U.clamp(1 + (def - att) * 0.012f, 0.6f, 1.5f);
        if (owner.sprinting) pr *= 1.25f;
        // From behind it is much harder to get a clean touch.
        float bx = owner.x - q.x, bz = owner.z - q.z;
        float bl = U.len(bx, bz);
        if (bl > 0.01f && (bx * U.cos(owner.heading) + bz * U.sin(owner.heading)) / bl > 0.5f) pr *= 0.55f;
        if (q == controlled && d.human) pr *= 1.3f;
        if (owner.side == cfg.human) pr *= 0.9f;
        if (drill != null) pr = drill.tackle(q);
        if (!rng.chance(pr)) { q.slow = 0.22f; return; }
        Player o = owner;
        stumble(o);
        d.tackles++;
        emit(E_TACKLE, q.side, 0.5f, q);
        watch.tackled(o); passing = false;
        if (rng.chance(0.72f)) { receiver = null; gain(q); }
        else {
            owner = null; receiver = null;
            float a = q.heading + rng.gauss() * 0.6f, s = rng.range(4, 8);
            ball.vx = U.cos(a) * s; ball.vz = U.sin(a) * s;
            lastTouch = q; lastSide = q.side;
            q.noTouch = 0.12f;
        }
    }

    private void stumble(Player o) { o.noTouch = 0.65f; o.slow = 0.45f; o.tackleCd = 0.6f; }

    private void slideContact(Player p) {
        if (p.slideHit) return;
        float fx = p.x + U.cos(p.heading) * 0.55f, fz = p.z + U.sin(p.heading) * 0.55f;
        boolean held = owner != null && owner.state == Player.HOLD;
        if (held) return;
        if (U.dist(fx, fz, ball.x, ball.z) < 0.85f && ball.y < 0.9f && (owner == null || owner.side != p.side)) {
            Player o = owner;
            // A ball close to the feet is guarded: the carrier hops over the slide and is away. Once it has run ahead it is there to be won.
            if (o != null && !p.slideOn && !loose() && !rng.chance(drill != null ? 0 : GUARDED)) {
                p.slideHit = true;
                p.set(Player.FALL, 1.05f);
                o.tackleCd = 0.6f;
                watch.hopped(p);
                if (drill != null) drill.hopped();
                emit(E_HOP, o.side, 0, p);
                return;
            }
            p.slideHit = true;
            if (o != null) { stumble(o); if (rng.chance(0.4f)) o.set(Player.FALL, 0.9f); }
            owner = null; receiver = null;
            float a = p.heading + rng.range(-0.35f, 0.35f), s = rng.range(6, 9);
            ball.vx = U.cos(a) * s; ball.vz = U.sin(a) * s; ball.vy = rng.range(0, 1.5f); ball.curl = 0;
            p.noTouch = 0.1f;
            if (o != null) o.noTouch = 0.8f;
            lastTouch = p; lastSide = p.side; shotLive = false;
            teams[p.side].tackles++;
            watch.slideWon(p); if (o != null) { watch.tackled(o); passing = false; }
            emit(E_TACKLE, p.side, 1, p);
            return;
        }
        for (Player o : teams[1 - p.side].p) {
            if (o.off || o.state == Player.FALL || o.state == Player.SLIDE || o.state == Player.DIVE) continue;
            if (U.dist(fx, fz, o.x, o.z) > 0.62f) continue;
            p.slideHit = true;
            boolean carrier = o == owner;
            o.set(Player.FALL, 1.0f);
            emit(E_TACKLE, p.side, 0.8f, p);
            float behind = U.cos(p.heading) * U.cos(o.heading) + U.sin(p.heading) * U.sin(o.heading);
            float pf = cfg.fouls ? (carrier ? 0.55f : 0.3f) + 0.3f * behind : 0;
            if (inBox(o.x, o.z, team(p).dir)) pf *= 0.35f;
            if (rng.chance(pf)) { foul(p, o, behind); return; }
            if (carrier) {
                owner = null; receiver = null;
                ball.vx *= 0.5f; ball.vz *= 0.5f;
                o.noTouch = 0.9f;
            }
            return;
        }
    }

    private void foul(Player by, Player on, float behind) {
        Team t = team(by);
        t.fouls++;
        emit(E_FOUL, by.side, 0, by);
        emit(E_WHISTLE, by.side, 0.5f, null);
        float r = rng.f();
        if (r < 0.03f + 0.03f * Math.max(0, behind)) card(by, true);
        else if (r < 0.28f) card(by, false);
        boolean pen = inBox(on.x, on.z, t.dir);
        stop(pen ? SPOTKICK : FREEKICK, on.side, U.clamp(on.x, -HL + 1, HL - 1), U.clamp(on.z, -HW + 1, HW - 1));
    }

    private void card(Player p, boolean red) {
        Team t = team(p);
        if (!red) { p.yellows++; t.yellows++; }
        boolean off = red || p.yellows >= 2;
        // Never go below eight, so a match always stays a match.
        if (off && t.onPitch() <= 8) off = false;
        emit(E_CARD, p.side, off ? 2 : 1, p);
        if (off) {
            t.reds++;
            p.off = true;
            if (controlled == p) controlled = null;
        }
    }

    // ---------------------------------------------------------------- keeper saves

    private void countSave(Player k) {
        if (!shotCounted) {
            shotCounted = true;
            teams[shotSide].onTarget++;
            // A header or a cross that turned into a shot counts as one.
            teams[shotSide].shots = Math.max(teams[shotSide].shots, teams[shotSide].onTarget);
            teams[k.side].saves++;
        }
    }

    /** Whether the keeper's body or hands reach the ball this step. */
    private boolean keeperTouch(Player k) {
        if (k.noTouch > 0) return false;
        boolean dive = k.state == Player.DIVE;
        float az = k.z, ay = k.y + (dive ? 0.45f : 1.0f);
        float len = dive ? 1.2f * U.smooth(0, 0.18f, k.t) : 0.3f;
        float bz = k.z + k.diveDir * len, by = dive ? k.y + 0.45f + k.diveY * 0.55f : 1.0f;
        if (!dive) bz = k.z;
        float dx = Math.abs(ball.x - k.x);
        float d = U.segDist(ball.z, ball.y, az, ay, bz, by);
        float reach = dive ? 0.46f * team(k).skill.keeperReach : 0.62f;
        if (!dive && ball.y > 2.3f) return false;
        if (!dive && ball.y < 1.0f) d = Math.abs(ball.z - k.z);
        if (dx > 0.45f || d > reach) return false;
        boolean save = shotLive && shotSide != k.side;
        float sp = ball.speed();
        if (save) { countSave(k); emit(E_SAVE, k.side, sp, k); }
        boolean box = inBox(k.x, k.z, team(k).dir);
        float hold = (dive ? 0.62f : 1.05f) - (sp - 14) * 0.035f + (k.info.tackling - 60) * 0.006f;
        if (box && rng.chance(hold)) {
            boolean lying = dive;
            float kt = k.t;
            gain(k);
            if (lying) { k.think += 0.5f; k.vz *= 0.3f; }
            return true;
        }
        // Parry: away from goal and out to the side.
        float out = team(k).dir;
        float sd = dive ? k.diveDir : (ball.z >= k.z ? 1 : -1);
        float s = U.clamp(sp * 0.42f, 5, 12);
        // Some are tipped behind for a corner.
        boolean tip = save && dive && rng.chance(0.4f);
        ball.vx = tip ? -out * s * 0.8f : out * s * rng.range(-0.1f, 0.7f);
        ball.vz = sd * s * (tip ? 1.1f : rng.range(0.6f, 1.0f));
        if (tip) ball.z += sd * 0.35f;
        ball.vy = tip && Math.abs(ball.z) < GW ? 7 : rng.range(1.5f, 4.5f);
        ball.curl = 0;
        k.noTouch = 0.5f;
        watch.rebound();
        lastTouch = k; lastSide = k.side;
        shotLive = false; receiver = null;
        return true;
    }

    void dive(Player k, float dz, float y, float time) {
        k.diveDir = dz >= 0 ? 1 : -1;
        k.diveY = U.clamp((y - 0.5f) / 1.7f, 0, 1);
        float need = Math.max(0, Math.abs(dz) - 0.85f);
        float v = U.clamp(need / Math.max(0.08f, time), 1.5f, (5.2f + k.info.tackling * 0.025f) * team(k).skill.keeperReach);
        k.vz = k.diveDir * v;
        k.vx = 0;
        k.diveV = y > 0.9f ? 3.2f + k.diveY * 2.0f : 1.4f;
        k.heading = team(k).dir > 0 ? 0 : U.PI;
        k.set(Player.DIVE, 0.95f);
    }

    // ---------------------------------------------------------------- out of play, goals

    private void checkOut() {
        float bx = ball.x, bz = ball.z;
        if (Math.abs(bx) > HL + BALL_R) {
            int end = bx > 0 ? 1 : -1;
            if (Math.abs(bz) < GW && ball.y < GH && owner == null) { goal(end > 0 ? 0 : 1); return; }
            int attackers = end > 0 ? 0 : 1;
            if (shotLive && Math.abs(bz) < GW + 2.5f && ball.y < GH + 2) emit(E_NEAR, shotSide, 0, null);
            else if (shotLive) emit(E_MISS, shotSide, 0, null);
            float side = bz >= 0 ? 1 : -1;
            if (lastSide == attackers) stop(GOALKICK, 1 - attackers, end * (HL - SIX_D), side * 2.6f);
            else { teams[attackers].corners++; stop(CORNER, attackers, end * (HL - 0.35f), side * (HW - 0.35f)); }
        } else if (Math.abs(bz) > HW + BALL_R) {
            stop(THROW, 1 - lastSide, U.clamp(bx, -HL + 1.5f, HL - 1.5f), Math.signum(bz) * (HW + 0.1f));
        }
    }

    private void goal(int side) {
        Team t = teams[side];
        t.score++;
        Goal g = new Goal();
        g.side = side;
        g.minute = Math.max(1, minute());
        Player by = lastTouch != null && lastTouch.side == side ? lastTouch : lastKicker != null && lastKicker.side == side && shotSide == side ? lastKicker : null;
        g.own = by == null;
        Player credit = by != null ? by : lastTouch;
        g.name = credit != null ? credit.info.name : "";
        if (by != null) { by.goals++; if (!shotCounted) { t.onTarget++; t.shots = Math.max(t.shots, t.onTarget); shotCounted = true; } }
        float[] dec = new float[1]; Player[] who = new Player[1];
        g.why = watch.why(side, g.own, dec, who); g.before = dec[0]; g.look = who[0];
        goals.add(g);
        scorer = by;
        owner = null; receiver = null; shotLive = false;
        emit(E_GOAL, side, 0, credit);
        emit(E_NET, -1, ball.speed(), null);
        setPhase(GOAL);
        for (Player p : t.p) p.set(Player.CELEBRATE, 0);
        for (Player p : teams[1 - side].p) if (p.state != Player.DIVE) p.set(Player.SAD, 0);
        kickoffSide = 1 - side;
    }

    private void celebrate(float dt) {
        int side = 1 - kickoffSide;
        for (Team t : teams) for (Player p : t.p) {
            if (p.off) continue;
            timers(p, dt);
            float dx = 0, dz = 0;
            if (t.side == side && !p.keeper() && phaseT > 0.25f) {
                float tx, tz;
                if (p == scorer || scorer == null) { tx = t.dir * (HL - 9); tz = HW - 6; }
                else { tx = scorer.x - t.dir * 1.2f; tz = scorer.z + (p.slot - 5) * 0.35f; }
                float ex = tx - p.x, ez = tz - p.z, d = U.len(ex, ez);
                if (d > 1.3f) { float s = p == scorer ? 5.0f : 5.8f; dx = ex / d * s; dz = ez / d * s; }
            }
            if (p.state == Player.DIVE) { move(p, null, dt); continue; }
            float e = U.ease(6, dt);
            p.vx += (dx - p.vx) * e; p.vz += (dz - p.vz) * e;
            if (U.len(p.vx, p.vz) > 1) p.heading = U.turn(p.heading, U.atan2(p.vz, p.vx), 8 * dt);
            integrate(p, dt);
        }
        separate();
    }

    private void endGoal() {
        if (goldenGoal) { finish(); return; }
        if (cfg.practice) kickoffSide = 0;
        place(KICKOFF, kickoffSide, 0, 0);
        emit(E_CUT, -1, 0, null);
        snap();
        if (clock >= half() && !cfg.practice) { checkClockNow(); return; }
        setPhase(RESTART);
    }

    private void checkClockNow() { addedT = 9; setPhase(PLAY); checkClock(0); }

    /** Cut the celebration short. */
    public void skipGoal() { if (phase == GOAL && phaseT > 0.3f) phaseT = 99; }

    private void stop(int kind, int side, float x, float z) {
        restart = kind; restartSide = side; restartX = x; restartZ = z;
        owner = null; receiver = null; shotLive = false; taker = null;
        setPhase(DEAD);
    }

    private void beginRestart() {
        if (restart == SPOTKICK) { emit(E_CUT, -1, 0, null); startPenalty(restartSide, false); return; }
        boolean cut = restart != THROW;
        place(restart, restartSide, restartX, restartZ);
        if (cut) { emit(E_CUT, -1, 0, null); snap(); }
        setPhase(RESTART);
    }

    // ---------------------------------------------------------------- restarts

    /** Choose the taker and give everyone a place to stand. */
    private void place(int kind, int side, float x, float z) {
        restart = kind; restartSide = side; restartX = x; restartZ = z;
        Team a = teams[side], d = teams[1 - side];
        for (Team t : teams) for (Player p : t.p) {
            if (p.state != Player.NORMAL) { p.set(Player.NORMAL, 0); p.y = 0; }
            p.noTouch = 0; p.slow = 0;
            p.effort = 1;
            brain.shape(t, p, kind == KICKOFF ? 0 : x, kind == KICKOFF ? 0 : z, t == a);
        }
        owner = null; receiver = null;
        ball.set(x, BALL_R, z);
        lastSide = side;
        switch (kind) {
            case KICKOFF: {
                for (Team t : teams) for (Player p : t.p) {
                    if (p.keeper()) { p.tx = -t.dir * (HL - 1.2f); p.tz = 0; continue; }
                    float fx = t.formation.x[p.slot], fz = t.formation.z[p.slot];
                    p.tx = -t.dir * U.lerp(HL - 11, 2.2f, fx);
                    p.tz = fz * HW * 0.78f;
                    if (t == d && U.dist(p.tx, p.tz, 0, 0) < CIRCLE + 0.5f) p.tx = -t.dir * (CIRCLE + 0.8f);
                }
                taker = a.onPitch() > 1 ? firstOn(a, 10) : a.p[0];
                Player mate = firstOn(a, 9);
                if (mate == taker) mate = firstOn(a, 8);
                taker.tx = -a.dir * 0.55f; taker.tz = 0;
                if (mate != null) { mate.tx = -a.dir * 1.6f; mate.tz = -4.2f; }
                break;
            }
            case THROW:
                taker = pickTaker(a, x, z);
                taker.tx = x; taker.tz = z + Math.signum(z) * 0.35f;
                supportNear(a, x, z, 3, 6.5f);
                break;
            case CORNER: {
                taker = pickTaker(a, x - a.dir * 14, z);
                taker.tx = x + a.dir * 0.4f; taker.tz = z + Math.signum(z) * 0.5f;
                int n = 0;
                float sg = -Math.signum(z);
                float[][] spots = {{3.4f, -2.6f}, {5.0f, 0.4f}, {4.0f, 3.4f}, {7.6f, -1.2f}, {8.4f, 3.2f}, {13f, -5f}};
                for (int i = 10; i > 0 && n < spots.length; i--) {
                    Player p = a.p[i];
                    if (p == taker || p.off || a.formation.role[i] == 1 && n < 3 && i < 4) continue;
                    p.tx = a.dir * (HL - spots[n][0]); p.tz = sg * spots[n][1];
                    n++;
                }
                n = 0;
                for (int i = 1; i < 11 && n < 7; i++) {
                    Player p = d.p[i];
                    if (p.off) continue;
                    if (n < 5) { p.tx = a.dir * (HL - spots[n][0] + 1.0f); p.tz = sg * (spots[n][1] - 0.7f); }
                    else { p.tx = a.dir * (HL - 9 - n); p.tz = sg * (n - 6) * 5f; }
                    n++;
                }
                d.p[0].tx = a.dir * (HL - 0.9f); d.p[0].tz = 0;
                break;
            }
            case GOALKICK:
                taker = a.p[0];
                taker.tx = x - a.dir * 0.6f; taker.tz = z;
                supportNear(a, x + a.dir * 6, z, 0, 0);
                for (Player p : d.p) if (!p.keeper() && inBox(p.tx, p.tz, a.dir)) p.tx = -a.dir * (HL - BOX_D - 2);
                break;
            default: {
                taker = pickTaker(a, x, z);
                float ang = U.atan2(-z, a.dir * HL - x);
                taker.tx = x - U.cos(ang) * 0.6f; taker.tz = z - U.sin(ang) * 0.6f;
                float gd = U.dist(x, z, a.dir * HL, 0);
                if (gd < 24) {
                    int n = 0;
                    for (int i = 10; i > 0 && n < 3; i--) {
                        Player p = d.p[i];
                        if (p.off) continue;
                        float off = (n - 1) * 0.8f;
                        p.tx = x + U.cos(ang) * 5.6f - U.sin(ang) * off;
                        p.tz = z + U.sin(ang) * 5.6f + U.cos(ang) * off;
                        n++;
                    }
                }
            }
        }
        // Give the taker room.
        float room = kind == THROW ? 3.5f : kind == CORNER ? 6 : 5.4f;
        if (kind != KICKOFF) for (Player p : d.p) {
            if (p.keeper()) continue;
            float dd = U.dist(p.tx, p.tz, x, z);
            if (dd < room) {
                float ux = dd < 0.1f ? -d.dir : (p.tx - x) / dd, uz = dd < 0.1f ? 0 : (p.tz - z) / dd;
                p.tx = x + ux * room; p.tz = z + uz * room;
            }
        }
        for (Team t : teams) for (Player p : t.p) {
            if (p == taker) continue;
            p.tx = U.clamp(p.tx, -HL + 0.7f, HL - 0.7f); p.tz = U.clamp(p.tz, -HW + 0.7f, HW - 0.7f);
        }
        if (cfg.human == side) controlled = taker;
        else if (cfg.human >= 0) controlled = bestDefender(human(), null);
    }

    private Player firstOn(Team t, int from) {
        for (int i = from; i > 0; i--) if (!t.p[i].off) return t.p[i];
        return t.p[0];
    }

    private Player pickTaker(Team t, float x, float z) { Player p = nearest(t, x, z, false); return p == null ? t.p[0] : p; }

    private void supportNear(Team t, float x, float z, int n, float r) {
        boolean[] used = new boolean[11];
        for (int k = 0; k < n; k++) {
            Player b = null;
            float bd = 1e9f;
            for (Player p : t.p) {
                if (p.off || p == taker || p.keeper() || used[p.slot]) continue;
                float d = U.dist(p.x, p.z, x, z);
                if (d < bd) { bd = d; b = p; }
            }
            if (b == null) return;
            used[b.slot] = true;
            float a = (k - 1) * 0.95f * -Math.signum(z) * t.dir;
            b.tx = x + t.dir * U.sin(a * t.dir) * r * 1.1f;
            b.tz = z - Math.signum(z) * U.cos(a) * r * 0.85f;
        }
    }

    /** Put everyone straight on their mark, used behind a camera cut. */
    private void snap() {
        for (Team t : teams) for (Player p : t.p) {
            p.x = p.tx; p.z = p.tz; p.vx = p.vz = 0;
            p.heading = U.atan2(ball.z - p.z, ball.x - p.x);
        }
        if (taker != null) {
            if (restart == KICKOFF) taker.heading = team(taker).dir > 0 ? 0 : U.PI;
        }
        if (cfg.human >= 0 && restartSide != cfg.human) controlled = bestDefender(human(), null);
    }

    private void stepRestart(Pad pad, float dt) {
        ball.x = restartX; ball.z = restartZ;
        moveAll(null, dt);
        Player k = taker;
        if (k == null || k.off) { taker = k = pickTaker(teams[restartSide], restartX, restartZ); k.tx = restartX; k.tz = restartZ; }
        float d = U.dist(k.x, k.z, k.tx, k.tz);
        boolean there = d < 0.35f || phaseT > 2.5f;
        if (!there) { k.effort = 2; return; }
        if (restart == THROW) {
            if (k.state != Player.THROW_READY) { k.x = k.tx; k.z = k.tz; k.set(Player.THROW_READY, 0); }
            ball.set(k.x, 1.95f, k.z);
            ball.x = k.x;
        }
        boolean user = pad != null && restartSide == cfg.human;
        if (user) {
            controlled = k;
            float m = pad.mag();
            float want = m > 0.2f ? U.atan2(pad.mz, pad.mx) : k.heading;
            k.heading = U.turn(k.heading, want, 10 * dt);
            if (pad.shoot) { charge = U.clamp(pad.shootT / 0.75f, 0, 1); chargeShot = true; }
            else if (pad.pass && pad.passT > 0.18f) { charge = U.clamp((pad.passT - 0.18f) / 0.5f, 0, 1); chargeShot = false; }
            boolean ps = pad.passUp || (pad.pass && pad.passT > 0.68f), sh = pad.shootUp || (pad.shoot && pad.shootT > 0.95f);
            // Running off with the ball is the most natural way to start, so it counts as taking the kick-off.
            kickoffRun = restart == KICKOFF && m > 0.3f ? kickoffRun + dt : 0;
            if (kickoffRun > 0.22f && !pad.pass && !pad.shoot && !ps && !sh) { kickoffRun = 0; setPhase(PLAY); owner = k; lastTouch = k; lastSide = k.side; return; }
            if (phaseT < 0.15f || !(ps || sh)) return;
            float hold = ps ? (pad.pass ? pad.passT : pad.passHeld) : (pad.shoot ? pad.shootT : pad.shootHeld);
            setPhase(PLAY); watch.restarted(restart, restartSide);
            if (restart == THROW) throwIn(k, pad.mx, pad.mz);
            else if (restart == GOALKICK && sh) { k.x = ball.x - team(k).dir * 0.6f; puntGoalKick(k, pad.mz); }
            else if (sh && restart != KICKOFF && restart != CORNER) {
                float gd = U.dist(k.x, k.z, team(k).dir * HL, 0);
                shoot(k, humanAim(k, pad), U.clamp(0.12f + hold / 0.75f * 0.92f, 0, 1.04f), gd > 26 ? 1.2f : 0.7f);
            } else if (restart == CORNER && (sh || hold > 0.24f)) cornerKick(k, pad);
            else humanPass(k, pad, sh ? 0.5f : hold);
            used(pad);
            return;
        }
        float wait = restart == THROW ? 0.6f : restart == KICKOFF ? 0.9f : 1.25f;
        if (cfg.human >= 0 && phaseT < wait + 0.3f || phaseT < wait) return;
        setPhase(PLAY); watch.restarted(restart, restartSide);
        Team t = team(k);
        if (restart == THROW) throwIn(k, 0, 0);
        else if (restart == GOALKICK) {
            if (rng.chance(0.55f)) puntGoalKick(k, rng.range(-0.7f, 0.7f)); else brain.bestPass(k, false);
        } else if (restart == CORNER) cornerKick(k, null);
        else if (restart == FREEKICK && U.dist(k.x, k.z, t.dir * HL, 0) < 23 && Math.abs(k.z) < 14) shoot(k, rng.chance(0.5f) ? 0.85f : -0.85f, rng.range(0.62f, 0.85f), 0.8f);
        else brain.bestPass(k, false);
        if (phase == PLAY && owner == k) owner = null;
    }

    private void cornerKick(Player k, Pad pad) {
        Team t = team(k);
        float sg = -Math.signum(k.z);
        float tz = sg * rng.range(-2.2f, 3.2f), tx = t.dir * (HL - rng.range(3.8f, 6.5f));
        if (pad != null && pad.mag() > 0.3f) { tx = t.dir * (HL - U.clamp(5 - pad.mx * t.dir * 3, 2.8f, 9)); tz = U.clamp(pad.mz * 4.5f, -4.5f, 4.5f); }
        Player to = null;
        float bd = 7;
        for (Player q : t.p) if (q != k && !q.off && U.dist(q.x, q.z, tx, tz) < bd) { bd = U.dist(q.x, q.z, tx, tz); to = q; }
        loft(k, to, tx, tz, 0);
        ball.vy += 1.1f;
    }

    private void puntGoalKick(Player k, float mz) {
        Team t = team(k);
        float tx = k.x + t.dir * rng.range(33, 42), tz = U.clamp(mz * 18, -HW + 4, HW - 4);
        Player to = nearest(t, tx, tz, false);
        if (to != null && U.dist(to.x, to.z, tx, tz) < 14) { tx = U.lerp(tx, to.x, 0.7f); tz = U.lerp(tz, to.z, 0.7f); }
        loft(k, to, tx, tz, 0);
    }

    private void throwIn(Player k, float mx, float mz) {
        Team t = team(k);
        Player to = null;
        float bs = -99, m = U.len(mx, mz);
        for (Player q : t.p) {
            if (q == k || q.off) continue;
            float ex = q.x - k.x, ez = q.z - k.z, d = U.len(ex, ez);
            if (d < 2 || d > 17) continue;
            float s = Math.min(nearestDist(other(t), q.x, q.z), 5) - d * 0.1f;
            if (m > 0.25f) s += 9 * (ex * mx + ez * mz) / (d * m); else s += ex * t.dir * 0.1f;
            if (s > bs) { bs = s; to = q; }
        }
        ball.y = 1.95f;
        k.set(Player.THROW, 0.4f);
        float tx = to != null ? to.x + to.vx * 0.5f : k.x + t.dir * 6, tz = to != null ? to.z + to.vz * 0.5f : k.z * 0.7f;
        float d = Math.max(2, U.dist(k.x, k.z, tx, tz)), v = U.clamp(6 + d * 0.5f, 7, 13), T = d / v;
        float a = U.atan2(tz - k.z, tx - k.x);
        strike(k, U.cos(a) * v, (0.4f - 1.95f) / T + 0.5f * GRAVITY * T, U.sin(a) * v, 0, 0.3f);
        ball.z = Math.signum(k.z) * (HW - 0.05f);
        receiver = to;
        t.passes++;
    }

    private void idleAll(float dt) {
        for (Team t : teams) for (Player p : t.p) {
            if (p.off) continue;
            if ((p.state == Player.HOLD || p.state == Player.THROW_READY) && p.dur == 0) p.set(Player.NORMAL, 0);
            timers(p, dt);
            p.vx *= 1 - 4 * dt; p.vz *= 1 - 4 * dt;
            integrate(p, dt);
        }
        if (Math.abs(ball.vx) + Math.abs(ball.vz) + Math.abs(ball.vy) > 0.01f) ball.step(dt);
    }

    // ---------------------------------------------------------------- penalties

    private void startPenalty(int side, boolean shootout) {
        restartSide = side; restart = SPOTKICK;
        Team a = teams[side], d = teams[1 - side];
        penEnd = shootout ? 1 : a.dir;
        int order = pens[side].size();
        penTaker = null;
        // Best strikers first in a shootout; the top one in a match.
        boolean[] used = new boolean[11];
        int want = shootout ? order % Math.max(1, a.onPitch() - 1) : 0;
        for (int k = 0; k <= want; k++) {
            Player b = null;
            for (Player p : a.p) if (!p.off && !p.keeper() && !used[p.slot] && (b == null || p.info.shooting > b.info.shooting)) b = p;
            if (b == null) break;
            used[b.slot] = true;
            penTaker = b;
        }
        penKeeper = d.p[0];
        for (Team t : teams) for (Player p : t.p) {
            p.set(Player.NORMAL, 0); p.y = 0; p.vx = p.vz = 0; p.noTouch = 0; p.slow = 0;
            int i = p.slot + p.side * 11;
            p.x = penEnd * (HL - BOX_D - 3 - (i % 3)); p.z = (i - 10.5f) * 1.25f;
            if (shootout) { p.x = 0.5f + (i % 2) * 0.6f; p.z = (p.side == 0 ? -1 : 1) * (2 + p.slot * 1.1f); }
            p.heading = penEnd > 0 ? 0 : U.PI;
            p.tx = p.x; p.tz = p.z; p.effort = 0;
        }
        ball.set(penEnd * (HL - SPOT), BALL_R, 0);
        penTaker.x = penEnd * (HL - SPOT - 3.2f); penTaker.z = -penEnd * 0.9f;
        penTaker.heading = U.atan2(-penTaker.z, penEnd);
        penKeeper.x = penEnd * (HL - 0.35f); penKeeper.z = 0; penKeeper.heading = penEnd > 0 ? U.PI : 0;
        owner = null; receiver = null; controlled = null;
        if (cfg.human == side) controlled = penTaker; else if (cfg.human >= 0) controlled = penKeeper;
        penAim = 0; penAimY = 0.35f; penPower = 0; penCharging = false; penStruck = false; penDone = false; penKick = -1;
        penWait = rng.range(1.3f, 2.2f);
        shotLive = false;
        setPhase(PENALTY);
    }

    private void stepPenalty(Pad pad, float dt) {
        Team a = teams[restartSide];
        boolean userKick = pad != null && cfg.human == restartSide, userKeep = pad != null && cfg.human == 1 - restartSide;
        for (Team t : teams) for (Player p : t.p) if (!p.off && p != penTaker && p != penKeeper) { p.t += dt; }
        // The camera sits behind the kicker, so stick right means +z when shooting at +x. Side-on pads are given in
        // world terms (mx = stick right, mz = stick down), which the renderer keeps as raw stick axes here.
        float sx = pad == null ? 0 : pad.mx, sy = pad == null ? 0 : -pad.mz;
        if (!penStruck && penKick < 0) {
            if (userKick) {
                float e = U.ease(9, dt);
                if (pad.mag() > 0.12f) { penAim += (U.clamp(sx * 1.15f, -1, 1) - penAim) * e; penAimY += (U.clamp(0.4f + sy * 0.65f, 0.05f, 1) - penAimY) * e; }
                if (phaseT > 0.4f) {
                    if (pad.shoot || pad.pass) { penCharging = true; penPower = U.clamp(penPower + dt / 0.9f, 0, 1); charge = penPower; chargeShot = true; }
                    else if (penCharging) { penCharging = false; penKick = 0.55f; }
                    if (penCharging && penPower >= 1) { penCharging = false; penKick = 0.55f; }
                }
            } else if (phaseT > penWait + (cfg.human >= 0 ? 0.5f : 0)) {
                penAim = (rng.chance(0.5f) ? 1 : -1) * rng.range(0.45f, 0.95f);
                if (rng.chance(0.14f)) penAim = rng.range(-0.2f, 0.2f);
                penAimY = rng.range(0.05f, 0.85f); penPower = rng.range(0.45f, 0.8f); penKick = 0.55f;
            }
        }
        Player k = penTaker;
        if (penKick >= 0 && !penStruck) {
            penKick -= dt;
            float ex = ball.x - penEnd * 0.45f - k.x, ez = ball.z - k.z, d = U.len(ex, ez);
            float s = d / Math.max(0.05f, penKick + 0.02f);
            if (d > 0.1f) { k.vx = ex / d * Math.min(s, 9); k.vz = ez / d * Math.min(s, 9); k.x += k.vx * dt; k.z += k.vz * dt; k.stride += U.len(k.vx, k.vz) * dt; }
            if (penKick <= 0) {
                penStruck = true;
                k.vx = k.vz = 0;
                strikePenalty(k, a);
                boolean lateRead = userKeep;
                if (!lateRead) aiPenDive(a);
                penWait = userKeep ? 0.14f : 0;
            }
        }
        if (penStruck) {
            ball.step(dt);
            ballEvents();
            if (userKeep && penKeeper.state == Player.NORMAL && penWait > 0) {
                penWait -= dt;
                if (pad.mag() > 0.3f || pad.shoot || pad.pass || penWait <= 0) userPenDive(sx, sy);
            }
            k.t += dt;
            if (k.dur > 0 && k.t > k.dur) k.set(Player.NORMAL, 0);
            if (penKeeper.state == Player.DIVE || penKeeper.state == Player.HOLD) {
                penKeeper.t += dt;
                if (penKeeper.state == Player.DIVE) move(penKeeper, null, dt);
                else ball.set(penKeeper.x - penEnd * 0.4f, 0.9f, penKeeper.z);
            }
            if (!penDone) penResult(a);
        } else {
            penKeeper.t += dt;
            penKeeper.z = 0.25f * U.sin(phaseT * 2.2f);
            if (userKeep && pad.mag() > 0.2f) penKeeper.z += U.clamp(-sx, -1, 1) * 0.0f;
        }
        if (penDone && phaseT > 1.7f) afterPenalty();
    }

    /** Which way across the goal is "right" on screen when standing behind the ball. */
    private float penRight() { return penEnd; }

    private void strikePenalty(Player k, Team a) {
        float tz = penRight() * penAim * GW * 0.93f;
        float over = Math.max(0, penPower - 0.82f);
        float err = (0.035f - k.info.shooting * 0.00025f) * (a.human ? 0.7f : a.skill.error) + over * 0.16f;
        float speed = 15.5f + penPower * 9f, d = SPOT;
        float ty = 0.25f + penAimY * 1.95f + over * 3.5f * (0.4f + penAimY);
        float ang = U.atan2(tz, penEnd * d) + rng.gauss() * err, T = U.len(d, tz) / speed;
        strike(k, U.cos(ang) * speed, (ty + rng.gauss() * err * 3 - BALL_R) / T + 0.5f * GRAVITY * T, U.sin(ang) * speed, 0, 0.9f);
        startShot(k);
    }

    private void aiPenDive(Team a) {
        Skill sk = teams[penKeeper.side].skill;
        float p = 0.28f + 0.07f * sk.level;
        float z = penRight() * penAim;
        float go;
        if (rng.chance(p)) go = z; else go = rng.chance(0.2f) ? 0 : (rng.chance(0.5f) ? 1 : -1) * 0.7f;
        float y = rng.chance(p) ? 0.25f + penAimY * 1.95f : rng.range(0.3f, 1.7f);
        penDive(go, y);
    }

    private void userPenDive(float sx, float sy) {
        penWait = 0;
        float right = penRight();
        if (Math.abs(sx) < 0.28f) penDive(0, U.clamp(1.1f + sy, 0.4f, 1.9f));
        else penDive(right * U.clamp(sx, -1, 1), U.clamp(0.95f + sy * 1.1f, 0.3f, 2.0f));
    }

    private void penDive(float go, float y) {
        if (Math.abs(go) < 0.25f) { penKeeper.diveDir = 0; penKeeper.set(Player.NORMAL, 0); penWait = 0; penKeeper.t = 1; return; }
        dive(penKeeper, Math.signum(go) * U.clamp(Math.abs(go) * GW, 1.5f, GW), y, 0.34f);
        penKeeper.heading = penEnd > 0 ? U.PI : 0;
    }

    private void penResult(Team a) {
        Player k = penKeeper;
        if (Math.abs(ball.x) > HL + BALL_R) {
            boolean in = Math.abs(ball.z) < GW && ball.y < GH;
            penEnd(in);
            return;
        }
        float dx = Math.abs(ball.x - k.x);
        if (dx < 0.5f && ball.vx * penEnd > 0) {
            boolean hit;
            if (k.state == Player.DIVE) {
                float bz = k.z + k.diveDir * 1.15f, by = k.y + 0.45f + k.diveY * 0.6f;
                hit = U.segDist(ball.z, ball.y, k.z, k.y + 0.5f, bz, by) < 0.5f;
            } else hit = Math.abs(ball.z - k.z) < 0.6f && ball.y < 2.25f;
            if (hit) {
                teams[k.side].saves++;
                a.onTarget++;
                shotCounted = true;
                emit(E_SAVE, k.side, ball.speed(), k);
                ball.vx = -penEnd * rng.range(2, 5); ball.vz = (k.diveDir == 0 ? rng.range(-1, 1) : k.diveDir) * rng.range(3, 7); ball.vy = rng.range(1, 4); ball.curl = 0;
                penEnd(false);
                return;
            }
        }
        if (phaseT > 1 && penStruck && sinceKick > 2.2f || penStruck && ball.vx * penEnd < -0.5f) penEnd(false);
    }

    private void penEnd(boolean in) {
        penDone = true;
        phaseT = 0;
        shotLive = false;
        Team a = teams[restartSide];
        if (in) {
            emit(E_NET, -1, 10, null);
            emit(E_GOAL, a.side, period == 3 ? 1 : 0, penTaker);
            if (!shotCounted) { a.onTarget++; shotCounted = true; }
            penTaker.set(Player.CELEBRATE, 0);
            if (penKeeper.state == Player.NORMAL) penKeeper.set(Player.SAD, 0);
        } else {
            emit(E_MISS, a.side, 1, penTaker);
            penTaker.set(Player.SAD, 0);
        }
        if (period == 3) pens[a.side].add(in);
        else if (in) {
            a.score++;
            penTaker.goals++;
            Goal g = new Goal();
            g.side = a.side; g.minute = Math.max(1, minute()); g.name = penTaker.info.name; g.pen = true;
            goals.add(g);
        }
    }

    /** Whether the shootout is decided. */
    boolean shootoutDone() {
        int a = pens[0].size(), b = pens[1].size(), sa = penScore(0), sb = penScore(1);
        if (a <= 5 && b <= 5) return sa > sb + (5 - b) || sb > sa + (5 - a);
        return a == b && sa != sb;
    }

    private void afterPenalty() {
        emit(E_CUT, -1, 0, null);
        if (period == 3) {
            if (shootoutDone()) { finish(); return; }
            startPenalty(1 - restartSide, true);
            return;
        }
        boolean in = penTaker.state == Player.CELEBRATE;
        int side = restartSide;
        if (goldenGoal && in) { finish(); return; }
        if (in) place(KICKOFF, 1 - side, 0, 0);
        else place(GOALKICK, 1 - side, penEnd * (HL - SIX_D), 2.6f);
        snap();
        setPhase(RESTART);
    }
}
