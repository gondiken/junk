package qc.desktop;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import qc.audio.Sound;
import qc.game.*;
import qc.sim.*;

/** Automatic checks of the rules, the ball, the touch layer, saving and sound. Prints one line per check. */
public final class Checks {
    static int bad;

    static void check(String name, boolean ok, String detail) {
        System.out.println((ok ? "ok    " : "FAIL  ") + name + (detail.isEmpty() ? "" : "  (" + detail + ")"));
        if (!ok) bad++;
    }

    static final class Mem implements Platform {
        String s;
        int exits;
        Mem(String s) { this.s = s; }
        public String load() { return s; }
        public void save(String t) { s = t; }
        public void tick(float f) {}
        public void exit() { exits++; }
    }

    static App app(Mem m, int w, int h) throws Exception {
        App a = new App(m, Files.readAllBytes(Paths.get("assets/font.bin")));
        a.unit = w / 400f;
        a.created(Career.nullGl());
        a.resized(w, h);
        return a;
    }

    static double now = 10;

    static void run(App a, double secs) {
        for (double t = 0; t < secs; t += 1 / 60.0) a.frame(1 / 60f, now += 1 / 60.0);
    }

    static void tap(App a, float x, float y) {
        a.touch(App.DOWN, 0, x, y, now);
        run(a, 0.03);
        a.touch(App.UP, 0, x, y, now);
        run(a, 0.2);
    }

