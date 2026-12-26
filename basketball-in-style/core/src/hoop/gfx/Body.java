package hoop.gfx;

import hoop.M;
import hoop.sim.Ball;
import hoop.sim.Man;

import static hoop.gfx.Clip.*;

/** Moves one figure: mixes the recordings that fit what the player does, keeps feet on the floor and hands on the ball. */
public final class Body {
    public final float[] world = new float[N];
    public final Figure.Mood mood = new Figure.Mood();
    public Look look;
    public float fist;
    private final float[] pose = new float[N], fresh = new float[N], off = new float[N], last = new float[N];
    private String was = "";
    private float cycle, clock, settle = 1, tall;
    private final int seed;
    private final float[] lockX = new float[2], lockZ = new float[2], corrX = new float[2], corrZ = new float[2];
    private final boolean[] locked = new boolean[2];
    private boolean first = true;
    /** What to play when nothing else is going on: a recording's name, from when, or null. */
    public String show;
    public float showT;
    public float glad;
    private float blink = 2, blinkT, grab, reachL, reachR;
    /** For signs of who is who when seen from behind: looks at this place. */
    public float lookX, lookZ;
    private float headTurn, swing, oldVx;

    public Body(Look look, int seed) {
        this.look = look;
        this.seed = seed;
        clock = seed * 1.37f % 7;
        cycle = M.hash(seed, 4);
    }

    /** Starts over at a new place, without gliding there. */
    public void jumpTo() { first = true; }

    public void show(String clip) {
        if (clip != null && !clip.equals(show)) showT = 0;
        show = clip;
    }

    private static final String[] IDLES = {"idle0", "idle1", "idle2", "idle3", "idle4", "idle5"};

    /** m: the player; ball: the ball if it matters to them, else null; guards: whether they are defending. */
    public void update(float dt, Man m, Ball ball, boolean guards, boolean pressed) {
        clock += dt;
        tall = m.size * look.tall;
        boolean mine = ball != null && ball.by == m && (ball.state == Ball.HELD || ball.state == Ball.DRIBBLED);
        java.util.Arrays.fill(fresh, 0);
        String now;
        float rate = 9, footTime = -1;
        Clip foot = null;
        float fx = m.dx(), fz = m.dz(), lx = fz, lz = -fx, s = m.speed();
        if (show != null) {
            Clip c = Clip.get(show);
            showT += dt;
            now = show;
            if (!c.loop && showT > c.seconds()) show = null;
            c.add(fresh, showT, 1);
            foot = c;
            footTime = showT;
        } else if (m.state == Man.SHOOT || (m.state == Man.LAND && was.equals("shot"))) {
            Clip c = Clip.get("shot");
            float q = m.state == Man.SHOOT ? m.t + .05f : c.seconds() * .60f + m.t;
            c.add(fresh, q, 1);
            now = "shot";
            rate = 14;
            foot = c;
            footTime = q;
        } else if (m.state == Man.FAKE) {
            // The recorded fake is slower than one on a small court.
            Clip c = Clip.get("fake");
            c.add(fresh, m.t < .2f ? .1f + m.t * 2.2f : .54f + (m.t - .2f) * 4.2f, 1);
            now = "fake";
            rate = 16;
        } else if (m.state == Man.LAYUP || m.state == Man.DUNK) {
            Clip c = Clip.get("layup");
            c.add(fresh, Math.min(.12f + m.t * 1.12f, c.seconds()), 1);
            now = "layup";
            rate = 14;
        } else if (m.state == Man.JUMP) {
            Clip c = Clip.get("jump");
            c.add(fresh, .06f + m.t * 1.05f, 1);
            now = "jump";
            rate = 18;
        } else if (m.state == Man.STUMBLE) {
            Clip.get("stumble").add(fresh, m.t * 1.25f, 1);
            now = "stumble";
            rate = 16;
        } else {
            now = walk(dt, m, s, mine, guards, pressed, fx, fz, lx, lz);
            foot = down;
            footTime = downT;
        }
        if (first) { java.util.Arrays.fill(off, 0); was = now; }
        if (!now.equals(was)) {
            // The new movement starts from the old pose and takes over within a moment.
            for (int i = 0; i < N; i++) off[i] = last[i] - fresh[i];
            settle = rate;
            was = now;
        }
        float k = M.exp(-settle * dt);
        for (int i = 0; i < N; i++) { off[i] *= k; last[i] = pose[i] = fresh[i] + off[i]; }
        lengths();
        float y = m.y;
        for (int i = 0; i < N; i += 3) {
            world[i] = m.x + (lx * pose[i] + fx * pose[i + 2]) * tall;
            world[i + 1] = y + pose[i + 1] * tall;
            world[i + 2] = m.z + (lz * pose[i] + fz * pose[i + 2]) * tall;
        }
        feet(dt, m, foot, footTime);
        arms(dt, m, ball, mine, guards, pressed);
        head(dt, m);
        first = false;
    }

