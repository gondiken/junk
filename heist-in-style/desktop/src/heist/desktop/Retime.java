package heist.desktop;

import heist.sim.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** After a change of the rules: solves every made job again, writes how long it takes now, and takes away those that cannot be done any more, so that Bake makes new ones. */
public final class Retime {
    public static void main(String[] a) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(4); List<Future<String>> out = new ArrayList<Future<String>>(); File[] all = new File("art/made").listFiles(); Arrays.sort(all);
        for (final File f : all) if (!f.getName().startsWith("g") && f.getName().endsWith(".txt")) out.add(ex.submit(new Callable<String>() { public String call() throws Exception {
            String t = new String(Files.readAllBytes(f.toPath()), "UTF-8"); List<String> l = new ArrayList<String>(Arrays.asList(t.trim().split("\n"))); int from = l.get(0).startsWith("#") ? 2 : 1; Job j = Job.read(l.subList(from, l.size()).toArray(new String[0])); Solver g = new Solver(j, 4); boolean ok = g.solve(120, true); if (!ok) { g = new Solver(j, 8); ok = g.solve(200, true); }
            if (!ok) { f.delete(); return f.getName() + " cannot be done any more"; } int par = (int) (g.bestTime * 1.18) + 4, old = j.par; for (int i = 0; i < l.size(); i++) if (l.get(i).startsWith("par ")) l.set(i, "par " + par); Files.write(f.toPath(), (String.join("\n", l) + "\n").getBytes("UTF-8")); return ""; } }));
        int n = 0; for (Future<String> o : out) { String s = o.get(); if (s.length() > 0) System.out.println(s); n++; } ex.shutdown(); System.out.println(n + " jobs");
    }
}
