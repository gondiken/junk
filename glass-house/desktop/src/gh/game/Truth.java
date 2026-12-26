package gh.game;

import gh.sim.*;
import java.util.*;

/** Plays matches by touch with a shaky finger and tests what the coach said against what happened: Truth matches finger-points first-rival step */
public final class Truth {
    static final Map<String, int[]> SAID = new TreeMap<String, int[]>();
    static void say(String what, boolean ok) { int[] n = SAID.get(what); if (n == null) SAID.put(what, n = new int[2]); n[0]++; if (!ok) n[1]++; }

    /** Points of side 0 if the throw is made again on another position, worked out here on its own. */
    static int again(Coach.Throw w, Sheet from) {
        Sheet s = new Sheet();
        s.copy(from); s.sweep = 0; s.broom = 1;
        s.launch(w.shot, w.side, w.grip); s.settle(); s.clear();
        return s.count();
    }

    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]);
        float j = Float.parseFloat(a[1]);
        long worst = 0; int won = 0, played = 0;
        for (int which = Integer.parseInt(a[2]); which < 24; which += Integer.parseInt(a[3])) for (int k = 0; k < n; k++) {
            StringBuilder b = new StringBuilder("taught\nlessons 2 2 2 2 2 2 2\nwon");
            for (int i = 0; i < which; i++) b.append(' ').append(i);
            App g = Robot.app = Pupils.game(b.toString());
            Random r = new Random(k * 77 + which);
            g.play(Play.MATCH, which);
            Robot.run(0.6f);
            Play p = g.play;
            String was = "";
            Coach.Throw judged = null;
            while (!p.finished()) {
                long t = System.nanoTime();
                Robot.step();
                String s = p.state().split(" ")[0];
                if (!s.equals(was) && s.equals("count")) {
                    worst = Math.max(worst, System.nanoTime() - t);
                    Coach.Reason q = p.reason();
                    List<Coach.Throw> all = p.made();
                    int c = p.sheet.count();
                    if (q.at < 0) say(q.text, c == 0);
                    else {
                        Coach.Throw w = all.get(q.at);
                        int from = w.before.count(), to = w.after.count();
                        boolean turned = c > 0 ? from <= 0 && to > 0 : from >= 0 && to < 0;
                        if (q.text.contains("guard stopped")) {
                            Sheet bare = new Sheet(); bare.copy(w.before);
                            for (int i = 0; i < bare.stones.size(); i++) if (bare.stones.get(i).x == q.x && bare.stones.get(i).z == q.z) bare.stones.remove(i);
                            say(q.text, c * again(w, bare) < 0 && c * to > 0 && w.side == (c > 0 ? 1 : 0));
                        } else if (q.missing) {
                            Sheet with = new Sheet(); with.copy(all.get(q.at - 1).before); with.stones.add(new Stone(0, q.x, q.z));
                            say(q.text, c < 0 && again(w, with) > 0);
                        } else say(q.text, turned && (q.good == c > 0));
                    }
                }
                was = s;
                if (p.aiming()) {
                    Robot.run(0.6f);
                    Coach.Advice v = p.advice();
                    if (v != null) {
                        Stone foe = Coach.best(p.sheet, 1), me = Coach.best(p.sheet, 0);
                        int c = p.sheet.count();
                        say("tip: " + Coach.TIP[v.kind], v.kind == Coach.MIDDLE ? c == 0 : v.kind == Coach.HIT ? c < 0 && foe.x == v.x : v.kind == Coach.ROUND ? c < 0 && Coach.covered(p.sheet, foe) : v.kind == Coach.GUARD ? c > 0 && me.far() < 0.54f : v.kind == Coach.SECOND ? c > 0 : true);
                    }
                    Robot.aim(v != null && r.nextFloat() < 0.75f ? v.shot : new Shot(0, 13, 1), j, r);
                }
            }
            played++; if (p.won) won++;
        }
        for (Map.Entry<String, int[]> e : SAID.entrySet()) System.out.println(String.format("%4d times, %3d false: %s", e.getValue()[0], e.getValue()[1], e.getKey()));
        System.out.println("won " + won + "/" + played + ", longest frame at a count " + worst / 1000000 + " ms");
    }
}
