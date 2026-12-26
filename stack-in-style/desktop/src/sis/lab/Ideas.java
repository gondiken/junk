package sis.lab;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import sis.game.Road;
import sis.sim.*;

/** Whether the ideas the coach teaches win matches: players that see only what a person sees, one with the idea against one without. Ideas games stop,stop,... */
public final class Ideas {
    static Kind[] kinds;
    /** What a player minds: low places, the high side of a leaning base, a soft landing, waking somebody for the rival, settling one that is awake. */
    static final class Eye {
        final String name; final float low, level, lift; final boolean wake; final boolean calm; boolean turns; float shake = .08f;
        Eye(String n, float low, float level, float lift, boolean wake, boolean calm) { name = n; this.low = low; this.level = level; this.lift = lift; this.wake = wake; this.calm = calm; }
    }
    static float landing(Pile p, Shape s, float x, float a) { return p.world.landing(s, x, p.top() + s.reach + .3f, a); }
    private static boolean calms(Pile p, Body up, Shape s, float x, float y) {
        if (p.world.clearance(s, x, y, 0, .06f, up) < .05f) return true;
        for (Body b : p.world.bodies) if (b.kind >= 0 && b != up && b.y > up.y && p.world.clearance(b.shape, b.x, b.y, b.a, .06f, up) < .05f && p.world.clearance(s, x, y, 0, .06f, b) < .05f) return true;
        return false;
    }
    static Brain.Plan choose(Eye e, Pile p, int[] tray, Random r) {
        Brain.Plan best = new Brain.Plan(); float lean = p.world.base.body.a; Body up = null;
        for (Body b : p.world.bodies) if (b.woken >= 0) up = b;
        for (int slot = 0; slot < 3; slot++) { if (tray[slot] < 0) continue; Kind k = kinds[tray[slot]];
            for (int t = 0; t < (e.turns && k.habit != Kind.UPRIGHT ? 8 : 1); t++) for (float x = -1.5f; x <= 1.51f; x += .15f) {
                float a = t * (float) Math.PI / 4, y = landing(p, k.shape, x, a); if (y < p.world.base.body.y - .2f) continue;
                double c = -e.low * y - .25 * Math.abs(x) + r.nextGaussian() * .12;
                // Where it would sit safely: tipped either way, its middle would have to climb.
                c += 6 * Math.min(0, Math.min(landing(p, k.shape, x, a + .2f), landing(p, k.shape, x, a - .2f)) - y);
                // Heavy ones to the side that is up.
                c -= e.level * Math.abs(lean * 9 + x) * Math.min(1.5, k.weight * k.shape.area) ;
                if (up != null && e.calm && calms(p, up, k.shape, x, y)) c += 4;
                if (c > best.score) { best.score = c; best.slot = slot; best.x = x; best.a = a; }
            } }
        best.x += (float) r.nextGaussian() * e.shake; best.a += (float) r.nextGaussian() * e.shake * .4f;
        best.lift = .04f + r.nextFloat() * e.lift;
        if (e.wake && up == null) best.lift = .9f;
        return best;
    }
    static int play(Road.Stop s, Eye[] e, long seed, int[] n) {
        Random r = new Random(seed); Pile p = new Pile(kinds, s.base, 2); p.seats = 3;
        for (int i = 0; i + 2 < s.ready.length; i += 3) p.place((int) s.ready[i], s.ready[i + 1], s.ready[i + 2], -1);
        for (int i = 0; i < 240; i++) p.world.step(); p.lull(); p.turn = (int) (seed & 1);
        List<Integer> bag = new ArrayList<Integer>(); int[] tray = {-1, -1, -1};
        for (int turn = 0; turn < 90; turn++) {
            for (int i = 0; i < 3; i++) if (tray[i] < 0) { if (bag.isEmpty()) { for (int k : s.set) bag.add(k); Collections.shuffle(bag, r); } tray[i] = bag.remove(0); }
            Eye me = e[p.turn]; Brain.Plan q = me == null ? s.brains[0].think(p, tray, r) : choose(me, p, tray, r); int k = tray[q.slot]; tray[q.slot] = -1;
            p.drop(k, q.x, landing(p, kinds[k].shape, q.x, q.a) + q.lift, q.a); n[0]++;
            int g = 0; do p.step(); while (p.phase != Pile.READY && p.phase != Pile.OVER && g++ < 1500);
            if (p.loser >= 0) return 1 - p.loser;
        }
        return -1;
    }
    public static void main(String[] a) throws Exception {
        kinds = Kind.all(new String(Files.readAllBytes(Paths.get("assets/art/models.txt")), "UTF-8").trim()); int games = Integer.parseInt(a[0]);
        Eye both = new Eye("level", 1, 1, .1f, false, false), waker = new Eye("level,wake", 1, 1, .1f, true, false), calmer = new Eye("level,calm", 1, 1, .1f, false, true), whole = new Eye("all three", 1, 1, .1f, true, true);
        Eye[] all = { new Eye("centre", .1f, 0, .1f, false, false), both, new Eye("careless", .1f, 0, .9f, false, false), waker, calmer, whole }, foes = { both, waker, whole, null };
        all[1] = both; Eye turner = new Eye("level,turn", 1, 1, .1f, false, false); turner.turns = true; all = Arrays.copyOf(all, 7); all[6] = turner;
        ExecutorService ex = Executors.newFixedThreadPool(4);
        for (String st : a[1].split(",")) { final Road.Stop s = Road.stop(Integer.parseInt(st));
            for (Eye e : all) { StringBuilder o = new StringBuilder(String.format("stop %d %-11s", s.index, e.name)); for (final Eye f : foes) { List<Future<Integer>> l = new ArrayList<Future<Integer>>(); final int[] n = {0}; final Eye me = e;
                for (int g = 0; g < games; g++) { final long seed = g; l.add(ex.submit(() -> play(s, new Eye[]{me, f}, seed, n))); }
                int w = 0; for (Future<Integer> q : l) if (q.get() == 0) w++;
                o.append(String.format("  %s %3d%% (%.0f)", f == null ? "the rival" : f.name, 100 * w / games, n[0] / (float) games)); } System.out.println(o); }
        }
        ex.shutdown();
    }
}
