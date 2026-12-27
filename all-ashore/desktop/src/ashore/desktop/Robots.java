package ashore.desktop;

import ashore.sim.*;

/** Plays every stretch with test players and prints how it went: Robots [from] [to] [t for a trace]. */
public final class Robots {
    public static World play(int n, World.Kit k, float late, float bend, double seed, boolean lazy, boolean frees, float most, boolean trace) {
        World w = new World(Levels.make(n), k); Bot b = new Bot(w, late, bend, seed); b.lazy = lazy; b.frees = frees; int was = -1; float said = 0;
        while (w.time < most && !w.won && !w.lost) { b.step(); w.step(); if (trace && (b.at != was || w.time > said + 5)) { Level.Step s = b.now(); System.out.printf("  %.1f step %d kind %s  at %.1f %.1f %.1f state %d hearts %d tide %d %s%n", w.time, b.at, s == null ? "-" : s.kind + String.format(" (%.1f %.1f)", s.x, s.z), w.x, w.y, w.z, w.state, w.hearts, w.tide, w.lastHurt); was = b.at; said = w.time; } }
        if (!w.won && !trace) { Level.Step s = b.now(); stuck = "step " + b.at + "/" + w.L.route.size() + " kind " + (s == null ? "-" : s.kind) + String.format(" at %.1f %.1f %.1f state %d", w.x, w.y, w.z, w.state); } else stuck = ""; return w;
    }
    static String stuck = "";
    static World.Kit kit(int land) { World.Kit k = new World.Kit(); if (land > 1) k.reach = 12.5f; if (land > 2) k.breath = 7; if (land > 1) k.hearts++; if (land > 3) k.hearts++; return k; }
    public static void main(String[] a) {
        int from = a.length > 0 ? Integer.parseInt(a[0]) : 0, to = a.length > 1 ? Integer.parseInt(a[1]) : Levels.ALL - 1; if (a.length > 2) { play(from, kit(Levels.land(from)), .15f, 4, 1, false, a[2].equals("t"), 300, true); return; }
        int bad = 0; for (int n = from; n <= to; n++) {
            int l = Levels.land(n); StringBuilder o = new StringBuilder(); String why = ""; float secs = 0; Level lv = Levels.make(n); String[] who = {"good", "late", "slow", "lazy"}; float[] late = {.12f, .25f, .5f, .2f}, bend = {3, 8, 22, 6};
            for (int m = 0; m < 4; m++) { int won = 0, hurt = 0, lost = 0; int runs = 5; for (int i = 0; i < runs; i++) { World w = play(n, kit(l), late[m], bend[m], i * 1.3, m == 3, i % 2 == 0, 600, false); if (w.won) { won++; if (m == 0) secs += w.time / runs; } else if (m == 0) why = (w.lost ? "lost to " + w.lastHurt : "stuck") + " " + stuck; hurt += w.hurts; lost += w.folkLost; } o.append(String.format("  %s %d/%d h%.1f%s", who[m], won, runs, hurt / 5f, lv.folk > 0 ? " -" + lost / 5 : "")); if (m == 0 && won < runs) bad++; }
            System.out.printf("%2d %-3s %-28s%s  %.0fs %s%n", n, lv.id, lv.name, o, secs, why);
        } System.out.println("not always passed by the good one: " + bad);
    }
}
