package cut.gfx;

import cut.sim.Kite;

/** How one kite looks: its cut, paper, eyes and tail, how the wind bends it, and its line. */
public final class Look {
    /** The size of a kite: units for each 100 dots of its cut. */
    public static final float SIZE = 0.48f;
    private static final int M = 6;
    /** For each shape: the eyes, dots from the middle, and their size. */
    private static final float[][] EYES = {{36, 74, .52f}, {24, 62, .42f}, {46, 98, .52f}, {34, 40, .5f}, {15, 64, .34f}, {34, 76, .48f}, {52, 116, .54f}, {30, 78, .44f}};
    /** How far below the middle the tail is tied. */
    private static final float[] TIE = {208, 128, 200, 200, 150, 222, 200, 212};

    public int shape, tail, accent, line = 0xd8452f;
    public Art.Paper paper;
    public final Rope rope = new Rope(15, 0.17f), twin = new Rope(12, 0.17f);
    public float blink = 2, lookX = 1, lookY;
    /** Strands left when last looked, and where the loose ones hang, from the kite. */
    public final float[] wound = {-1, -1, -1};
    private final float[] px = new float[(M + 1) * (M + 1)], py = new float[(M + 1) * (M + 1)], qx = new float[(M + 1) * (M + 1)], qy = new float[(M + 1) * (M + 1)];
    private float bank, belly, flap;
    public float size = SIZE;
    /** The finger tugs the line: it hums. */
    public float hum;

    public void reset(float x, float y) {
        rope.put(x, y, x < 5 ? 0.8f : -0.8f, -0.3f);
        twin.put(x, y, x < 5 ? 0.7f : -0.7f, -0.4f);
        wound[0] = wound[1] = wound[2] = -1;
        bank = belly = 0;
    }

    /** A new line, but the same kite where it is. */
    public void mend() { wound[0] = wound[1] = wound[2] = -1; }

    public void step(Kite k, float wx, float wy, float dt) {
        float ca = (float) Math.cos(k.a), sa = (float) Math.sin(k.a), side = -k.vx * sa + k.vy * ca;
        bank += (Math.max(-1, Math.min(1, side * 0.14f)) - bank) * Math.min(1, dt * 9);
        belly += (k.taut * 0.7f + k.speed() * 0.03f - belly) * Math.min(1, dt * 8);
        flap += dt * (9 + k.speed() * 1.6f);
        float s = size / 100, d = TIE[shape] * s, tx = k.x - ca * d, ty = k.y - sa * d;
        float gx = wx * 1.2f + (float) Math.sin(flap * 0.35f) * 5, gy = wy - 13;
        rope.step(tx, ty, gx, gy, 2.6f, dt, true);
        twin.step(tx, ty, gx + 6, gy + 1, 2.4f, dt, true);
        blink -= dt;
        if (blink < -0.13f) blink = 1.6f + 2.4f * Math.abs((float) Math.sin(flap * 1.7f + shape));
    }

    private void bend(float x, float y, float a, Art.Cut c) {
        float s = size / 100, ca = (float) Math.cos(a - Math.PI / 2), sa = (float) Math.sin(a - Math.PI / 2);
        for (int j = 0; j <= M; j++) for (int i = 0; i <= M; i++) {
            float lx = (i / (float) M - c.ax) * c.w * s, ly = (c.ay - j / (float) M) * c.h * s, w = lx / (c.w * s * 0.5f);
            // The wings fold back as the paper bellies, one more than the other in a turn, and shiver at their tips.
            float fold = w * w * (0.10f + 0.10f * belly) + bank * w * 0.10f + 0.022f * (float) Math.sin(flap * 1.9f + w * 3) * Math.abs(w);
            float nx = lx * (1 - 0.07f * belly - 0.10f * Math.abs(bank) * (bank * w > 0 ? 1.6f : 0.4f)), ny = ly - fold * 0.9f;
            int o = j * (M + 1) + i;
            px[o] = x + nx * ca - ny * sa;
            py[o] = y + nx * sa + ny * ca;
        }
    }

