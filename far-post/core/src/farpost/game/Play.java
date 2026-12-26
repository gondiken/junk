package farpost.game;

import java.util.ArrayList;
import java.util.List;

import farpost.Rng;
import farpost.U;
import farpost.gfx.Look;
import farpost.gfx.World;
import farpost.sim.Goal;
import farpost.sim.Keeper;
import farpost.sim.Kick;
import farpost.sim.Strike;
import farpost.sim.Swipe;
import farpost.sim.Thing;

/** Everything that happens on a pitch: duels, set pieces, targets and practice. */
public final class Play {
    public static final int DUEL = 0, PIECE = 1, TARGETS = 2, FREE = 3, SAVES = 4;
    /** Waiting for the player; ball live; afterwards; replay; all over. */
    static final int READY = 0, LIVE = 1, AFTER = 2, REPLAY = 3, DONE = 4;

    final App a;
    final int mode, place;
    final Rival rival;
    final Rng rng;
    Kick k, shown;
    /** True when the person kicks, false when they keep goal. */
    boolean mine = true;
    /** Whoever has just taken their place is given a little powder round the feet. */
    private boolean heap;
    int stage;
    float stageT, clock;
    // Duel.
    final boolean cup;
    int rounds, round;
    final List<Boolean> me = new ArrayList<Boolean>(), them = new ArrayList<Boolean>();
    boolean won, prizeNew;
    /** The very first rival, met one thing at a time: an open goal, then a wall. */
    final boolean lesson;
    /** What was worn before the prize. */
    int before;
    // Set pieces.
    int piece, tries;
    // Targets.
    int shot, score;
    final int[] shots = new int[10];
    boolean best;
    // Practice.
    float freeX = 2, freeZ = 22;
    boolean freeWall = true, freeKeeper = true;
    int stopped, facedHere, hard = 1;
    // What the finger is doing.
    final Swipe swipe = new Swipe();
    private int finger = -1;
    private boolean swiping;
    private boolean blocked;
    private float trailT = 9, anchorX, anchorY, atX, atY, lastTouch;
    private boolean pressing, direct;
    private boolean anchored;
    /** Whether the finger came down with the ball in the air, for how long it has pressed since, and how long ago it let go. */
    private boolean landed;
    private float pressT, freeT;
    private final float[] spot = new float[2];
    // The words after a kick.
    String word = "", detail = "";
    boolean good;
    private float slowT, targetX, targetY, arrival, bendM;
    private int replayCam;
    private float ballX, ballY, ballZ;
    private final float[] o = new float[3];
    private Look[] mates = new Look[World.WALL];

    Play(App a, int mode, int place, Rival rival, boolean cup, long seed) {
        this.a = a; this.mode = mode; this.place = place; this.rival = rival; this.cup = cup;
        rng = new Rng(seed);
        lesson = rival != null && rival.id == 0 && !cup && !a.save.beaten[0];
        rounds = cup ? 5 : lesson ? 3 : a.save.rounds;
        mine = mode != SAVES;
    }

    void enter() { a.world.visit(place); next(true); if (mode == DUEL || mode == TARGETS) a.sfx(Sfx.WHISTLE, 0.35f, 1, 0); }

    // ------------------------------------------------------------------ setting up a kick

    private float level() { return rival == null ? 0.4f : rival.levelAt(a.save.ease); }

    /** Straight to extra kicks after n rounds, level, for the tests. */
    void level(int n) { for (int i = 0; i < n; i++) { me.add(i != 1); them.add(i != 3); } round = n; next(false); }

    /** Metres added to the distance in extra kicks. Both have done equally well until then. */
    private float further() {
        float m = 0;
        if (goals(me) * 2 > rounds) m += 1.6f; else m -= 1.6f;
        for (int i = rounds; i < round && i < me.size(); i++) m += me.get(i) ? 1.6f : -1.6f;
        return m;
    }

    /** Lines up whatever comes next. */
    void next(boolean first) {
        stage = READY; stageT = 0; swiping = false; pressing = false; trailT = 9; slowT = 0; replayCam = 0; shown = null; heap = true;
        a.world.clearTrail(); a.world.powder.clear(first);
        long seed = rng.next();
        if (mode == PIECE) { k = Pieces.ALL[piece].set(seed); }
        else {
            k = new Kick(seed);
            float x, z;
            int wall; float off, jump = 0.35f;
            if (mode == TARGETS) {
                Rng r = new Rng(900 + place * 31 + shot);
                x = shot < 3 ? r.range(-2, 2) : r.range(-9, 9); z = 17.5f + shot * 0.7f + r.range(0, 1.5f); wall = shot < 4 ? 0 : 2 + (shot & 1); off = r.range(-0.4f, 0.4f);
                k.hasKeeper = false; targets(r);
            } else if (mode == FREE) { x = freeX; z = freeZ; wall = freeWall ? wallFor(x, z, 0.5f) : 0; off = Math.signum(x + 0.01f) * 0.35f; k.hasKeeper = freeKeeper; }
            else {
                float l = mode == SAVES ? hard * 0.4f : level();
                // Both players take each round from the same spot.
                Rng r = mode == SAVES ? rng : new Rng(seed0 + round * 7919L);
                x = r.range(-1, 1) * (4.5f + 7 * l); z = r.range(18, 21.5f + 6 * l);
                // Level after the last round: further out while both keep scoring, closer while both keep missing, until somebody settles it.
                if (mode == DUEL && round >= rounds) { z = U.clamp(z + further(), 14.5f, 29); x *= 0.75f; }
                wall = lesson && round < 2 ? round * 2 : wallFor(x, z, l); if (lesson && round == 0) x *= 0.4f; off = Math.signum(x + 0.01f) * r.range(0.15f, 0.55f); jump = U.lerp(0.25f, 0.45f, l);
            }
            k.wallJump = jump; k.wallJumps = true;
            float home = -Math.signum(x) * 0.22f;
            if (mine) { if (rival != null) rival.guard(k.keeper, a.save.ease); else k.keeper.skill(0.3f); }
            else {
                float l = mode == SAVES ? hard * 0.45f : level();
                Keeper q = k.keeper;
                Gear g = a.save.wears(Gear.GLOVES);
                q.computer = false; q.agility = 1.45f + 0.028f * g.a; q.hands = U.lerp(0.45f, 0.35f, l) + 0.009f * g.b;
            }
            k.setup(x, z, home);
            k.wall(wall, off, Math.min(9.15f, U.len(x, z) * 0.5f));
        }
        dress();
        frameUp();
        a.world.cam.cut();
        a.fade = first ? 1 : 0.8f;
    }
    long seed0;

    private static int wallFor(float x, float z, float l) { float angle = Math.abs(U.atan2(x, z)); int n = angle > 0.45f ? 2 : angle > 0.22f ? 3 : 4; return U.clampi(n + (l > 0.65f ? 1 : 0) - (z < 17 ? 1 : 0), 2, 5); }