    private Clip down;
    private float downT;

    private String walk(float dt, Man m, float s, boolean mine, boolean guards, boolean pressed, float fx, float fz, float lx, float lz) {
        float ahead = m.vx * fx + m.vz * fz, left = m.vx * lx + m.vz * lz, go = M.smooth(.25f, 1.1f, s);
        float still = 1 - go;
        // Standing.
        if (still > 0) {
            if (guards) Clip.get("stance").add(fresh, clock * .8f, still);
            else if (mine) { Clip.get(pressed ? "low" : "dribble").add(fresh, clock, still); }
            else Clip.get(IDLES[Math.abs(seed) % 5]).add(fresh, clock, still);
        }
        if (go > 0) {
            float q = Math.max(.01f, s), wf = Math.max(0, ahead / q), wb = Math.max(0, -ahead / q), wl = Math.max(0, left / q), wr = Math.max(0, -left / q);
            wf *= wf; wb *= wb; wl *= wl; wr *= wr;
            float sum = wf + wb + wl + wr, run = M.smooth(1.7f, 3.2f, s);
            float w1 = go * wf / sum * (1 - run), w2 = go * wf / sum * run, w3 = go * wb / sum, w4 = go * wl / sum, w5 = go * wr / sum;
            // Longer steps at speed, but never slower legs than a person has.
            float stride = (w1 * 1.45f + w2 * M.lerp(2.5f, 3.6f, M.smooth(2.5f, 6, s)) + w3 * M.lerp(1.1f, 2.2f, M.smooth(1, 4, s)) + (w4 + w5) * M.lerp(1.1f, 1.7f, M.smooth(1.5f, 4.5f, s))) / go;
            cycle += dt * s / Math.max(.6f, stride);
            cycle -= (float) Math.floor(cycle);
            String runs = mine ? "runball" : "run";
            loop("walk", w1);
            loop(runs, w2);
            loop("back", w3);
            loop("left", w4);
            loop("right", w5);
            float best = Math.max(Math.max(w1, w2), Math.max(w3, Math.max(w4, w5)));
            down = Clip.get(best == w1 ? "walk" : best == w2 ? runs : best == w3 ? "back" : best == w4 ? "left" : "right");
            downT = cycle * down.seconds();
            if (still > .5f) down = null;
        } else down = null;
        return "walk" + (guards ? "g" : mine ? pressed ? "l" : "b" : "");
    }

    private void loop(String c, float w) {
        if (w <= .001f) return;
        Clip k = Clip.get(c);
        k.add(fresh, cycle * k.seconds(), w);
    }

    // Mixing two poses shortens the bones; this gives them their length back.
    private static final int[] CHAIN = {CHEST, HIP, 270, NECK, CHEST, 290, HEAD, NECK, 370, LEL, LSH, 320, LWR, LEL, 290, LFI, LWR, 200, REL, RSH, 320, RWR, REL, 290, RFI, RWR, 200, LKN, LHI, 480, LAN, LKN, 460, LTO, LAN, 200, RKN, RHI, 480, RAN, RKN, 460, RTO, RAN, 200};

