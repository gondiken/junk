package sis.lab;

import java.nio.file.*;
import java.util.*;
import sis.game.Road;
import sis.sim.*;

/** How often a random, a middling and a good player pass each stop: Stops games first last. Each stop runs on its own. */
public final class Stops {
    static Kind[] kinds;
    static final Brain[] ME = {new Brain(Brain.STEADY, 1, .30, 1), new Brain(Brain.STEADY, 5, .09, .5), new Brain(Brain.STEADY, 16, .05, .1)};
    /** 1 won, 0 lost; drops[0] counts them. */
    static boolean game(Road.Stop s, Brain me, long seed, int[] drops) {
        Random rnd = new Random(seed); boolean duel = s.kind == Road.DUEL; int n = 1 + s.rivals.length; Pile p = new Pile(kinds, s.base, n); p.seats = s.seats;
        for (int i = 0; i + 2 < s.ready.length; i += 3) p.place((int) s.ready[i], s.ready[i + 1], s.ready[i + 2], -1);
        if (s.ready.length > 0) for (int i = 0; i < 240; i++) p.world.step();
        List<Integer> bag = new ArrayList<Integer>(); int[] tray = {-1, -1, -1};
        if (!duel) for (int k : s.set) bag.add(k); p.turn = duel && s.index > 0 ? rnd.nextInt(n) : 0;
        for (int turn = 0; turn < 90; turn++) {
            for (int i = 0; i < 3; i++) if (tray[i] < 0) { if (bag.isEmpty() && duel) { for (int k : s.set) bag.add(k); Collections.shuffle(bag, rnd); } if (!bag.isEmpty()) tray[i] = bag.remove(0); }
            if (!duel && bag.isEmpty() && tray[0] < 0 && tray[1] < 0 && tray[2] < 0) return s.kind != Road.BELL;
            Brain b = p.turn == 0 ? me : s.brains[p.turn - 1]; Brain.Plan q = b.think(p, tray, rnd); int k = tray[q.slot]; tray[q.slot] = -1; drops[0]++;
            p.drop(k, q.x, p.world.landing(kinds[k].shape, q.x, p.top() + kinds[k].shape.reach + .3f, q.a) + q.lift + .03f, q.a);
            int guard = 0; do p.step(); while (p.phase != Pile.READY && p.phase != Pile.OVER && guard++ < 1500);
            if (p.loser >= 0) return p.loser != 0; if (s.kind == Road.BELL && p.top() >= s.ribbon) return true;
        }
        return true;
    }
    public static void main(String[] a) throws Exception {
        kinds = Kind.all(new String(Files.readAllBytes(Paths.get("assets/art/models.txt")), "UTF-8").trim()); int games = Integer.parseInt(a[0]); String[] what = {"match", "bell", "all", "save"};
        for (int i = Integer.parseInt(a[1]); i <= Integer.parseInt(a[2]); i++) {
            Road.Stop s = Road.stop(i); StringBuilder o = new StringBuilder(String.format("%2d %-5s", i, what[s.kind])); long t = System.nanoTime();
            for (Brain me : ME) { int won = 0; int[] n = {0}; for (int g = 0; g < games; g++) if (game(s, me, i * 1000L + g, n)) won++; o.append(String.format("  %3d%% (%4.1f)", 100 * won / games, n[0] / (float) games)); }
            System.out.println(o + String.format("  %.0fs", (System.nanoTime() - t) / 1e9));
        }
    }
}
