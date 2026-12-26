package wax.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import wax.game.App;
import wax.game.Gear;
import wax.game.Journey;
import wax.game.Platform;
import wax.game.Save;
import wax.sim.Boat;
import wax.sim.Course;
import wax.sim.Race;

/** Checks without a phone: races stay sane, saves survive, wild fingers break nothing, and no picture jumps from one frame to the next. */
public final class Checks {
    private Checks() { }

    private static int bad;

    private static void check(boolean ok, String what) {
        if (ok) return;
        bad++;
        System.out.println("FAIL " + what);
    }

    static void rules() {
        IntStream.range(0, Journey.RACES).parallel().forEach(n -> {
            Race r = Journey.make(n, 1);
            wax.sim.Rival me = new wax.sim.Rival(r.boats[0], 0.7f, false, 0);
            r.boats[0].skill = 1;
            r.begin();
            float[] still = new float[r.boats.length];
            float fast = 0;
            while (r.time < 420) {
                me.think(r, 1 / 60f);
                r.step(1 / 60f);
                boolean all = true;
                for (int i = 0; i < r.boats.length; i++) {
                    Boat b = r.boats[i];
                    all &= r.place[i] > 0;
                    if (!(Math.abs(b.x) <= r.course.side + 1 && b.y < r.course.top + 1 && b.y > r.course.bottom - 1)) {
                        synchronized (Checks.class) { check(false, "race " + (n + 1) + " boat " + i + " left the sea at " + b.x + ", " + b.y); }
                        return;
                    }
                    fast = Math.max(fast, b.speed);
                    still[i] = b.waiting || r.place[i] > 0 || b.speed > 0.7f ? 0 : still[i] + 1 / 60f;
                    if (still[i] > 15) {
                        synchronized (Checks.class) { check(false, "race " + (n + 1) + " boat " + i + " stuck at " + b.x + ", " + b.y); }
                        return;
                    }
                    for (Course.Island l : r.course.islands) if (Math.hypot(b.x - l.x, b.y - l.y) < l.r - 0.5f) synchronized (Checks.class) { check(false, "race " + (n + 1) + " boat " + i + " on land"); }
                }
                if (all) break;
            }
            synchronized (Checks.class) {
                for (int i = 0; i < r.boats.length; i++) check(r.place[i] > 0, "race " + (n + 1) + " boat " + i + " never finished");
                check(fast < 16, "race " + (n + 1) + " boat at " + fast + " m/s");
            }
        });
        Save s = new Save();
        s.best[0] = 1;
        s.best[1] = 2;
        s.worn[0] = 3;
        s.zoom = 1.4f;
        s.begun = true;
        check(Save.read(s.text()).text().equals(s.text()), "save does not come back as it went");
        Random n = new Random(3);
        for (int i = 0; i < 3000; i++) {
            char[] c = s.text().toCharArray();
            for (int k = 0; k < 4; k++) c[n.nextInt(c.length)] = (char) (32 + n.nextInt(90));
            Save t = Save.read(new String(c));
            for (int k = 0; k < 3; k++) check(t.owns(t.worn[k]) && Gear.ALL[t.worn[k]].kind == k, "damaged save wears what is not owned");
            check(t.open(t.race), "damaged save opens a closed race");
        }
        check(Gear.ALL.length == 3 + Journey.RACES, "a prize for every race");
        System.out.println(bad == 0 ? "races and saves: all well" : bad + " failed");
    }

    private static App app(DesktopGl gl, int w, int h, final String save) {
        Still.assets();
        App a = new App(new Platform() {
            String kept = save;
            public String load() { return kept; }
            public void save(String t) { kept = t; }
            public void tick(float s) { }
            public void exit() { }
        });
        a.created(gl);
        a.insets(h * 0.035f, h * 0.015f);
        a.resized(w, h);
        return a;
    }

    /** Random fingers, back keys and interruptions; anything thrown ends the run. */
    static void careless(int seed, float secs) throws Exception {
        int w = 180, h = 400;
        DesktopGl gl = new DesktopGl(w, h);
        App a = app(gl, w, h, seed % 2 == 0 ? null : "best 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1\nbegun 1\n");
        Random n = new Random(seed);
        boolean[] down = new boolean[4];
        float[] x = new float[4], y = new float[4];
        int[] pages = new int[7];
        short[] ear = new short[1070];
        for (int f = 0; f < secs * 60; f++) {
            // Every page and many races get their share.
            if (f % 600 == 0 && seed % 2 == 1) { if (f / 600 % 2 == 1) a.open(new int[]{App.MAP, App.SCHOOL, App.KIT}[f / 1200 % 3]); else a.start(n.nextInt(36)); }
            for (int i = 0; i < 4; i++) {
                if (!down[i] && n.nextFloat() < 0.03f / (1 + 4 * i)) {
                    down[i] = true;
                    a.touch(App.DOWN, i, x[i] = n.nextFloat() * w, y[i] = n.nextFloat() * h);
                } else if (down[i]) {
                    x[i] += (n.nextFloat() - 0.5f) * 20;
                    y[i] += (n.nextFloat() - 0.5f) * 20;
                    float q = n.nextFloat();
                    if (q < 0.7f) a.touch(App.MOVE, i, x[i], y[i]);
                    else if (q < 0.76f) { a.touch(App.UP, i, x[i], y[i]); down[i] = false; }
                    else if (q < 0.763f) { a.touch(App.CANCEL, i, 0, 0); down[i] = false; }
                }
            }
            float q = n.nextFloat();
            if (q < 0.003f) a.back();
            else if (q < 0.0012f) { a.background(); a.foreground(); }
            else if (q < 0.0014f) { a.created(gl); a.resized(w, h); }
            a.frame(n.nextFloat() < 0.02f ? 0.2f : 1 / 60f);
            a.sound.render(ear, 535);
            pages[a.at]++;
            for (Boat b : a.race.boats) if (!(b.x == b.x && b.y == b.y && b.speed == b.speed)) throw new IllegalStateException("a boat has no place");
        }
        System.out.println("careless " + secs + " s, frames on home, map, chest, race, result, lessons, after a lesson: " + java.util.Arrays.toString(pages));
    }

