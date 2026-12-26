package knot.desktop;

import java.util.Random;
import java.util.concurrent.*;
import knot.sim.*;

/** Plays every hole with players of three skills and prints their average strokes, to see that each hole works. */
public final class Walk {
    public static void main(String[] a) throws Exception {
        final int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]);
        ExecutorService ex = Executors.newFixedThreadPool(4);
        Future<?>[] f = new Future<?>[(to - from) * 6];
        for (int i = 0; i < f.length; i++) {
            final int w = from + i / 6, n = i % 6;
            f[i] = ex.submit(new Callable<String>() { public String call() { return line(w, n); } });
        }
        for (Future<?> q : f) System.out.println(q.get());
        ex.shutdown();
    }

    static String line(int w, int n) {
        Hole h = Courses.make(w, n);
        float d = (float) Math.hypot(h.teeX - h.cupX, h.teeZ - h.cupZ);
        StringBuilder s = new StringBuilder(String.format("%d.%d par %d %3.0f m ", w, n + 1, h.par, d));
        float[][] skill = {{0, 0}, {0.022f, 0.05f}, {0.05f, 0.11f}};
        long t = System.nanoTime();
        int tried = 0;
        for (int k = 0; k < 3; k++) {
            int games = k == 0 ? 1 : 3, sum = 0, lost = 0;
            for (int g = 0; g < games; g++) {
                int[] r = play(h, skill[k], new Random(g * 31 + k));
                sum += r[0]; lost += r[1]; tried += r[2];
            }
            s.append(String.format("| %.1f lost %.1f ", sum / (float) games, lost / (float) games));
        }
        s.append(String.format("| us per try %.0f", (System.nanoTime() - t) / 1000f / tried));
        return s.toString();
    }

    static int[] play(Hole h, float[] skill, Random r) {
        Caddie c = new Caddie(h);
        Ball b = new Ball(h);
        float x = h.teeX, z = h.teeZ;
        int n = 0, lost = 0;
        while (n < 12) {
            Caddie.Plan p = c.find(x, z, 1);
            b.place(x, z);
            float e = p.club == Club.PUTTER ? 0.5f : 1;
            Club.hit(b, p.club, p.dir + (float) r.nextGaussian() * skill[0] * e, Math.min(1, p.power * (1 + (float) r.nextGaussian() * skill[1])), Club.lie(h, x, z, p.club), 1);
            while (b.moving()) b.step();
            n++;
            if (b.state == Ball.SUNK) break;
            if (b.state == Ball.LOST) { n++; lost++; x = b.safeX; z = b.safeZ; } else { x = b.x; z = b.z; }
        }
        return new int[]{n, lost, c.tried};
    }
}
