package far.game;

import far.audio.Sound;
import far.desktop.DesktopGl;
import far.gfx.*;
import far.sim.*;
import java.nio.file.*;
import java.util.*;

/** Automatic checks. rules: every move, every pair of boots. touch: every story move finished by drawing on the screen. sound: levels of each effect. */
public final class Checks {
    static int bad;

    static void expect(boolean ok, String what) { if (!ok) { bad++; System.out.println("FAIL " + what); } }

    static final Platform NONE = new Platform() {
        public String load() { return null; }
        public void save(String s) { }
        public void tick(float s) { }
        public void exit() { }
        public void width(int n) { }
    };

    public static void main(String[] a) throws Exception {
        Moves m = new Moves(Files.readAllBytes(Paths.get("assets/moves.txt")));
        if (a[0].equals("rules")) rules(m); else if (a[0].equals("touch")) touch(m, Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), Integer.parseInt(a[4])); else sound();
        System.out.println(bad == 0 ? a[0] + ": all passed" : a[0] + ": " + bad + " failed");
        System.exit(bad == 0 ? 0 : 1);
    }

    static void rules(Moves m) {
        int n = 0, worse = 0, none = 0;
        for (int l = 0; l < 80; l++) {
            expect(m.story[l] != null, "move " + l + " exists");
            if (m.story[l] == null) continue;
            expect(m.story[l].length == (l % 10 == 9 ? 3 : 1), "move " + l + " has its parts");
            for (Move q : m.story[l]) { n++; whole(q, "move " + l); for (Gear.Shoe s : Gear.SHOES) if (Moves.play(q, q.way, s.boots).result != Field.GOAL) worse++; }
        }
        for (int t = 0; t < 3; t++) { expect(m.extra[t].size() >= 35, "tier " + t + " has " + m.extra[t].size()); for (Move q : m.extra[t]) { n++; whole(q, "extra " + t); if (App.mirror(q) == null) none++; } }
        System.out.println(n + " moves; " + none + " with no mirror image; stored ways that change with better boots: " + worse + " of " + 96 * Gear.SHOES.length);
        // Odd touches must always end, and end the same way twice.
        Random r = new Random(1);
        int[] ends = new int[7];
        for (int i = 0; i < 20000; i++) {
            Move q = m.story[r.nextInt(80)][0];
            Kick k = new Kick(r.nextFloat() * 58 - 29, r.nextFloat() * 3, r.nextFloat() * 45, r.nextFloat() * 20 - 10, r.nextBoolean(), r.nextInt(3) == 0).snap();
            Field x = Moves.play(q, new Kick[]{k}, Boots.PLAIN), y = Moves.play(q, new Kick[]{Kick.parse(k.toString())}, Boots.PLAIN);
            ends[x.result]++;
            expect(x.result == y.result && x.ballX == y.ballX && x.ballZ == y.ballZ, "same touch, same end: " + k);
            for (Man b : x.men) expect(!Float.isNaN(b.x) && Math.abs(b.x) < 45 && b.z > -8 && b.z < 62, "player stays near the pitch: " + k + " " + b.x + "," + b.z);
        }
        System.out.println("random touches: goal " + ends[1] + ", saved " + ends[2] + ", cut out " + ends[3] + ", out " + ends[4] + ", received " + ends[5] + ", loose " + ends[6]);
        for (int i = 0; i < Gear.KITS.length; i++) expect(Gear.earned(Gear.KITS[i].at) != null || i == 0, "kit " + i);
    }

    static void whole(Move q, String what) {
        Field f = Moves.play(q, q.way, Boots.PLAIN);
        expect(f.result == Field.GOAL, what + " can be finished the stored way");
    }

    /** Finds, by trying, the finger path whose touch matches the wanted one, then lets go. */
    static float[] draw(Play p, Kick k, Camera c, boolean go) {
        float[] s = c.project(p.f.ballX, p.f.ballY, p.f.ballZ);
        float bx = s[0], by = s[1];
        s = c.project(k.tx, k.shot ? k.ty : 0, k.shot ? 0 : k.tz);
        float ex = s[0], ey = s[1], dx = ex - bx, dy = ey - by, len = (float) Math.hypot(dx, dy), fx = c.w * 0.5f, fy = c.h * 0.8f, bow = 0, lastBow = 0, lastBend = 0;
        for (int tries = 0; tries < 24; tries++) {
            p.cancel();
            p.lift = k.lift;
            p.down(0, fx, fy);
            for (int i = 1; i <= 30; i++) { float u = i / 30f, q = 4 * u * (1 - u) * bow; p.move(0, fx + dx * u - dy / len * q, fy + dy * u + dx / len * q); }
            if (p.kick == null) System.out.printf("no kick: %.0f %.0f to %.0f %.0f bow %.0f ball %.1f %.1f holder %d cam %.1f %.1f %.1f yaw %.2f %.2f%n", bx, by, ex, ey, bow, p.f.ballX, p.f.ballZ, p.f.holder, c.x, c.y, c.z, c.yaw, c.pitch);
            if (p.kick == null) return new float[]{99, 99};
            float got = p.kick.bend, miss = k.bend - got;
            if (Math.abs(miss) < 0.06f) break;
            float next = tries == 0 || Math.abs(got - lastBend) < 0.02f ? bow + Math.signum(miss) * len * 0.05f : bow + miss * (bow - lastBow) / (got - lastBend);
            lastBow = bow; lastBend = got;
            bow = next;
        }
        float[] o = {(float) Math.hypot(p.kick.tx - k.tx, k.shot ? p.kick.ty - k.ty : p.kick.tz - k.tz), Math.abs(p.kick.bend - k.bend)};
        if (go) p.up(0, fx + dx, fy + dy);
        return o;
    }

    /** Draws the first touch of the stored way and keeps the finger down. */
    public static void hold(App a) { Play p = a.play; draw(p, p.parts[p.part].way[Math.min(p.undoDepth(), p.parts[p.part].way.length - 1)], a.world.cam, false); }

    /** Plays the rest of the stored way in the running app; for pictures. */
    public static void finish(App a, Runnable frame) {
        Play p = a.play;
        int part = -1, at = 0;
        for (int f = 0; f < 6000 && p.state != Play.DONE && p.state != Play.LOST; f++) {
            frame.run();
            if (part != p.part) { part = p.part; at = 0; }
            if (p.state == Play.AIM && p.t > 0.9f && at < p.parts[part].way.length) draw(p, p.parts[part].way[at++], a.world.cam, true);
        }
    }

    static void touch(Moves m, int w, int h, int from, int to) throws Exception {
        DesktopGl gl = new DesktopGl(w, h);
        gl.skip = true;
        World o = new World(gl, new Shaders(gl), new Ui.Font(Files.readAllBytes(Paths.get("assets/font.bin"))));
        o.cam.size(w, h);
        Play p = new Play(o, new Sound(), NONE, new Save(NONE));
        float worstAim = 0, worstBend = 0;
        int seen = 0, hidden = 0;
        Island[] is = new Island[8];
        for (int i = 0; i < 8; i++) is[i] = new Island(i);
        boolean second = false;
        for (int l = from; l < to; l++) {
            p.start(l, m.story[l], is[l / 10], null);
            // A move with a narrow way through has to work at least with its hint.
            if (second) p.hint = true;
            int part = -1, at = 0;
            for (int f = 0; f < 60 * 90 && p.state != Play.DONE && p.state != Play.LOST; f++) {
                p.frame(1 / 60f);
                if (part != p.part) { part = p.part; at = 0; }
                if (p.state == Play.AIM && p.t > 0.9f && at < p.parts[part].way.length) {
                    Kick k = p.parts[part].way[at++];
                    float[] s = o.cam.project(p.f.ballX, 0, p.f.ballZ);
                    seen++;
                    if (s[0] < 0 || s[0] > w || s[1] < 0 || s[1] > h) { hidden++; System.out.println("ball off screen in " + l); }
                    for (int g = -1; g < 2; g += 2) { s = o.cam.project(g * 3.7f, 1, 0); if (s[0] < 2 || s[0] > w - 2 || s[1] < h * 0.07f) { hidden++; System.out.printf("goal off screen in %d touch %d: %.0f %.0f%n", l, at, s[0], s[1]); } }
                    s = o.cam.project(k.tx, k.shot ? k.ty : 0, k.shot ? 0 : k.tz);
                    if (s[0] < 4 || s[0] > w - 4 || s[1] < h * 0.09f || s[1] > h) { hidden++; System.out.printf("target off screen in %d touch %d: %.0f %.0f%n", l, at, s[0], s[1]); }
                    if (System.getProperty("say") != null) System.out.printf("ball %.1f %.1f holder %d cam %.1f %.1f %.1f yaw %.2f %.2f aims %.2f%n", p.f.ballX, p.f.ballZ, p.f.holder, o.cam.x, o.cam.y, o.cam.z, o.cam.yaw, o.cam.pitch, p.t);
                    float[] e = draw(p, k, o.cam, true);
                    if (e[0] > 0.3f || e[1] > 0.25f) System.out.println("poor match in " + l + " touch " + at + ": wanted " + k + " from " + p.undoFrom() + " got " + p.lastKick());
                    worstAim = Math.max(worstAim, e[0]); worstBend = Math.max(worstBend, e[1]);
                }
            }
            if (p.state != Play.DONE && !second) { second = true; System.out.println("trying " + l + " with its hint"); l--; continue; }
            second = false;
            expect(p.state == Play.DONE, "move " + l + " finished by touch (ended in state " + p.state + ", result " + p.f.result + ", part " + part + " touch " + at + ")");
            if (p.state != Play.DONE) continue;
            String rec = p.record();
            p.start(l, m.story[l], is[l / 10], rec);
            for (int f = 0; f < 60 * 90 && p.state != Play.DONE && p.state != Play.LOST; f++) p.frame(1 / 60f);
            expect(p.state == Play.DONE, "move " + l + " plays back");
        }
        System.out.printf("%d touches; worst aim error %.2f m, worst bend error %.2f m; %d targets out of view%n", seen, worstAim, worstBend, hidden);
        expect(hidden == 0, "everything needed is in view");
    }

    static void sound() throws Exception {
        String[] n = {"kick", "shot", "touch", "bounce", "post", "net", "save", "cheer", "sigh", "whistle", "tap", "goal", "stamp", "rewind", "page"};
        for (int i = 0; i < Sound.COUNT; i++) {
            Sound s = new Sound();
            for (int k = 0; k < Sound.FILES.length; k++) s.recording(k, Files.readAllBytes(Paths.get("assets/sounds/" + Sound.FILES[k] + ".wav")));
            s.music = s.ambience = 0;
            short[] b = new short[960];
            for (int k = 0; k < 60; k++) s.render(b, 480);
            s.play(i, 0.7f, 0, 1);
            int peak = 0, first = -1, at0 = 0;
            double e = 0;
            for (int k = 0; k < 100; k++) { s.render(b, 480); for (short q : b) { if (first < 0 && Math.abs(q) > 500) first = at0 / 2; at0++; peak = Math.max(peak, Math.abs(q)); e += q * q; } }
            System.out.printf("%-8s peak %.2f loudness %.3f starts after %d ms%n", n[i], peak / 32767.0, Math.sqrt(e / 96000) / 32767, first / 48);
            expect(first < 48 * (i == Sound.CHEER || i == Sound.SIGH ? 150 : 25), n[i] + " starts at once");
            expect(peak > 1200 && peak < 32000, n[i] + " is audible and does not clip");
        }
    }
}
