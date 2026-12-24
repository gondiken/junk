package knot.game;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.Callable;
import knot.audio.Sfx;
import knot.gfx.*;
import knot.sim.*;

/** One hole being played: aiming, shots, puffs of air, the rival's shots and the camera. */
public final class Play implements Ball.Ear {
    public static final int FLYOVER = 0, AIM = 1, SWING = 2, FLIGHT = 3, REST = 4, OVER = 5;
    private static final int TRAIL = 900;

    /** One of the two players on this hole. */
    public static final class Side {
        public Ball ball;
        public int strokes;
        public boolean holed;
        /** Metres from the hole at rest, for the nearest-the-hole decider. */
        public float away = 999;
        final float[] rot = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        final float[] tx = new float[TRAIL], ty = new float[TRAIL], tz = new float[TRAIL];
        int trail;
        float fade, struck = 99;
        World.Ware ware;
        boolean lost;
        float shown = 1;
    }

    private final App app;
    private final World world;
    public final Hole hole;
    public final Side me = new Side(), them = new Side();
    /** Playing against somebody, or alone; and whether this is the one-shot decider. */
    public final boolean duel, decider;
    public int phase = FLYOVER;
    public float time;
    /** 1 you, 2 them, 3 shared, once OVER. */
    public int winner;
    /** While the first page is showing over the tee. */
    public boolean home;
    private final float rivalAim, rivalPower;
    private final java.util.Random hand;
    private Future<Caddie.Plan> thinking;
    private final ExecutorService pool;

    // Aiming
    public int club;
    private float facing, dir, power, pullX, pullY, look, zoom = 1, landX, landZ, landR, pathMax;
    private boolean pulling, gazing;
    private int finger = -1, finger2 = -1;
    private float fx, fy, f2x, f2y, gazeFacing, gazeLook, pinch0, zoom0, lie;
    private final float[] arcX = new float[260], arcY = new float[260], arcZ = new float[260];
    private int arc;
    private float swingT, hitIn = 0.2f;
    private final Golfer mine, theirs;
    private Caddie.Plan plan;
    private boolean ready;
    private float ghost;

    // In flight
    private float left, themWait, rest, speedUp = 1;
    public int puffs;
    private boolean swept, landed;
    private final float[][] puff = new float[4][];
    private static final int CHIPS = 90;
    private final float[][] chips = new float[CHIPS][];
    private int chipAt;
    private float pinLean, pinV;
    private final float[] drift = new float[16 * 4];

    // Camera
    private float cx, cy, cz, lx, ly, lz, vcx, vcy, vcz, vlx, vly, vlz;
    private boolean cameraSet;
    /** Seconds since your ball came to rest. */
    private float quiet;
    private float heading;

    public Play(App app, World world, Hole hole, boolean duel, boolean decider, float rivalAim, float rivalPower, long seed, ExecutorService pool, boolean home) {
        this.app = app; this.world = world; this.hole = hole; this.duel = duel; this.decider = decider; this.rivalAim = rivalAim; this.rivalPower = rivalPower;
        this.pool = pool;
        this.home = home;
        hand = new java.util.Random(seed);
        for (Side s : new Side[]{me, them}) {
            s.ball = new Ball(hole);
            s.ball.ear = this;
            s.ball.place(hole.teeX, hole.teeZ);
        }
        // The rival plays from a little further on and to the right, so that both can stand to their balls.
        float td = (float) Math.atan2(hole.route.get(1)[0] - hole.teeX, hole.teeZ - hole.route.get(1)[1]), ts = (float) Math.sin(td), tc = (float) Math.cos(td);
        them.ball.place(hole.teeX + tc * 1.75f + ts * 2.4f, hole.teeZ + ts * 1.75f - tc * 2.4f);
        mine = new Golfer(world, hole, 0);
        theirs = new Golfer(world, hole, duel ? app.rivalFace() : 1);
        theirs.lefty = true;
        me.ball.gear = app.gear(Gear.BALLS).good;
        me.ware = app.ballWare;
        them.ware = app.rivalBall;
        for (int i = 0; i < 16; i++) drift[i * 4 + 3] = -1;
        if (home) phase = AIM;
        walkIn = false;
        aim();
    }

    /** The same hole carried on after the graphics had to be made again. */
    Play again(World w) {
        Play p = new Play(app, w, w.hole(), duel, decider, rivalAim, rivalPower, hand.nextLong(), pool, home);
        Side[] a = {me, them}, b = {p.me, p.them};
        for (int i = 0; i < 2; i++) {
            b[i].strokes = a[i].strokes; b[i].holed = a[i].holed; b[i].away = a[i].away; b[i].lost = a[i].lost;
            if (a[i].ball.state == Ball.SUNK) { b[i].holed = true; b[i].away = 0; }
            // A ball in the air is played again from where it last lay.
            if (a[i].ball.moving()) { b[i].strokes--; b[i].ball.place(a[i].tx[0], a[i].tz[0]); } else b[i].ball.place(a[i].ball.x, a[i].ball.z);
        }
        p.phase = phase == OVER ? OVER : AIM;
        p.time = time;
        p.winner = winner;
        p.aim();
        return p;
    }

    private static float hypot(float a, float b) { return (float) Math.sqrt(a * a + b * b); }
    public float toCup(Side s) { return hypot(s.ball.x - hole.cupX, s.ball.z - hole.cupZ); }

    // ---- Taking turns ----------------------------------------------------------------------------------------

    /** Gets the next shot ready for both. */
    private void aim() {
        Ball b = me.ball;
        float[] t = Caddie.target(hole, b.x, b.z);
        facing = dir = (float) Math.atan2(t[0] - b.x, b.z - t[1]);
        club = Caddie.club(hole, b.x, b.z, hypot(t[0] - b.x, t[1] - b.z));
        power = 0; look = 0; zoom = 1;
        pulling = gazing = false;
        finger = finger2 = -1;
        speedUp = 1;
        rest = 0;
        ghost = 0;
        mine.ready(b.x, b.z, dir, club == Club.PUTTER, walkIn);
        walkIn = true;
        if (duel) {
            Ball o = them.ball;
            float od = (float) Math.atan2(hole.cupX - o.x, o.z - hole.cupZ), across = (o.x - b.x) * (float) Math.cos(dir) + (o.z - b.z) * (float) Math.sin(dir);
            // Stands on the side away from your line, and out of the picture once done.
            theirs.lefty = across >= 0;
            if (them.holed) theirs.rest(hole.cupX + (float) Math.cos(dir) * 4.2f + (float) Math.sin(dir) * 2, hole.cupZ + (float) Math.sin(dir) * 4.2f - (float) Math.cos(dir) * 2, (float) Math.atan2(b.x - hole.cupX, b.z - hole.cupZ));
            else theirs.beside(o.x, o.z, od);
        }
        think();
    }

    private void think() {
        thinking = null;
        if (!duel || them.holed) return;
        final float x = them.ball.x, z = them.ball.z;
        thinking = pool.submit(new Callable<Caddie.Plan>() { public Caddie.Plan call() { return new Caddie(hole).find(x, z, 1); } });
    }

    private float lieOf(Side s, int c) { return Club.lie(hole, s.ball.x, s.ball.z, c); }
    private float reach() { return 1 + 0.010f * app.gear(Gear.CLUBS).good; }

