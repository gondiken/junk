package far.desktop;

import far.game.Moves;
import far.gfx.*;
import far.sim.*;
import java.nio.file.*;

/**
 * Looks at every pair of players through every story move with their bodies solid: how much of one is inside another, with and
 * without the physics, and whether anybody is flung about or shakes. Usage: Shoves from to [list]
 */
final class Shoves {
    public static void main(String[] a) throws Exception {
        Moves m = new Moves(Files.readAllBytes(Paths.get("assets/moves.txt")));
        int[] before = {0}, after = {0};
        long steps = 0, flung = 0, shaky = 0;
        double time = 0;
        for (int l = Integer.parseInt(a[0]); l < Integer.parseInt(a[1]); l++) for (Move q : m.story[l]) {
            Reel r = new Reel();
            r.open(q, Boots.PLAIN);
            for (Kick k : q.way) if (r.over < 0) r.strike(k);
            r.after(r.n + 420);
            int n = r.who.length;
            Body[] shape = new Body[n];
            float[] tall = new float[n];
            Motion[] o = new Motion[n];
            float[][] b = new float[n][];
            for (int w = 0; w < n; w++) { shape[w] = Body.of(w % 3 == 1); tall[w] = 1; o[w] = new Motion(shape[w], 1, w); b[w] = o[w].out; }
            Flesh f = new Flesh(shape, tall);
            float[][][] p = new float[n][3][Body.BONES * 3], want = new float[n][3][Body.BONES * 3];
            float deep = 0;
            boolean[] ours = new boolean[n];
            for (int w = 0; w < n; w++) ours[w] = r.field.men[w].ours;
            float[] fall = new float[n];
            for (int i = 0; i < r.n; i++) {
                if (r.field.result == Field.GOAL && i > r.over + 20) Embrace.lead(o, r.who, shape, ours, r.field.striker(), i);
                for (int w = 0; w < n; w++) { o[w].step(r.who[w], i, r.acts, w, r.ball(i, 0), r.ball(i, 1), r.ball(i, 2)); keep(want[w], f, w, b[w]); }
                f.overlap(b, before);
                long t = System.nanoTime();
                for (int w = 0; w < n; w++) fall[w] = o[w].fall;
                f.step(b, fall);
                time += System.nanoTime() - t;
                deep = Math.max(deep, f.overlap(b, after));
                steps++;
                for (int w = 0; w < n; w++) {
                    keep(p[w], f, w, b[w]);
                    if (i < 3) continue;
                    for (int j = 0; j < Body.BONES; j++) {
                        // The change of speed the physics adds to what was meant.
                        double d = jolt(p[w], j), e = jolt(want[w], j);
                        if (d > e + 5) { flung++; if (a.length > 2 && flung < 20) System.out.printf("move %d man %d step %d of %d bone %d jolted %.0f m/s, meant %.0f%n", l, w, i, r.over, j, d, e); break; }
                        if (d > e + 1.5) { shaky++; break; }
                    }
                }
            }
            if (a.length > 2) System.out.printf("move %d deepest %.2f m%n", l, deep);
            f.free();
        }
        System.out.printf("bodies: %.2f pairs of limbs through each other a step without physics, %.3f with; %d hard jolts and %d small ones in %d steps; %.2f ms a step%n", before[0] / (double) steps, after[0] / (double) steps, flung, shaky, steps, time / steps / 1e6);
    }

    private static void keep(float[][] p, Flesh f, int w, float[] bones) { float[] o = p[2]; p[2] = p[1]; p[1] = p[0]; p[0] = o; f.joints(w, bones, o); }

    private static double jolt(float[][] p, int j) {
        double d = 0;
        for (int c = j * 3; c < j * 3 + 3; c++) { double v = (p[0][c] - 2 * p[1][c] + p[2][c]) * 60; d += v * v; }
        return Math.sqrt(d);
    }
}