    /** Films at 60 pictures a second and names moments when much of the picture changes at once. */
    static void glitches(String dir, int from, int to) throws Exception {
        final int w = 270, h = 600;
        new File(dir).mkdirs();
        StringBuilder s = new StringBuilder("best");
        for (int i = 0; i < 36; i++) s.append(" 1");
        DesktopGl gl = new DesktopGl(w, h);
        App a = app(gl, w, h, s + "\nbegun 1\nlessons 2 2 2 2 2 2 2 2 2 2\n");
        Random n = new Random(5);
        String[] scenes = {"home", "chest", "map", "race 1", "race 9", "race 17", "race 21", "race 29", "race 35", "lesson 3", "lesson 7", "lesson 8"};
        for (int k = from; k < to; k++) {
            if (k < 3) a.open(new int[]{App.HOME, App.KIT, App.MAP}[k]);
            else if (scenes[k].startsWith("race")) a.start(Integer.parseInt(scenes[k].substring(5)) - 1);
            else a.learn(Integer.parseInt(scenes[k].substring(7)) - 1);
            for (int i = 0; i < 40; i++) a.frame(1 / 60f);
            // A jump is one picture that differs from the last far more than its neighbours in time do.
            BufferedImage last = null, older = null;
            float mean = 0, d1 = 0, d2 = 0;
            int pops = 0;
            for (int f = 0; f < (k < 3 ? 700 : 900); f++) {
                if (k == 2 && f % 200 == 60) a.touch(App.DOWN, 1, w * 0.7f, h * 0.55f);
                if (k == 2 && f % 200 > 60 && f % 200 < 80) a.touch(App.MOVE, 1, w * (0.7f - 0.025f * (f % 200 - 60)), h * 0.55f);
                if (k == 2 && f % 200 == 80) a.touch(App.UP, 1, w * 0.2f, h * 0.55f);
                if (k > 2) {
                    // The finger wanders like a player's; now and then two fingers zoom.
                    if (f == 0) a.touch(App.DOWN, 1, w * 0.7f, h * 0.35f);
                    float t = f / 60f;
                    a.touch(App.MOVE, 1, w * (0.5f + 0.35f * (Math.sin(t * 0.35f) > 0 ? 1 : -1)), h * 0.38f);
                    if (f % 500 == 300) a.touch(App.DOWN, 2, w * 0.5f, h * 0.8f);
                    if (f % 500 > 300 && f % 500 < 380) a.touch(App.MOVE, 2, w * 0.5f, h * (0.8f - 0.004f * (f % 500 - 300) * (f > 500 ? -0.4f : 1)));
                    if (f % 500 == 380) a.touch(App.UP, 2, 0, 0);
                }
                int was = a.at;
                a.frame(1 / 60f);
                BufferedImage now = gl.image();
                float d = last == null || was != a.at ? 1 : change(last, now);
                if (older != null && d2 < 1 && d1 > Math.max(d, d2) * 2 + 0.010f) {
                    if (pops++ < 4) {
                        String at = scenes[k].replace(' ', '-') + "-" + f;
                        ImageIO.write(older, "png", new File(dir, at + "-a.png"));
                        ImageIO.write(last, "png", new File(dir, at + "-b.png"));
                        System.out.printf("  %s frame %d: %.3f between %.3f and %.3f%n", scenes[k], f - 1, d1, d2, d);
                    }
                }
                mean += d / 900;
                d2 = d1;
                d1 = d;
                older = last;
                last = now;
            }
            System.out.printf("%s: usual change %.3f, jumps %d%n", scenes[k], mean, pops);
        }
    }

    /** The share of the picture's small tiles whose colour changed clearly. */
    private static float change(BufferedImage a, BufferedImage b) {
        int w = a.getWidth(), h = a.getHeight(), q = 6, n = 0, all = 0;
        for (int y = 0; y + q <= h; y += q) for (int x = 0; x + q <= w; x += q) {
            int d = 0;
            for (int j = 0; j < q; j += 2) for (int i = 0; i < q; i += 2) {
                int p = a.getRGB(x + i, y + j), r = b.getRGB(x + i, y + j);
                d += Math.abs((p >> 16 & 255) - (r >> 16 & 255)) + Math.abs((p >> 8 & 255) - (r >> 8 & 255)) + Math.abs((p & 255) - (r & 255));
            }
            all++;
            if (d > 9 * 45) n++;
        }
        return n / (float) all;
    }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("careless")) careless(Integer.parseInt(a[1]), Float.parseFloat(a[2]));
        else if (a[0].equals("glitches")) glitches(a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]));
        else rules();
        if (bad > 0) System.exit(1);
    }
}
