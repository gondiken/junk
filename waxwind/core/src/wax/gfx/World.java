package wax.gfx;

import wax.sim.Boat;
import wax.sim.Course;
import wax.sim.Race;
import wax.sim.Rules;
import wax.sim.U;
import wax.sim.Wind;

/** Paints one race at sea: water, wind, islands, gates, boats and what the finger asks for. */
public final class World {
    private final Gl g;
    private final Cloth cloth;
    private final Ink solid, shade, still;
    private final Paint under, over, spray;
    private final Boats boats = new Boats();
    private Course built;
    private int grid = -1, cells;
    private static final int GRID = 96;

    // The wind's lines: x, y, age, life, size, a wait, and the places each has come from.
    private static final int STROKES = 46, TAIL = 10, SIZE = 6 + TAIL * 2;
    private final float[] strokes = new float[STROKES * SIZE];
    // Drops thrown up by bows: x, y, z, vx, vy, vz, age, size.
    private final float[] drops = new float[90 * 8];
    private int dropAt, roll = 7;
    private float time;
    private final float[] tmp = new float[2];

    public World(Gl g, Cloth c) {
        this.g = g;
        cloth = c;
        solid = new Ink(g);
        shade = new Ink(g);
        still = new Ink(g);
        under = new Paint(g);
        over = new Paint(g);
        spray = new Paint(g);
        float[] v = new float[GRID * GRID * 12];
        int n = 0;
        for (int j = 0; j < GRID; j++) for (int i = 0; i < GRID; i++) {
            int[] q = {0, 0, 1, 0, 0, 1, 1, 0, 1, 1, 0, 1};
            for (int k = 0; k < 12; k += 2) {
                v[n++] = i + q[k];
                v[n++] = j + q[k + 1];
            }
        }
        grid = g.buffer(v, n, false);
        cells = n / 2;
        for (int i = 0; i < drops.length; i += 8) drops[i + 6] = 9;
    }

    private float next() { return U.hash(roll++); }

    /** The rectangle of water in view: left, bottom, right, top. */
    private final float[] seen = new float[4];
    /** Whether the player now has to keep clear of somebody, or somebody of the player. */
    public boolean yield, clear;
    private boolean early;

    private void look(Cam c) {
        seen[0] = seen[1] = 1e9f;
        seen[2] = seen[3] = -1e9f;
        for (int i = 0; i < 4; i++) {
            c.water(i % 2 * c.w, i / 2 * c.h, tmp);
            seen[0] = Math.min(seen[0], tmp[0]);
            seen[1] = Math.min(seen[1], tmp[1]);
            seen[2] = Math.max(seen[2], tmp[0]);
            seen[3] = Math.max(seen[3], tmp[1]);
        }
    }

