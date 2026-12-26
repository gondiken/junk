package umber.desktop;

import java.awt.image.BufferedImage;
import java.util.*;
import umber.game.*;
import umber.sim.*;

/** Climbs whole routes through the touch screen with a shaky finger. Finger from to [miss] [film.png place climb skip every count] */
public final class Finger {
    /** Sees every frame, when set, up to so many. */
    static Runnable watch;
    static int most = 1 << 30;

    static int[] climb(final Tour o, int place, int number, long seed, float miss, final List<BufferedImage> film, final int skip, final int every, final int count) throws Exception {
        Hand.begin(o.app, place, number);
        final int[] n = {0};
        o.gl.skip = true;
        Hand hand = new Hand(o.app, o.w, o.h, seed, miss);
        hand.frame = new Runnable() { public void run() {
            n[0]++;
            boolean keep = film != null && n[0] >= skip && (n[0] - skip) % every == 0 && film.size() < count;
            o.gl.skip = !keep && watch == null;
            o.app.frame(1 / 60f);
            if (watch != null) watch.run();
            if (keep) film.add(o.gl.image());
        } };
        hand.rest(60);
        int plans = 0, moves = 0;
        Map<String, Integer> failed = new HashMap<String, Integer>();
        Maker.barred.clear();
        while (Hand.climbing(o.app) && Hand.topped(o.app) < 0 && n[0] < most && plans < (place == umber.gfx.Look.COUNT ? 220 : 40)) {
            Climber c = Hand.climber(o.app); Route r = Hand.route(o.app);
            for (int k = 0; k < 400 && (c.hanging || c.leaper != null || c.hands() + c.feet() < 2 && k < 200); k++) hand.rest(1);
            Hold[] now = new Hold[4];
            for (Climber.Limb l : c.limbs) now[l.index] = l.on() ? l.hold : null;
            if (now[0] == null && now[1] == null) { hand.rest(30); plans++; continue; }
            int ring = Hand.ring(o.app);
            Hold[] to = ring + 1 < r.stances.size() ? r.stances.get(ring + 1) : null;
            Maker.Way w = Maker.findFrom(r, now, to, 400, c.goalX, c.goalY, c.goalTurn);
            if (!w.done) {
                Maker.loose = true;
                w = Maker.findFrom(r, now, to, 400, c.goalX, c.goalY, c.goalTurn);
                Maker.loose = false;
            }
            plans++;
            if (w.moves.isEmpty()) { Maker.barred.clear(); failed.clear(); hand.rest(20); continue; }
            for (Maker.Spot m : w.moves) {
                moves++;
                // Arms that burn get a rest where the feet stand.
                if (c.feet() > 0 && !Lab.crusty(c) && Math.max(c.limbs[0].tired, c.limbs[1].tired) > 0.6f)
                    for (int k = 0; k < 360 && !c.hanging && Math.max(c.limbs[0].tired, c.limbs[1].tired) > 0.3f; k++) hand.rest(1);
                boolean went = hand.move(m.limb, m.on[m.limb], 0.35f);
                if (!went && System.getProperty("tell") != null) System.out.printf("  %d: limb %d to type %d at %.2f,%.2f leap %b; body %.2f,%.2f on %s%n", n[0], m.limb, m.on[m.limb].type, m.on[m.limb].x, m.on[m.limb].y, m.leap, c.cx, c.cy, c.limbs[m.limb].hold == null ? "nothing" : c.limbs[m.limb].hold.type + String.format(" %.2f,%.2f", c.limbs[m.limb].hold.x, c.limbs[m.limb].hold.y));
                if (!went) {
                    // Nobody tries the same thing for ever: after two failures it looks for another way.
                    String what = m.limb + " " + r.holds.indexOf(m.on[m.limb]);
                    Integer had = failed.get(what);
                    failed.put(what, had == null ? 1 : had + 1);
                    if (had != null) Maker.barred.add(what);
                    break;
                }
                if (Hand.topped(o.app) >= 0 || !Hand.climbing(o.app)) break;
                boolean same = true;
                for (Climber.Limb l : c.limbs) if ((l.on() ? l.hold : null) != m.on[l.index]) same = false;
                if (!same) break;
            }
        }
        boolean top = Hand.climbing(o.app) && Hand.topped(o.app) >= 0;
        int falls = Hand.climbing(o.app) ? Hand.falls(o.app) : -1;
        System.out.printf("%d.%d %s in %d s: %d drags, %d went elsewhere, %d falls, %d plans%n", place, number, top ? "top" : "STUCK at " + Hand.climber(o.app).cy, n[0] / 60, hand.drags, hand.wrong, falls, plans);
        if (film != null) {
            // On to the map, where the painting changes.
            hand.rest(240);
            o.app.touch(App.DOWN, 0, o.w / 2, o.h / 2);
            hand.rest(4);
            o.app.touch(App.UP, 0, o.w / 2, o.h / 2);
            hand.rest(400);
        }
        return new int[]{top ? 1 : 0, falls, hand.drags, hand.wrong};
    }

    public static void main(String[] a) throws Exception {
        float miss = a.length > 2 ? Float.parseFloat(a[2]) : 0.1f;
        Tour o = new Tour(360, 780, null);
        if (a.length > 3) {
            List<BufferedImage> film = new ArrayList<BufferedImage>();
            climb(o, Integer.parseInt(a[4]), Integer.parseInt(a[5]), 5, miss, film, Integer.parseInt(a[6]), Integer.parseInt(a[7]), Integer.parseInt(a[8]));
            Tour.sheet(film, 8, a[3]);
            return;
        }
        int[] sum = new int[4];
        for (int i = Integer.parseInt(a[0]); i < Integer.parseInt(a[1]); i++) { int[] q = climb(o, i / 6, i % 6, 100 + i, miss, null, 0, 1, 0); for (int k = 0; k < 4; k++) sum[k] += q[k]; }
        System.out.printf("sum: %d tops, %d falls, %d drags, %d elsewhere%n", sum[0], sum[1], sum[2], sum[3]);
    }
}
