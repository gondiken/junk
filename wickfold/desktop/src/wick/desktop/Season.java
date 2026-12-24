package wick.desktop;

import java.nio.file.*;
import wick.sim.*;

/** Robots play every valley: a good shepherd, a clumsy one, one that only chases, and one that taps anywhere. */
public final class Season {
    static String text() throws Exception { return new String(Files.readAllBytes(Paths.get("assets/lands.txt")), "UTF-8"); }

    /** Plays one valley; returns {result, seconds, home, lost}. */
    static float[] play(String text, int which, String who, int seed, float most) {
        Land land = Land.read(text)[which];
        World w = new World(land, seed);
        Herder rival = w.rival == null ? null : new Herder(w, w.rival, 1, land.rivalSkill);
        float skill = who.equals("good") ? 1 : who.equals("mid") || who.equals("rough") ? 0.55f : who.equals("clumsy") ? 0.05f : 0;
        Herder me = skill > 0 ? new Herder(w, w.dogs.get(0), land.duel ? 0 : -1, skill) : null;
        if (who.equals("rough") || who.equals("clumsy")) me.rough = true;
        java.util.Random r = new java.util.Random(seed);
        while (w.over == 0 && w.time < most) {
            if (me != null) me.step();
            else if (!who.equals("idle") && w.time % 1.0f < World.DT) {
                Dog d = w.dogs.get(0);
                if (who.equals("tap")) w.send(d, r.nextFloat() * land.w, r.nextFloat() * land.h);
                else {
                    // Runs straight at the middle of the flock, always.
                    float x = 0, y = 0; int n = 0;
                    for (Beast b : w.flock) if (b.free()) { x += b.x; y += b.y; n++; }
                    d.stop(); d.sent = false;
                    if (n > 0) d.lead(land, x / n, y / n);
                }
            }
            if (rival != null) rival.step();
            w.step();
            w.told = 0;
        }
        return new float[]{w.over, w.time, w.home, w.lost, w.mine, w.theirs};
    }

    public static void main(String[] a) throws Exception {
        final String text = text();
        int n = Land.read(text).length;
        final int from = a.length > 0 ? Integer.parseInt(a[0]) : 0, to = a.length > 1 ? Integer.parseInt(a[1]) : n;
        final String[] lines = new String[to];
        final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger(from);
        Thread[] t = new Thread[4];
        for (int k = 0; k < 4; k++) {
            t[k] = new Thread() { public void run() {
                for (int i; (i = next.getAndIncrement()) < to; ) {
                    StringBuilder s = new StringBuilder(String.format("%2d ", i + 1));
                    for (String who : System.getProperty("who", "good_mid_chase_tap").split("_")) {
                        int won = 0, open = 0; float time = 0, home = 0, lost = 0; int runs = Integer.getInteger("runs", 3);
                        for (int q = 0; q < runs; q++) { float[] o = play(text, i, who, q, who.length() == 3 && !who.equals("mid") ? Integer.getInteger("tap", 60) : Integer.getInteger("most", 110)); if (o[0] > 0) won++; if (o[0] == 0) open++; time += o[1]; home += o[2]; lost += o[3]; }
                        s.append(String.format("| %s %d/%d %3.0fs %4.1f -%3.1f%s ", who, won, runs, time / runs, home / runs, lost / runs, open > 0 && !who.equals("chase") && !who.equals("tap") ? " " + open + " open" : ""));
                    }
                    lines[i] = s.toString();
                }
            } };
            t[k].start();
        }
        for (Thread x : t) x.join();
        for (int i = from; i < to; i++) System.out.println(lines[i]);
    }
}
