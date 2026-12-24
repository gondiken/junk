package farpost.test;

import farpost.Rng;
import farpost.U;
import farpost.sim.*;

/** Ball flight, keeper and rules without any drawing. Exits with an error if something is wrong. */
public final class SimTest {
    static volatile int bad;
    static synchronized void need(boolean ok, String what) { if (!ok) { if (++bad < 12) System.out.println("FAIL " + what); } }

    static void run(Kick k) { for (int i = 0; i < 2400 && !k.dead(); i++) k.advance(1 / 60f); }

    public static void main(String[] a) {
        java.util.List<Thread> all = new java.util.ArrayList<>();
        for (Runnable r : new Runnable[]{() -> { landsWhereAimed(); swipes(); flight(); }, SimTest::sane, SimTest::keepers, SimTest::savers}) {
            Thread t = new Thread(r); t.setUncaughtExceptionHandler((x, e) -> { e.printStackTrace(); bad++; }); t.start(); all.add(t);
        }
        for (Thread t : all) try { t.join(); } catch (InterruptedException e) { throw new RuntimeException(e); }
        System.out.println(bad == 0 ? "sim ok" : bad + " problems");
        if (bad > 0) System.exit(1);
    }

    /** With nothing in the way, a kick crosses the line within a few centimetres of where the finger ended. */
    static void landsWhereAimed() {
        Rng r = new Rng(1);
        float worst = 0;
        int n = 0, off = 0;
        for (int i = 0; i < 4000; i++) {
            float x = r.range(-13, 13), z = r.range(17, 31);
            Strike s = new Strike();
            s.aimX = r.range(-4.1f, 4.1f); s.aimY = r.range(0.35f, 3f); s.speed = r.range(18f, 32f); s.curl = r.range(-10, 10); s.dip = Strike.dipFor(s.speed);
            Kick k = new Kick(i); k.hasKeeper = false; k.setup(x, z, 0);
            s.solve(x, z);
            Ball b = new Ball(); b.place(x, z); s.launch(b);
            float px = x, py = 0, pz = z;
            for (int q = 0; q < 900 && b.z > 0; q++) { px = b.x; py = b.y; pz = b.z; b.step(); }
            float t = pz / (pz - b.z), e = U.dist(U.lerp(px, b.x, t), U.lerp(py, b.y, t), s.aimX, s.aimY);
            n++; if (e > 0.06f) { if (off++ < 6) System.out.printf("  miss %.2f m from %.1f %.1f aim %.1f %.1f speed %.1f curl %.1f pitch %.2f yaw %.2f%n", e, x, z, s.aimX, s.aimY, s.speed, s.curl, s.pitch, s.yaw); } worst = Math.max(worst, e);
        }
        System.out.printf("aim: %d of %d off by more than 6 cm, worst %.2f m%n", off, n, worst);
        need(off < n * 0.01, "kicks land where aimed");
    }

    /** Random kicks of every sort always end, with a result that matches where the ball is. */
    static void sane() {
        Rng r = new Rng(2);
        int[] res = new int[6];
        for (int i = 0; i < 6000; i++) {
            Kick k = new Kick(i); k.cloth = false;
            k.keeper.skill(r.f());
            k.setup(r.range(-12, 12), r.range(14, 30), r.range(-0.4f, 0.4f));
            k.wall(r.i(6), r.range(-1, 1), 9.15f); k.wallJump = 0.4f; k.wallJumps = r.chance(0.5f);
            if (r.chance(0.3f)) k.things.add(Thing.box(r.range(-2, 2), 1, r.range(1, 8), 0.5f, 0.5f, 0.3f).moving(1, 0, 3));
            if (r.chance(0.3f)) k.things.add(Thing.ring(r.range(-2, 2), 1.5f, r.range(0, 8), 0.6f));
            Strike s = new Strike();
            s.aimX = r.range(-4.5f, 4.5f); s.aimY = r.range(-1, 4); s.speed = r.range(18f, 32f); s.curl = r.range(-10, 10); s.dip = Strike.dipFor(s.speed);
            k.strike(s);
            run(k);
            need(k.dead(), "kick " + i + " ends");
            res[k.result]++;
            Ball b = k.ball;
            need(!(b.x != b.x || b.y != b.y || b.z != b.z), "numbers stay numbers " + i);
            if (k.result == Kick.GOAL) for (int q = 0; q < 120; q++) { k.advance(1 / 60f); if (!(Math.abs(b.x) < Goal.HW + 0.9f && b.z < 4f && b.z > -3.6f)) { need(false, "ball stays in the net " + i + " " + b.x + " " + b.y + " " + b.z); break; } }
        }
        System.out.printf("random kicks: goal %d saved %d wide %d blocked %d frame %d%n", res[1], res[2], res[3], res[4], res[5]);
    }

