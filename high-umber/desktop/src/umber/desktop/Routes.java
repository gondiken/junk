package umber.desktop;

import umber.sim.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Makes assets/routes.txt: for every climb it tries designs until one can be planned and played to the top without a slip. */
public final class Routes {
    /** place 0 to 8, climb 0 to 5; place 9 is the big wall. */
    static Maker.Plan plan(int place, int climb, int seed) {
        Maker.Plan p = new Maker.Plan(seed);
        // The last three mountains start again a little easier: each has something new to get used to.
        float t = place < 6 ? (place * 6 + climb) / 35f : 0.52f + 0.075f * climb + 0.04f * (place - 6);
        p.height = place > 5 ? 9.2f + 0.6f * climb + 0.3f * (place - 6) : 0.9f * (place == 0 && climb == 0 ? 6.2f : 7.5f + 0.7f * climb + 0.9f * place);
        // Further apart, smaller, fewer to choose from: the first climb is a ladder, the last ones take thought at every move.
        p.gap = 0.36f + 0.15f * t;
        p.extra = 0.80f - 0.62f * t;
        p.feet = 1 - 0.28f * t;
        p.wander = 0.35f + 0.7f * t;
        // And longer between rests.
        p.run = 3.8f + 1.8f * t;
        float small = Math.max(0, 0.02f + 0.72f * t - (climb == 0 ? 0.08f : 0));
        switch (place) {
            case 0: p.edges = climb < 2 ? 0 : 0.10f * climb; break;
            case 1: p.edges = 0.35f + small; p.sides = climb < 2 ? 0 : 0.12f; break;
            case 2: p.domes = 0.22f + 0.05f * climb; p.edges = small * 0.7f; p.sides = climb > 2 ? 0.15f : 0.05f; break;
            case 3: p.roots = 1 + (climb + 1) / 3; p.edges = small * 0.7f; p.domes = 0.12f; p.sides = 0.12f; break;
            case 4: p.leaps = 1 + climb / 3; p.sides = 0.22f; p.edges = small * 0.65f; p.domes = 0.12f; break;
            case 6: p.crust = 0.30f + 0.06f * climb; p.edges = 0.10f + 0.03f * climb; p.sides = climb > 1 ? 0.10f : 0; p.leaps = climb == 3 || climb == 5 ? 1 : 0; p.extra += 0.12f; break;
            case 7: p.wind = 2.4f + 0.5f * climb; p.edges = 0.18f + 0.03f * climb; p.domes = climb > 1 ? 0.12f : 0; p.roots = climb == 2 || climb == 4 ? 2 : climb > 4 ? 1 : 0; p.leaps = climb == 3 || climb == 5 ? 1 : 0; break;
            case 8: p.streams = 1 + (climb + 1) / 2; p.edges = 0.12f + 0.03f * climb; p.domes = 0.10f; p.sides = 0.10f; p.extra += 0.12f; p.roots = climb == 3 ? 1 : 0; p.leaps = climb == 4 ? 1 : 0;
                if (climb == 5) { p.wind = 3f; p.crust = 0.25f; p.streams = 2; } break;
            default: p.edges = 0.34f; p.sides = 0.20f; p.domes = 0.26f + 0.02f * climb; p.roots = 1 + climb / 4; p.leaps = climb > 1 ? 1 : 0; p.bare = climb;
        }
        return p;
    }

    /** How hard it is: how spent the arms get without a rest, and how small the hand holds are. Easy is under 0.5, hard over 1. */
    static float hard(Route r, List<Maker.Way> ways) {
        float sum = 0, small = 0, n = 0;
        Lab.NONSTOP.set(true);
        for (int k = 0; k < ways.size(); k++) {
            Lab.BURNT.set(0f);
            boolean up = Lab.play(r, r.stances.get(k), ways.get(k), null, 1, false);
            sum += up ? Lab.BURNT.get() : 1.1f;
        }
        Lab.NONSTOP.remove();
        for (Hold h : r.holds) if (h.type != Hold.CHIP && h.type < Hold.ROOT) {
            n++;
            if (h.type != Hold.JUG) small++;
        }
        return sum / ways.size() + 0.5f * small / n;
    }

