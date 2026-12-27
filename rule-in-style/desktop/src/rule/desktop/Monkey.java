package rule.desktop;

import java.util.Random;
import rule.audio.Sound;
import rule.game.App;
import rule.game.Table;
import rule.game.Ui;

/** Random fingers all over the game, restarts and lost screens included: Monkey WIDTH HEIGHT SEED ROUNDS. It stops at the first exception. */
public final class Monkey {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[0]), h = Integer.parseInt(a[1]), rounds = Integer.parseInt(a[3]);
        Random r = new Random(Integer.parseInt(a[2]));
        DesktopGl gl = new DesktopGl(w, h);
        gl.skip = true;
        Box box = new Box(null);
        App app = start(box, gl, w, h);
        int restarts = 0, lost = 0, presses = 0, ended = 0;
        boolean over = false;
        java.util.HashSet<String> odd = new java.util.HashSet<String>();
        for (int n = 0; n < rounds * 1000; n++) {
            int k = r.nextInt(1000);
            float x = r.nextFloat() * w, y = r.nextFloat() * h;
            if (k < 620 && !app.ui().hits.isEmpty()) {
                Ui.Hit q = app.ui().hits.get(r.nextInt(app.ui().hits.size()));
                if (q.x < -3 || q.y < 0 || q.x + q.w > app.ui().w + 3 || q.y + q.h > app.ui().h) System.out.println("Button off the screen: " + q.id + " page " + app.page);
                if ((q.id.equals("restart") || q.id.equals("home") || q.id.equals("menu") || q.id.equals("music")) && r.nextInt(8) > 0) continue;
                x = (q.x + q.w * (0.2f + 0.6f * r.nextFloat())) * app.ui().s; y = (q.y + q.h * (0.2f + 0.6f * r.nextFloat())) * app.ui().s;
                app.touch(App.DOWN, 0, x, y); if (r.nextInt(4) > 0) app.frame(1 / 60f); app.touch(App.UP, 0, x, y);
                presses++;
            } else if (k < 900) { app.touch(App.DOWN, 0, x, y); app.frame(1 / 60f); app.touch(App.UP, 0, x, y); }
            else if (k < 960) {
                app.touch(App.DOWN, 0, x, y); if (r.nextBoolean()) app.touch(App.DOWN, 1, h - y, x);
                for (int i = 0; i < 8; i++) { app.touch(App.MOVE, r.nextInt(2), r.nextFloat() * w, r.nextFloat() * h); app.frame(1 / 60f); }
                app.touch(r.nextInt(5) == 0 ? App.CANCEL : App.UP, 0, x, y); app.touch(App.UP, 1, x, y);
            } else if (k < 970) app.back();
            else if (k < 973) { app.created(gl, w, h); lost++; }
            else if (k < 976) { app.insets(r.nextInt(h / 22), r.nextInt(h / 40)); }
            else if (k < 979) {
                String before = app.table != null && app.table.lesson == null && app.table.mine() ? app.table.write() : null;
                app = start(box, gl, w, h);
                restarts++;
                if (before != null) { app.press("play"); for (int i = 0; i < 40; i++) app.frame(1 / 30f); if (app.table == null || !app.table.write().equals(before) && app.table.mine()) System.out.println("Not the same after a restart:\n" + before + "\n" + (app.table == null ? "nothing" : app.table.write())); }
            }
            int f = 1 + r.nextInt(12);
            for (int i = 0; i < f; i++) app.frame(r.nextInt(50) == 0 ? 0.1f : 1 / 60f);
            // The rows of the journey slide under its edge, so there words may lie outside.
            for (String q : app.ui().faults()) if (!(app.page == 1 && q.startsWith("off")) && odd.add(q.replaceAll("[0-9]+", "#"))) System.out.println("FIT " + q + "  (page " + app.page + ")");
            boolean now = app.table != null && app.table.phase == Table.OVER;
            if (now && !over) ended++;
            over = now;
        }
        System.out.println("No fault after " + presses + " presses, " + ended + " finished carpets, " + restarts + " restarts, " + lost + " lost screens; worlds won " + app.save.count());
    }
    private static App start(Box box, DesktopGl gl, int w, int h) { App app = new App(box, new Sound()); app.insets(h / 40, 10); app.created(gl, w, h); return app; }
}