    public void step(Race r, Boats.Look[] looks, Cam c, float dt) {
        time += dt;
        look(c);
        Wind w = r.wind;
        float vw = seen[2] - seen[0] + 8, vh = seen[3] - seen[1] + 8, beat = 0.26f * U.clamp(c.width / 35, 0.4f, 1.6f);
        for (int i = 0; i < STROKES; i++) {
            int o = i * SIZE;
            float[] q = strokes;
            q[o + 2] += dt;
            float x = q[o], y = q[o + 1];
            if (q[o + 2] > q[o + 3] || x < seen[0] - 8 || x > seen[2] + 8 || y < seen[1] - 10 || y > seen[3] + 10) {
                q[o] = seen[0] - 4 + next() * vw;
                q[o + 1] = seen[1] - 2 + next() * vh;
                q[o + 3] = 3.4f + 3.0f * next();
                q[o + 2] = time < 0.1f ? next() * 3 : 0;
                q[o + 4] = 0.7f + 0.6f * next();
                q[o + 5] = 0;
                for (int k = 0; k < TAIL; k++) {
                    q[o + 6 + k * 2] = q[o];
                    q[o + 7 + k * 2] = q[o + 1];
                }
                continue;
            }
            w.at(x, y, null);
            // Lines wave a little, each in its own way.
            float sway = 1.9f * U.sin(time * 1.5f + i * 1.7f) / Math.max(3, w.speed);
            q[o] += (w.vx - w.vy * sway) * dt * 0.9f;
            q[o + 1] += (w.vy + w.vx * sway) * dt * 0.9f;
            if ((q[o + 5] += dt) > beat) {
                q[o + 5] -= beat;
                for (int k = TAIL - 1; k > 0; k--) {
                    q[o + 6 + k * 2] = q[o + 4 + k * 2];
                    q[o + 7 + k * 2] = q[o + 5 + k * 2];
                }
                q[o + 6] = q[o];
                q[o + 7] = q[o + 1];
            }
        }
        for (int i = 0; i < r.boats.length; i++) {
            Boat b = r.boats[i];
            looks[i].step(b, dt, time + i * 3.1f);
            looks[i].power += (U.step(0.42f, 0.88f, b.airSpeed / r.wind.base) - looks[i].power) * U.ease(dt, 0.35f);
            surge[i] += (U.step(1.05f, 1.18f, b.airSpeed / r.wind.base) - surge[i]) * U.ease(dt, 0.3f);
            float hard = b.waiting ? 0 : U.sat((b.speed - 4.2f) / 4) + 1.4f * U.sat(U.abs(b.turn) - 0.45f) * U.sat(b.speed / 5);
            if (c.width < 90 && next() < hard * dt * 26) {
                float s = next() < 0.5f ? -1 : 1, a = b.heading + s * (1.1f + next() * 0.6f), v = 0.9f + 1.6f * next();
                float f = 1.6f + next() * 1.4f;
                drop(b.x + U.sin(b.heading) * f + U.cos(b.heading) * s * 0.5f, b.y + U.cos(b.heading) * f - U.sin(b.heading) * s * 0.5f, 0.2f,
                    b.gx * 0.55f + U.sin(a) * v, b.gy * 0.55f + U.cos(a) * v, 1.6f + 1.8f * next(), 0.07f + 0.09f * next());
            }
        }
        ringAge += dt;
        for (int o = 0; o < drops.length; o += 8) {
            if (drops[o + 6] > 1.2f) continue;
            drops[o + 6] += dt;
            for (int k = 0; k < 3; k++) drops[o + k] += drops[o + 3 + k] * dt;
            drops[o + 5] -= 7 * dt;
            if (drops[o + 2] < 0) drops[o + 6] = 9;
        }
    }

    private void drop(float x, float y, float z, float vx, float vy, float vz, float size) {
        int o = dropAt * 8;
        dropAt = (dropAt + 1) % (drops.length / 8);
        drops[o] = x;
        drops[o + 1] = y;
        drops[o + 2] = z;
        drops[o + 3] = vx;
        drops[o + 4] = vy;
        drops[o + 5] = vz;
        drops[o + 6] = 0;
        drops[o + 7] = size;
    }

    /** How much of a gust each boat has in its sail, 0..1. */
    public final float[] surge = new float[8];

    /** Threads of wax that race along a hull while a gust carries it. */
    private void surges(Race r) {
        for (int i = 0; i < r.boats.length; i++) {
            Boat b = r.boats[i];
            if (surge[i] < 0.05f || b.waiting) continue;
            float sh = U.sin(b.heading), ch = U.cos(b.heading), z = r.course.wave(b.x, b.y, r.time) + 0.04f;
            for (int k = 0; k < 6; k++) {
                float q = (time * 1.5f + k * 0.377f) % 1, side = (k % 2 == 0 ? 1 : -1) * (2.7f + 0.55f * (k / 2)), f = 4.5f - 11 * q, l = 2.2f;
                float x = b.x + sh * f + ch * side, y = b.y + ch * f - sh * side, on = surge[i] * U.sin(U.PI * q);
                under.wax(1).kind(Paint.BAND, 0.3f, 0);
                under.line(x, y, x - sh * l, y - ch * l, z, 0.24f, 0.06f, 0, 1, on, 0);
            }
        }
    }

    private float ringX, ringY, ringAge = 9;

    /** Rings of dye that run out from where the player's boat went through a gate. */
    public void ripple(float x, float y) {
        ringX = x;
        ringY = y;
        ringAge = 0;
    }

    private void rings() {
        if (ringAge > 2) return;
        for (int k = 0; k < 3; k++) {
            float q = (ringAge - k * 0.16f) / 1.3f;
            if (q <= 0 || q >= 1) continue;
            float out = 1 - (1 - q) * (1 - q), r = 1.5f + (9 - 1.5f * k) * out;
            if (k == 1) under.dye(0.05f, 0.45f, 1.0f, 1 - q); else under.wax(0.9f * (1 - q));
            under.kind(Paint.RING, 0.93f - 0.05f * (1 - q), 0);
            under.disc(ringX, ringY, 0.03f, r);
        }
    }