    public void shadow(Art art, Kite k, float dx, float dy, float alpha) {
        Art.Cut c = art.get("kite" + shape);
        bend(k.x, k.y, k.a, c);
        for (int i = 0; i < px.length; i++) { qx[i] = px[i] + dx; qy[i] = py[i] + dy; }
        art.bent(c, null, qx, qy, M, 0x1c1420, 0, alpha);
    }

    public void draw(Art art, Kite k, Art.Paper plain) {
        tails(art, k, plain);
        body(art, k.x, k.y, k.a, plain, k.stun > 0 || k.cut || k.dizzy() > 0.35f);
        float z = k.cut ? 0 : Math.min(1, k.dizzy() * 1.6f);
        // Dizzy from circling: scraps go round its head, the way it turned.
        if (z > 0.05f) for (int i = 0; i < 4; i++) {
            float q = flap * 0.35f * Math.signum(k.spin) + i * 1.571f;
            art.lay(art.get("drop"), plain, k.x + 0.95f * z * (float) Math.cos(q), k.y + 0.75f + 0.27f * z * (float) Math.sin(q), 0.42f * z, q, 1, i % 2 == 0 ? 0xf2c14e : 0xfff3dc, 0xffffff, 1);
        }
    }

    /** The kite alone, for signs as well. */
    public void body(Art art, float x, float y, float a, Art.Paper plain, boolean dizzy) {
        Art.Cut c = art.get("kite" + shape);
        bend(x, y, a, c);
        art.bent(c, paper, px, py, M, 0xffffff, accent, 1);
        float s = size / 100, ca = (float) Math.cos(a - Math.PI / 2), sa = (float) Math.sin(a - Math.PI / 2);
        float[] e = EYES[shape];
        Art.Cut eye = art.get("eye"), pupil = art.get("pupil");
        float l = (float) Math.sqrt(lookX * lookX + lookY * lookY) + 1e-4f, r = 15 * e[2] * s * Math.min(1, l);
        for (int i = -1; i <= 1; i += 2) {
            float ex = e[0] * i * s * (1 - 0.07f * belly), ey = (e[1] - 7) * s, wx = x + ex * ca - ey * sa, wy = y + ex * sa + ey * ca;
            if (blink < 0) {
                // Shut: one dark stroke on the paper.
                float w = 40 * s * e[2] * 0.95f, bx = 0, by = 0;
                for (int q = 0; q <= 8; q++) {
                    float u = q / 4f - 1, gx = u * w, gy = (0.8f * u * u - 0.45f) * w * 0.7f, hx = wx + gx * ca - gy * sa, hy = wy + gx * sa + gy * ca, dx = hx - bx, dy = hy - by, m = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, b = 0.028f * size / SIZE;
                    if (q > 0) for (int o = 0; o < 2; o++) art.strand(art.get("thread"), plain, bx, by, -dy / m * b * (2.1f - o), dx / m * b * (2.1f - o), hx, hy, -dy / m * b * (2.1f - o), dx / m * b * (2.1f - o), 0.1f, 0.12f, o == 0 ? 0xf4ead6 : 0x241c22, 1);
                    bx = hx; by = hy;
                }
                continue;
            }
            art.shade(eye, wx + 0.03f, wy - 0.04f, size * e[2] * 1.1f, 0, 1, 0x1c1420, 0.35f);
            art.lay(eye, plain, wx, wy, size * e[2], a - 1.57f, 1, 0xffffff, 0xffffff, 1);
            float qx = wx + (dizzy ? 0 : lookX / l * r), qy = wy + (dizzy ? 0 : lookY / l * r);
            art.lay(pupil, plain, qx, qy, size * e[2] * (dizzy ? 0.6f : 0.95f), 0, 1, 0xffffff, 0xffffff, 1);
        }
    }