    private void targets(Rng r) {
        // A big easy one, a middling one and a small one in a corner, never on top of each other.
        float[][] put = new float[3][];
        float[] size = {0.72f, 0.50f, 0.34f};
        for (int i = 0; i < 3; i++) for (int t = 0; t < 60; t++) {
            float x = i == 2 ? (r.chance(0.5f) ? 1 : -1) * r.range(2.8f, 3.2f) : r.range(-2.6f, 2.6f), y = i == 2 ? (r.chance(0.6f) ? r.range(1.8f, 2.0f) : 0.42f) : r.range(size[i] + 0.1f, 2.3f - size[i]);
            boolean ok = true;
            for (int j = 0; j < i; j++) if (U.dist(x, y, put[j][0], put[j][1]) < size[i] + size[j] + 0.1f) ok = false;
            if (!ok && t < 59) continue;
            put[i] = new float[]{x, y}; break;
        }
        for (int i = 0; i < 3; i++) k.things.add(Thing.disc(put[i][0], put[i][1], size[i], i + 1));
    }

    /** Who is on the pitch, and in what. */
    /** What the two sides wear. */
    private Look wearing, foes;

    void dress() {
        World w = a.world;
        Save s = a.save;
        Rival foe = rival != null ? rival : Rival.ALL[place * 4 + 1];
        w.kicker.on = true;
        wearing = s.me(false); foes = foe.look;
        // Two sides in nearly the same colours: the visitors turn their shirts round.
        if (U.colorDist(foes.shirt, wearing.shirt) < 90) { foes = foes.copy(); int c = foes.shirt; foes.shirt = foes.pattern == 0 ? foes.trim : foes.shirt2; foes.shirt2 = c; if (U.colorDist(foes.shirt, wearing.shirt) < 90) foes.shirt = U.luma(wearing.shirt) > 0.5f ? 0x7F3FCF : 0xFFF8EA; }
        w.kicker.look = mine ? wearing : foes;
        w.keeper.look = mine ? foe.inGoal() : s.me(true, foes.shirt);
        Look team = mine ? foes : wearing;
        for (int i = 0; i < World.WALL; i++) {
            Look l = team.copy();
            Rng r = new Rng(place * 97 + i + (mine ? 0 : 50));
            l.skin = r.i(Look.SKIN.length); l.hair = r.i(12); l.hairColor = r.i(5); l.number = 2 + (i * 3 + place) % 17; l.face = l.hair == 4 || l.hair == 6 || l.hair == 8 || l.hair == 10 ? 1 : r.i(3); l.beard = l.face == 2 && r.i(2) == 0;
            mates[i] = l; w.wall[i].look = l;
        }
        a.ball();
    }

    private void frameUp() {
        float asp = a.ui.w / a.ui.h;
        if (mine) { a.world.showNet = true; a.world.frameShot(k.bx, k.bz, asp, a.save.leftFoot ? -1 : 1); return; }
        a.world.frameSave(k.bx, k.bz, asp);
        a.world.showNet = stage != READY || stageT > (a.save.knowsSave ? 0.60f : 1.05f);
        // Over your own shoulder first, number and all, then up and back to see the whole goal.
        if (stage == READY && stageT < (a.save.knowsSave ? 0.45f : 0.9f)) a.world.cam.want(k.keeper.startX - 0.75f, 1.95f, Keeper.Z - 2.7f, k.keeper.startX - 0.1f, 1.25f, 4, Math.max(0.30f, 0.44f * asp));
    }

    // ------------------------------------------------------------------ fingers. x and y are 0..1 across the screen

    private boolean canKick() { return mine && (stage == READY || stage == LIVE) && k.strike == null && k.phase <= Kick.RUN; }

    /** Whether a touch here belongs to a button rather than to the ball. */
    boolean owns(Ui u, float x, float y) {
        if (stage == AFTER || stage == REPLAY) return true;
        if (x < u.x0 + 110 && y < u.top + 100) return true;
        boolean idle = stage == READY && !swiping;
        if (mode == SAVES && idle) return y > u.h - u.bottom - 112;
        return mode == FREE && idle && y > u.h - u.bottom - 190 && (x > u.x0 + 704 - 240 || x < u.x0 + 280 && y > u.h - u.bottom - 190);
    }

    void down(int id, float x, float y, float t) {
        if (finger >= 0) return;
        finger = id;
        pressing = true; atX = x; atY = y; anchorX = x; anchorY = y; anchored = landed = k.phase == Kick.FLIGHT; pressT = 0;
        direct = !mine && anchored && inGoal(x, y);
        if (canKick()) {
            swiping = true; trailT = 0;
            swipe.begin(x * a.ui.w, y * a.ui.h, t);
            stage = LIVE;
        } else if (!mine && stage == READY && stageT > 0.25f) {
            stage = LIVE; stageT = 0;
            Kick kk = k;
            Rival foe = rival != null ? rival : Rival.ALL[place * 4 + 1];
            farpost.sim.Kicker q = mode == SAVES ? new farpost.sim.Kicker(0.15f + hard * 0.4f, rng.f() * (0.4f + 0.3f * hard), 0.2f + hard * 0.38f) : foe.kicks(a.save.ease);
            kk.planned = q.choose(kk, rng);
            kk.planIn = rng.range(0.55f, 1.0f);
        }
    }

    void move(int id, float x, float y, float t) {
        if (id != finger) return;
        atX = x; atY = y;
        if (swiping) {
            swipe.add(x * a.ui.w, y * a.ui.h, t);
            // The run-up starts as soon as the finger means it.
            if (k.phase == Kick.WAIT && (anchorY - y) * a.ui.h > 0.035f * a.ui.w) k.run();
        }
        else if (!mine) guard();
    }

    void up(int id, float x, float y, float t) {
        if (id != finger) return;
        move(id, x, y, t);
        if (!mine && !direct && landed && stage == LIVE && k.phase == Kick.FLIGHT) press();
        finger = -1; pressing = false; freeT = 0;
        if (!swiping) return;
        swiping = false;
        if (!swipe.read(a.ui.w)) { k.stopRun(); stage = READY; trailT = 9; return; }
        aim(swipe.endX() / a.ui.w, swipe.endY() / a.ui.h);
        Save s = a.save;
        Gear boots = s.wears(Gear.BOOTS), ball = s.wears(Gear.BALL);
        Strike q = swipe.strike(o[0], o[1], 0.7f + 0.15f * s.touch);
        q.speed += 0.30f * boots.a; q.curl *= 1 + 0.03f * (boots.b + ball.b); q.dip += 0.22f * ball.a;
        k.strike(q);
        a.save.knowsKick = true;
        if (Math.abs(q.curl) > 4) a.save.knowsBend = true;
        trailT = 0;
    }

