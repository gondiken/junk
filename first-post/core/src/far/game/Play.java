package far.game;

import far.audio.Sound;
import far.gfx.*;
import far.sim.*;
import java.util.*;

/** A move being played: drawing touches, acting them out, taking them back, and the camera that follows. */
final class Play {
    static final int INTRO = 0, AIM = 1, FLY = 2, LOST = 3, BACK = 4, GOAL = 5, DONE = 6;
    private final World w;
    private final Sound snd;
    private final Platform os;
    private final Save save;

    Move[] parts;
    int part, level, state, lost, losses;
    boolean replay, first, story;
    float t;
    /** The film of this move, and how things stand at the end of it: at the next decision, or when it is over. */
    private final Reel reel = new Reel();
    Field f = new Field();
    /** The step of the film being shown, and how fast it runs: 1 is life. */
    private float s, pace;
    private int heard;
    private final List<Kick> kicks = new ArrayList<Kick>();
    private final List<String> done = new ArrayList<String>();
    private String[] script;
    Look[] looks;
    boolean hint;
    private Gear.Ribbon ribbon;

    // Drawing. The trail is kept as places in the world, so it stays put while the camera moves.
    boolean drawing;
    private int finger = -1, second = -1, early = -1;
    private float downX, downY, curX, curY, twoX, twoY, earlyX, earlyY, lateX, lateY;
    private final float[] trailP = new float[600 * 3], px = new float[600], py = new float[600];
    private int pn;
    /** Everybody where they will be when the ball is struck, and what a touch from there would do. */
    Field pre;
    Flight aim;
    Kick kick;
    private boolean overGoal, looking;
    /** The person has moved the camera away from where it would stand by itself. */
    boolean moved;

    // Everybody's bones for every step shown so far, so that the film can stop, run back and be seen again.
    private static final int BODY = Body.BONES * 12;
    private Motion[] motion = new Motion[0];
    /** What the players' bodies make of their movements when they get in each other's way; and the bones of all of them. */
    private Flesh flesh;
    private float[][] bones;
    private Body[] shapes;
    private float[] falls;
    private final float[] arms = new float[3];
    private float[][] poses = new float[0][], shown = new float[0][];
    private int posed, seam;
    private final Motion[] crowd = new Motion[9];
    private final Track[] stand = new Track[9];
    private final Man[] fans = new Man[9];
    private final Look[] crowdLook = new Look[9];
    private int crowdAt;

    /** The linesman, who runs along with the last defender, flag in hand. */
    private final Man side = new Man();
    private final Track sideStand = new Track();
    private Motion sideMotion;
    private Look sideLook;
    private static final float TOUCHLINE = 31.0f;

    /** The rest of the match, seen only by whoever looks back: the attackers' own keeper and defenders, and the one rival left up front. */
    private final Man[] rest = new Man[5];
    private final Track[] restStand = new Track[5];
    private final Motion[] restMotion = new Motion[5];
    private final Look[][] restLook = new Look[2][5];
    private static final float[][] REST = {{0, 88}, {-9, 70}, {8, 72}, {21, 66}, {2, 62}};

    /** What everybody's face is doing: a smile, a cheer, sadness, effort. */
    private float[][] face = new float[0][4];

    // Camera: where it stands, turn, tilt; and where it is heading.
    private final float[] cam = {0, 12, 40, 0, -0.34f}, to = {0, 12, 40, 0, -0.34f};
    private final float[] camV = new float[5];
    private float camRate = 4;

    Play(World w, Sound s, Platform os, Save save) {
        this.w = w; snd = s; this.os = os; this.save = save;
        for (int i = 0; i < crowd.length; i++) {
            Man m = fans[i] = new Man();
            m.x = -17 + i * 4.3f + (i % 3) * 0.8f; m.z = -5.7f - (i % 2) * 0.9f; m.face = (float) Math.PI;
            stand[i] = new Track();
        }
    }

    private void fans(int mood) {
        for (int i = 0; i < fans.length; i++) { fans[i].mood = mood == Man.NONE || i % 3 == 0 ? mood : i % 3 == 1 ? Man.CLAP : Man.FISTS; stand[i].cut(0); stand[i].add(fans[i]); }
    }

    void start(int level, Move[] parts, Island island, String touches) {
        this.level = level; this.parts = parts;
        story = level >= 0;
        w.island(island);
        w.calm = save.get("still", 0) == 1;
        Gear.Ball b = Gear.ball(save);
        w.ballLook(save.get("ball", 0), b.base, b.mark, b.kind);
        ribbon = Gear.ribbon(save);
        replay = touches != null;
        script = replay ? touches.split("/") : null;
        first = true;
        losses = 0;
        hint = false;
        done.clear();
        for (int i = 0; i < crowd.length; i++) crowdLook[i] = new Look(Gear.SKIN[(i * 3 + island.id) % 7], Gear.HAIR[(i * 2 + island.id) % 8], i * 5 % Look.HAIRS, Gear.KITS[(i * 5 + island.id * 2) % Gear.KITS.length].shirt, Gear.KITS[(i * 7 + 3) % Gear.KITS.length].second, i % 3 == 0 ? Look.CHECK : Look.PLAIN, 0x3A3F55, 0x8A7F78, 0x3A2F33, island.accent);
        for (int i = 0; i < crowd.length; i++) { crowdLook[i].who(i * 11 + island.id * 5, i % 2 == 1); crowd[i] = new Motion(Body.of(crowdLook[i].her), 0.95f + i % 4 * 0.03f, i * 3); }
        fans(Man.NONE);
        for (Look l : crowdLook) { l.shirt = faint(l.shirt); l.shirt2 = faint(l.shirt2); l.shorts = faint(l.shorts); l.socks = faint(l.socks); l.boots = faint(l.boots); }
        sideLook = new Look(Gear.SKIN[(island.id * 3 + 1) % 7], Gear.HAIR[(island.id + 2) % 8], island.id % 2 == 0 ? Look.CROP : Look.SHORT, 0x2B2F3A, 0xF4F1E8, Look.PLAIN, 0x2B2F3A, 0x2B2F3A, 0x1E2027, 0xF4F1E8);
        sideLook.who(island.id * 7 + 3, island.id % 3 == 1);
        sideMotion = new Motion(Body.of(sideLook.her), 0.98f, 5);
        side.x = TOUCHLINE; side.z = 16; side.vx = side.vz = 0; sideNew = true;
        for (int i = 0; i < rest.length; i++) {
            for (int o = 0; o < 2; o++) restLook[o][i] = i == 0 ? o == 0 ? Gear.keep(save, island.id) : Gear.rival(save, island.id, 0, true) : i < 4 == (o == 0) ? Gear.mate(save, i + 3) : Gear.rival(save, island.id, i + 5, false);
            rest[i] = new Man(); restStand[i] = new Track();
            rest[i].x = REST[i][0]; rest[i].z = REST[i][1];
            restMotion[i] = new Motion(Body.of(restLook[0][i].her), 0.97f + i * 0.015f, i * 7 + 2);
        }
        told = false;
        tally();
        begin(0);
    }

    // ---- The score ---------------------------------------------------------------------------------------------

    /** Every move is part of a match: what the score is when it begins, and before which parts of it the other side scores as well. */
    private int us, them, minute;
    private boolean[] answers;
    /** Where the other side's goals come from. */
    Moves book;
    /** Their goal is being shown: the same football, with the shirts the other way round. */
    boolean foe;
    private final java.util.Set<Integer> shownFoe = new java.util.HashSet<Integer>();

    private void tally() {
        int l = Math.max(0, level), h = (l * 7 + l / 10 * 3) % 8, n = parts.length;
        answers = new boolean[n];
        us = them = 0;
        minute = level < 0 ? 0 : l == 0 ? 9 : 14 + (l * 37) % 70;
        foe = false;
        if (n > 1) {
            // A cup match: behind at once, or caught up twice.
            minute = 8;
            if (l / 10 % 2 == 0) answers[0] = answers[1] = true; else answers[1] = answers[n - 1] = true;
        } else if (l > 1) switch (h) {
            case 1: us = them = 1; break;
            case 2: case 6: answers[0] = true; break;
            case 4: us = them = 2; minute = 60 + l % 30; break;
            case 5: us = 1; answers[0] = true; break;
            default:
        }
        if (level < 0) Arrays.fill(answers, false);
    }

    int ours() { return us + part + (!foe && (state == DONE || state == GOAL && t > 0.25f) ? 1 : 0); }
    int theirs() {
        int n = them;
        for (int i = 0; i <= part; i++) if (answers[i]) n++;
        return foe && (state != GOAL || t < 0.25f) ? n - 1 : n;
    }
    /** Seconds since the score last changed, for the stroke of the stamp. */
    float fresh() { return state == GOAL ? t - 0.25f : 9; }
    /** After a goal against us some of the match has gone by before the next chance. */
    int minute() { return (answers[part] && !foe ? 3 + (level + part) % 4 : 0) + clock(); }
    private int clock() { return parts.length > 1 ? minute + part * 33 + (int) (s / 900) : minute + (int) (s / 900); }

    /** The other side's goal before a part, once. False when there is none to show. */
    private boolean answer(int p) {
        if (!answers[p] || replay || book == null || !shownFoe.add(level * 4 + p)) return false;
        for (int i = 0; i < 9; i++) {
            Move m = book.story[level / 10 * 10 + (level * 3 + p * 2 + 4 + i) % 9][0];
            reel.open(m, Boots.PLAIN);
            for (Kick k : m.way) if (reel.over < 0) reel.strike(k);
            if (reel.over < 0 || reel.field.result != Field.GOAL) continue;
            foe = replay = true;
            part = p;
            kicks.clear();
            for (Kick k : m.way) kicks.add(k);
            cast();
            Act a = strikes(true);
            s = a == null ? 0 : Math.max(0, a.at - 190);
            shot = 0;
            scene();
            return true;
        }
        return false;
    }

    private void answered() {
        foe = replay = false;
        told = false;
        begin(part);
    }

