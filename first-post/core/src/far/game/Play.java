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
    Field f = new Field();
    private final List<Field> undo = new ArrayList<Field>();
    private final List<Kick> kicks = new ArrayList<Kick>();
    private final List<String> done = new ArrayList<String>();
    private String[] script;
    Look[] looks;
    boolean hint;
    private Gear.Ribbon ribbon;

    // Drawing. The trail is kept as places in the world, so it stays put while the camera moves.
    boolean drawing;
    private int finger = -1, second = -1, early = -1;
    private float downX, downY, curX, curY, twoX, twoY, earlyX, earlyY;
    private final float[] trailP = new float[600 * 3], px = new float[600], py = new float[600];
    private int pn;
    /** Everybody where they will be when the ball is struck, and what a touch from there would do. */
    private Field pre;
    Flight aim;
    Kick kick;
    private boolean overGoal, looking;
    /** The person has moved the camera away from where it would stand by itself. */
    boolean moved;

    // Smooth motion between the sixty steps a second.
    private float clock;
    private float[] prev = new float[0], now = new float[0];
    private final List<Man[]> film = new ArrayList<Man[]>();
    private final List<float[]> filmBall = new ArrayList<float[]>();
    private float filmAt;
    private Man[] shown = new Man[0];
    private final Man[] crowd = new Man[9];
    private final Look[] crowdLook = new Look[9];
    private final boolean[] cheer = new boolean[24], sad = new boolean[24], crowdCheer = new boolean[9];
    

    // Camera: where it stands, turn, tilt; and where it is heading.
    private final float[] cam = {0, 12, 40, 0, -0.34f}, to = {0, 12, 40, 0, -0.34f};
    private final float[] camV = new float[5];
    private float camRate = 4;

    Play(World w, Sound s, Platform os, Save save) {
        this.w = w; snd = s; this.os = os; this.save = save;
        for (int i = 0; i < crowd.length; i++) {
            Man m = crowd[i] = new Man();
            m.x = -17 + i * 4.3f + (i % 3) * 0.8f; m.z = -5.7f - (i % 2) * 0.9f; m.face = (float) Math.PI;
        }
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
        for (int i = 0; i < crowd.length; i++) crowdLook[i] = new Look(Gear.SKIN[(i * 3 + island.id) % 7], Gear.HAIR[(i * 2 + island.id) % 8], i * 5 % 8, Gear.KITS[(i * 5 + island.id * 2) % 17].shirt, Gear.KITS[(i * 7 + 3) % 17].second, i % 3 == 0 ? Look.CHECK : Look.PLAIN, 0x3A3F55, 0x8A7F78, 0x3A2F33, island.accent);
        for (Look l : crowdLook) { l.shirt = faint(l.shirt); l.shirt2 = faint(l.shirt2); l.shorts = faint(l.shorts); l.socks = faint(l.socks); l.boots = faint(l.boots); }
        begin(0);
    }

    /** Onlookers are printed in one pale ink, so that every strong colour on the screen is somebody in the game. */
    private int faint(int c) { int g = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 5 + (c & 255) * 2) / 10; return Art.Mix.of(Art.Mix.of(g << 16 | g << 8 | g, 0xEDE3CC, 0.62f), w.island.ink, 0.12f); }

    private void begin(int p) {
        part = p;
        f.set(parts[p].start);
        f.boots = replay ? bootsFor() : Gear.shoe(save).boots;
        undo.clear();
        kicks.clear();
        film.clear(); filmBall.clear();
        looks = new Look[f.men.length];
        shown = new Man[f.men.length];
        prev = new float[f.men.length * 3 + 3];
        now = new float[prev.length];
        int mates = 0, rivals = 0;
        for (int i = 0; i < looks.length; i++) {
            Man m = f.men[i];
            looks[i] = m.ours ? i == 0 ? Gear.hero(save) : Gear.mate(save, mates++ + w.island.id) : Gear.rival(save, w.island.id, rivals++, m.keeper);
            shown[i] = m.copy();
            w.rest(i);
        }
        Arrays.fill(cheer, false); Arrays.fill(sad, false); Arrays.fill(crowdCheer, false);
        grab(now); grab(prev);
        w.netRest();
        drawing = false;
        moved = wide = false;
        kick = null;
        state = INTRO;
        faces = false;
        t = 0;
        frameFor(f, to);
        // Arrive from a little higher and further back.
        System.arraycopy(to, 0, cam, 0, 5);
        cam[0] += (float) Math.sin(to[3]) * 9; cam[2] += (float) Math.cos(to[3]) * 9; cam[1] += 5; cam[4] -= 0.05f;
        Arrays.fill(camV, 0);
        camRate = 3.2f;
        ready();
        snd.play(Sound.WHISTLE, 0.35f, 0, 1);
    }

    /** Old moves replay with the boots they were made in. */
    private Boots bootsFor() {
        int i = save.get("boots" + level, 0);
        return Gear.SHOES[Math.max(0, Math.min(Gear.SHOES.length - 1, i))].boots;
    }

    // ---- Camera ------------------------------------------------------------------------------------------------

    /** The one colour that always means: yours. */
    private static final int OURS = 0xE0483C;
    static final float LENS = 0.60f;
    private final float[] see = new float[180];
    private int seeN;

    private void see(float x, float y, float z) { if (seeN < see.length - 2) { see[seeN++] = x; see[seeN++] = y; see[seeN++] = z; } }

    /**
     * Finds the closest view, looking roughly from the ball towards the goal, that shows the goal, the ball and everyone worth passing to.
     * For a given direction of looking, each edge of the picture is a plane, so the closest spot can be worked out directly.
     */
    private void frameFor(Field g, float[] out) {
        skip = 0;
        float all = frame(g, out);
        if (wide || all < 27) return;
        // Too many to show at a size worth looking at: leave out whoever costs the most, but never the person the move was made for.
        int keep = 0;
        Kick[] way = parts[part].way;
        if (kicks.size() < way.length) {
            Kick k = way[kicks.size()];
            float best = 1e9f;
            for (int i = 0; i < g.men.length; i++) if (g.men[i].ours && i != g.holder && !k.shot) {
                Man m = g.men[i];
                float d = (float) Math.hypot(m.x - k.tx, m.z - k.tz);
                for (int r = 0; r * 2 < m.route.length; r++) d = Math.min(d, (float) Math.hypot(m.route[r * 2] - k.tx, m.route[r * 2 + 1] - k.tz));
                if (d < best) { best = d; keep = 1 << i; }
            }
        }
        for (int turn = 0; turn < 3 && all > 27; turn++) {
            int who = -1, was = skip;
            float least = all * 0.88f;
            for (int i = 0; i < g.men.length; i++) {
                if (!g.men[i].ours || i == g.holder || (keep & 1 << i) != 0 || (was & 1 << i) != 0) continue;
                skip = was | 1 << i;
                float d = frame(g, out);
                if (d < least) { least = d; who = i; }
            }
            skip = who < 0 ? was : was | 1 << who;
            all = frame(g, out);
            if (who < 0) break;
        }
    }

    private int skip;
    /** Shows everybody, however small that makes them. */
    boolean wide;

    void widen() { wide = true; moved = true; frameFor(f, to); camRate = 4; }

    /** Team-mates outside the picture: which edge of the screen they are nearest to, as x and y in pixels, or null when in view. */
    float[] beyond(int i) {
        Man m = f.men[i];
        if (state != AIM || replay || !m.ours || i == f.holder) return null;
        float[] p = w.cam.project(m.x, 0.9f, m.z);
        float x = p[0], y = p[1], cw = w.cam.w, ch = w.cam.h;
        if (p[2] < 0.5f) { x = m.x > cam[0] ? cw + 9 : -9; y = ch * 0.8f; }
        if (x > -4 && x < cw + 4 && y > 0 && y < ch + 4) return null;
        return new float[]{Math.max(0, Math.min(cw, x)), Math.max(ch * 0.12f, Math.min(ch, y))};
    }

    /** The closest view of everyone not left out; returns how far the ball is from the camera. */
    private float frame(Field g, float[] out) {
        float bx = g.ballX, bz = g.ballZ;
        seeN = 0;
        see(-3.9f, 0, 0); see(3.9f, 0, 0); see(-3.7f, 2.7f, 0); see(3.7f, 2.7f, 0);
        see(bx - 1.2f, 0, bz + 0.6f); see(bx + 1.2f, 1.9f, bz);
        for (int i = 0; i < g.men.length; i++) {
            Man m = g.men[i];
            if (!m.ours || i == g.holder || (skip & 1 << i) != 0) continue;
            if (m.z < Math.max(bz + (m.from == 99 ? 14 : 8), 21)) { float room = m.from == 99 ? 4.2f : 2; see(m.x - room, 0, m.z); see(m.x + room, 1.9f, m.z); }
            if (g.touches + 1 >= m.from && m.running()) for (int k = m.at; k < m.at + 2 && k * 2 < m.route.length; k++) { see(m.route[k * 2] - 4, 0, m.route[k * 2 + 1]); see(m.route[k * 2] + 4, 0, m.route[k * 2 + 1]); }
        }
        float dx = -bx * 0.8f, dz = -bz - 5, base = Math.max(-0.8f, Math.min(0.8f, (float) Math.atan2(-dx, -dz))), best = 1e9f, depth = 0;
        float th = LENS * w.cam.aspect() * 0.86f, up = LENS * 0.62f, dn = LENS * 0.76f;
        for (int k = -16; k <= 16; k++) for (int j = 0; j < 7; j++) {
            float yaw = base + k * 0.05f, pitch = -0.32f - j * 0.055f;
            if (Math.abs(yaw) > 0.92f) continue;
            float sy = (float) Math.sin(yaw), cy = (float) Math.cos(yaw), sp = (float) Math.sin(pitch), cp = (float) Math.cos(pitch);
            float a = -1e9f, b = 1e9f, c = -1e9f, d = 1e9f, near = 1e9f;
            for (int i = 0; i < seeN; i += 3) {
                float x = see[i], y = see[i + 1], z = see[i + 2];
                float r = x * cy - z * sy, u = x * sy * sp + y * cp + z * cy * sp, f = -x * sy * cp + y * sp - z * cy * cp;
                a = Math.max(a, r - th * f); b = Math.min(b, r + th * f);
                c = Math.max(c, u - up * f); d = Math.min(d, u + dn * f);
                near = Math.min(near, f);
            }
            float far = Math.min(near - 8, Math.min((b - a) / (2 * th), (d - c) / (up + dn)));
            float r = (a + b) / 2, lo = c + up * far, hi = d - dn * far, u = lo + (hi - lo) * 0.80f;
            float ballF = -bx * sy * cp - bz * cy * cp;
            // Unused height is wasted picture, a steep look flattens everyone, and turning away from the goal is confusing.
            float cost = ballF - far + Math.abs(k) * 0.35f + j * 0.55f + 9 * Math.max(0, (hi - lo) / ((up + dn) * (ballF - far)) - 0.35f);
            // Seen from too low, the way forward is squashed flat and hard to draw on.
            cost += 3 * Math.max(0, 9 - (u * cp + far * sp));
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
        float w0 = camRate * 1.25f, h = Math.min(dt, 0.05f) / 2;
        for (int k = 0; k < 2; k++) for (int i = 0; i < 5; i++) { camV[i] += (w0 * w0 * (to[i] - cam[i]) - 2 * w0 * camV[i]) * h; cam[i] += camV[i] * h; }
        aimCam();
    }

    /** Lets the desktop tools stand somewhere else. */
    float[] spy;

    private void aimCam() {
        float[] cam = spy != null ? spy : this.cam;
        w.cam.x = cam[0]; w.cam.y = cam[1]; w.cam.z = cam[2]; w.cam.yaw = cam[3]; w.cam.pitch = cam[4]; w.cam.tanV = LENS;
        w.cam.update();
    }

    /** Puts the camera somewhere at once, because a hand is moving it. */
    private void hold() { System.arraycopy(cam, 0, to, 0, 5); Arrays.fill(camV, 0); moved = true; aimCam(); }

    private final float[] spot = new float[2];

    /** The ground under a place on the screen; the ball's place when there is none, or it is hopelessly far. */
    private float[] under(float x, float y) {
        if (w.cam.ground(x, y) && Math.hypot(w.cam.out[0] - cam[0], w.cam.out[1] - cam[2]) < 95) { spot[0] = w.cam.out[0]; spot[1] = w.cam.out[1]; }
        else { spot[0] = f.ballX; spot[1] = f.ballZ; }
        return spot;
    }

    /** Moves the camera over the ground, never losing sight of the pitch. */
    private void slide(float dx, float dz) {
        cam[0] += dx; cam[2] += dz;
        aimCam();
        float[] c = under(w.cam.w * 0.5f, w.cam.h * 0.5f);
        cam[0] += Math.max(-31, Math.min(31, c[0])) - c[0]; cam[2] += Math.max(-3, Math.min(52, c[1])) - c[1];
        hold();
    }

    /** Two fingers: spreading them comes closer to what lies between them, and it follows them about. */
    private void pinch(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy) {
        float was = (float) Math.hypot(ax - bx, ay - by), is = (float) Math.hypot(cx - dx, cy - dy);
        float[] g = under((ax + bx) / 2, (ay + by) / 2);
        float gx = g[0], gz = g[1], k = Math.max(0.8f, Math.min(1.25f, was / Math.max(20, is)));
        // Not into the grass, and not out of the island.
        k = Math.max(3.0f / cam[1], Math.min(Math.max(1, 21 / cam[1]), k));
        cam[0] = gx + (cam[0] - gx) * k; cam[1] *= k; cam[2] = gz + (cam[2] - gz) * k;
        aimCam();
        g = under((cx + dx) / 2, (cy + dy) / 2);
        slide(gx - g[0], gz - g[1]);
    }

    /** Back to the view the game would choose. */
    void recentre() { moved = wide = false; frameFor(f, to); camRate = 4; }

    /** From the side, for watching a finished move again. */
    private void side() {
        float bx = now[now.length - 3], bz = now[now.length - 1], s = f.ballX >= 0 ? 1 : -1;
        if (state == GOAL) return;
        to[0] = bx * 0.5f + s * 17; to[2] = bz + 13; to[1] = 8.5f;
        float ax = bx * 0.8f, az = bz - 5, dx = ax - to[0], dz = az - to[2];
        to[3] = (float) Math.atan2(-dx, -dz);
        to[4] = -(float) Math.atan2(to[1] - 1.0f, Math.hypot(dx, dz));
        camRate = 2.6f;
    }

    // ---- Touch -------------------------------------------------------------------------------------------------

    /** Works out how things will stand when the next touch is struck. */
    private void ready() { pre = f.ready(); aim = pre.flight; }

    void down(int id, float x, float y) {
        if (replay) return;
        if (state == INTRO) { state = AIM; t = 0.3f; }
        if (state != AIM) { early = id; earlyX = x; earlyY = y; return; }
        if (finger >= 0) {
            if (second >= 0 || id == finger) return;
            // A second finger is always for looking closer.
            drawing = false; kick = null; finds = -1;
            looking = true;
            second = id; twoX = x; twoY = y;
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
        Man h = f.men[f.holder];
        float[] b = w.cam.project(f.ballX, f.ballY, f.ballZ);
        float bx = b[0], by = b[1], r = 0.17f * span();
        b = w.cam.project(h.x, 1.2f, h.z);
        float dx = b[0] - bx, dy = b[1] - by, u = Math.max(0, Math.min(1, ((x - bx) * dx + (y - by) * dy) / (dx * dx + dy * dy + 1)));
        return Math.hypot(x - bx - dx * u, y - by - dy * u) < r;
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
        if (id == early) { earlyX = x; earlyY = y; }
        if (state != AIM) return;
        if (id == second) { if (finger >= 0) pinch(curX, curY, twoX, twoY, curX, curY, x, y); twoX = x; twoY = y; return; }
        if (id != finger) return;
        if (looking) {
            if (second >= 0) pinch(curX, curY, twoX, twoY, x, y, twoX, twoY);
            else if (reach > 0 || Math.hypot(x - downX, y - downY) > 0.02f * span()) {
                reach = 1;
                float[] g = under(curX, curY);
                float gx = g[0], gz = g[1];
                g = under(x, y);
                float dx = gx - g[0], dz = gz - g[1], l = (float) Math.hypot(dx, dz), most = 0.10f * cam[1] + 1.2f, q = l > most ? most / l : 1;
                slide(dx * q, dz * q);
            }
            curX = x; curY = y;
            return;
        }
        if (Math.hypot(x - curX, y - curY) > 2) note(x, y);
        curX = x; curY = y;
        reach = Math.max(reach, (float) Math.hypot(x - downX, y - downY));
        if (!drawing && reach > 0.035f * span()) drawing = true;
    }

    void up(int id, float x, float y) {
        if (id == early) early = -1;
        if (id == second) { second = -1; reach = 1; return; }
        if (id != finger) return;
        if (second >= 0) { finger = second; second = -1; curX = twoX; curY = twoY; reach = 1; return; }
        finger = -1;
        if (looking) { looking = false; return; }
        // Fingers roll as they lift: a last small hop is not meant.
        if (Math.hypot(x - curX, y - curY) > 0.03f * span()) { curX = x; curY = y; note(x, y); }
        shape();
        finds = -1;
        boolean drew = drawing;
        drawing = false;
        if (state != AIM || !drew) return;
        // Following the hint closely enough is following it exactly.
        Kick s = suggestion();
        if (s != null && kick != null && s.shot == kick.shot && Math.hypot(s.tx - kick.tx, s.shot ? s.ty - kick.ty : s.tz - kick.tz) < (s.shot ? 0.8f : 2.2f) && Math.abs(s.bend - kick.bend) < 1.3f) kick = s;
        // Bringing the finger back to the start calls the touch off.
        if (kick == null || Math.hypot(curX - downX, curY - downY) < Math.min(0.07f * span(), 0.6f * Math.max(0.05f * span(), reach))) { kick = null; return; }
        strike(kick);
    }

    /** The width of the screen, or on wide screens a width that keeps gestures the same size to the hand. */
    private float span() { return Math.min(w.cam.w, w.cam.h * 0.6f); }
    /** The furthest the finger has been from where it went down. */
    private float reach;

    void cancel() { finds = -1; finger = second = early = -1; drawing = looking = false; kick = null; }

    /** While drawing in a close view, the view follows the finger to the edge. */
    private void follow(float dt) {
        if (!drawing || !moved) return;
        Camera c = w.cam;
        float ex = curX < 0.10f * c.w ? curX / (0.10f * c.w) - 1 : curX > 0.90f * c.w ? 1 - (c.w - curX) / (0.10f * c.w) : 0, ey = curY < 0.20f * c.h ? 1 - curY / (0.20f * c.h) : curY > 0.94f * c.h ? -1 : 0;
        float[] g = c.project(0, 2.6f, 0);
        // No need to look past the goal.
        if (g[2] > 0 && g[1] > 0.16f * c.h) ey = Math.min(0, ey);
        if (ex == 0 && ey == 0) return;
        float v = (3 + cam[1] * 0.9f) * dt, sy = (float) Math.sin(cam[3]), cy = (float) Math.cos(cam[3]);
        slide((ex * cy - ey * sy) * v, (-ex * sy - ey * cy) * v);
    }

    /** Turns the drawn line into a touch. */
    void shape() {
        if (!drawing || pre == null) return;
        Camera c = w.cam;
        float[] b = c.project(f.ballX, f.ballY, f.ballZ);
        float bx = b[0], by = b[1], ex = curX, ey = curY;
        if (Math.hypot(ex - bx, ey - by) < 0.05f * span()) { kick = null; overGoal = false; finds = -1; return; }
        Kick k = new Kick();
        float[] d = c.ray(ex, ey);
        float gx = 0, gy = 9, dx = d[0], dy = d[1], dz = d[2], groundZ = -99;
        if (dz < -0.02f) { float s = -c.z / dz; gx = c.x + dx * s; gy = c.y + dy * s; }
        if (dy < -0.005f) groundZ = c.z - dz * c.y / dy;
        // Anything drawn to the goal or past it is a shot.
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
        float mx = (f.ballX + k.tx) / 2, mz = (f.ballZ + k.tz) / 2, wx = k.tx - f.ballX, wz = k.tz - f.ballZ, wl = (float) Math.sqrt(wx * wx + wz * wz), my = k.shot ? k.ty * 0.5f : 0.1f;
        b = c.project(mx, my, mz);
        float qx = b[0], qy = b[1];
        b = c.project(mx - wz / wl, my, mz + wx / wl);
        float per = ((b[0] - qx) * -ly + (b[1] - qy) * lx) / len;
        k.bend = Math.abs(per) > 1 ? bow / per : 0;
        float lim = Math.max(Flight.maxBend(wl, k, false, f.boots), k.shot ? 0 : Flight.maxBend(wl, new Kick(0, 0, 0, 0, true, false), false, f.boots));
        k.bend = Math.max(-lim, Math.min(lim, k.bend));
        k.snap();
        pre.choose(k);
        kick = k;
        // Which team-mate this pass would reach, rivals left aside.
        int was = finds;
        finds = k.shot ? -1 : pre.finds(aim);
        findsAt = pre.when(aim, finds);
        if (finds >= 0 && finds != was) { os.tick(0.3f); snd.play(Sound.TAP, 0.35f, pan(aim.x[findsAt]), 1.5f); }
    }

    private int finds = -1, findsAt;
    private final Flight loose = new Flight();

    /** The free end of the ribbon stirs beside the ball, asking to be pulled; on the very first move it reaches for the goal by itself. */
    private void looseEnd(float show) {
        boolean whole = level == 0 && !save.solved(0);
        float dx = (whole ? 0 : -f.ballX * 0.75f) - (whole ? f.ballX : 0), dz = -f.ballZ, d = (float) Math.sqrt(dx * dx + dz * dz);
        float beat = t % 2.6f, grow = Math.min(1, beat / 1.3f), fade = Math.min(1, (2.6f - beat) * 3);
        grow = grow * grow * (3 - 2 * grow);
        float len = whole ? (d - 0.3f) * grow : (1.5f + 0.25f * (float) Math.sin(w.time * 2.4f)) * Math.max(1, Math.min(1.8f, (float) Math.hypot(w.cam.x - f.ballX, w.cam.z - f.ballZ) / 13));
        loose.n = 40;
        for (int i = 0; i < 40; i++) {
            float u = i / 39f, s = u * len, side = (whole ? 0.10f : 0.16f) * (float) Math.sin(u * (whole ? 9 : 5) - w.time * 3.2f) * u;
            loose.x[i] = f.ballX + dx / d * s - dz / d * side; loose.z[i] = f.ballZ + dz / d * s + dx / d * side;
            loose.y[i] = f.ballY + (whole ? 0.9f * u * grow : 0.22f * u + 0.10f * (float) Math.sin(w.time * 2.4f + u * 3) * u);
        }
        w.ribbon(loose, 0, 39, whole ? 0.17f : 0.15f, ribbon.base, show * (whole ? fade : 0.95f), 0);
        if (whole && beat < 2.3f) w.spot(loose.x[39], loose.z[39], 0.35f, 0xFFFFFF, 0.8f * fade, true);
    }

    /** For the desktop tools. */
    void play(Kick k) { pre.choose(k); strike(k); }

    private void strike(Kick k) {
        undo.add(f.copy());
        kicks.add(k);
        film.clear(); filmBall.clear();
        if (pre == null || replay) ready();
        pre.judge(k);
        f.strike(k);
        state = FLY;
        t = 0;
        clock = 0;
        kick = null;
        early = -1;
        if (replay) return;
        moved = wide = false;
        if (pre.result == Field.RECEIVED) {
            // Head for the next view while the ball is on its way.
            Field g = f.copy();
            g.strike(k);
            while (!g.tick()) { }
            frameFor(g, to);
            camRate = Math.max(1.1f, Math.min(2.4f, 100f / (Field.WIND + pre.when)));
        } else {
            // Closing in on where it is going, unhurried, so that the ball is seen to do the moving.
            float s = k.shot ? 0.38f : 0.14f, ex = aim.x[pre.when], ez = Math.max(k.shot ? 0 : 4, aim.z[pre.when]);
            to[0] = cam[0] + (ex - cam[0]) * s; to[2] = cam[2] + (ez - cam[2]) * s; to[1] = Math.max(2.6f, cam[1] * (1 - s * 0.95f)); to[4] = cam[4] + (k.shot ? 0.10f : 0.03f);
            float dx = ex * 0.8f - to[0], dz = ez - to[2], turn = dz < -3 ? (float) Math.atan2(-dx, -dz) - cam[3] : 0;
            to[3] = cam[3] + Math.max(-0.3f, Math.min(0.3f, turn * 0.6f));
            camRate = 1.5f;
        }
    }

    private float pan(float x) { return Math.max(-1, Math.min(1, x / 24)); }

    // ---- Taking touches back -----------------------------------------------------------------------------------

    boolean canUndo() { return state == AIM && !undo.isEmpty() && !replay; }

    /** For the automatic checks. */
    String undoFrom() { Field g = undo.isEmpty() ? f : undo.get(undo.size() - 1); return g.ballX + "," + g.ballZ; }
    Kick lastKick() { return kicks.isEmpty() ? null : kicks.get(kicks.size() - 1); }

    int undoDepth() { return undo.size(); }

    /** Runs the last touch backwards and gives it back. */
    void rewind() {
        if (undo.isEmpty() || replay) return;
        first = false;
        kicks.remove(kicks.size() - 1);
        f.set(undo.remove(undo.size() - 1));
        state = BACK;
        t = 0;
        filmAt = film.size() - 1;
        cancel();
        moved = false;
        frameFor(f, to);
        camRate = 3.2f;
        Arrays.fill(sad, false);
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

    /** The suggested touch, when the player is still on the suggested way. */
    private Kick suggestion() {
        if (!hint || state != AIM) return null;
        Kick[] way = parts[part].way;
        return kicks.size() < way.length ? way[kicks.size()] : null;
    }

    // ---- Every frame -------------------------------------------------------------------------------------------

    private void grab(float[] o) {
        int n = f.men.length;
        for (int i = 0; i < n; i++) { o[i * 3] = f.men[i].x; o[i * 3 + 1] = f.men[i].z; o[i * 3 + 2] = f.men[i].face; }
        o[n * 3] = f.ballX; o[n * 3 + 1] = f.ballY; o[n * 3 + 2] = f.ballZ;
    }

    private void step() {
        float[] s = prev; prev = now; now = s;
        boolean over;
        if (state == FLY) {
            int was = f.settle;
            boolean waiting = f.wind > 0;
            over = f.tick();
            if (waiting && f.wind == 0) {
                Kick k = f.kick;
                float power = Math.min(1, f.flight.speed / 25);
                snd.play(k.shot ? Sound.SHOT : Sound.KICK, 0.40f + 0.55f * power, pan(f.ballX), 0.92f + 0.14f * power);
                os.tick(k.shot ? 0.8f : 0.45f);
            }
            if (f.result == Field.RECEIVED && was == 0 && f.settle > 0) { snd.play(Sound.TOUCH, 0.4f, pan(f.ballX), 1); os.tick(0.25f); }
            bounce();
            if (f.flight.frame == f.step) { snd.play(Sound.POST, 0.9f, pan(f.ballX), 1); os.tick(1); }
            if (over) settle();
        } else if (state == GOAL || state == LOST || state == DONE) {
            f.after();
            bounce();
            if (state == GOAL && !netted && f.ballZ < -0.8f) { netted = true; snd.play(Sound.NET, 0.8f, pan(f.ballX), 1); }
            if (f.flight.frame == f.step) snd.play(Sound.POST, 0.9f, 0, 1);
        }
        grab(now);
        if ((state == FLY || state == LOST) && film.size() < 900) {
            Man[] c = new Man[f.men.length];
            for (int i = 0; i < c.length; i++) c[i] = f.men[i].copy();
            film.add(c); filmBall.add(new float[]{f.ballX, f.ballY, f.ballZ});
        }
    }

    private float lastVy;

    private void bounce() {
        int n = f.men.length * 3 + 1;
        float vy = f.ballY - prev[n];
        if (lastVy < -0.03f && vy > 0.005f && f.ballY < 0.5f) snd.play(Sound.BOUNCE, Math.min(0.5f, -lastVy * 4), pan(f.ballX), 1);
        lastVy = vy;
    }

    private boolean faces, netted;

    private float starX, starZ, starFace;

    /** Cuts to the scorer, who has turned round to us with the goal behind, and draws slowly closer. */
    private void toFaces() {
        faces = true;
        Man h = f.men[f.holder];
        starX = h.x; starZ = Math.max(h.z, 7);
        // Look past the scorer at the goal, whichever side it is on.
        float dx = -starX, dz = -starZ, yaw = Math.max(-0.9f, Math.min(0.9f, (float) Math.atan2(-dx, -dz))) + (starX > 0 ? -0.16f : 0.16f);
        for (int i = 0; i < 2; i++) {
            float[] c = i == 0 ? cam : to;
            float back = i == 0 ? 5.6f : 4.7f;
            c[0] = starX + (float) Math.sin(yaw) * back; c[2] = starZ + (float) Math.cos(yaw) * back; c[1] = 1.7f; c[3] = yaw; c[4] = -0.17f;
        }
        starFace = (float) Math.PI - yaw;
        camRate = 0.7f;
        Arrays.fill(camV, 0);
    }

    /** Places people for the picture: the scorer facing us, two team-mates at the shoulders, nobody in the way. */
    private void pose() {
        float sy = (float) Math.sin(to[3]), cy = (float) Math.cos(to[3]);
        int beside = 0;
        for (int i = 0; i < shown.length; i++) {
            Man m = shown[i];
            if (m.keeper) continue;
            float side = 0, behind = 0;
            if (i == f.holder) m.face = starFace;
            else if (m.ours && beside < 2) { side = beside == 0 ? -1.12f : 1.22f; behind = beside == 0 ? 0.9f : 1.5f; m.face = starFace + side * 0.35f; beside++; }
            else { m.x = 60; m.z = -40; continue; }
            m.x = starX + side * cy - behind * sy; m.z = starZ - side * sy - behind * cy;
            m.vx = m.vz = 0; m.actT = 9;
        }
    }

    private void settle() {
        if (f.result == Field.RECEIVED) {
            state = AIM;
            t = 0;
            ready();
            if (replay) return;
            frameFor(f, to);
            camRate = 2.6f;
            // A finger already waiting at the ball goes straight on to the next line.
            if (early >= 0) { int id = early; early = -1; if (nearBall(earlyX, earlyY)) down(id, earlyX, earlyY); }
            return;
        }
        t = 0;
        if (f.result == Field.GOAL) {
            state = GOAL;
            netted = false;
            snd.play(Sound.CHEER, 0.7f, 0, 1);
            snd.play(Sound.GOAL, 0.6f, 0, 1);
            os.tick(1);
            w.confetti(f.ballX * 0.6f, 1.6f, 0.4f, ribbon.a, w.island.accent);
            for (int i = 0; i < f.men.length; i++) { cheer[i] = f.men[i].ours; sad[i] = !f.men[i].ours && !f.men[i].keeper; }
            Arrays.fill(crowdCheer, true);
            faces = false;
            // First the net, from a little closer.
            to[0] += (f.ballX - to[0]) * 0.25f; to[2] *= 0.80f; to[1] = Math.max(2.4f, to[1] * 0.80f);
            to[3] *= 0.8f; to[4] += 0.03f;
            camRate = 1.6f;
            if (!replay) {
                StringBuilder b = new StringBuilder();
                for (Kick k : kicks) b.append(b.length() > 0 ? " " : "").append(k);
                done.add(b.toString());
            }
        } else {
            state = LOST;
            lost = f.result;
            losses++;
            if (f.result == Field.SAVED) snd.play(Sound.SAVE, 0.7f, pan(f.ballX), 1);
            else if (f.result == Field.CUT) snd.play(Sound.TOUCH, 0.7f, pan(f.ballX), 0.8f);
            if (f.result != Field.CUT) snd.play(Sound.SIGH, 0.35f, 0, 1);
            os.tick(0.4f);
        }
    }

    /** All parts finished: the touches used, ready to be stored. */
    String record() {
        StringBuilder b = new StringBuilder();
        for (String s : done) b.append(b.length() > 0 ? "/" : "").append(s);
        return b.toString();
    }

    void frame(float dt) {
        t += dt;
        w.begin(dt);
        if (state == INTRO && t > 0.75f) { state = AIM; t = 0; }
        if (state == AIM && replay && t > 0.40f) {
            Kick[] k = Move.kicks(script[Math.min(part, script.length - 1)]);
            if (kicks.size() < k.length) strike(k[kicks.size()]);
        }
        if (state == FLY || state == GOAL || state == LOST || state == DONE) {
            clock += dt * Flight.RATE;
            int guard = 0;
            while (clock >= 1 && guard++ < 8) { clock -= 1; step(); if (state == AIM) { clock = 0; System.arraycopy(now, 0, prev, 0, now.length); } }
            if (guard >= 8) clock = 0;
        }
        if (state == BACK) {
            filmAt -= dt * 60 * (2.6f + Math.min(3, t * 5));
            if (filmAt <= 0 || film.isEmpty()) {
                state = AIM; t = 0; clock = 0;
                grab(now); grab(prev);
                for (int i = 0; i < shown.length; i++) shown[i] = f.men[i].copy();
                ready();
            }
        }
        if (state == GOAL && !faces && !replay && t > 1.15f) toFaces();
        if (state == GOAL && t > 2.9f) {
            if (part + 1 < parts.length) { begin(part + 1); return; }
            state = DONE;
            t = 0;
        }
        if (replay) side();
        camera(dt);
        follow(dt);
        shape();
        draw(dt);
    }

    private void draw(float dt) {
        int n = f.men.length;
        float a = state == FLY || state == GOAL || state == LOST || state == DONE ? clock : 1;
        float bx, by, bz;
        if (state == BACK && !film.isEmpty()) {
            int at = Math.max(0, Math.min(film.size() - 1, (int) filmAt));
            Man[] c = film.get(at);
            for (int i = 0; i < n; i++) { shown[i].x = c[i].x; shown[i].z = c[i].z; shown[i].look(c[i]); }
            float[] q = filmBall.get(at);
            bx = q[0]; by = q[1]; bz = q[2];
        } else {
            for (int i = 0; i < n; i++) {
                Man m = shown[i], q = f.men[i];
                m.x = prev[i * 3] + (now[i * 3] - prev[i * 3]) * a; m.z = prev[i * 3 + 1] + (now[i * 3 + 1] - prev[i * 3 + 1]) * a;
                float df = now[i * 3 + 2] - prev[i * 3 + 2];
                m.face = Math.abs(df) > 1 ? now[i * 3 + 2] : prev[i * 3 + 2] + df * a;
                float face = m.face;
                m.look(q);
                m.face = face;
                // While time stands still the runners ease to a rest instead of freezing in mid-stride.
                float hold = state == AIM ? Math.max(0, 1 - t * 4) : 1;
                m.vx = q.vx * hold; m.vz = q.vz * hold;
                m.ax *= hold; m.az *= hold;
                if (state == AIM && t > 0.4f && m.act != Man.HEAD) m.actT = 9;
                if (state == AIM && m.act == Man.HEAD) m.actT = Math.min(m.actT, 0.22f);
            }
            bx = prev[n * 3] + (now[n * 3] - prev[n * 3]) * a; by = prev[n * 3 + 1] + (now[n * 3 + 1] - prev[n * 3 + 1]) * a; bz = prev[n * 3 + 2] + (now[n * 3 + 2] - prev[n * 3 + 2]) * a;
        }
        if (faces && (state == GOAL || state == DONE)) pose();
        w.ballAt(bx, by, bz);
        if ((state == GOAL || state == DONE) && !faces) w.netPress(bx, by, bz);
        w.cast(shown, looks, n, 0, dt, cheer, sad, false);
        w.cast(crowd, crowdLook, crowd.length, 28, dt, crowdCheer, null, false);
        w.scenery();
        int chalk = 0xFFFFFF;
        boolean guides = state == AIM && !replay;
        float show = guides ? Math.min(1, t * 4) : 0;
        if (guides) {
            boolean rings = save.get("rings", 1) == 1;
            for (int i = 0; i < n; i++) {
                Man m = f.men[i];
                if (!m.ours && !m.keeper && rings) w.guard(m.x, m.z, m.wall ? 0.5f : f.cover(), w.island.id == 7 ? 0xE8E4F4 : w.island.ink, 0.62f * show);
                // Everyone on your side stands in the colour of your ribbon; whoever the pass being drawn will find lights up.
                if (m.ours && i != f.holder) { boolean lit = finds == i; w.spot(m.x, m.z, lit ? 0.95f : 0.72f, OURS, (lit ? 1 : 0.75f) * show, true); if (lit) w.spot(m.x, m.z, 0.95f, OURS, 0.45f * show, false); }
                if (m.ours && i != f.holder && f.touches + 1 >= m.from && m.running()) {
                    float x = m.x, z = m.z, u = 0;
                    for (int k = m.at; k * 2 < m.route.length; k++) {
                        float rx = m.route[k * 2], rz = m.route[k * 2 + 1];
                        w.dashes(x, z, rx, rz, u, OURS, show);
                        u += Math.hypot(rx - x, rz - z);
                        if (k * 2 + 2 >= m.route.length) w.head(rx, rz, rx - x, rz - z, 0.55f, OURS, show);
                        x = rx; z = rz;
                    }
                }
            }
            Man h = f.men[f.holder];
            w.spot(h.x, h.z, 0.95f + 0.05f * (float) Math.sin(w.time * 3), OURS, 0.9f * show, true);
            w.spot(h.x, h.z, 0.9f, OURS, 0.30f * show, false);
            if (!drawing && suggestion() == null) looseEnd(show);
            Kick s = suggestion();
            if (s != null && !drawing) {
                pre.judge(s);
                w.ribbon(aim, 0, aim.end, 0.10f, 0xFFF1B8, 0.45f + 0.15f * (float) Math.sin(w.time * 3), 0);
                if (!s.shot) w.spot(s.tx, s.tz, 0.8f, 0xFFF1B8, 0.8f, true);
            }
        }
        if (drawing && kick != null) {
            if (finds >= 0) { w.spot(aim.x[findsAt], aim.z[findsAt], 0.62f, 0xFFFFFF, 0.95f, true); w.spot(aim.x[findsAt], aim.z[findsAt], 0.55f, OURS, 0.8f, false); }
            else if (!kick.shot) w.spot(aim.x[aim.end], aim.z[aim.end], 0.55f, chalk, 0.8f, true);
            if (kick.shot) w.ribbonShade(aim, 0, aim.end, 0.22f);
        }
        w.ballShade();
        if (state == LOST && f.who >= 0) w.spot(f.men[f.who].x, f.men[f.who].z, 0.9f + 0.06f * (float) Math.sin(t * 6), w.island.ink, Math.min(1, t * 4), true);
        w.marks(ribbon.style, ribbon.a, ribbon.b, false);
        w.people();
        w.drawBall();
        if (drawing && kick != null) {
            // A pass is drawn on the grass, so its line lies there, exactly under the finger; a thin arc above it shows a ball in the air.
            w.ribbon(aim, 0, aim.end, 0.21f, ribbon.base, 1, 0, !kick.shot);
            if (!kick.shot) {
                float top = 0;
                for (int i = 0; i <= aim.end && i < aim.n; i++) top = Math.max(top, aim.y[i]);
                if (top > 0.6f) w.ribbon(aim, 0, aim.end, 0.055f, 0xFFFFFF, 0.9f, 0);
            }
            if (!kick.shot) w.ribbon(aim, aim.end, Math.min(aim.n - 1, aim.end + 26), 0.10f, ribbon.base, 0.35f, 0);
            w.marks(ribbon.style, ribbon.a, ribbon.b, true);
        } else if (state == FLY && f.settle == 0 || state == GOAL && t < 0.5f) {
            // The line that was drawn stays, and the ball uses it up.
            Flight l = f.wind > 0 ? aim : f.flight;
            int at = f.wind > 0 ? 0 : Math.min(f.step, l.n - 1);
            if (!replay && at < l.end) w.ribbon(l, at, l.end, 0.12f, ribbon.base, 0.55f, 0);
            if (f.wind == 0) w.ribbon(l, Math.max(0, at - 14), at, 0.10f, ribbon.base, state == GOAL ? Math.max(0, 0.7f - t * 2) : 0.7f, 0.9f);
            w.marks(ribbon.style, ribbon.a, ribbon.b, false);
        }
        w.particles();
    }

    /** Where a shot being drawn will meet the goal line, for the little picture of the goal; null when not aiming at it. */
    Kick shot() { return drawing && kick != null && kick.shot ? kick : null; }
    int keeperShirt() { for (int i = 0; i < looks.length; i++) if (f.men[i].keeper) return looks[i].shirt; return Art.PAPER; }
    float keeperX() { return f.keeper() == null ? 0 : f.keeper().x; }

    String lostText() {
        switch (lost) {
            case Field.SAVED: return f.flight.length > 0 && kicks.get(kicks.size() - 1).shot ? "The keeper gets there" : "The keeper comes and claims it";
            case Field.CUT: return "Cut out on the way";
            case Field.LOOSE: return "Nobody reaches it";
            default: Kick k = kicks.get(kicks.size() - 1); return k.shot ? k.ty > Flight.GH ? "Over the bar" : "Just wide" : "Out of play";
        }
    }
}