    void cancel() { if (swiping) { k.stopRun(); stage = READY; } swiping = pressing = false; finger = -1; trailT = 9; }

    /** Turns a point of the screen into a point of the goal. A finger still moving tends to overshoot, so just past the frame counts for a little less. */
    void aim(float sx, float sy) {
        a.world.onPlane(sx, sy, 0, o);
        float x = o[0], y = o[1];
        if (y < 0.16f) {
            // Below the line: along the grass in that direction.
            a.world.ray(sx, sy, o);
            float t = -a.world.cam.y / Math.min(-1e-4f, o[1]), gx = a.world.cam.x + o[0] * t, gz = a.world.cam.z + o[2] * t;
            if (gz > 0) x = k.bx + (gx - k.bx) * k.bz / Math.max(1.5f, k.bz - gz);
            // Finished near the goal it means low; a short flick just means that way, and higher the brisker it is.
            y = gz > 4.5f || gz < 0 ? U.lerp(0.6f, 1.9f, U.clamp((swipe.pace - 0.6f) / 2.6f, 0, 1)) : 0.05f;
        }
        if (y > 2.1f) y = 2.1f + (y - 2.1f) * 0.75f;
        if (Math.abs(x) > 3.3f) x = Math.signum(x) * (3.3f + (Math.abs(x) - 3.3f) * 0.8f);
        o[0] = U.clamp(x, -11, 11); o[1] = Math.min(y, 5.5f);
    }

    /** Whether a point of the screen lies on the goal, or past any side of it but the grass. */
    private boolean inGoal(float sx, float sy) { a.world.aimPlane(sx, sy, Keeper.Z, o); return o[2] > 0 && o[1] > -0.2f; }

    /** A tap or flick made just before the ball is struck still counts: the keeper has guessed. */
    private void early(boolean corner) {
        float dx = (atX - anchorX) * a.ui.w / 720, dy = (atY - anchorY) * a.ui.h / 720;
        if (corner) { a.world.aimPlane(atX, atY, Keeper.Z, o); k.steer(o[0], o[1]); a.save.knowsSave = true; }
        else if (U.len(dx, dy) >= 0.045f) reach(dx, dy);
        else press();
    }

    /** A drag moves the gloves by so much from where they were. A flick a third of the screen wide gets to the post. On this side of the goal, right is minus x. */
    private void reach(float dx, float dy) {
        float g = 10.8f * (0.7f + 0.15f * a.save.touch);
        steer((k.keeper.state == Keeper.READY ? k.keeper.x : k.keeper.fromX) - dx * g, 1.05f - dy * g * 0.62f);
        a.save.knowsSave = true;
    }

    /** Sends the keeper to a point. Sent nearly to where the ball is coming, the keeper stretches part of the rest of the way. */
    private void steer(float x, float y) {
        if (k.phase == Kick.FLIGHT) {
            float far = U.dist(x, y, targetX, targetY), pull = STRETCH * U.smooth(1.1f, 0.5f, far);
            x = U.lerp(x, targetX, pull); y = U.lerp(y, targetY, pull);
        }
        k.steer(x, y);
    }
    private static final float STRETCH = 0.50f;

    /** A press low on the screen that goes nowhere still means that side. */
    private void press() {
        Keeper q = k.keeper;
        a.world.project(q.x, 1.05f, Keeper.Z, spot);
        a.world.onPlane(atX, spot[1], Keeper.Z, o);
        if (q.state == Keeper.READY && Math.abs(o[0] - q.x) > 0.5f) { k.steer(o[0], 1.05f); a.save.knowsSave = true; }
    }

    /** Moves the gloves. Only once the ball is on its way; before that the finger just rests. */
    private void guard() {
        if (stage != LIVE || k.phase != Kick.FLIGHT) return;
        if (direct) {
            // Touched in the goal itself: go exactly there.
            if (!pressing) return;
            a.world.aimPlane(atX, atY, Keeper.Z, o);
            steer(o[0], o[1]);
        } else {
            float w = a.ui.w, dx = (atX - anchorX) * w / 720, dy = (atY - anchorY) * a.ui.h / 720;
            if (!pressing) return;
            if (U.len(dx, dy) < 0.045f) { if (landed && pressT > 0.12f) press(); return; }
            reach(dx, dy);
        }
        a.save.knowsSave = true;
    }

    // ------------------------------------------------------------------ time

    void frame(float dt, boolean live, int pw, int ph) {
        clock += dt; stageT += live ? dt : 0; trailT += dt;
        World w = a.world;
        float asp = pw / (float) ph;
        if (stage == REPLAY) { replay(live ? dt : 0, asp, pw, ph); return; }
        float sp = 1;
        // The first shots faced hang in the air until the keeper has been moved.
        if (teaching() && slowT < 3.2f) { sp = 0.10f; slowT += dt; }
        float sd = live ? dt * sp : 0;
        boolean snap = stageT <= dt * 1.5f && stage == READY;
        int was = k.phase;
        freeT += dt;
        if (!mine && !anchored && pressing) { float e = U.ease(3.5f, dt); anchorX += (atX - anchorX) * e; anchorY += (atY - anchorY) * e; }
        k.advance(sd);
        if (was < Kick.FLIGHT && k.phase >= Kick.FLIGHT) struck();
        if (!mine && stage == LIVE && k.phase == Kick.FLIGHT) {
            if (!anchored) {
                // A finger already waiting in a corner of the goal means that corner.
                anchored = true;
                boolean corner = inGoal(atX, atY) && Math.abs(o[0] - k.keeper.x) > 0.9f;
                if (pressing) direct = corner;
                else if (freeT < 0.5f) early(corner);
            }
            pressT += dt;
            guard();
        }
        events(k, 1);
        if (stage == LIVE && k.phase == Kick.OVER) finish();
        w.pose(k, !mine, mine ? !a.save.leftFoot : place % 3 != 1 || rival == null || rival.slot % 3 != 2, sd, snap);
        if (heap && sd > 0) { heap = false; w.heaps(); }
        guide(dt);
        camera(live ? dt : 0, asp);
        w.draw(k, sd, pw, ph);
        if (!closing || !pressing) w.keepAim();
        if (live && stage == AFTER && stageT > hold()) on();
    }

    private boolean teaching() { return !mine && !a.save.knowsSave && stage == LIVE && k.phase == Kick.FLIGHT && k.since > 0.16f; }

    private float hold() { return mode == PIECE && !Pieces.ALL[piece].done(k) ? 1.35f : mode == TARGETS ? 1.6f : mine && k.result == Kick.GOAL ? 4.2f : 2.6f; }

