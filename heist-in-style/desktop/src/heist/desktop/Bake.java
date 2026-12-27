package heist.desktop;

import heist.sim.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Fills in the jobs that art/campaign.txt leaves to the maker, checks every one with the solver and writes assets/jobs.txt. Usage: Bake check (hand-made ones only) | Bake endless-count. Made ones are kept in art/made/ so that they never change by accident. */
public final class Bake {
    static final String[] F = {"DOORS", "LOCKS", "BELLY", "HIDE", "DETECT", "HIP", "NANA", "DUCT", "DOGS", "CAMS", "SWITCH", "PLATE", "LASER", "LIFT", "TROLLEY", "PHONE", "TEA", "CLOCK", "DARK", "TIMID", "DEAF", "HEAVY", "PIPE", "SLEEP"};
    static int bits(String s) { if (s.equals("ALL")) return Maker.ALL; int n = 0; for (String t : s.split(",")) { int i = Arrays.asList(F).indexOf(t); if (i < 0) throw new RuntimeException(t); n |= 1 << i; } return n; }
    static String names(int b) { StringBuilder s = new StringBuilder(); for (int i = 0; i < F.length; i++) if ((b >> i & 1) == 1) s.append(s.length() > 0 ? "," : "").append(F[i]); return s.toString(); }

    static String report(String[] l, int[] par) {
        Job j; try { j = Job.read(l); } catch (RuntimeException e) { return "BROKEN " + e; } int won = 0, tries = 100; Solver s = new Solver(j, 7), g = new Solver(j, 8); for (int i = 0; i < tries && (i < 40 || won > 0); i++) if (s.solve(1, false)) won++; if (won == 0) return "IMPOSSIBLE"; boolean all = g.solve(100, true); if (all) par[0] = (int) (g.bestTime * 1.18) + 4; StringBuilder b = new StringBuilder(); for (Plan p : g.best == null ? s.best : g.best) b.append(" [").append(p.text()).append("]");
        return String.format("rate %.2f time %d all %s needs %s", won / (double) tries, s.bestTime / 4, all ? "" + g.bestTime / 4 : "NO GOLD", names(Maker.needs(j, 5, 30))) + b;
    }
    private static Job job(String t) { return Job.read(t.substring(t.indexOf('\n') + 1).trim().split("\n")); }
    public static void main(String[] a) throws Exception {
        boolean only = a[0].equals("check"); List<String> in = Files.readAllLines(Paths.get("art/campaign.txt")); Files.createDirectories(Paths.get("art/made")); ExecutorService ex = Executors.newFixedThreadPool(3); final List<Future<String>> out = new ArrayList<Future<String>>(); List<String> cur = new ArrayList<String>(); int n = 0; in.add("");
        for (String s : in) {
            if (s.startsWith("#")) continue; if (s.startsWith("b ")) { final String t = s; out.add(ex.submit(new Callable<String>() { public String call() { return t + "\n"; } })); continue; }
            if (s.startsWith("make ")) { final int k = n++; final String[] t = s.split(" ", 11); if (only) continue; out.add(ex.submit(new Callable<String>() { public String call() throws Exception {
                Path p = Paths.get("art/made", String.format("%02d.txt", k)); if (!Files.exists(p) || !new String(Files.readAllBytes(p), "UTF-8").startsWith("#" + String.join(" ", t))) { Maker.Made m = Maker.make(500 + k, Integer.parseInt(t[1]), Integer.parseInt(t[2]), bits(t[3]), bits(t[4]), Integer.parseInt(t[5]), Double.parseDouble(t[6]), Double.parseDouble(t[7]), Double.parseDouble(t[8]), 100000); StringBuilder b = new StringBuilder("#" + String.join(" ", t) + "\nname " + t[9] + (t.length > 10 ? " " + t[10] : "") + "\n"); for (String q : m.job.source) b.append(q).append('\n'); b.append("par " + m.job.par + "\n"); Files.write(p, b.toString().getBytes("UTF-8")); System.out.println(k + " " + t[9] + " rate " + m.rate + " time " + m.time / 4 + " all " + m.all / 4 + " needs " + names(m.needs) + " tried " + m.tried); }
                String q = new String(Files.readAllBytes(p), "UTF-8"); return q.substring(q.indexOf('\n') + 1) + "\n"; } })); continue; }
            if (s.length() > 0) { cur.add(s); continue; } if (cur.isEmpty()) continue; n++; final List<String> l = cur; cur = new ArrayList<String>(); out.add(ex.submit(new Callable<String>() { public String call() { String name = l.remove(0); int[] par = {0}; String r = report(l.toArray(new String[0]), par); System.out.println(name + ": " + r); return name + "\n" + String.join("\n", l) + "\npar " + par[0] + "\n\n"; } }));
        }
        StringBuilder b = new StringBuilder(); for (Future<String> f : out) b.append(f.get());
        if (!only) {
            int count = Integer.parseInt(a[0]); List<Future<String>> e = new ArrayList<Future<String>>(); for (int i = 0; i < count; i++) { final int k = i; e.add(ex.submit(new Callable<String>() { public String call() throws Exception { Path p = Paths.get("art/made", String.format("e%04d.txt", k)); if (!Files.exists(p)) { Maker.Made m = Maker.endless(k, 100000); StringBuilder s = new StringBuilder("name \n"); for (String q : m.job.source) s.append(q).append('\n'); s.append("par ").append(m.job.par).append('\n'); Files.write(p, s.toString().getBytes("UTF-8")); if (k % 20 == 0) System.out.println("endless " + k + " rate " + m.rate + " time " + m.time / 4 + " needs " + names(m.needs)); } return ""; } })); } for (Future<String> f : e) f.get();
            // all that were made, without those where somebody stands before a thing, and in every six those with fewer guards first
            File[] all = new File("art/made").listFiles(); Arrays.sort(all); List<String> l = new ArrayList<String>(); for (File f : all) if (f.getName().startsWith("e")) { String t = new String(Files.readAllBytes(f.toPath()), "UTF-8"); if (!Maker.hides(job(t))) l.add(t); } b.append("endless\n"); for (int i = 0; i < l.size(); i += 6) { List<String> six = new ArrayList<String>(l.subList(i, Math.min(l.size(), i + 6))); Collections.sort(six, new Comparator<String>() { public int compare(String x, String y) { return job(x).guards.size() - job(y).guards.size(); } }); for (String t : six) b.append(t).append('\n'); } System.out.println(l.size() + " endless jobs");
        }
        ex.shutdown(); if (!only) Files.write(Paths.get("assets/jobs.txt"), b.toString().getBytes("UTF-8"));
    }
}