    private void lengths() {
        for (int i = 0; i < CHAIN.length; i += 3) {
            int c = CHAIN[i] * 3, p = CHAIN[i + 1] * 3;
            float len = CHAIN[i + 2] / 1000f, dx = pose[c] - pose[p], dy = pose[c + 1] - pose[p + 1], dz = pose[c + 2] - pose[p + 2], l = M.len(dx, dy, dz);
            if (l < 1e-4f) continue;
            float k = len / l;
            if (Math.abs(k - 1) < .01f || CHAIN[i] == LAN || CHAIN[i] == RAN || CHAIN[i] == LKN || CHAIN[i] == RKN) continue;
            float ax = dx * (k - 1), ay = dy * (k - 1), az = dz * (k - 1);
            // What hangs on this joint moves along.
            for (int j = i; j < CHAIN.length; j += 3) if (j == i || hangs(CHAIN[j], CHAIN[i])) { int q = CHAIN[j] * 3; pose[q] += ax; pose[q + 1] += ay; pose[q + 2] += az; }
            if (CHAIN[i] == CHEST || CHAIN[i] == NECK) for (int q : new int[]{LSH * 3, RSH * 3, NOSE * 3}) { pose[q] += ax; pose[q + 1] += ay; pose[q + 2] += az; }
            if (CHAIN[i] == HEAD) { pose[NOSE * 3] += ax * .7f; pose[NOSE * 3 + 1] += ay * .7f; pose[NOSE * 3 + 2] += az * .7f; }
        }
    }

    private static boolean hangs(int a, int b) {
        while (a != HIP) {
            int p = -1;
            for (int i = 0; i < CHAIN.length; i += 3) if (CHAIN[i] == a) p = CHAIN[i + 1];
            if (p < 0) return b == CHEST || b == NECK;
            if (p == LSH || p == RSH) return b == CHEST || b == NECK;
            if (p == LHI || p == RHI) return false;
            if (p == b) return true;
            a = p;
        }
        return false;
    }

    // ---- Feet ---------------------------------------------------------------------------------------------------

    private void feet(float dt, Man m, Clip c, float t) {
        for (int f = 0; f < 2; f++) {
            int a = (f == 0 ? LAN : RAN) * 3, to = (f == 0 ? LTO : RTO) * 3, h = (f == 0 ? LHI : RHI) * 3, k = (f == 0 ? LKN : RKN) * 3;
            float x = world[a], z = world[a + 2];
            boolean stand = !m.inAir() && (c != null ? c.down(t, f) : m.speed() < .5f) && !first;
            if (stand) {
                if (!locked[f]) { locked[f] = true; lockX[f] = x + corrX[f]; lockZ[f] = z + corrZ[f]; }
                float dx = lockX[f] - x, dz = lockZ[f] - z, l = M.len(dx, dz);
                if (l > .24f) { locked[f] = l < .5f; float q = .24f / l; lockX[f] = x + dx * q; lockZ[f] = z + dz * q; dx *= q; dz *= q; }
                corrX[f] = dx;
                corrZ[f] = dz;
            } else {
                locked[f] = false;
                float q = M.exp(-10 * dt);
                corrX[f] *= q;
                corrZ[f] *= q;
            }
            float ax = x + corrX[f], ay = world[a + 1], az = z + corrZ[f];
            // No foot goes through the floor.
            float low = Math.min(world[a + 1] - .085f * tall, world[to + 1] - .035f * tall);
            if (low < m.y * .999f && !m.inAir()) { ay -= Math.min(0, low); }
            float tx = world[to] - x, ty = world[to + 1] - world[a + 1], tz = world[to + 2] - z;
            bend(h, k, a, ax, ay, az, .48f * tall, .46f * tall, 1);
            world[to] = world[a] + tx;
            world[to + 1] = Math.max(.03f, world[a + 1] + ty);
            world[to + 2] = world[a + 2] + tz;
        }
    }

    /** Moves the end of a two-bone limb to a place; the middle joint keeps bending the way it did. */
    private void bend(int s, int e, int w, float x, float y, float z, float a, float b, float much) {
        float px = world[s], py = world[s + 1], pz = world[s + 2], tx = M.lerp(world[w], x, much), ty = M.lerp(world[w + 1], y, much), tz = M.lerp(world[w + 2], z, much);
        float dx = tx - px, dy = ty - py, dz = tz - pz, l = Math.max(.02f, M.len(dx, dy, dz)), most = (a + b) * .998f;
        dx /= l;
        dy /= l;
        dz /= l;
        if (l > most) l = most;
        if (l < Math.abs(a - b) + .05f) l = Math.abs(a - b) + .05f;
        float ex = world[e] - px, ey = world[e + 1] - py, ez = world[e + 2] - pz, d = ex * dx + ey * dy + ez * dz;
        ex -= dx * d;
        ey -= dy * d;
        ez -= dz * d;
        float n = M.len(ex, ey, ez);
        if (n < .01f) { ex = 0; ey = -.3f; ez = 1; d = ex * dx + ey * dy + ez * dz; ex -= dx * d; ey -= dy * d; ez -= dz * d; n = Math.max(.01f, M.len(ex, ey, ez)); }
        float along = (a * a - b * b + l * l) / (2 * l), out = M.sqrt(Math.max(0, a * a - along * along));
        world[e] = px + dx * along + ex / n * out;
        world[e + 1] = py + dy * along + ey / n * out;
        world[e + 2] = pz + dz * along + ez / n * out;
        world[w] = px + dx * l;
        world[w + 1] = py + dy * l;
        world[w + 2] = pz + dz * l;
    }