    private void struck() {
        Strike s = k.strike;
        targetX = s.aimX; targetY = s.aimY; arrival = 0;
        float d = U.len(k.bx - s.aimX, k.bz);
        arrival = d / (s.speed * 0.88f);
        bendM = Math.abs(s.curl) * arrival * arrival / 8;
        if (mine) { a.save.kicks++; a.save.fastest = Math.max(a.save.fastest, s.speed * 3.6f); }
        else a.save.faced++;
        float hard = U.clamp((s.speed - 14) / 16, 0.25f, 1); World w = a.world; w.turfBits(k.bx, k.bz, hard); a.sfx(Sfx.PUFF, 0.5f * hard, 1.05f, 0);
        float back = U.len(k.bx, k.bz); w.powder.burst(k.bx + k.bx / back * 0.12f, 0.13f, k.bz + k.bz / back * 0.12f, (int) (900 * hard), 3.4f * hard, 0.9f, 0.24f, 1.2f, w.trail, w.trail2, w.colours(w.kicker.look)[0]);
        a.world.cam.shake = 0.35f;
        a.buzz(mine ? 18 : 9, mine ? 150 : 70);
    }

    /** Where round the kicker the camera stands while they celebrate. */
    private float orbit;

    /** The camera is moving in on a save. */
    private boolean closing;

    private void camera(float dt, float asp) {
        World w = a.world;
        closing = false;
        frameUp();
        if (mine && stage == AFTER && k.result == Kick.GOAL && stageT > 0.55f && mode != TARGETS) {
            // The ball is in: now the one who put it there, from the side their face is on.
            World.Actor p = w.kicker; float dx = w.cam.x - p.x, dz = w.cam.z - p.z, d = Math.max(0.5f, U.len(dx, dz)), far = U.clamp(d, 3.9f, 4.7f), go = U.smooth(0.55f, 1.2f, stageT);
            if (stageT - dt <= 0.55f) orbit = U.atan2(dx, dz);
            float off = U.wrap(orbit - p.facing()), to = U.clamp(off, -0.55f, 0.55f) - off; orbit += U.clamp(to * 3, -2.2f, 2.2f) * go * dt;
            w.cam.want(p.x + U.sin(orbit) * far, 1.60f, p.z + U.cos(orbit) * far, p.x, 1.10f, p.z, 0.36f); w.cam.glide(U.lerp(3, 7.5f, go), dt); return;
        }
        if (mine && k.phase >= Kick.FLIGHT) {
            // Lean in after the ball.
            // Passing beside and above the kicker, never through them.
            float d = U.len(k.bx, k.bz), past = a.save.leftFoot ? -0.5f : 0.5f, e = 0.10f, cx = w.cam.wx + past * k.bz / d, cy = w.cam.wy, cz = w.cam.wz - past * k.bx / d;
            w.cam.want(U.lerp(cx, 0, e), U.lerp(cy, 3.2f, e), U.lerp(cz, 3, e), U.lerp(w.cam.wtx, k.ball.x, 0.10f), w.cam.wty, 0, w.cam.wHalf * 0.97f);
        }
        if (!mine && k.phase >= Kick.FLIGHT && (k.keeper.state == Keeper.DIVE && !k.keeper.standing && k.keeper.t > k.keeper.push || k.phase == Kick.OVER)) {
            // The feet have left the grass: down and in, so that the dive and whatever the gloves meet fill the picture.
            float x = U.clamp(U.lerp(k.keeper.x, k.phase == Kick.OVER ? k.keeper.x : k.ball.x, 0.35f), -3.4f, 3.4f);
            w.cam.want(x * 0.72f, 3.1f, -6.6f, x * 0.92f, 1.05f, 0.6f, Math.max(0.24f, 0.44f * asp)); w.cam.wCut = -2.6f;
            closing = true; w.cam.glide(5.5f, dt); return;
        }
        w.cam.glide(k.phase >= Kick.FLIGHT ? 1.8f : 5, dt);
    }

    /** The ring that shows where the ball is coming, for as long as it is wanted. */
    private void guide(float dt) {
        World w = a.world;
        w.markA = 0;
        if (mine) {
            // Where the finger is pointing, drawn in the goal itself; it stays while the ball flies.
            if (swiping && swipe.read(a.ui.w)) { aim(swipe.endX() / a.ui.w, swipe.endY() / a.ui.h); w.markX = o[0]; w.markY = Math.max(0.15f, o[1]); w.markR = 0.30f; w.markA = 0.95f; }
            else if (stage == LIVE && k.strike != null && (k.phase < Kick.FLIGHT || k.ball.z > 0.5f)) { w.markX = k.strike.aimX; w.markY = Math.max(0.15f, k.strike.aimY); w.markR = 0.30f; w.markA = 0.7f; }
            return;
        }
        if (stage != LIVE || k.phase != Kick.FLIGHT || k.ball.z < Keeper.Z || k.keeper.touched) return;
        float l = mode == SAVES ? hard * 0.4f : level(), g = a.save.guide == 0 ? 0 : a.save.guide == 2 ? 1 : 1 - U.smooth(0.30f, 0.62f, l);
        if (g <= 0) return;
        float left = U.clamp(1 - k.since / Math.max(0.2f, arrival), 0, 1);
        w.markX = targetX; w.markY = Math.max(0.15f, targetY); w.markR = 0.24f + 0.75f * left; w.markA = g * 0.9f * U.smooth(0.05f, 0.15f, k.since);
    }