    public void splash(float x, float y, int n) {
        for (int i = 0; i < n; i++) {
            float a = next() * 6.28f, v = 1 + 2.5f * next();
            drop(x, y, 0.2f, U.sin(a) * v, U.cos(a) * v, 2 + 2.5f * next(), 0.08f + 0.12f * next());
        }
    }

    // ---- What does not move: islands --------------------------------------------------------------------------

    private void build(Course c) {
        built = c;
        still.clear();
        int n = 0;
        for (Course.Island l : c.islands) island(l, n++);
    }

    private static float shore(float a, int seed, float k) {
        // Lobed like the rocks on old cloths.
        return 1 + 0.10f * U.sin(3 * a + seed) + 0.055f * U.abs(U.sin(5.5f * a + seed * 2 + k)) + 0.05f * U.sin(2 * a - seed);
    }

    private void island(Course.Island l, int number) {
        float base = 160 + number * 9;
        float[][] steps = {{1.0f, 0f, 0.55f}, {0.84f, 0.55f, 1.35f}, {0.66f, 1.35f, 2.4f}, {0.46f, 2.4f, 3.5f}, {0.26f, 3.5f, 4.4f}};
        int cols = 49;
        for (int s = 0; s < steps.length; s++) {
            float r = l.r * steps[s][0], ox = l.x + l.r * 0.05f * s * U.sin(l.seed), oy = l.y + l.r * 0.07f * s;
            float dark = 0.18f + 0.13f * s;
            still.dye(dark * 0.6f, 0.35f + 0.16f * s, 0.06f + 0.08f * s).with(s == 0 ? 5 : s % 2 == 0 ? 10 : 7, 0.25f + dark * 0.7f, 0.8f, 0.1f).area(base + s);
            float[] p = new float[cols * 4 * 5];
            for (int j = 0; j < 4; j++) for (int i = 0; i < cols; i++) {
                float a = 2 * U.PI * i / (cols - 1), q = r * shore(a, l.seed, s) * (j == 0 ? 1 : j == 1 ? 0.985f : j == 2 ? 0.93f : 0);
                int o = (j * cols + i) * 5;
                p[o] = ox + U.sin(a) * q;
                p[o + 1] = oy + U.cos(a) * q;
                p[o + 2] = j == 0 ? steps[s][1] - 0.1f : j == 1 ? steps[s][2] - 0.2f : steps[s][2];
                p[o + 3] = p[o] / 5.5f;
                p[o + 4] = j == 0 ? (p[o + 1] - 0.8f) / 5.5f : p[o + 1] / 5.5f;
            }
            still.grid(p, cols, 4);
        }
        int trees = l.r > 6 ? 3 : 2;
        for (int k = 0; k < trees; k++) {
            float a = l.seed + k * 2.3f, d = l.r * (k == 0 ? 0.10f : 0.52f);
            palm(l.x + U.sin(a) * d, l.y + U.cos(a) * d + l.r * 0.15f, k == 0 ? 4.2f : 1.5f, 3.4f + 0.8f * U.hash(l.seed + k), l.seed + k * 5, base + 5 + k);
        }
    }

    private void palm(float x, float y, float z, float tall, int seed, float area) {
        float bend = U.hash(seed) * 1.6f - 0.8f;
        still.dye(0.2f, 0.9f, 0.35f).with(21, 0.6f, 1, 0.5f).area(area);
        float[] p = new float[7 * 6 * 5];
        for (int j = 0; j < 6; j++) for (int i = 0; i < 7; i++) {
            float q = j / 5f, a = 2 * U.PI * i / 6, r = 0.20f - 0.08f * q;
            int o = (j * 7 + i) * 5;
            p[o] = x + bend * q * q + U.cos(a) * r;
            p[o + 1] = y - 0.3f * q + U.sin(a) * r;
            p[o + 2] = z + tall * q;
            p[o + 3] = i / 6f;
            p[o + 4] = q;
        }
        still.grid(p, 7, 6);
        still.dye(0.75f, 0.70f, 0.02f).with(-1, 0, 0, 0).area(area + 0.0f + 1);
        still.pattern = -1;
        for (int k = 0; k < 9; k++) {
            float a = 2 * U.PI * (k + 0.4f * U.hash(seed + k)) / 9, len = 1.9f + 0.5f * U.hash(seed * 3 + k);
            still.area = area + (k % 2 == 0 ? 1 : 1.5f);
            float[] f = new float[3 * 7 * 5];
            for (int j = 0; j < 7; j++) for (int i = 0; i < 3; i++) {
                float q = j / 6f, s = (i - 1) * 0.34f * U.sin(U.PI * Math.min(1, q * 0.92f + 0.06f));
                int o = (j * 3 + i) * 5;
                f[o] = x + bend + U.sin(a) * len * q + U.cos(a) * s;
                f[o + 1] = y - 0.3f + U.cos(a) * len * q - U.sin(a) * s;
                f[o + 2] = z + tall + 0.75f * U.sin(q * 2.6f) - 0.9f * q * q - U.abs(i - 1) * 0.12f;
                f[o + 3] = q;
                f[o + 4] = i / 2f;
            }
            still.grid(f, 3, 7);
        }
    }