    /** Works out where the shot being aimed would come down, in still air. */
    private void preview() {
        Ball b = scout == null ? scout = new Ball(hole) : scout;
        b.place(me.ball.x, me.ball.z);
        b.steady = true;
        lie = lieOf(me, club);
        arc = 0;
        Club.hit(b, club, dir, power, lie, reach());
        if (club == Club.PUTTER) {
            // On the flat it would run this far; the slope is left to the eye.
            float v = b.speed(), d = 0, grip = hole.inside(1, me.ball.x, me.ball.z) > 0 ? 0.062f : 0.15f;
            while (v > 0.1f) { d += v * 0.02f; v -= grip * (1 + 0.075f * v) * hole.gravity * 0.02f; }
            landX = me.ball.x + (float) Math.sin(dir) * d; landZ = me.ball.z - (float) Math.cos(dir) * d;
            return;
        }
        int k = 0;
        while (b.state == Ball.AIR && b.age < 14) {
            if (k++ % 12 == 0 && arc < arcX.length) { arcX[arc] = b.x; arcY[arc] = b.y; arcZ[arc++] = b.z; }
            float was = b.vy;
            b.step();
            if (was < 0 && b.vy > 0) break;
        }
        landX = b.x; landZ = b.z;
        if (arc < arcX.length) { arcX[arc] = b.x; arcY[arc] = b.y; arcZ[arc++] = b.z; }
    }
    private Ball scout;
    private boolean walkIn;

    private void release() {
        hitIn = club == Club.PUTTER ? 0.13f + 0.1f * power : 0.15f + 0.08f * power;
        swingT = 0;
        mine.aim(dir, power, club == Club.PUTTER);
        mine.swing(hitIn);
        phase = SWING;
        app.sound.play(Sfx.SWISH, 0.25f + 0.5f * power, 0.8f + 0.3f * power);
    }

    private void strike(Side s, int c, float d, float p, float l, float strong) {
        s.strokes++;
        s.trail = 0;
        s.fade = 1;
        s.struck = 0;
        if (s == me) landed = false;
        s.lost = false;
        Club.hit(s.ball, c, d, p, l, strong);
        boolean sand = l < 0.9f && c != Club.PUTTER, mine = s == me;
        app.sound.play(c == Club.PUTTER ? Sfx.PUTT : c == Club.WOOD ? Sfx.DRIVE : Sfx.IRON, (mine ? 1 : 0.4f) * (0.35f + 0.65f * p), 0.94f + 0.1f * hand.nextFloat());
        if (sand) app.sound.play(Sfx.SAND, mine ? 0.7f : 0.25f, 1);
        if (mine) app.tick(0.3f + 0.7f * p);
        float[] col = s == me ? world.leafColour() : world.leafColour();
        if (c != Club.PUTTER) for (int i = 0; i < 5 + 9 * p; i++) chip(s.ball.x, s.ball.y, s.ball.z, s.ball.vx * 0.06f, 2.2f + 2 * p, s.ball.vz * 0.06f, 2.2f, col, 0.05f + 0.05f * hand.nextFloat());
    }

    /** What the rival means to do, once it has thought. */
    private void themPlan() {
        try {
            plan = thinking == null ? null : thinking.get();
        } catch (Exception e) { plan = null; }
        if (plan == null) plan = new Caddie(hole).find(them.ball.x, them.ball.z, 1);
        thinking = null;
        theirs.ready(them.ball.x, them.ball.z, plan.dir, plan.club == Club.PUTTER, false);
    }

    /** The rival's stance, backswing and strike, counted down by themWait. */
    private void themTurn(float dt) {
        if (plan == null) themPlan();
        float was = themWait;
        themWait -= dt;
        boolean putt = plan.club == Club.PUTTER;
        float show = clamp((putt ? 0.35f : 0.25f) + plan.power, 0, 1);
        if (themWait > 0.2f) theirs.aim(plan.dir, show * Noise.smooth(1.05f, 0.35f, themWait), putt);
        else if (was > 0.2f) theirs.swing(0.2f);
        if (themWait < 0) themStrike();
    }

    private void themStrike() {
        Caddie.Plan p = plan;
        plan = null;
        theirClub = p.club;
        boolean putt = p.club == Club.PUTTER;
        // The first plan is a good one; a hand that is less than sure spreads it.
        float a = (float) hand.nextGaussian() * rivalAim * (putt ? 0.75f : 1), q = 1 + (float) hand.nextGaussian() * rivalPower * (putt ? 1.1f : 1);
        strike(them, p.club, p.dir + clamp(a, -2.2f * rivalAim, 2.2f * rivalAim), Math.min(1, p.power * clamp(q, 0.7f, 1.3f)), Club.lie(hole, them.ball.x, them.ball.z, p.club), 1);
    }

