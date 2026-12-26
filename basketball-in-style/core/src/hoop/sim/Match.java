package hoop.sim;

import hoop.M;
import java.util.ArrayList;

/**
 * A game of street basketball on one hoop: one, two or three a side. You score the number painted where you took off, and that sheet
 * comes off the court. Whoever wins the ball under the hoop must bring it out past the line before shooting. Nothing here is luck.
 */
public final class Match {
    public static final float DT = 1 / 120f;
    public static final int CHECK = 0, LIVE = 1, SCORED = 2, OVER = 3;
    public final Court court;
    public final Ball ball = new Ball();
    public final Man[] men;
    public final int side, target;
    public final int[] score = new int[2];
    public final ArrayList<Event> events = new ArrayList<Event>();
    public int phase = CHECK;
    public float t, clock;
    /** Whose ball it is, and whether they still have to bring it out. */
    public int turn;
    public boolean mustClear;
    /** The scorer keeps the ball. */
    public boolean winnersOut;
    /** Extra for a basket that touches nothing but net. */
    public boolean swish;
    /** How slippery the ground is, 0..1. */
    public float ice;
    /** Helps the person stay in front of the player they guard, 0..1. */
    public float help = .35f;
    /** For lessons: play does not end or change hands by itself. */
    public boolean lesson;
    /** The last throw at the hoop. */
    public Man shooter;
    public int shotKind;
    public Court.Sheet shotFrom;
    public float shotOpen, shotError, shotWindow, shotFar;
    public int shotWhy = -1;
    public boolean shotLive, shotBlocked;
    private int lastTeam;
    private boolean shotSettled = true;
    private float bringTime;
    /** The last basket, for looking back. */
    public Event last;
    public Man passer;

    public Match(Court court, Man[] ours, Man[] theirs, int target, int first) {
        this.court = court;
        this.target = target;
        side = ours.length;
        men = new Man[side * 2];
        for (int i = 0; i < side; i++) {
            men[i] = ours[i];
            men[side + i] = theirs[i];
        }
        turn = first;
        spots(true);
        marks();
    }

    private Event say(int what, Man who) {
        Event e = new Event(what, who);
        events.add(e);
        return e;
    }

    // ---- Before the ball is in play -----------------------------------------------------------------------------

    private static final float[][] PLACES = {{0, 8.9f}, {-5.3f, 6.2f}, {5.3f, 6.2f}};
    final float[] goX = new float[6], goZ = new float[6];

