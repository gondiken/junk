package rule.desktop;

import java.util.TreeMap;
import rule.audio.Sound;
import rule.game.App;
import rule.game.Table;
import rule.game.Worlds;
import rule.sim.Mind;
import rule.sim.World;

/** What the cat says in every world, asked three times a turn: Words [FROM TO]. Lists each saying with how often, and those of the last turn apart. */
public final class Words {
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
            app.begin(n - 1);
            Table t = app.table;
            while (t.w.winner < 0) {
                for (int i = 0; i < 4000 && !t.mine() && t.w.winner < 0; i++) app.frame(1 / 30f);
                if (t.w.winner >= 0) break;
                for (int k = 0; k < 3; k++) {
                    // Asked with everything left, in the middle, and when done.
                    app.frame(1 / 60f);
                    String s = t.asks();
                    if (s != null) { s = s.replaceAll("[0-9]+", "#"); TreeMap<String, Integer> m = t.w.turn >= t.w.last() ? end : all; m.put(s, m.containsKey(s) ? m.get(s) + 1 : 1); }
                    Mind mind = new Mind(0, Mind.even(), 1, n * 40 + t.w.turn);
                    for (int i = 0; i < (k == 0 ? 6 : 300) && t.robot(mind); i++) { }
                }
                t.robot(new Mind(0, Mind.even(), 1, 1), true);
            }
        }
        System.out.println("During play"); for (String s : all.keySet()) System.out.println("  " + all.get(s) + "  " + s);
        System.out.println("On the last turn"); for (String s : end.keySet()) System.out.println("  " + end.get(s) + "  " + s);
    }
}