    // ---- Hands --------------------------------------------------------------------------------------------------

    private final float[] aimL = new float[3], aimR = new float[3];

    private void arms(float dt, Man m, Ball b, boolean mine, boolean guards, boolean pressed) {
        float wantL = 0, wantR = 0, fast = 16, fx = m.dx(), fz = m.dz(), rx = -fz, rz = fx;
        if (mine && b.state == Ball.DRIBBLED && show == null) {
            // The hand rides on top of the ball while it is high and waits for it otherwise.
            boolean right = m.side > 0;
            float hx = b.x, hy = Math.max(b.y + .10f, .80f * tall), hz = b.z, near = M.smooth(.35f, .9f, Math.abs(m.side));
            set(right ? aimR : aimL, hx - fx * .05f, hy, hz - fz * .05f);
            if (right) wantR = near; else wantL = near;
            fast = 24;
        } else if (mine && b.state == Ball.HELD) {
            // Behind and under the ball with the right hand, the left at its side.
            float up = m.raising() ? M.smooth(.1f, .35f, m.t) : 0;
            boolean one = m.state == Man.LAYUP && m.t > .42f;
            set(aimR, b.x - fx * .11f * up + rx * (.13f - .10f * up), b.y - .10f * up - .02f, b.z - fz * .11f * up + rz * (.13f - .10f * up));
            set(aimL, b.x - rx * .14f, b.y - .02f, b.z - rz * .14f);
            wantR = 1;
            wantL = one ? 0 : 1;
            fast = 30;
        } else if (m.state == Man.JUMP) {
            float top = m.y + 2.30f * m.size, q = M.smooth(.04f, .22f, m.t) * M.smooth(.75f, .55f, m.t);
            float ax = b == null ? fx : b.x - m.x, az = b == null ? fz : b.z - m.z, l = Math.max(.1f, M.len(ax, az));
            ax = ax / l * Math.min(l, .32f);
            az = az / l * Math.min(l, .32f);
            set(aimR, m.x + ax + rx * .10f, top, m.z + az + rz * .10f);
            set(aimL, m.x + ax - rx * .16f, top - .14f, m.z + az - rz * .16f);
            wantR = q;
            wantL = q * .9f;
            fast = 26;
        } else if (m.state == Man.REACH && b != null) {
            float q = M.smooth(0, .09f, m.t) * M.smooth(.40f, .22f, m.t), side = (b.x - m.x) * rx + (b.z - m.z) * rz;
            set(side > 0 ? aimR : aimL, b.x, Math.max(.45f, Math.min(1.1f, b.y + .05f)), b.z);
            if (side > 0) wantR = q; else wantL = q;
            fast = 30;
        } else if (b != null && b.state == Ball.PASSED && b.by == m && b.gone > .1f && show == null) {
            set(aimR, m.x + fx * .42f + rx * .12f, 1.25f * tall, m.z + fz * .42f + rz * .12f);
            set(aimL, m.x + fx * .42f - rx * .12f, 1.25f * tall, m.z + fz * .42f - rz * .12f);
            wantL = wantR = 1;
        } else if (guards && pressed && show == null && b != null && b.by != null && b.by != m && b.state == Ball.HELD && b.by.raising()) {
            // A hand up against a throw, even without a jump.
            float dx = b.x - m.x, dz = b.z - m.z, l = Math.max(.1f, M.len(dx, dz));
            set(aimR, m.x + dx / l * .35f, 2.1f * m.size, m.z + dz / l * .35f);
            wantR = .9f;
            fast = 14;
        }
        float k = first ? 1 : M.ease(fast, dt);
        reachR += (wantR - reachR) * k;
        reachL += (wantL - reachL) * k;
        if (reachR > .02f) bend(RSH * 3, REL * 3, RWR * 3, aimR[0], aimR[1], aimR[2], .32f * tall, .29f * tall, reachR);
        if (reachL > .02f) bend(LSH * 3, LEL * 3, LWR * 3, aimL[0], aimL[1], aimL[2], .32f * tall, .29f * tall, reachL);
        hand(LEL * 3, LWR * 3, LFI * 3, mine && b.state == Ball.DRIBBLED ? reachL : 0, mine && b.state == Ball.HELD ? reachL : 0, b);
        hand(REL * 3, RWR * 3, RFI * 3, mine && b.state == Ball.DRIBBLED ? reachR : 0, mine && b.state == Ball.HELD ? reachR : 0, b);
    }