    static String make(int place, int climb) {
        int i = place * 6 + climb, found = 0;
        // Within a mountain it rises too, and the next one starts a little easier than the last one ended.
        float want = place < 6 ? 0.36f + 0.72f * (place * 5 + climb) / 30f : 0.70f + 0.05f * climb + 0.04f * (place - 6), gear = Math.min(1, place / 6f), best = 1e9f, bestHard = 0;
        Route keep = null;
        String how = "";
        for (int k0 = 1; k0 < (i < 24 ? 100 : 500) && found < (i < 6 ? 8 : i < 36 ? 30 : 12); k0++) {
            int seed = 1000 * place + 100 * climb + k0 % 100 + k0 / 100 * 10000 + Integer.getInteger("salt", 0) * 100000;
            Route r = Route.read(Maker.draw(plan(place, climb, seed)).write());
            // Nobody should get up by pulling on the next highest thing, but for the first two climbs.
            float[] lazy = Lazy.climb(r, gear, 0.2f, false, false);
            if (i > 1 && lazy[0] > 0) continue;
            if (i < 14 && Lazy.climb(r, gear, 0.3f, true, false)[0] == 0) continue;
            int moves = 0;
            boolean fine = true;
            List<Maker.Way> ways = new ArrayList<Maker.Way>();
            // From each ring to the next, then to the top: every rest is a new start.
            for (int k = 0; fine && k < r.rings.size(); k++) {
                Maker.Way w = Maker.findTo(r, r.stances.get(k), k + 1 < r.rings.size() ? r.stances.get(k + 1) : null, 350);
                fine = w.done && Lab.play(r, r.stances.get(k), w, null, 1, false);
                if (fine && r.wind > 0) {
                    Lab.PHASE.set(4f);
                    fine = Lab.play(r, r.stances.get(k), w, null, 1, false);
                    Lab.PHASE.remove();
                }
                moves += w.moves.size();
                ways.add(w);
            }
            if (!fine) continue;
            found++;
            float hard = hard(r, ways), off = Math.abs(hard - want);
            if (off < best) {
                best = off;
                keep = r;
                bestHard = hard;
                how = String.format("%d %d: seed %d, %.1f m, %d holds, %d moves, %d rings", place, climb, seed, r.height, r.holds.size(), moves, r.rings.size());
            }
        }
        System.out.printf("%s, hard %.2f of %.2f wanted, from %d%n", keep == null ? "no luck " + place + " " + climb : how, bestHard, want, found);
        return keep == null ? null : keep.write();
    }

    static Hold up(Hold h, float dx, float dy) {
        return h.moves() ? Hold.root(h.px + dx, h.py + dy, h.length, h.seed) : new Hold(h.type, h.x + dx, h.y + dy, h.nx, h.ny, h.wide, h.seed);
    }

    /** The big wall: climbs stood on top of each other, each joined to the one below by a ledge. */
    static String wall() {
        Route all = null;
        int parts = 12, tries = 0, moves = 0;
        List<Route> under = new ArrayList<Route>();
        int[] next = new int[parts];
        for (int n = 0; n < parts; n++)
            for (int bad = 0; ; bad++) {
                // When nothing fits on the part below, that one is drawn again.
                if (bad == 8 && n > 0) { all = under.remove(--n); bad = 0; }
                int seed = 9001 + 100 * n + next[n]++;
                tries++;
                Maker.Plan p = plan(5, 0, seed);
                p.height = 9; p.run = 4.1f; p.extra = 0.55f - 0.03f * n; p.edges = 0.16f + 0.035f * n; p.sides = n > 1 ? 0.16f : 0; p.domes = n > 3 ? 0.16f : 0; p.roots = n % 3 == 1 ? 1 : 0; p.leaps = n % 3 == 2 ? 1 : 0; p.bare = n / 3; p.gap = 0.40f + 0.008f * n; p.feet = 0.95f - 0.012f * n; p.wander = 0.6f;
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
                if (fine) { under.add(all); all = r; moves += m; break; }
            }
        System.out.printf("wall: %.0f m, %d holds, about %d moves, %d rings, %d tries%n", all.height, all.holds.size(), moves, all.rings.size(), tries);
        return all.write();
    }

    public static void main(String[] a) throws Exception {
        final String[] out = new String[55];
        ExecutorService e = Executors.newFixedThreadPool(4);
        final boolean wallOnly = a.length > 1;
        // Only some, as -Donly=" 4 35 ", with other seeds from -Dsalt=1 on: for a climb that has shown a fault.
        String only = System.getProperty("only");
        if (!wallOnly && System.getProperty("only") != null) { List<String> had = Files.readAllLines(Paths.get(a[0])); for (int i = 0; i < 55; i++) out[i] = had.get(i); }
        if (wallOnly) { List<String> had = Files.readAllLines(Paths.get(a[0])); for (int i = 0; i < 54; i++) out[i] = had.get(i); out[54] = wall(); }
        else for (int i = 53; i >= 0; i--) { if (only != null && !only.contains(" " + i + " ")) continue; final int k = i; e.submit(new Runnable() { public void run() { try { out[k] = k == 54 ? wall() : make(k / 6, k % 6); } catch (Throwable t) { t.printStackTrace(); } } }); }
        e.shutdown(); e.awaitTermination(1, TimeUnit.HOURS);
        StringBuilder b = new StringBuilder();
        for (String s : out) b.append(s).append('\n');
        Files.write(Paths.get(a[0]), b.toString().getBytes("UTF-8"));
    }
}
