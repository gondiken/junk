package umber.desktop;

import umber.sim.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Makes assets/routes.txt: for every climb it tries designs until one can be planned and played to the top without a slip. */
public final class Routes {
    /** place 0 to 5, climb 0 to 5; place 6 is the big wall. */
    static Maker.Plan plan(int place, int climb, int seed) {
        Maker.Plan p = new Maker.Plan(seed);
        float t = (place * 6 + climb) / 35f;
        p.height = place == 0 && climb == 0 ? 6.2f : 7.5f + 0.7f * climb + 0.9f * place;
        p.gap = 0.36f + 0.10f * t;
        p.extra = 0.75f - 0.35f * t;
        p.feet = 1 - 0.2f * t;
        p.wander = 0.35f + 0.5f * t + 0.05f * climb;
        switch (place) {
            case 0: p.edges = climb < 2 ? 0 : 0.10f * climb; break;
            case 1: p.edges = 0.55f + 0.05f * climb; p.sides = climb < 2 ? 0 : 0.10f; break;
            case 2: p.domes = 0.25f + 0.04f * climb; p.edges = 0.10f; p.sides = climb > 2 ? 0.15f : 0; break;
            case 3: p.roots = 1 + (climb + 1) / 3; p.edges = 0.2f; p.sides = 0.1f; break;
            case 4: p.leaps = 1 + climb / 3; p.sides = 0.2f; p.edges = 0.2f; break;
            default: p.edges = 0.28f; p.sides = 0.18f; p.domes = 0.18f; p.roots = 1 + climb / 4; p.leaps = climb > 1 ? 1 : 0; p.bare = climb;
        }
        return p;
    }

    static String make(int place, int climb) {
        for (int seed = 1000 * place + 100 * climb + 1; ; seed++) {
            Route r = Route.read(Maker.draw(plan(place, climb, seed)).write());
            int moves = 0;
            boolean fine = true;
            float worst = 0;
            // From each ring to the next, then to the top: every rest is a new start.
            for (int k = 0; fine && k < r.rings.size(); k++) {
                Maker.Way w = Maker.findTo(r, r.stances.get(k), k + 1 < r.rings.size() ? r.stances.get(k + 1) : null, 350);
                fine = w.done && Lab.play(r, r.stances.get(k), w, null, 1, false);
                moves += w.moves.size();
            }
            if (!fine) { if (seed % 100 == 99) { System.out.println("no luck " + place + " " + climb); return null; } continue; }
            System.out.printf("%d %d: seed %d, %.1f m, %d holds, %d moves, %d rings%n", place, climb, seed, r.height, r.holds.size(), moves, r.rings.size());
            return r.write();
        }
    }

    static Hold up(Hold h, float dx, float dy) {
        return h.moves() ? Hold.root(h.px + dx, h.py + dy, h.length, h.seed) : new Hold(h.type, h.x + dx, h.y + dy, h.nx, h.ny, h.wide, h.seed);
    }

    /** The big wall: climbs stood on top of each other, each joined to the one below by a ledge. */
    static String wall() {
        Route all = null;
        int parts = 12, tries = 0, moves = 0;
        for (int n = 0; n < parts; n++)
            for (int seed = 9001 + 100 * n; ; seed++) {
                tries++;
                Maker.Plan p = plan(5, 0, seed);
                p.height = 9; p.edges = 0.10f + 0.03f * n; p.sides = n > 1 ? 0.16f : 0; p.domes = n > 3 ? 0.16f : 0; p.roots = n % 3 == 1 ? 1 : 0; p.leaps = n % 3 == 2 ? 1 : 0; p.bare = n / 3; p.gap = 0.38f + 0.006f * n; p.feet = 0.95f; p.wander = 0.6f;
                Route q = Maker.draw(p), r = new Route();
                float dy = all == null ? 0 : all.height, dx = all == null ? 0 : all.top.x;
                int below = all == null ? 0 : (int) dy;
                r.height = dy + 9; r.seed = 77;
                r.middle = new float[below + 12]; r.half = new float[below + 12];
                for (int i = 0; i < r.middle.length; i++) { r.middle[i] = i < below ? all.middle[i] : q.middle[Math.min(11, i - below)] + dx; r.half[i] = i < below ? all.half[i] : q.half[Math.min(11, i - below)]; }
                int first = 0;
                if (all != null) {
                    r.holds.addAll(all.holds); r.holds.remove(all.top);
                    r.rings.addAll(all.rings); r.stances.addAll(all.stances);
                    r.holds.add(new Hold(Hold.LEDGE, dx, dy, 0, 1, 0.55f, 5)); r.holds.add(new Hold(Hold.JUG, dx - 0.03f, dy + 0.78f, 0, 1, 0.06f, 6));
                    first = all.rings.size() - 1;
                }
                Map<Hold, Hold> to = new HashMap<Hold, Hold>();
                for (Hold h : q.holds) { Hold u = up(h, dx, dy); to.put(h, u); r.holds.add(u); }
                r.top = to.get(q.top);
                for (int i = 0; i < q.rings.size(); i++) {
                    r.rings.add(new float[]{q.rings.get(i)[0] + dx, q.rings.get(i)[1] + dy});
                    Hold[] st = new Hold[4]; for (int k = 0; k < 4; k++) st[k] = to.get(q.stances.get(i)[k]); r.stances.add(st);
                }
                r = Route.read(r.write());
                boolean fine = true; int m = 0;
                for (int k = first; fine && k < r.rings.size(); k++) {
                    Maker.Way w = Maker.findTo(r, r.stances.get(k), k + 1 < r.rings.size() ? r.stances.get(k + 1) : null, 350);
                    fine = w.done && Lab.play(r, r.stances.get(k), w, null, 1, false); m += w.moves.size(); if (!fine) System.out.println("    stopped at ring " + k + " of " + r.rings.size() + " planned " + w.done + " best " + w.best + " looked " + w.looked);
                }
                if (tries % 5 == 0 || fine) System.out.println("  part " + n + " seed " + seed + " " + fine + " " + m);
                if (fine) { all = r; moves += m; break; }
            }
        System.out.printf("wall: %.0f m, %d holds, about %d moves, %d rings, %d tries%n", all.height, all.holds.size(), moves, all.rings.size(), tries);
        return all.write();
    }

    public static void main(String[] a) throws Exception {
        final String[] out = new String[37];
        ExecutorService e = Executors.newFixedThreadPool(4);
        final boolean wallOnly = a.length > 1;
        if (wallOnly) { List<String> had = Files.readAllLines(Paths.get(a[0])); for (int i = 0; i < 36; i++) out[i] = had.get(i); out[36] = wall(); }
        else for (int i = 35; i >= 0; i--) { final int k = i; e.submit(new Runnable() { public void run() { try { out[k] = k == 36 ? wall() : make(k / 6, k % 6); } catch (Throwable t) { t.printStackTrace(); } } }); }
        e.shutdown(); e.awaitTermination(1, TimeUnit.HOURS);
        StringBuilder b = new StringBuilder();
        for (String s : out) b.append(s).append('\n');
        Files.write(Paths.get(a[0]), b.toString().getBytes("UTF-8"));
    }
}
