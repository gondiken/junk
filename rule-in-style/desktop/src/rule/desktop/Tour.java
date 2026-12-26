package rule.desktop;

import rule.audio.Sound;
import rule.game.App;
import rule.game.Table;
import rule.sim.Mind;
import rule.sim.World;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Runs the real game and takes pictures: Tour out.png WIDTH HEIGHT SCALE [save=TEXT] words...
 * wait SECONDS, tap X Y, tile X Y, press NAME, drag X Y X Y, auto TURNS (a computer plays for you), acts (it plays, but does not end the turn), end (until the carpet is finished), shot, map.
 */
public final class Tour {
    static App app;
    private static int foe;
    static DesktopGl gl;
    static final float DT = 1 / 60f;

    static void open(int w, int h, String saved) {
        gl = new DesktopGl(w, h);
        app = new App(new Box(saved), new Sound());
        app.insets(h > w * 2 ? 90 : 40, 30);
        app.created(gl, w, h);
    }

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        float k = Float.parseFloat(a[3]);
        String saved = null;
        int i = 4;
        if (a[i].startsWith("save=")) saved = a[i++].substring(5).replace('/', '\n');
        open(w, h, saved);
        if (a[i].equals("live")) {
            // Commands come line by line; after each line one picture is written.
            java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));
            for (String l = in.readLine(); l != null; l = in.readLine()) {
                try { go(l.trim().split(" "), 0, new ArrayList<BufferedImage>()); } catch (Exception e) { System.out.println(e); }
                run(0.05f);
                List<BufferedImage> one = new ArrayList<BufferedImage>();
                one.add(gl.image());
                save(one, a[0], w, h, k);
                Table t = app.table;
                System.out.println("done " + l + (t == null ? "" : " | turn " + t.w.turn + " threads " + t.w.p[0].threads + " stars " + t.w.p[0].stars + " phase " + t.phase + " page " + t.page));
            }
            return;
        }
        List<BufferedImage> shots = new ArrayList<BufferedImage>();
        try { go(a, i, shots); } catch (Exception e) { e.printStackTrace(); run(0.02f); shots.add(gl.image()); }
        if (!shots.isEmpty()) save(shots, a[0], w, h, k);
    }

    static void go(String[] a, int i, List<BufferedImage> shots) throws Exception {
        for (; i < a.length; i++) {
            String c = a[i];
            Table t = app.table;
            if (c.equals("wait")) run(f(a[++i]));
            else if (c.equals("tap")) tap(f(a[++i]), f(a[++i]));
            else if (c.equals("tile")) { ready(); float[] p = app.tileAt(Integer.parseInt(a[++i]) + Integer.parseInt(a[++i]) * t.w.w); tap(p[0], p[1]); }
            else if (c.equals("press")) press(a[++i]);
            else if (c.equals("clear")) clear(t);
            else if (c.equals("hits")) { for (rule.game.Ui.Hit q : app.ui().hits) System.out.print(q.id + " "); System.out.println(); }
            else if (c.equals("faults")) { for (String q : app.ui().faults()) System.out.println("FIT " + q); }
            else if (c.equals("open")) { app.open(Integer.parseInt(a[++i])); run(0.1f); }
            else if (c.equals("begin")) { app.jump(Integer.parseInt(a[++i]) - 1); run(0.5f); }
            else if (c.equals("drag")) { float x = f(a[++i]), y = f(a[++i]), x1 = f(a[++i]), y1 = f(a[++i]); app.touch(App.DOWN, 0, x, y); for (int n = 1; n <= 20; n++) { app.touch(App.MOVE, 0, x + (x1 - x) * n / 20, y + (y1 - y) * n / 20); app.frame(DT); } app.touch(App.UP, 0, x1, y1); run(0.05f); }
            else if (c.equals("auto")) for (int n = Integer.parseInt(a[++i]); n > 0 && t.w.winner < 0; n--) { ready(); t.robot(me(t), true); ready(); }
            else if (c.equals("cat")) follow(t, Integer.parseInt(a[++i]));
            else if (c.equals("pace")) pace(Integer.parseInt(a[++i]));
            else if (c.equals("ends")) for (int n = Integer.parseInt(a[++i]); n > 0 && app.button("end") != null; n--) press("end", 4);
            else if (c.equals("state")) System.out.println("  header: " + t.lesson.state() + " | threads " + t.w.p[0].threads + " turn " + t.w.turn + " towns " + t.w.count(0));
            else if (c.equals("town")) { ready(); float[] p = app.tileAt(t.w.towns.get(t.w.capital(0)).at); tap(p[0], p[1]); run(1); if (t.soldier >= 0) { p = app.tileAt(t.w.towns.get(t.w.capital(0)).at); tap(p[0], p[1]); run(0.3f); } }
            else if (c.equals("fight")) fight(t);
            else if (c.equals("march")) {
                // Until somebody can walk up to an enemy and strike; that enemy is then tapped by the word "strikeit".
                search:
                for (int n = 0; n < 60 && t.w.winner < 0; n++) {
                    ready(); t.press("clear");
                    while (t.w.p[0].gifts.size() + t.w.p[0].ages.size() + t.w.p[0].offers.size() > 0) t.robotSteps(me(t), 1);
                    for (World.Unit u : new ArrayList<World.Unit>(t.w.units)) if (u.owner == 0) { t.choose(u); if (t.from != null && !t.from.isEmpty()) { foe = t.w.byId(t.from.keySet().iterator().next()).at; break search; } }
                    t.robot(me(t), true);
                }
                run(1.5f);
            }
            else if (c.equals("strikeit")) { t.tap(foe); }
            else if (c.equals("hurt")) { for (int n = 0; n < 60 && t.w.winner < 0; n++) { ready(); if (t.told() > 0) break; t.robot(me(t), true); } while (t.w.p[0].gifts.size() + t.w.p[0].ages.size() + t.w.p[0].offers.size() > 0) t.robotSteps(me(t), 1); run(9); }
            else if (c.equals("acts")) { ready(); t.robot(me(t), false); run(1); }
            else if (c.equals("end")) { for (int n = 0; n < 60 && t.w.winner < 0; n++) { ready(); if (t.w.winner < 0) t.robot(me(t), true); } for (int n = 0; n < 1200 && t.phase != Table.OVER; n++) { gl.skip = true; app.frame(DT); } run(2); }
            else if (c.equals("shot")) { run(0.05f); shots.add(gl.image()); }
            else if (c.equals("map")) { for (int y = 0; y < t.w.h; y++) { StringBuilder b = new StringBuilder(); for (int x = 0; x < t.w.w; x++) { int q = y * t.w.w + x; b.append(".TM~".charAt(t.w.land[q])).append(t.w.townAt(q) >= 0 ? "@" : t.w.unit(q) != null ? "u" : t.w.item[q] > 0 ? Integer.toHexString(t.w.item[q]) : " ").append(' '); } System.out.println(b); } }
            else throw new Exception("What is " + c);
        }
    }
    static void save(List<BufferedImage> shots, String name, int w, int h, float k) throws Exception {
        int sw = Math.round(w * k), sh = Math.round(h * k);
        BufferedImage o = new BufferedImage(sw * shots.size(), sh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for (int n = 0; n < shots.size(); n++) g.drawImage(shots.get(n), n * sw, 0, sw, sh, null);
        ImageIO.write(o, "png", new File(name));
    }
    /** Plays by doing only what the cat says, with real presses, for a number of turns. */
    static final java.util.TreeSet<String> spoken = new java.util.TreeSet<String>();
    static void follow(Table t, int turns) throws Exception {
        int stop = t.w.turn + turns;
        for (int n = 0; n < 60 * turns && t.w.turn < stop && t.w.winner < 0; n++) {
            ready(); if (!t.w.p[0].gifts.isEmpty()) run(0.8f);
            if (t.phase == Table.OVER || t.w.turn >= stop) return;
            if (t.page == Table.GIFT) { press("gift" + t.w.gifts(0, t.w.p[0].gifts.get(0)[1])[0], 0.3f); continue; }
            if (t.page == Table.WAY) { press("way0", 0.3f); continue; }
            if (t.page == Table.OFFER) { press("yes", 0.3f); continue; }
            if (t.page != Table.NONE) { press("close", 0.1f); continue; }
            press("cat", 0.1f);
            String before = t.write(), said = t.cat;
            if (said == null) { run(0.5f); continue; }
            if (said.contains("End")) { press("end", 0.1f); continue; }
            if (t.page == Table.BOOK) press("study", 0.1f);
            else if (said.contains("Found town")) press("found", 0.3f);
            else if (t.aim >= 0) press("strike", 0.3f);
            else if (t.soldier >= 0 && t.point >= 0) { run(0.6f); float[] p = app.tileAt(t.point); tap(p[0], p[1]); run(0.3f); }
            else { spoken.add(said); press("weave", 0.1f); }
            if (before.equals(t.write()) && t.phase == Table.PLAY) System.out.println("Nothing happened: turn " + t.w.turn + " cat \"" + said + "\" soldier " + t.soldier + " point " + t.point + " tile " + t.tile + " kind " + t.kind);
        }
    }
    /** How long the game itself needs for a picture, without the painting. */
    static void pace(int turns) {
        Table t = app.table;
        ArrayList<Float> l = new ArrayList<Float>();
        gl.skip = true;
        for (int n = 0; n < turns && t.w.winner < 0; n++) {
            t.robot(me(t), true);
            int f = 0;
            for (; f < 3600 && !t.mine() && t.w.winner < 0; f++) { long t0 = System.nanoTime(); app.frame(DT); l.add((System.nanoTime() - t0) / 1e6f); }
            System.out.printf("%.1f ", f / 60f);
        }
        System.out.println("seconds between turns");
        gl.skip = false;
        java.util.Collections.sort(l);
        System.out.printf("%d pictures: half under %.1f ms, 90%% under %.1f, 99%% under %.1f, worst %.1f%n", l.size(), l.get(l.size() / 2), l.get(l.size() * 9 / 10), l.get(l.size() * 99 / 100), l.get(l.size() - 1));
    }
    /** Lets the computer play until one of the person's soldiers can strike, and aims. */
    static void fight(Table t) throws Exception {
        for (int n = 0; n < 60 && t.w.winner < 0; n++) {
            ready();
            Mind m = me(t);
            boolean on = true;
            while (on) {
            for (rule.sim.World.Unit u : t.w.units) if (u.owner == 0 && !u.acted) for (rule.sim.World.Unit v : t.w.units) if (v.owner != 0 && t.w.war(0, v.owner) && t.w.mayHit(u, v)) {
                float[] p = app.tileAt(u.at); tap(p[0], p[1]); run(0.8f);
                if (t.soldier != u.id) { p = app.tileAt(u.at); tap(p[0], p[1]); run(0.5f); }
                p = app.tileAt(v.at); tap(p[0], p[1]); run(0.6f);
                return;
            }
            on = m.step(t.w);
            }
            t.w.news.clear();
            t.robot(me(t), true);
        }
    }
    /** Takes the first of whatever is offered. */
    static void clear(Table t) throws Exception { ready(); run(0.5f); for (int n = 0; n < 40 && t.page != Table.NONE; n++) { press(t.page == Table.GIFT ? "gift" + t.w.gifts(0, t.w.p[0].gifts.get(0)[1])[0] : t.page == Table.WAY ? "way0" : t.page == Table.OFFER ? "yes" : "close", 0.5f); } }
    static Mind me(Table t) { return new Mind(0, Mind.even(), 1, 7 + t.w.turn); }
    static float f(String s) { return Float.parseFloat(s); }
    static void press(String b) throws Exception { press(b, 0.6f); }
    static void press(String b, float after) throws Exception { run(0.06f); float[] p = app.button(b); if (p == null) throw new Exception("no button " + b);
        tap(p[0], p[1]);
        run(after);
    }
    /** Waits until the person may act, or everything is over. */
    static void ready() { for (int n = 0; n < 3600 && !app.table.mine() && app.table.phase != Table.OVER; n++) { gl.skip = true; app.frame(DT); } run(0.3f); }
    /** Only the last frame before a picture is painted. */
    static void run(float secs) { int n = Math.max(1, Math.round(secs / DT)); for (int i = 0; i < n; i++) { gl.skip = i < n - 1; app.frame(DT); } gl.skip = false; }
    static void tap(float x, float y) { app.touch(App.DOWN, 0, x, y); run(DT); app.touch(App.UP, 0, x, y); run(0.05f); }
}
