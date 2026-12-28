package heist.desktop;

import heist.sim.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Finds museums that can be guarded, and writes assets/guard.txt: Nights from to [write]. */
public final class Nights {
    public static void main(String[] a) throws Exception { int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]); ExecutorService ex = Executors.newFixedThreadPool(4); List<Future<String>> f = new ArrayList<Future<String>>();
        for (int i = from; i < to; i++) { final int n = i; f.add(ex.submit(new Callable<String>() { public String call() throws Exception { Path p = Paths.get("art/made", String.format("g%03d.txt", n)); if (!Files.exists(p)) { long t = System.currentTimeMillis(); for (int s = 0; ; s++) { Defence d = Defence.make(n, s); if (d == null) continue; long q = System.currentTimeMillis(); Defence.robbed(d.job(), 1, Defence.TRIES); long e = System.currentTimeMillis(); System.out.println(n + " seed " + s + " few " + d.few + " of " + d.items.size() + " took " + (q - t) / 1000 + "s, giving up " + (e - q) + "ms"); Files.write(p, d.text().getBytes("UTF-8")); break; } } return new String(Files.readAllBytes(p), "UTF-8"); } })); }
        StringBuilder b = new StringBuilder(); for (Future<String> q : f) b.append(q.get()).append('\n'); ex.shutdown(); if (a.length > 2) Files.write(Paths.get("assets/guard.txt"), b.toString().getBytes("UTF-8")); }
}