    private void string(Art art, Rope r, Art.Paper plain, int colour, float w) {
        Art.Cut t = art.get("thread");
        float at = 0;
        for (int i = 1; i < r.n; i++) {
            float dx = r.x[i] - r.x[i - 1], dy = r.y[i] - r.y[i - 1], l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, nx = -dy / l * w, ny = dx / l * w;
            art.strand(t, plain, r.x[i - 1], r.y[i - 1], nx, ny, r.x[i], r.y[i], nx, ny, at, at + l * 1.6f, colour, 1);
            at += l * 1.6f;
        }
    }

    /** The tail alone, for signs. */
    public void ribbon(Art art, Art.Paper plain) { tails(art, null, plain); }

    private void tails(Art art, Kite k, Art.Paper plain) {
        float s = size / SIZE;
        rope.link = 0.17f * s;
        twin.link = 0.17f * s;
        string(art, rope, plain, 0xe9dcc2, 0.032f * s);
        if (tail == 3) string(art, twin, plain, 0xe9dcc2, 0.032f * s);
        Art.Cut scrap = art.get("scrap"), drop = art.get("drop"), bow = art.get("bow"), disc = art.get("disc");
        for (int i = 1; i < rope.n; i++) {
            float a = (float) Math.atan2(rope.y[i] - rope.y[i - 1], rope.x[i] - rope.x[i - 1]);
            if (tail == 1) art.lay(scrap, paper, rope.x[i], rope.y[i], (0.52f - i * 0.02f) * s, a, 1, 0xffffff, accent, 1);
            if (tail == 2 && i % 2 == 1) art.lay(disc, plain, rope.x[i], rope.y[i], (0.30f - i * 0.009f) * s, a, 1, i % 4 == 1 ? accent : 0xffffff, accent, 1);
            if (tail == 3 && i < twin.n && i % 3 == 0) art.lay(drop, paper, twin.x[i], twin.y[i], 0.5f * s, a + 1.57f, 1, 0xffffff, accent, 1);
            if (tail == 4) for (int q = -1; q <= 1; q += 2) if (i % 2 == 0) art.lay(drop, plain, rope.x[i], rope.y[i], 0.46f * s, a + 1.57f + q * 0.9f, 1, accent, accent, 1);
            if (tail == 5) art.lay(scrap, i % 2 == 0 ? paper : plain, rope.x[i], rope.y[i], (0.34f + 0.3f * (float) Math.sin(i * 0.5f)) * s, a + 0.7f, 1, i % 2 == 0 ? 0xffffff : accent, accent, 1);
        }
        // One bow for each strand the line still has.
        int left = k == null ? 0 : (int) Math.ceil(k.strands);
        for (int b = 0; b < left; b++) {
            int i = 4 + b * 4;
            float a = (float) Math.atan2(rope.y[i] - rope.y[i - 1], rope.x[i] - rope.x[i - 1]) + 1.57f;
            art.lay(bow, plain, rope.x[i], rope.y[i], 0.52f * s, a, 1, line, 0xffffff, 1);
        }
    }

    /** 1 while the bare thread is shown as the thing to cut. */
    public float glow;

