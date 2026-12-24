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
        for (Runnable r : new Runnable[]{() -> { landsWhereAimed(); swipes(); }, SimTest::sane, SimTest::keepers, SimTest::savers}) {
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
            float x = r.range(-13, 13), z = r.range(15, 30);
            Strike s = new Strike();
            s.aimX = r.range(-3.6f, 3.6f); s.aimY = r.range(0.35f, 3f); s.speed = r.range(18.5f, 31.5f); s.curl = r.range(-17, 17); s.dip = Strike.dipFor(s.speed);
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
            s.aimX = r.range(-4.5f, 4.5f); s.aimY = r.range(-1, 4); s.speed = r.range(18.5f, 31.5f); s.curl = r.range(-17, 17); s.dip = Strike.dipFor(s.speed);
            k.strike(s);
            run(k);
            need(k.dead(), "kick " + i + " ends");
            res[k.result]++;
            Ball b = k.ball;
            need(!(b.x != b.x || b.y != b.y || b.z != b.z), "numbers stay numbers " + i);
            if (k.result == Kick.GOAL) for (int q = 0; q < 120; q++) { k.advance(1 / 60f); if (!(Math.abs(b.x) < Goal.HW + 0.9f && b.z < 0.6f && b.z > -3.2f)) { need(false, "ball stays in the net " + i + " " + b.x + " " + b.y + " " + b.z); break; } }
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
                    k.setup(r.range(-7, 7), r.range(17, 24), 0);
                    Strike s = new Strike();
                    float side = r.chance(0.5f) ? 1 : -1;
                    s.aimX = side * (kind == 0 ? r.range(0, 1.5f) : kind == 1 ? r.range(1.5f, 2.6f) : r.range(2.5f, 3f)); s.aimY = kind == 0 ? r.range(0.4f, 2) : kind == 1 ? r.range(0.3f, 1.8f) : r.range(1.5f, 2.2f);
                    s.speed = kind == 3 ? 23 : 25; s.curl = kind == 3 ? side * 13 : 0; s.dip = Strike.dipFor(s.speed);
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
                    k.keeper.computer = false; k.keeper.speed = 6f; k.keeper.hands = U.lerp(0.42f, 0.32f, l / 4f); k.keeper.hang = 0.3f;
                    k.setup(r.range(-6, 6), r.range(17, 23), 0);
                    k.wall(2 + r.i(2), r.range(-0.6f, 0.6f), 8); k.wallJump = 0.3f;
                    k.strike(kk.choose(k, r));
                    boolean went = false;
                    while (!k.dead()) {
                        k.advance(1 / 60f);
                        if (!went && k.phase == Kick.FLIGHT && k.since > delay && k.ball.z > 1) {
                            went = true;
                            Ball b = new Ball(); b.set(k.ball);
                            for (int q = 0; q < 600 && b.z > Keeper.Z; q++) b.step();
                            k.keeper.dive(b.x + r.gauss() * 0.3f, b.y + r.gauss() * 0.25f);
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
