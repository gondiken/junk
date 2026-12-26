package qc.desktop;

import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import qc.game.*;
import qc.gfx.Gl;
import qc.sim.*;

/**
 * Plays the whole circuit through the touch layer with a simulated person, without drawing, and reports how hard it
 * is. Usage: Career sloppiness... ; 0 is precise, 1 is careless.
 */
public final class Career {
    static Gl nullGl() {
        return (Gl) Proxy.newProxyInstance(Career.class.getClassLoader(), new Class<?>[]{Gl.class}, (p, m, a) -> m.getReturnType() == int.class ? 1 : m.getReturnType() == int[].class ? new int[2] : m.getReturnType() == boolean.class ? true : null);
    }

    static String run(float sloppy, int footwork, long seed) throws Exception {
        final String[] store = {"steps=1\nfootwork=" + footwork + "\n"};
        Platform os = new Platform() {
            public String load() { return store[0]; }
            public void save(String s) { store[0] = s; }
            public void tick(float s) {}
            public void exit() {}
        };
        App app = new App(os, Files.readAllBytes(Paths.get("assets/font.bin")));
        app.unit = 1;
        app.created(nullGl());
        app.resized(400, 867);
        double now = 1;
        StringBuilder out = new StringBuilder(String.format("sloppy %.1f footwork %d: tries per opponent ", sloppy, footwork));
        int played = 0, won = 0;
        double secs = 0;
        long hits = 0, pts = 0;
        int[][] whys = new int[2][Why.COUNT];
        int[] mine = new int[4], theirs = new int[4];
        for (int id = 0; id < 40; id++) {
            if (id % 5 == 0) out.append("| ");
            int tries = 0;
            while (tries < 4) {
                tries++;
                app.show("MATCH", id, 0);
                Match m = app.play().m;
                Bot bot = new Bot(app, 400, 867, sloppy, seed + id * 31 + tries);
                bot.plan = Boolean.getBoolean("qc.plan");
                double t0 = now;
                Play p = app.play();
                while (app.screen().equals("PLAY")) {
                    now += 1 / 60.0;
                    bot.step(now);
                    app.frame(1 / 60f, now);
                    if (now - t0 > 3600) throw new RuntimeException("match with " + id + " never ends");
                }
                played++;
                secs += now - t0;
                hits += m.strokes;
                pts += m.pointsPlayed;
                mine[0] += m.winners[0]; mine[1] += m.errors[0]; mine[2] += m.aces[0]; mine[3] += m.doubles[0];
                theirs[0] += m.winners[1]; theirs[1] += m.errors[1]; theirs[2] += m.aces[1]; theirs[3] += m.doubles[1];
                for (int i = 0; i < Why.COUNT; i++) { whys[0][i] += p.count(0, i); whys[1][i] += p.count(1, i); }
                boolean w = m.score.winner == 0;
                // Spend practice points evenly, as a player would between matches.
                for (int guard = 0; guard < 6; guard++) {
                    int low = 0;
                    for (int i = 1; i < 6; i++) if (app.save.level(i) < app.save.level(low)) low = i;
                    int c = Save.cost(app.save.level(low));
                    if (app.save.level(low) >= 10 || app.save.get("points", 0) < c) break;
                    app.save.add("points", -c);
                    app.save.add("lv" + low, 1);
                }
                if (w) { won++; break; }
                if (tries == 4) tries = 9;
            }
            out.append(tries).append(' ');
        }
        return out + String.format("%n   won %d of %d, %.1f min each, %.1f hits a point; winners/errors/aces/doubles you %s them %s%n   why %s%n       %s", won, played, secs / 60 / played,
                hits / (double) pts, Arrays.toString(mine), Arrays.toString(theirs), Arrays.toString(whys[0]), Arrays.toString(whys[1]));
    }

    public static void main(String[] a) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(3);
        List<Future<String>> f = new ArrayList<>();
        for (int i = 0; i < a.length; i++) {
            final float s = Float.parseFloat(a[i]);
            final int k = i;
            f.add(ex.submit(() -> run(s, 1, 99 + k)));
        }
        for (Future<String> x : f) System.out.println(x.get());
        ex.shutdown();
    }
}
