package farpost.sim;

import java.util.ArrayList;
import java.util.List;

import farpost.Rng;
import farpost.U;

/** One free kick from the whistle until the ball is dead. Runs at a fixed 240 steps a second. */
public final class Kick {
    public static final int WAIT = 0, RUN = 1, FLIGHT = 2, OVER = 3;
    public static final int NONE = 0, GOAL = 1, SAVED = 2, WIDE = 3, BLOCKED = 4, FRAME = 5;
    /** Things that happened, for sound and dust: {what, strength}. */
    public static final int E_KICK = 0, E_BOUNCE = 1, E_FRAME = 2, E_NET = 3, E_GLOVES = 4, E_WALL = 5, E_GOAL = 6, E_THROUGH = 7, E_BOX = 8, E_BOARDS = 9, E_JUMP = 10, E_OVER = 11;
    /** The computer's longer run-up. */
    public static final float LONG_RUN = 0.62f;
    /** From the foot starting forward to the ball leaving. */
    public static final float RUN_MIN = 0.17f, SWING = 0.035f;

    public final Ball ball = new Ball();
    public final Keeper keeper = new Keeper();
    public boolean hasKeeper = true;
    /** The wall: x, z and jump height of each player. */
    public float[] wallX = new float[0], wallZ = new float[0];
    public float wallJump, wallY;
    public boolean wallJumps = true;
    public final List<Thing> things = new ArrayList<Thing>();
    public final Rng rng;
    /** Off when only the result matters. */
    public boolean cloth = true;
    public final NetCloth net = new NetCloth();

    public float bx, bz;
    public int phase, result;
    /** Seconds in this phase; seconds since the ball was struck; running clock. */
    public float t, since, clock;
    public Strike strike;
    private float strikeAt;
    private boolean runStarted;
    public boolean hitFrame, hitWall, crossed;
    /** Where the ball crossed the goal line. */
    public float inX, inY;
    public int through, scored;
    private float still, acc;
    /** Computer kicker: counts down to its run-up. */
    public Strike planned;
    public float planIn;

    private final int[] ev = new int[32];
    private final float[] evs = new float[32];
    private int evn;

    private final long seed;
    /** Everything needed to run the same kick again for a replay: steps at which things were asked for. */
    private int step, scripts, playing;
    private final int[] atStep = new int[600], what = new int[600];
    private final float[] ax = new float[600], ay = new float[600];
    private Strike asked;
    private boolean replay;
    private float startClock, homeX;
    /** Set for the computer's kicks, whose run-up is longer. */
    public boolean longRun;

    public Kick(long seed) { this.seed = seed; rng = new Rng(seed); }

    private void note(int w, float x, float y) { if (!replay && scripts < 600) { atStep[scripts] = step; what[scripts] = w; ax[scripts] = x; ay[scripts++] = y; } }

    /** A fresh copy that plays itself exactly as this one went. */
    public Kick again() {
        Kick k = new Kick(seed);
        k.hasKeeper = hasKeeper; k.wallX = wallX; k.wallZ = wallZ; k.wallJump = wallJump; k.wallJumps = wallJumps;
        for (Thing o : things) k.things.add(o.copy());
        Keeper a = keeper, b = k.keeper;
        b.computer = a.computer; b.reaction = a.reaction; b.read = a.read; b.error = a.error; b.speed = a.speed; b.hands = a.hands; b.hang = a.hang;
        k.clock = startClock;
        k.setup(bx, bz, homeX);
        k.replay = true; k.scripts = scripts;
        System.arraycopy(atStep, 0, k.atStep, 0, scripts); System.arraycopy(what, 0, k.what, 0, scripts); System.arraycopy(ax, 0, k.ax, 0, scripts); System.arraycopy(ay, 0, k.ay, 0, scripts);
        k.asked = asked; k.longRun = longRun;
        // Skip the waiting: straight to just before the run-up.
        while (k.playing < k.scripts && k.what[k.playing] == 0 && k.playing + 1 < k.scripts && k.what[k.playing + 1] == 2) k.playing += 2;
        if (k.playing < k.scripts) { int skip = k.atStep[k.playing] - 150; for (int i = 0; i < skip; i++) k.step(); }
        k.evn = 0;
        return k;
    }

