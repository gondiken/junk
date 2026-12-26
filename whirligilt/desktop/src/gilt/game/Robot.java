package gilt.game;

import gilt.sim.*;
import java.util.Random;

/**
 * Plays every bowl many times with players of different kinds and prints how often each wins, and how long a fall lasts.
 * still: only throws. chase: always leans at the rival. flick: thrusts at the rival without a pause. tap: touches at random. calm: a middling player who thinks. good: a good one. thumb: flicks at what is near every second or so, rests between, and keeps off the rim.
 * wild: flicks whenever it can and leans at the rival the rest of the time. plan: does what the coach teaches (keeps near the middle, lets go to rest, strikes while the edge is close behind the rival), a moment late and with an unsteady hand.
 */
public final class Robot {
    /** The help that a player gets after losses, 0 to 0.30. */
    static double ease;
    static final String[] KIND = {"still", "chase", "flick", "tap", "calm", "good", "thumb", "wild", "plan", "rush"};
    public static void main(String[] a) throws Exception {
        ease = a.length > 1 ? Double.parseDouble(a[1]) : 0; final int games = a.length > 0 ? Integer.parseInt(a[0]) : 24; final int n = Match.ROAD.length; final double[][][] r = new double[n][KIND.length][];
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(4);
        for (int m = 0; m < n; m++) for (int k = 0; k < KIND.length; k++) { final int mm = m, kk = k; ex.submit(new Runnable() { public void run() { try { r[mm][kk] = play(mm, kk, games); } catch (Throwable t) { t.printStackTrace(); } } }); }
        ex.shutdown(); ex.awaitTermination(1, java.util.concurrent.TimeUnit.HOURS);
        System.out.print("bowl "); for (String s : KIND) System.out.printf("%7s", s); System.out.println("   calm: seconds a fall, falls by the rim (won / lost)");
        for (int m = 0; m < n; m++) { System.out.printf("%4d ", m + 1); for (int k = 0; k < KIND.length; k++) System.out.printf("%6.0f%%", 100 * r[m][k][0]); double[] c = r[m][4]; System.out.printf("   %4.1f  %3.0f%% %3.0f%%%n", c[1], 100 * c[2], 100 * c[3]); }
    }

    /** A sensible top for the bowl: the best of those already won, by a rough rule. */
    static Design pick(int m, int kind, Random r) { int have = m; return Design.ALL[kind == 3 || have == 0 ? 0 : have - r.nextInt(Math.min(have, 7))]; }

    static double[] play(int m, int kind, int games) {
        double wins = 0, time = 0, falls = 0, rimW = 0, w = 0, rimL = 0, l = 0;
        for (int g = 0; g < games; g++) {
            Random r = new Random(g * 991 + m * 13 + kind);
            Bout b = new Bout(Match.ROAD[m], pick(m, kind, r), g + 1, ease); Finger f = new Finger(kind, r);
            while (!b.finished()) {
                b.ready(); b.launch((r.nextDouble() - .5) * .8, 1, 0.5 + 0.5 * r.nextDouble()); double t = 0; f.fresh();
                while (b.state == Bout.RUN && t < 120) { f.run(b, 1 / 60.0); b.run(1 / 60.0); t += 1 / 60.0; }
                if (t >= 120) { System.out.println("endless fall in bowl " + (m + 1)); break; }
                time += t; falls++;
                if (b.lastWon) { w++; boolean rim = false; for (int i = 1; i < b.world.tops.length; i++) rim |= b.world.tops[i].out; if (rim) rimW++; } else { l++; if (b.world.tops[0].out) rimL++; }
            }
            if (b.won > b.lost) wins++;
        }
        return new double[]{wins / games, time / falls, rimW / Math.max(1, w), rimL / Math.max(1, l)};
    }