    public static void main(String[] z) throws Exception {
        // Scoring
        Score s = new Score(true, 7, 0);
        int[] order = {0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0};
        boolean serve = true;
        for (int i = 0; i < 12; i++) {
            serve &= s.server() == order[i];
            s.award(i & 1);
        }
        check("tiebreak serve order", serve, "");
        s.award(0);
        check("tiebreak needs a two-point lead", s.winner < 0, s.points[0] + "-" + s.points[1]);
        s.award(0);
        check("tiebreak ends two clear", s.winner == 0, s.points[0] + "-" + s.points[1]);
        s = new Score(false, 3, 0);
        for (int i = 0; i < 3; i++) { s.award(0); s.award(1); }
        String deuce = s.pointText(0) + s.pointText(1);
        s.award(1);
        String ad = s.pointText(1);
        s.award(1);
        check("deuce, advantage, game", deuce.equals("4040") && ad.equals("Ad") && s.games[1] == 1 && s.server() == 1, "");
        for (int g = 0; g < 5; g++) for (int i = 0; i < 4; i++) s.award(g & 1);
        check("set tied at the target plays a tiebreak", s.inTiebreak && s.games[0] == 3 && s.games[1] == 3, "");
        for (int i = 0; i < 7; i++) s.award(0);
        check("tiebreak decides the set", s.winner == 0 && s.games[0] == 4, "");

        // Aim and prediction
        Random r = new Random(3);
        Aim aim = new Aim();
        float worst = 0, worstPath = 0;
        int low = 0;
        for (int i = 0; i < 400; i++) {
            Ball b = new Ball();
            b.x = r.nextFloat() * 8 - 4; b.y = 0.3f + r.nextFloat() * 1.6f; b.z = 2 + r.nextFloat() * 11;
            b.spin = r.nextFloat() - 0.3f; b.curl = i % 3 == 0 ? r.nextFloat() * 2 - 1 : 0;
            float tx = r.nextFloat() * 7.6f - 3.8f, tz = -3 - r.nextFloat() * 8.5f;
            aim.solve(b, tx, tz, 13 + r.nextFloat() * 20, 0.1f, Surface.CLAY);
            Path p = new Path();
            p.predict(b, 0, Surface.CLAY);
            int n = 0, e;
            boolean net = false;
            while ((e = b.step(Surface.CLAY)) != Ball.BOUNCE) { n++; net |= e == Ball.NET || e == Ball.CORD; }
            if (net) low++;
            else worst = Math.max(worst, (float) Math.hypot(b.x - tx, b.z - tz));
            worstPath = Math.max(worstPath, (float) Math.hypot(b.x - p.landX, b.z - p.landZ));
        }
        check("aimed balls land where asked", worst < 0.25f, "worst " + worst + " m");
        check("aimed balls clear the net", low == 0, low + " of 400 did not");
        check("prediction equals flight", worstPath < 1e-4f, "");

        // Touch
        Mem mem = new Mem("steps=1\n");
        App a = app(mem, 400, 867);
        a.show("DRILL", 0, 0);
        Match m = a.play().m;
        int guard = 0;
        while (!(m.phase == Match.RALLY && m.receiver == 0) && guard++ < 1000) run(a, 0.016);
        run(a, 0.3);
        a.touch(App.DOWN, 0, 200, 760, now);
        a.touch(App.MOVE, 0, 205, 720, now + 0.02);
        a.frame(1 / 60f, now += 1 / 60.0);
        check("a swipe counts on the next frame, before the finger lifts", m.p[0].armed, "aims at " + m.p[0].shot.x + ", " + m.p[0].shot.z);
        a.touch(App.UP, 0, 230, 620, now + 0.03);
        run(a, 0.02);
        float right = m.p[0].shot.x;
        check("swiping right aims right", right > 0.5f, "x " + right);

        Gesture g = new Gesture();
        Shot slow = new Shot(), fast = new Shot(), tiny = new Shot(), down = new Shot();
        swipe(g, 0, -120, 0.45); g.toShot(slow, 0, 1, true);
        swipe(g, 0, -120, 0.06); g.toShot(fast, 0, 1, true);
        swipe(g, 0, -40, 0.2); g.toShot(tiny, 0, 1, true);
        swipe(g, 5, 90, 0.2); g.toShot(down, 0, 1, true);
        check("a faster swipe hits harder", fast.pace > slow.pace + 0.4f, slow.pace + " and " + fast.pace);
        check("a longer swipe lands deeper", slow.z < tiny.z - 3, tiny.z + " and " + slow.z);
        check("a downward swipe slices", down.slice && down.z < 0, "");
        boolean inside = true;
        for (int i = 0; i < 3000; i++) {
            swipe(g, r.nextFloat() * 400 - 200, -r.nextFloat() * 300, 0.03 + r.nextFloat() * 0.5);
            g.toShot(slow, r.nextFloat() * 12 - 6, 1.25f, true);
            inside &= Court.inSingles(slow.x, slow.z) && slow.z < -1;
        }
        check("line safety keeps every aim inside", inside, "");

        // Movement: a press moves the player within a few frames.
        a = app(new Mem("steps=1\nfootwork=0\n"), 400, 867);
        a.show("DRILL", 0, 0);
        m = a.play().m;
        guard = 0;
        while (!(m.phase == Match.RALLY && m.receiver == 0) && guard++ < 1000) run(a, 0.016);
        float x0 = m.p[0].x;
        a.touch(App.DOWN, 0, 330, 600, now);
        int frames = 0;
        while (Math.abs(m.p[0].vx) < 0.2f && frames < 60) { a.frame(1 / 60f, now += 1 / 60.0); frames++; }
        check("a press starts the player moving", frames <= 5, frames + " frames at 60 per second");
        run(a, 0.8);
        check("and they arrive on that side", m.p[0].x > x0 + 1, "from " + x0 + " to " + m.p[0].x);

        // Pausing
        a.background();
        float t = m.time;
        run(a, 1);
        check("leaving the app pauses the match", m.time == t, "");

        // The way in, by touch alone: Play, Start, then a match is on.
        a = app(new Mem("steps=1\n"), 400, 867);
        run(a, 0.3);
        tap(a, 200, 867 - 330 + 56);
        String first = a.screen();
        tap(a, 200, 867 - 440 + 376);
        check("Play and Start lead to a match", first.equals("RIVAL") && a.play() != null, "");
        a.back();
        run(a, 0.1);
        t = a.play().m.time;
        run(a, 0.5);
        check("the back button pauses", a.play().m.time == t, "");

        // The coach: a lesson before the match when one is due, never when switched off, and always from the coach's page
        a = app(new Mem("steps=1\nbeat0=1\n"), 400, 867);
        a.show("RIVAL", 1, 0);
        run(a, 0.3);
        tap(a, 200, 867 - 440 + 376);
        Play tutor = a.play();
        boolean lesson = tutor != null && tutor.lesson != null;
        tutor.lesson.got = tutor.lesson.need;
        for (int i = 0; i < 40 && a.play() == tutor; i++) run(a, 0.5);
        check("a lesson that is due comes first, then the match", lesson && (a.play() == tutor || a.play() != null && a.play().rival == Data.ALL[1]), "");
        a = app(new Mem("steps=1\nbeat0=1\ncoach=0\n"), 400, 867);
        a.show("RIVAL", 1, 0);
        run(a, 0.3);
        tap(a, 200, 867 - 440 + 376);
        check("no lesson when the coach is off", a.play() != null && a.play().lesson == null, "");
        a.show("COACH", 0, 0);
        run(a, 0.3);
        tap(a, 200, 250);
        check("the coach's page opens a lesson all the same", a.play() != null && a.play().lesson != null, "");

        // Random tapping and scrolling from every screen, at several phone shapes. Any exception fails the run.
        int[][] sizes = {{1080, 2400}, {1080, 1920}, {720, 1600}, {1440, 3200}, {1800, 2200}};
        String[] from = {"HOME", "CIRCUIT", "RIVAL", "PRACTICE", "PLAYER", "JOURNAL", "SETTINGS", "MATCH", "DRILL", "STEPS", "COACH", "LESSON"};
        for (int[] q : sizes) {
            mem = new Mem("points=9\nsteps=1\n");
            a = app(mem, q[0], q[1]);
            Set<String> seen = new TreeSet<>();
            for (int k = 0; k < from.length * 90; k++) {
                if (k % 30 == 0) a.show(from[k / 90], r.nextInt(from[k / 90].equals("STEPS") ? 3 : from[k / 90].equals("LESSON") ? 7 : 8), r.nextInt(4));
                float x = r.nextFloat() * q[0], y = r.nextFloat() * q[1];
                if (k % 7 == 0) {
                    a.touch(App.DOWN, 0, x, y, now);
                    a.touch(App.MOVE, 0, x, y - 300, now + 0.05);
                    a.touch(App.UP, 0, x, y - 320, now + 0.06);
                    run(a, 0.1);
                } else if (k % 40 == 0) a.back();
                else tap(a, x, y);
                seen.add(a.screen());
            }
            check("random use at " + q[0] + "x" + q[1], seen.size() >= 8, seen.size() + " screens seen");
        }

        // Saving
        mem = new Mem("steps=1\nbeat0=1\nbeat1=1\nbeat2=1\nbad line\nlv0=x\n");
        Save sv = new Save(mem);
        check("damaged lines are ignored", sv.level(0) == 0 && sv.beatenTotal() == 3, "");
        check("three wins open the next place", sv.open(1) && !sv.open(2), "");

        // Everything that can be earned
        Data.Item[][] sets = {Data.RACKETS, Data.STRINGS, Data.SHOES, Data.KITS, Data.BALLS};
        StringBuilder won = new StringBuilder("won=65\n");
        for (int i = 0; i < 40; i++) won.append("beat").append(i).append("=1\n");
        for (int i = 0; i < 8; i++) won.append("cup").append(i).append("=1\n");
        Save none = new Save(new Mem("kit=3\nball=4\nracket=2\n")), full = new Save(new Mem(won.toString()));
        boolean start = true, every = true;
        for (Data.Item[] set : sets) {
            start &= none.has(set[0]);
            for (Data.Item it : set) every &= full.has(it);
        }
        check("each kind of gear has something from the start", start, "");
        check("all gear can be earned by winning", every, "");
        check("gear that is not earned cannot be worn", none.pick("kit", Data.KITS) == 0 && none.pick("ball", Data.BALLS) == 0 && none.pick("racket", Data.RACKETS) == 0, "");
        // Version 1.0 stored these places in the lists; they must keep meaning the same thing.
        check("gear chosen in version 1.0 is unchanged", Data.RACKETS[7].name.equals("Polaris") && Data.STRINGS[5].name.equals("Moss gut") && Data.SHOES[5].name.equals("Snowstep"), "");
        none.add("beat3", 9);
        check("rematches get harder, up to a point", none.practised(3) > 0.08f && none.practised(3) < 0.1f && none.practised(4) == 0, "");
        sv.add("points", 4);
        sv.flush();
        check("progress survives a restart", new Save(new Mem(mem.s)).get("points", 0) == 4, "");
        int all = 0;
        for (int i = 0; i < 10; i++) all += Save.cost(i) * 6;
        check("full training is reachable by playing", all <= 100, all + " points for everything");

        // Sound
        Sound snd = new Sound();
        double loud = 0;
        boolean fine = true;
        int clipped = 0;
        short[] buf = new short[384];
        for (int p = 0; p < 8; p++) {
            snd.place = p;
            double sum = 0;
            int n = 0;
            for (int i = 0; i < 250 * 8; i++) {
                if (i % 200 == 0) snd.play(i / 200 % Sound.COUNT, 1, 0, 1);
                snd.render(buf, 192);
                for (short v : buf) { sum += (double) v * v; n++; if (Math.abs(v) > 31500) clipped++; }
            }
            double rms = Math.sqrt(sum / n) / 32768;
            loud = Math.max(loud, rms);
            fine &= rms > 0.003 && rms < 0.2;
        }
        check("every place has sound at a sensible level", fine && clipped == 0, String.format("loudest %.3f, clipped %d", loud, clipped));
        System.out.println(bad == 0 ? "All checks passed" : bad + " failed");
        System.exit(bad == 0 ? 0 : 1);
    }

    static void swipe(Gesture g, float dx, float dy, double secs) {
        g.down(0, 200, 700, 5, 1);
        for (int i = 1; i <= 10; i++) g.move(200 + dx * i / 10, 700 + dy * i / 10, 5 + secs * i / 10);
        g.active = false;
    }
}
