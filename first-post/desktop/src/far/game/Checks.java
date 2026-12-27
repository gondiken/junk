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

    private static int taps;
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
        if (a[0].equals("rules")) rules(m, a.length > 2 ? Integer.parseInt(a[1]) : 0, a.length > 2 ? Integer.parseInt(a[2]) : 1); else if (a[0].equals("hand")) hand(m, Integer.parseInt(a[1]), Integer.parseInt(a[2])); else if (a[0].equals("touch")) touch(m, Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), Integer.parseInt(a[4])); else sound();
        System.out.println(bad == 0 ? a[0] + ": all passed" : a[0] + ": " + bad + " failed");
        System.exit(bad == 0 ? 0 : 1);
    }

    /** The whole of it, or one part of several that can run side by side. */
    static void rules(Moves m, int part, int of) {
        int n = 0, worse = 0, none = 0;
        if (part == 0) for (int l = 0; l < Moves.ALL; l++) {
            expect(m.story[l] != null, "move " + l + " exists");
            if (m.story[l] == null) continue;
            expect(m.story[l].length == (l % 10 == 9 ? 3 : 1), "move " + l + " has its parts");
            for (Move q : m.story[l]) { n++; whole(q, "move " + l); for (Gear.Shoe s : Gear.SHOES) if (Moves.play(q, q.way, s.boots).result != Field.GOAL) worse++; }
        }
        if (part == 0) for (int t = 0; t < 3; t++) { expect(m.extra[t].size() >= 35, "tier " + t + " has " + m.extra[t].size()); for (Move q : m.extra[t]) { n++; whole(q, "extra " + t + " number " + m.extra[t].indexOf(q)); if (App.mirror(q) == null) none++; } }
        System.out.println(n + " moves; " + none + " with no mirror image; stored ways that change with better boots: " + worse + " of " + Moves.ALL / 10 * 12 * Gear.SHOES.length);
        // Odd touches must always end, and end the same way twice.
        Random r = new Random(1);
        int[] ends = new int[8];
        for (int i = 0; i < 20000; i++) {
            Move q = m.story[r.nextInt(Moves.ALL)][0];
            Kick k = new Kick(r.nextFloat() * 58 - 29, r.nextFloat() * 3, r.nextFloat() * 45, r.nextFloat() * 20 - 10, r.nextBoolean(), r.nextInt(3) == 0).snap();
            if (i % of != part) continue;
            Field x = Moves.play(q, new Kick[]{k}, Boots.PLAIN), y = Moves.play(q, new Kick[]{Kick.parse(k.toString())}, Boots.PLAIN);
            ends[x.result]++;
            expect(x.result == y.result && x.ballX == y.ballX && x.ballZ == y.ballZ, "same touch, same end: " + k);
            // Whoever goes after a loose ball may be drawn far back.
            for (Man b : x.men) expect(!Float.isNaN(b.x) && Math.abs(b.x) < 45 && b.z > -8 && b.z < 97, "player stays near the pitch: " + k + " " + b.x + "," + b.z);
        }
        System.out.println("random touches: goal " + ends[1] + ", saved " + ends[2] + ", cut out " + ends[3] + ", out " + ends[4] + ", received " + ends[5] + ", loose " + ends[6] + ", offside " + ends[7]);
        for (int i = 0; i < Gear.KITS.length; i++) expect(Gear.earned(Gear.KITS[i].at) != null || i == 0, "kit " + i);
    }

    static void whole(Move q, String what) {
        Field f = Moves.play(q, q.way, Boots.PLAIN);
        expect(q.opens, what + " gets as far as something to decide");
        // The same on film, which is what is seen.
        Reel r = new Reel();
        r.open(q, Boots.PLAIN);
        for (Kick k : q.way) if (r.over < 0) r.strike(k);
        expect(r.over >= 0 && r.field.result == Field.GOAL, what + " is a goal on film as well");
        expect(f.result == Field.GOAL, what + " can be finished the stored way");
    }

    /** Finds, by trying, the finger path whose touch matches the wanted one, then lets go. */
    static float[] draw(Play p, Kick k, Camera c, boolean go) {
        float[] s = c.project(p.ballX(), p.pre.ballY, p.ballZ());
        float bx = s[0], by = s[1];
        s = c.project(k.tx, k.shot ? k.ty : 0, k.shot ? 0 : k.tz);
        float ex = s[0], ey = s[1], dx = ex - bx, dy = ey - by, len = (float) Math.hypot(dx, dy), fx = bx, fy = by, bow = 0, lastBow = 0, lastBend = 0;
        for (int tries = 0; tries < 24; tries++) {
            p.cancel();
            p.down(0, fx, fy);
            for (int i = 1; i <= 30; i++) { float u = i / 30f, q = 4 * u * (1 - u) * bow; p.move(0, fx + dx * u - dy / len * q, fy + dy * u + dx / len * q); }
            p.shape();
            if (p.kick == null) System.out.printf("no kick: %.0f %.0f to %.0f %.0f bow %.0f ball %.1f %.1f holder %d cam %.1f %.1f %.1f yaw %.2f %.2f%n", bx, by, ex, ey, bow, p.ballX(), p.ballZ(), p.f.holder, c.x, c.y, c.z, c.yaw, c.pitch);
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

    /** Plays the ball to a place on the pitch, or at the goal with a height, whoever is there. */
    public static void kick(App app, float x, float z, boolean shot) { app.play.play(new Kick(x, shot ? z : 0, shot ? 0 : z, 0, false, shot).snap()); }

    /** Straight to a story move, or for level -1 to free play. */
    public static void level(App app, int l) { app.save.put("met" + l / 10, 1); app.startLevel(l, null); }

    /** Draws the first touch of the stored way and keeps the finger down. */
    public static void hold(App a) { Play p = a.play; draw(p, p.parts[p.part].way[Math.min(p.touches(), p.parts[p.part].way.length - 1)], a.world.cam, false); }

    /** Somebody's quick idea of what to do next, a second and a half after being asked: a ball to a team-mate, more or less ahead of them, or a shot from near. */
    public static void guess(App a, java.util.Random r) {
        Play p = a.play;
        if (p.state != Play.AIM || p.t < 1.2f) return;
        if (r == null) { p.play(p.parts[p.part].way[Math.min(p.touches(), p.parts[p.part].way.length - 1)]); return; }
        Field f = p.pre;
        if (Math.hypot(f.ballX, f.ballZ) < 24 && r.nextInt(5) < 3) { p.play(new Kick(r.nextFloat() * 6 - 3, 0.2f + r.nextFloat() * 1.8f, 0, 0, false, true).snap()); return; }
        for (int tries = 0; tries < 30; tries++) {
            Man m = f.men[r.nextInt(f.men.length)];
            if (!m.ours || m == f.men[f.holder]) continue;
            float lead = r.nextFloat() * 1.3f;
            p.play(new Kick(m.x + m.vx * lead, 0, Math.max(1, m.z + m.vz * lead - r.nextFloat() * 2), 0, r.nextInt(3) == 0, false).snap());
            return;
        }
        p.play(new Kick(0, 1, 0, 0, false, true).snap());
    }

    /** Where the ball, and a place on the pitch, are on the screen. */
    public static float[] ball(App a) { Play p = a.play; return a.world.cam.project(p.ballX(), p.pre.ballY, p.ballZ()); }
    public static boolean aiming(App a) { return a.play.state == Play.AIM; }
    public static float[] spot(App a, float x, float z) { return a.world.cam.project(x, 0, z); }

    /** A pass that finds a team-mate with a flag, to see what the linesman makes of it; for pictures. */
    public static void stray(App a) {
        Play p = a.play;
        for (int i = p.f.men.length - 1; i >= 0; i--) if (p.pre.offside(i)) for (int k = 0; k < 60; k++) {
            Kick q = new Kick(p.at(i, 0) + k % 5 - 2, 0, p.at(i, 1) + k / 5 % 4 - 2, k / 20 * 1.5f - 1.5f, k % 2 == 0, false).snap();
            Field f = p.f.ready();
            f.choose(q);
            if (f.judge(q) == Field.OFFSIDE) { p.play(q); return; }
        }
        System.out.println("no pass finds anybody offside");
    }

    /** Plays the rest of the stored way in the running app, or so many touches of it; for pictures. */
    public static void finish(App a, int touches, Runnable frame) {
        Play p = a.play;
        int part = -1, at = 0;
        for (int f = 0; f < 6000 && p.state != Play.DONE && p.state != Play.LOST && !(p.state == Play.AIM && p.t > 1.5f && at >= touches); f++) {
            frame.run();
            if (part != p.part) { part = p.part; at = 0; }
            if (p.state == Play.AIM && p.t > 0.9f && at < touches && at < p.parts[part].way.length) draw(p, p.parts[part].way[at++], a.world.cam, true);
        }
    }

    /** How near the edge of the picture the ball has been: 0 the middle, 1 the edge; in play and in replays. */
    private static final float[] edge = new float[2], swing = new float[2];
    private static final int[] frames = new int[2], wide = new int[2];
    private static float yaw, pitch, eyeX, eyeZ;

    private static void watch(Play p, Camera c, int kind) {
        if (p.state == Play.AIM || p.state == Play.DONE || p.state == Play.LOST || p.partying()) { yaw = 99; return; }
        float[] s = c.project(p.shown(0), p.shown(1), p.shown(2));
        float e = s[2] < 0.3f ? 9 : Math.max(Math.abs(s[0] / c.w * 2 - 1), Math.abs(s[1] / c.h * 2 - 1));
        frames[kind]++;
        if (e > 0.85f) { wide[kind]++; if (System.getProperty("say") != null) System.out.printf("edge %.2f kind %d state %d ball %.1f %.1f %.1f cam %.1f %.1f %.1f yaw %.2f%n", e, kind, p.state, p.shown(0), p.shown(1), p.shown(2), c.x, c.y, c.z, c.yaw); }
        edge[kind] = Math.max(edge[kind], e);
        // Cuts aside, how fast the view turns.
        float v = Math.max(Math.abs(c.yaw - yaw), Math.abs(c.pitch - pitch)) * 60;
        boolean cut = yaw == 99 || Math.hypot(c.x - eyeX, c.z - eyeZ) > 1;
        if (!cut) swing[kind] = Math.max(swing[kind], v);
        if (!cut && v > 5 && System.getProperty("say") != null) System.out.printf("swing %.1f kind %d state %d ball %.1f %.1f %.1f cam %.1f %.1f %.1f yaw %.2f pitch %.2f was %.2f %.2f%n", v, kind, p.state, p.shown(0), p.shown(1), p.shown(2), c.x, c.y, c.z, c.yaw, c.pitch, yaw, pitch);
        yaw = c.yaw; pitch = c.pitch; eyeX = c.x; eyeZ = c.z;
    }

    /** The offside line, and who has a flag, against where everybody is seen to stand while the pass is drawn. */
    private static void aside(Play p, int l, int touch) {
        float a = 1e9f, b = 1e9f;
        for (int i = 0; i < p.f.men.length; i++) if (!p.f.men[i].ours) { float z = p.at(i, 1); if (z < a) { b = a; a = z; } else if (z < b) b = z; }
        // A ball still rolling may carry the line on a little.
        float line = Math.min(47, b), ball = p.shown(2);
        expect(p.pre.level <= Math.min(line, ball) + 0.25f && (p.pre.level > line - 0.25f || p.pre.level > Math.min(ball, p.ballZ()) - 0.25f), "the offside line fits the picture: move " + l + " touch " + touch + " line " + p.pre.level + " rival " + line + " ball " + ball);
        for (int i = 0; i < p.f.men.length; i++) if (p.f.men[i].ours && i != p.f.holder) {
            boolean out = p.at(i, 1) < p.pre.level - 0.30f;
            if (out && System.getProperty("aside") != null) System.out.printf("ASIDE level %d touch %d man %d by %.1f line %.1f ball %.1f,%.1f%n", l, touch, i, p.pre.level - p.at(i, 1), p.pre.level, p.ballX(), p.ballZ());
            expect(out == p.pre.offside(i) || Math.abs(p.at(i, 1) - p.pre.level + 0.30f) < 0.25f, "whoever has a flag is seen beyond the line: move " + l + " touch " + touch + " man " + i + " by " + (p.pre.level - p.at(i, 1)));
        }
    }

    /** Puts the camera at a place, turned and tilted; for pictures. */
    public static void look(App a, float[] q) { a.play.look(q[1], q[5], q[2], q[3], q[4]); }

    /** As if the first moves had been finished, then the menu with a number (App.ROUTE, App.BAG and so on). */
    public static void stamps(App a, int n, int screen) {
        for (int l = 0; l < n; l++) {
            StringBuilder b = new StringBuilder();
            for (Move m : a.moves.story[l]) { if (b.length() > 0) b.append('/'); for (int i = 0; i < m.way.length; i++) b.append(i > 0 ? " " : "").append(m.way[i]); }
            a.save.text("move" + l, b.toString());
            if (l % 10 == 0) a.save.put("met" + l / 10, 1);
        }
        a.island = Math.min(Island.N - 1, n / 10);
        a.world.island(a.islands[a.island]);
        a.screen = screen;
    }

    static void touch(Moves m, int w, int h, int from, int to) throws Exception {
        DesktopGl gl = new DesktopGl(w, h);
        gl.skip = true;
        World o = new World(gl, new Shaders(gl), new Ui.Font(Files.readAllBytes(Paths.get("assets/font.bin"))));
        o.cam.size(w, h);
        Play p = new Play(o, new Sound(), NONE, new Save(NONE));
        float worstAim = 0, worstBend = 0;
        int seen = 0, hidden = 0, asked = 0;
        Island[] is = new Island[Island.N];
        for (int i = 0; i < Island.N; i++) is[i] = new Island(i);
        boolean second = false;
        for (int l = from; l < to; l++) {
            p.start(l, m.story[l], is[l / 10], null);
            // A move with a narrow way through has to work at least with its hint.
            if (second) p.hint = true;
            int part = -1, at = 0;
            for (int f = 0; f < 60 * 90 && p.state != Play.DONE && p.state != Play.LOST; f++) {
                p.frame(1 / 60f);
                watch(p, o.cam, 0);
                if (part != p.part) { part = p.part; at = 0; }
                if (p.state == Play.AIM && p.t > 0.9f && at < p.parts[part].way.length) {
                    Kick k = p.parts[part].way[at++];
                    float[] s = o.cam.project(p.ballX(), 0, p.ballZ());
                    if (System.getProperty("frame") != null) System.out.printf("FRAME level %d part %d touch %d ball %.0f%% %.0f%% away %.1f at %.0f,%.0f to %.0f,%.0f%n", l, part, at, 100 * s[0] / w, 100 * s[1] / h, s[2], p.ballX(), p.ballZ(), k.tx, k.shot ? 0f : k.tz);
                    seen++;
                    aside(p, l, at);
                    if (s[0] < 0 || s[0] > w || s[1] < 0 || s[1] > h) { hidden++; System.out.printf("ball off screen in %d: %.0f %.0f%n", l, s[0], s[1]); }
                    // Nobody shoots from afar, so the goal only has to be there for a shot; and whoever is out of the picture has a mark on its edge.
                    if (!k.shot) {
                        s = o.cam.project(k.tx, 0, k.tz);
                        if (s[0] < 4 || s[0] > w - 4 || s[1] < h * 0.09f || s[1] > h) {
                            int who = -1;
                            for (int i = 0; i < p.pre.men.length; i++) if (p.pre.men[i].ours && i != p.f.holder && (who < 0 || Math.hypot(p.pre.men[i].x - k.tx, p.pre.men[i].z - k.tz) < Math.hypot(p.pre.men[who].x - k.tx, p.pre.men[who].z - k.tz))) who = i;
                            p.visit(who); asked++;
                            for (int i = 0; i < 90; i++) p.frame(1 / 60f);
                        }
                    }
                    // A loose ball won back somewhere else: the stored way ends there, and the view knows nothing of it any more.
                    int before = hidden;
                    if (k.shot) for (int g = -1; g < 2; g += 2) { s = o.cam.project(g * 3.7f, 1, 0); if (s[0] < 2 || s[0] > w - 2 || s[1] < h * 0.07f) { hidden++; System.out.printf("goal off screen in %d touch %d: %.0f %.0f%n", l, at, s[0], s[1]); } }
                    s = o.cam.project(k.tx, k.shot ? k.ty : 0, k.shot ? 0 : k.tz);
                    if (s[0] < 4 || s[0] > w - 4 || s[1] < h * 0.09f || s[1] > h) { hidden++; System.out.printf("target off screen in %d touch %d: %.0f %.0f%n", l, at, s[0], s[1]); }
                    if (p.f.astray) hidden = before;
                    if (System.getProperty("say") != null) System.out.printf("ball %.1f %.1f holder %d cam %.1f %.1f %.1f yaw %.2f %.2f aims %.2f%n", p.ballX(), p.ballZ(), p.f.holder, o.cam.x, o.cam.y, o.cam.z, o.cam.yaw, o.cam.pitch, p.t);
                    float[] e = draw(p, k, o.cam, true);
                    if (e[0] > 0.3f || e[1] > 0.25f) System.out.println("poor match in " + l + " touch " + at + ": wanted " + k + " from " + p.ballX() + "," + p.ballZ() + " got " + p.lastKick());
                    worstAim = Math.max(worstAim, e[0]); worstBend = Math.max(worstBend, e[1]);
                }
            }
            if (p.state != Play.DONE && !second) { second = true; System.out.println("trying " + l + " with its hint"); l--; continue; }
            second = false;
            expect(p.state == Play.DONE, "move " + l + " finished by touch (ended in state " + p.state + ", result " + p.f.result + ", part " + part + " touch " + at + ")");
            if (p.state != Play.DONE) continue;
            String rec = p.record();
            p.start(l, m.story[l], is[l / 10], rec);
            for (int f = 0; f < 60 * 90 && p.state != Play.DONE && p.state != Play.LOST; f++) { p.frame(1 / 60f); watch(p, o.cam, 1); }
            expect(p.state == Play.DONE, "move " + l + " plays back");
        }
        System.out.printf("%d touches; worst aim error %.2f m, worst bend error %.2f m; %d targets out of view, %d after a press on the edge%n", seen, worstAim, worstBend, hidden, asked);
        expect(hidden == 0, "everything needed is in view");
        for (int i = 0; i < 2; i++) { System.out.printf("%s: ball at most %.2f of the way to the edge, past 0.85 in %d of %d frames; fastest turn %.1f a second%n", i == 0 ? "live" : "replay", edge[i], wide[i], frames[i], swing[i]); expect(edge[i] < 0.95f, "the camera keeps up with the ball"); expect(swing[i] < 5.5f, "the camera never spins round"); }
    }

    /** A real finger: it lands beside the ball, shakes, sends uneven samples, rolls as it lifts, and sometimes brings a friend. */
    static void hand(Moves m, int w, int h) throws Exception {
        DesktopGl gl = new DesktopGl(w, h);
        gl.skip = true;
        World o = new World(gl, new Shaders(gl), new Ui.Font(Files.readAllBytes(Paths.get("assets/font.bin"))));
        o.cam.size(w, h);
        Play p = new Play(o, new Sound(), NONE, new Save(NONE));
        Island is = new Island(0);
        Random r = new Random(5);
        float span = Math.min(w, h * 0.6f), worst = 0;
        float swayed = 0;
        int hard = 0, drawn = 0, struck = 0, flown = 0, shots = 0;
        for (int go = 0; go < 160; go++) {
            int l = r.nextInt(Moves.ALL);
            Move q = m.story[l][0];
            p.start(l, new Move[]{q}, is, null);
            while (p.state != Play.AIM) p.frame(1 / 60f);
            for (int i = 0; i < r.nextInt(70); i++) p.frame(1 / 60f);
            float[] b = o.cam.project(p.ballX(), 0, p.ballZ());
            double a = r.nextDouble() * 6.28, d = r.nextDouble() * 0.12 * span;
            float x0 = b[0] + (float) (Math.cos(a) * d), y0 = b[1] + (float) (Math.sin(a) * d);
            // Now and then the view is pinched closer first.
            if (go % 4 == 3) {
                for (int i = 0; i < 60; i++) p.frame(1 / 60f);
                float cx = w * 0.5f, cy = h * 0.93f;
                p.down(1, cx, cy); p.down(2, cx + 40, cy - 60);
                float high = o.cam.y;
                for (int i = 0; i < 20; i++) { p.move(1, cx - i * 3, cy); p.move(2, cx + 40 + i * 4, cy - 60 - i * 5); p.frame(1 / 60f); }
                p.up(2, cx + 120, cy - 160); p.up(1, cx - 60, cy);
                expect(o.cam.y < high * 0.95f, "spreading two fingers comes closer: " + high + " to " + o.cam.y);
                // Two fingers side by side take the pitch along: the ball goes with them, and neither height nor direction changes much.
                b = o.cam.project(p.ballX(), 0, p.ballZ());
                high = o.cam.y;
                float from = b[0], turned = o.cam.yaw;
                p.down(1, cx - 60, h * 0.7f); p.down(2, cx + 60, h * 0.7f);
                for (int i = 1; i <= 20; i++) { p.move(1, cx - 60 + i * 3, h * 0.7f); p.move(2, cx + 60 + i * 3, h * 0.7f); p.frame(1 / 60f); }
                p.up(2, cx + 120, h * 0.7f); p.up(1, cx, h * 0.7f);
                float gone = o.cam.project(p.ballX(), 0, p.ballZ())[0] - from;
                expect(gone > 8 && Math.abs(o.cam.y - high) < high * 0.03f && Math.abs(o.cam.yaw - turned) < 0.03f, "two fingers move the view: ball by " + gone + " height " + high + " to " + o.cam.y + " turned " + (o.cam.yaw - turned));
                p.recentre();
                for (int i = 0; i < 120; i++) p.frame(1 / 60f);
                b = o.cam.project(p.ballX(), 0, p.ballZ());
                x0 = b[0]; y0 = b[1];
            }
            // One tap on the ball and the next line goes through the air; one more and it stays on the grass.
            if (l % 2 == 1 && x0 > 0 && y0 > 0 && x0 < w && y0 < h) {
                float[] to = o.cam.project(p.ballX() * 0.3f, 0, p.ballZ() * 0.6f).clone(), on = o.cam.project(p.ballX(), p.pre.ballY, p.ballZ()).clone();
                if (to[0] > 0 && to[1] > 0 && to[0] < w && to[1] < h && Math.hypot(to[0] - on[0], to[1] - on[1]) > 0.12 * span) for (int air = 1; air >= 0; air--) {
                    p.down(0, on[0], on[1]); p.frame(1 / 60f); p.up(0, on[0] + 2, on[1]);
                    expect(p.state == Play.AIM, "a tap strikes nothing: move " + l);
                    p.down(0, on[0], on[1]);
                    for (int i = 1; i <= 20; i++) p.move(0, on[0] + (to[0] - on[0]) * i / 20, on[1] + (to[1] - on[1]) * i / 20);
                    p.frame(1 / 60f);
                    if (p.kick != null && !p.kick.shot) { taps++; expect(p.kick.lift == (air == 1), "a tapped ball goes " + (air == 1 ? "up" : "along the ground") + ": move " + l); }
                    p.cancel();
                }
            }
            boolean shot = r.nextInt(3) == 0;
            float x1, y1;
            if (shot) { b = o.cam.project(r.nextFloat() * 6 - 3, 0.3f + r.nextFloat() * 1.7f, 0); x1 = b[0]; y1 = b[1]; }
            else { b = o.cam.project(p.ballX() * 0.6f + r.nextFloat() * 10 - 5, 0, 4 + r.nextFloat() * p.ballZ() * 0.6f); x1 = Math.max(8, Math.min(w - 8, b[0])); y1 = b[1]; }
            float bow = (r.nextFloat() - 0.5f) * 0.25f, dx = x1 - x0, dy = y1 - y0;
            float[] ball = o.cam.project(p.ballX(), p.pre.ballY, p.ballZ());
            // A line that ends on the ball itself is no line.
            if (Math.hypot(dx, dy) < 0.2 * span || Math.hypot(x1 - ball[0], y1 - ball[1]) < 0.08 * span) continue;
            // Nor can anyone touch a ball the camera has yet to reach.
            if (x0 < 0 || y0 < 0 || x0 > w || y0 > h) continue;
            // Or draw to a goal that is not on the screen yet.
            if (shot && (x1 < 0 || y1 < 0 || x1 > w || y1 > h)) continue;
            drawn++;
            p.down(0, x0, y0);
            int n = 6 + r.nextInt(50);
            float x = x0, y = y0;
            for (int i = 1; i <= n; i++) {
                float u = i / (float) n, c = 4 * u * (1 - u) * bow;
                x = x0 + dx * u - dy * c + (r.nextFloat() - 0.5f) * 5; y = y0 + dy * u + dx * c + (r.nextFloat() - 0.5f) * 5;
                p.move(0, x, y);
                if (r.nextInt(3) == 0) p.frame(1 / 60f);
            }
            for (int i = 0; i < r.nextInt(12); i++) p.frame(1 / 60f);
            p.frame(1 / 60f);
            if (p.kick == null) { expect(false, "a line from beside the ball draws something: move " + l); p.cancel(); continue; }
            Flight f = p.aim;
            float[] e = o.cam.project(f.x[f.end], p.kick.shot ? f.y[f.end] : 0, f.z[f.end]);
            float miss = (float) Math.hypot(e[0] - x, e[1] - y) / span;
            if (p.kick.shot) shots++;
            // From a corner the goal is seen edge on, and a line there is as much a ball to the near post as a shot.
            boolean seen = Math.abs(o.cam.project(3.66f, 0, 0)[0] - o.cam.project(-3.66f, 0, 0)[0]) > 0.1f * span && o.cam.project(-3.66f, 0, 0)[0] > 0 && o.cam.project(3.66f, 0, 0)[0] < w && o.cam.project(0, 2.44f, 0)[1] > 0;
            if (shot && !seen) { p.cancel(); drawn--; continue; }
            if (shot) expect(p.kick.shot, "a line into the goal is a shot: move " + l + " to " + (int) x + " " + (int) y + ", goal " + (int) o.cam.project(-3.66f, 0, 0)[0] + " " + (int) o.cam.project(-3.66f, 0, 0)[1] + " to " + (int) o.cam.project(3.66f, 2.44f, 0)[0] + " " + (int) o.cam.project(3.66f, 2.44f, 0)[1]);
            // Where the drawn line ends is where the finger is; the bar and the posts are allowed a small pull.
            // An awkward touch swings about that place, and never far.
            if (p.pre.touch.hard > 0.04f) { float[] g = o.cam.project(p.kick.tx, p.kick.shot ? p.kick.ty : 0, p.kick.shot ? 0 : p.kick.tz); swayed = Math.max(swayed, (float) Math.hypot(g[0] - x, g[1] - y) / span); hard++; }
            else if (f.frame < 0 && f.out != f.end) { worst = Math.max(worst, miss); expect(miss < 0.055f, "the line ends under the finger: move " + l + " off by " + Math.round(miss * 100) + "% of the width, " + p.kick); }
            Kick k = p.kick;
            p.up(0, x + 2, y + 3);
            if (p.state == Play.FLY) struck++;
            for (int i = 0; i < 900 && p.state == Play.FLY; i++) p.frame(1 / 60f);
            if (p.state != Play.FLY) flown++;
        }
        System.out.printf("%d lines drawn by a shaky finger, %d struck, %d played out, %d shots; the end was at most %.1f%% of the width from the finger; %d of them awkward, swinging by at most %.1f%%%n", drawn, struck, flown, shots, worst * 100, hard, swayed * 100);
        expect(swayed < 0.30f, "an awkward line stays near the finger");
        expect(taps > 20, "taps on the ball were tried: " + taps);
        expect(struck == drawn && flown == drawn, "every line is played");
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