    private void events(Kick q, float vol) {
        farpost.gfx.Powder pow = a.world.powder;
        for (int i = 0; i < q.events(); i++) {
            int e = q.eventKind(i);
            float s = q.eventStrength(i), pan = U.clamp(q.ball.x * 0.12f, -0.7f, 0.7f) * (mine ? 1 : -1);
            boolean re = q != k; float x = q.ball.x, y = q.ball.y, z = q.ball.z;
            switch (e) {
                case Kick.E_KICK: a.sfx(s > 0.5f ? Sfx.SHOT : Sfx.KICK, (0.65f + 0.35f * s) * vol, 0.95f + 0.1f * a.rng.f(), 0); break;
                case Kick.E_BOUNCE: a.sfx(Sfx.BOUNCE, 0.15f + 0.6f * s, 0.95f + 0.1f * a.rng.f(), pan); if (s > 0.25f) a.world.turfBits(q.ball.x, q.ball.z, s * 0.6f); break;
                case Kick.E_FRAME: a.sfx(Sfx.POST, (0.4f + 0.6f * s) * vol, 0.94f + 0.1f * a.rng.f(), pan); a.world.cam.shake = 0.3f + 0.4f * s; a.world.rang = 0.4f + 0.6f * s; if (!re) a.buzz(24, 190); pow.burst(x, y, z, (int) (300 + 400 * s), 2.5f + 2 * s, 0.4f, 0.22f, 1.1f, 0xFFFFFF, a.world.trail, a.world.trail2); break;
                case Kick.E_NET: a.sfx(Sfx.NET, (0.3f + 0.6f * s) * vol, 0.92f + 0.14f * a.rng.f(), pan); if (s > 0.3f) pow.burst(x, y, z, (int) (260 * s), 1.6f, 0.3f, 0.2f, 1, a.world.trail, a.world.trail2); break;
                case Kick.E_GLOVES: a.sfx(Sfx.GLOVES, 0.85f * vol, s > 0.7f ? 1.08f : 0.92f, pan); if (!re) a.buzz(mine ? 14 : 30, mine ? 90 : 210); { a.sfx(Sfx.PUFF, 0.45f * vol, 1.1f, pan); Look g = a.world.keeper.look; pow.burst(q.ball.x, q.ball.y, Keeper.Z + 0.1f, (int) (260 + 420 * s), 2.2f + 2.4f * s, 0.5f, 0.26f, 1.1f, g.gloves, g.shirt, a.world.trail); } break;
                case Kick.E_WALL: { a.sfx(Sfx.BODY, 0.8f * vol, 1, pan); a.sfx(Sfx.PUFF, 0.4f * vol, 1.2f, pan); int[] c = a.world.colours(a.world.wall[0].look); pow.burst(x, y, z + 0.1f, 520, 3, 0.8f, 0.26f, 1.1f, c[0], c[1], a.world.trail); } break;
                case Kick.E_GOAL: if (!re) { a.world.cheer = mine ? 1 : 0.35f; if (mine) a.buzz(40, 160); } if (mode != TARGETS && mine) { goalBurst(x, y, z); a.sfx(Sfx.PUFF, 0.9f * vol, 0.9f, pan); } else if (!mine) pow.burst(x, y, z - 0.6f, 240, 2.4f, 0.4f, 0.16f, 0.6f, foes.shirt, a.world.trail); break;
                case Kick.E_THROUGH: a.sfx(Sfx.RING, 0.8f * vol, 0.94f + 0.12f * Math.min(4, q.through), pan); if (!re) a.buzz(16, 110); pow.burst(q.ball.x, q.ball.y, q.ball.z, 420, 2.6f, 0.8f, 0.24f, 1, a.world.tone.pigment[4], a.world.trail, a.world.trail2); break;
                case Kick.E_BOX: a.sfx(Sfx.WOOD, (0.4f + 0.6f * s) * vol, 0.92f + 0.16f * a.rng.f(), pan); break;
                case Kick.E_CATCH: a.sfx(Sfx.NET, (0.12f + 0.3f * s) * vol, 0.72f + 0.10f * a.rng.f(), pan); break;
                case Kick.E_BOARDS: a.sfx(Sfx.BOARDS, (0.3f + 0.6f * s) * vol, 1, pan); break;
                default:
            }
        }
        q.clearEvents();
    }

    /** In: whatever the ball brought goes up in the net, in the colours of whoever put it there. */
    private void goalBurst(float x, float y, float z) {
        World w = a.world; int[] c = w.colours(w.kicker.look); int own = c[0], legs = c[1], alt = c[2]; int[] p = w.tone.pigment;
        w.powder.burst(x, y, z - 0.9f, 1500, 5.2f, 1.2f, 0.55f, 1.9f, own, w.trail, legs, w.trail2, alt);
        w.powder.burst(x * 0.9f, y * 0.8f + 0.3f, z - 0.5f, 900, 6.5f, 2.2f, 0.42f, 1.7f, p[0], p[1], p[2], p[3], p[4], p[5]);
    }

    // ------------------------------------------------------------------ results

    private void finish() {
        stage = AFTER; stageT = 0;
        Save s = a.save;
        int r = k.result;
        if (mine) blocked = r == Kick.BLOCKED;
        boolean corner = r == Kick.GOAL && Math.abs(k.inX) > 2.65f && k.inY > 1.6f;
        if (mine) {
            good = r == Kick.GOAL;
            word = r == Kick.GOAL ? (corner ? "Top corner!" : k.hitFrame ? "In off the frame!" : k.keeper.touched ? "Just enough!" : "Goal!")
                : r == Kick.SAVED ? "Saved" : r == Kick.FRAME ? (Math.abs(k.ball.x) < 3.3f ? "Off the bar" : "Off the post") : r == Kick.BLOCKED ? "Into the wall" : k.ball.y > 2.4f && Math.abs(k.ball.x) < 4.9f ? "Over the bar" : Math.abs(k.ball.x) < 4.7f ? "Just wide" : "Wide";
            int kmh = Math.round(k.strike.speed * 3.6f);
            detail = kmh + " km/h" + (bendM > 0.35f ? ", bending " + tenth(bendM) + " m" : "");
            if (mode == DUEL) { if (r == Kick.SAVED) kept++; else if (r == Kick.BLOCKED) walled++; else if (!good && k.ball.y > 2.4f && Math.abs(k.ball.x) < 4.9f) over++; else if (!good) wide++; }
            if (good) { s.goals++; if (corner) s.corners++; }
            if (r == Kick.GOAL && k.hitFrame || r == Kick.FRAME) s.framed++;
            if (r != Kick.BLOCKED) s.bendiest = Math.max(s.bendiest, bendM);
        } else {
            good = r != Kick.GOAL;
            word = r == Kick.GOAL ? (corner ? "Nothing to be done" : k.keeper.touched ? "So close" : "Goal for " + (rival == null ? "them" : rival.name))
                : r == Kick.SAVED ? (k.keeper.holding ? "Held!" : "Saved!") : r == Kick.FRAME ? "Off the frame" : r == Kick.BLOCKED ? "Into the wall" : "Wide of goal";
            detail = Math.round(k.strike.speed * 3.6f) + " km/h";
            if (r == Kick.SAVED) s.saved++;
        }
        if (mode == PIECE) {
            Pieces.Piece p = Pieces.ALL[piece];
            tries++;
            good = p.done(k);
            if (good) {
                word = tries == 1 ? "First time!" : "Done!"; detail = tries == 1 ? "" : "In " + tries + " tries";
                prizeNew = !s.pieces[piece]; s.pieces[piece] = true;
                a.sfx(Sfx.WIN, 0.55f, 1, 0);
            } else {
                word = p.need == Pieces.THROUGH_ALL ? (k.through > 0 ? "Nearly" : "Not quite") : p.need == Pieces.FRAME && k.crossed ? "In! But not off the frame" : p.need == Pieces.SCORE_THROUGH && k.crossed ? "In, but through the ring first" : word;
                detail = p.hint.length() > 0 && tries >= 2 ? p.hint : "";
            }
        } else if (mode == TARGETS) {
            shots[shot] = k.scored; score += k.scored; good = k.scored > 0;
            word = k.scored == 0 ? "Missed" : k.scored == 1 ? "One point" : k.scored == 2 ? "Two points" : "Three points";
        } else if (mode == DUEL) (mine ? me : them).add(r == Kick.GOAL);
        else if (mode == SAVES) { facedHere++; if (r != Kick.GOAL) stopped++; }
        boolean happy = mode == PIECE || mode == TARGETS ? good : r == Kick.GOAL && mine || r == Kick.SAVED && !mine;
        float crowd = 0.35f + 0.6f * a.world.place.crowd;
        if (happy) { a.sfx(Sfx.CHEER, crowd, 1, 0); a.world.cheer = Math.max(a.world.cheer, 0.8f); }
        else if (r == Kick.GOAL) a.sfx(Sfx.CLAP, crowd * 0.7f, 1, 0);
        else if (r == Kick.FRAME || r == Kick.SAVED || r == Kick.WIDE && Math.abs(k.ball.x) < 4.7f) a.sfx(Sfx.AWW, crowd * 0.8f, 1, 0);
        s.write();
    }

