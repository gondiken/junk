package dig.desktop;

import dig.game.App;
import dig.sim.Level;
import dig.sim.Sim;
import java.util.List;
import java.util.Random;

/** Plays a bottle through the real screen: touches, buttons and frames. */
public final class Finger {
    static List<Level> all;
    final App app;
    Finger(App app) {
        this.app = app;
        if (all == null) all = Level.read(new String(new Box(null).asset("bottles.txt")));
    }

    /** Plays the answer with this much wobble for at most so many seconds; true if the bottle was won. */
    boolean play(float wobble, long seed, float most) {
        Random r = new Random(seed);
        float left = most;
        for (String[] w : all.get(app.bottleNow()).answer) {
            Sim s = app.sim();
            if (w[0].equals("turn")) { float[] p = app.button("turn"); if (p == null) return app.won(); Tour.tap(p[0], p[1]); Tour.run(1.1f); left -= 1.1f; }
            else if (w[0].equals("wait")) { Tour.run(Integer.parseInt(w[1]) / 240f); left -= Integer.parseInt(w[1]) / 240f; }
            else if (w[0].equals("settle")) { for (int i = 0; i < 1000 && s.still <= 40 && left > 0; i++, left -= Tour.DT) Tour.run(Tour.DT); }
            else {
                float ox = (float) r.nextGaussian() * wobble, oy = (float) r.nextGaussian() * wobble, x = f(w, 1) + ox, y = f(w, 2) + oy, at = 0;
                touch(App.DOWN, x, y);
                Tour.run(Tour.DT);
                for (int i = 3; i + 1 < w.length; i += 2) {
                    float tx = f(w, i), ty = f(w, i + 1), px = f(w, i - 2), py = f(w, i - 1), d = (float) Math.hypot(tx - px, ty - py);
                    for (at = 2.4f; at < d + 2.4f; at += 2.4f) {
                        float t = Math.min(1, at / d);
                        ox += ((float) r.nextGaussian() * wobble - ox) * 0.1f; oy += ((float) r.nextGaussian() * wobble - oy) * 0.1f;
                        touch(App.MOVE, x = px + (tx - px) * t + ox, y = py + (ty - py) * t + oy);
                        Tour.run(Tour.DT);
                        if ((left -= Tour.DT) < 0) return app.won();
                    }
                }
                touch(App.UP, x, y);
                Tour.run(Tour.DT);
            }
            if (left < 0) return app.won();
        }
        while (left > 0 && !app.won()) { Tour.run(0.1f); left -= 0.1f; }
        return app.won();
    }
    private void touch(int what, float x, float y) { app.touch(what, 0, app.glassNow().px(x, y), app.glassNow().py(x, y)); }
    private static float f(String[] w, int i) { return Float.parseFloat(w[i]); }
}
