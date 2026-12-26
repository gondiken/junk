package rule.desktop;

import java.util.TreeMap;
import rule.audio.Sound;
import rule.game.App;
import rule.game.Table;
import rule.game.Worlds;
import rule.sim.Mind;
import rule.sim.World;

/**
 * Words [FROM TO]: what the cat says in every world, asked three times a turn, those of the last turn apart. On the way it opens every tile, pattern
 * and page now and then and lists words that do not fit their labels.
 */
public final class Words {
    static final TreeMap<String, String> odd = new TreeMap<String, String>();
    static void look(App app, String where) {
        app.frame(1 / 60f);
        for (String f : app.ui().faults()) { f = f.replaceAll("[0-9]+", "#"); if (!odd.containsKey(f)) odd.put(f, where); }
    }
    /** Every tile that can be seen with every choice on it, every pattern and page. */
    static void tour(App app, Table t, int n) {
        String at = "world " + n + " turn " + t.w.turn;
        for (int i = 0; i < t.w.land.length; i++) {
            if (!t.w.p[0].seen[i]) continue;
            t.pick(i); look(app, at + " tile " + i);
            for (int k : t.choices(i)) { t.press("kind" + k); look(app, at + " tile " + i + " kind " + k); }
        }
        for (World.Unit u : t.w.units) if (t.w.p[0].seen[u.at]) { t.choose(u); look(app, at + " soldier"); }
        t.drop();
        t.press("book");
        for (int k = 0; k < rule.sim.Rules.LEARNINGS; k++) { t.press("p:" + k); look(app, at + " pattern " + k); }
        for (int k = 0; k < t.w.players; k++) { t.press("head" + k); look(app, at + " head " + k); }
        for (String p : new String[]{"menu", "wonders", "purse"}) { t.press(p); look(app, at + " " + p); }
        t.press("close"); look(app, at);
    }

    public static void main(String[] a) throws Exception {
        int from = a.length > 0 ? Integer.parseInt(a[0]) : 1, to = a.length > 1 ? Integer.parseInt(a[1]) : Worlds.ALL.length;
        TreeMap<String, Integer> all = new TreeMap<String, Integer>(), end = new TreeMap<String, Integer>();
        for (int n = from; n <= to; n++) {
            DesktopGl gl = new DesktopGl(270, 585);
            App app = new App(new Box(null), new Sound());
            app.insets(20, 10);
            app.created(gl, 270, 585);
            gl.skip = true;
            app.frame(1 / 60f);
            app.jump(n - 1); app.frame(1 / 60f); app.frame(1 / 60f);
            Table t = app.table;
            while (t.w.winner < 0) {
                for (int i = 0; i < 4000 && !t.mine() && t.w.winner < 0; i++) app.frame(1 / 30f);
                if (t.w.winner >= 0) break;
                if ((t.w.turn + n) % 5 == 0) tour(app, t, n);
                for (int k = 0; k < 3; k++) {
                    // Asked with everything left, in the middle, and when done.
                    app.frame(1 / 60f);
                    String s = t.asks();
                    if (s != null) { s = s.replaceAll("[0-9]+", "#"); TreeMap<String, Integer> m = t.w.turn >= t.w.last() ? end : all; m.put(s, m.containsKey(s) ? m.get(s) + 1 : 1); }
                    Mind mind = new Mind(0, Mind.even(), 1, n * 40 + t.w.turn);
                    t.robotSteps(mind, k == 0 ? 6 : 300);
                }
                t.robot(new Mind(0, Mind.even(), 1, 1), true);
                look(app, "world " + n + " turn " + t.w.turn);
            }
            for (int i = 0; i < 600; i++) { app.frame(1 / 30f); if (i % 20 == 0) look(app, "end of world " + n); }
        }
        for (String f : odd.keySet()) System.out.println("FIT " + f + "  (" + odd.get(f) + ")");
        System.out.println("During play"); for (String s : all.keySet()) System.out.println("  " + all.get(s) + "  " + s);
        System.out.println("On the last turn"); for (String s : end.keySet()) System.out.println("  " + end.get(s) + "  " + s);
    }
}