    // ---- One frame --------------------------------------------------------------------------------------------

    /** What the game wants shown besides the race itself. */
    public static final class Show {
        /** Shows the arrows of who goes first a little sooner, for the lesson about them. */
        public boolean early;
        public boolean finger, gates = true, wind = true, fine;
        public float fingerX, fingerY, course, hint, hintX, hintY;
        public Boat you;
        /** The coach, when it swims ahead to show the way, and how much of it is up. */
        public Turtle turtle;
        public float up;
        public float mark = 2.2f;
    }

    private final float[] ga = new float[32], gb = new float[32], la = new float[48], lb = new float[48];

    public void draw(Race r, Boats.Look[] looks, Cam c, Show s) {
        early = s.early;
        if (built != r.course) build(r.course);
        look(c);
        water(r, c, s);
        under.clear();
        over.clear();
        spray.clear();
        solid.clear();
        shade.clear();
        wakes(r, looks);
        if (s.wind) wind(r, c);
        if (s.gates) gates(r, s);
        rings();
        surges(r);
        if (s.you != null) asks(r, s);
        if (s.turtle != null && s.up > 0.02f) s.turtle.draw(under, s.turtle.x, s.turtle.y, 0.05f, 2.1f * (0.6f + 0.4f * s.up), s.turtle.heading, false, s.up);
        g.depth(false, false);
        g.blend(Gl.ALPHA);
        under.draw(cloth, c.view);

        for (int i = 0; i < r.boats.length; i++) {
            Boat b = r.boats[i];
            if (b.x < seen[0] - 9 || b.x > seen[2] + 9 || b.y < seen[1] - 12 || b.y > seen[3] + 9) continue;
            boats.add(solid, shade, b, looks[i], i, s.fine || c.width < 24);
        }
        // Shadows once per pixel, however many parts lie over each other.
        g.once(true);
        shade.drawTint(cloth, c.view, 1.15f, 0.12f, 0.12f, 0.27f);
        g.once(false);
        g.blend(Gl.OFF);
        g.depth(true, true);
        g.cull(false);
        still.draw(cloth, c.view, 1);
        solid.draw(cloth, c.view, 1);
        g.depth(true, false);
        g.blend(Gl.ALPHA);
        spray.draw(cloth, c.view);
        g.depth(false, false);
        over.draw(cloth, c.view);
    }

