package slip.desktop;

import slip.audio.Sound;
import slip.game.App;
import slip.game.Gear;
import slip.game.Journey;
import slip.game.Platform;
import slip.game.Run;
import slip.game.Save;
import slip.gfx.Outfit;
import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/** Quick checks of the rules, saving, the slopes and, with the drawing shim, of hours of careless tapping. */
public final class Checks {
    static int bad;

    static void check(boolean ok, String what) {
        if (!ok) bad++;
        System.out.println((ok ? "ok    " : "WRONG ") + what);
    }

    static final Platform NONE = new Platform() {
        public String load() { return null; }
        public void save(String t) { kept = t; }
        public void tick(float s) { }
        public void exit() { }
    };
    static String kept;

    public static void main(String[] a) throws Exception {
        Files.use();
        if (a.length > 0) { careless(Integer.parseInt(a[0]), Integer.parseInt(a[1])); System.exit(bad); }
        Save s = new Save();
        check(s.open(0) && !s.open(1) && s.next() == 0, "a new game has one race open");
        for (int g = 0; g < 6; g++) check(s.owns(g) && Gear.ALL[s.worn[g]].kind == g, "starts with " + Gear.ALL[g].name);
        s.best[0] = 3;
        check(s.open(1) && !s.open(2) && s.next() == 0 && !s.owns(6), "third place opens the next race and wins nothing");
        s.best[0] = 1;
        s.best[1] = 2;
        check(s.owns(6) && !s.open(2), "first wins the prize; second of two does not open the next");
        s.worn[Gear.prize(0).kind] = Gear.prize(0).id;
        s.line[3] = "abc";
        s.time[3] = 61.25f;
        s.level = 2;
        s.begun = true;
        check(Save.read(s.text()).text().equals(s.text()), "saving and loading give the same");
        check(Save.read("rubbish\nbest x 1\nworn 99 -4\nlevel\nline77 1 a").next() == 0, "a damaged save still starts");
        check(Gear.ALL.length == 6 + Journey.RACES, "one prize for each race");
        java.util.Set<String> names = new java.util.HashSet<String>();
        for (Gear g : Gear.ALL) names.add(g.name);
        check(names.size() == Gear.ALL.length, "all gear has its own name");
        // Every slope: gates lie on the run, nothing solid stands in a gate or on the best line.
        for (int r = -6; r < Journey.RACES; r++) {
            Course c = new Course(r < 0 ? Journey.free(-1 - r) : Journey.spec(r));
            int off = 0, blocked = 0;
            for (Course.Gate g : c.gates) {
                if (U.abs(g.x - c.mid(g.z)) + g.wide / 2 > c.half(g.z) + 1) off++;
                for (Course.Thing t : c.things) if (t.solid > 0 && U.abs(t.z - g.z) < 2.5f && U.abs(t.x - g.x) < g.wide / 2) blocked++;
            }
            for (Course.Thing t : c.things) if (t.solid > 0 && t.z > 0 && t.z < c.length) for (int l = c.spec.twin ? 1 : 0; l <= (c.spec.twin ? 2 : 0); l++) if (U.abs(c.line(t.z, l) - t.x) < t.solid + 0.8f) blocked++;
            if (off + blocked > 0) check(false, "slope " + r + ": " + off + " gates off the run, " + blocked + " things in the way");
        }
        System.out.println("      42 slopes looked at");
        Sound snd = new Sound();
        for (int m = 0; m < 6; m++) {
            Run q = Season.ski(-1 - m, 1, Season.THUMB[3], 5, 1, NONE, snd);
            check(q.over, "free run " + m + " ends after " + (int) q.you().finishTime + " s, " + q.you().falls + " falls");
            // Nobody at the controls: must still get down in the end.
            Run z = new Run(m * 6, 1, new Outfit(), 1, null, snd, NONE);
            z.go();
            int i = 0;
            for (; i < 60 * 400 && !z.over; i++) z.step(1 / 60f);
            check(z.over, "left alone on " + m + ": down after " + i / 60 + " s");
            // Always hard to one side.
            z = new Run(m * 6 + 1, 1, new Outfit(), 1, null, snd, NONE);
            z.go();
            z.held = true;
            z.aim = (m & 1) == 0 ? 1 : -1;
            for (i = 0; i < 60 * 120; i++) z.step(1 / 60f);
            z.aim = 0;
            for (i = 0; i < 60 * 300 && !z.over; i++) z.step(1 / 60f);
            Skier k = z.you();
            check(z.over || k.z > z.course.length * 0.5f, "hard to one side for two minutes, then straight: reaches " + (int) k.z + " of " + (int) z.course.length);
        }
        System.out.println(bad == 0 ? "All good." : bad + " WRONG");
        System.exit(bad);
    }

    /** Random fingers all over the glass for so many seconds of play. */
    private static void careless(int seed, int secs) {
        DesktopGl gl = new DesktopGl(270, 600);
        gl.skip = true;
        java.util.Random r = new java.util.Random(seed);
        StringBuilder done = new StringBuilder("best");
        for (int i = 0; i < Journey.RACES; i++) done.append(' ').append(r.nextInt(4));
        final String start = seed % 3 == 0 ? null : done.toString().replace(" 0", " 1") + "\nbegun 1";
        App app = new App(new Platform() {
            public String load() { return start; }
            public void save(String t) { kept = t; }
            public void tick(float s) { }
            public void exit() { }
        });
        app.created(gl);
        app.insets(20, 8);
        app.resized(270, 600);
        int[] seen = new int[5];
        java.util.Set<Integer> runs = new java.util.HashSet<Integer>();
        short[] snd = new short[534 * 2];
        for (int i = 0; i < secs * 60; i++) {
            if (r.nextInt(14) == 0) app.touch(r.nextInt(5) == 0 ? App.CANCEL : r.nextInt(3), r.nextInt(2), r.nextInt(270), r.nextInt(600));
            // Real taps too, mostly low on the glass where the buttons are, or nothing would ever open.
            if (r.nextInt(30) == 0) {
                int x = r.nextInt(270), y = r.nextInt(3) == 0 ? r.nextInt(600) : 480 + r.nextInt(110), id = r.nextInt(2);
                app.touch(App.CANCEL, id, x, y);
                app.touch(App.DOWN, id, x, y);
                app.touch(App.UP, id, x, y);
            }
            if (r.nextInt(900) == 0) app.back();
            if (r.nextInt(2500) == 0) { app.background(); app.foreground(); }
            if (r.nextInt(9000) == 0) { app.created(gl); app.resized(270, 600); }
            app.frame(r.nextInt(200) == 0 ? 0.1f : 1 / 60f);
            app.sound.render(snd, 534);
            seen[app.page]++;
            if (app.run != null) runs.add(app.run.id);
        }
        check(true, "careless tapping " + seed + ": pages " + java.util.Arrays.toString(seen) + ", " + runs.size() + " slopes");
        if (kept != null) check(Save.read(kept).text().equals(kept), "and the save still reads back");
    }
}