    private static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }

    /** Whether the hole can still change hands. */
    private boolean settled() {
        if (!duel) return me.holed || me.strokes >= 12;
        if (decider) return me.strokes > 0 && them.strokes > 0;
        if (me.holed && them.holed) return true;
        if (me.holed && them.strokes >= me.strokes) return true;
        if (them.holed && me.strokes >= them.strokes) return true;
        return me.strokes >= 10 && them.strokes >= 10;
    }

    /** From which side the last picture of a hole is taken. */
    private float stage, stageX, stageZ;

    private void finish() {
        phase = OVER;
        time = 0;
        if (!duel) winner = me.holed ? 1 : 0;
        else if (decider) winner = me.holed && them.holed ? 1 : me.away <= them.away ? 1 : 2;
        else if (me.holed && them.holed) winner = me.strokes < them.strokes ? 1 : me.strokes > them.strokes ? 2 : 3;
        else winner = me.holed ? 1 : them.holed ? 2 : 3;
        // Both stand by the flag, one on each side, and take it as it went. Whoever is there already stays there.
        stage = (float) Math.atan2(cx - hole.cupX, cz - hole.cupZ);
        float dx = mine.x() - hole.cupX, dz = mine.z() - hole.cupZ, d = hypot(dx, dz), side = -1;
        boolean here = d > 0.8f && d < 2.4f;
        if (here) {
            float a = (float) Math.atan2(dz, -dx), b = (float) Math.atan2(-dz, dx);
            side = Math.abs(turn(a - stage)) < Math.abs(turn(b - stage)) ? -1 : 1;
            stage = side < 0 ? a : b;
        } else { d = 1.2f; dx = -(float) Math.cos(stage) * d; dz = (float) Math.sin(stage) * d; }
        mine.lefty = theirs.lefty = false;
        // Only a winner jumps for joy and only a loser sulks; after a shared hole both feel the same.
        int lost = hole.seed % 2 == 0 ? Pose.SAD : Pose.UPSET;
        mine.feel(winner == 1 ? Pose.GLAD : winner == 3 ? Pose.PROUD : lost, hole.cupX + dx, hole.cupZ + dz, stage - side * 0.25f);
        if (duel) theirs.feel(winner == 2 ? Pose.GLAD : winner == 3 ? Pose.PROUD : lost, hole.cupX - dx / d * 1.4f, hole.cupZ - dz / d * 1.4f, stage + side * 0.25f);
        stageX = hole.cupX + (duel ? (dx - dx / d * 1.4f) * 0.4f : dx * 0.3f); stageZ = hole.cupZ + (duel ? (dz - dz / d * 1.4f) * 0.4f : dz * 0.3f);
        app.sound.play(winner == 1 ? Sfx.GOOD : winner == 3 ? Sfx.EVEN : Sfx.SOFT, 0.8f, 1);
        app.holeOver(this);
    }

    /** Puts a lost ball back where it last touched dry land; that costs a stroke. */
    private void recover(Side s) {
        if (s.ball.state == Ball.LOST) {
            s.strokes++;
            s.lost = true;
            s.away = 500;
            float x = s.ball.safeX, z = s.ball.safeZ;
            s.ball.place(x, z);
        } else s.away = s.holed ? 0 : toCup(s);
        s.shown = 0;
    }

    // ---- Every frame -----------------------------------------------------------------------------------------

    private float lastDt;
    public void step(float dt) {
        lastDt = dt;
        time += dt;
        world.time += dt;
        me.struck += dt; them.struck += dt;
        for (Prop p : hole.props) p.knocked += dt;
        me.shown = Math.min(1, me.shown + dt * 2.5f); them.shown = Math.min(1, them.shown + dt * 2.5f);
        pinV += (-pinLean * 90 - pinV * 5) * dt;
        pinLean += pinV * dt;
        fly(dt);
        switch (phase) {
            case FLYOVER: if (time > 2.9f) { phase = AIM; time = 0; } break;
            case AIM:
                ghost += dt;
                // A ball at the very edge of the hole is simply tapped in.
                if (tap && time > 0.45f) { tap = false; power = 0.012f + 0.05f * me.away; release(); }
                break;
            case SWING: {
                swingT += dt;
                if (swingT >= hitIn) {
                    home = false;
                    app.begun();
                    app.save.shots++;
                    strike(me, club, dir, power, lieOf(me, club), reach());
                    heading = dir;
                    puffs = club == Club.PUTTER ? 0 : 2;
                    swept = false;
                    themWait = duel && !them.holed ? 1.2f : -1;
                    phase = FLIGHT;
                    left = 0;
                    rest = 0;
                }
                break;
            }
            case FLIGHT: {
                if (themWait >= 0) themTurn(dt);
                // Once yours is home, theirs need not dawdle.
                boolean alone = !me.ball.moving() && them.ball.moving();
                boolean high = me.ball.state == Ball.AIR && me.struck > 0.7f && (me.ball.vy > 0 || me.ball.y - hole.height(me.ball.x, me.ball.z) > 7);
                speedUp += ((alone ? 2f : high ? 1.3f : 1) - speedUp) * Math.min(1, dt * 3);
                left += dt * speedUp;
                while (left >= Ball.DT) { left -= Ball.DT; one(me); one(them); }
                trail(me); trail(them);
                if (!me.ball.moving() && !them.ball.moving() && themWait < 0) {
                    rest += dt;
                    if (rest > (me.ball.state == Ball.SUNK || them.ball.state == Ball.SUNK ? 1.1f : 0.65f)) next();
                } else rest = 0;
                break;
            }
            case REST: if (time > 0.3f) next(); break;
            default:
        }
        golfers(dt);
        camera(dt);
    }

    private void golfers(float dt) {
        if (phase == AIM && !tap) mine.aim(dir, pulling ? power : demo(), club == Club.PUTTER);
        if (phase == FLYOVER || phase == AIM || phase == SWING) { mine.watch(me.ball.x, me.ball.y, me.ball.z); theirs.watch(me.ball.x, me.ball.y + 0.8f, me.ball.z); }
        else if (phase == FLIGHT) {
            if (me.struck > 0.15f) mine.watch(me.ball.x, me.ball.y, me.ball.z);
            Ball o = them.struck < 60 && them.ball.moving() ? them.ball : me.ball;
            if (themWait < 0 || themWait > 1.1f) theirs.watch(o.x, o.y, o.z);
        }
        mine.step(dt); theirs.step(dt);
        mine.done(); theirs.done();
    }

    private void next() {
        for (Side s : new Side[]{me, them}) if (s.struck < 60) { s.holed |= s.ball.state == Ball.SUNK; if (!s.holed) recover(s); else s.away = 0; s.struck = 99; }
        if (settled()) { finish(); return; }
        if (me.holed || me.strokes >= 10 && duel) {
            // Only the rival is left to play.
            phase = FLIGHT;
            rest = 0;
            think();
            themWait = 1.4f;
            return;
        }
        phase = AIM;
        time = 0;
        aim();
        tap = !decider && me.away < 0.8f && hole.inside(1, me.ball.x, me.ball.z) > 0;
        if (tap) { club = Club.PUTTER; facing = dir = (float) Math.atan2(hole.cupX - me.ball.x, me.ball.z - hole.cupZ); }
    }
    private boolean tap;

    private void one(Side s) {
        Ball b = s.ball;
        if (!b.moving()) return;
        b.step();
        // The ball turns as it goes.
        float wx = b.sx, wy = b.sy, wz = b.sz, w = (float) Math.sqrt(wx * wx + wy * wy + wz * wz);
        if (w > 0.01f) {
            // Shown at the speed its drawn size would roll, so it never strobes.
            float a = Math.min(w * 0.19f, 34) * Ball.DT;
            spin(s.rot, wx / w, wy / w, wz / w, a);
        }
    }

    private static void spin(float[] r, float x, float y, float z, float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a), k = 1 - c;
        float[] m = {c + x * x * k, x * y * k - z * s, x * z * k + y * s, y * x * k + z * s, c + y * y * k, y * z * k - x * s, z * x * k - y * s, z * y * k + x * s, c + z * z * k}, o = new float[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) o[i * 3 + j] = m[i * 3] * r[j] + m[i * 3 + 1] * r[3 + j] + m[i * 3 + 2] * r[6 + j];
        System.arraycopy(o, 0, r, 0, 9);
    }

    private void trail(Side s) {
        if (!s.ball.moving() || s.trail >= TRAIL) return;
        if (s.trail > 0 && Math.abs(s.tx[s.trail - 1] - s.ball.x) + Math.abs(s.ty[s.trail - 1] - s.ball.y) + Math.abs(s.tz[s.trail - 1] - s.ball.z) < 0.25f) return;
        s.tx[s.trail] = s.ball.x; s.ty[s.trail] = s.ball.y; s.tz[s.trail++] = s.ball.z;
    }

    // ---- Sounds and splinters --------------------------------------------------------------------------------

    public void heard(int what, float v, float x, float y, float z, Prop on) {
        float d = world.cam.distance(x, y, z), near = clamp(26 / (d + 8), 0.12f, 1), p = 0.94f + 0.12f * hand.nextFloat();
        if (x == me.ball.x && z == me.ball.z) landed = true;
        switch (what) {
            case Ball.BOUNCE: app.sound.play(Sfx.TURF, near * (0.25f + v), p); dust(x, y, z, world.leafColour(), (int) (v * 9), 2); break;
            case Ball.GRASS: app.sound.play(Sfx.ROUGH, near * (0.3f + v), p); dust(x, y, z, new float[]{0.42f, 0.44f, 0.22f}, (int) (v * 10), 2); break;
            case Ball.SAND: app.sound.play(Sfx.SAND, near * (0.4f + v), p); dust(x, y, z, new float[]{0.95f, 0.76f, 0.46f}, 14, 3); break;
            case Ball.WOOD: app.sound.play(Sfx.KNOCK, near * (0.3f + v), p); dust(x, y, z, new float[]{0.80f, 0.56f, 0.32f}, (int) (3 + v * 10), 3); break;
            case Ball.SPRING: app.sound.play(Sfx.SPRING, near * (0.5f + v * 0.5f), p); dust(x, y, z, Ui.HOLLY, 8, 3); break;
            case Ball.BRASS: app.sound.play(Sfx.BRASS, near * (0.3f + v * 0.7f), p); break;
            case Ball.SPLASH: app.sound.play(hole.world == 6 ? Sfx.CLOUD : Sfx.SPLASH, Math.max(0.35f, near) * (0.5f + v * 0.5f), p); dust(x, y, z, hole.world == 6 ? new float[]{1, 0.93f, 0.9f} : new float[]{0.75f, 0.88f, 0.9f}, 26, 6); break;
            case Ball.DROP: app.sound.play(Sfx.CUP, Math.max(0.6f, near), 1); app.tick(0.8f); dust(x, hole.cupY + 0.2f, z, Ui.BRASS, me.holed || me.strokes != 1 ? 18 : 60, me.strokes == 1 ? 6 : 4); break;
            case Ball.LIP: app.sound.play(Sfx.KNOCK, 0.4f, 1.3f); app.tick(0.3f); break;
            case Ball.FLAG: app.sound.play(Sfx.PIN, Math.max(0.4f, near), p); pinV += 3 + v * 8; break;
            default:
        }
    }

    private void dust(float x, float y, float z, float[] c, int n, float up) {
        for (int i = 0; i < n; i++) chip(x, y, z, 0, up, 0, 2.2f, c, 0.05f + 0.07f * hand.nextFloat());
    }
    private void chip(float x, float y, float z, float vx, float vy, float vz, float spread, float[] c, float r) {
        chips[chipAt++ % CHIPS] = new float[]{x, y, z, vx + (hand.nextFloat() - 0.5f) * spread, vy * (0.4f + 0.8f * hand.nextFloat()), vz + (hand.nextFloat() - 0.5f) * spread, 0, r, hand.nextFloat() * 6, c[0], c[1], c[2]};
    }

    private void fly(float dt) {
        float[] g = new float[3];
        for (int i = 0; i < CHIPS; i++) {
            float[] q = chips[i];
            if (q == null) continue;
            q[6] += dt; q[8] += dt * 9;
            q[4] -= hole.gravity * 0.7f * dt;
            for (int k = 0; k < 3; k++) { q[3 + k] *= 1 - 1.2f * dt; q[k] += q[3 + k] * dt; }
            hole.ground(q[0], q[2], g);
            float y = Math.max(g[0], hole.water);
            if (q[1] < y + 0.02f) { q[1] = y + 0.02f; q[3] *= 0.8f; q[5] *= 0.8f; q[4] = 0; q[8] -= dt * 9; }
            if (q[6] > 1.6f) chips[i] = null;
        }
        for (int i = 0; i < puff.length; i++) if (puff[i] != null) { puff[i][6] += dt; if (puff[i][6] > 1.1f) puff[i] = null; }
    }

    // ---- Fingers ---------------------------------------------------------------------------------------------

    private final float[] pr = new float[3];

    public void down(int id, float x, float y) {
        if (phase == FLYOVER && time > 0.4f) { time = 2.9f; return; }
        if (phase == AIM && finger >= 0 && finger2 < 0 && !pulling) {
            finger2 = id;
            f2x = x; f2y = y;
            pinch0 = hypot(fx - x, fy - y) + 1;
            zoom0 = zoom;
            return;
        }
        if (finger >= 0 || tap) return;
        finger = id;
        fx = x; fy = y;
        swept = false;
        if (phase == AIM) {
            world.cam.project(me.ball.x, me.ball.y, me.ball.z, pr);
            float by = (1 - pr[1]) / 2 * app.ui.height;
            pulling = y > by - 60 || home;
            gazing = !pulling;
            gazeFacing = facing; gazeLook = look;
            pullX = pullY = 0;
        }
    }

    public void move(int id, float x, float y) {
        if (id == finger2) {
            f2x = x; f2y = y;
            return;
        }
        if (id != finger) return;
        float dx = x - fx, dy = y - fy;
        if (phase == AIM && finger2 >= 0) {
            zoom = clamp(zoom0 * pinch0 / (hypot(x - f2x, y - f2y) + 1), 1, 14);
            return;
        }
        if (phase == AIM && pulling) {
            pullX = dx; pullY = dy;
            float l = hypot(dx, dy), max = Math.min(230, app.ui.height * 0.29f), was = power;
            power = clamp((l - 16) / (max - 16), 0, 1);
            if (dy < 0 && -dy > Math.abs(dx)) power = 0;
            // Half as much turn as the finger makes: fine enough for a far flag.
            float a = (float) Math.atan2(dx, Math.max(dy, 24));
            dir = facing - clamp(a, -1.3f, 1.3f) * 0.42f * clamp(l / 60, 0, 1);
            if ((int) (power * 20) != (int) (was * 20)) app.tick(0.12f);
            if (power > 0) preview();
        } else if (phase == AIM && gazing) {
            facing = dir = gazeFacing + dx * 0.0042f;
            look = clamp(gazeLook + dy / 260, 0, 1.15f);
        } else if (phase == FLIGHT && !swept && puffs > 0 && me.ball.state == Ball.AIR && me.struck > 0.12f && dx * dx + dy * dy > 30 * 30) {
            swept = true;
            blow(dx, dy);
        }
    }

    /** A hand of air pushes the ball the way the finger swept. */
    private void blow(float dx, float dy) {
        puffs--;
        app.save.puffs++;
        float l = hypot(dx, dy), s = dx / l, u = -dy / l, c = (float) Math.cos(heading), n = (float) Math.sin(heading), k = 40 * (1 + 0.07f * app.gear(Gear.FEATHERS).good);
        // Across is across; up carries it on, down holds it back.
        float gx = (c * s + n * u * 0.8f) * k, gz = (n * s - c * u * 0.8f) * k, gy = (u > 0 ? 0.45f : 0.30f) * u * k;
        me.ball.gust(gx, gy, gz, 0.42f);
        for (int i = 0; i < puff.length; i++) if (puff[i] == null) { puff[i] = new float[]{me.ball.x, me.ball.y, me.ball.z, gx / k, gy / k, gz / k, 0}; break; }
        app.sound.play(Sfx.PUFF, 0.9f, 0.95f + 0.1f * hand.nextFloat());
        app.tick(0.35f);
    }

    public void up(int id, float x, float y) {
        if (id == finger2) { finger2 = -1; finger = -1; gazing = false; return; }
        if (id != finger) return;
        finger = -1;
        finger2 = -1;
        if (phase == AIM && pulling) {
            pulling = false;
            if (power > 0.015f) release(); else { power = 0; dir = facing; }
        }
        gazing = false;
    }

    public void cancel() {
        finger = finger2 = -1;
        pulling = gazing = false;
        if (phase == AIM) { power = 0; dir = facing; }
    }

    /** Takes the next club out of the bag. */
    public void change() {
        if (phase != AIM || pulling) return;
        club = (club + 1) % Club.COUNT;
        app.sound.play(Sfx.CLICK, 0.6f, 1);
    }

    public boolean aiming() { return phase == AIM; }
    /** Where the ball is down the screen, in units. */
    public float screenY() { world.cam.project(me.ball.x, me.ball.y, me.ball.z, pr); return (1 - pr[1]) / 2 * app.ui.height; }
    public float pull() { return power; }
    /** How far the finger must go from where it landed for a shot, for the robot that tests the game. */
    public float[] fingers(float d, float p) {
        float max = Math.min(230, app.ui.height * 0.29f), l = 16 + p * (max - 16), a = clamp((facing - d) / 0.42f, -1.2f, 1.2f);
        return new float[]{(float) Math.sin(a) * l, (float) Math.cos(a) * l};
    }
    public boolean busy() { return pulling && power > 0; }

    // ---- Camera ----------------------------------------------------------------------------------------------

    /** Where the camera would like to be: place, and the point it looks at. */
    private final float[] want = new float[6];

    private static final float NEAR = 8.4f, SIDE = 0.62f;

    /** Ball low in the picture, and a point far away from it high up, whatever lies between. */
    private void crane(float bx, float by, float bz, float d, float range, float drop) {
        float tan = world.cam.tan, th = (club == Club.PUTTER ? 0.62f : 0.45f) - 0.10f * Math.min(1, range / 150), low = (float) Math.atan(0.36f * tan), high = (float) Math.atan(0.42f * tan);
        float ta = (float) Math.tan(th + low), tb = (float) Math.tan(th - high);
        float back = Math.max(NEAR, (range * tb + drop) / (ta - tb)), up = back * ta, s = (float) Math.sin(d), c = (float) Math.cos(d);
        if (back <= NEAR + 0.01f) up = NEAR * (club == Club.PUTTER ? 0.55f : 0.36f);
        // A step to the left, so that player and ball share the picture.
        want[0] = bx - s * back - c * SIDE; want[1] = by + up; want[2] = bz + c * back - s * SIDE;
        // Look so that the ball sits at the same height on the screen.
        float pitch = (float) Math.atan2(up, back) - low;
        want[3] = want[0] + s * 30; want[4] = want[1] - 30 * (float) Math.tan(pitch); want[5] = want[2] - c * 30;
    }

    private static float turn(float a) { while (a > Math.PI) a -= 6.2832f; while (a < -Math.PI) a += 6.2832f; return a; }

    private void camera(float dt) {
        Ball b = me.ball;
        float stiff = 5;
        float cupD = toCup(me);
        // The camera stays for the strike before it goes after the ball.
        boolean strike = phase == SWING || phase == FLIGHT && me.struck < 0.35f;
        if (phase == FLYOVER) {
            float t = Noise.smooth(0.1f, 2.7f, time), dx = hole.teeX - hole.cupX, dz = hole.teeZ - hole.cupZ, l = hypot(dx, dz);
            dx /= l; dz /= l;
            crane(b.x, b.y, b.z, facing, 0, 0);
            float s = 24 + (l + NEAR - 24) * t, hgt = 11 + 0.10f * l * (float) Math.sin(Math.PI * Math.min(1, t * 1.02f));
            float px = hole.cupX + dx * s, pz = hole.cupZ + dz * s, py = hole.cupY + (hole.teeY - hole.cupY) * t + hgt;
            float e = Noise.smooth(0.72f, 1, t);
            cx = px + (want[0] - px) * e; cy = Math.max(py, hole.height(px, pz) + 5) * (1 - e) + want[1] * e; cz = pz + (want[2] - pz) * e;
            lx = hole.cupX + (want[3] - hole.cupX) * e; ly = hole.cupY + (want[4] - hole.cupY) * e; lz = hole.cupZ + (want[5] - hole.cupZ) * e;
            vcx = vcy = vcz = vlx = vly = vlz = 0;
            cameraSet = true;
            place();
            return;
        }
        if (phase == AIM || phase == SWING) {
            float range = 0, drop = 0;
            if (power > 0) {
                range = hypot(landX - b.x, landZ - b.z);
                drop = b.y - hole.height(landX, landZ);
            }
            crane(b.x, b.y, b.z, dir, Math.max(range, (zoom - 1) * 14), clamp(drop, -30, 40));
            if (look > 0) {
                // Glide ahead over the hole to see what waits there.
                float go = look * Math.max(20, cupD), s = (float) Math.sin(facing), c = (float) Math.cos(facing), up = 6 + 16 * Math.min(1, look * 2);
                for (int i = 0; i < 6; i += 3) { want[i] += s * go; want[i + 2] -= c * go; }
                float gy = hole.height(want[0], want[2]);
                want[1] = Math.max(gy, hole.water) + up; want[4] = want[1] - 30 * 0.42f;
            }
            stiff = pulling ? 7 : 6;
            if (home && !pulling) { want[1] += 0.25f * (float) Math.sin(time * 0.35f); }
        } else if (phase == FLIGHT) {
            quiet = b.moving() ? 0 : quiet + dt;
            boolean watch = !b.moving() && (them.ball.moving() || themWait >= 0) && (me.struck > 60 || quiet > (b.state == Ball.SUNK ? 1.3f : 0.6f));
            Ball f = watch ? them.ball : b;
            float h = hypot(f.vx, f.vz);
            if (h > 1.5f) {
                // Near the hole the view turns towards it, so that ball and flag stay in one picture.
                float to = (float) Math.atan2(f.vx, -f.vz), gap = turn((float) Math.atan2(hole.cupX - f.x, f.z - hole.cupZ) - to), far = hypot(f.x - hole.cupX, f.z - hole.cupZ);
                if (Math.abs(gap) < 1.7f) to += gap * clamp(1.15f - far / 60, 0, 0.8f);
                float e = turn(to - heading);
                heading += e * Math.min(1, dt * (f.state == Ball.AIR ? 1.6f : 0.5f));
            }
            float s = (float) Math.sin(heading), c = (float) Math.cos(heading), alt = f.y - Math.max(hole.height(f.x, f.z), hole.water), dc = hypot(f.x - hole.cupX, f.z - hole.cupZ);
            boolean putt = club == Club.PUTTER && !watch;
            if (putt) {
                // Stay behind the putt and let the ball go to the hole.
                crane(f.x, f.y, f.z, (float) Math.atan2(hole.cupX - f.x, f.z - hole.cupZ), 0, 0);
                float hold = clamp(1 - dc / 4, 0, 1);
                want[3] += (hole.cupX - want[3]) * hold; want[4] += (hole.cupY - want[4]) * hold; want[5] += (hole.cupZ - want[5]) * hold;
                if (dc < 5) { want[0] = cx; want[1] = Math.max(cy, hole.cupY + 2.6f); want[2] = cz; }
                stiff = 2.2f;
            } else {
                float back = 9 + Math.min(9, alt * 0.35f), up = 3.6f + Math.min(5, alt * 0.12f);
                want[0] = f.x - s * back; want[1] = f.y + up; want[2] = f.z + c * back;
                // Look past the ball, and down to the ground as it falls.
                float ahead = 16 + h * 0.35f, gy = Math.max(hole.height(f.x + s * ahead, f.z - c * ahead), hole.water);
                want[3] = f.x + s * ahead; want[4] = f.y * 0.55f + gy * 0.45f; want[5] = f.z - c * ahead;
                float pull = clamp(1 - dc / 45, 0, 1) * 0.6f;
                want[3] += (hole.cupX - want[3]) * pull; want[4] += (hole.cupY - want[4]) * pull; want[5] += (hole.cupZ - want[5]) * pull;
                stiff = watch ? 5 : me.struck < 0.35f ? 1.5f : f.state == Ball.AIR ? 4.2f : 2.6f;
            }
        } else if (phase == OVER) {
            float a = stage + 0.10f * (float) Math.sin(time * 0.35f), far = 8.9f;
            want[0] = stageX + (float) Math.sin(a) * far; want[1] = hole.cupY + 2.9f; want[2] = stageZ + (float) Math.cos(a) * far;
            want[3] = stageX; want[4] = hole.cupY + 1.9f; want[5] = stageZ;
            stiff = 2;
        }
        if (strike) {
            // Comes to a halt where it is.
            want[0] = cx + vcx * 0.12f; want[1] = cy + vcy * 0.12f; want[2] = cz + vcz * 0.12f; want[3] = lx + vlx * 0.12f; want[4] = ly + vly * 0.12f; want[5] = lz + vlz * 0.12f;
            stiff = 7;
        }
        float floor = Math.max(hole.height(want[0], want[2]), hole.water) + 1.3f;
        if (want[1] < floor) { want[4] += (floor - want[1]) * 0.6f; want[1] = floor; }
        if (!cameraSet) {
            cx = want[0]; cy = want[1]; cz = want[2]; lx = want[3]; ly = want[4]; lz = want[5];
            cameraSet = true;
        }
        // Springs that never overshoot.
        float k = stiff * stiff, d = 2 * stiff, m = Math.min(dt, 0.05f);
        for (float t = m; t > 0; t -= 1 / 120f) {
            float h = Math.min(t, 1 / 120f);
            vcx += ((want[0] - cx) * k - vcx * d) * h; vcy += ((want[1] - cy) * k - vcy * d) * h; vcz += ((want[2] - cz) * k - vcz * d) * h;
            vlx += ((want[3] - lx) * k - vlx * d) * h; vly += ((want[4] - ly) * k - vly * d) * h; vlz += ((want[5] - lz) * k - vlz * d) * h;
            cx += vcx * h; cy += vcy * h; cz += vcz * h; lx += vlx * h; ly += vly * h; lz += vlz * h;
        }
        float g = Math.max(hole.height(cx, cz), hole.water) + 0.9f;
        if (cy < g) { cy = g; if (vcy < 0) vcy = 0; }
        place();
    }

    private void place() {
        world.cam.x = cx; world.cam.y = cy; world.cam.z = cz;
        world.cam.lookAt(lx, ly, lz);
        world.cam.update();
    }

    // ---- Drawing ---------------------------------------------------------------------------------------------

    /** Never smaller than this many units on the screen. */
    private float seen(float r, float x, float y, float z, float units) {
        return Math.max(r, world.cam.distance(x, y, z) * world.cam.tan * 2 * units / app.ui.height);
    }

    /** Notes down everything that moves, before the picture is begun. */
    public void note() {
        world.begin();
        // While the fingertip shows how, the player and the ring follow it as they would follow a finger.
        float p = demo();
        shown = p > 0.02f;
        if (shown) { power = p; preview(); }
        float cupS = Math.max(1, world.cam.distance(hole.cupX, hole.cupY, hole.cupZ) / 55);
        world.flag(hole.cupX, hole.cupY, hole.cupZ, cupS, hole.windX, hole.windZ, phase != OVER ? Ui.MINE : winner == 2 ? Ui.THEIRS : winner == 1 ? Ui.MINE : Ui.HOLLY, pinLean * 0.12f);
        if (duel) ball(them);
        ball(me);
        mine.note(app.clubWare[club]);
        if (duel) theirs.note(app.rivalClub[plan != null ? plan.club : theirClub]);
        boolean over = phase == OVER, yours = phase == AIM || phase == SWING || phase == FLIGHT && me.struck < 1.2f, watch = phase == FLIGHT && !me.ball.moving() && them.ball.moving();
        Ball f = watch ? them.ball : me.ball;
        float fx = over ? hole.cupX : yours ? teeX : f.x, fz = over ? hole.cupZ : yours ? teeZ : f.z;
        if (phase == AIM || phase == SWING) { teeX = me.ball.x; teeZ = me.ball.z; }
        if (watch && them.struck < 0.8f) { fx = cx + (lx - cx) * 0.3f; fz = cz + (lz - cz) * 0.3f; }
        world.castNear(fx, Math.max(hole.height(fx, fz), hole.water), fz, 7);
    }
    private boolean shown;
    private int theirClub;

    public void draw() {
        scene();
        if (shown) power = 0;
        shown = false;
    }

    private float demoAt() { float t = (ghost - 1.4f) / 2.8f; return t - (float) Math.floor(t); }
    private float demo() {
        if (phase != AIM || pulling || gazing || tap || club == Club.PUTTER || ghost < 1.4f || !app.teach()) return 0;
        float t = demoAt();
        // How far it is pulled is what the shot needs.
        float want = Math.min(1, (float) Math.pow(toCup(me) / Club.REACH[club], 1.0));
        return t < 0.74f ? want * Noise.smooth(0.12f, 0.62f, t) : t < 0.78f ? want * (1 - (t - 0.74f) / 0.04f) : 0;
    }

    private void scene() {
        Ball b = me.ball;
        float cupS = Math.max(1, world.cam.distance(hole.cupX, hole.cupY, hole.cupZ) / 55);
        Marks m = world.marks;
        // Where it will land and where the hole is show faintly even through a tree.
        if ((phase == AIM || phase == SWING) && power > 0) target(m, 0.45f);
        m.flush(false);
        // The hole itself.
        m.disc(hole, hole.cupX, hole.cupZ, Ball.CUP * Math.max(1, cupS * 0.8f), Ui.DARK, 1);
        m.ring(hole, hole.cupX, hole.cupZ, Ball.CUP * Math.max(1, cupS * 0.8f), Ball.CUP * Math.max(1, cupS * 0.8f) * 1.28f, Ui.BRASS, 1);
        if (decider) {
            // The nearest ball wins: the green becomes a target, and each ball that lies still draws its own ring.
            for (int i = 1; i <= 3; i++) { float r = i * i + 1; m.ring(hole, hole.cupX, hole.cupZ, r - 0.10f, r + 0.10f, Ui.BRASS, 0.75f); }
            for (Side s : new Side[]{them, me}) if (s.strokes > 0 && !s.ball.moving() && !s.holed && toCup(s) < 60) {
                float r = toCup(s), w = seen(0.10f, hole.cupX, hole.cupY, hole.cupZ, 1.8f);
                m.ring(hole, hole.cupX, hole.cupZ, r - w, r + w, s == me ? Ui.MINE : Ui.THEIRS, 0.95f);
            }
        }
        slopes(m);
        drifting(m);
        lifts(m);
        shadow(m, me); if (duel) shadow(m, them);
        if (duel) ribbon(m, them, Ui.THEIRS);
        ribbon(m, me, Ui.MINE);
        if (phase == AIM || phase == SWING) {
            float r = seen(0.42f, b.x, b.y, b.z, 11);
            m.ring(hole, b.x, b.z, r, r * 1.22f, Ui.MINE, 0.9f);
            if (power > 0) target(m, 1);
        }
        if (phase == FLIGHT && club != Club.PUTTER && me.ball.state == Ball.AIR && !landed) {
            float r = seen(1.1f, landX, hole.height(landX, landZ), landZ, 9);
            m.ring(hole, landX, landZ, r * 0.8f, r, Ui.HOLLY, 0.5f);
        }
        for (float[] q : puff) if (q != null) gust(m, q);
        for (float[] q : chips) if (q != null) m.chip(q[0], q[1], q[2], q[7], q[8], new float[]{q[9], q[10], q[11]}, clamp((1.6f - q[6]) * 3, 0, 1));
        m.flush();
    }
    private float teeX, teeZ;

    private void ball(Side s) {
        Ball b = s.ball;
        if (s.holed && s.struck > 1) return;
        float r = seen(Ball.R, b.x, b.y, b.z, s == me ? 4.2f : 3.4f) * (0.3f + 0.7f * s.shown);
        float up = b.state == Ball.SUNK ? -Math.min(0.5f, s.struck > 0 ? 0.2f : 0) : r - Ball.R;
        world.ball(s.ware, b.x, b.y + up, b.z, r, s.rot);
    }

    private void shadow(Marks m, Side s) {
        Ball b = s.ball;
        if (s.holed || b.state == Ball.SUNK) return;
        float g = Math.max(hole.height(b.x, b.z), hole.water), up = b.y - g, r = seen(Ball.R * 1.25f, b.x, g, b.z, 5) * (1 + Math.min(2, up * 0.05f));
        m.disc(hole, b.x, b.z, r, Ui.DARK, up < 0.3f ? 0.3f : 0.55f);
        if (up > 1.5f) m.strip(b.x, b.y, b.z, b.x, g, b.z, r * 0.10f, r * 0.10f, s == me ? Ui.MINE : Ui.THEIRS, 0.0f, 0.5f, 0, up * 0.1f);
    }

    private void ribbon(Marks m, Side s, float[] c) {
        if (s.trail < 2) return;
        if (phase != FLIGHT || !s.ball.moving()) s.fade = Math.max(0, s.fade - lastDt * 1.4f);
        if (s.fade <= 0) return;
        int n = s.trail;
        float lenOut = 0;
        float dist = world.cam.distance(s.tx[n - 1], s.ty[n - 1], s.tz[n - 1]), w = seen(0.09f, s.tx[n - 1], s.ty[n - 1], s.tz[n - 1], s == me ? 3f : 2.2f), run = 0;
        // Only the last stretch is kept, so that it never stands between the eye and the hole.
        int from = n;
        while (from > 1 && lenOut < 20) { from--; lenOut += Math.abs(s.tx[from] - s.tx[from - 1]) + Math.abs(s.ty[from] - s.ty[from - 1]) + Math.abs(s.tz[from] - s.tz[from - 1]); }
        float parts = n - from + 1;
        for (int i = from; i <= n; i++) {
            float ex = i == n ? s.ball.x : s.tx[i], ey = i == n ? s.ball.y : s.ty[i], ez = i == n ? s.ball.z : s.tz[i];
            float t1 = (n - i) / parts, t0 = (n - i + 1) / parts, d0 = world.cam.distance(s.tx[i - 1], s.ty[i - 1], s.tz[i - 1]);
            run += 0.05f;
            if (d0 < 2) continue;
            // It lifts off and curls like a shaving behind a plane.
            float k0 = w * clamp(d0 / dist, 0.3f, 3) * (1 - t0) * clamp(i / 6f, 0, 1), k1 = w * clamp(d0 / dist, 0.3f, 3) * (1 - t1) * clamp((i + 1) / 6f, 0, 1);
            m.strip(s.tx[i - 1], s.ty[i - 1], s.tz[i - 1], ex, ey, ez, k0, k1, c, s.fade * 0.95f * (1 - t0 * t0), s.fade * 0.95f * (1 - t1 * t1), run - 0.05f, run);
        }
    }

    private void target(Marks m, float a) {
        Ball b = me.ball;
        float y = hole.height(landX, landZ);
        boolean wet = y < hole.water;
        float[] c = wet ? Ui.THEIRS : Ui.HOLLY;
        if (club == Club.PUTTER) {
            float dx = landX - b.x, dz = landZ - b.z, l = hypot(dx, dz);
            int n = Math.max(1, (int) (l / 0.55f));
            for (int i = 0; i < n; i++) {
                float t0 = (i + 0.2f) / n, t1 = (i + 0.75f) / n;
                m.trace(hole, b.x + dx * t0, b.z + dz * t0, b.x + dx * t1, b.z + dz * t1, seen(0.05f, b.x, b.y, b.z, 1.5f), Ui.HOLLY, 0.95f * a, 0.95f * a);
            }
            float r = seen(0.24f, landX, y, landZ, 6);
            m.ring(hole, landX, landZ, r * 0.72f, r, Ui.MINE, a);
            return;
        }
        // The way through the air, in short lengths of pale wood, and a ring where it lands.
        for (int i = 1; i < arc; i++) {
            if (i % 4 == 0) continue;
            float w0 = seen(0.05f, arcX[i - 1], arcY[i - 1], arcZ[i - 1], 1.7f), w1 = seen(0.05f, arcX[i], arcY[i], arcZ[i], 1.7f);
            m.strip(arcX[i - 1], arcY[i - 1], arcZ[i - 1], arcX[i], arcY[i], arcZ[i], w0, w1, Ui.HOLLY, 0.95f * a, 0.95f * a, i * 0.1f, i * 0.1f + 0.1f);
        }
        float r = seen(1.2f, landX, y, landZ, 13);
        m.ring(hole, landX, landZ, r * 0.78f, r, wet ? c : Ui.MINE, a);
        m.disc(hole, landX, landZ, r * 0.2f, wet ? c : Ui.MINE, a);
    }

    /** Glints that run down the slopes of the green, faster where it is steeper. */
    private void slopes(Marks m) {
        if (phase != AIM && phase != SWING && !(phase == FLIGHT && club == Club.PUTTER) || toCup(me) > 45) return;
        float[] g = new float[3];
        for (int i = -7; i <= 7; i++) for (int j = -7; j <= 7; j++) {
            float x = hole.cupX + i * 1.9f + (j & 1) * 0.95f, z = hole.cupZ + j * 1.9f;
            if (hole.inside(1, x, z) < 0.6f) continue;
            hole.ground(x, z, g);
            float s = hypot(g[1], g[2]);
            if (s < 0.006f) continue;
            float t = world.time * (0.25f + s * 9) + Noise.hash(i, j, 3) * 5;
            t -= (float) Math.floor(t);
            float dx = -g[1] / s, dz = -g[2] / s, go = 1.7f * (t - 0.5f), len = 0.16f + s * 5, a = (float) Math.sin(Math.PI * t) * clamp(s * 28, 0.25f, 0.95f);
            float px = x + dx * go, pz = z + dz * go;
            m.trace(hole, px - dx * len, pz - dz * len, px, pz, 0.028f + s * 0.25f, Ui.HOLLY, 0, a);
        }
    }

    /** Curls of shaving carried by the wind. */
    private void drifting(Marks m) {
        float w = hypot(hole.windX, hole.windZ);
        if (w < 0.5f || phase == OVER) return;
        float dt = lastDt;
        for (int i = 0; i < 16; i++) {
            int o = i * 4;
            if (drift[o + 3] < 0 || drift[o + 3] > 1) {
                float a = hand.nextFloat() * 2 - 1, d = 10 + 34 * hand.nextFloat();
                drift[o] = cx + world.cam.fwd[0] * d + world.cam.right[0] * a * d * 0.45f; drift[o + 2] = cz + world.cam.fwd[2] * d + world.cam.right[2] * a * d * 0.45f;
                drift[o + 1] = Math.max(hole.height(drift[o], drift[o + 2]), hole.water) + 1 + 5 * hand.nextFloat();
                drift[o + 3] = drift[o + 3] < 0 ? hand.nextFloat() * 0.9f : 0;
            }
            drift[o + 3] += dt * (0.35f + w * 0.02f);
            float t = drift[o + 3], a = (float) Math.sin(Math.PI * t) * 0.8f;
            float px = 0, py = 0, pz = 0;
            drift[o] += hole.windX * dt * 1.4f; drift[o + 2] += hole.windZ * dt * 1.4f;
            for (int k = 0; k <= 7; k++) {
                float e = k * 0.16f, q = world.time * 3 + i * 2 - k * 0.75f;
                float x = drift[o] - hole.windX * e * 0.42f, y = drift[o + 1] + 0.16f * (float) Math.sin(q), z = drift[o + 2] - hole.windZ * e * 0.42f;
                if (k > 0) m.strip(px, py, pz, x, y, z, 0.035f, 0.035f, Ui.HOLLY, a * (1 - (k - 1) / 7f), a * (1 - k / 7f), k * 0.1f, k * 0.1f + 0.1f);
                px = x; py = y; pz = z;
            }
        }
    }

    /** Rising air: slow coils of shaving climbing round each column. */
    private void lifts(Marks m) {
        for (int i = 0; i < hole.lifts.size(); i++) {
            float[] q = hole.lifts.get(i);
            if (world.cam.distance(q[0], q[4], q[1]) > 260) continue;
            float tall = (q[5] - q[4]) * 0.8f;
            for (int s = 0; s < 5; s++) {
                float t = world.time * 0.22f + s * 0.2f;
                t -= (float) Math.floor(t);
                float px = 0, py = 0, pz = 0;
                for (int k = 0; k <= 12; k++) {
                    float u = t - k * 0.016f, a = s * 2.5f + u * 9, r = q[2] * (0.45f + 0.5f * u), x = q[0] + (float) Math.cos(a) * r, z = q[1] + (float) Math.sin(a) * r, y = q[4] + tall * u;
                    if (k > 0 && u > 0) { float al = (float) Math.sin(Math.PI * t) * 0.85f, w = seen(0.10f, x, y, z, 1.6f); m.strip(px, py, pz, x, y, z, w, w, Ui.HOLLY, al * (1 - (k - 1) / 12f), al * (1 - k / 12f), k * 0.1f, k * 0.1f + 0.1f); }
                    px = x; py = y; pz = z;
                }
            }
        }
    }

    private void gust(Marks m, float[] q) {
        float t = q[6] / 1.1f, go = 1 - (1 - t) * (1 - t);
        float sx = -q[5], sz = q[3], l = hypot(sx, sz) + 1e-4f;
        sx /= l; sz /= l;
        Ball b = me.ball;
        for (int s = 0; s < 7; s++) {
            float off = (s - 3) * 0.55f, hgt = ((s * 5) % 7 - 3) * 0.32f, px = 0, py = 0, pz = 0, a = clamp((1 - t) * 1.6f, 0, 1) * 0.95f;
            for (int k = 0; k <= 9; k++) {
                float e = -4.5f + 11 * go - k * 0.42f, w = 0.35f * (float) Math.sin(e * 1.2f + s * 1.7f);
                float x = b.x + q[3] * e + sx * (off + w * 0.4f), y = b.y + q[4] * e + hgt + w, z = b.z + q[5] * e + sz * (off + w * 0.4f);
                float wd = seen(0.05f, x, y, z, 1.8f);
                if (k > 0) m.strip(px, py, pz, x, y, z, wd, wd, Ui.HOLLY, a * (1 - (k - 1) / 9f), a * (1 - k / 9f), k * 0.1f, k * 0.1f + 0.1f);
                px = x; py = y; pz = z;
            }
        }
    }

    // ---- What lies flat on the glass -------------------------------------------------------------------------

    public void overlay(Ui u, float show) {
        if (phase == AIM && !home && show > 0 && power == 0) {
            // How far to the flag, written by the flag.
            float d = toCup(me);
            float top = 3.5f * Math.max(1, world.cam.distance(hole.cupX, hole.cupY, hole.cupZ) / 55);
            world.cam.project(hole.cupX, hole.cupY + top, hole.cupZ, pr);
            if (pr[2] > 0 && d > 9 && Math.abs(pr[0]) < 0.95f) {
                float x = (pr[0] + 1) * 200, y = (1 - pr[1]) / 2 * u.height - 12;
                u.text(String.valueOf(Math.round(d)), x, Math.max(y, 120), 25, 0, Ui.HOLLY, 1, 0.9f, show);
            }
        }
        if (phase == AIM && !pulling && !gazing && app.teach() && ghost > 1.4f) hint(u);
        if (phase == FLIGHT && puffs > 0 && me.ball.state == Ball.AIR && app.save.puffs < 2 && puffs == 2 && me.struck > 1.0f && me.struck < 2.15f && club != Club.PUTTER) {
            float t = (me.struck - 1.0f) / 1.2f;
            t -= (float) Math.floor(t);
            fingertip(u, 130 + 150 * Noise.smooth(0.15f, 0.7f, t), u.height * 0.60f, (float) Math.sin(Math.PI * t), 130, u.height * 0.60f);
        }
    }

    /** A pearl fingertip shows the pull. */
    private void hint(Ui u) {
        float t = demoAt();
        world.cam.project(me.ball.x, me.ball.y, me.ball.z, pr);
        float x = (pr[0] + 1) * 200, y = (1 - pr[1]) / 2 * u.height, go = Noise.smooth(0.12f, 0.62f, t) * u.height * 0.2f, a = Noise.smooth(0, 0.1f, t) * (1 - Noise.smooth(0.74f, 0.80f, t));
        fingertip(u, x, y + go, a, x, y);
    }

    private void fingertip(Ui u, float x, float y, float a, float x0, float y0) {
        if (a <= 0.01f) return;
        u.line(x0, y0, x, y, 7, Ui.HOLLY, 1, a * 0.55f);
        u.shade(x - 21, y - 21, 42, 42, 21, 12, a * 0.6f);
        u.disc(x, y, 19, Ui.HOLLY, 6, a * 0.95f);
        u.ring(x, y, 19, 2.5f, Ui.BRASS, a);
    }

    public float windTurn() { return (float) Math.atan2(hole.windX, -hole.windZ) + world.cam.yaw; }
}