    private void water(Race r, Cam c, Show show) {
        Wind w = r.wind;
        java.util.Arrays.fill(gb, 0);
        for (int i = 0; i < Math.min(8, w.gusts.length); i++) {
            Wind.Gust q = w.gusts[i];
            ga[i * 4] = q.x;
            ga[i * 4 + 1] = q.y;
            ga[i * 4 + 2] = q.rx;
            ga[i * 4 + 3] = q.ry;
            gb[i * 4] = q.strength;
        }
        java.util.Arrays.fill(lb, 0);
        for (int i = 0; i < w.leeCount; i++) {
            Wind.Lee q = w.lees[i];
            la[i * 4] = q.x;
            la[i * 4 + 1] = q.y;
            la[i * 4 + 2] = q.ax;
            la[i * 4 + 3] = q.ay;
            lb[i * 4] = q.length;
            lb[i * 4 + 1] = q.width;
            lb[i * 4 + 2] = q.spread;
            lb[i * 4 + 3] = q.strength;
        }
        cloth.use(cloth.sea, c.view);
        int id = cloth.sea.id;
        // The grid keeps to whole steps of the sea, so its corners never swim.
        float need = Math.max(seen[2] - seen[0], seen[3] - seen[1]) + 8, cell = 0.5f;
        while (cell * (GRID - 2) < need) cell *= 1.25f;
        g.set4(cloth.sea.at("at"), (float) Math.floor((seen[0] - 3) / cell) * cell, (float) Math.floor((seen[1] - 3) / cell) * cell, cell, cell);
        g.set4v(cloth.sea.at("gustA"), 8, ga);
        g.set4v(cloth.sea.at("gustB"), 8, gb);
        g.set4v(cloth.sea.at("leeA"), 12, la);
        g.set4v(cloth.sea.at("leeB"), 12, lb);
        Course k = r.course;
        g.set4(cloth.sea.at("swell"), k.swell, 2 * U.PI / Course.WAVE, Course.WAVE_SPEED * r.time, 0);
        g.set4(cloth.sea.at("tide"), k.tide, k.tideX, k.tideHalf, k.tide * r.time);
        g.set4(cloth.sea.at("hem"), k.side, (k.top + k.bottom) / 2, (k.top - k.bottom) / 2, 0);
        g.set4(cloth.sea.at("mood"), c.w / 1080f * U.clamp(46 / c.width, 0.6f, 1.5f), c.width / c.w * 0.035f, 0, 0);
        g.depth(false, false);
        g.blend(Gl.OFF);
        g.cull(false);
        g.bind(grid, 0, new int[]{2}, false);
        g.unbind(1);
        g.triangles(0, cells);
    }

    private void wind(Race r, Cam c) {
        Course k = r.course;
        float fat = U.clamp(c.width / 40, 0.35f, 2.4f);
        for (int i = 0; i < STROKES; i++) {
            int o = i * SIZE;
            float[] q = strokes;
            float x = q[o], y = q[o + 1], age = q[o + 2], life = q[o + 3];
            if (U.abs(x) > k.side - 1 || y > k.top - 1 || y < k.bottom + 1 || life == 0) continue;
            r.wind.at(x, y, null);
            float rel = r.wind.speed / r.wind.base;
            // Still air shows no lines at all; a gust draws them bold.
            float cover = U.sat(age / 0.5f) * U.sat((life - age) / 0.6f) * U.step(0.50f, 0.95f, rel) * (0.50f + 0.42f * U.step(1.0f, 1.45f, rel));
            if (cover < 0.02f) continue;
            float half = (0.075f + 0.075f * rel) * q[o + 4] * fat, z = k.wave(x, y, r.time) + 0.02f;
            under.wax(cover).kind(Paint.BAND, 0.25f, 0);
            float px = x, py = y;
            under.from().to(q[o + 6 + TAIL * 2 - 2], q[o + 7 + TAIL * 2 - 2], half / (TAIL + 1), 0);
            for (int j = TAIL - 1; j >= 0; j--) {
                float tx = j == 0 ? x : q[o + 4 + j * 2], ty = j == 0 ? y : q[o + 5 + j * 2];
                float a = 1 - j / (float) (TAIL + 1);
                under.to(tx, ty, half * a, U.sat(a * 2.2f));
            }
            // Every line ends in a curl, the old way of drawing wind; it rolls up as the line grows.
            int turn = i % 2 == 0 ? 1 : -1;
            float go = (float) Math.atan2(x - q[o + 8], y - q[o + 9]), size = (0.75f + 0.35f * q[o + 4]) * fat, roll = U.step(0.1f, 1.5f, age);
            for (int j = 0; j < 14; j++) {
                float e = (j + 1) / 14f, a = go + turn * (e * 5.4f * roll), l = size * 5.4f / 14 * (1.25f - 0.95f * e * roll);
                float tx = px + U.sin(a) * l, ty = py + U.cos(a) * l;
                under.to(tx, ty, half * (1 + 0.25f * e), 1);
                px = tx;
                py = ty;
            }
            under.lay(z, 1);
            under.kind(Paint.DISC, 0.1f, 0);
            under.disc(px, py, z, half * 1.7f);
        }
    }

