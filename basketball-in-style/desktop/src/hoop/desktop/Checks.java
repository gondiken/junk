package hoop.desktop;

import hoop.M;
import hoop.game.*;
import hoop.sim.*;

/** Things that must always hold: Checks rules, or Checks careless seed minutes. */
public final class Checks {
    static int bad;

    static void hold(boolean ok, String what) { if (!ok) { bad++; System.out.println("FAULT: " + what); } }

    public static void main(String[] a) {
        if (a[0].equals("rules")) rules(); else careless(Integer.parseInt(a[1]), Float.parseFloat(a[2]));
        System.out.println(bad == 0 ? "All good" : bad + " faults");
        if (bad > 0) System.exit(1);
    }

    private static void rules() {
        // What was won and chosen survives, also in part or damaged.
        Save s = new Save();
        s.stars[0] = 7; s.stars[1] = 1; s.lost[2] = 2; s.easier[2] = 1; s.coach = false; s.sound = false; s.music = false; s.taught[3] = 2;
        String t = s.text();
        Save r = new Save();
        r.read(t);
        hold(r.text().equals(t), "a stored game reads back the same");
        hold(r.next() == 2, "the next stop is the first one not won, not " + r.next());
        hold(!r.coach && !r.sound && !r.music, "switches are kept");
        for (int i = 0; i <= t.length(); i += 3) { try { new Save().read(t.substring(0, i)); } catch (RuntimeException e) { hold(false, "half a save must not stop the game: " + i + " " + e); break; } }
        new Save().read("stars=9999,-4,x\nworn=77,88\nyou=99,99,99\n");
        // Every stop has a prize, and no prize is given twice.
        java.util.HashSet<Gear.Item> seen = new java.util.HashSet<Gear.Item>();
        for (int i = 0; i < Road.COUNT; i++) hold(seen.add(Gear.prize(i)), "prize of stop " + i);
        // A chosen shirt shows in the very next match, and after starting again.
        Tour.text = Hands.upTo(9);
        DesktopGl gl = new DesktopGl(320, 144);
        gl.skip = true;
        App app = Tour.app(gl, 320, 144);
        for (Gear.Item g : Gear.ALL) if (g.kind == Gear.SHIRT && app.save.owns(g)) app.save.worn[Gear.SHIRT] = g.id;
        app.background();
        app = Tour.app(gl, 320, 144);
        float u = 1.44f, wide = 320 / u;
        for (int i = 0; i < 20; i++) app.frame(1 / 60f);
        Hands.tap(app, (wide - 43) * u, 34 * u);
        for (int i = 0; i < 60; i++) app.frame(1 / 60f);
        Hands.tap(app, (wide - 32) * u, 87 * u);
        for (int i = 0; i < 60; i++) app.frame(1 / 60f);
        hold(app.at == App.PLAY, "Play starts a match");
        hold(app.play.looks()[0].shirt == Gear.ALL[app.save.worn[Gear.SHIRT]].a, "the chosen shirt is worn in the match");
        // Losing the drawing surface in a match keeps the match.
        Play before = app.play;
        app.background();
        app.created(gl);
        app.resized(320, 144);
        app.foreground();
        for (int i = 0; i < 60; i++) app.frame(1 / 60f);
        hold(app.play == before && app.at == App.PLAY, "a match goes on after a phone call");
    }

    /** Fingers anywhere, calls, turning the phone off; watches for stops and for people or balls in impossible places. */
    private static void careless(int seed, float minutes) {
        java.util.Random r = new java.util.Random(seed);
        Tour.text = seed % 3 == 0 ? null : Hands.upTo(1 + r.nextInt(36));
        DesktopGl gl = new DesktopGl(320, 144);
        gl.skip = true;
        App app = Tour.app(gl, 320, 144);
        boolean[] down = new boolean[3];
        int[] pages = new int[9];
        float[] lx = new float[6], lz = new float[6];
        Match last = null;
        for (int f = 0; f < minutes * 3600; f++) {
            int id = r.nextInt(3);
            if (r.nextInt(app.at == App.PLAY ? 9 : 25) == 0) {
                float x = r.nextInt(app.at == App.PLAY ? 2500 : 320), y = r.nextInt(144);
                if (x > 320) x = x % 2 == 0 ? 50 + r.nextInt(60) : 320 - 30 - r.nextInt(60);
                if (app.at == App.PLAY && y < 30 && r.nextInt(20) > 0) y += 60;
                if (down[id]) app.touch(App.UP, id, x, y); else app.touch(App.DOWN, id, x, y);
                down[id] = !down[id];
            } else if (down[id]) app.touch(App.MOVE, id, r.nextInt(150), r.nextInt(144));
            if (r.nextInt(2000) == 0) { app.background(); java.util.Arrays.fill(down, false); app.touch(App.CANCEL, 0, 0, 0); app.touch(App.CANCEL, 1, 0, 0); app.touch(App.CANCEL, 2, 0, 0); app.foreground(); }
            if (r.nextInt(4000) == 0) app.back();
            if (r.nextInt(20000) == 0) { app.background(); app = Tour.app(gl, 320, 144); }
            app.frame(r.nextInt(200) == 0 ? .1f : 1 / 60f);
            pages[app.at]++;
            if ((app.at == App.PLAY || app.at == App.LESSON) && app.play != null) {
                Match g = app.play.g;
                Ball b = g.ball;
                hold(!Float.isNaN(b.x + b.y + b.z) && Math.abs(b.x) < 30 && Math.abs(b.z) < 40 && b.y > -.2f && b.y < 15, "ball at " + b.x + " " + b.y + " " + b.z);
                for (int i = 0; i < g.men.length; i++) {
                    Man m = g.men[i];
                    hold(!Float.isNaN(m.x + m.z + m.y) && Math.abs(m.x) < 14 && m.y < 2, "player at " + m.x + " " + m.y + " " + m.z);
                    if (g == last && g.phase == Match.LIVE && g.t > .3f) hold(M.len(m.x - lx[i], m.z - lz[i]) < 1.3f, "jump of " + M.len(m.x - lx[i], m.z - lz[i]) + " at " + g.t);
                    lx[i] = m.x; lz[i] = m.z;
                }
                last = g;
                if (bad > 20) return;
            } else last = null;
        }
        System.out.println("pages " + java.util.Arrays.toString(pages) + ", next stop " + app.save.next());
    }
}
