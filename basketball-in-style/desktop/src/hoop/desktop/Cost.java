package hoop.desktop;

import hoop.game.App;

/** What a picture costs before the graphics chip gets it: Cost stop. */
public final class Cost {
    public static void main(String[] a) {
        Tour.text = Hands.upTo(Integer.parseInt(a[0]));
        final long[] n = new long[2];
        DesktopGl gl = new DesktopGl(1600, 720) { public void draw(int b, float[] d, int k, int[] s, short[] c, int m) { n[0] += k; n[1]++; } };
        App app = Tour.app(gl, 1600, 720);
        float u = 7.2f, wide = 1600 / u;
        Hands h = new Hands(app, 5, 3, u, wide);
        com.sun.management.ThreadMXBean m = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean();
        for (float t = 0; t < 30; t += 1 / 60f) {
            if (Math.abs(t - 1) < .008f) Hands.tap(app, (wide - 43) * u, 34 * u);
            if (Math.abs(t - 2) < .008f) Hands.tap(app, (wide - 32) * u, 87 * u);
            h.frame();
        }
        final Thread me = Thread.currentThread();
        final java.util.TreeMap<String, Integer> where = new java.util.TreeMap<String, Integer>(), of = new java.util.TreeMap<String, Integer>();
        Thread w = new Thread() { public void run() { while (true) { StackTraceElement[] s = me.getStackTrace(); if (s.length > 0) where.merge(s[0].getClassName() + "." + s[0].getMethodName(), 1, Integer::sum); for (int i = 0; i + 1 < s.length; i++) if (s[i + 1].getClassName().endsWith("Play") || s[i].getClassName().endsWith("Scene") && s[i + 1].getClassName().endsWith("Play")) { of.merge(s[i].getMethodName() + ":" + s[i + 1].getLineNumber(), 1, Integer::sum); break; } try { sleep(1); } catch (InterruptedException e) { return; } } } };
        w.setDaemon(true);
        w.start();
        for (int page = 0; page < 1; page++) {
            n[0] = n[1] = 0;
            long t0 = System.nanoTime(), b0 = m.getThreadAllocatedBytes(Thread.currentThread().getId());
            for (int i = 0; i < 1200; i++) h.frame();
            System.out.printf("page %d: %.2f ms, %d floats, %d draws, %d bytes a picture%n", app.at, (System.nanoTime() - t0) / 1.2e9, n[0] / 1200, n[1] / 1200, (m.getThreadAllocatedBytes(Thread.currentThread().getId()) - b0) / 1200);
            print(where);
            print(of);
        }
    }

    private static void print(java.util.Map<String, Integer> m) {
        java.util.List<java.util.Map.Entry<String, Integer>> l = new java.util.ArrayList<java.util.Map.Entry<String, Integer>>(m.entrySet());
        l.sort((x, y) -> y.getValue() - x.getValue());
        for (int i = 0; i < Math.min(12, l.size()); i++) System.out.print(l.get(i) + "  ");
        System.out.println();
    }
}