    /** The robot's finger. */
    static final class Finger {
        final int kind; final Random r; double next, wait, seen, tx, ty; boolean on; Brain head;
        Finger(int k, Random r) { kind = k; this.r = r; }
        void fresh() { next = seen = 0; wait = kind == 9 ? 0 : 0.8; on = false; if (kind == 4 || kind == 5) head = new Brain(kind == 4 ? Brain.RING : Brain.HUNT, kind == 4 ? 0.45 : 0.75, r.nextLong()); }
        private void flick(Top t, Top foe, double shaky, double power) { double e = Math.atan2(foe.p[1] + foe.v[1] * .08 - t.p[1], foe.p[0] + foe.v[0] * .08 - t.p[0]) + r.nextGaussian() * shaky; t.thrust = true; t.thrustX = Math.cos(e) * power; t.thrustY = Math.sin(e) * power; }
        void run(Bout b, double dt) {
            Top t = b.world.tops[0]; if (t.out || t.down) return; next -= dt; wait -= dt;
            Top foe = null; double best = 9; for (int i = 1; i < b.world.tops.length; i++) if (!b.gone(i)) { Top o = b.world.tops[i]; double d = Math.hypot(o.p[0] - t.p[0], o.p[1] - t.p[1]); if (d < best) { best = d; foe = o; } }
            if (foe == null) return;
            switch (kind) {
                case 0: return;
                case 1: if (next <= 0) { next = 0.15; tx = foe.p[0]; ty = foe.p[1]; } t.steer = true; t.tx = tx; t.ty = ty; return;
                case 2: if (wait <= 0) { wait = 0.45; double dx = foe.p[0] - t.p[0], dy = foe.p[1] - t.p[1], k = Math.hypot(dx, dy) + 1e-9, e = Math.atan2(dy, dx) + r.nextGaussian() * .15; t.thrust = true; t.thrustX = Math.cos(e); t.thrustY = Math.sin(e); } return;
                case 3: if (next <= 0) { next = 0.3 + 0.7 * r.nextDouble(); on = r.nextInt(3) > 0; double an = r.nextDouble() * 6.28, q = Math.sqrt(r.nextDouble()) * .16; tx = Math.cos(an) * q; ty = Math.sin(an) * q; if (r.nextInt(5) == 0) { t.thrust = true; t.thrustX = Math.cos(an) * .6; t.thrustY = Math.sin(an) * .6; } } t.steer = on; t.tx = tx; t.ty = ty; return;
                case 6: {
                    double q = Math.hypot(t.p[0], t.p[1]);
                    if (best < 0.13 && wait <= 0) { wait = 1.2 + 0.3 * r.nextDouble(); double dx = foe.p[0] + foe.v[0] * .08 - t.p[0], dy = foe.p[1] + foe.v[1] * .08 - t.p[1], e = Math.atan2(dy, dx) + r.nextGaussian() * .12; t.thrust = true; t.thrustX = Math.cos(e) * .85; t.thrustY = Math.sin(e) * .85; t.steer = false; return; }
                    if (q < 0.09 && best < 0.12) { t.steer = false; return; }
                    t.steer = true; if (q > 0.09) { t.tx = t.ty = 0; } else { t.tx = foe.p[0]; t.ty = foe.p[1]; } return; }
                case 9: if (wait <= 0) { wait = 0.6; flick(t, foe, 0.03, .9); } t.steer = false; return;
                case 7: if (wait <= 0 && best < 0.2) { wait = 0.7 + 0.3 * r.nextDouble(); flick(t, foe, .12, .85); } else { t.steer = true; t.tx = foe.p[0]; t.ty = foe.p[1]; } return;
                case 8: {
                    double q = Math.hypot(t.p[0], t.p[1]); seen = b.world.open(t, foe, null) > 0 ? seen + dt : 0;
                    if (seen > 0.12 + 0.08 * r.nextDouble() && best < 0.14 && wait <= 0) { wait = 1.1 + 0.4 * r.nextDouble(); flick(t, foe, .15, .85); t.steer = false; return; }
                    t.steer = q > 0.055; t.tx = t.ty = 0; return; }
                default: head.run(b.world, 0, dt);
            }
        }
    }
}