    /** Where everybody goes for the next check. */
    private void spots(boolean now) {
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            int k = i % side;
            float x = PLACES[k][0], z = PLACES[k][1];
            if (m.team != turn) {
                // Between their player and the hoop.
                float r = Court.toHoop(x, z), w = (r - (k == 0 ? 1.75f - .6f * onto[turn] : 1.5f - .3f * onto[turn])) / r;
                x *= w;
                z = Court.HOOP_Z + (z - Court.HOOP_Z) * w;
            }
            goX[i] = x;
            goZ[i] = z;
            if (now) {
                m.x = x;
                m.z = z;
                m.vx = m.vz = 0;
                m.y = 0;
                m.go(Man.FREE);
                m.face = m.team == turn ? M.atan2(-x, z - Court.HOOP_Z) : M.PI - M.atan2(-x, z - Court.HOOP_Z) * -1;
            }
        }
    }

    private void marks() {
        for (int i = 0; i < side; i++) {
            men[i].mark = men[side + i];
            men[side + i].mark = men[i];
        }
    }

    public Man handler() { return ball.state == Ball.FREE || ball.state == Ball.PASSED ? null : ball.by; }
    private Man starter() { return men[turn * side]; }
    private Man guardOfStarter() { return men[(1 - turn) * side]; }

    private void check() {
        phase = CHECK;
        t = 0;
        mustClear = false;
        spots(false);
        marks();
        for (Man m : men) { m.had = 0; if (m.state != Man.LAND && m.state != Man.STUMBLE) m.go(m.inAir() ? Man.LAND : Man.FREE); m.brain.fresh(); }
        say(Event.CHECK, starter());
    }

    // ---- One step -----------------------------------------------------------------------------------------------

    public void step() { step(DT); }

    /** Sets up a moment for a lesson: who has the ball, and everybody at x, z in the order of the players. */
    public void stage(int who, boolean clear, float... at) {
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            m.x = at[i * 2]; m.z = at[i * 2 + 1]; m.vx = m.vz = m.y = m.vz0 = m.mx = m.mz = 0;
            m.go(Man.FREE);
            m.tired = m.had = 0;
            m.trust = 1;
            m.sinceFake = m.sinceCross = m.sinceCatch = m.sinceBoard = m.sinceBeaten = m.sinceFooled = m.sinceSteal = m.sinceReached = 9;
            m.wary = 0;
            for (int k = 0; k < 128; k++) { m.pastX[k] = m.x; m.pastZ[k] = m.z; m.pastS[k] = 0; }
            m.brain.fresh();
        }
        Man h = men[who];
        for (Man m : men) m.face = M.atan2((m.team == h.team ? 0 : h.x) - m.x, m.z - (m.team == h.team ? Court.HOOP_Z : h.z));
        turn = h.team;
        lastTeam = h.team;
        mustClear = clear;
        phase = LIVE;
        t = 0;
        shotSettled = true;
        shotLive = false;
        ball.state = Ball.DRIBBLED;
        ball.by = h;
        ball.in = false;
        ball.x = h.x; ball.y = 1; ball.z = h.z - .3f;
        ball.vx = ball.vy = ball.vz = 0;
        h.beat = .55f;
        marks();
    }

    /** Leaves the ball in the air near the hoop, for whoever is there first. */
    public void drop(float x, float y, float z) { ball.release(0, .5f, 0); ball.x = x; ball.y = y; ball.z = z; ball.touchedRim = true; }

    public void step(float dt) {
        t += dt;
        clock += dt;
        for (Man m : men) {
            int i = (int) (clock * 120) & 127;
            m.pastX[i] = m.x;
            m.pastZ[i] = m.z;
            m.pastS[i] = m.raising() ? m.state : m.inAir() ? Man.JUMP : 0;
            m.sinceFake += dt;
            m.sinceCross += dt;
            m.sinceCatch += dt;
            m.sinceBoard += dt;
            m.sinceBeaten += dt;
            m.sinceFooled += dt;
            m.sinceSteal += dt;
            m.tired = Math.max(0, m.tired - dt);
            m.wary = Math.max(0, m.wary - dt);
            m.sinceReached += dt;
        }
        if (phase == CHECK) bring(dt);
        else if (phase == SCORED || phase == OVER) after(dt);
        else for (Man m : men) if (!m.person) m.brain.think(this, dt);
        for (Man m : men) act(m, dt);
        apart();
        flight(dt);
        for (Man m : men) m.press = m.letGo = m.steal = m.pass = false;
    }

    /** Everybody jogs to their places; then the defender hands the ball over. */
    private void bring(float dt) {
        boolean ready = true;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            float dx = goX[i] - m.x, dz = goZ[i] - m.z, l = M.len(dx, dz), k = Math.min(1, l / .9f) * .85f;
            m.mx = l < .08f ? 0 : dx / l * k;
            m.mz = l < .08f ? 0 : dz / l * k;
            m.press = m.steal = m.pass = m.hold = false;
            if (l > .35f && i % side == 0) ready = false;
        }
        Man s = starter(), g = guardOfStarter();
        if (ball.state != Ball.PASSED && !(ball.state == Ball.HELD && ball.by == g) && t > .15f) {
            // Whoever is defending picks the ball up on the way.
            if (M.len(ball.x - g.x, ball.z - g.z) < .7f && ball.y < 2.1f || t > 4.5f) { ball.state = Ball.HELD; ball.by = g; ball.in = false; g.had = 0; }
            else {
                // They go and fetch it, and it rolls a little their way.
                float dx = ball.x - g.x, dz = ball.z - g.z, l = Math.max(.1f, M.len(dx, dz)), k = 1 - M.exp(-4 * dt), v = Math.min(4.5f, l * 3);
                ball.vx += (-dx / l * v - ball.vx) * k;
                ball.vz += (-dz / l * v - ball.vz) * k;
                g.mx = dx / l;
                g.mz = dz / l;
            }
        }
        if (ball.state == Ball.HELD && ball.by == g && M.len(ball.x - g.x, ball.z - g.z) < .75f && Math.abs(ball.y - 1.15f) < .5f && ((ready && t > .7f) || t > 3.2f)) toss(g, s, 7.5f);
        if (ball.state == Ball.PASSED && phase == CHECK && t > 9) give(s);
    }

    private void start(Man s) {
        phase = LIVE;
        t = 0;
        lastTeam = s.team;
        shotSettled = true;
        shotLive = false;
        say(Event.START, s);
    }

    private void after(float dt) {
        for (Man m : men) {
            m.mx *= 1 - 3 * dt;
            m.mz *= 1 - 3 * dt;
            m.hold = false;
        }
        if (phase == SCORED && t > 1.15f && !lesson) check();
    }

    private static final float[] TOP = {5.9f, 5.35f, 4.7f};

    private void act(Man m, float dt) {
        m.t += dt;
        Man h = handler();
        boolean mine = h == m, attack = h != null && h.team == m.team;
        if (mine) m.had += dt; else m.had = 0;
        float top = mine ? TOP[1] : TOP[0], a = (mine ? 21 : 19) * (1 - .55f * ice), turnRate = 11;
        if (!mine && !attack && h != null && phase == LIVE) {
            float dx = h.x - m.x, dz = h.z - m.z, l = M.len(dx, dz);
            // Sliding with the face to the ball is slower than running.
            if (l < 3.2f && !behind(m, h)) top = TOP[2] + .35f;
            if (m.person && l < 2.6f && M.len(m.mx, m.mz) > .1f && !behind(m, h)) {
                float k = help * M.smooth(2.6f, 1.2f, l), hv = h.vx / 5, hz = h.vz / 5;
                if (hv * m.mx + hz * m.mz > -.2f) { m.mx += hv * k; m.mz += hz * k; }
            }
        }
        top *= m.pace;
        if (m.tired > 0) { top *= .45f; a *= .5f; }
        switch (m.state) {
            case Man.SHOOT:
            case Man.FAKE:
                m.vx *= 1 - (m.inAir() ? .25f : 5.5f) * dt;
                m.vz *= 1 - (m.inAir() ? .25f : 5.5f) * dt;
                top = -1;
                break;
            case Man.LAYUP:
            case Man.DUNK: {
                float left = Math.max(.02f, m.ideal - m.t);
                if (m.let < 0 && m.t < m.ideal) {
                    m.vx = M.lerp(m.vx, M.clamp((m.takeX - m.x) / left, -6, 6), Math.min(1, 14 * dt));
                    m.vz = M.lerp(m.vz, M.clamp((m.takeZ - m.z) / left, -6, 6), Math.min(1, 14 * dt));
                } else { m.vx *= 1 - 3 * dt; m.vz *= 1 - 3 * dt; }
                top = -1;
                break;
            }
            case Man.JUMP:
                if (m.inAir()) { top = -1; m.vx *= 1 - .4f * dt; m.vz *= 1 - .4f * dt; } else { top *= .5f; }
                break;
            case Man.STUMBLE:
                m.vx *= 1 - 3.2f * dt;
                m.vz *= 1 - 3.2f * dt;
                top = -1;
                if (m.t > .72f) m.go(Man.FREE);
                break;
            case Man.LAND:
                top *= .3f;
                if (m.t > .20f && !m.inAir()) m.go(Man.FREE);
                break;
            case Man.REACH:
                top *= .55f;
                break;
            case Man.CATCH:
                top *= .7f;
                if (m.t > .12f) m.go(Man.FREE);
                break;
            case Man.THROW:
                top *= .4f;
                if (m.t > .22f) m.go(Man.FREE);
                break;
            default:
        }
        if (top > 0) {
            float l = M.len(m.mx, m.mz), k = l > 1 ? 1 / l : 1, wx = m.mx * k * top, wz = m.mz * k * top, dx = wx - m.vx, dz = wz - m.vz, d = M.len(dx, dz), most = a * dt * (l < .05f ? .8f : 1);
            if (mine && phase == LIVE) cross(m, wx, wz);
            if (d > most) { dx *= most / d; dz *= most / d; }
            m.vx += dx;
            m.vz += dz;
        }
        m.x = M.clamp(m.x + m.vx * dt, -Court.WIDE + .25f, Court.WIDE - .25f);
        m.z = M.clamp(m.z + m.vz * dt, .3f, Court.DEEP - .2f);
        if (m.inAir() || m.vz0 != 0) air(m, dt);
        faceUp(m, h, mine, attack, turnRate, dt);
        if (phase == LIVE || phase == SCORED || phase == OVER || m.state == Man.SHOOT) deeds(m, mine, dt);
    }

    private void air(Man m, float dt) {
        m.vz0 -= Ball.G * dt;
        m.y += m.vz0 * dt;
        if (m.y <= 0 && m.vz0 < 0) {
            m.y = 0;
            m.vz0 = 0;
            say(Event.LAND, m).force = 1;
            if (m.state == Man.JUMP || m.state == Man.SHOOT || m.state == Man.LAYUP || m.state == Man.DUNK) {
                // Coming down with the ball still in the hands: it has to go somewhere.
                if (ball.by == m && ball.state == Ball.HELD && m.state != Man.JUMP) { m.let = m.t; loose(m); }
                if (m.state == Man.JUMP) m.tired = .16f;
                m.go(Man.LAND);
            }
        }
    }

    private void jump(Man m, float high) {
        m.vz0 = M.sqrt(2 * Ball.G * high);
        m.y = .001f;
        say(Event.JUMP, m);
    }

    private void faceUp(Man m, Man h, boolean mine, boolean attack, float rate, float dt) {
        float s = m.speed(), want;
        float hoop = M.atan2(-m.x, m.z - Court.HOOP_Z);
        if (m.raising() && m.state != Man.DUNK) want = hoop;
        else if (phase == CHECK && s > 1.2f) want = M.atan2(m.vx, -m.vz);
        else if (mine) {
            float go = M.atan2(m.vx, -m.vz);
            want = s > 1.4f && Math.abs(M.wrap(go - hoop)) < 1.9f ? M.wrap(hoop + M.wrap(go - hoop) * .85f) : s > 3.4f ? go : hoop;
        } else {
            float bx = ball.x - m.x, bz = ball.z - m.z, go = M.atan2(m.vx, -m.vz), see = M.len(bx, bz) < .4f ? m.face : M.atan2(bx, -bz);
            if (!attack && h != null) see = M.atan2(h.x - m.x, -(h.z - m.z));
            want = s > (attack ? 2.6f : 4.9f) && Math.abs(M.wrap(go - see)) < 2.7f ? go : see;
        }
        float d = M.wrap(want - m.face), most = rate * dt;
        if (m.state == Man.STUMBLE) most *= .15f;
        m.face = M.wrap(m.face + M.clamp(d * Math.min(1, 12 * dt), -most, most));
    }

    /** True if m has been left behind: the other one is nearer to the hoop. */
    static boolean behind(Man m, Man h) { return Court.toHoop(h.x, h.z) < Court.toHoop(m.x, m.z) - .25f; }

    /** A sudden change of direction with the ball. Whoever leaned the old way is left standing, or falls over their feet. */
    private void cross(Man m, float wx, float wz) {
        float v = m.speed(), w = M.len(wx, wz);
        // The ball moves to the hand away from the nearest defender, or the way the player goes.
        Man d = nearest(m);
        float rx = M.cos(m.face), rz = M.sin(m.face), go = (wx * rx + wz * rz);
        if (d != null && M.len(d.x - m.x, d.z - m.z) < 1.7f && w < 1.2f) {
            float s = (d.x - m.x) * rx + (d.z - m.z) * rz;
            if (Math.abs(s) > .25f) m.sideTo = s > 0 ? -1 : 1;
        } else if (Math.abs(go) > 1.6f) m.sideTo = go > 0 ? 1 : -1;
        if (v < 2.3f || w < 3 || m.sinceCross < .4f) return;
        float turn = (m.vx * wx + m.vz * wz) / (v * w);
        if (turn > .15f) return;
        m.sinceCross = 0;
        say(Event.CROSS, m);
        say(Event.SQUEAK, m);
        float ox = m.vx / v, oz = m.vz / v;
        for (Man o : men) {
            if (o.team == m.team || o.busy() || o.inAir()) continue;
            float l = M.len(o.x - m.x, o.z - m.z);
            if (l > 2.3f || behind(o, m)) continue;
            float lean = o.vx * ox + o.vz * oz;
            if (lean > (o.person ? 3.1f : 2.5f)) {
                o.tired = Math.max(o.tired, .30f);
                m.sinceBeaten = 0;
                if (lean > (o.person ? 4.1f : 3.7f) && l < 1.9f) { o.go(Man.STUMBLE); say(Event.STUMBLE, o); }
            }
        }
        // The first step after a change of hands is quick.
        m.vx = m.vx * .35f + wx * .30f;
        m.vz = m.vz * .35f + wz * .30f;
    }

    Man nearest(Man m) {
        Man b = null;
        float best = 1e9f;
        for (Man o : men) if (o.team != m.team) { float l = M.len(o.x - m.x, o.z - m.z); if (l < best) { best = l; b = o; } }
        return b;
    }

    // ---- Shooting -----------------------------------------------------------------------------------------------

    /** How free somebody is to throw, 0 with a hand in the face to 1 with nobody near. This is the gold on the ring round the ball. */
    public float room(Man m) {
        float o = 1, d = Court.toHoop(m.x, m.z), near = M.smooth(4.2f, 1.6f, d), a = M.lerp(.80f, .55f, near), b = M.lerp(2.15f, 1.35f, near);
        float hx = -m.x / Math.max(.1f, d), hz = (Court.HOOP_Z - m.z) / Math.max(.1f, d);
        for (Man e : men) {
            if (e.team == m.team) continue;
            float dx = e.x - m.x, dz = e.z - m.z, l = M.len(dx, dz);
            if (l > 3.5f) continue;
            float before = l < .05f ? 1 : (dx * hx + dz * hz) / l, eff = l + (1 - before) * .5f * 1.15f;
            if (e.state == Man.JUMP && e.t < .55f && before > .2f) eff -= .32f;
            if (e.state == Man.STUMBLE || e.state == Man.REACH) eff += .7f;
            else if (e.tired > .1f) eff += .3f;
            o = Math.min(o, M.clamp((eff - a) / (b - a), 0, 1));
        }
        return o;
    }

    /** The same with all the room in the world: shorter for longer throws. */
    static float base(float d, boolean close) { return close ? .105f : M.lerp(.080f, .026f, M.clamp((d - 2.6f) / 5.6f, 0, 1)); }

    /** Half the time in which letting go is good, in seconds. */
    public float window(Man m, float room, boolean close) {
        return base(Court.toHoop(m.x, m.z), close) * (.08f + .92f * (float) Math.pow(room, 1.4f)) * m.touch;
    }

    public boolean closeIn(Man m) {
        float d = Court.toHoop(m.x, m.z), v = (m.vx * -m.x + m.vz * (Court.HOOP_Z - m.z)) / Math.max(.1f, d);
        return d < 1.75f || (d < 3.1f && v > 1.6f);
    }

    public boolean mayShoot(Man m) { return !(mustClear && m.team == turn); }

    private void deeds(Man m, boolean mine, float dt) {
        if (phase != LIVE) { if (m.state == Man.SHOOT || m.state == Man.LAYUP || m.state == Man.DUNK || m.state == Man.JUMP || m.state == Man.FAKE || m.state == Man.REACH) { if (!m.inAir() && m.t > .5f) m.go(Man.FREE); } return; }
        if (m.press && !m.inAir()) {
            if (mine && (m.state == Man.FREE || m.state == Man.CATCH)) {
                if (mayShoot(m)) raise(m);
                else say(Event.MUST_CLEAR, m);
            } else if (!mine && ball.state != Ball.DRIBBLED && (m.state == Man.FREE) || (!mine && m.state == Man.FREE)) {
                m.go(Man.JUMP);
                m.hold = true;
                Man h = handler();
                if (h != null && h.team != m.team && (h.state == Man.FAKE || h.sinceFake < .4f) && M.len(h.x - m.x, h.z - m.z) < 2.6f) h.sinceFooled = 0;
            }
        }
        if (m.steal && !mine && m.state == Man.FREE) { m.go(Man.REACH); say(Event.REACHED, m); }
        if (m.pass && mine && m.passTo != null && (m.state == Man.FREE || m.state == Man.CATCH || (m.state == Man.SHOOT && m.t < .45f && m.let < 0) || m.state == Man.FAKE)) { toss(m, m.passTo, 11.5f); return; }
        switch (m.state) {
            case Man.SHOOT:
                if (m.t >= .17f && m.y == 0 && m.vz0 == 0 && m.let < 0) {
                    if (!m.hold && !m.finish) {
                        // Only a tap: the ball comes down again.
                        m.go(Man.FAKE);
                        m.t = .17f;
                        m.sinceFake = 0;
                        for (Man o : men) if (o.team != m.team && o.state == Man.JUMP && M.len(o.x - m.x, o.z - m.z) < 2.6f) m.sinceFooled = 0;
                        say(Event.FAKED, m);
                        break;
                    }
                    jump(m, .44f * m.spring);
                }
                if (ball.by == m && ball.state == Ball.HELD) {
                    if (m.letGo && m.t > .17f) shoot(m);
                    else if (m.t > m.ideal + .24f) shoot(m);
                }
                break;
            case Man.FAKE:
                if (m.t > .40f) m.go(Man.FREE);
                break;
            case Man.LAYUP:
            case Man.DUNK: {
                float off = m.state == Man.DUNK ? .20f : .27f;
                if (m.t >= off && m.y == 0 && m.vz0 == 0 && m.let < 0) jump(m, (m.state == Man.DUNK ? .80f : .56f) * m.spring);
                if (ball.by == m && ball.state == Ball.HELD) {
                    if (m.state == Man.DUNK) { if (m.t >= m.ideal) slam(m); }
                    // Letting go before the jump is held until the hand is up: nobody throws from the hip.
                    else if (m.letGo && m.t > .36f) shoot(m);
                    // A tap close in is a plain layup: good when nobody is near.
                    else if (!m.hold && m.t >= m.ideal - .10f) shoot(m);
                    else if (m.t > m.ideal + .22f) shoot(m);
                }
                break;
            }
            case Man.JUMP:
                if (m.t > .09f && m.y == 0 && m.vz0 == 0 && m.t < .2f) jump(m, .52f * m.spring);
                break;
            case Man.REACH:
                if (m.t > .07f && m.t < .20f) grab(m);
                if (m.t > .40f) { m.go(Man.FREE); missedReach(m); }
                break;
            default:
        }
    }

    private void raise(Man m) {
        ball.state = Ball.HELD;
        ball.by = m;
        m.let = -1;
        m.finish = false;
        m.from = court.at(m.x, m.z);
        m.hold = true;
        float d = Court.toHoop(m.x, m.z);
        boolean close = closeIn(m);
        m.open = room(m);
        if (close) {
            float ux = d < .3f ? 0 : m.x / d, uz = d < .3f ? 1 : (m.z - Court.HOOP_Z) / d, reach = 1;
            // Round the back of the board nobody can score: come out in front of it first.
            if (uz < .1f) { uz = .1f; ux = Math.signum(ux) * .995f; }
            Man b = nearest(m);
            boolean clear = b == null || M.len(b.x - m.x, b.z - m.z) > 1.05f || behind(b, m);
            boolean dunk = d > 1.0f && d < 2.9f && m.speed() > (m.person ? 3.6f : 3.9f) && clear && m.spring * m.size > (m.person ? .9f : 1.04f) && (b == null || M.len(b.x - m.x, b.z - m.z) > 1.35f) && blockers(m) == 0;
            m.go(dunk ? Man.DUNK : Man.LAYUP);
            reach = dunk ? .52f : 1.12f;
            m.ideal = dunk ? .58f : m.person ? .58f : .56f;
            m.takeX = ux * reach;
            m.takeZ = Court.HOOP_Z + uz * reach;
            m.window = window(m, m.open, true);
        } else {
            m.go(Man.SHOOT);
            m.ideal = m.person ? .49f : .47f;
            m.window = window(m, m.open, false);
        }
    }

    private int blockers(Man m) {
        int n = 0;
        for (Man o : men) if (o.team != m.team && Court.toHoop(o.x, o.z) < Court.toHoop(m.x, m.z) - .1f && M.len(o.x - m.x, o.z - m.z) < 2.2f && o.state != Man.STUMBLE) n++;
        return n;
    }

    /** Lets the ball go at the hoop. In the good moment it is thrown at the middle of the ring; the further off, the worse the throw. */
    private void shoot(Man m) {
        boolean lay = m.state == Man.LAYUP;
        m.let = m.t;
        // Half the room when the feet left the floor, half what is left of it now.
        float before = m.open;
        m.open = Math.min(before, (before + room(m)) * .5f);
        // A finger is only noticed with the next picture: that much is forgiven.
        m.window = window(m, m.open, lay) + (m.person ? .014f : 0);
        float e = m.t - m.ideal, over = Math.max(0, Math.abs(e) - m.window), sign = e < 0 ? -1 : 1, d = Court.toHoop(ball.x, ball.z);
        float dx = -ball.x, dz = Court.HOOP_Z - ball.z, rise = Court.RIM + .03f - ball.y, ang = lay ? 1.16f : M.lerp(1.02f, .90f, M.clamp((d - 2) / 6, 0, 1));
        if (d < .25f) { dx = 0; dz = -.25f; d = .25f; }
        // Late throws go long, early ones fall short; a hand in the face also pushes the ball aside.
        float power = 1 + sign * Math.min(.17f, over * (lay ? 1.6f : .95f) + (over > 0 ? .022f : 0)) + (over > 0 ? 0 : e / Math.max(.01f, m.window) * .018f / Math.max(1, d));
        float aside = over > 0 ? Math.min(.09f, over * .5f * (1.2f - m.open)) * (m.id % 2 == 0 ? 1 : -1) : 0;
        float[] v = Ball.arc(d, Math.max(-2, rise), ang);
        float ux = dx / d, uz = dz / d, c = M.cos(aside), s = M.sin(aside), fx = ux * c - uz * s, fz = ux * s + uz * c;
        ball.release(fx * v[0] * power, v[1] * (1 + (power - 1) * .6f), fz * v[0] * power);
        ball.wx = 14 * uz * -1;
        ball.wz = 14 * ux;
        ball.by = m;
        thrown(m, m.state, e);
    }

    private void slam(Man m) {
        m.let = m.t;
        ball.x = 0;
        ball.z = Court.HOOP_Z;
        ball.y = Court.RIM + .16f;
        ball.release(0, -7.5f, 0);
        ball.by = m;
        ball.hitRim = 4;
        thrown(m, Man.DUNK, 0);
    }

    private void thrown(Man m, int kind, float e) {
        shooter = m;
        shotKind = kind;
        shotFrom = m.from;
        shotOpen = m.open;
        shotError = e;
        shotWindow = m.window;
        shotFar = Court.toHoop(m.x, m.z);
        shotLive = true;
        shotSettled = false;
        shotBlocked = false;
        lastTeam = m.team;
        shotWhy = reason(m, kind);
        m.brain.shot();
        // Somebody who always throws at once is soon met at once.
        onto[m.team] = M.clamp(onto[m.team] + (shotFar > 4.5f && m.had < 1.7f ? .35f : -.15f), 0, 1);
        Event v = say(Event.SHOT, m);
        v.sheet = m.from;
        v.why = shotWhy;
        for (Man o : men) if (o.team != m.team) o.trust = Math.min(1, o.trust + .3f);
    }

    private int reason(Man m, int kind) {
        if (m.sinceFooled < 2.2f && m.open > .35f) return Why.FAKE;
        if (m.sinceBeaten < 2.4f && m.open > .35f) return Why.CROSS;
        if (m.sinceReached < 2 && m.open > .35f) return Why.REACHED;
        if (m.sinceSteal < 6 && m.open > .5f) return Why.STEAL;
        if (m.sinceBoard < 1.4f) return Why.BOARD;
        if (m.sinceCatch < 1.3f && m.open > .55f) return Why.PASS;
        if (kind != Man.SHOOT && m.open > .3f && blockers(m) == 0) return Why.PAST;
        Man d = nearest(m);
        if (m.open > .55f && (d == null || M.len(d.x - m.x, d.z - m.z) > 1.15f)) return Why.SPACE;
        boolean near = d != null && M.len(d.x - m.x, d.z - m.z) < 2.2f && d.state != Man.JUMP && d.state != Man.LAND && d.y == 0;
        return near ? Why.STOOD : Why.TOUGH;
    }

    private void loose(Man m) {
        m.from = court.at(m.x, m.z);
        ball.release(m.dx() * 1.5f, 1.5f, m.dz() * 1.5f);
        ball.bounced = true;
        shotSettled = true;
        shotLive = false;
    }

    // ---- The ball between hands ---------------------------------------------------------------------------------

    /** Throws to a team-mate, a little ahead of them. */
    private void toss(Man m, Man to, float speed) {
        float dx = to.x + to.vx * .25f - ball.x, dz = to.z + to.vz * .25f - ball.z, l = Math.max(.5f, M.len(dx, dz)), time = Math.min(1.05f, l / speed);
        ball.release(dx / time, (1.25f - ball.y) / time + .5f * Ball.G * time, dz / time);
        ball.state = Ball.PASSED;
        ball.by = to;
        passer = m;
        if (phase == LIVE) { m.go(Man.THROW); lastTeam = m.team; }
        say(Event.PASS, m);
    }

    public void give(Man m) {
        boolean check = phase == CHECK;
        ball.state = Ball.DRIBBLED;
        ball.by = m;
        ball.in = false;
        m.beat = .55f;
        m.had = 0;
        if (!m.inAir()) m.go(Man.CATCH);
        else m.go(Man.LAND);
        say(Event.CATCH, m);
        if (check) { start(m); return; }
        if (phase != LIVE) return;
        if (m.team != turn) {
            turn = m.team;
            mustClear = true;
            bringTime = 0;
            marks();
            for (Man o : men) o.brain.fresh();
            say(Event.MUST_CLEAR, m);
        }
        lastTeam = m.team;
    }

    /** Whether the ball is near enough, and not behind the body of the one who bounces it. */
    public boolean grabbable(Man m) {
        Man h = handler();
        if (h == null || h.team == m.team || h.raising() || ball.state != Ball.DRIBBLED) return false;
        if (M.len(ball.x - m.x, ball.z - m.z) > (h.wary > 0 && !h.person ? .74f : .96f) * m.hands) return false;
        float bx = ball.x - h.x, bz = ball.z - h.z, mx = m.x - h.x, mz = m.z - h.z;
        return (bx * mx + bz * mz) / Math.max(.05f, M.len(bx, bz) * M.len(mx, mz)) > .2f;
    }

    /** Whoever reaches past the ball leans the wrong way for a moment, and the other is warned. */
    private void missedReach(Man m) {
        m.tired = Math.max(m.tired, .85f);
        // On ice there is nothing to stop with.
        if (ice > 0) m.go(Man.STUMBLE);
        Man h = handler();
        if (h == null || h.team == m.team || M.len(h.x - m.x, h.z - m.z) > 1.8f) return;
        h.sinceReached = 0;
        h.wary = 7;
        h.brain.reachedAt(this, m);
    }

    private void grab(Man m) {
        Man h = handler();
        if (!grabbable(m) || ball.y > h.reach() * .36f) return;
        say(Event.STEAL, m);
        m.sinceSteal = 0;
        h.tired = .35f;
        give(m);
        m.go(Man.CATCH);
    }

    private void apart() {
        for (int i = 0; i < men.length; i++)
            for (int j = i + 1; j < men.length; j++) {
                Man a = men[i], b = men[j];
                float dx = b.x - a.x, dz = b.z - a.z, l = M.len(dx, dz), need = .62f;
                if (l >= need || Math.abs(a.y - b.y) > .9f) continue;
                if (l < .01f) { dx = 1; dz = 0; l = 1; }
                dx /= l;
                dz /= l;
                float push = (need - l) / 2, wa = 1, wb = 1;
                // Somebody who stands still holds their ground better than somebody who runs into them.
                float sa = a.speed(), sb = b.speed();
                wa = M.lerp(1, .55f, M.clamp((sb - sa) / 3, 0, 1));
                wb = M.lerp(1, .55f, M.clamp((sa - sb) / 3, 0, 1));
                a.x -= dx * push * wa;
                a.z -= dz * push * wa;
                b.x += dx * push * wb;
                b.z += dz * push * wb;
                float v = (b.vx - a.vx) * dx + (b.vz - a.vz) * dz;
                if (v < 0) {
                    a.vx += dx * v * .5f * wa;
                    a.vz += dz * v * .5f * wa;
                    b.vx -= dx * v * .5f * wb;
                    b.vz -= dz * v * .5f * wb;
                }
            }
    }

    private void flight(float dt) {
        ball.swingNet(dt);
        if (ball.state == Ball.HELD || ball.state == Ball.DRIBBLED) { carry(ball.by, dt); ball.roll(dt); if (ball.state == Ball.HELD) block(); return; }
        float before = ball.hitFloor;
        if (ball.state == Ball.PASSED) {
            ball.vy -= Ball.G * dt;
            ball.x += ball.vx * dt;
            ball.y = Math.max(Ball.R, ball.y + ball.vy * dt);
            ball.z += ball.vz * dt;
            ball.gone += dt;
            ball.wx = 8;
            ball.roll(dt);
            for (Man m : men) {
                if (m == passer && ball.gone < .3f) continue;
                float l = M.len(ball.x - m.x, ball.z - m.z);
                if (m == ball.by && l < .55f) { m.sinceCatch = phase == LIVE ? 0 : 9; give(m); return; }
                if (phase == LIVE && m.team != ball.by.team && l < .50f * m.hands && ball.gone > .05f && !m.busy() && ball.y < 2.4f) { say(Event.CUT_OFF, m); m.sinceSteal = 0; give(m); return; }
            }
            if (ball.gone > 1.6f || ball.y <= Ball.R) { ball.state = Ball.FREE; ball.bounced = true; }
            return;
        }
        ball.knockRim = ball.knockBoard = 0;
        boolean score = ball.fly(dt);
        if (ball.knockRim > .35f) say(Event.RIM, null).force = ball.knockRim;
        if (ball.knockBoard > .5f) say(Event.BOARD, null).force = ball.knockBoard;
        ball.roll(dt);
        if (before == 0 && ball.hitFloor > 0) say(Event.BOUNCE, null).force = ball.hitFloor;
        ball.hitFloor = 0;
        if (phase == CHECK || phase == OVER || phase == SCORED) return;
        if (score && shotLive) { basket(); return; }
        if (ball.gone < .55f && shotLive && !ball.touchedRim && !ball.touchedBoard) block();
        if (ball.state != Ball.FREE) return;
        if (!shotSettled && (ball.bounced || (ball.touchedRim && ball.y < Court.RIM - .5f && !ball.in))) missed();
        catchers();
        if (ball.state == Ball.FREE && phase == LIVE && (Math.abs(ball.x) > Court.WIDE + .12f || ball.z < -.12f || ball.z > Court.DEEP + .12f)) {
            say(Event.OUT, null);
            if (!shotSettled) missed();
            turn = 1 - lastTeam;
            if (!lesson) check();
            else { phase = SCORED; t = 0; }
        }
    }

    private void missed() {
        shotSettled = true;
        shotLive = false;
        Event v = say(Event.MISS, shooter);
        v.sheet = shotFrom;
        v.why = shotBlocked ? Why.BLOCKED : Math.abs(shotError) < shotWindow ? Why.TOUGH : shotOpen < .3f && Math.abs(shotError) < window(shooter, 1, shotKind == Man.LAYUP) + .03f ? Why.CROWDED : shotFar > 8.2f && Math.abs(shotError) < .09f ? Why.FAR : shotError < 0 ? Why.EARLY : Why.LATE;
        shotWhy = v.why;
    }

    /** How much closer the others come to each team because of its long throws, 0..1. */
    final float[] onto = new float[2];

    private void basket() {
        shotSettled = true;
        shotLive = false;
        int team = shooter.team, v = shotFrom.value;
        if (swish && !ball.touchedRim && !ball.touchedBoard && shotKind == Man.SHOOT) v++;
        score[team] += v;
        // Those who score from far get less room next time; those who run at the hoop get more.
        onto[team] = M.clamp(onto[team] + (shotFar > 4.5f ? .25f : -.3f), 0, 1);
        Event e = say(Event.SCORE, shooter);
        e.value = v;
        e.why = shotWhy;
        e.sheet = shotFrom;
        last = e;
        court.take(shotFrom);
        turn = winnersOut ? team : 1 - team;
        t = 0;
        if (score[team] >= target) {
            phase = OVER;
            say(Event.END, shooter);
        } else phase = SCORED;
    }

    /** Hands in the way of a throw. */
    private void block() {
        Man s = ball.by;
        if (ball.state == Ball.HELD && (!s.raising() || s.state == Man.FAKE || s.t < .22f)) return;
        if (ball.state == Ball.FREE && ball.gone < .02f) return;
        for (Man m : men) {
            if (m.team == s.team || m.state != Man.JUMP || !m.inAir()) continue;
            float dx = ball.x - m.x, dz = ball.z - m.z, l = M.len(dx, dz), top = m.reach() + m.y + .06f;
            if (l > (m.person ? .52f : .40f) * m.hands || ball.y > top || ball.y < m.y + 1.5f) continue;
            say(Event.BLOCK, m);
            shooter = s;
            if (ball.state == Ball.HELD) { s.let = s.t; shotFrom = s.from; shotKind = s.state; }
            shotBlocked = true;
            shotSettled = false;
            s.tired = .55f;
            shotLive = false;
            float ux = l < .05f ? m.dx() : dx / l, uz = l < .05f ? m.dz() : dz / l;
            float aside = (int) (clock * 7) % 2 == 0 ? 2.1f : -2.1f;
            ball.release(ux * 1.3f + m.vx * .5f - uz * aside, 1.4f, uz * 1.3f + m.vz * .5f + ux * aside + .5f);
            ball.by = m;
            ball.touchedBoard = true;
            lastTeam = m.team == s.team ? m.team : s.team;
            return;
        }
    }

    private void catchers() {
        boolean may = ball.touchedRim || ball.touchedBoard || ball.bounced;
        if (!may || ball.in || ball.throughRim || ball.gone < .22f && !ball.bounced) return;
        Man best = null;
        float by = 9;
        for (Man m : men) {
            if (m.state == Man.STUMBLE || m.raising()) continue;
            float l = M.len(ball.x - m.x, ball.z - m.z), top = m.reach() + m.y;
            // Jumping hands reach further than hanging ones.
            if (ball.y > (m.state == Man.JUMP ? top + .08f : m.reach() - .25f) || l > (m.state == Man.JUMP ? .72f : .58f) * m.hands) continue;
            if (l < by) { by = l; best = m; }
        }
        if (best == null) return;
        if (!shotSettled) missed();
        say(Event.REBOUND, best);
        best.sinceBoard = best.team == turn ? 0 : 9;
        give(best);
    }

    // ---- The ball in the hands ----------------------------------------------------------------------------------

    private void carry(Man m, float dt) {
        float rx = M.cos(m.face), rz = M.sin(m.face), fx = m.dx(), fz = m.dz(), ox = ball.x, oy = ball.y, oz = ball.z;
        float ahead, right, up, k = 26, hoop = 0;
        boolean held = ball.state == Ball.HELD;
        if (ball.state == Ball.HELD) {
            float s = m.state == Man.FAKE ? m.t < .17f ? m.t / .30f : M.lerp(.57f, 0, (m.t - .17f) / .23f) : m.t / Math.max(.1f, m.ideal);
            if (!m.raising()) { ahead = .30f; right = .05f; up = 1.15f; }
            else if (m.state == Man.DUNK) { ahead = M.lerp(.25f, .50f, s); right = .10f; up = M.lerp(1.0f, 2.62f * m.size, M.smooth(.2f, .95f, s)); k = 40; hoop = M.smooth(.55f, 1, s); }
            else if (m.state == Man.LAYUP) { ahead = M.lerp(.28f, .42f, s); right = M.lerp(.05f, .16f, s) * m.side; up = M.lerp(1.0f, 2.42f * m.size, M.smooth(.3f, 1, s)); k = 40; }
            else { ahead = M.lerp(.30f, .24f, s); right = .08f; up = M.lerp(1.0f, 2.30f * m.size, M.smooth(.05f, .95f, s)); k = 40; }
            up += m.y;
            if (m.state == Man.FAKE && m.t > .37f) { ball.state = Ball.DRIBBLED; m.beat = .1f; }
            ball.wx *= 1 - 8 * dt;
            ball.wz *= 1 - 8 * dt;
            ball.off = Float.NaN;
        } else {
            Man d = nearest(m);
            float near = d == null ? 9 : M.len(d.x - m.x, d.z - m.z), low = M.smooth(1.9f, 1.0f, near), run = M.smooth(1, 4, m.speed()), pace = M.lerp(1 / .62f, 1 / .47f, Math.max(low, run));
            float b = m.beat;
            m.beat += dt * pace;
            if (b < .5f && m.beat >= .5f) say(Event.BOUNCE, m).force = 3 + 2 * run;
            if (m.beat >= 1) m.beat -= 1;
            // Once warned, a rival keeps the body between the ball and the hands that reached for it.
            if (m.wary > 0 && !m.person && near < 1.7f && d != null) { float to = (d.x - m.x) * rx + (d.z - m.z) * rz; if (Math.abs(to) > .12f) m.sideTo = to > 0 ? -1 : 1; }
            // Changes hands while the ball is away from them.
            if (m.sideTo != m.side) m.side += M.clamp(m.sideTo - m.side, -dt * 8.5f, dt * 8.5f);
            float hand = M.lerp(M.lerp(1.0f, .92f, run), .66f, low) * m.size, p = m.beat, q;
            hand *= M.lerp(.72f, 1, M.smooth(.45f, 1, Math.abs(m.side)));
            if (p < .16f) q = 1 - .06f * M.sin(p / .16f * M.PI);
            else if (p < .5f) { float u = (p - .16f) / .34f; q = 1 - (.55f * u + .45f * u * u); }
            else if (p < .88f) { float u = 1 - (p - .5f) / .38f; q = 1 - u * u; }
            else q = 1;
            up = Ball.R + (hand - Ball.R) * q;
            ahead = .34f + .26f * run + (1 - Math.abs(m.side)) * .14f;
            right = m.side * (.36f + .04f * low);
            ball.wx = -9 * fz * run;
            ball.wz = -9 * fx * run;
        }
        float tx = m.x + fx * ahead + rx * right, tz = m.z + fz * ahead + rz * right, e = 1 - M.exp(-k * dt);
        if (hoop > 0) { tx = M.lerp(tx, 0, hoop); tz = M.lerp(tz, Court.HOOP_Z, hoop); up = M.lerp(up, Court.RIM + .17f, hoop); }
        if (m.had < .32f && !m.raising()) {
            // Just caught: the hands bring it in from where it was.
            ball.off = Float.NaN;
            if (ball.state == Ball.DRIBBLED) { up = 1.0f * m.size + m.y; m.beat = 0; }
            float q = M.smooth(0, .32f, m.had), gx = tx - ball.x, gy = up - ball.y, gz = tz - ball.z, l = M.len(gx, gy, gz), most = (3 + 8 * q) * dt, f = l < 1e-4f ? 0 : Math.min(1, Math.max(most / l, 1 - M.exp(-14 * q * dt)));
            f = Math.min(f, l < 1e-4f ? 0 : 9 * dt / l);
            ball.x += m.vx * dt + gx * f;
            ball.y += gy * f;
            ball.z += m.vz * dt + gz * f;
        } else {
        // Follows the body at once and the hand a little later.
        float most = held ? 9 * dt : 1;
        ball.x += m.vx * dt + M.clamp((tx - ball.x - m.vx * dt) * e, -most, most);
        ball.z += m.vz * dt + M.clamp((tz - ball.z - m.vz * dt) * e, -most, most);
        if (!held) {
            // The bounce begins at the height where the hands had it.
            if (Float.isNaN(ball.off)) ball.off = ball.y - up;
            ball.off *= M.exp(-11 * dt);
            ball.y = Math.max(Ball.R, up + ball.off);
        } else { ball.off = Float.NaN; ball.y += M.clamp((up - ball.y) * e, -9 * dt, 9 * dt); }
        }
        if (dt > 0) { ball.vx = (ball.x - ox) / dt; ball.vy = (ball.y - oy) / dt; ball.vz = (ball.z - oz) / dt; }
        if (phase == LIVE && mustClear && m.team == turn && Court.beyond(m.x, m.z)) {
            mustClear = false;
            say(Event.CLEARED, m);
        }
        bringTime += dt;
    }
}