    static String tenth(float v) { int t = Math.round(v * 10); return t / 10 + "." + t % 10; }

    /** Moves on from a finished kick. */
    private void on() {
        if (mode == DUEL) {
            if (mine) mine = false; else { mine = true; round++; }
            if (decided()) { over(); return; }
        } else if (mode == PIECE) { if (good) { finished(); return; } }
        else if (mode == TARGETS) {
            if (++shot >= 10) {
                finished();
                best = score > a.save.targets[place]; a.save.targets[place] = Math.max(score, a.save.targets[place]); a.save.write();
                a.sfx(Sfx.WIN, 0.6f, 1, 0);
                return;
            }
        }
        next(false);
    }

    private void finished() { stage = DONE; stageT = 0; a.scene(App.HAPPY); a.fade = 0.8f; }

    private int kept, walled, over, wide;
    /** After a defeat: what most of the missed kicks had in common, and what would change it. */
    String why() {
        int most = Math.max(Math.max(kept, walled), Math.max(over, wide));
        if (most < 1 || goals(me) >= goals(them)) return rival.name + " scored " + goals(them) + " of " + them.size() + ". Drag towards the ring to reach further.";
        String n = most == 1 ? "One" : most == 2 ? "Two" : most == 3 ? "Three" : most == 4 ? "Four" : most == 5 ? "Five" : "Several";
        return most == over ? n + (most == 1 ? " kick" : " kicks") + " went over the bar. End the swipe a little lower." : most == wide ? n + (most == 1 ? " kick" : " kicks") + " missed the goal. End the swipe inside the posts."
            : most == walled ? n + (most == 1 ? " kick" : " kicks") + " hit the wall. Bend the swipe round it." : "The keeper reached " + n.toLowerCase() + ". Aim nearer a post, and swipe faster.";
    }

    /** For looking at the end of a duel without playing it. */
    void finishAs(boolean win) { for (int i = 0; i < 4; i++) { me.add(win || i > 2); them.add(!win || i == 1); } over(); }

    static int goals(List<Boolean> l) { int n = 0; for (boolean b : l) if (b) n++; return n; }

    /** Over when nobody can catch up any more; level after the last round means one more each until it is settled. */
    boolean decided() {
        int m = goals(me), t = goals(them), ml = Math.max(0, rounds - me.size()), tl = Math.max(0, rounds - them.size());
        if (me.size() > rounds || them.size() > rounds) return me.size() == them.size() && m != t;
        return m > t + tl || t > m + ml;
    }

    private void over() {
        stage = DONE; stageT = 0;
        won = goals(me) > goals(them);
        Save s = a.save;
        s.duels++; if (won) s.duelsWon++;
        s.played[rival.id]++;
        int kind = won && cup ? Gear.KIT : rival.prizeKind;
        before = s.worn[kind];
        if (won) { s.wins[rival.id]++; prizeNew = !s.beaten[rival.id]; s.beaten[rival.id] = true; }
        if (cup) a.cupPlayed(won);
        // Something new goes straight on; the old piece is one touch away.
        boolean cupKit = cup && a.cup.champion == -1;
        if (cupKit) s.worn[Gear.KIT] = 9 + a.cup.id; else if (won && prizeNew) { kind = rival.prizeKind; before = s.worn[kind]; s.worn[kind] = rival.prize; }
        s.write();
        a.sfx(won ? Sfx.WIN : Sfx.CLAP, 0.8f, 1, 0);
        a.scene(won && prizeNew && !cupKit && kind == Gear.GLOVES ? App.GLOVES : won && prizeNew ? App.WITH_PRIZE : won ? App.HAPPY : App.BEATEN);
        a.fade = 0.8f;
    }

    // ------------------------------------------------------------------ replay

    void startReplay() {
        if (k.phase != Kick.OVER) return;
        shown = k.again();
        stage = REPLAY; stageT = 0;
        a.world.clearTrail(); a.world.powder.clear(false); a.world.markA = 0; a.fade = 0.7f;
        ballX = shown.ball.x; ballY = shown.ball.y; ballZ = shown.ball.z;
    }

    private void replay(float dt, float asp, int pw, int ph) {
        World w = a.world;
        float s = shown.phase == Kick.FLIGHT ? (shown.ball.z < 4 ? 0.28f : 0.5f) : shown.phase == Kick.OVER ? 0.5f : 0.8f;
        boolean snap = stageT <= dt * 1.5f;
        shown.advance(dt * s);
        events(shown, 0.55f);
        w.pose(shown, !mine, mine ? !a.save.leftFoot : place % 3 != 1 || rival == null || rival.slot % 3 != 2, dt * s, snap);
        float e = snap ? 1 : U.ease(16, dt);
        ballX = U.lerp(ballX, shown.ball.x, e); ballY = U.lerp(ballY, shown.ball.y, e); ballZ = U.lerp(ballZ, shown.ball.z, e);
        float side = -Math.signum(k.ball.x + 0.01f), half = Math.max(0.24f, 0.36f * asp);
        int c = replayCam % 3;
        if (c == 0) { w.cam.want(side * 5.2f, 1.7f, 5.5f, ballX, 0.5f + ballY * 0.9f, ballZ, half * (0.9f + 0.04f * Math.abs(ballZ - 5.5f) * 0.2f)); }
        else if (c == 1) { w.cam.want(k.ball.x * 0.3f - side * 0.5f, 1.0f, -3.9f, ballX * 0.6f, 0.8f + ballY * 0.4f, 7, 0.34f); w.cam.wCut = -2.6f; }
        else { float d = U.len(k.bx, k.bz); w.cam.want(ballX + k.bx / d * 2.6f, Math.max(0.8f, ballY + 0.55f), ballZ + 2.7f, ballX * 0.7f, ballY * 0.75f + 0.3f, ballZ - 3, 0.36f); }
        if (snap) w.cam.cut(); else w.cam.glide(14, dt);
        w.draw(shown, dt * s, pw, ph);
        if (shown.phase == Kick.OVER && shown.t > 0.75f || stageT > 14) { stage = AFTER; stageT = 0.6f; replayCam++; snapBack(); }
    }

    private void snapBack() { a.fade = 0.7f; a.world.clearTrail(); camera(0, a.ui.w / a.ui.h); a.world.cam.cut(); }