    /** How often a well placed kick beats each level of keeper. */
    static void keepers() {
        float[] last = null;
        for (int l = 0; l <= 4; l++) {
            StringBuilder o = new StringBuilder();
            float[] now = new float[4];
            for (int kind = 0; kind < 4; kind++) {
                Rng r = new Rng(50 + kind);
                int g = 0, n = 600;
                for (int i = 0; i < n; i++) {
                    Kick k = new Kick(i * 7 + l); k.cloth = false;
                    k.keeper.skill(l / 4f);
                    k.setup(r.range(-7, 7), r.range(19, 26), 0);
                    Strike s = new Strike();
                    float side = r.chance(0.5f) ? 1 : -1;
                    s.aimX = side * (kind == 0 ? r.range(0, 1.6f) : kind == 1 ? r.range(1.6f, 2.8f) : r.range(2.9f, 3.4f)); s.aimY = kind == 0 ? r.range(0.4f, 2) : kind == 1 ? r.range(0.3f, 1.8f) : r.range(1.6f, 2.25f);
                    s.speed = kind == 3 ? 23.5f : 26; s.curl = kind == 3 ? side * 8 : 0; s.dip = Strike.dipFor(s.speed);
                    k.strike(s); run(k);
                    if (k.result == Kick.GOAL) g++;
                }
                now[kind] = g / (float) n;
                o.append(String.format(" %3d%%", Math.round(now[kind] * 100)));
            }
            System.out.println("keeper " + l + ": goals from central, halfway, corner, curled corner:" + o);
            if (last != null) need(now[1] <= last[1] + 0.03f && now[2] <= last[2] + 0.05f, "keepers get better with level " + l);
            last = now;
        }
    }

    /** A person in goal who flicks towards the ball after a delay, with a human error. */
    static void savers() {
        for (int l = 0; l <= 4; l++) {
            StringBuilder o = new StringBuilder();
            for (float delay : new float[]{0.35f, 0.5f, 0.65f}) {
                Rng r = new Rng(9);
                int g = 0, n = 500, on = 0;
                Kicker kk = new Kicker(l / 4f, l / 4f, l / 4f);
                for (int i = 0; i < n; i++) {
                    Kick k = new Kick(i); k.cloth = false;
                    k.keeper.computer = false; k.keeper.agility = 1.32f; k.keeper.hands = U.lerp(0.42f, 0.32f, l / 4f);
                    k.setup(r.range(-7, 7), r.range(18, 25), 0);
                    k.wall(2 + r.i(2), r.range(-0.6f, 0.6f), 8); k.wallJump = 0.3f;
                    k.strike(kk.choose(k, r));
                    boolean went = false;
                    while (!k.dead()) {
                        k.advance(1 / 60f);
                        if (!went && k.phase == Kick.FLIGHT && k.since > delay && k.ball.z > 1) {
                            went = true;
                            Ball b = new Ball(); b.set(k.ball);
                            for (int q = 0; q < 600 && b.z > Keeper.Z; q++) b.step();
                            k.steer(b.x + r.gauss() * 0.3f, b.y + r.gauss() * 0.25f);
                        }
                    }
                    if (k.result == Kick.GOAL) g++;
                    if (k.result == Kick.GOAL || k.result == Kick.SAVED) on++;
                }
                o.append(String.format("  %.2fs: %d%% saved, %d%% on target", delay, Math.round(100 - 100f * g / on), on * 100 / n));
            }
            System.out.println("saving against level " + l + o);
        }
    }