    private void script() {
        while (playing < scripts && atStep[playing] <= step) {
            int w = what[playing]; float x = ax[playing], y = ay[playing]; playing++;
            if (w == 0) run(); else if (w == 1) strike(asked.copy()); else if (w == 2) stopRun(); else keeper.steer(x, y);
        }
    }

    /** A person moves the keeper. */
    public void steer(float x, float y) { if (hasKeeper && phase != OVER) { note(3, x, y); keeper.steer(x, y); } }

    public void setup(float x, float z, float keeperHome) {
        bx = x; bz = z; homeX = keeperHome; startClock = clock; step = scripts = playing = 0; replay = false;
        ball.place(x, z);
        keeper.reset(keeperHome, rng);
        for (Thing o : things) { o.done = false; o.flash = 0; o.at(clock); }
        phase = WAIT; result = NONE; t = since = still = wallY = awayFor = netQuiet = 0; strike = null; runStarted = false;
        hitFrame = hitWall = crossed = false; through = scored = 0; planned = null; evn = 0; acc = 0;
        net.calm();
    }

    /** Stands n players between the ball and the goal, shifted sideways along the wall by off metres. */
    public void wall(int n, float off, float dist) {
        wallX = new float[n]; wallZ = new float[n];
        float d = U.len(bx, bz), ux = -bx / d, uz = -bz / d;
        for (int i = 0; i < n; i++) {
            float s = (i - (n - 1) / 2f) * 0.54f + off;
            wallX[i] = bx + ux * dist - uz * s; wallZ[i] = bz + uz * dist + ux * s;
        }
    }

    public void event(int e, float strength) { if (evn < ev.length) { ev[evn] = e; evs[evn++] = strength; } }
    public int events() { return evn; }
    public int eventKind(int i) { return ev[i]; }
    public float eventStrength(int i) { return evs[i]; }
    public void clearEvents() { evn = 0; }

    /** The kicker starts forward. */
    public void run() { if (phase == WAIT) { note(0, 0, 0); phase = RUN; t = 0; runStarted = true; strike = null; } }
    /** Finger lifted without a real swipe. */
    public void stopRun() { if (phase == RUN && strike == null) { note(2, 0, 0); phase = WAIT; t = 0; runStarted = false; } }

    public void strike(Strike s) {
        if (phase == WAIT) run();
        if (phase != RUN || strike != null) return;
        note(1, 0, 0);
        if (!replay) asked = s.copy();
        s.solve(bx, bz);
        strike = s;
        strikeAt = longRun ? LONG_RUN : Math.max(RUN_MIN, t + SWING);
    }

    /** 0..1 through the final swing, for the kicker's leg. -1 while still deciding. */
    public float swing() { return strike == null || phase != RUN ? -1 : U.clamp(1 - (strikeAt - t) / Math.max(SWING, 0.12f), 0, 1); }
    public boolean dead() { return phase == OVER; }

    public void advance(float dt) {
        acc += dt;
        while (acc >= Ball.DT) { acc -= Ball.DT; step(); }
    }

    private void step() {
        float dt = Ball.DT;
        if (replay) script();
        step++;
        clock += dt; t += dt;
        for (int i = 0; i < things.size(); i++) { Thing o = things.get(i); if (!o.done || o.kind == Thing.BOX) o.at(clock); o.flash = Math.max(0, o.flash - dt * 1.6f); }
        if (phase == WAIT) {
            if (hasKeeper) keeper.wait(clock);
            if (planned != null && (planIn -= dt) <= 0) { Strike s = planned; planned = null; longRun = true; run(); strike(s); }
        } else if (phase == RUN) {
            if (hasKeeper) keeper.wait(clock);
            if (strike != null && t >= strikeAt) {
                strike.launch(ball);
                phase = FLIGHT; t = 0; since = 0;
                event(E_KICK, U.clamp((strike.speed - 14) / 18, 0, 1));
            }
        }
        if (hasKeeper && phase >= FLIGHT) { keeper.think(ball, since); }
        if (hasKeeper) keeper.step();
        if (phase >= FLIGHT) { since += dt; fly(); }
        if (cloth) net.step(ball, dt, phase >= FLIGHT);
        if (phase == FLIGHT) judge();
    }

