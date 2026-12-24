package gh.game;

import gh.desktop.Desk;
import gh.gfx.Gl;
import java.lang.reflect.*;
import java.util.Random;

/** Taps, drags, two fingers and the back button at random, with saving and restarting in between: Monkey seed minutes */
public final class Monkey {
    public static void main(String[] a) throws Exception {
        Random r = new Random(Long.parseLong(a[0]));
        Gl none = (Gl) Proxy.newProxyInstance(Monkey.class.getClassLoader(), new Class<?>[]{Gl.class}, new InvocationHandler() {
            public Object invoke(Object o, Method m, Object[] q) { Class<?> t = m.getReturnType(); return t == int.class ? (Object) 1 : t == boolean.class ? (Object) true : t == String.class ? "" : null; }
        });
        Desk d = new Desk();
        double clock = 50, end = Double.parseDouble(a[1]) * 60;
        java.util.TreeMap<String, Integer> seen = new java.util.TreeMap<String, Integer>();
        int[][] sizes = {{1080, 2340}, {1080, 1920}, {1200, 1920}, {1440, 3120}};
        while (end > 0) {
            int[] z = sizes[r.nextInt(4)];
            App app = new App(d);
            app.wait = true;
            app.created(none); app.resized(z[0], z[1]); app.insets(80, 30);
            float[][] f = new float[2][];
            for (double k = 0; k < 240; k += 1 / 60.0) {
                clock += 1 / 60.0; end -= 1 / 60.0;
                for (int i = 0; i < 2; i++) {
                    if (f[i] == null) { if (r.nextInt(i == 0 ? 25 : 400) == 0) { f[i] = new float[]{r.nextFloat() * z[0], r.nextFloat() * z[1], (r.nextFloat() - 0.5f) * 30, (r.nextFloat() - 0.7f) * 40, r.nextInt(2) * r.nextInt(40)}; app.touch(App.DOWN, i, f[i][0], f[i][1], clock); } }
                    else if (f[i][4]-- > 0) { f[i][0] += f[i][2]; f[i][1] += f[i][3]; app.touch(App.MOVE, i, f[i][0], f[i][1], clock); }
                    else { app.touch(r.nextInt(30) == 0 ? App.CANCEL : App.UP, i, f[i][0], f[i][1], clock); f[i] = null; }
                }
                if (r.nextInt(2500) == 0) app.back();
                app.frame(1 / 60f, clock);
                String w = app.where().split(" ")[0] + (app.play != null ? " " + app.play.mode + " " + app.play.state().split(" ")[0] : "");
                Integer n = seen.get(w); seen.put(w, n == null ? 1 : n + 1);
            }
            d.saved = app.save.write();
        }
        System.out.println(seen);
        System.out.println(d.saved);
    }
}
