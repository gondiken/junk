package far.desktop;

import far.game.Moves;
import far.gfx.*;
import far.sim.*;
import java.nio.file.*;

/**
 * Watches every joint of every player through every story move, which stills cannot show: feet that slide while they carry somebody,
 * feet under the grass, everybody in the air at once, and joints that jump. Usage: Limbs from to [list]
 */
final class Limbs {
    public static void main(String[] a) throws Exception {
        Moves m = new Moves(Files.readAllBytes(Paths.get("assets/moves.txt")));
        int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]);
        long steps = 0, slides = 0, sunk = 0, jumps = 0;
        double skate = 0, down = 0;
        int strikes = 0, still = 0; double slow = 0;
        int told = 0, last = -1;
        java.util.Map<String, Integer> where = new java.util.TreeMap<String, Integer>();
        for (int l = from; l < to; l++) for (Move q : m.story[l]) {
            Reel r = new Reel();
            r.open(q, Boots.PLAIN);
            for (Kick k : q.way) if (r.over < 0) r.strike(k);
            r.after(r.n + 420);
            // How fast everybody is going as they strike: nobody should have stopped first.
            for (Act c : r.acts) if (c.kind == Act.KICK || c.kind == Act.HEAD) {
                double v = 9;
                for (int i = c.at - 14; i <= c.at + 8; i++) v = Math.min(v, speed(r.who[c.man], i));
                strikes++;
                slow += v;
                if (v >= 1) continue;
                still++;
                if (a.length > 2) System.out.printf("move %d man %d strikes at %d with only %.1f m/s%n", l, c.man, c.at, v);
            }
            for (int w = 0; w < r.who.length; w++) {
                Motion o = new Motion(Body.of(w % 3 == 1), 1, w);
                float[][] was = new float[Body.BONES][3], v = new float[Body.BONES][3];
                float[] s = new float[4];
                float[][] sole = new float[2][4];
                for (int i = 0; i < r.n; i++) {
                    o.sees(r, i, w);
                    o.step(r.who[w], i, r.acts, w, r.ball(i, 0), r.ball(i, 1), r.ball(i, 2));
                    steps++;
                    for (int b = 0; b < Body.BONES; b++) {
                        float[] p = o.joint(b);
                        float d = 0;
                        for (int c = 0; c < 3; c++) { float n = (p[c] - was[b][c]) * 60; if (i > 1) d += (n - v[b][c]) * (n - v[b][c]); v[b][c] = i > 0 ? n : 0; was[b][c] = p[c]; }
                        // A change of speed of nine metres a second within one sixtieth is no human movement.
                        if (i > 2 && d > ((b - 5) % 8 >= 4 && b >= 5 ? 196 : 81)) {
                            jumps++;
                            if (i == last) continue;
                            last = i;
                            String key = part(b) + near(r, w, i);
                            Integer c = where.get(key);
                            where.put(key, c == null ? 1 : c + 1);
                            if (told++ < 3) System.out.printf("jump %.0f m/s move %d man %d step %d of %d bone %d %s%n", Math.sqrt(d), l, w, i, r.over, b, key);
                        }
                    }
                    for (int f = 0; f < 2; f++) {
                        o.sole(f, s);
                        if (s[2] < -0.045f) sunk++;
                        if (i > 0 && s[2] < 0.012f && sole[f][2] < 0.012f) { double d = Math.hypot(s[0] - sole[f][0], s[1] - sole[f][1]); skate += d; down++; if (d > 0.03) slides++; }
                        System.arraycopy(s, 0, sole[f], 0, 4);
                    }
                }
            }
        }
        System.out.printf("%d bodies' steps; standing feet slide %.1f mm a step on average, more than 3 cm in %.2f%%; below the grass %.2f%%; jumps %d%n", steps, skate / down * 1000, 100 * slides / down, 50.0 * sunk / steps, jumps);
        System.out.printf("%d strikes, slowest moment of the last stride %.1f m/s on average, %d below 1 m/s%n", strikes, slow / strikes, still);
        for (java.util.Map.Entry<String, Integer> e : where.entrySet()) if (e.getValue() > 2) System.out.println(e.getValue() + " " + e.getKey());
    }

    private static double speed(Track t, int i) { return Math.hypot(t.vx(i), t.vz(i)); }
    private static String part(int bone) { return bone < 5 ? "trunk " : bone >= 13 ? "l" + (bone - 13) + " " : "r" + (bone - 5) + " "; }

    /** What somebody was in the middle of. */
    private static String near(Reel r, int man, int i) {
        int near = 99, kind = 0;
        for (Act c : r.acts) if (c.man == man && Math.abs(i - c.at) < Math.abs(near)) { near = i - c.at; kind = c.kind; }
        return kind == 0 ? "no act, mood " + r.who[man].mood(i) : "act " + kind + " at " + near / 4 * 4;
    }
}