    private static void set(float[] o, float x, float y, float z) { o[0] = x; o[1] = y; o[2] = z; }

    /** Points the hand: along the forearm, and over or round the ball when it holds one. */
    private void hand(int e, int w, int f, float dribble, float hold, Ball b) {
        float dx = world[w] - world[e], dy = world[w + 1] - world[e + 1], dz = world[w + 2] - world[e + 2], l = Math.max(.01f, M.len(dx, dy, dz)), hx = world[f] - world[w], hy = world[f + 1] - world[w + 1], hz = world[f + 2] - world[w + 2];
        float r = Math.max(reachL, reachR) > .1f ? .6f : 0;
        hx = M.lerp(hx, dx / l * .2f * tall, r);
        hy = M.lerp(hy, dy / l * .2f * tall, r);
        hz = M.lerp(hz, dz / l * .2f * tall, r);
        if (dribble > .1f) { hy = M.lerp(hy, Math.min(hy, -.06f), dribble); }
        if (hold > .1f && b != null) { hx = M.lerp(hx, (b.x - world[w]) * .8f, .5f * hold); hy = M.lerp(hy, .16f, .7f * hold); hz = M.lerp(hz, (b.z - world[w + 2]) * .8f, .5f * hold); }
        l = Math.max(.01f, M.len(hx, hy, hz));
        float k = .2f * tall / l;
        world[f] = world[w] + hx * k;
        world[f + 1] = world[w + 1] + hy * k;
        world[f + 2] = world[w + 2] + hz * k;
    }

    // ---- Head and face ------------------------------------------------------------------------------------------

    private void head(float dt, Man m) {
        int n = NECK * 3, h = HEAD * 3, q = NOSE * 3;
        float fx = world[q] - world[n], fz = world[q + 2] - world[n + 2], a = M.atan2(fx, -fz), want = 0;
        if (lookX != 0 || lookZ != 0) {
            // What lies behind is not worth a twisted neck.
            float to = M.wrap(M.atan2(lookX - m.x, -(lookZ - m.z)) - a);
            want = M.clamp(to, -1.15f, 1.15f) * .85f * M.smooth(2.5f, 1.7f, Math.abs(to));
        }
        headTurn += (want - headTurn) * M.ease(7, dt);
        float c = M.cos(headTurn), s = M.sin(headTurn);
        for (int i : new int[]{q}) {
            float x = world[i] - world[n], z = world[i + 2] - world[n + 2];
            world[i] = world[n] + x * c - z * s;
            world[i + 2] = world[n + 2] + x * s + z * c;
        }
        mood.look = M.clamp(M.wrap(want - headTurn) * 1.6f + M.drift(clock * .7f, seed) * .3f, -.6f, .6f);
        blink -= dt;
        if (blink < 0) { blink = 1.6f + 3.4f * M.hash((int) (clock * 10), seed); blinkT = .16f; }
        blinkT = Math.max(0, blinkT - dt);
        mood.lid = 1 - M.sin(M.clamp(blinkT / .16f, 0, 1) * M.PI) * .95f;
        float e = M.ease(6, dt), work = m.raising() ? .5f : m.speed() > 3.5f ? .25f : 0;
        mood.mouth += (M.clamp(glad, -1, 1) - mood.mouth) * e;
        mood.open += ((glad > .6f ? .8f : work) - mood.open) * e;
        mood.brow += ((glad < -.3f ? 1f : m.raising() ? -.8f : glad > .5f ? .8f : -.2f + .4f * M.drift(clock * .5f, seed + 5)) - mood.brow) * e;
        float push = (m.vx - oldVx) / Math.max(.004f, dt);
        oldVx = m.vx;
        swing += (M.clamp(-m.vx * .14f - push * .006f, -.8f, .8f) - swing) * M.ease(8, dt);
    }

    public float swing() { return swing; }
}