    private void wakes(Race r, Boats.Look[] looks) {
        for (int i = 0; i < r.boats.length; i++) {
            float[] t = looks[i].trail;
            Boat b = r.boats[i];
            int n = 72, last = (looks[i].trailAt + n - 1) % n;
            float px = b.x - U.sin(b.heading) * 2.9f, py = b.y - U.cos(b.heading) * 2.9f, pa = 0, run = 0;
            for (int k = 0; k < n - 1; k++) {
                int o = ((last - k + n) % n) * 4;
                float x = t[o], y = t[o + 1], age = t[o + 2], str = t[o + 3];
                if (str <= 0 || age > 7) break;
                float dx = px - x, dy = py - y, l = U.sqrt(dx * dx + dy * dy);
                if (l < 0.02f) continue;
                if (l > 4) break;
                float nx = -dy / l, ny = dx / l, f0 = str * U.sat(1 - pa / 6.5f), f1 = str * U.sat(1 - age / 6.5f);
                float w0 = 0.35f + 0.52f * pa, w1 = 0.35f + 0.52f * age, z = r.course.wave(x, y, r.time) + 0.015f;
                // Two lines of dots run apart, with a smooth pale way between them close behind.
                for (int s = -1; s <= 1; s += 2) {
                    under.wax(0.80f).kind(Paint.DOTS, 1.5f, 0);
                    under.line(x + nx * w1 * s, y + ny * w1 * s, px + nx * w0 * s, py + ny * w0 * s, z, 0.10f + 0.02f * age, 0.10f + 0.02f * pa, (run + l) / 0.62f, run / 0.62f, f1, f0);
                }
                if (age < 2.6f) {
                    under.wax(0.42f).kind(Paint.BAND, 0.8f, 0);
                    under.line(x, y, px, py, z, 0.22f + age * 0.10f, 0.22f + pa * 0.10f, 0, 1, U.sat(1 - age / 2.6f), U.sat(1 - pa / 2.6f));
                }
                run += l;
                px = x;
                py = y;
                pa = age;
            }
        }
        for (int o = 0; o < drops.length; o += 8) {
            if (drops[o + 6] > 1.2f) continue;
            spray.wax(0.95f * U.sat(3 - drops[o + 6] * 2.4f)).kind(Paint.DISC, 0.1f, 0);
            spray.disc(drops[o], drops[o + 1], drops[o + 2], drops[o + 7]);
        }
    }

    private void gates(Race r, Show s) {
        Course.Gate next = s.you == null ? null : r.next(s.you);
        int at = s.you == null ? 0 : Math.max(0, r.passed[0]);
        if (r.state != Race.SAIL || next == r.course.line || r.time < 12) buoys(r, r.course.line, next == r.course.line, r.state != Race.SAIL || next == r.course.line, 0);
        for (int i = 0; i < r.course.gates.length; i++) {
            Course.Gate q = r.course.gates[i];
            // Gates of later laps can lie on the same water; the one due next is drawn.
            boolean hidden = false;
            for (int k = 0; k < r.course.gates.length; k++) {
                Course.Gate o = r.course.gates[k];
                if (k != i && o.x == q.x && o.y == q.y && (o == next || q != next && k < i)) hidden = true;
            }
            // Only what lies ahead: the gate that is due and the one after it.
            if (hidden || s.you != null && q != next && (i < at || i > at + 1)) continue;
            buoys(r, q, q == next, i == r.course.gates.length - 1 && i >= at, i + 1);
        }
        if (next == null) return;
        // Chevrons run through the gate that is due.
        float side = next.across(s.you.x, s.you.y) > 0 ? -1 : 1, tx = -next.uy * side, ty = next.ux * side, turn = (float) Math.atan2(tx, ty);
        boolean line = next == r.course.line && r.state == Race.COUNT;
        if (line) {
            for (int i = 0; i < Race.COUNTDOWN; i++) {
                float a = (i + 0.5f) / Race.COUNTDOWN * 2 - 1, on = U.sat((r.clock - i) * 2);
                under.dye(0.05f, 0.2f + 0.7f * on, 1.0f * on, 1).kind(Paint.DISC, 0.05f, 0);
                under.wax(1).kind(Paint.DISC, 0.05f, 0);
                under.disc(next.x + next.ux * a * next.half, next.y + next.uy * a * next.half, 0.03f, 0.75f);
                under.dye(0.05f, 0.15f, 1.0f, on).kind(Paint.DISC, 0.05f, 0);
                under.disc(next.x + next.ux * a * next.half, next.y + next.uy * a * next.half, 0.03f, 0.55f);
            }
        }
        under.wax(0.9f).kind(Paint.DOTS, 1.4f, 0);
        under.line(next.buoy(0, false), next.buoy(0, true), next.buoy(1, false), next.buoy(1, true), 0.03f, 0.13f, 0.13f, 0, next.half * 2 / 0.9f, 1, 1);
        if (line) return;
        int n = Math.max(2, Math.round(next.half * 2 / 5));
        for (int i = 0; i < n; i++) for (int k = 0; k < 2; k++) {
            float a = ((i + 0.5f) / n * 2 - 1) * next.half, q = (time * 0.7f + k * 0.5f) % 1, d = (q - 0.5f) * 7;
            under.dye(0.05f, 0.15f, 0.95f, U.sin(q * U.PI));
            under.sign("chevron", next.x + next.ux * a + tx * d, next.y + next.uy * a + ty * d, 0.03f, 1.15f, turn, false, 0, 0);
        }
    }

