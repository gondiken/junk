package gh.game;

import gh.desktop.Desk;
import gh.gfx.Gl;
import gh.sim.*;
import java.lang.reflect.*;
import java.util.*;

/** Different pupils take every lesson through the touch screen; none may get stuck. Pupils [say] prints what the coach says too. */
public final class Pupils {
    /** Runs the game without a picture. */
    static App game(String saved) {
        Gl none = (Gl) Proxy.newProxyInstance(Pupils.class.getClassLoader(), new Class<?>[]{Gl.class}, new InvocationHandler() {
            public Object invoke(Object o, Method m, Object[] q) { Class<?> t = m.getReturnType(); return t == int.class ? (Object) 1 : t == boolean.class ? (Object) true : t == String.class ? "" : null; }
        });
        Desk d = new Desk();
        d.saved = saved;
        App a = new App(d);
        a.wait = true;
        a.created(none);
        a.resized((int) (400 * Robot.S), (int) (867 * Robot.S));
        a.insets(80, 30);
        return a;
    }

    public static void main(String[] a) {
        boolean talk = a.length > 0;

        String[] who = {"steady", "shaky", "slow", "blind", "short", "wild", "tapper", "nobody"};
        int[] need = new int[Lessons.COUNT];
        for (int w = 0; w < who.length; w++) for (int l = 1; l < Lessons.COUNT; l++) {
            App g = Robot.app = game("taught");
            Random r = new Random(w * 31 + l);
            g.lesson(l);
            Robot.run(0.6f);
            Play p = g.play;
            double from = Robot.clock, spent = 0;
            int throwsMade = 0, right = 0, last = -1;
            String said = null;
            StringBuilder log = new StringBuilder();
            while (g.play == p) {
                Robot.step();
                if (p.card() != null && !p.card().equals(said)) { said = p.card(); if (talk) log.append("\n      ").append(p.passed() && p.state().startsWith("say") ? "* " : "  ").append(said); }
                if (Robot.clock - from > 600) throw new RuntimeException(who[w] + " is stuck in lesson " + l);
                if (!p.aiming() || Lessons.ALL[l][p.round()].demo) continue;
                if (w == 7) continue;
                Robot.run(w == 2 ? 12 : 0.6f);
                if (!p.aiming()) continue;
                Shot h;
                if (w <= 2 && p.hint() != null) h = p.hint();
                else if (w <= 2) {
                    int kind = Lessons.ALL[l][p.round()].kind;
                    Coach c = new Coach();
                    h = kind == Coach.NEARER || kind == Coach.ROUND ? c.draw(p.sheet, 0, 13, 0, 1) : c.advise(p.sheet, Lessons.ALL[l][p.round()].reply ? 1 : 0, 1).shot;
                } else h = w == 3 ? new Shot(0, 13, 1) : w == 4 ? new Shot(0, 7, 1) : w == 5 ? new Shot((r.nextFloat() - 0.5f) * 3, 6.5f + r.nextFloat() * 28, r.nextBoolean() ? 1 : -1) : null;
                if (h == null) { Robot.touch(App.DOWN, 200, 600); Robot.run(0.1f); Robot.touch(App.UP, 200, 600); Robot.run(1); continue; }
                Robot.aim(h, w == 0 ? 1 : 8, r);
                throwsMade++;
            }
            System.out.println(String.format("%-7s lesson %d: %3.0f s, %2d throws for %d, %s", who[w], l, Robot.clock - from, throwsMade, Lessons.ALL[l].length - (l == 3 ? 1 : 0), g.save.lessons[l] == 2 ? "done" : "ended by itself") + log);
        }
    }
}
