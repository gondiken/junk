package fish.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import fish.game.*;
import fish.sim.*;

/**
 * Plays the real game by script and takes pictures: Tour DIR width height command...
 *   wait:S  shot:NAME  tap:X,Y (0..1 of the screen)  down:X,Y  move:X,Y  up  open:PAGE  water:N  look:Y (map)  back
 *   fish:S[,ROBOT]  bite:S  fight:S[,ROBOT] (until a bite or fight, and S more)  finish (a robot fishes to the end)
 *   film:NAME,S,FPS  filmfish:NAME,S,FPS (frames as NAME-0001.jpg)  win:N (first N waters count as won)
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

    static Robot robot;
    static Pond of;

    /** The robot works the tackle itself; its strokes do not pass over the glass. */
    static void fish(float secs, int type) throws Exception {
        for (float t = 0; t < secs && app.at == App.WATER; t += 1 / 60f) {
            if (of != app.pond || robot == null) { of = app.pond; robot = new Robot(type, 1); }
            robot.play(app.pond, 1 / 60f);
            frame(false);
        }
    }

    /** Until something is true of the player's tackle. */
    static void until(int state, float more, int type) throws Exception {
        for (int i = 0; i < 6000 && app.at == App.WATER && app.pond.you.state != state; i++) fish(1 / 60f, type);
        fish(more, type);
    }

    public static void main(String[] a) throws Exception {
        Desk.assets();
        dir = new File(a[0]);
        dir.mkdirs();
        w = Integer.parseInt(a[1]);
        h = Integer.parseInt(a[2]);
        gl = new DesktopGl(w, h);
        final String save = System.getProperty("save");
        final String[] kept = {save != null && new File(save).exists() ? new String(Files.readAllBytes(Paths.get(save))) : null};
        for (String c : a) if (c.startsWith("win:")) {
            Save v = new Save();
            int n = Integer.parseInt(c.substring(4));
            for (int i = 0; i < n; i++) {
                v.won[i] = true;
                int p = Journey.PRIZE[i];
                if (p >= 0) { v.owned[p] = true; v.worn[Gear.ALL[p].type] = p; }
                for (int[] f : Journey.water(i, 0).fish) { v.count[f[0]] = 1; v.best[f[0]] = f[2] / 100f; }
            }
            v.begun = true;
            kept[0] = v.text();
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
            if (c[0].equals("over")) app.pond.over = Integer.parseInt(q[0]);
            else if (c[0].equals("leap")) {
                // Fishes on until something is in the air.
                for (int k = 0; k < 18000 && app.at == App.WATER && !(app.pond.you.fish != null && app.pond.you.fish.airborne && app.pond.you.fish.y < -0.05f); k++) fish(1 / 60f, Integer.parseInt(q[0]));
            } else if (c[0].equals("landing")) {
                // Fishes on until something is lifted aboard.
                for (int k = 0; k < 18000 && app.at == App.WATER && app.pond.you.state != Tackle.LANDING; k++) fish(1 / 60f, Integer.parseInt(q[0]));
            } else if (c[0].equals("wait")) for (int k = 0; k < Float.parseFloat(q[0]) * 60; k++) frame(false);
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
            else if (c[0].equals("water")) { app.start(Integer.parseInt(q[0]) - 1); robot = null; }
            else if (c[0].equals("look")) app.look(Float.parseFloat(q[0]));
            else if (c[0].equals("back")) app.back();
            else if (c[0].equals("fish")) fish(Float.parseFloat(q[0]), q.length > 1 ? Integer.parseInt(q[1]) : 3);
            else if (c[0].equals("bite")) until(Tackle.BITE, Float.parseFloat(q[0]), 3);
            else if (c[0].equals("fight")) until(Tackle.FIGHT, Float.parseFloat(q[0]), q.length > 1 ? Integer.parseInt(q[1]) : 3);
            else if (c[0].equals("finish")) {
                for (int k = 0; k < 60 && app.at != App.RESULT; k++) {
                    fish(400, 3);
                    if (app.at == App.PRINT) { for (int j = 0; j < 60; j++) frame(false); app.back(); }
                }
            } else if (c[0].equals("film") || c[0].equals("filmfish")) {
                film = q[0];
                filmed = 0;
                every = 60 / Integer.parseInt(q[2]);
                if (c[0].equals("film")) for (int k = 0; k < Float.parseFloat(q[1]) * 60; k++) frame(true);
                else fish(Float.parseFloat(q[1]), 3);
                film = null;
            } else if (!c[0].equals("win")) throw new IllegalArgumentException(a[i]);
        }
        if (save != null && kept[0] != null) Files.write(Paths.get(save), kept[0].getBytes());
    }
}