    private void fly() {
        if (hasKeeper && keeper.holding) {
            ball.x = keeper.hx; ball.y = Math.max(Goal.BALL + 0.02f, keeper.hy); ball.z = Keeper.Z + 0.1f; ball.wx = ball.wy = ball.wz = 0;
            return;
        }
        Ball b = ball;
        float px = b.x, py = b.y, pz = b.z;
        b.step();
        if (b.landed > 0.8f) event(E_BOUNCE, U.clamp(b.landed / 9, 0, 1));
        // The wall jumps as the ball leaves.
        float j = since - 0.07f;
        wallY = wallJumps && wallX.length > 0 && j > 0 && j < 0.62f ? wallJump * 4 * (j / 0.62f) * (1 - j / 0.62f) : 0;
        if (wallJumps && wallX.length > 0 && since >= 0.07f && since < 0.07f + Ball.DT) event(E_JUMP, 1);
        for (int i = 0; i < wallX.length; i++) if (Math.abs(b.z - wallZ[i]) < 0.6f && Thing.capsule(b, wallX[i], wallZ[i], 0.18f + wallY, 1.62f + wallY, 0.2f, 0.32f)) { hitWall = true; event(E_WALL, U.clamp(U.len(b.vx, b.vz) / 9, 0.3f, 1)); }
        for (int i = 0; i < things.size(); i++) {
            Thing o = things.get(i);
            int m = o.meet(b, pz, px, py);
            if (m == 1) { through++; scored += o.points; o.flash = 1; event(E_THROUGH, o.points); }
            else if (m == 2) event(E_BOX, U.clamp(b.speed() / 14, 0.2f, 1));
        }
        frame();
        if (hasKeeper && keeper.meet(b)) event(E_GLOVES, keeper.holding ? 0.5f : 1);
        if (!crossed && pz > -Goal.BALL && b.z <= -Goal.BALL && Math.abs(b.x) < Goal.HW && b.y < Goal.H) {
            crossed = true; inX = b.x; inY = b.y;
            event(E_GOAL, 1);
        }
        inNet(px, pz);
        if (b.z < Goal.BOARDS_Z + 0.15f && b.vz < 0 && b.y < Goal.BOARDS_H + 0.05f) { event(E_BOARDS, U.clamp(-b.vz / 20, 0, 1)); b.z = Goal.BOARDS_Z + 0.15f; b.bounce(0, 0, 1, 0.42f, 0.2f); }
        if (b.z < -30) { b.z = -30; b.vx = b.vz = 0; }
    }

    private void frame() {
        Ball b = ball;
        if (Math.abs(b.z) > 0.5f) return;
        float r = Goal.POST + Goal.BALL;
        for (int s = -1; s <= 1; s += 2) {
            float dx = b.x - s * (Goal.HW + Goal.POST), dz = b.z, l = U.len(dx, dz);
            if (b.y < Goal.H + Goal.POST && l < r && l > 1e-5f && b.vx * dx + b.vz * dz < 0) clang(dx / l, 0, dz / l, -(b.vx * dx + b.vz * dz) / l);
        }
        float dy = b.y - (Goal.H + Goal.POST), l = U.len(dy, b.z);
        if (Math.abs(b.x) < Goal.HW + Goal.POST && l < r && l > 1e-5f && b.vy * dy + b.vz * b.z < 0) clang(0, dy / l, b.z / l, -(b.vy * dy + b.vz * b.z) / l);
    }

    private void clang(float nx, float ny, float nz, float hard) {
        hitFrame = true;
        event(E_FRAME, U.clamp(hard / 18, 0.15f, 1));
        ball.bounce(nx, ny, nz, 0.62f, 0.05f);
    }

