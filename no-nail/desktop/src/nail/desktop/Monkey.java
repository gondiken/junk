package nail.desktop;

import java.util.HashSet;
import java.util.Random;
import nail.audio.Sound;
import nail.game.App;
import nail.game.Battle;
import nail.game.Levels;
import nail.game.Story;
import nail.game.Ui;

/** Random fingers all over the game, lost screens and restarts included: Monkey WIDTH HEIGHT SEED ROUNDS. Stops at the first exception; names words that do not fit their signs. */
public final class Monkey {
    static App start(Box box, DesktopGl gl, int w, int h) { App a = new App(box, new Sound()); a.insets(h > w * 1.9f ? h / 26f : h / 40f, h / 70f); a.created(gl, w, h); a.ui.said = new java.util.ArrayList<Object[]>(); return a; }
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[0]), h = Integer.parseInt(a[1]), rounds = Integer.parseInt(a[3]); Random r = new Random(Integer.parseInt(a[2])); DesktopGl gl = new DesktopGl(w, h); gl.skip = true; Box box = new Box(null); App app = start(box, gl, w, h); int presses = 0, lost = 0, restarts = 0, battles = 0; HashSet<String> odd = new HashSet<String>(), pages = new HashSet<String>(); Battle last = null;
        for (int n = 0; n < rounds * 1000; n++) {
            int k = r.nextInt(1000); float x = r.nextFloat() * w, y = r.nextFloat() * h;
            if (k < 560 && !app.ui.hits.isEmpty()) {
                Ui.Hit q = app.ui.hits.get(r.nextInt(app.ui.hits.size())); if (q.x < -6 || q.y < -2 || q.x + q.w > app.ui.w + 6 || q.y + q.h > app.ui.h + 4) if (odd.add("off " + q.id)) System.out.println("OFF the screen: " + q.id + " page " + app.page);
                if ((q.id.equals("over") || q.id.equals("home") || q.id.equals("pause") || q.id.equals("leave") || q.id.equals("back")) && r.nextInt(6) > 0) continue;
                x = (q.x + q.w * (0.2f + 0.6f * r.nextFloat())) * app.ui.s; y = (q.y + q.h * (0.2f + 0.6f * r.nextFloat())) * app.ui.s; app.touch(App.DOWN, 0, x, y); if (r.nextInt(4) > 0) app.frame(1 / 60f); app.touch(App.UP, 0, x, y); presses++;
            } else if (k < 760) { app.touch(App.DOWN, 0, x, y); if (r.nextBoolean()) app.touch(App.DOWN, 1, h - y, x); for (int i = 0; i < 8; i++) { app.touch(App.MOVE, r.nextInt(2), r.nextFloat() * w, r.nextFloat() * h); app.frame(1 / 60f); } app.touch(r.nextInt(5) == 0 ? App.CANCEL : App.UP, 0, x, y); app.touch(App.UP, 1, x, y); }
            else if (k < 770) app.back(); else if (k < 773) { app.created(gl, w, h); app.ui.said = new java.util.ArrayList<Object[]>(); lost++; } else if (k < 776) app.away();
            else if (k < 779) { String was = box.saved; app = start(box, gl, w, h); restarts++; app.away(); if (was != null && !was.equals(box.saved) && !was.contains("story 1 0")) System.out.println("Not the same after a restart:\n" + was + "\n" + box.saved); }
            else if (k < 783) { Story t = new Story(); int at = r.nextInt(Levels.COUNT); t.first = 1 + r.nextInt(2); t.second = 1 + r.nextInt(2); for (int q = 0; q < at; q++) { t.at = q; Levels.skip(t, q); if (q == Levels.BRIDGE) { t.is[t.left] = Story.FRIEND; t.left = 1 + r.nextInt(3); t.is[t.left] = Story.RED; t.tidy(); } } t.at = at; if (at == Levels.CALL1) t.first = 0; if (at == Levels.FORK) t.second = 0; app.visit(t); }
            if (app.page == App.BATTLE && app.b.result == 0 && r.nextInt(60) == 0) { if (r.nextInt(3) > 0) app.b.win(); else app.b.lose("Every tin was lost.", "Keep the ring where the tins are."); }
            if (app.b != last) { last = app.b; battles++; }
            int f = 1 + r.nextInt(12); if (r.nextInt(40) == 0) f = 150; for (int i = 0; i < f; i++) app.frame(r.nextInt(50) == 0 ? 0.1f : 1 / 60f);
            pages.add("" + app.page); for (String q : app.ui.faults()) if (odd.add(q.replaceAll("[0-9]+", "#"))) System.out.println("FIT " + q + "  (page " + app.page + (app.page == App.BATTLE ? " " + app.b.level.name : "") + ")");
        }
        System.out.println("No exception: " + presses + " presses, " + battles + " battles, " + lost + " lost screens, " + restarts + " restarts, pages " + pages);
    }
}
