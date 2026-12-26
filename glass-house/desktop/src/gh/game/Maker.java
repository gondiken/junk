package gh.game;

import gh.sim.*;
import java.util.*;

/** Looks for one-stone puzzles: Maker seed seconds. Prints share of throws that solve it, hall, need, stones. With "check" it solves every puzzle in the game. */
public final class Maker {
    static final float[] REACH = {11, 11.4f, 11.8f, 12.2f, 12.6f, 13, 13.4f, 13.8f, 14.2f, 14.6f, 15.2f, 16, 17.5f, 19.5f, 22, 25, 29, 34};

    /** How many throws of a fixed set reach each count, and the best small neighbourhood for each. */
    static float[][] solve(Sheet s) {
        int nx = 43;
        int[][][] c = new int[2][REACH.length][nx];
        Sheet t = new Sheet();
        for (int q = 0; q < 2; q++) for (int r = 0; r < REACH.length; r++) for (int i = 0; i < nx; i++) {
            t.copy(s);
            t.launch(new Shot(-1.68f + i * 0.08f, REACH[r], q * 2 - 1), 0, 1);
            t.settle(); t.clear();
            c[q][r][i] = t.count();
        }
        float[][] o = new float[6][2];
        for (int n = 1; n < 6; n++) {
            int k = 0, best = 0;
            for (int q = 0; q < 2; q++) for (int r = 0; r < REACH.length; r++) for (int i = 0; i < nx; i++) if (c[q][r][i] >= n) {
                k++;
                int m = 0;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (r + a >= 0 && r + a < REACH.length && i + b >= 0 && i + b < nx && c[q][r + a][i + b] >= n) m++;
                best = Math.max(best, m);
            }
            o[n][0] = k / (float) (2 * REACH.length * nx); o[n][1] = best;
        }
        return o;
    }

    public static void main(String[] a) {
        if (a[0].equals("check")) {
            int bad = 0;
            for (int i = 0; i < Puzzles.COUNT; i++) {
                Sheet s = Puzzles.sheet(i);
                s.drag = Data.DRAG[Puzzles.hall(i)]; s.bend = Data.BEND[Puzzles.hall(i)];
                float[] v = solve(s)[Puzzles.need(i)];
                if (v[0] <= 0 || v[1] < 4 || s.count() >= Puzzles.need(i)) { bad++; System.out.println("puzzle " + (i + 1) + " share " + v[0] + " room " + v[1]); }
            }
            System.out.println(bad == 0 ? "All puzzles can be solved" : bad + " bad");
            System.exit(bad);
        }
        Random r = new Random(Long.parseLong(a[0]));
        long end = System.currentTimeMillis() + Long.parseLong(a[1]) * 1000;
        while (System.currentTimeMillis() < end) {
            int hall = r.nextInt(6), n = 2 + r.nextInt(3 + hall / 2);
            Sheet s = new Sheet();
            s.drag = Data.DRAG[hall]; s.bend = Data.BEND[hall];
            for (int k = 0; k < n; k++) for (int tries = 0; tries < 50; tries++) {
                boolean guard = r.nextInt(3) == 0;
                float x, z;
                if (guard) { x = (r.nextFloat() - 0.5f) * 1.8f; z = 8.6f + r.nextFloat() * 2.4f; }
                else { double g = r.nextDouble() * 6.283, d = Math.sqrt(r.nextDouble()) * 1.6; x = (float) (Math.cos(g) * d); z = 13 + (float) (Math.sin(g) * d); }
                x = Math.round(x * 100) / 100f; z = Math.round(z * 100) / 100f;
                boolean ok = true;
                for (Stone o : s.stones) if (Math.hypot(o.x - x, o.z - z) < 0.42) ok = false;
                if (ok) { s.stones.add(new Stone(r.nextInt(5) < 3 ? 1 : 0, x, z)); break; }
            }
            if (s.count() > 0 || s.nearest(1) > 1.4f) continue;
            float[][] v = solve(s);
            int need = 0;
            for (int k = 1; k < 5; k++) if (v[k][0] > 0.004f && v[k][0] < 0.09f && v[k][1] >= 5) need = k;
            if (need == 0) continue;
            StringBuilder b = new StringBuilder();
            b.append(String.format("%.4f %d %d", v[need][0], hall, need));
            for (Stone o : s.stones) b.append(' ').append(o.side).append(' ').append(Math.round(o.x * 100)).append(' ').append(Math.round(o.z * 100));
            System.out.println(b);
        }
    }
}
