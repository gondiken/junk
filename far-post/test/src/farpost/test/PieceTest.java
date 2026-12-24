package farpost.test;

import java.util.concurrent.atomic.AtomicInteger;

import farpost.Rng;
import farpost.U;
import farpost.game.Pieces;
import farpost.sim.*;

/** Proves every set piece can be done with the starting gear, says how generous each one is, and checks replays match. */
public final class PieceTest {
    public static void main(String[] a) throws Exception {
        final AtomicInteger next = new AtomicInteger(), bad = new AtomicInteger();
        final String[] out = new String[Pieces.COUNT];
        Thread[] th = new Thread[4];
        for (int i = 0; i < 4; i++) { th[i] = new Thread() { public void run() { for (int n; (n = next.getAndIncrement()) < Pieces.COUNT; ) out[n] = solve(n, bad); } }; th[i].start(); }
        for (Thread t : th) t.join();
        for (String s : out) System.out.println(s);
        if (bad.get() > 0) throw new RuntimeException(bad.get() + " set pieces look impossible or replay differently");
        System.out.println("pieces ok");
    }

    static Kick go(Pieces.Piece p, long seed, float wait, Strike s) {
        Kick k = p.set(seed); k.cloth = false;
        for (float t = 0; t < wait; t += 1 / 60f) k.advance(1 / 60f);
        k.strike(s.copy());
        for (int i = 0; i < 900 && !k.dead(); i++) k.advance(1 / 60f);
        return k;
    }

    static String solve(int n, AtomicInteger bad) {
        Pieces.Piece p = Pieces.ALL[n];
        Rng r = new Rng(n + 5);
        int tries = 0, found = -1;
        Strike best = null; float bw = 0;
        for (; tries < 6000 && best == null; tries++) {
            Strike s = new Strike();
            s.aimX = r.range(-3.5f, 3.5f); s.aimY = r.range(-0.1f, 2.5f); s.speed = r.range(18.5f, 31); s.curl = r.range(-9.5f, 9.5f); s.dip = Strike.dipFor(s.speed);
            float w = r.range(0, 5);
            if (p.done(go(p, 1, w, s))) { best = s; bw = w; found = tries; }
        }
        if (best == null) { bad.incrementAndGet(); return (n + 1) + " " + p.name + ": NOT SOLVED"; }
        // How forgiving: the best way found, repeated with a person's wobble.
        float top = 0;
        for (int round = 0; round < 60; round++) {
            Strike c = best.copy(); float w = bw;
            if (round > 0) { c.aimX += r.gauss() * 0.4f; c.aimY += r.gauss() * 0.3f; c.curl = U.clamp(c.curl + r.gauss() * 1.8f, -9.8f, 9.8f); c.speed = Math.max(18.5f, Math.min(31, c.speed + r.gauss() * 1.5f)); w = Math.max(0, w + r.gauss() * 0.3f); }
            int ok = 0, m = 40;
            for (int i = 0; i < m; i++) { Strike q = c.copy(); q.aimX += r.gauss() * 0.2f; q.aimY += r.gauss() * 0.15f; q.curl += r.gauss() * 0.9f; q.speed = Math.max(18.5f, q.speed + r.gauss() * 0.8f); if (p.done(go(p, i + 1, w + r.gauss() * 0.08f + 0.2f, q))) ok++; if (i == 12 && ok * 100f / 13 < top - 25) { m = 13; break; } }
            if (ok * 100f / m > top) { top = ok * 100f / m; best = c; bw = w; }
        }
        // The replay must be the same kick.
        Kick k = p.set(9); k.cloth = false;
        for (int i = 0; i < 70; i++) k.advance(1 / 60f);
        k.run(); for (int i = 0; i < 20; i++) k.advance(1 / 60f);
        k.strike(best.copy());
        while (!k.dead()) k.advance(1 / 60f);
        Kick q = k.again(); q.cloth = false;
        for (int i = 0; i < 900 && !q.dead(); i++) q.advance(1 / 47f);
        String odd = "";
        if (q.result != k.result || q.through != k.through || Math.abs(q.inX - k.inX) > 1e-4f) { bad.incrementAndGet(); odd = "  REPLAY DIFFERS " + k.result + "/" + q.result; }
        return String.format("%2d %-24s first found after %4d, steady hand %3.0f%%%s", n + 1, p.name, found, top, odd);
    }
}