    private final float[] pole = new float[5 * 7 * 14];

    private void buoys(Race r, Course.Gate q, boolean next, boolean end, int number) {
        for (int k = 0; k < 2; k++) {
            float x = q.buoy(k, false), y = q.buoy(k, true), z = r.course.wave(x, y, r.time) + 0.10f * U.sin(time * 1.6f + x + k), tip = 0.05f * U.sin(time * 1.2f + y);
            float[] body = next ? Livery.RED : Livery.PALE, band = next ? Livery.GOLD : Livery.SEA;
            float area = 230 + k + (next ? 2 : 0);
            // A woven float, a bamboo pole and a long pennant that tells the wind.
            solid.dye(body).with(16, band).area(area);
            int cols = 13, rows = 8;
            float[] p = new float[cols * rows * 5];
            for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
                float a = 2 * U.PI * i / (cols - 1), e = U.PI * j / (rows - 1), rr = U.sin(e) * 0.85f;
                int o = (j * cols + i) * 5;
                p[o] = x + U.cos(a) * rr;
                p[o + 1] = y + U.sin(a) * rr;
                p[o + 2] = z + 0.35f - U.cos(e) * 0.70f;
                p[o + 3] = i / (cols - 1f) * 2;
                p[o + 4] = j / (rows - 1f) * 0.5f;
            }
            solid.grid(p, cols, rows);
            float tall = next ? 5.0f : 3.6f;
            solid.dye(0.05f, 0.75f, 0.12f).area(area + 4);
            float[] m = new float[6 * 2 * 5];
            for (int j = 0; j < 2; j++) for (int i = 0; i < 6; i++) {
                float a = 2 * U.PI * i / 5;
                int o = (j * 6 + i) * 5;
                p[o] = 0;
                m[o] = x + U.cos(a) * 0.09f + tip * tall * j;
                m[o + 1] = y + U.sin(a) * 0.09f;
                m[o + 2] = z + 0.8f + (tall - 0.8f) * j;
            }
            solid.grid(m, 6, 2);
            r.wind.at(x, y, null);
            float v = Math.max(0.5f, r.wind.speed), dx = r.wind.vx / v, dy = r.wind.vy / v, len = (next ? 3.4f : 2.2f) * (0.55f + 0.45f * U.sat(v / 7)), droop = 1.4f * U.sat(1 - v / 6);
            solid.dye(body).with(end ? 8 : next ? 7 : -1, band).area(area + 8);
            if (!end && !next) solid.pattern = -1;
            float[] f = new float[3 * 10 * 5];
            for (int j = 0; j < 10; j++) for (int i = 0; i < 3; i++) {
                float e = j / 9f, w = 0.30f * e * U.sin(time * 8 - e * 7 + x), h = (next ? 0.62f : 0.42f) * (1 - 0.72f * e);
                int o = (j * 3 + i) * 5;
                f[o] = x + tip * tall + dx * e * len - dy * w;
                f[o + 1] = y + dy * e * len + dx * w;
                f[o + 2] = z + tall - 0.6f + (i - 1) * h - droop * e * e;
                f[o + 3] = e * 1.3f;
                f[o + 4] = i * 0.25f;
            }
            solid.grid(f, 3, 10);
            under.dye(1.15f, 0.12f, 0.12f, 0.34f).kind(Paint.DISC, 0.2f, 0);
            under.disc(x + 0.4f, y + 0.2f, 0.02f, 0.95f);
        }
    }

    /** The course asked for, and whose way it is when two boats are about to meet. */
    private void asks(Race r, Show s) {
        Boat you = s.you;
        if (s.finger && !you.waiting) {
            float h = you.spin > 0 ? you.heading : you.course, x = you.x + U.sin(h) * 4.4f, y = you.y + U.cos(h) * 4.4f, len = 15;
            under.dye(0.05f, 0.10f, 0.95f, 0.95f).kind(Paint.DOTS, 1.35f, 0);
            under.line(x, y, x + U.sin(h) * len, y + U.cos(h) * len, 0.04f, 0.27f, 0.20f, -time * 1.6f, len / 1.35f - time * 1.6f, 1, 0.55f);
            under.dye(0.05f, 0.10f, 0.95f, 1);
            under.sign("chevron", x + U.sin(h) * (len + 1), y + U.cos(h) * (len + 1), 0.04f, 1.0f, h, false, 0, 0);
        }
        if (s.hint > 0) {
            float dx = s.hintX - you.x, dy = s.hintY - you.y, d = U.sqrt(dx * dx + dy * dy), press = 1 + 0.12f * U.sin(time * 4);
            under.wax(0.9f * s.hint).kind(Paint.DOTS, 1.35f, 0);
            under.line(you.x + dx / d * 4.4f, you.y + dy / d * 4.4f, s.hintX - dx / d * 2.6f, s.hintY - dy / d * 2.6f, 0.04f, 0.24f, 0.24f, -time * 1.6f, d / 1.35f - time * 1.6f, 1, 1);
            float q = (time * 0.8f) % 1;
            under.wax(s.hint * (1 - q)).kind(Paint.RING, 0.86f, 0);
            under.disc(s.hintX, s.hintY, 0.04f, 1.6f + q * 3.4f);
            over.dye(0.05f, 0.10f, 1.0f, s.hint);
            over.sign("finger", s.hintX, s.hintY, 0.05f, 2.1f * press, 0.25f, false, 0.0f, 0);
        }
        if (you.spin > 0) {
            // The penalty: the whole turn that has to be made is painted round the boat.
            float a0 = you.heading, dir = you.spinSide, all = you.spin;
            under.from();
            for (int i = 0; i <= 30; i++) {
                float a = a0 + dir * all * i / 30;
                under.to(you.x + U.sin(a) * 5.6f, you.y + U.cos(a) * 5.6f, 0.42f, 1);
            }
            under.wax(0.95f).kind(Paint.BAND, 0.05f, 0);
            under.lay(0.04f, 1);
            float e = a0 + dir * all;
            under.dye(1.15f, 0.45f, 0.35f, 1);
            under.sign("chevron", you.x + U.sin(e) * 5.6f, you.y + U.cos(e) * 5.6f, 0.05f, 1.7f, e + dir * U.PI / 2, false, 0.13f, 0);
            under.wax(1);
            under.sign("chevron", you.x + U.sin(e) * 5.6f, you.y + U.cos(e) * 5.6f, 0.05f, 1.6f, e + dir * U.PI / 2, false, 0, 0);
        }
        yield = clear = false;
        float soon = early ? 6 : 4.5f;
        if (!r.strict || r.state != Race.SAIL || r.place[0] > 0) return;
        for (int i = 1; i < r.boats.length; i++) {
            Boat o = r.boats[i];
            if (r.place[i] > 0 || o.waiting || o.spin > 0 || you.spin > 0) continue;
            float m = Rules.meets(you, you.gx, you.gy, o, early ? 8 : 4.2f, soon);
            if (m <= 0) continue;
            // The boat with the right of way lays its course across the water; the other one goes round it.
            boolean mine = Rules.yields(o, you);
            if (mine) clear = true; else yield = true;
            Boat b = mine ? you : o;
            float cover = U.sat((soon - m) / 1.0f), h = b.heading;
            float[] d = mine ? Livery.RED : Livery.RIVALS[(i - 1) % 5].sail;
            for (int k = 0; k < 7; k++) {
                float q = 5 + k * 2.1f + (time * 2.1f) % 2.1f;
                under.wax(cover * U.sat((20 - q) / 5));
                under.sign("chevron", b.x + U.sin(h) * q, b.y + U.cos(h) * q, 0.04f, 1.35f, h, false, 0.13f, 0);
                under.dye(d[0], d[1], d[2], cover * U.sat((20 - q) / 5));
                under.sign("chevron", b.x + U.sin(h) * q, b.y + U.cos(h) * q, 0.04f, 1.35f, h, false, -0.05f, 0);
            }
        }
    }
}
