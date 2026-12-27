package heist.desktop;

import heist.sim.*;

/** Makes a few jobs and prints them. */
public final class Jobs {
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]), w = Integer.parseInt(a[1]), f = Integer.parseInt(a[2]), has = Integer.parseInt(a[3]), must = Integer.parseInt(a[4]), crew = Integer.parseInt(a[5]); double hard = Double.parseDouble(a[6]), lo = Double.parseDouble(a[7]), hi = Double.parseDouble(a[8]);
        Runtime.getRuntime().addShutdownHook(new Thread() { public void run() { System.out.println(java.util.Arrays.toString(Maker.T) + " " + Maker.N[0] / 1000000 + " " + Maker.N[1] / 1000000 + " " + Maker.N[2] / 1000000); } });
        for (int i = 0; i < n; i++) { long t = System.nanoTime(); Maker.Made m = Maker.make(i + 1, w, f, has, must, crew, hard, lo, hi, 4000); System.out.println("== " + (m == null ? "none" : "seed " + m.seed + " tried " + m.tried + " rate " + m.rate + " time " + m.time / 4 + "s all " + m.all / 4 + "s needs " + Integer.toBinaryString(m.needs)) + " " + (System.nanoTime() - t) / 1000000 + " ms"); if (m != null) for (String s : m.job.source) System.out.println(s); }
    }
}
