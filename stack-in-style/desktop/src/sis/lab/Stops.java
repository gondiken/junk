package sis.lab;

import java.nio.file.*;
import java.util.*;
import sis.game.Road;
import sis.sim.*;

/** How often a random player, two that repeat one lazy move, a middling and a good one pass each stop: Stops games first last. With -Dmeasure=true: how high they get. Each stop runs on its own. */
public final class Stops {
    static Kind[] kinds;
    /** One lazy move over and over: the first animal, never turned, near the middle, let go from any height; or the longest first, leaning a little against the tilt. */
    static final Brain CENTRE = new Brain(0, 1, 0, 0), LONG = new Brain(0, 1, 0, 0);
    static final Brain[] ME = {new Brain(Brain.STEADY, 1, .30, 1), CENTRE, LONG, new Brain(Brain.STEADY, 5, .09, .5), new Brain(Brain.STEADY, 16, .05, .1)};
    static Brain.Plan drop(Pile p, int[] tray, Random r, boolean pick) {
        int s = 0; while (tray[s] < 0) s++; if (pick) for (int j = 0; j < 3; j++) if (tray[j] >= 0 && kinds[tray[j]].shape.reach > kinds[tray[s]].shape.reach) s = j;
        Brain.Plan q = new Brain.Plan(); q.slot = s; q.x = (float) r.nextGaussian() * .06f - (pick ? 3 * p.world.base.body.a : 0); q.a = 0; q.lift = pick ? .02f : .02f + (float) Math.abs(r.nextGaussian()) * .4f; return q;
    }
    /** 1 won, 0 lost; drops[0] counts them. */
    static boolean game(Road.Stop s, Brain me, long seed, int[] drops) {
        Random rnd = new Random(seed); boolean duel = s.kind == Road.DUEL; int n = 1 + s.rivals.length; Pile p = new Pile(kinds, s.base, n); p.seats = s.seats;
        for (int i = 0; i + 2 < s.ready.length; i += 3) p.place((int) s.ready[i], s.ready[i + 1], s.ready[i + 2], -1);
        if (s.ready.length > 0) for (int i = 0; i < 240; i++) p.world.step();
        p.lull(); p.hush = s.kind == Road.SAVE; p.deep = p.hush ? 1.2f : 1; boolean[] rung = new boolean[3]; if (me == ME[3] || me == ME[4]) me.rascal = duel ? RASCAL * (me == ME[4] ? 1 : .5f) : -RASCAL; me.bells = s.bells.length > 0 ? s.bells : null; List<Integer> bag = new ArrayList<Integer>(); int[] tray = {-1, -1, -1};
        if (!duel) for (int k : s.set) bag.add(k); p.turn = duel && s.index > 0 ? rnd.nextInt(n) : 0;
        for (int turn = 0; turn < 90; turn++) {
            for (int i = 0; i < 3; i++) if (tray[i] < 0) { if (bag.isEmpty() && duel) { for (int k : s.set) bag.add(k); Collections.shuffle(bag, rnd); } if (!bag.isEmpty()) tray[i] = bag.remove(0); }
            if (!duel && bag.isEmpty() && tray[0] < 0 && tray[1] < 0 && tray[2] < 0) return s.kind != Road.BELL;
            Brain b = p.turn == 0 ? me : s.brains[p.turn - 1]; Brain.Plan q = b == CENTRE || b == LONG ? drop(p, tray, rnd, b == LONG) : b.think(p, tray, rnd); int k = tray[q.slot]; tray[q.slot] = -1; drops[0]++;
            p.drop(k, q.x, p.world.landing(kinds[k].shape, q.x, p.top() + kinds[k].shape.reach + .3f, q.a) + q.lift + .03f, q.a);
            int guard = 0; do p.step(); while (p.phase != Pile.READY && p.phase != Pile.OVER && guard++ < 1500);
             if (p.loser < 0) high = Math.max(high, p.top()); if (s.kind == Road.BELL && !MEASURE) { if (s.bells.length == 0 && p.top() >= s.ribbon) return true; int left = 0; for (int i = 0; i < s.bells.length; i += 2) { if (p.phase == Pile.READY && p.topAt(s.bells[i], .3f) >= s.bells[i + 1]) rung[i / 2] = true; if (!rung[i / 2]) left++; } if (s.bells.length > 0 && left == 0) return true; } if (p.loser >= 0) return p.loser != 0;
        }
        return true;
    }
    /** How much the thoughtful ones like to leave others awake for a rival; alone they avoid it. */
    static final float RASCAL = Float.parseFloat(System.getProperty("rascal", "4"));
    static final String WHO = System.getProperty("who", "01234");
    static float high; static final boolean MEASURE = Boolean.getBoolean("measure");
    public static void main(String[] a) throws Exception {
        kinds = Kind.all(new String(Files.readAllBytes(Paths.get("assets/art/models.txt")), "UTF-8").trim()); int games = Integer.parseInt(a[0]); String[] what = {"match", "bell", "all", "quiet"};
        for (int i = Integer.parseInt(a[1]); i <= Integer.parseInt(a[2]); i++) {
            Road.Stop s = Road.stop(i); StringBuilder o = new StringBuilder(String.format("%2d %-5s", i, what[s.kind])); long t = System.nanoTime();
            if (MEASURE) { for (Brain me : ME) { float[] h = new float[games]; for (int g = 0; g < games; g++) { high = 0; game(s, me, i * 1000L + g, new int[1]); h[g] = high; } Arrays.sort(h); o.append(String.format("  %.1f %.1f %.1f |", h[games / 4], h[games / 2], h[games * 3 / 4])); } System.out.println(o); continue; }
            for (Brain me : ME) { if (WHO.indexOf(me == ME[0] ? '0' : me == ME[1] ? '1' : me == ME[2] ? '2' : me == ME[3] ? '3' : '4') < 0) continue; int won = 0; int[] n = {0}; for (int g = 0; g < games; g++) if (game(s, me, i * 1000L + g, n)) won++; o.append(String.format("  %3d%% (%4.1f)", 100 * won / games, n[0] / (float) games)); }
            System.out.println(o + String.format("  %.0fs", (System.nanoTime() - t) / 1e9));
        }
    }
}
