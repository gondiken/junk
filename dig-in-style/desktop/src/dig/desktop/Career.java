package dig.desktop;

import dig.audio.Sound;
import dig.game.App;
import dig.sim.Sim;
import java.util.Random;

/**
 * Robots at the real screen. Career answer FROM TO WOBBLE: plays every answer unsteadily, once. Career taps BOTTLE GAMES:
 * taps anywhere. Career lines FROM TO TOOL: rubs straight from the water to each plant with that tool, the lazy way. Prints bottle:wins/games.
 */
public final class Career {
    public static void main(String[] a) {
        final int w = 270, h = 585;
        Tour.gl = new DesktopGl(w, h);
        String all = String.format("%0" + dig.game.Save.ALL + "d/", 0).replace('0', '1');
        Box box = new Box((all + (a[0].equals("lines") ? a[3] : "0") + " 0 0 0").replace('/', '\n'));
        App app = Tour.app = new App(box, new Sound());
        app.insets(20, 8); app.resized(w, h); app.created(Tour.gl);
        Random r = new Random(4);
        StringBuilder out = new StringBuilder(a[0] + ": ");
        int from = Integer.parseInt(a[1]) - 1, to = a[0].equals("taps") ? from + 1 : Integer.parseInt(a[2]), sum = 0;
        for (int n = from; n < to; n++) {
            int games = a[0].equals("answer") ? 1 : a[0].equals("lines") ? 1 : Integer.parseInt(a[2]), won = 0;
            float secs = 0;
            for (int g = 0; g < games; g++) {
                app.go(App.PLAY, n);
                Sim s = app.sim();
                boolean ok = false;
                if (a[0].equals("answer")) ok = new Finger(app).play(Float.parseFloat(a[3]), n * 10 + g, 45);
                else if (a[0].equals("taps")) {
                    float t = 0;
                    for (; t < 60 && !app.won(); t += 0.35f) Tour.tapAt(w * (0.05f + 0.9f * r.nextFloat()), h * (0.12f + 0.74f * r.nextFloat()), 0.3f);
                    ok = app.won();
                    secs += t;
                } else {
                    for (Sim.Plant p : s.plants) {
                        // The nearest water of the right colour, then straight on.
                        float best = 1e9f; int wx = 72, wy = 60;
                        for (int i = 0; i < Sim.N; i++) if ((s.mat[i] == Sim.WATER || s.mat[i] == Sim.ICE) && (s.hue[i] == p.hue || p.hue == Sim.MIX)) { float d = (float) Math.hypot(i % 144 - p.x, i / 144 - p.y); if (d < best) { best = d; wx = i % 144; wy = i / 144; } }
                        for (int i = -1; i <= 20; i++) { float t = Math.max(0, i / 20f); app.touch(i < 0 ? App.DOWN : App.MOVE, 0, app.glassNow().px(wx + (p.x - wx) * t, wy + (p.y - 4 * p.up - wy) * t), app.glassNow().py(wx, wy + (p.y - 4 * p.up - wy) * t)); Tour.run(1 / 30f); }
                        app.touch(App.UP, 0, 0, 0); Tour.run(0.1f);
                    }
                    for (float t = 0; t < 12 && !app.won(); t += 0.1f) Tour.run(0.1f);
                    ok = app.won();
                }
                if (ok) won++;
            }
            sum += won;
            out.append(n + 1).append(':').append(won).append('/').append(games).append(a[0].equals("taps") ? " in " + Math.round(secs / games) + " s" : "").append(' ');
        }
        System.out.println(out + " = " + sum);
    }
}