    /** The ball behaves like a football: flight times, bend, rebounds and spin all within what is measured on real pitches. */
    static void flight() {
        for (float[] q : new float[][]{{18.5f, 9.5f}, {22, 0}, {26, 0}, {26, 7}, {31, 0}}) {
            Strike s = new Strike(); s.aimY = 1.8f; s.speed = q[0]; s.curl = q[1]; s.dip = Strike.dipFor(q[0]); s.solve(0, 25);
            Ball b = new Ball(); b.place(0, 25); s.launch(b);
            float t = 0, top = 0, out = 0; while (b.z > 0) { b.step(); t += Ball.DT; top = Math.max(top, b.y); out = Math.max(out, Math.abs(b.x)); }
            System.out.printf("  25 m at %.1f m/s, curl %.1f: %.2f s, up to %.1f m, arrives at %.1f m/s, swings out %.2f m, lift angle %.0f degrees%n", s.speed, q[1], t, top, b.speed(), out, Math.toDegrees(s.pitch));
            need(t > 0.75f && t < 1.9f, "time of flight");
        }
        Ball b = new Ball(); b.y = 2; b.z = 30; float up = 0; while (!b.bounced) b.step(); while (b.vy > 0) { b.step(); up = Math.max(up, b.y); }
        need(up > 0.6f && up < 1.0f, "dropped from 2 m it comes up " + up);
        b.place(0, 30); b.vz = -4; for (int i = 0; i < 4000; i++) b.step(); System.out.printf("  a 4 m/s pass rolls %.1f m, a drop from 2 m comes up %.2f m%n", 30 - b.z, up);
        // Every way of meeting a post: never faster than it came, never through it.
        for (int i = -20; i <= 20; i++) { Kick k = new Kick(1); k.cloth = false; k.hasKeeper = false; k.setup(Goal.HW + Goal.POST + i * 0.0085f, 12, 0); Ball c = k.ball; k.strike(new Strike()); k.phase = Kick.FLIGHT; c.y = 1.2f; c.z = 2; c.vz = -28; for (int j = 0; j < 30; j++) { k.advance(Ball.DT * 1.001f); if (!k.hitFrame) continue; need(c.speed() < 28.5f, "post adds nothing"); need(U.dist(c.x, c.z, Goal.HW + Goal.POST, 0) > Goal.POST + Goal.BALL - 0.01f, "through the post"); } need(k.hitFrame || Math.abs(i) > 18, "post missed " + i); if (i % 5 == 0) System.out.printf("  post met %+.3f m off centre: leaves at %.0f degrees, %.0f m/s%n", i * 0.0085f, Math.toDegrees(U.atan2(c.vx, c.vz)), c.speed()); }
    }

    /** Kicks all round the frame: the ball never leaps from one place to another, and never gains speed. */
    static void round() {
        Rng r = new Rng(3); int hits = 0;
        for (int i = 0; i < 20000; i++) {
            Kick k = new Kick(i); k.cloth = false; k.hasKeeper = false; k.wall(0, 0, 9); k.setup(r.range(-8, 8), r.range(17, 25), 0);
            Strike s = new Strike(); boolean bar = i % 2 == 0;
            s.aimX = bar ? r.range(-3.7f, 3.7f) : (r.chance(0.5f) ? 1 : -1) * r.range(3.4f, 3.95f); s.aimY = bar ? r.range(2.1f, 2.75f) : r.range(0.12f, 2.5f);
            s.speed = r.range(18, 31); s.curl = r.range(-8, 8); s.dip = Strike.dipFor(s.speed); k.strike(s);
            Ball b = k.ball;
            for (int q = 0; q < 1400 && !(k.phase == Kick.OVER && k.t > 0.4f); q++) {
                float x = b.x, y = b.y, z = b.z, v = b.speed();
                k.advance(Ball.DT);
                if (k.phase < Kick.FLIGHT || k.since < 0.05f || b.z < -1.5f) continue;
                float dx = b.x - x, dy = b.y - y, dz = b.z - z;
                need(U.sqrt(dx * dx + dy * dy + dz * dz) < Math.max(v, b.speed()) * Ball.DT * 2 + 0.03f, "ball leaps in kick " + i + " from " + x + " " + y + " " + z + " to " + b.x + " " + b.y + " " + b.z);
                need(b.speed() < v + 1.5f, "ball gains speed in kick " + i);
            }
            if (k.hitFrame) hits++;
        }
        System.out.println("20000 kicks round the frame, " + hits + " touch it, none leaps");
    }

    static void swipes() {
        // A bow to the right must start to the right and come back to the left.
        for (int s = -1; s <= 1; s += 2) {
            Swipe w = new Swipe();
            for (int i = 0; i <= 20; i++) { float t = i / 20f; w.add(540 + s * 100 * 4 * t * (1 - t), 1800 - 900 * t, 0.25f * t); }
            need(w.read(1080), "swipe read");
            need(Math.abs(Math.abs(w.bend) - 100 / 900f) < 0.01f && Math.signum(w.bend) == s, "bend measured " + w.bend);
            Strike k = w.strike(0, 1.5f, 1); k.solve(0, 22);
            need(Math.signum(k.yaw) == s, "starts towards the bow");
            System.out.printf("swipe: bend %.3f pace %.1f speed %.1f curl %.1f yaw %.3f%n", w.bend, w.pace, k.speed, k.curl, k.yaw);
        }
        Swipe tap = new Swipe(); tap.begin(10, 10, 0); need(!tap.read(1080), "a tap is not a kick");
        Swipe dn = new Swipe(); for (int i = 0; i < 10; i++) dn.add(500, 900 + i * 40, i * 0.02f); need(!dn.read(1080), "downward drags are ignored");
    }
}
