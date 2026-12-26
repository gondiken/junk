package farpost.test;

import java.util.Random;

import farpost.sim.Kick;

/** How often somebody with ordinary eyes and thumbs keeps a rival's kick out, played through the touch screen: rivals from each ground, late by so many seconds. */
public final class OddsTest {
    static final float[] LATE = {0.35f, 0.55f, 0.75f};

    /** Goals let in, of those kicks that would have gone in or were touched. */
    static float[] faced(int rival, float late, int want, long seed) {
        BotTest b = new BotTest(1080, 2340, 60, seed); Random r = new Random(seed);
        int in = 0, out = 0;
        while (in + out < want) {
            b.app.test("duel", rival);
            for (int i = 0; i < 400 && !b.app.where().endsWith(".4") && in + out < want; i++) {
                if (!b.app.where().endsWith(".0")) { b.run(0.2f); continue; }
                if (b.app.kicking()) { b.run(0.3f); b.swipe(0.5f, 0.8f, 0.5f + 0.2f * (r.nextFloat() - 0.5f), 0.45f, 0, 0.2f); b.run(0.5f); continue; }
                b.run(0.5f); b.app.down(2, b.w * 0.5f, b.h * 0.7f, b.now);
                for (int j = 0; j < 600 && b.app.shot() == null; j++) b.step();
                float[] q = b.app.shot();
                if (q == null) { b.app.up(2, b.w * 0.5f, b.h * 0.7f, b.now); continue; }
                b.run(late + 0.05f * (float) r.nextGaussian());
                // A thumb goes roughly the right way, a fifth too far or too short.
                float x = q[0] * (1 + 0.2f * (float) r.nextGaussian()), y = q[1] * (1 + 0.2f * (float) r.nextGaussian()) + 0.02f * (float) r.nextGaussian();
                for (int j = 1; j <= 7; j++) { b.app.move(2, b.w * 0.5f + x * b.w * j / 7, b.h * 0.7f + y * b.w * j / 7, b.now); b.step(); }
                for (int j = 0; j < 400 && b.app.last() < 0; j++) b.step();
                b.app.up(2, b.w * 0.5f, b.h * 0.7f, b.now);
                if (b.app.last() == Kick.GOAL) in++; else if (b.app.last() == Kick.SAVED) out++;
                b.run(0.4f);
            }
            b.app.back(); b.app.back(); b.app.test("leave", 0); b.run(0.1f);
        }
        return new float[]{in, out};
    }

    public static void main(String[] a) throws Exception {
        final int[] who = {1, 9, 17, 25, 31}; final int n = a.length > 0 ? Integer.parseInt(a[0]) : 120;
        final String[] line = new String[who.length]; Thread[] th = new Thread[who.length];
        for (int i = 0; i < who.length; i++) {
            final int j = i;
            th[i] = new Thread() { public void run() { StringBuilder o = new StringBuilder(); for (float l : LATE) { float[] f = faced(who[j], l, n, 70 + j); o.append(String.format("  %3.0f%%", 100 * f[0] / (f[0] + f[1]))); } line[j] = "rival " + who[j] + ": let in when " + LATE[0] + ", " + LATE[1] + ", " + LATE[2] + " s late" + o; } };
            th[i].start();
        }
        for (Thread t : th) t.join();
        for (String s : line) System.out.println(s);
    }
}