    /** Onlookers are printed in one pale ink, so that every strong colour on the screen is somebody in the game. */
    private int faint(int c) { int g = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 5 + (c & 255) * 2) / 10; return Art.Mix.of(Art.Mix.of(g << 16 | g << 8 | g, 0xEDE3CC, 0.62f), w.island.ink, 0.12f); }

    private void begin(int p) {
        if (answer(p)) return;
        part = p;
        reel.open(parts[p], replay ? bootsFor() : Gear.shoe(save).boots);
        kicks.clear();
        if (replay) for (Kick k : Move.kicks(script[Math.min(p, script.length - 1)])) if (reel.over < 0) { reel.strike(k); kicks.add(k); }
        cast();
        // The build-up is told once; after that each go starts just before the first decision.
        s = replay || !told ? 0 : Math.max(0, reel.mark(0) - 50);
        told = true;
        scene();
    }

    /** Dresses everybody on the film. */
    private void cast() {
        f = reel.field;
        sideNew = true;
        int n = f.men.length, mates = 0, rivals = 0;
        looks = new Look[n];
        if (flesh != null) flesh.free();
        bones = new float[n][]; falls = new float[n];
        shapes = new Body[n]; float[] tall = new float[n];
        motion = new Motion[n]; poses = new float[n][BODY * 256]; shown = new float[n][BODY]; face = new float[n][4];
        for (int i = 0; i < n; i++) {
            Man m = f.men[i];
            looks[i] = foe ? m.ours ? Gear.rival(save, w.island.id, rivals++, false) : m.keeper ? Gear.keep(save, w.island.id) : Gear.mate(save, mates++ + w.island.id) : m.ours ? i == 0 ? Gear.hero(save) : Gear.mate(save, mates++ + w.island.id) : Gear.rival(save, w.island.id, rivals++, m.keeper);
            shapes[i] = Body.of(looks[i].her); tall[i] = looks[i].tall;
            motion[i] = new Motion(shapes[i], tall[i], i + part * 5);
            bones[i] = motion[i].out;
        }
        flesh = new Flesh(shapes, tall);
    }

    /** The last ball played was stopped not far from where it was struck. */
    private boolean cutShort;

    /** Everything ready for the film to run. */
    private void scene() {
        posed = Math.max(-1, (int) s - 40); seam = -1;
        heard = (int) s;
        pace = 1; boost = 1;
        w.netRest();
        drawing = false;
        moved = false;
        kick = null;
        still = false;
        state = INTRO;
        faces = netted = false;
        fans(Man.NONE);
        t = 0;
        direct(0);
        // Arrive from a little higher and further back.
        System.arraycopy(to, 0, cam, 0, 5);
        cam[0] += (float) Math.sin(to[3]) * 5; cam[2] += (float) Math.cos(to[3]) * 5; cam[1] += 3; cam[4] -= 0.04f;
        Arrays.fill(camV, 0);
        ready();
        snd.play(Sound.WHISTLE, 0.35f, 0, 1);
    }

    private boolean told;
    private float boost;

    /** Old moves replay with the boots they were made in. */
    private Boots bootsFor() {
        if (level < 0) return Gear.shoe(save).boots;
        int i = save.get("boots" + level, 0);
        return Gear.SHOES[Math.max(0, Math.min(Gear.SHOES.length - 1, i))].boots;
    }

    // ---- Camera ------------------------------------------------------------------------------------------------

    /** The one colour that always means: yours. */
    private static final int OURS = 0xFFFBF0;
    /** Half the height of the picture at one metre: wide while playing, so that the ball is near and the others are still in view; longer for watching. */
    private static final float WIDE = 0.76f, LONG = 0.60f;
    private float lens = WIDE;
    private final float[] see = new float[180];
    private int seeN;

    private void see(float x, float y, float z) { if (seeN < see.length - 2) { see[seeN++] = x; see[seeN++] = y; see[seeN++] = z; } }

    /**
     * Finds the closest view, looking roughly from the ball towards the goal, that shows the goal, the ball and everyone worth passing to.
     * For a given direction of looking, each edge of the picture is a plane, so the closest spot can be worked out directly.
     */
    private void frameFor(Field g, float[] out) {
        // What counts is where the ball will be played.
        nowX = g.ballX; nowY = g.ballY; nowZ = g.ballZ;
        if (!g.dead) g = g.ready();
        // Whoever the move was made for is always in the picture.
        keep = skip = 0; space = false;
        boolean aims = false;
        Kick[] way = way();
        if (kicks.size() < way.length) {
            Kick k = way[kicks.size()];
            float best = 1e9f;
            aims = k.shot;
            space = !k.shot; spaceX = k.tx; spaceZ = k.tz;
            for (int i = 0; i < g.men.length; i++) if (g.men[i].ours && i != g.holder && !k.shot) {
                Man m = g.men[i];
                float d = (float) Math.hypot(m.x - k.tx, m.z - k.tz);
                for (int r = 0; r * 2 < m.route.length; r++) d = Math.min(d, (float) Math.hypot(m.route[r * 2] - k.tx, m.route[r * 2 + 1] - k.tz));
                if (d < best) { best = d; keep = 1 << i; }
            }
        }
        // The ball comes first; then the goal, from where it can be shot at; then whoever is wanted; then the others, nearest to the
        // goal first, as long as nobody gets too small to tell apart.
        skip = ~keep;
        float gd = (float) Math.hypot(g.ballX, g.ballZ);
        far = gd > 27 && !aims;
        if (!far && !aims && frame(g, out) > FAR * (gd < 21 ? 1.45f : 1.15f) && gd > 15) far = true;
        float all = frame(g, out), most = Math.max(FAR, all * 1.06f);
        int done = keep;
        for (int turn = 0; turn < g.men.length; turn++) {
            int who = -1;
            float best = 1e9f;
            for (int i = 0; i < g.men.length; i++) {
                Man m = g.men[i];
                if (!m.ours || i == g.holder || (done & 1 << i) != 0 || m.z > g.ballZ + 7) continue;
                float v = (float) Math.hypot(m.x, m.z) + 0.6f * (float) Math.hypot(m.x - g.ballX, m.z - g.ballZ);
                if (v < best) { best = v; who = i; }
            }
            if (who < 0) break;
            done |= 1 << who;
            int was = skip;
            skip &= ~(1 << who);
            if (frame(g, out) > most) skip = was;
        }
        frame(g, out);
    }

    /** From further than this, in metres to the ball, people are too small to tell apart. */
    private static final float FAR = 18f;
    private boolean far;

    private int skip, keep;
    private float nowX, nowY, nowZ, spaceX, spaceZ;
    private boolean space;

    /** Goes over to somebody outside the picture, with the ball still in it if there is room. */
    void visit(int i) {
        space = false;
        skip = ~(1 << i); keep = 1 << i; far = true;
        float all = frame(f, to);
        if (all > FAR * 1.25f) {
            // Too far apart for one picture: the same view, moved across.
            System.arraycopy(cam, 0, to, 0, 5);
            float n = (float) Math.sin(cam[3]), c = (float) Math.cos(cam[3]), d = 13 / Math.max(0.3f, (float) Math.cos(cam[4]));
            to[0] = at(i, 0) + n * d; to[2] = at(i, 1) + c * d; to[1] = Math.max(6, Math.min(9, cam[1])); to[4] = -(float) Math.atan2(to[1] - 0.8f, d);
        }
        moved = true; spin = 0; camRate = 4;
    }

    /** Where somebody is in the picture being shown: 0 across, 1 up the pitch. */
    float at(int i, int c) { int k = (int) s; Track q = reel.who[i]; float a = c == 0 ? q.x(k) : q.z(k), b = c == 0 ? q.x(k + 1) : q.z(k + 1); return a + (b - a) * (s - k); }

    /** Team-mates outside the picture: which edge of the screen they are nearest to, as x and y in pixels, or null when in view. */
    float[] beyond(int i) {
        Man m = f.men[i];
        if (state != AIM || replay || !m.ours || i == f.holder) return null;
        float[] p = w.cam.project(at(i, 0), 0.9f, at(i, 1));
        float x = p[0], y = p[1], cw = w.cam.w, ch = w.cam.h;
        if (p[2] < 0.5f) { x = m.x > cam[0] ? cw + 9 : -9; y = ch * 0.8f; }
        if (x > -4 && x < cw + 4 && y > 0 && y < ch + 4) return null;
        return new float[]{Math.max(0, Math.min(cw, x)), Math.max(ch * 0.12f, Math.min(ch, y))};
    }

    /** The closest view of everyone not left out; returns how far the ball is from the camera. */
    /** Which way the picture faced for the last touch. */
    private float faced;

    private float frame(Field g, float[] out) {
        float bx = g.ballX, bz = g.ballZ;
        seeN = 0;
        if (!far) { see(-4.6f, 0, 0); see(4.6f, 0, 0); see(-3.7f, 2.7f, 0); see(3.7f, 2.7f, 0); }
        // Some of the way there, at least.
        else see(bx * 0.75f, 0, Math.max(1, bz - 12));
        see(bx - 1.7f, 0, bz + 0.8f); see(bx + 1.7f, 1.9f, bz);
        // At a corner whoever takes it stands off the pitch, beside the ball.
        if (g.holder >= 0) { Man h = g.men[g.holder]; if (Math.hypot(h.x - bx, h.z - bz) < 3) { see(h.x - 0.9f, 0, h.z); see(h.x + 0.9f, 1.9f, h.z); } }
        // On its way it is somewhere else still.
        if (g != f) { see(nowX - 1.3f, 0, nowZ + 0.8f); see(nowX + 1.3f, nowY + 0.8f, nowZ); }
        // Nor is whoever will play it there yet, and they have to be seen: it is their touch.
        if (g != f && g.holder >= 0 && g.holder < f.men.length && !g.dead) { Man h = f.men[g.holder]; see(h.x - 1.6f, 0, h.z + 0.4f); see(h.x + 1.6f, 1.9f, h.z); }
        // And the grass out there where they can be found.
        if (space) { see(spaceX - 1, 0, spaceZ); see(spaceX + 1, 0, spaceZ); }
        for (int i = 0; i < g.men.length; i++) {
            Man m = g.men[i];
            if (!m.ours || i == g.holder || (skip & 1 << i) != 0) continue;
            float room = m.from == 99 || (keep & 1 << i) != 0 ? 3 : 1.1f;
            see(m.x - room, 0, m.z); see(m.x + room, 1.9f, m.z);
            // And the first stretch of where they are off to.
            if (g.touches + 1 >= m.from && m.running()) {
                float rx = m.route[m.at * 2] - m.x, rz = m.route[m.at * 2 + 1] - m.z, d = (float) Math.hypot(rx, rz), q = (keep & 1 << i) != 0 ? 1 : Math.min(1, 7 / Math.max(1, d));
                see(m.x + rx * q - 1, 0, m.z + rz * q); see(m.x + rx * q + 1, 0, m.z + rz * q);
                if ((keep & 1 << i) != 0) for (int k = m.at + 1; k < m.at + 2 && k * 2 < m.route.length; k++) { see(m.route[k * 2] - 1, 0, m.route[k * 2 + 1]); see(m.route[k * 2] + 1, 0, m.route[k * 2 + 1]); }
            }
        }
        // From out wide it looks across, along the way the ball will go: seen from the side, a tall picture has no room for both ends.
        float dx = -bx * 0.8f, dz = -bz - 5, turn = far ? 1.3f : 0.8f, best = 1e9f, depth = 0;
        if (far && space && Math.abs(bx) > 12) { dx += (spaceX - bx) * 0.8f; dz += spaceZ - bz; }
        float base = Math.max(-turn, Math.min(turn, (float) Math.atan2(-dx, -dz)));
        float th = WIDE * w.cam.aspect() * 0.92f, up = WIDE * 0.70f, dn = WIDE * 0.70f;
        for (int k = -20; k <= 20; k++) for (int j = 0; j < 9; j++) {
            float yaw = base + k * 0.05f, pitch = -0.32f - j * 0.055f;
            if (Math.abs(yaw) > turn + (far ? 0.2f : 0.35f)) continue;
            float sy = (float) Math.sin(yaw), cy = (float) Math.cos(yaw), sp = (float) Math.sin(pitch), cp = (float) Math.cos(pitch);
            float a = -1e9f, b = 1e9f, c = -1e9f, d = 1e9f, near = 1e9f;
            for (int i = 0; i < seeN; i += 3) {
                float x = see[i], y = see[i + 1], z = see[i + 2];
                float r = x * cy - z * sy, u = x * sy * sp + y * cp + z * cy * sp, f = -x * sy * cp + y * sp - z * cy * cp;
                a = Math.max(a, r - th * f); b = Math.min(b, r + th * f);
                c = Math.max(c, u - up * f); d = Math.min(d, u + dn * f);
                near = Math.min(near, f);
            }
            float far = Math.min(near - 6.5f, Math.min((b - a) / (2 * th), (d - c) / (up + dn)));
            float r = (a + b) / 2, lo = c + up * far, hi = d - dn * far, u = lo + (hi - lo) * 0.80f;
            float ballF = -bx * sy * cp - bz * cy * cp;
            // Unused height is wasted picture, a steep look flattens everyone, and turning away from the goal is confusing.
            float cost = ballF - far + Math.abs(k) * 0.35f + 15 * Math.max(0, Math.abs(yaw) - Math.max(0.55f, Math.abs(base))) + j * 0.30f + 9 * Math.max(0, (hi - lo) / ((up + dn) * (ballF - far)) - 0.35f);
            // Seen from too low, the way forward is squashed flat and hard to draw on.
            cost += 3 * Math.max(0, 8.2f - (u * cp + far * sp));
            // From one touch to the next the picture turns no more than it has to.
            if (kicks.size() > 0 && !replay) cost += 3 * Math.max(0, Math.abs(yaw - faced) - 0.45f);
            // Nobody may stand between the eye and the ball just when it has to be touched.
            if (!g.dead && cost < best) for (int i = 0; i < f.men.length; i++) {
                float px = f.men[i].x - f.ballX, pz = f.men[i].z - f.ballZ, on = px * sy + pz * cy, off = Math.abs(px * cy - pz * sy);
                if (on > 0.05f && on < 7 && off < 0.5f) cost += (i == f.holder ? 12 : 7) * (1 - off / 0.5f) * Math.min(1, on * 4);
            }
            if (cost >= best) continue;
            best = cost;
            depth = ballF - far;
            out[0] = r * cy + u * sy * sp - far * sy * cp;
            out[1] = u * cp + far * sp;
            out[2] = -r * sy + u * cy * sp - far * cy * cp;
            out[3] = yaw; out[4] = pitch;
        }
        return depth;
    }

    /** Heads for its place like something with weight: gathers speed, and slows before it gets there. */
    private void camera(float dt) {
        if (spy == null && !faces && !moved && state != AIM && to[1] < 3.5f) for (int i = 0; i < f.men.length; i++) if (plays(i)) {
            // Room for whoever plays the ball: the camera steps back rather than stand in their face.
            float dx = to[0] - at(i, 0), dz = to[2] - at(i, 1), d = Math.max(0.05f, (float) Math.hypot(dx, dz));
            if (d < ROOM) { to[0] += dx / d * (ROOM - d); to[2] += dz / d * (ROOM - d); }
        }
        float w0 = camRate * 1.25f, h = Math.min(dt, 0.05f) / 2;
        // Where it heads for is itself on the move; going along with that, it never trails behind.
        for (int i = 0; i < 5; i++) {
            float v = dt < 0.001f ? 0 : (to[i] - was[i]) / dt;
            if (Math.abs(v) > (i < 3 ? 30 : 3)) v = 0;
            toV[i] += (v - toV[i]) * Math.min(1, dt * 9); was[i] = to[i];
        }
        for (int k = 0; k < 2; k++) for (int i = 0; i < 5; i++) { camV[i] += (w0 * w0 * (to[i] - cam[i]) + 2 * w0 * (toV[i] - camV[i])) * h; if (i == 3) camV[3] = Math.max(-3.4f, Math.min(3.4f, camV[3])); cam[i] += camV[i] * h; }
        if (spy == null && !faces && !still && state != AIM && state != DONE && !moved) eye(dt);
        lens += ((replay && !foe || faces || still ? LONG : WIDE) - lens) * (1 - (float) Math.exp(-dt * 5));
        aimCam();
    }
    private static final float ROOM = 3.4f;
    private final float[] was = new float[5], toV = new float[5];

    /** Whether somebody is about to play the ball, playing it, or has just done so. */
    private boolean plays(int i) {
        for (int j = reel.acts.size() - 1; j >= 0; j--) { Act a = reel.acts.get(j); if (a.man == i && s > a.at - 34 && s < a.at + 24) return true; }
        return reel.over < 0 && i == f.holder && s > reel.n - 40;
    }

    /** Whatever else it is doing, the camera turns its head to keep the ball well inside the picture. */
    private void eye(float dt) {
        float bx = reel.ball(s, 0), bz = reel.ball(s, 2);
        // One that has been put over the fence is let go: there is nothing to see out there.
        if (state == LOST && !replay) { bx = Math.max(-31, Math.min(31, bx)); bz = Math.max(-3, bz); }
        float x = bx - cam[0], y = reel.ball(s, 1) - cam[1], z = bz - cam[2];
        float sy = (float) Math.sin(cam[3]), cy = (float) Math.cos(cam[3]), sp = (float) Math.sin(cam[4]), cp = (float) Math.cos(cam[4]);
        if (!replay) {
            // On its way to the next view it never overtakes the ball.
            float on = -x * sy - z * cy, room = 10;
            if (on < room && reel.ball(s, 2) > 1) { float back = Math.max(4 - on, (room - on) * (1 - (float) Math.exp(-dt * 9))); cam[0] += sy * back; cam[2] += cy * back; x -= sy * back; z -= cy * back; }
        }
        float r = x * cy - z * sy, u = x * sy * sp + y * cp + z * cy * sp, d = Math.max(0.4f, -x * sy * cp + y * sp - z * cy * cp);
        float a = beyond(r / d, lens * w.cam.aspect(), 0.42f, 0.74f, dt), b = beyond(u / d, lens, 0.42f, 0.68f, dt);
        cam[3] -= a; cam[4] += b;
    }

    /** By what angle to turn for something too near the edge: gently at first, and by all of it at the limit. */
    private static float beyond(float at, float edge, float from, float to, float dt) {
        float q = Math.abs(at) / edge;
        if (q < from) return 0;
        float near = (float) (Math.atan(Math.abs(at)) - Math.atan(edge * from)), must = Math.max(0, (float) (Math.atan(Math.abs(at)) - Math.atan(edge * to)));
        return Math.signum(at) * Math.max(must, near * (1 - (float) Math.exp(-dt * 7)));
    }

    /** Lets the desktop tools stand somewhere else. */
    float[] spy;

    private void aimCam() {
        float[] cam = spy != null ? spy : this.cam;
        w.cam.x = cam[0]; w.cam.y = cam[1]; w.cam.z = cam[2]; w.cam.yaw = cam[3]; w.cam.pitch = cam[4]; w.cam.tanV = lens;
        w.cam.update();
    }

    /** Puts the camera somewhere at once, because a hand is moving it. */
    /** For pictures. */
    void look(float x, float y, float z, float yaw, float pitch) { cam[0] = x; cam[1] = y; cam[2] = z; cam[3] = yaw; cam[4] = pitch; hold(); }

    private void hold() { System.arraycopy(cam, 0, to, 0, 5); Arrays.fill(camV, 0); moved = true; aimCam(); }

    private final float[] spot = new float[2];

    /** The ground under a place on the screen; the ball's place when there is none, or it is hopelessly far. */
    private float[] under(float x, float y) {
        if (w.cam.ground(x, y) && Math.hypot(w.cam.out[0] - cam[0], w.cam.out[1] - cam[2]) < 95) { spot[0] = w.cam.out[0]; spot[1] = w.cam.out[1]; }
        else { spot[0] = pre.ballX; spot[1] = pre.ballZ; }
        return spot;
    }

    /** Moves the camera over the ground, never losing sight of the pitch. */
    private void slide(float dx, float dz) {
        cam[0] += dx; cam[2] += dz;
        aimCam();
        float[] c = under(w.cam.w * 0.5f, w.cam.h * 0.5f);
        cam[0] += Math.max(-31, Math.min(31, c[0])) - c[0]; cam[2] += Math.max(-3, Math.min(90, c[1])) - c[1];
        hold();
    }

    /** Turns the view about a place on the grass, like a picture lying on a turntable. */
    private void turn(float px, float pz, float a) {
        float base = (float) Math.atan2(px * 0.8f, pz + 5), yaw = cam[3] + a;
        // Half way round to either side, which is everywhere.
        yaw = Math.max(base - 3.1f, Math.min(base + 3.1f, yaw));
        a = yaw - cam[3];
        float c = (float) Math.cos(a), n = (float) Math.sin(a), dx = cam[0] - px, dz = cam[2] - pz;
        cam[0] = px + dx * c + dz * n; cam[2] = pz - dx * n + dz * c;
        cam[3] = yaw;
        aimCam();
        // Whatever it turns about comes to the middle along the way.
        float[] q = w.cam.project(px, 0, pz);
        float off = (q[0] / w.cam.w * 2 - 1) * lens * w.cam.aspect() * q[2] * Math.min(1, Math.abs(a) * 1.4f);
        cam[0] += (float) Math.cos(yaw) * off; cam[2] -= (float) Math.sin(yaw) * off;
        hold();
    }

    /** What the view turns about: the ball, unless the person has gone to look at something else. */
    private void pivot(float[] o) {
        float x = reel.ball(s, 0), z = reel.ball(s, 2);
        float[] c = w.cam.project(x, 0, z);
        if (c[2] > 0.5f && c[0] > 0 && c[0] < w.cam.w && c[1] > 0 && c[1] < w.cam.h) { o[0] = x; o[1] = z; return; }
        c = under(w.cam.w * 0.5f, w.cam.h * 0.62f); o[0] = c[0]; o[1] = c[1];
    }
    private final float[] hub = new float[2];
    private float spin;

    /** One finger sliding round: the ground under it goes with it. */
    private void swing(float x, float y) {
        pivot(hub);
        float[] d = w.cam.ray(curX, curY);
        float a = bearing(d), e;
        d = w.cam.ray(x, y);
        e = bearing(d) - a;
        while (e > Math.PI) e -= 2 * Math.PI;
        while (e < -Math.PI) e += 2 * Math.PI;
        e = Math.max(-0.25f, Math.min(0.25f, e));
        turn(hub[0], hub[1], -e);
        spin = spin * 0.6f - e * 0.4f;
    }

    /** Which way from the hub a line of sight meets the ground, measured no closer than a few metres so that a small slip does not whirl. */
    private float bearing(float[] d) {
        float g = d[1] < -0.02f ? Math.min(60, -cam[1] / d[1]) : 60, x = cam[0] + d[0] * g - hub[0], z = cam[2] + d[2] * g - hub[1], l = (float) Math.hypot(x, z), least = 0.32f * (float) Math.hypot(cam[0] - hub[0], cam[2] - hub[1]);
        if (l < least) { x += (float) Math.sin(cam[3]) * (least - l); z += (float) Math.cos(cam[3]) * (least - l); }
        return (float) Math.atan2(x, z);
    }

    /** Two fingers: spreading them comes closer to what lies between them, turning them turns the view, and moving them together takes the pitch along. */
    private void pinch(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy) {
        float was = (float) Math.hypot(ax - bx, ay - by), is = (float) Math.hypot(cx - dx, cy - dy);
        float[] g = under((ax + bx) / 2, (ay + by) / 2);
        float gx = g[0], gz = g[1], k = Math.max(0.8f, Math.min(1.25f, was / Math.max(20, is)));
        // Not into the grass, and not out of the island.
        k = Math.max(3.0f / cam[1], Math.min(Math.max(1, 21 / cam[1]), k));
        cam[0] = gx + (cam[0] - gx) * k; cam[1] *= k; cam[2] = gz + (cam[2] - gz) * k;
        aimCam();
        float e = (float) (Math.atan2(dy - cy, dx - cx) - Math.atan2(by - ay, bx - ax));
        while (e > Math.PI) e -= 2 * Math.PI;
        while (e < -Math.PI) e += 2 * Math.PI;
        if (Math.min(was, is) > 0.1f * span()) turn(gx, gz, Math.max(-0.25f, Math.min(0.25f, e))); else hold();
        // And the grass that was between the fingers stays between them, wherever they go.
        float mx = (cx + dx) / 2, my = (cy + dy) / 2;
        if (!w.cam.ground(mx, my)) return;
        float ox = gx - w.cam.out[0], oz = gz - w.cam.out[1], l = (float) Math.hypot(ox, oz), most = 1.5f + cam[1] * 0.25f;
        if (l > most) { ox *= most / l; oz *= most / l; }
        slide(ox, oz);
    }

    /** Back to the view the game would choose. */
    void recentre() { moved = false; spin = 0; frameFor(f, to); camRate = 4; }

    /** Where the ball is going to be, evened out, for a camera that follows. */
    private float lookX, lookZ;
    private int shot;

    /** Chooses where the camera heads while nobody is drawing. */
    private void direct(float dt) {
        // The film is known ahead: the way of the ball evened out over what was and what comes, so that nothing lags.
        float x = 0, z = 0, sum = 0;
        for (int i = -20; i <= 30; i += 5) { float k = 1 - Math.abs(i - 5) / 32f; x += reel.ball(s + i, 0) * k; z += reel.ball(s + i, 2) * k; sum += k; }
        lookX = x / sum; lookZ = z / sum;
        if (faces) { party(); return; }
        if (foe) { against(); return; }
        if (replay) { film(); return; }
        // A ball that is anybody's is followed wherever it goes, until it is ours again.
        if ((state == FLY || state == LOST) && reel.spilt >= 0 && s > reel.spilt + (kicks.size() > 0 && kicks.get(kicks.size() - 1).shot && !cutShort ? 26 : 4)) {
            if (reel.over < 0 && reel.n - 1 - s < 70) { frameFor(f, to); along(to[0], to[2], reel.n - 1); camRate = 3.2f; return; }
            // No further than the pitch goes.
            lookZ = Math.max(2, Math.min(lookZ, 33)); lookX = Math.max(-22, Math.min(22, lookX));
            chase(Math.max(-0.6f, Math.min(0.6f, lookX * 0.03f)), 13.5f, 7.2f, 5); camRate = 3.4f; return;
        }
        if (state == FLY && reel.over < 0 && reel.spilt < 0) {
            // A little ahead of a long ball, so that whoever it is meant for comes into the picture before it does.
            float rx = reel.ball(s, 0) - reel.ball(reel.n - 1, 0), rz = reel.ball(s, 2) - reel.ball(reel.n - 1, 2), l = (float) Math.sqrt(rx * rx + rz * rz) + 0.01f, lead = Math.min(0.60f * l, 6.5f) / l;
            along(nextX - rx * lead, nextZ - rz * lead, reel.n - 1); return;
        }
        if ((state == FLY || state == GOAL) && !cutShort && reel.over >= 0 && f.result != Field.CUT && f.result != Field.OFFSIDE) { Act a = strikes(false); if (a != null && s > a.at + 4 && Math.hypot(a.x, a.z) > 9) { goalmouth(Math.max(10.5f, Math.min(17, a.z * 0.62f)), 2.9f); camRate = 2.6f; } return; }
        if (state != INTRO) return;
        if (reel.mark(0) - s < Math.max(70, Math.min(115, reel.mark(0) * 0.6f))) { frameFor(f, to); along(to[0], to[2], reel.mark(0)); camRate = 3.2f; return; }
        // The build-up, seen from behind the ball.
        chase((float) Math.atan2(lookX * 0.7f, lookZ + 4), 13, 5.6f, 7);
        camRate = 4;
    }

    /** Goes to its next place together with the ball that is on its way there, neither ahead of it nor behind. */
    private void along(float x, float z, int end) { to[0] = x + reel.ball(s, 0) - reel.ball(end, 0); to[2] = z + reel.ball(s, 2) - reel.ball(end, 2); }
    /** Where the camera will stand when the ball being passed arrives. */
    private float nextX, nextZ;

    /** Stands back from the ball at an angle, looking a little past it. */
    private void chase(float yaw, float far, float high, float past) {
        to[3] = near(yaw, to[3]);
        float n = (float) Math.sin(yaw), c = (float) Math.cos(yaw);
        to[0] = lookX + n * far; to[2] = lookZ + c * far; to[1] = high;
        to[4] = -(float) Math.atan2(high - 1.0f, far + past);
    }

    /** In front of the goal, close enough to see the keeper leap. */
    private void goalmouth(float z, float high) {
        float kx = 0;
        for (int i = 0; i < f.men.length; i++) if (f.men[i].keeper) kx = at(i, 0);
        float x = 0.55f * kx + 0.45f * Math.max(-4, Math.min(4, reel.ball(s, 0))), from = x * 0.4f + Math.max(-3, Math.min(3, lookX * 0.5f));
        to[0] = from; to[1] = high; to[2] = z; to[3] = near((float) Math.atan2(from - x, z), to[3]); to[4] = -(float) Math.atan2(high - 1.1f, z);
    }

    private static float near(float a, float b) { while (a - b > Math.PI) a -= 2 * Math.PI; while (a - b < -Math.PI) a += 2 * Math.PI; return a; }

    /** A goal against us, in one piece and from far enough: who passes, who shoots, the keeper and the net, with the ball always in the open. */
    private void against() {
        Act a = strikes(true);
        int last = a == null ? 0 : a.at;
        shot = 1;
        if (s < last + 6) { chase((float) Math.atan2(lookX * 0.8f, lookZ + 3), 14.5f, 5.4f, 6); camRate = 4; }
        else { goalmouth(Math.max(13, Math.min(17, a.z * 0.8f)), 3.6f); camRate = 2.8f; }
    }

    /** A finished move seen again: alongside the build-up first, then low down beside whoever strikes the last ball. */
    private void film() {
        if (state == DONE) return;
        Act a = strikes(true);
        int last = a == null ? 0 : a.at;
        // Then at once to the goal, where the keeper is on the way.
        // Only once the ball is in front of the camera there: it is never lost from sight.
        if (reel.over >= 0 && s > last + 9 && (shot == 3 || arrived())) { goalmouth(mouth(), 1.5f); if (shot != 3) { shot = 3; cut(); } camRate = 3; return; }
        if (s < last - 34 || shot != 2 && s < last - 5 && !seen(a)) {
            shot = 1;
            // On one side all the way, or it would swing across whenever the ball does.
            float side = (a == null ? lookX : a.x) > 0 ? -1 : 1, u = Math.min(1, s / Math.max(1f, last - 34f));
            chase(side * (0.85f - 0.45f * u), 9.5f - 1.0f * u, 3.0f, 2.5f);
            camRate = 5;
            return;
        }
        if (shot != 2) {
            shot = 2;
            beside(a, to);
            // From about the same place it just turns.
            if (Math.hypot(to[0] - cam[0], to[2] - cam[2]) > 2.5) cut();
        }
        // Turns with the ball without leaving its place.
        float x = reel.ball(s + 4, 0) - to[0], y = reel.ball(s + 4, 1) * 0.5f + 0.6f - to[1], z = reel.ball(s + 4, 2) - to[2], yaw = (float) Math.atan2(-x, -z);
        if (s > last) { to[3] += (near(yaw, to[3]) - to[3]) * 0.10f; to[4] += (Math.max(-0.2f, Math.min(0.12f, (float) Math.atan2(y, Math.hypot(x, z)))) - to[4]) * 0.10f; }
        camRate = 5;
    }

    /** How far out the camera at the goal stands: further on a narrow screen. */
    private float mouth() { return Math.max(8.2f, Math.min(11, 4.6f / w.cam.aspect())); }

    /** Whether the ball is well inside the picture from there, on its way in. */
    private boolean arrived() {
        float d = mouth() - reel.ball(s, 2);
        return d > 2 && reel.ball(s + 1, 2) < reel.ball(s, 2) && Math.abs(reel.ball(s, 0) * 0.7f) < d * lens * w.cam.aspect() * 0.7f && reel.ball(s, 1) - 1.5f < d * lens * 0.6f;
    }

    /** Low down behind whoever strikes the ball, a little to the side. */
    private static void beside(Act a, float[] o) {
        float side = a.dx * a.x > 0 ? 1 : -1, yaw = (float) Math.atan2(-a.dx, -a.dz) + side * 0.42f;
        o[0] = a.x + (float) Math.sin(yaw) * 5.4f; o[2] = a.z + (float) Math.cos(yaw) * 5.4f; o[1] = 1.25f; o[3] = yaw - side * 0.10f; o[4] = -0.02f;
    }

    /** Whether the ball is, and will be until it is struck, in the picture from there. */
    private boolean seen(Act a) {
        float[] o = new float[5];
        beside(a, o);
        for (float i = s; i < a.at; i += 4) {
            float x = reel.ball(i, 0) - o[0], z = reel.ball(i, 2) - o[2], n = (float) Math.sin(o[3]), c = (float) Math.cos(o[3]), d = -x * n - z * c;
            if (d < 1.5f || Math.abs(x * c - z * n) > d * lens * w.cam.aspect() * 0.8f) return false;
        }
        return true;
    }

    /** The last strike in the film, or the latest one before now. */
    private Act strikes(boolean last) {
        Act b = null;
        for (Act a : reel.acts) if ((a.kind == Act.KICK || a.kind == Act.HEAD) && f.men[a.man].ours && (last || a.at <= s)) b = a;
        return b;
    }

    private void cut() { lens = replay && !foe || faces || still ? LONG : WIDE; System.arraycopy(to, 0, cam, 0, 5); System.arraycopy(to, 0, was, 0, 5); Arrays.fill(camV, 0); Arrays.fill(toV, 0); }

    /** In front of the scorer, who runs towards us with everybody after them and the goal behind. */
    private void party() {
        int k = f.striker();
        float x = at(k, 0), z = at(k, 1), u = Math.min(1, t / 5), far = 6.0f - 1.7f * u;
        partyX += (x - partyX) * 0.14f; partyZ += (z - partyZ) * 0.14f;
        to[0] = partyX + (float) Math.sin(partyYaw) * far; to[2] = partyZ + (float) Math.cos(partyYaw) * far; to[1] = 1.55f - 0.15f * u; to[3] = partyYaw; to[4] = w.cam.aspect() < 1 && state != DONE ? 0.0f : -0.11f;
        camRate = 4;
    }
    private float partyX, partyZ, partyYaw;

    private void toFaces() {
        faces = true;
        int k = f.striker();
        partyX = at(k, 0); partyZ = at(k, 1);
        partyYaw = Math.max(-0.8f, Math.min(0.8f, (float) Math.atan2(f.feastX, f.feastZ))) + (f.feastX > partyX ? 0.25f : -0.25f);
        for (int i = 0; i < 1; i++) party();
        to[3] = partyYaw;
        cut();
    }

    // ---- Touch -------------------------------------------------------------------------------------------------

    /** Works out how things will stand when the next touch is struck. */
    private void ready() { pre = f.ready(); aim = pre.flight; }

    void down(int id, float x, float y) {
        if (foe) { answered(); return; }
        if (replay) return;
        spin = 0;
        // Tapping while the attack builds up moves it along.
        if (state == INTRO) boost = 5;
        if (state != AIM) { early = id; earlyX = lateX = x; earlyY = lateY = y; return; }
        if (finger >= 0) {
            if (second >= 0 || id == finger) return;
            // A second finger is always for looking closer.
            drawing = false; kick = null; finds = -1;
            looking = true;
            second = id; twoX = x; twoY = y; camRate = 2.6f;
            return;
        }
        finger = id;
        second = -1;
        downX = curX = x; downY = curY = y;
        looking = !nearBall(x, y);
        drawing = false;
        kick = null;
        reach = 0;
        pn = 0;
        note(x, y);
    }

    /** A line starts at the ball or at the player who has it; everywhere else a finger moves the view. */
    private boolean nearBall(float x, float y) {
        float[] b = w.cam.project(pre.ballX, pre.ballY, pre.ballZ);
        float bx = b[0], by = b[1], r = 0.17f * span();
        b = w.cam.project(at(f.holder, 0), 1.2f, at(f.holder, 1));
        float dx = b[0] - bx, dy = b[1] - by, u = Math.max(0, Math.min(1, ((x - bx) * dx + (y - by) * dy) / (dx * dx + dy * dy + 1)));
        if (Math.hypot(x - bx - dx * u, y - by - dy * u) < r) return true;
        // Or at the ball where it is now, still on its way.
        b = w.cam.project(reel.ball(s, 0), reel.ball(s, 1), reel.ball(s, 2));
        return Math.hypot(x - b[0], y - b[1]) < 0.10f * span();
    }

    /** Remembers a place the finger has been: on the ground, or for the sky on a wall far behind the goal. */
    private void note(float x, float y) {
        if (pn == px.length) { for (int i = 1; i < pn / 2; i++) for (int c = 0; c < 3; c++) trailP[i * 3 + c] = trailP[i * 6 + c]; pn /= 2; }
        float[] d = w.cam.ray(x, y);
        float s = d[1] < -0.002f ? -cam[1] / d[1] : 1e9f;
        if (d[2] < -0.01f) s = Math.min(s, (-40 - cam[2]) / d[2]);
        s = Math.min(s, 400);
        trailP[pn * 3] = cam[0] + d[0] * s; trailP[pn * 3 + 1] = cam[1] + d[1] * s; trailP[pn * 3 + 2] = cam[2] + d[2] * s;
        pn++;
    }

    void move(int id, float x, float y) {
        if (id == early) { lateX = x; lateY = y; }
        if (state != AIM) return;
        if (id == second) { if (finger >= 0) pinch(curX, curY, twoX, twoY, curX, curY, x, y); twoX = x; twoY = y; return; }
        if (id != finger) return;
        if (looking) {
            if (second >= 0) pinch(curX, curY, twoX, twoY, x, y, twoX, twoY);
            else if (reach > 0 || Math.hypot(x - downX, y - downY) > 0.02f * span()) {
                reach = 1;
                swing(x, y);
            }
            curX = x; curY = y;
            return;
        }
        if (Math.hypot(x - curX, y - curY) > 2) note(x, y);
        curX = x; curY = y;
        reach = Math.max(reach, (float) Math.hypot(x - downX, y - downY));
        if (!drawing && reach > 0.035f * span()) {
            drawing = true;
            sway = 0;
            still();
        }
    }

    /** A line begun while the view was still settling: it stops where it is, so nothing slides away under the finger. */
    private void still() {
        float d = 0;
        for (int i = 0; i < 5; i++) d = Math.max(d, Math.abs(to[i] - cam[i]) * (i < 3 ? 1 : 12));
        stopped = !moved && d > 0.15f;
        if (stopped) hold();
    }
    private boolean stopped;
    /** What the next touch is to be by the person's own choice: 1 through the air, -1 along the ground, 0 as whoever strikes it thinks best. */
    private int air;
    /** Seconds since the ball was tapped. */
    private float hop = 9;
    /** How high the ball stands off the grass after a tap: up once, and down again. */
    private float hopped() { float u = hop / 0.52f; return air > 0 && state == AIM && u < 1 ? 2.2f * u * (1 - u) : 0; }
    /** Whether to say how a ball is lifted: somewhere on the side, to somebody who has not done it yet. */
    boolean teach() { return state == AIM && !replay && !drawing && level > 1 && air == 0 && suggestion() == null && save.get("flick", 0) == 0 && Math.abs(pre.ballX) > 9 && pre.ballZ < 34; }

    void up(int id, float x, float y) {
        if (id == early) early = -1;
        if (id == second) { second = -1; reach = 1; return; }
        if (id != finger) return;
        if (second >= 0) { finger = second; second = -1; curX = twoX; curY = twoY; reach = 1; return; }
        finger = -1;
        if (looking) { looking = false; return; }
        // Fingers roll as they lift: a last small hop is not meant.
        if (Math.hypot(x - curX, y - curY) > 0.03f * span()) { curX = x; curY = y; note(x, y); }
        // A tap on the ball flicks it up: the next touch goes through the air. Another, and it stays on the ground.
        if (state == AIM && !drawing && reach < 0.035f * span()) { air = air > 0 ? -1 : 1; hop = 0; choseOn = null; if (air > 0) save.put("flick", 1); os.tick(0.5f); snd.play(Sound.TAP, 0.6f, 0, air > 0 ? 1.35f : 0.9f); }
        shape();
        finds = -1;
        boolean drew = drawing;
        drawing = false;
        if (state != AIM || !drew) return;
        // Following the hint closely enough is following it exactly.
        Kick s = suggestion();
        if (s != null && kick != null && s.shot == kick.shot && (air == 0 || s.lift == kick.lift) && Math.hypot(s.tx - kick.tx, s.shot ? s.ty - kick.ty : s.tz - kick.tz) < (s.shot ? 0.8f : 2.2f) && Math.abs(s.bend - kick.bend) < 1.3f) kick = s;
        // Bringing the finger back to the start calls the touch off.
        if (kick == null || Math.hypot(curX - downX, curY - downY) < Math.min(0.07f * span(), 0.6f * Math.max(0.05f * span(), reach))) { kick = null; if (stopped) recentre(); return; }
        strike(kick);
    }

    /** The width of the screen, or on wide screens a width that keeps gestures the same size to the hand. */
    private float span() { return Math.min(w.cam.w, w.cam.h * 0.6f); }
    /** The furthest the finger has been from where it went down. */
    private float reach;

    void cancel() { finds = -1; finger = second = early = -1; drawing = looking = false; kick = null; }

    /** While drawing in a close view, the view follows the finger to the edge. */
    private void follow(float dt) {
        if (!drawing) return;
        Camera c = w.cam;
        float ex = curX < 0.10f * c.w ? curX / (0.10f * c.w) - 1 : curX > 0.90f * c.w ? 1 - (c.w - curX) / (0.10f * c.w) : 0, ey = curY < 0.20f * c.h ? 1 - curY / (0.20f * c.h) : curY > 0.94f * c.h ? -1 : 0;
        float[] g = c.project(0, 2.6f, 0);
        // No need to look past the goal.
        if (g[2] > 0 && g[1] > 0.16f * c.h) ey = Math.min(0, ey);
        if (ex == 0 && ey == 0) return;
        float v = (3 + cam[1] * 0.9f) * dt, sy = (float) Math.sin(cam[3]), cy = (float) Math.cos(cam[3]);
        slide((ex * cy - ey * sy) * v, (-ex * sy - ey * cy) * v);
    }

    /** Where the line last pointed when it was worked out whether the ball goes along the ground or through the air. */
    private float choseX, choseZ, choseB;
    private boolean choseShot, choseLift;
    private Field choseOn;
    /** Along the ground or through the air: played through only when the finger has really moved, so that the line keeps up with it. */
    private void settle(Kick k) {
        if (choseOn == pre && choseShot == k.shot && !k.shot && Math.hypot(k.tx - choseX, k.tz - choseZ) < 0.35f && Math.abs(k.bend - choseB) < 0.2f) { k.lift = choseLift; pre.judge(k); return; }
        pre.choose(k, air);
        choseOn = pre; choseShot = k.shot; choseLift = k.lift; choseX = k.tx; choseZ = k.tz; choseB = k.bend;
    }

    /** Turns the drawn line into a touch. */
    void shape() {
        if (!drawing || pre == null) return;
        Camera c = w.cam;
        float[] b = c.project(pre.ballX, pre.ballY, pre.ballZ);
        float bx = b[0], by = b[1], ex = curX, ey = curY;
        if (Math.hypot(ex - bx, ey - by) < 0.05f * span()) { kick = null; overGoal = false; finds = -1; return; }
        Kick k = new Kick();
        float[] d = c.ray(ex, ey);
        float gx = 0, gy = 9, dx = d[0], dy = d[1], dz = d[2], groundZ = -99;
        if (dz < -0.02f) { float s = -c.z / dz; gx = c.x + dx * s; gy = c.y + dy * s; }
        if (dy < -0.005f) groundZ = c.z - dz * c.y / dy;
        // Anything drawn to the goal or past it is a shot.
        // From far away the foot of the goal is only a few pixels high, and a finger just below it means it too.
        if (groundZ >= 0.10f && Math.abs(gx) < Flight.GW + 0.4f) { d = c.ray(ex, ey - 0.03f * span()); if (d[1] >= -0.005f || c.z - d[2] * c.y / d[1] < 0.10f) groundZ = 0; }
        boolean goal = dz < -0.02f && groundZ < 0.10f && Math.abs(gx) < Flight.GW + 2.4f;
        if (goal) {
            k.shot = true; k.tz = 0;
            float ax = Math.abs(gx);
            k.tx = ax > 3.46f && ax < 3.62f ? Math.signum(gx) * 3.46f : gx;
            k.ty = Math.max(0.13f, gy > 2.24f && gy < 2.80f ? 2.24f : Math.min(4.2f, gy));
        } else if (c.ground(ex, ey) && c.out[1] > 0.6f) { k.tx = Math.max(-29.4f, Math.min(29.4f, c.out[0])); k.tz = Math.min(47, c.out[1]); }
        else { float s = dz < -0.02f ? (0.6f - c.z) / dz : 0; k.tx = Math.max(-29.4f, Math.min(29.4f, c.x + dx * s)); k.tz = 0.6f; }
        if (goal != overGoal) { overGoal = goal; if (goal) os.tick(0.2f); }
        // How far the line bows out from a straight one, in pixels at its middle. A line begun beside the ball is eased onto it.
        for (int i = 0; i < pn; i++) { float[] q = c.project(trailP[i * 3], trailP[i * 3 + 1], trailP[i * 3 + 2]); px[i] = q[0]; py[i] = q[1]; }
        float lx = ex - bx, ly = ey - by, len2 = lx * lx + ly * ly, len = (float) Math.sqrt(len2), a = 0, bb = 0, ox = px[0] - bx, oy = py[0] - by;
        for (int i = 1; i <= pn; i++) {
            float qx = (i == pn ? ex : px[i]) - bx, qy = (i == pn ? ey : py[i]) - by, u = Math.max(0, Math.min(1, (qx * lx + qy * ly) / len2)), e = (1 - u) * (1 - u);
            qx -= ox * e; qy -= oy * e;
            float q = 4 * u * (1 - u), side = (qx * -ly + qy * lx) / len, hop = (float) Math.hypot((i == pn ? ex : px[i]) - px[i - 1], (i == pn ? ey : py[i]) - py[i - 1]);
            a += side * q * hop; bb += q * q * hop;
        }
        float bow = bb > 0 ? a / bb : 0, dead = 0.025f * len;
        bow = Math.abs(bow) < dead ? 0 : bow - Math.signum(bow) * dead;
        // What one metre of bend looks like from here.
        float mx = (pre.ballX + k.tx) / 2, mz = (pre.ballZ + k.tz) / 2, wx = k.tx - pre.ballX, wz = k.tz - pre.ballZ, wl = (float) Math.sqrt(wx * wx + wz * wz), my = k.shot ? k.ty * 0.5f : 0.1f;
        b = c.project(mx, my, mz);
        float qx = b[0], qy = b[1];
        b = c.project(mx - wz / wl, my, mz + wx / wl);
        float per = ((b[0] - qx) * -ly + (b[1] - qy) * lx) / len;
        k.bend = Math.abs(per) > 1 ? bow / per : 0;
        float lim = Math.max(Flight.maxBend(wl, k, false, f.boots), k.shot ? 0 : Flight.maxBend(wl, new Kick(0, 0, 0, 0, true, false), false, f.boots));
        k.bend = Math.max(-lim, Math.min(lim, k.bend));
        k.snap();
        settle(k);
        // An awkward touch is an unsteady one: the line swings about where the finger points, slowly enough to let go at the right moment.
        float hard = Math.max(0, pre.touch.hard - 0.04f);
        if (hard > 0) {
            float in = Math.min(1, sway * 4), a1 = hard * in * (float) Math.sin(sway * 2.9f), b2 = hard * in * (float) Math.sin(sway * 2.1f);
            if (k.shot) { k.tx += 1.9f * a1; k.ty = Math.max(0.13f, k.ty + 0.8f * b2); }
            else { float most = Math.min(2.8f, 0.15f * wl); k.tx = Math.max(-29.4f, Math.min(29.4f, k.tx - wz / wl * most * a1)); k.tz = Math.max(0.6f, Math.min(47, k.tz + wx / wl * most * a1)); }
            k.snap();
            settle(k);
        }
        kick = k;
        // Which team-mate this pass would reach, rivals left aside.
        int was = finds;
        finds = k.shot ? -1 : pre.finds(aim);
        findsAt = pre.when(aim, finds);
        if (finds >= 0 && finds != was && !pre.offside(finds)) { os.tick(0.3f); snd.play(Sound.TAP, 0.35f, pan(aim.x[findsAt]), 1.5f); }
    }

    private int finds = -1, findsAt;
    /** Seconds since the line was begun. */
    private float sway;
    private final Flight loose = new Flight();

    /** The free end of the ribbon stirs beside the ball, asking to be pulled; on the very first move it reaches for the goal by itself. */
    private void looseEnd(float show) {
        float bx = reel.ball(s, 0), by = reel.ball(s, 1), bz = reel.ball(s, 2);
        // A ball still on its way is played where it meets the foot: dashes lead there, and the line starts from there.
        if (Math.hypot(pre.ballX - bx, pre.ballZ - bz) > 1.4f) { w.dashes(bx, bz, pre.ballX, pre.ballZ, 0, ribbon.base, 0.7f * show); bx = pre.ballX; by = pre.ballY; bz = pre.ballZ; }
        boolean whole = level == 0 && !save.solved(0);
        float dx = (whole ? 0 : -bx * 0.75f) - (whole ? bx : 0), dz = -bz, d = (float) Math.sqrt(dx * dx + dz * dz);
        float beat = t % 2.6f, grow = Math.min(1, beat / 1.3f), fade = Math.min(1, (2.6f - beat) * 3);
        grow = grow * grow * (3 - 2 * grow);
        float len = whole ? (d - 0.3f) * grow : (1.5f + 0.25f * (float) Math.sin(w.time * 2.4f)) * Math.max(1, Math.min(1.8f, (float) Math.hypot(w.cam.x - bx, w.cam.z - bz) / 13));
        // Chosen to go through the air: it stands over the grass in an arch, with its shade below, until the next tap.
        if (air > 0) len *= 1.9f;
        loose.n = 40;
        for (int i = 0; i < 40; i++) {
            float u = i / 39f, o = u * len, side = (whole ? 0.10f : 0.16f) * (float) Math.sin(u * (whole ? 9 : 5) - w.time * 3.2f) * u;
            loose.x[i] = bx + dx / d * o - dz / d * side; loose.z[i] = bz + dz / d * o + dx / d * side;
            loose.y[i] = by + hopped() * (1 - u) + (whole ? 0.9f * u * grow : air > 0 ? 5.6f * u * (1 - u) : air < 0 ? 0 : 0.22f * u + 0.10f * (float) Math.sin(w.time * 2.4f + u * 3) * u);
        }
        if (air > 0) w.ribbonShade(loose, 0, 39, 0.5f * show);
        w.ribbon(loose, 0, 39, 0.10f, ribbon.base, show * (whole ? fade : 0.95f), 0);
        if (whole && beat < 2.3f) w.spot(loose.x[39], loose.z[39], 0.35f, 0xFFFFFF, 0.8f * fade, true);
    }

    /** The line as it is seen: out of the ball as it lies now, round into the touch that will be made. */
    private final Flight seen = new Flight();
    private Flight from(Flight f) {
        int k = Math.min(9, Math.max(1, f.end));
        seen.n = Math.min(Flight.MAX, f.n + 6);
        float bx = reel.ball(s, 0), by = reel.ball(s, 1), bz = reel.ball(s, 2);
        for (int i = 0; i < seen.n; i++) {
            int j = Math.min(f.n - 1, Math.max(0, i - 6));
            float u = Math.min(1, i / (k + 6f)), q = 1 - u;
            boolean in = i < k + 6;
            seen.x[i] = in ? q * q * bx + 2 * q * u * f.x[0] + u * u * f.x[k] : f.x[j];
            seen.y[i] = in ? q * q * by + 2 * q * u * f.y[0] + u * u * f.y[k] : f.y[j];
            seen.z[i] = in ? q * q * bz + 2 * q * u * f.z[0] + u * u * f.z[k] : f.z[j];
        }
        seen.end = Math.min(seen.n - 1, f.end + 6);
        return seen;
    }

    /** For the desktop tools. */
    void play(Kick k) { pre.choose(k); strike(k); }

    /** The line last struck, and the step at which the boot meets the ball. */
    private Flight line;
    private int lineAt;

    private void strike(Kick k) {
        air = 0; hop = 9;
        kicks.add(k);
        pre.judge(k);
        line = pre.flight;
        lineAt = reel.n - 1 + f.lead();
        faced = to[3]; cutShort = false;
        int result = pre.result, when = pre.when;
        reel.strike(k);
        f = reel.field;
        state = FLY;
        t = 0;
        kick = null;
        early = -1;
        spin = 0;
        moved = false;
        if (reel.over < 0 && reel.spilt < 0) {
            // Head for the next view while the ball is on its way.
            frameFor(f, to);
            nextX = to[0]; nextZ = to[2];
            camRate = Math.max(2.2f, Math.min(4.6f, 330f / (reel.n - s)));
            // Round a wide corner it takes its time.
            float round = Math.abs(near(to[3], cam[3]) - cam[3]);
            if (round > 0.9f) camRate = Math.min(camRate, 3.6f / round);
        } else if (cutShort = reel.spilt >= 0 && Math.hypot(reel.ball(reel.spilt, 0) - reel.ball(s, 0), reel.ball(reel.spilt, 2) - reel.ball(s, 2)) < 14) {
            // It never gets there: no going ahead of it.
            System.arraycopy(cam, 0, to, 0, 5); camRate = 1.5f;
        } else {
            // Closing in on where it is going, unhurried, so that the ball is seen to do the moving.
            float q = k.shot ? 0.38f : 0.14f, ex = line.x[when], ez = Math.max(k.shot ? 0 : 4, line.z[when]);
            to[0] = cam[0] + (ex - cam[0]) * q; to[2] = cam[2] + (ez - cam[2]) * q; to[1] = Math.max(2.6f, cam[1] * (1 - q * 0.95f)); to[4] = cam[4] + (k.shot ? 0.10f : 0.03f);
            float dx = ex * 0.8f - to[0], dz = ez - to[2];
            to[3] = cam[3] + Math.max(-0.5f, Math.min(0.5f, (near((float) Math.atan2(-dx, -dz), cam[3]) - cam[3]) * 0.6f));
            camRate = 1.5f;
        }
    }

    private float pan(float x) { return Math.max(-1, Math.min(1, x / 24)); }

    // ---- Taking touches back -----------------------------------------------------------------------------------

    boolean canUndo() { return state == AIM && reel.marks() > 1 && !replay; }

    /** For the automatic checks. */
    Kick lastKick() { return kicks.isEmpty() ? null : kicks.get(kicks.size() - 1); }
    int touches() { return kicks.size(); }
    float shown(int c) { return reel.ball(s, c); }
    boolean partying() { return faces; }
    float ballX() { return pre.ballX; }
    float ballZ() { return pre.ballZ; }

    /** Runs the last touch backwards and gives it back. */
    void rewind() {
        if (kicks.isEmpty() || replay) return;
        first = false;
        kicks.remove(kicks.size() - 1);
        state = BACK;
        still = false;
        t = 0;
        cancel();
        moved = false;
        frameFor(reel.then(kicks.size()), to);
        camRate = 3.2f;
        snd.play(Sound.REWIND, 0.5f, 0, 1);
    }

    void again() {
        first = kicks.isEmpty() && first;
        int l = losses;
        boolean fst = first;
        begin(part);
        losses = l; first = fst;
    }

    void showWay() {
        hint = true;
        first = false;
        again();
    }

    private static final Kick[] NONE = {};
    /** The way the move was made for, as long as it has not been lost and won back. */
    private Kick[] way() { return f.astray ? NONE : parts[part].way; }

    /** The suggested touch, when the player is still on the suggested way. */
    private Kick suggestion() {
        if (!hint || state != AIM) return null;
        Kick[] way = way();
        return kicks.size() < way.length ? way[kicks.size()] : null;
    }

    // ---- Every frame -------------------------------------------------------------------------------------------

    /** Works out everybody's bones up to a step of the film. */
    private void pose(int upto) {
        upto = Math.min(upto, reel.n - 1);
        for (int i = posed + 1; i <= upto; i++) {
            if ((i + 1) * BODY > poses[0].length) for (int k = 0; k < poses.length; k++) poses[k] = Arrays.copyOf(poses[k], poses[k].length * 2);
            // Going on from a place it has been to before, the new film is eased onto the old.
            float q = seam >= 0 && i < seam + 20 ? (i - seam) / 20f : 1;
            for (int k = 0; k < motion.length; k++) {
                float lx = reel.ball(i, 0), ly = reel.ball(i, 1), lz = reel.ball(i, 2);
                if (reel.over >= 0 && f.result == Field.GOAL && f.men[k].ours && i > reel.over + 25) {
                    // The scorer looks up at the people on the bank, everybody else at the scorer and then the same way.
                    Track q0 = reel.who[f.striker()];
                    boolean out = k == f.striker() || i > reel.over + 230 + k * 9;
                    lx = out ? f.feastX * 1.1f + 1 : q0.x(i); ly = 1.6f; lz = out ? f.feastZ + 9 : q0.z(i);
                }
                motion[k].sees(reel, i, k);
                motion[k].step(reel.who[k], i, reel.acts, k, lx, ly, lz);
            }
            for (int k = 0; k < motion.length; k++) falls[k] = motion[k].fall;
            flesh.step(bones, falls);
            int has = reel.held(i);
            flesh.carry(reel, i, bones);
            for (int k = 0; k < motion.length; k++) {
                float[] o = bones[k], p = poses[k];
                for (int j = 0, at = i * BODY; j < BODY; j++, at++) p[at] = q < 1 ? p[at] + (o[j] - p[at]) * q : o[j];
            }
            posed = i;
        }
    }

    private boolean faces, netted;

    /** How many steps before a decision the lines appear and the ball can be played. */
    private static final int EARLY = 24;

    /** Lets time run: at its own pace while things happen, and ever more slowly up to a decision. */
    private void run(float dt) {
        boolean open = reel.over < 0;
        float left = reel.n - 1 - s, want = 1;
        // Everybody comes to rest just where the touch will be judged from.
        if (open) want = left > 0.5f ? Math.min(1, left / 22) : 0.05f * left;
        if (state == INTRO && left > 45) want = boost;
        if (replay && !faces && !foe) { Act a = strikes(true); if (a != null && s > a.at - 16 && s < Math.max(a.at + 14, reel.over + 16)) want = 0.38f; }
        if (!open && s > reel.over + 900) want = 0;
        pace = want < pace ? want : Math.min(want, pace + dt * 5);
        float was = s;
        s += pace * Math.min(dt, 0.1f) * Flight.RATE;
        if (open) s = Math.min(s, reel.n - 1);
        else reel.after((int) s + 40);
        while (heard < (int) s) hear(++heard);
    }

    private void hear(int i) {
        for (Act a : reel.acts) if (a.at == i && i < a.off) {
            float x = pan(a.x);
            switch (a.kind) {
                case Act.KICK: { boolean hard = a.power > 0.6f; 
                    // Flat and dull off the inside of the foot, short and light off heel, toe or sole.
                    float tone = a.touch == null ? 1 : a.touch.how == Touch.INSIDE ? 0.93f : a.touch.how == Touch.HEEL || a.touch.how == Touch.OUTSIDE ? 1.10f : a.touch.how == Touch.SOLE || a.touch.how == Touch.CHIP ? 1.18f : a.touch.how == Touch.TOE ? 1.14f : 1;
                    snd.play(a.touch != null && a.touch.how == Touch.SOLE ? Sound.TOUCH : hard ? Sound.SHOT : Sound.KICK, 0.40f + 0.55f * a.power, x, (0.92f + 0.14f * a.power) * tone); os.tick(hard ? 0.8f : 0.45f); w.turf(a.x, a.z, a.dx, a.dz, a.power); break; }
                case Act.HEAD: snd.play(Sound.TOUCH, 0.75f, x, 0.86f); os.tick(0.45f); break;
                case Act.NUDGE: snd.play(Sound.TOUCH, 0.18f, x, 1.12f); break;
                case Act.TRAP: case Act.CHEST: snd.play(Sound.TOUCH, 0.4f, x, 1); os.tick(0.25f); break;
                case Act.SLIDE: w.turf(a.x, a.z, a.dx, a.dz, 1); snd.play(Sound.TOUCH, 0.7f, x, 0.8f); break;
                case Act.BLOCK: snd.play(Sound.TOUCH, 0.7f, x, 0.8f); break;
                case Act.POST: snd.play(Sound.POST, 0.9f, x, 1); os.tick(1); break;
                default: if (Math.abs(reel.ball(i, 0) - a.x) + Math.abs(reel.ball(i, 1) - a.y) < 0.8f) snd.play(Sound.SAVE, 0.7f, x, 1);
            }
        }
        float a = reel.ball(i - 2, 1), b = reel.ball(i - 1, 1), c = reel.ball(i, 1);
        if (b - a < -0.03f && c - b > 0.005f && b < 0.5f) snd.play(Sound.BOUNCE, Math.min(0.5f, (a - b) * 4), pan(reel.ball(i, 0)), 1);
        if (!netted && reel.over >= 0 && i >= reel.over && f.result == Field.GOAL && reel.ball(i, 2) < -0.8f) { netted = true; snd.play(Sound.NET, 0.8f, pan(reel.ball(i, 0)), 1); }
    }

    /** The film has come to a decision, or to the end of the attack. */
    private void settle() {
        t = 0;
        if (reel.over < 0) {
            state = AIM;
            air = 0; hop = 9;
            ready();
            if (!moved) { frameFor(f, to); camRate = 4; }
            // A finger already waiting at the ball goes straight on to the next line.
            if (early >= 0) { int id = early; early = -1; if (nearBall(earlyX, earlyY)) { down(id, earlyX, earlyY); move(id, lateX, lateY); } else if (nearBall(lateX, lateY)) down(id, lateX, lateY); }
            return;
        }
        if (f.result == Field.GOAL) {
            state = GOAL;
            if (foe) { snd.play(Sound.SIGH, 0.6f, 0, 1); snd.play(Sound.WHISTLE, 0.3f, 0, 1); return; }
            snd.play(Sound.CHEER, 0.7f, 0, 1);
            snd.play(Sound.GOAL, 0.6f, 0, 1);
            snd.lift();
            os.tick(1);
            w.confetti(reel.ball(s, 0) * 0.6f, 1.6f, 0.4f, ribbon.a, w.island.accent);
            fans(Man.ARMS_UP);
            if (!replay) {
                StringBuilder b = new StringBuilder();
                for (Kick k : kicks) b.append(b.length() > 0 ? " " : "").append(k);
                done.add(b.toString());
            }
        } else {
            state = LOST;
            lost = f.result;
            losses++;
            still = false;
            if (f.result == Field.OFFSIDE) snd.play(Sound.WHISTLE, 0.5f, 0.6f, 1.08f);
            else if (f.result != Field.CUT) snd.play(Sound.SIGH, 0.35f, 0, 1);
            os.tick(0.4f);
        }
    }

    /** Back at the moment the ball was played, seen along the line by the linesman's eye: there it is. */
    private boolean still;

    private void proof() {
        still = true;
        s = reel.mark(kicks.size() - 1);
        // From the side where whoever set the line is behind the one who was beyond it.
        float set = reel.ball(s, 0), near = 0.5f;
        for (int i = 0; i < f.men.length; i++) if (!f.men[i].ours) { float d = Math.abs(at(i, 1) - f.drawn); if (d < near) { near = d; set = at(i, 0); } }
        float way = f.strayX > set ? 1 : -1, off = f.drawn - f.strayZ, d = Math.max(7.5f, 5.5f + off * 1.1f / (lens * w.cam.aspect()) * 0.6f);
        to[3] = way * 1.45f; to[4] = -0.07f; to[1] = 2.5f;
        to[0] = f.strayX + (float) Math.sin(to[3]) * d; to[2] = (f.drawn + f.strayZ) / 2 + 0.2f + (float) Math.cos(to[3]) * d;
        cut();
        moved = false;
    }

    /** All parts finished: the touches used, ready to be stored. */
    String record() {
        StringBuilder b = new StringBuilder();
        for (String s : done) b.append(b.length() > 0 ? "/" : "").append(s);
        return b.toString();
    }

    /** A goal of ours, and the celebration after it. */
    boolean cheering() { return state == GOAL && !foe || state == DONE; }

    void frame(float dt) {
        t += dt;
        if (drawing) sway += dt;
        // The band plays up while things happen, and gives room for a thought.
        snd.heat = state == AIM ? drawing ? 0.35f : 0.5f : state == LOST ? 0.2f : 1;
        w.begin(dt);
        if (state == BACK) {
            int back = reel.mark(kicks.size());
            s -= dt * 60 * (2.6f + Math.min(3, t * 5));
            if (s <= back - 6) {
                s = back - 6;
                reel.back(kicks.size());
                f = reel.field;
                heard = (int) s; pace = 0;
                seam = Math.max(0, back - 36);
                if (seam == 0) seam = -1;
                posed = Math.max(-1, back - 37);
                for (int i = 0; i < motion.length; i++) { motion[i] = new Motion(shapes[i], looks[i].tall, i + part * 5); bones[i] = motion[i].out; }
                flesh.reset();
                netted = false;
                settle();
            }
        } else if (state == LOST && lost == Field.OFFSIDE && t > 0.75f) {
            if (!still) proof();
        } else {
            run(dt);
            if (state == INTRO || state == FLY) {
                Act a = strikes(false);
                if (reel.over >= 0 ? s >= reel.over : reel.n - 1 - s <= EARLY && (a == null || s > Math.min(a.at + 6, reel.n - 6))) settle();
            }
        }
        if (foe && state == GOAL && t > 3.4f || foe && state == LOST) answered();
        if (state == GOAL && !faces && t > (foe ? 1.0f : 1.35f)) toFaces();
        if (state == GOAL && t > 5.0f) {
            if (part + 1 < parts.length) { told = false; begin(part + 1); } else state = DONE;
        }
        if (spin != 0 && !looking && state == AIM) { pivot(hub); turn(hub[0], hub[1], spin * dt * 60); spin *= (float) Math.exp(-dt * 7); if (Math.abs(spin) < 0.0005f) spin = 0; }
        direct(dt);
        camera(dt);
        follow(dt);
        shape();
        draw(dt);
    }

    private static final List<Act> NOBODY = new ArrayList<Act>();

    private void draw(float dt) {
        int n = f.men.length, step = (int) s;
        float u0 = s - step, bx = reel.ball(s, 0), by = reel.ball(s, 1), bz = reel.ball(s, 2);
        pose(step + 1);
        hop += dt;
        w.ballAt(bx, by + hopped(), bz);
        if (netted && !faces) w.netPress(bx, by, bz);
        w.close(faces || replay && shot == 2);
        for (int i = 0; i < n; i++) {
            float[] p = poses[i], o = shown[i];
            int a = Math.min(step, posed) * BODY, b = Math.min(step + 1, posed) * BODY;
            for (int j = 0; j < BODY; j++) o[j] = p[a + j] + (p[b + j] - p[a + j]) * u0;
            // Nobody walks across the lens.
            // But whoever plays the ball, or is anywhere near it, is seen doing so.
            if (state != AIM && w.cam.y < 3.5f && !plays(i)) {
                float near = Math.hypot(at(i, 0) - bx, at(i, 1) - bz) < 3 ? 0.9f : 2.7f;
                if (Math.hypot(at(i, 0) - w.cam.x, at(i, 1) - w.cam.z) < near) continue;
            }
            feel(i, dt);
            w.person(o, looks[i], at(i, 0), at(i, 1), i, face[i][0], face[i][1], face[i][2], face[i][3]);
        }
        crowdAt++;
        for (int i = 0; i < crowd.length; i++) {
            if ((crowdAt + i) % 2 == 0 || crowdAt < 3) crowd[i].step(stand[i], 1000 + crowdAt, NOBODY, -9, bx, by, bz);
            w.person(crowd[i].out, crowdLook[i], fans[i].x, fans[i].z, 28 + i, 0.25f, state == GOAL || state == DONE ? 0.8f : 0, 0, 0);
        }
        linesman(bx, by, bz);
        behind(bx, by, bz);
        w.scenery();
        w.treads();
        int chalk = 0xFFFFFF;
        boolean guides = state == AIM && !replay;
        float show = guides ? Math.min(1, t * 4) : 0;
        if (guides) {
            boolean rings = save.get("rings", 1) == 1;
            float line = Math.min(level(), pre.level + 1), pull = 1e9f;
            // The line and the flags stand for the picture in which everybody has come to rest, so they wait for it.
            float still = show * Math.max(0, Math.min(1, 1.2f - (reel.n - 1 - s) / 8));
            for (int i = 0; i < n; i++) {
                Man m = f.men[i];
                // The ground a rival covers only shows clearly where the line being drawn comes near it; nor does anybody matter
                // who has been beaten or left behind.
                if (!m.ours && !m.keeper && rings && !m.beaten() && at(i, 1) < f.ballZ + 2) {
                    float near = drawing && kick != null ? Math.max(0, Math.min(1, (beside(aim, at(i, 0), at(i, 1)) - f.cover() - 0.8f) / 2.5f)) : 0.72f;
                    w.guard(at(i, 0), at(i, 1), m.wall ? 0.5f : f.cover(), w.island.id == 7 ? 0xE8E4F4 : w.island.ink, (0.38f - 0.27f * near) * show);
                }
                if (!m.ours || i == f.holder) continue;
                if (m.z > line - 9) pull = Math.min(pull, m.z - line);
                if (pre.offside(i)) {
                    // Beyond the last defender: no use to anybody. The flag stands on their own head, and they in a ring of its colour.
                    w.spot(at(i, 0), at(i, 1), finds == i ? 0.95f : 0.66f, FLAG, 0.75f * still, true);
                    pennant(i, finds == i ? 1.4f : 1, still);
                    continue;
                }
                // Everyone on your side stands in the colour of your ribbon; whoever the pass being drawn will find lights up.
                boolean lit = finds == i;
                w.spot(at(i, 0), at(i, 1), lit ? 0.95f : 0.66f, OURS, (lit ? 1 : drawing ? 0.30f : 0.48f) * show, true);
                if (lit) w.spot(at(i, 0), at(i, 1), 0.95f, OURS, 0.40f * show, false);
                if (f.touches + 1 >= m.from && m.running()) {
                    float x = at(i, 0), z = at(i, 1), u = 0, a = (lit ? 0.8f : drawing ? 0.25f : 0.42f) * show;
                    for (int k = m.at; k * 2 < m.route.length; k++) {
                        float rx = m.route[k * 2], rz = m.route[k * 2 + 1];
                        w.dashes(x, z, rx, rz, u, OURS, a);
                        u += Math.hypot(rx - x, rz - z);
                        if (k * 2 + 2 >= m.route.length) w.head(rx, rz, rx - x, rz - z, 0.48f, OURS, a * 1.2f);
                        x = rx; z = rz;
                    }
                }
            }
            // The offside line, whenever somebody is close enough to it to care.
            if (pull < 2.5f) chalk(line, (pull < -0.3f ? 0.85f : 0.42f) * still);
            float hx = at(f.holder, 0), hz = at(f.holder, 1);
            w.spot(hx, hz, 0.92f + 0.05f * (float) Math.sin(w.time * 3), OURS, 0.62f * show, true);
            w.spot(hx, hz, 0.88f, OURS, 0.16f * show, false);
            if (!drawing && suggestion() == null) looseEnd(show);
            Kick s = suggestion();
            if (s != null && !drawing) {
                pre.judge(s);
                w.ribbon(aim, 0, aim.end, 0.10f, 0xFFF1B8, 0.45f + 0.15f * (float) Math.sin(w.time * 3), 0);
                if (!s.shot) w.spot(s.tx, s.tz, 0.8f, 0xFFF1B8, 0.8f, true);
            }
        }
        if (drawing && kick != null) {
            if (finds >= 0 && !pre.offside(finds)) { w.spot(aim.x[findsAt], aim.z[findsAt], 0.62f, 0xFFFFFF, 0.95f, true); w.spot(aim.x[findsAt], aim.z[findsAt], 0.55f, OURS, 0.8f, false); }
            else if (!kick.shot) w.spot(aim.x[aim.end], aim.z[aim.end], 0.55f, chalk, 0.8f, true);
            if (kick.shot) w.ribbonShade(aim, 0, aim.end, 0.22f);
        }
        w.ballShade();
        if (state == LOST && still) {
            chalk(f.drawn, 0.95f);
            w.spot(f.strayX, f.strayZ, 0.66f, FLAG, 0.75f, true);
            pennant(f.who, 1.2f, 1);
        }
        w.marks(ribbon.style, ribbon.a, ribbon.b, false);
        w.people();
        w.drawBall();
        // Whatever way they stand, the ball that is to be touched shows through.
        if (state == AIM) w.ballThrough(0.55f);
        if (drawing && kick != null) {
            Flight aim = from(this.aim);
            // A pass is drawn on the grass, so its line lies there, exactly under the finger; a thin arc above it shows a ball in the air.
            w.ribbon(aim, 0, aim.end, 0.125f, ribbon.base, 1, 0, !kick.shot);
            if (!kick.shot) {
                float top = 0;
                for (int i = 0; i <= aim.end && i < aim.n; i++) top = Math.max(top, aim.y[i]);
                if (top > 0.6f) w.ribbon(aim, 0, aim.end, air > 0 ? 0.07f : 0.05f, 0xFFFFFF, 0.85f, 0);
            }
            if (!kick.shot) w.ribbon(aim, aim.end, Math.min(aim.n - 1, aim.end + 26), 0.06f, ribbon.base, 0.35f, 0);
            w.marks(ribbon.style, ribbon.a, ribbon.b, true);
        } else if (!replay && line != null && (state == FLY || state == GOAL && t < 0.5f)) {
            // The line that was drawn stays, and the ball uses it up.
            float q = s - lineAt;
            int at = q < 0 ? 0 : Math.min((int) q, line.n - 1);
            if (at < line.end) w.ribbon(line, at, line.end, 0.07f, ribbon.base, 0.55f, 0);
            w.marks(ribbon.style, ribbon.a, ribbon.b, false);
        }
        w.particles();
    }

    private final Flight across = new Flight();

    /** A line in the colour of the flags, unlike the chalk of the pitch, from one side of the pitch to the other. */
    private void chalk(float z, float a) {
        across.n = 31;
        for (int i = 0; i < 31; i++) { across.x[i] = -30 + 2 * i; across.y[i] = 0; across.z[i] = z; }
        w.ribbon(across, 0, 30, 0.05f, FLAG, a, 0, true);
    }

    /** A little flag on a stick, stirring in the wind, right on somebody's head wherever they lean. */
    private void pennant(int i, float size, float a) { shapes[i].crown(shown[i], crown); flag(crown[0], crown[1] - 0.02f, crown[2], 0, 1, 0, 0.55f * size, a); }
    private final float[] crown = new float[3];

    private void flag(float x, float y, float z, float ux, float uy, float uz, float l, float a) {
        across.n = 2;
        across.x[0] = x; across.y[0] = y; across.z[0] = z; across.x[1] = x + ux * l; across.y[1] = y + uy * l; across.z[1] = z + uz * l;
        w.ribbon(across, 0, 1, 0.022f, 0x3A2F33, a, 0);
        float n = (float) Math.sin(cam[3]), c = (float) Math.cos(cam[3]);
        across.n = 6;
        for (int i = 0; i < 6; i++) {
            float d = i * 0.13f * l, b = 0.05f * l * (float) Math.sin(w.time * 6 - i * 0.9f) * i / 5;
            across.x[i] = x + ux * l * 0.76f + c * d; across.y[i] = y + uy * l * 0.76f + b - d * 0.10f; across.z[i] = z + uz * l * 0.76f - n * d;
        }
        w.ribbon(across, 0, 5, 0.20f * l, FLAG, a, 0);
    }
    static final int FLAG = 0xE4572E;

    /** The offside line as the players stand at the moment shown. */
    private float level() {
        float a = 1e9f, b = 1e9f;
        for (int i = 0; i < f.men.length; i++) if (!f.men[i].ours) { float z = at(i, 1); if (z < a) { b = a; a = z; } else if (z < b) b = z; }
        return Math.max(0, Math.min(Math.min(b, reel.ball(s, 2)), 47));
    }

    /** They shift across with the ball, a few steps up when it is far away, and watch it. */
    private void behind(float bx, float by, float bz) {
        if (!w.farSeen()) return;
        float back = 0;
        for (Man m : f.men) back = Math.max(back, m.z);
        for (int i = 0; i < rest.length; i++) {
            Man m = rest[i];
            float x = REST[i][0] + bx * (i == 0 ? 0.08f : 0.28f), z = Math.max(back + 5, REST[i][1] + (bz - 25) * (i == 0 ? 0.06f : 0.22f)), dx = x - m.x, dz = z - m.z, d = (float) Math.hypot(dx, dz), v = d < 0.6f ? 0 : Math.min(3.2f, d * 0.7f);
            // Runs are cut short beyond the middle in play, so their steps are taken as if they were on this side of it.
            float here = m.z;
            m.z = 0; m.legs(d < 0.6f ? 0 : dx / d * v, d < 0.6f ? 0 : dz / d * v); m.z += here;
            m.mood = i == 0 || i == 4 ? Man.WAIT : Man.NONE;
            float want = (float) Math.atan2(bx - m.x, -(bz - m.z)) - m.face;
            while (want > Math.PI) want -= 2 * Math.PI; while (want < -Math.PI) want += 2 * Math.PI;
            m.face += want * 0.1f;
            restStand[i].cut(0); restStand[i].add(m);
            if ((crowdAt + i) % 2 == 0 || crowdAt < 3 || restMotion[i].out[4] == 0) restMotion[i].step(restStand[i], 1000 + crowdAt, NOBODY, -9, bx, by, bz);
            w.person(restMotion[i].out, restLook[foe ? 1 : 0][i], m.x, m.z, 38 + i, 0, 0, 0, 0);
        }
    }

    /** Steps by which the linesman is seen later than worked out, and how long yet to keep out of a corner taker's way. */
    private static final int AFTER = 20;
    private int sideOff;
    private boolean sideNew = true;

    private void linesman(float bx, float by, float bz) {
        boolean up = state == LOST && lost == Field.OFFSIDE;
        // Out of the way of whoever takes a corner over there.
        if (f.dead && f.ballX > 24 && f.ballZ < 3 || bx > 28.5f && bz < 1.5f && by < 0.2f) sideOff = 240; else if (sideOff > 0) sideOff--;
        float to = up ? f.drawn : level();
        if (sideOff > 0 && !up) to = Math.max(7, to);
        if (sideNew || sideStand.n > 9000) {
            // There already when a scene begins.
            if (sideNew) { side.z = to; side.vx = side.vz = 0; }
            sideStand.cut(0); sideMotion = new Motion(Body.of(sideLook.her), 0.98f, 5); sideNew = false;
            for (int i = 0; i < AFTER; i++) sideStand.add(side);
        }
        float d = to - side.z;
        side.legs((TOUCHLINE - side.x) * 2, Math.abs(d) < 0.35f ? 0 : Math.max(-6.5f, Math.min(6.5f, d * 2)));
        side.mood = up ? Man.FLAG : Man.WAIT;
        float want = Math.abs(side.vz) > 1.6f ? side.vz < 0 ? -0.5f : -2.64f : -1.5708f;
        side.face += (want - side.face) * 0.12f;
        // What is seen is a moment ago, so that the feet know where the body is going.
        sideStand.add(side);
        int i = sideStand.n - AFTER;
        sideMotion.step(sideStand, i, NOBODY, -9, bx, by, bz);
        float sx = sideStand.x(i), sz = sideStand.z(i);
        // Not in front of everything else.
        if (Math.hypot(sx - w.cam.x, sz - w.cam.z) < 7) return;
        w.person(sideMotion.out, sideLook, sx, sz, 37, 0, 0, 0, 0);
        float[] e = sideMotion.joint(Body.FARM), h = sideMotion.joint(Body.HAND);
        float x = h[0] - e[0], y = h[1] - e[1], z = h[2] - e[2], l = (float) Math.sqrt(x * x + y * y + z * z);
        x /= l; y /= l; z /= l;
        flag(h[0] + x * 0.07f, h[1] + y * 0.07f, h[2] + z * 0.07f, x, y, z, 0.75f, 1);
    }

    /** How far a place is from the line being drawn. */
    private static float beside(Flight g, float x, float z) {
        float d = 1e9f;
        for (int i = 0; i <= g.end && i < g.n; i += 2) d = Math.min(d, (float) Math.hypot(g.x[i] - x, g.z[i] - z));
        return d;
    }

    /** Faces follow what happens, each a little in their own time. */
    private void feel(int i, float dt) {
        float smile = 0, cheer = 0, sad = 0, effort = 0;
        Man m = f.men[i];
        boolean over = reel.over >= 0 && s >= reel.over;
        // Nobody holds one face for long: a shout comes and goes, at each one's own pace, with a plain face between.
        float since = (s - reel.over) / 60 - i * 0.17f % 0.5f, own = (float) Math.sin(since * (2.1f + i % 5 * 0.45f) + i * 1.9f);
        if (over && f.result == Field.GOAL) {
            if (m.ours) { cheer = Math.max(0, own) * 0.85f; smile = own < 0 ? 0.42f : 0.10f; if (i % 4 == 2) { cheer = 0; smile = 0.30f + 0.2f * own; } } else { smile = 0; sad = 0.45f + 0.25f * own; }
            if (since < 0) { smile = cheer = sad = 0; }
        } else if (over) {
            if (m.ours) { smile = 0; sad = (i == f.striker() ? 0.75f : 0.45f) + 0.15f * own; } else smile = i % 3 == 0 ? 0.35f : 0.05f;
        } else {
            int k = (int) s;
            Track q = reel.who[i];
            float v = (float) Math.hypot(q.vx(k), q.vz(k));
            effort = Math.max(0, Math.min(0.45f, (v - 4.5f) * 0.2f));
            for (Act a : reel.acts) if (a.man == i && s > a.at - 14 && s < a.at + 16 && a.kind != Act.NUDGE) effort = 0.9f;
            if (effort > 0.2f) smile = 0;
        }
        float e = 1 - (float) Math.exp(-dt * (5 + i % 4));
        float[] o = face[i];
        o[0] += (smile - o[0]) * e; o[1] += (cheer - o[1]) * e; o[2] += (sad - o[2]) * e; o[3] += (effort - o[3]) * e;
    }

    /** Where a shot being drawn will meet the goal line, for the little picture of the goal; null when not aiming at it. */
    Kick shot() { return drawing && kick != null && kick.shot ? kick : null; }
    int keeperShirt() { for (int i = 0; i < looks.length; i++) if (f.men[i].keeper) return looks[i].shirt; return Art.PAPER; }
    float keeperX() { for (int i = 0; i < f.men.length; i++) if (f.men[i].keeper) return at(i, 0); return 0; }

    String lostText() {
        switch (lost) {
            case Field.SAVED: return f.flight.length > 0 && kicks.get(kicks.size() - 1).shot ? "The keeper gets there" : "The keeper comes and claims it";
            case Field.CUT: return "Cut out on the way";
            case Field.LOOSE: { int i = reel.over; return i >= 0 && reel.ball(i, 1) < 9 && Ball.out(reel.ball(i, 0), reel.ball(i, 2)) ? "Out of play" : "They get there first"; }
            case Field.OFFSIDE: return "Offside";
            default: Kick k = kicks.get(kicks.size() - 1); return k.shot ? k.ty > Flight.GH ? "Over the bar" : "Just wide" : "Out of play";
        }
    }
}
