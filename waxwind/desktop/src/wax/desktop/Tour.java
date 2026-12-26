package wax.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import wax.game.*;
import wax.sim.*;

/**
 * Plays the real game by script and takes pictures: Tour DIR width height command...
 *   wait:S  shot:NAME  tap:X,Y (0..1 of the screen)  down:X,Y  move:X,Y  up  open:N  race:N  back  steer:S (a robot thumb sails)
 *   home (sails until the boat is over the line)
 *   lesson:N (one of the turtle's)
 *   film:NAME,S,FPS (frames as NAME-0001.jpg)  finish (thumb sails to the end)  win:N (first N races count as won)
 */
public final class Tour {
    static DesktopGl gl;
    static App app;
    static int w, h;
    static float now;
    static String film;
    static int filmed, every, tick;
    static File dir;

    static void frame(boolean draw) throws Exception {
        now += 1 / 60f;
        gl.skip = !draw && film == null;
        boolean keep = film != null && tick++ % every == 0;
        if (film != null) gl.skip = !keep;
        app.frame(1 / 60f);
        if (keep) ImageIO.write(gl.image(), "jpg", new File(dir, String.format("%s-%04d.jpg", film, ++filmed)));
    }

    static Rival mind;
    static Race of;

    /** A thumb that touches the glass where a thoughtful sailor would point. */
    static void thumb() {
        Race r = app.race;
        if (of != r) {
            of = r;
            Boat ghost = r.boats[0];
            float keep = ghost.skill;
            mind = new Rival(ghost, 0.7f, false, 0);
            ghost.skill = keep;
        }
        if (r.state == Race.WAIT) {
            app.touch(App.DOWN, 1, w * 0.6f, h * 0.4f);
            app.touch(App.UP, 1, w * 0.6f, h * 0.4f);
            return;
        }
        mind.think(r, 1 / 60f);
    }

    static void sail(float secs) throws Exception {
        for (float t = 0; t < secs && app.at == App.RACE; t += 1 / 60f) {
            thumb();
            frame(false);
        }
    }

    public static void main(String[] a) throws Exception {
        Still.assets();
        dir = new File(a[0]);
        dir.mkdirs();
        w = Integer.parseInt(a[1]);
        h = Integer.parseInt(a[2]);
        gl = new DesktopGl(w, h);
        final String save = System.getProperty("save");
        final String[] kept = {save != null && new File(save).exists() ? new String(Files.readAllBytes(Paths.get(save))) : null};
        for (String c : a) if (c.startsWith("win:")) {
            StringBuilder s = new StringBuilder("best");
            for (int i = 0; i < Integer.parseInt(c.substring(4)); i++) s.append(i % 5 == 3 ? " 2" : " 1");
            kept[0] = s + "\nbegun 1\nlessons 2 2 1 1 1 1 1 1 1 1\n";
        }
        app = new App(new Platform() {
            public String load() { return kept[0]; }
            public void save(String t) { kept[0] = t; }
            public void tick(float s) { }
            public void exit() { System.out.println("exit"); }
        });
        app.created(gl);
        app.insets(h * 0.035f, h * 0.015f);
        app.resized(w, h);
        for (int i = 3; i < a.length; i++) {
            String[] c = a[i].split(":"), q = c.length > 1 ? c[1].split(",") : new String[0];
            if (c[0].equals("wait")) for (int k = 0; k < Float.parseFloat(q[0]) * 60; k++) frame(false);
            else if (c[0].equals("shot")) {
                frame(true);
                BufferedImage m = gl.image();
                ImageIO.write(m, "png", new File(dir, q[0] + ".png"));
            } else if (c[0].equals("tap")) {
                app.touch(App.DOWN, 1, Float.parseFloat(q[0]) * w, Float.parseFloat(q[1]) * h);
                for (int k = 0; k < 5; k++) frame(false);
                app.touch(App.UP, 1, Float.parseFloat(q[0]) * w, Float.parseFloat(q[1]) * h);
                frame(false);
            } else if (c[0].equals("down") || c[0].equals("move")) app.touch(c[0].equals("down") ? App.DOWN : App.MOVE, 1, Float.parseFloat(q[0]) * w, Float.parseFloat(q[1]) * h);
            else if (c[0].equals("up")) app.touch(App.UP, 1, 0, 0);
            else if (c[0].equals("open")) app.open(Integer.parseInt(q[0]));
            else if (c[0].equals("race")) app.start(Integer.parseInt(q[0]) - 1);
            else if (c[0].equals("lesson")) app.learn(Integer.parseInt(q[0]) - 1);
            else if (c[0].equals("back")) app.back();
            else if (c[0].equals("steer")) sail(Float.parseFloat(q[0]));
            else if (c[0].equals("finish")) sail(500);
            else if (c[0].equals("home")) while (app.race.place[0] == 0) sail(1 / 60f);
            else if (c[0].equals("film") || c[0].equals("filmsail")) {
                film = q[0];
                filmed = 0;
                every = 60 / Integer.parseInt(q[2]);
                if (c[0].equals("film")) for (int k = 0; k < Float.parseFloat(q[1]) * 60; k++) frame(true);
                else for (float t = 0; t < Float.parseFloat(q[1]); t += 1 / 60f) {
                    if (app.at == App.RACE) thumb();
                    frame(true);
                }
                film = null;
            } else if (!c[0].equals("win")) throw new IllegalArgumentException(a[i]);
        }
        if (save != null && kept[0] != null) Files.write(Paths.get(save), kept[0].getBytes());
    }
}