    // ------------------------------------------------------------------ what is drawn over the pitch

    void hud(Ui u, float dt) {
        if (a.paused) { u.enabled = false; }
        float cx = u.w / 2, top = u.top;
        if (stage == DONE) { a.menus.after(this); return; }
        if (u.round("pause", u.x0 + 56, top + 44, 36)) { a.tap(); a.paused = true; cancel(); return; }
        if (mode == DUEL) board(u, cx, top);
        else if (mode == PIECE) { Pieces.Piece p = Pieces.ALL[piece]; u.patch(cx - 230, top, 460, 92); a.menus.task(p, cx - 180, top + 46, 60); u.fit(p.name, cx + 34, top + 32, 32, 350, Ui.LIGHT, 1, 1); u.fit(p.task(), cx + 34, top + 66, 24, 350, Ui.SKY, 1, 1); }
        else if (mode == TARGETS) { u.patch(cx - 230, top, 460, 92); u.text(score + (score == 1 ? " point" : " points"), cx, top + 34, 34, Ui.LIGHT, 1, 1); for (int i = 0; i < 10; i++) { int v = i < shot || i == shot && stage >= AFTER ? shots[i] : -1; if (v < 0) u.ring(cx - 171 + i * 38, top + 70, 9, 2.2f, Ui.FAINT, 1); else u.circle(cx - 171 + i * 38, top + 70, 9, v == 0 ? Ui.DIM : v == 1 ? Ui.SKY : v == 2 ? Ui.SUN : 0xFF5C4A, 1); if (i == shot) u.ring(cx - 171 + i * 38, top + 70, 14, 3, Ui.LIGHT, 0.8f); } }
        else if (mode == SAVES) { u.patch(cx - 190, top, 380, 92); u.text("Saved " + stopped + " of " + facedHere, cx, top + 46, 32, Ui.LIGHT, 1, 1); }
        boolean idle = stage == READY && !swiping;
        if (mode == FREE && idle) free(u);
        if (mode == SAVES && idle) { float y = u.h - u.bottom - 104; u.patch(u.x0 + 60, y, 600, 96); int d = u.stepper("Shots", new String[]{"Gentle", "Firm", "Fierce"}[hard], u.x0 + 88, y + 12, 544, 150); if (d != 0) { a.tap(); hard = U.clampi(hard + d, 0, 2); mine = false; next(false); } }

        swipeLine(u);
        if (idle) hints(u, cx);
        if (mode == TARGETS && mine && (stage == READY || stage == LIVE)) for (farpost.sim.Thing d : k.things) { float[] s = new float[2]; if (!d.done && a.world.project(d.x, d.y, d.z, s)) u.over("" + d.points, s[0] * u.w, s[1] * u.h, 34, Ui.LIGHT, 1, 1); }
        if (!mine && stage == LIVE) dive(u);
        if (stage == AFTER) {
            float e = U.smooth(0, 0.22f, stageT), y = u.h * 0.205f + top * 0.3f;
            u.over(word, cx, y + 14 * (1 - e), 68, good ? Ui.HOT : Ui.LIGHT, e, 1);
            if (detail.length() > 0) u.note(detail, cx, y + 64, 27, e);
            if (stageT > 0.35f) {
                float by = u.h - u.bottom - 104;
                if (u.button("Replay", "play", cx - 250, by, 240, 84, false)) { a.tap(); startReplay(); return; }
                if (u.button(mode == PIECE && !good ? "Again" : "Next", "fwd", cx + 10, by, 240, 84, true)) { a.tap(); on(); return; }
            }
        }
        if (stage == REPLAY) {
            u.note("Replay", cx, top + 150, 30, 0.9f);
            float by = u.h - u.bottom - 104;
            if (u.button("Other view", "eye", cx - 270, by, 260, 84, false)) { a.tap(); replayCam++; startReplay(); return; }
            if (u.button("Done", "check", cx + 10, by, 260, 84, true)) { a.tap(); stage = AFTER; stageT = 0.6f; replayCam++; snapBack(); on(); }
        }
    }

    /** The score in the colours of the two shirts, with each side's kicks counted outwards from the middle. */
    private void board(Ui u, float cx, float top) {
        int n = Math.max(rounds, Math.max(me.size(), them.size()) + (stage == READY || stage == LIVE ? (mine ? me : them).size() >= rounds ? 1 : 0 : 0)), first = Math.max(0, n - 7), show = n - first;
        float pip = show > 6 ? 21 : show > 5 ? 24 : 29, dot = show > 6 ? 9.5f : 11, half = 78 + show * pip + 58, c = Math.max(u.x0 + 112 + half, Math.min(cx, u.x0 + 704 - half)), y = top + 44;
        u.patch(c - half, top - 4, half * 2, 98);
        u.text("-", c, y - 2, 44, Ui.DIM, 1, 1);
        Integer own = null;
        for (int r = 0; r < 2; r++) {
            List<Boolean> l = r == 0 ? me : them;
            float d = r == 0 ? -1 : 1, fx = c + d * (half - 34);
            Look k = r == 0 ? wearing : foes; Integer apart = own;
            int col = Ui.legible(r == 1 ? apart : null, k.shirt, k.pattern == 0 ? k.trim : k.shirt2, k.shorts);
            boolean turn = (stage == READY || stage == LIVE) && (r == 0) == mine;
            own = col; u.text("" + goals(l), c + d * 40, y, 64, col, 1, 1);
            if (r == 0) a.menus.swatch(a.save.wears(Gear.KIT), fx, y, 46); else a.menus.head(rival.id, fx, y, 42);
            for (int i = 0; i < show; i++) {
                float px = c + d * (88 + i * pip);
                int j = i + first;
                if (j < l.size()) { if (l.get(j)) u.circle(px, y, dot, col, 1); else { u.line(px - 6, y - 6, px + 6, y + 6, 5, Ui.DIM, 1); u.line(px - 6, y + 6, px + 6, y - 6, 5, Ui.DIM, 1); } }
                else if (turn && j == l.size()) { u.circle(px, y, dot, Ui.SUN, 1); u.ring(px, y, dot + 1, 2.4f, Ui.LIGHT, 1); }
                else u.circle(px, y, 6, Ui.FAINT, 0.8f);
            }
        }
    }