    /** The line, from its spool to the kite: coloured glass in the middle, pale thread at both ends. */
    public void line(Art art, Kite k, Art.Paper plain, float shiver, float at) {
        float whole = k.length(), w = 0.030f + 0.012f * Math.min(3, k.strands), along = 0;
        Art.Cut glass = art.get("glass"), bare = art.get("thread");
        int steps = 56;
        float x0 = k.lx[0], y0 = k.ly[0];
        float low = whole - k.glassEnd(), high = whole - k.glassTop();
        for (int pass = 0; pass < 2; pass++) {
            along = 0;
            x0 = k.lx[0]; y0 = k.ly[0];
            for (int i = 1; i <= steps; i++) {
                float f = i / (float) steps * (Kite.N - 1);
                int a = Math.min(Kite.N - 2, (int) f);
                f -= a;
                float x = k.lx[a] + (k.lx[a + 1] - k.lx[a]) * f, y = k.ly[a] + (k.ly[a + 1] - k.ly[a]) * f;
                float dx = x - x0, dy = y - y0, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-6f, nx = -dy / l, ny = dx / l;
                if (shiver > 0 && i < steps) {
                    float d = (whole - along - at) / 1.6f, q = shiver * 0.055f * (float) (Math.exp(-d * d) * Math.sin(along * 4.6f + flap * 9));
                    x += nx * q;
                    y += ny * q;
                }
                boolean g = along + l * 0.5f > low && along + l * 0.5f < high;
                float t = g ? w * 1.55f : w * 0.62f;
                if (pass == 0 && !g && glow > 0.02f) {
                    float q = w * (3.4f + 1.1f * (float) Math.sin(flap * 0.9f));
                    art.strand(bare, plain, x0, y0, nx * q, ny * q, x, y, nx * q, ny * q, 0.1f, 0.12f, 0xffc23c, 0.62f * glow);
                }
                if (pass == 0) art.strand(bare, plain, x0, y0, nx * (t + 0.03f), ny * (t + 0.03f), x, y, nx * (t + 0.03f), ny * (t + 0.03f), 0.1f, 0.12f, 0xfffaf0, 0.55f);
                else art.strand(g ? glass : bare, plain, x0, y0, nx * t, ny * t, x, y, nx * t, ny * t, along * 1.25f, along * 1.25f + l * 1.25f, g ? line : 0xcdb893, 1);
                // Slivers of glass stand out from the coloured part: this is what cuts.
                if (pass == 1 && g && i < steps - 1) {
                    int from = (int) ((whole - along) / 0.42f), to = (int) ((whole - along - l) / 0.42f);
                    if (from != to) {
                        float side = from % 2 == 0 ? 1 : -1;
                        art.lay(art.get("sliver"), plain, x + nx * side * (t + 0.035f), y + ny * side * (t + 0.035f), 0.42f, (float) Math.atan2(ny * side, nx * side) - 1.57f, 1, line, line, 1);
                    }
                }
                along += l;
                x0 = x;
                y0 = y;
            }
        }
        for (int q = 0; q < 3; q++) if (wound[q] >= 0 && wound[q] < whole) fray(art, k, plain, whole - wound[q], q);
    }

    /** Loose strands curl where the line was sawn. */
    private void fray(Art art, Kite k, Art.Paper plain, float where, int q) {
        int i = 1;
        while (i < Kite.N - 1 && k.ll[i] < where) i++;
        float f = (where - k.ll[i - 1]) / Math.max(1e-4f, k.ll[i] - k.ll[i - 1]);
        float x = k.lx[i - 1] + (k.lx[i] - k.lx[i - 1]) * f, y = k.ly[i - 1] + (k.ly[i] - k.ly[i - 1]) * f;
        float a = (float) Math.atan2(k.ly[i] - k.ly[i - 1], k.lx[i] - k.lx[i - 1]);
        Art.Cut t = art.get("thread");
        for (int h = -1; h <= 1; h += 2) {
            float cx = x, cy = y, b = a + (h > 0 ? 0.5f : 2.6f) + q;
            for (int s = 0; s < 6; s++) {
                b += h * (0.42f + 0.1f * (float) Math.sin(flap * 0.6f + q + s));
                float nx = cx + 0.11f * (float) Math.cos(b), ny = cy + 0.11f * (float) Math.sin(b), w = 0.026f * (1 - s / 8f);
                float ox = -(float) Math.sin(b) * w, oy = (float) Math.cos(b) * w;
                art.strand(t, plain, cx, cy, ox, oy, nx, ny, ox, oy, 0.1f * s, 0.1f * s + 0.12f, line, 1);
                cx = nx;
                cy = ny;
            }
        }
    }
}