    /** The net gives, then holds. */
    private void inNet(float px, float pz) {
        Ball b = ball;
        if (b.z > 0.02f || b.z < -4 || Math.abs(b.x) > 5 || b.y > 3.4f) return;
        if (crossed) {
            float k = 420, c = 13, r = Goal.BALL;
            // Netting pulls the ball up but hardly throws it back.
            float hold = 10 * Ball.DT;
            if (b.z < -r * 2 && b.vz > 0.8f) b.vz -= (b.vz - 0.8f) * hold * 3;
            if (b.y < 0.13f) { b.vx -= b.vx * 1.5f * Ball.DT; b.vz -= b.vz * 1.5f * Ball.DT; }
            float p = -(b.z - r) - Goal.back(b.y);
            if (p > 0) { hitNet(-b.vz); b.vz += (k * p - c * b.vz) * Ball.DT; b.vx -= b.vx * 5 * Ball.DT; b.vy -= b.vy * 5 * Ball.DT; b.curl = b.dip = 0; }
            for (int s = -1; s <= 1; s += 2) {
                p = s * b.x + r - Goal.HW;
                if (p > 0 && b.z < -r) { hitNet(s * b.vx); b.vx += (-s * k * p - c * b.vx) * Ball.DT; b.vz -= b.vz * 4 * Ball.DT; }
            }
            p = b.y + r - Goal.H;
            if (p > 0 && b.z < -r) { hitNet(b.vy); b.vy += (-k * p - c * b.vy) * Ball.DT; b.vz -= b.vz * 4 * Ball.DT; }
            return;
        }
        // From outside: the side netting and the roof.
        float back = Goal.back(b.y);
        if (b.y < Goal.H && b.z > -back) for (int s = -1; s <= 1; s += 2) {
            float d = s * b.x - Goal.HW;
            if (d < Goal.BALL && d > -0.4f && s * px >= Goal.HW - 0.05f) { hitNet(-s * b.vx); b.x = s * (Goal.HW + Goal.BALL); if (s * b.vx < 0) b.vx *= -0.15f; b.vz *= 0.985f; }
        }
        if (b.z > -Goal.ROOF && Math.abs(b.x) < Goal.HW && b.y - Goal.BALL < Goal.H && b.y > Goal.H - 0.35f && b.vy < 0) { hitNet(-b.vy); b.y = Goal.H + Goal.BALL; b.vy *= -0.2f; b.vz = b.vz * 0.9f - 0.02f; }
        if (b.y < Goal.H && Math.abs(b.x) < Goal.HW && b.z < -back && b.z > -back - 0.3f && b.vz > 0) { hitNet(b.vz); b.z = -back - Goal.BALL; b.vz *= -0.15f; }
    }

    private float netQuiet;
    private void hitNet(float v) { if (v > 2 && since > netQuiet + 0.25f || since < netQuiet) { netQuiet = since; event(E_NET, U.clamp(v / 22, 0.15f, 1)); } }

    private void judge() {
        Ball b = ball;
        int r = NONE;
        if (crossed) r = GOAL;
        else if (hasKeeper && keeper.holding) r = SAVED;
        else if (b.z < -0.4f) r = hitFrame && !keeper.touched ? FRAME : hasKeeper && keeper.touched ? SAVED : WIDE;
        else {
            still = b.speed() < 1.2f ? still + Ball.DT : 0;
            boolean away = b.vz > 0.5f && since > 0.3f || Math.abs(b.x) > 9 || still > 0.2f || since > 4.5f;
            if (away) { if (away(b)) r = hasKeeper && keeper.touched ? SAVED : hitFrame ? FRAME : hitWall ? BLOCKED : WIDE; }
        }
        if (r != NONE) { result = r; phase = OVER; t = 0; event(E_OVER, r); }
    }

    /** Coming back out, unless it is only a bounce between the posts. */
    private float awayFor;
    private boolean away(Ball b) { awayFor += Ball.DT; if (awayFor < 0.22f) return false; awayFor = 0; return true; }
}