    /** A little map of the pitch: drag the ball to where the kick should be. */
    private void free(Ui u) {
        float mw = 236, mh = 176, x = u.x0 + 704 - mw, y = u.h - u.bottom - mh - 8;
        u.patch(x, y, mw, mh);
        u.rect(x + 12, y + 12, mw - 24, mh - 24, 22, a.world.tone.grassA, 0.9f);
        float gx = x + mw / 2, sx = (mw - 24) / 42f, sz = (mh - 24) / 34f, gy = y + 20;
        u.rect(gx - Goal.HW * sx, gy - 5, Goal.HW * 2 * sx, 6, 2, 0xFFFDF6, 1);
        u.frame(gx - 20.16f * sx, gy, 40.32f * sx, 16.5f * sz, 2, 2.5f, 0xFFFDF6, 0.7f);
        u.circle(gx + freeX * sx, gy + freeZ * sz, 11, 0xFFFDF6, 1); u.ring(gx + freeX * sx, gy + freeZ * sz, 14, 3, Ui.SUN, 1);
        float[] f = u.dragIn(x, y, mw, mh);
        if (f != null) {
            float nx = U.clamp((x + f[0] * mw - gx) / sx, -14, 14), nz = U.clamp((y + f[1] * mh - gy) / sz, 11, 29);
            if (U.dist(nx, nz, freeX, freeZ) > 0.25f) { freeX = nx; freeZ = nz; next(false); a.fade = 0; }
        }
        float bx = u.x0 + 16, by = u.h - u.bottom - 184;
        u.patch(bx, by, 258, 176);
        if (u.toggle("Wall", freeWall, bx + 20, by + 12, 218)) { a.tap(); freeWall = !freeWall; next(false); a.fade = 0; }
        if (u.toggle("Keeper", freeKeeper, bx + 20, by + 90, 218)) { a.tap(); freeKeeper = !freeKeeper; next(false); a.fade = 0; }
    }

    private void swipeLine(Ui u) {
        if (!mine || trailT > 0.55f && !swiping || swipe.n < 2) return;
        float al = swiping ? 0.9f : 0.9f * (1 - trailT / 0.55f);
        for (int i = 1; i < swipe.n; i++) {
            float t = i / (float) swipe.n;
            u.line(swipe.px[i - 1], swipe.py[i - 1], swipe.px[i], swipe.py[i], 4 + 9 * t, a.world.trail, al * (0.15f + 0.6f * t));
        }
        u.circle(swipe.endX(), swipe.endY(), 15, Ui.INK, al); u.circle(swipe.endX(), swipe.endY(), 12, 0xFFFDF6, al);
    }

    /** Shows by doing, never by telling. */
    private void hints(Ui u, float cx) {
        float in = U.smooth(0.2f, 0.6f, stageT);
        if (!mine) {
            // A ring under the thumb: press, and the kicker comes.
            float q = U.smooth(a.save.knowsSave ? 0.45f : 0.9f, a.save.knowsSave ? 0.7f : 1.3f, stageT), y = padY(u), r = 62, p = clock % 1.5f / 1.5f;
            u.ring(cx, y, r + 6 + 46 * p, 5, 0xFFFDF6, q * 0.8f * (1 - p));
            u.alpha = q; u.sun(cx, y, r, false); u.alpha = 1;
            u.icon("glove", cx, y, 78, Ui.INK, q);
            return;
        }
        // On a puzzle, the last try stays on the glass, to be bettered.
        if (mode == PIECE && tries > 0 && swipe.n > 1) for (int i = 1; i < swipe.n; i++) if ((i & 3) < 2) u.line(swipe.px[i - 1], swipe.py[i - 1], swipe.px[i], swipe.py[i], 5, a.world.trail, 0.5f * in);
        boolean curve = a.save.knowsKick && !a.save.knowsBend && k.wallX.length > 0 && (blocked || a.save.kicks >= 4);
        if (a.save.knowsKick && !curve) return;
        // A ghost finger: down on the ball, away to the goal, and round the wall if there is one.
        float[] b = new float[2], g = new float[2];
        float side = -Math.signum(k.bx + 0.01f);
        if (!a.world.project(k.bx, 0.15f, k.bz, b) || !a.world.project(curve ? side * 1.6f : -1.7f, 1.5f, 0, g)) return;
        float c = clock % 2.4f, t = U.smooth(0.45f, 1.25f, c), al = in * U.smooth(2.3f, 1.7f, c), bow = curve ? 0.17f * side : 0, lx = b[0] * u.w, ly = b[1] * u.h, dx = 0, dy = -1;
        u.ring(lx, ly, 40 + 34 * U.smooth(0.45f, 0, c), 6, 0xFFFDF6, in * (c < 0.45f ? 1 : U.smooth(0.8f, 0.45f, c)));
        for (int i = 1; i <= 24; i++) {
            float q = i / 24f * t, x = (U.lerp(b[0], g[0], q) + bow * 4 * q * (1 - q)) * u.w, y = U.lerp(b[1], g[1], q) * u.h, l = U.len(x - lx, y - ly);
            if (l > 0.01f) { dx = (x - lx) / l; dy = (y - ly) / l; }
            u.line(lx, ly, x, y, 6 + 9 * i / 24f, a.world.trail, al * 0.75f);
            lx = x; ly = y;
        }
        fingertip(u, lx, ly, al);
        if (t > 0.98f) for (int i = -1; i < 2; i += 2) u.line(lx + dx * 52, ly + dy * 52, lx + dx * 28 + dy * 24 * i, ly + dy * 28 - dx * 24 * i, 8, 0xFFFDF6, al);
    }
    private static void fingertip(Ui u, float x, float y, float al) { u.circle(x, y, 27, Ui.INK, al); u.circle(x, y, 23, 0xFFFDF6, al); }

    private float padY(Ui u) { return u.h * 0.80f; }

    /** While in goal: a line from thumb to finger, and for a first save a ghost showing where to go. */
    private void dive(Ui u) {
        if (pressing && !direct && k.phase <= Kick.FLIGHT) {
            float x0 = anchorX * u.w, y0 = anchorY * u.h, x = atX * u.w, y = atY * u.h;
            u.ring(x0, y0, 46, 4, 0xFFFDF6, 0.6f);
            if (k.phase == Kick.FLIGHT && U.dist(x0, y0, x, y) > 14) u.line(x0, y0, x, y, 9, a.world.trail, 0.7f);
            u.circle(x, y, 20, 0xFFFDF6, 0.6f);
        }
        if (!teaching()) return;
        float[] b = new float[2], g = new float[2];
        if (!a.world.project(k.keeper.x, 1.0f, Keeper.Z, b) || !a.world.project(targetX, Math.max(0.3f, targetY), Keeper.Z, g)) return;
        float c = slowT % 1.1f, t = U.smooth(0.1f, 0.7f, c), al = U.smooth(1.1f, 0.8f, c), x = U.lerp(b[0], g[0], t) * u.w, y = U.lerp(b[1], g[1], t) * u.h;
        u.line(b[0] * u.w, b[1] * u.h, x, y, 12, a.world.trail, al * 0.8f);
        fingertip(u, x, y, al);
    }

    /** What the phone's back button does here. */
    void back() { if (stage == DONE) a.leave(); else if (stage == REPLAY) { stage = AFTER; stageT = 0.6f; snapBack(); } else { cancel(); a.paused = true; } }
}
