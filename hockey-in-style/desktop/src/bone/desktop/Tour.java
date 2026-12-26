package bone.desktop;

import bone.game.*;
import bone.sim.U;
import java.io.File;
import javax.imageio.ImageIO;

/** Pictures of the pages and of play: Tour folder w h what... where what is home, road3, rival7, team2, coach, lesson4, result, match12@8 (seconds). */
public final class Tour {
    static App app;
    static DesktopGl gl;
    static String saved = "";

    static final class Quiet implements Platform {
        String text;
        public String load() { return text; }
        public void save(String t) { text = t; }
        public void tick(float s) { }
        public void exit() { }
    }

    static App start(int w, int h) {
        Desk.assets();
        gl = new DesktopGl(w, h);
        app = new App(new Quiet());
        app.robotTime = 0;
        app.insets(w * 0.03f, w * 0.02f);
        app.created(gl);
        app.resized(w, h);
        return app;
    }

    static void run(float secs) { for (int i = 0; i < secs * 60; i++) { gl.skip = true; app.robotTime += 1 / 60f; app.frame(1 / 60f); } }

    static void shot(String f) throws Exception {
        gl.skip = false;
        app.robotTime += 1 / 60f;
        app.frame(1 / 60f);
        ImageIO.write(gl.image(), "png", new File(f));
    }

    static void press(String id) {
        float[] p = app.middle(id);
        if (p == null) throw new RuntimeException("No button " + id + " among " + java.util.Arrays.toString(app.buttons()));
        app.touch(App.DOWN, 1, p[0], p[1]);
        run(0.05f);
        app.touch(App.UP, 1, p[0], p[1]);
        run(0.6f);
    }

    public static void main(String[] a) throws Exception {
        start(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        for (int i = 3; i < a.length; i++) {
            String s = a[i], f = a[0] + "/" + s.replace('@', '_') + ".png";
            float secs = 0.7f;
            if (s.indexOf('@') > 0) { secs = Float.parseFloat(s.substring(s.indexOf('@') + 1)); s = s.substring(0, s.indexOf('@')); }
            int n = 0, c = s.length();
            while (c > 0 && Character.isDigit(s.charAt(c - 1))) c--;
            if (c < s.length()) n = Integer.parseInt(s.substring(c));
            s = s.substring(0, c);
            if (s.equals("won")) { for (int j = 0; j < 36; j++) app.save.won[j] = j < n; app.save.crown[1] = true; app.save.read(app.save.text()); continue; }
            if (s.equals("line")) { app.save.line[0] = n / 100; app.save.line[1] = n / 10 % 10; app.save.line[2] = n % 10; continue; }
            if (s.equals("home")) app.open(App.HOME, 0);
            if (s.equals("road")) app.openPage(n);
            if (s.equals("rival")) app.open(App.RIVAL, n);
            if (s.equals("team")) { app.open(App.TEAM, 0); app.openShelf(n); }
            if (s.equals("coach")) app.open(App.COACH, 0);
            if (s.equals("lesson")) app.openLesson(n);
            if (s.equals("prize")) app.open(App.PRIZE, n);
            if (s.equals("match")) { app.match = n; app.startMatch(); }
            if (s.equals("end")) { app.match = n; app.startMatch(); run(1); app.play.m.score[0] = 4; app.play.m.score[1] = 2; app.play.m.state = bone.sim.Match.OVER; secs += 3; }
            // The break before the keepers go home, and play after it.
            if (s.equals("late") || s.equals("nets")) {
                app.match = n;
                app.startMatch();
                run(1);
                app.play.m.period = 4;
                app.play.m.sudden = true;
                app.play.m.carrier = null;
                app.play.m.state = bone.sim.Match.BREAK;
                app.play.m.time = 0;
                run(5.5f);
                if (s.equals("nets")) press("next");
            }
            if (s.equals("press")) continue;
            run(secs);
            shot(f);
        }
    }
}
