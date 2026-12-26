package sis.game;

import java.util.Random;
import sis.desktop.*;
import sis.sim.*;

/** Plays the lessons through the touch screen as different pupils, and matches, to see that no lesson gets stuck and that every reason the coach gives fits what really happened. Pupils lessons|matches from to */
public final class Pupils {
    static App app; static double clock; static DesktopGl gl; static final Random r = new Random(3);
    static void run(float t) { gl.skip = true; for (float k = 0; k < t; k += 1 / 60f) { clock += 1 / 60.0; app.frame(1 / 60f, clock); } }
    static void put(Play p, int slot, float x, float lift, float secs) {
        Kind k = app.art.kinds[p.offered()[slot]]; float a = p.turnOf(slot); float[] at = p.slot(slot), to = p.aim(x, p.pile.world.landing(k.shape, x, p.pile.top() + k.shape.reach + .3f, a) + lift);
        app.touch(App.DOWN, 0, at[0], at[1], clock); int n = (int) (secs * 60); for (int i = 1; i <= n; i++) { run(1 / 60f); app.touch(App.MOVE, 0, at[0] + (to[0] - at[0]) * i / n, at[1] + (to[1] - at[1]) * i / n, clock); } run(.1f); app.touch(App.UP, 0, to[0], to[1], clock);
    }
    static int any(Play p) { int s; do s = r.nextInt(3); while (p.offered()[s] < 0); return s; }
    public static void main(String[] v) throws Exception {
        gl = new DesktopGl(100, 215); app = new App(new Desk()); app.art.wait = true; app.created(gl); app.resized(100, 215);
        if (v[0].equals("lessons")) {
            String[] who = {"right", "slow", "wrong", "random", "edge", "fumbler"};
            for (int l = Integer.parseInt(v[1]); l < Integer.parseInt(v[2]); l++) for (int w = 0; w < who.length; w++) {
                run(1.5f); app.openLesson(l); run(1); float t = 1; int drops = 0, got = 0, need = 0; Play p;
                while ((p = app.match()) != null && t < 400) {
                    got = Math.max(got, p.drill.got); need = p.drill.need;
                    if (!p.mayPlay()) { run(.1f); t += .1f; continue; }
                    if (w == 5 && r.nextInt(3) > 0) { float[] at = p.slot(r.nextInt(3)); app.touch(App.DOWN, 0, at[0], at[1], clock); run(.1f); app.touch(App.UP, 0, at[0], at[1], clock); run(.2f); t += .3f; continue; }
                    Drill.Pose q = p.drill.pose(); drops++; float s = w == 1 ? 6 : .6f;
                    if (w < 2) for (int i = 0; i < q.taps; i++) { float[] at = p.slot(q.slot); app.touch(App.DOWN, 0, at[0], at[1], clock); run(.08f); app.touch(App.UP, 0, at[0], at[1], clock); run(.25f); }
                    if (w < 2) put(p, q.slot, q.x, q.lift, s); else if (w == 2) put(p, q.slot, -q.x, 1 - q.lift, s); else if (w == 4) put(p, any(p), r.nextBoolean() ? 2.2f : -2.2f, .1f, s); else put(p, any(p), r.nextFloat() * 2.4f - 1.2f, r.nextFloat(), s);
                    t += s + .2f;
                }
                System.out.printf("%-24s %-8s %d/%d in %d drops, %.0f s%s%n", Drill.TITLE[l], who[w], got, need, drops, t, t >= 400 ? "  STUCK" : "");
            }
            return;
        }
        int[] n = new int[Why.COUNT * 2]; int same = 0, wrong = 0, missed = 0, made = 0; Brain careful = new Brain(Brain.STEADY, 12, .08, .2), lazy = new Brain(Brain.STEADY, 1, .3, 1);
        for (int stop = Integer.parseInt(v[1]); stop < Integer.parseInt(v[2]); stop++) for (int g = 0; g < 2; g++) {
            app.save.set("coach", g); app.open(stop); run(1); Play p = app.match(); if (p == null) continue; Brain b = g == 0 ? careful : lazy; float t = 0;
            while (p.result == 0 && t < 900) { if (p.mayPlay()) { Brain.Plan q = b.think(p.pile, p.offered(), r); q.a = p.turnOf(q.slot); put(p, q.slot, q.x, q.lift, .3f); t += .4f; } else { run(.1f); t += .1f; } }
            run(4);
            for (int i = 0; i < p.all.size(); i++) { int real = p.really.get(i), lost = p.all.get(i).lost; if (real > 0 && lost > 0 || real == 0 && lost == 0) same++; else if (real == 0) { made++; } else missed++; if (lost > 0) n[p.all.get(i).reason + (p.all.get(i).mover == 0 ? 0 : Why.COUNT)]++; }
            System.out.printf("stop %d result %d %.0f s: %s | %s | %s%n", stop, p.result, t, p.advice(), p.tally(), p.result == 0 ? "NOT OVER" : "");
        }
        System.out.println("agree " + same + " false alarm " + made + " missed " + missed + "  reasons (none jump side high spot luck), mine then theirs " + java.util.Arrays.toString(n));
    }
}
