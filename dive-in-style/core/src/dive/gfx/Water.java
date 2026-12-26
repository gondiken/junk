package dive.gfx;

import dive.sim.Dive;

/** The sea: a row of curling crests, thin curls below, and what a diver throws up. The splash is the verdict: a thin spout or a wall of water. */
public final class Water {
    public float level;
    private float t;
    private static final float WIDE = 0.56f;

    // Rings of waves running out from where someone went in.
    private final float[] ringX = new float[4], ringT = new float[4], ringH = new float[4];
    private int rings;

    // Jets and drops.
    private static final int JETS = 40, DROPS = 90;
    private final float[] jx = new float[JETS], ju = new float[JETS], jv = new float[JETS], jw = new float[JETS], jt = new float[JETS], jd = new float[JETS];
    private final float[] dx = new float[DROPS], dy = new float[DROPS], du = new float[DROPS], dv = new float[DROPS], dr = new float[DROPS];
    private int jets, drops, seed = 77;

    private float chance() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 8 & 0xFFFF) / 65536f;
    }

    public void calm() {
        jets = drops = 0;
        for (int i = 0; i < 4; i++) ringH[i] = 0;
    }

    public void splash(float x, int how, float v) {
        float k = 0.75f + 0.035f * v;
        int r = rings++ % 4;
        ringX[r] = x;
        ringT[r] = 0;
        ringH[r] = how == Dive.PERFECT ? 0.10f : how == Dive.CLEAN ? 0.17f : how == Dive.ROUGH ? 0.26f : 0.40f;
        if (how == Dive.PERFECT) {
            jet(x, 0, 3.5f * k, 0.12f, 0.10f);
            jet(x - 0.05f, -0.25f, 2.7f * k, 0.09f, 0.08f);
            jet(x + 0.05f, 0.25f, 2.7f * k, 0.09f, 0.08f);
            spray(x, 9, 0.5f, 3.4f * k, 0.026f);
        } else if (how == Dive.CLEAN) {
            for (int i = -2; i < 3; i++) jet(x + i * 0.07f, i * 0.42f, (3.9f - Math.abs(i) * 0.6f) * k, 0.13f, 0.05f);
            spray(x, 16, 1.2f, 3.9f * k, 0.030f);
        } else if (how == Dive.ROUGH) {
            for (int i = -4; i < 5; i++) jet(x + i * 0.10f, i * 0.52f, (4.6f - Math.abs(i) * 0.35f + chance() * 0.7f) * k, 0.19f, 0.02f * Math.abs(i));
            spray(x, 30, 2.4f, 4.4f * k, 0.040f);
        } else {
            for (int i = -7; i < 8; i++) jet(x + i * 0.13f, i * 0.48f, (6.0f - Math.abs(i) * 0.24f + chance() * 1.1f) * k, 0.27f, 0.014f * Math.abs(i));
            spray(x, 55, 3.8f, 5.6f * k, 0.055f);
        }
    }

    /** A small stir: someone coming up. */
    public void stir(float x) {
        int r = rings++ % 4;
        ringX[r] = x;
        ringT[r] = 0;
        ringH[r] = 0.09f;
        for (int i = -1; i < 2; i++) jet(x + i * 0.2f, i * 0.7f, 1.7f, 0.08f, 0);
        spray(x, 8, 1.2f, 2.0f, 0.024f);
    }

    private void jet(float x, float u, float v, float w, float wait) {
        if (jets >= JETS) return;
        jx[jets] = x;
        ju[jets] = u;
        jv[jets] = v;
        jw[jets] = w;
        jt[jets] = 0;
        jd[jets++] = wait;
    }

    private void spray(float x, int n, float u, float v, float r) {
        for (int i = 0; i < n && drops < DROPS; i++) {
            dx[drops] = x + (chance() - 0.5f) * u * 0.25f;
            dy[drops] = level + 0.05f;
            du[drops] = (chance() - 0.5f) * 2 * u;
            dv[drops] = v * (0.45f + 0.62f * chance());
            dr[drops++] = r * (0.5f + 0.8f * chance());
        }
    }

    public void step(float dt) {
        t += dt;
        for (int i = 0; i < 4; i++) ringT[i] += dt;
        for (int i = 0; i < jets; i++) {
            if (jd[i] > 0) { jd[i] -= dt; continue; }
            jt[i] += dt;
            if (jv[i] * jt[i] - 5.2f * jt[i] * jt[i] < -0.1f && jt[i] > 0.2f) {
                int l = --jets;
                jx[i] = jx[l]; ju[i] = ju[l]; jv[i] = jv[l]; jw[i] = jw[l]; jt[i] = jt[l]; jd[i] = jd[l];
                i--;
            }
        }
        for (int i = 0; i < drops; i++) {
            dv[i] -= 9.8f * dt;
            dx[i] += du[i] * dt;
            dy[i] += dv[i] * dt;
            if (dy[i] < level) {
                int l = --drops;
                dx[i] = dx[l]; dy[i] = dy[l]; du[i] = du[l]; dv[i] = dv[l]; dr[i] = dr[l];
                i--;
            }
        }
    }

    /** The height of the surface. */
    public float at(float x) {
        float h = level + 0.025f * (float) Math.sin(x * 1.7f + t * 1.3f);
        for (int i = 0; i < 4; i++) if (ringH[i] > 0 && ringT[i] < 3) {
            float d = Math.abs(x - ringX[i]) - ringT[i] * 1.9f, a = ringH[i] * (float) Math.exp(-ringT[i] * 1.5f);
            h += a * (float) (Math.cos(d * 6.5f) * Math.exp(-d * d * 2.6f)) * Math.min(1, ringT[i] * 8);
        }
        return h;
    }

    private final float[] ax = new float[130], ay = new float[130], bx = new float[130], by = new float[130];
    private final float[] o = new float[12];

    /** Pen in metres with y up. Everything behind the diver: the body of water and its crests. */
    public void draw(Pen p, Look k, float x0, float x1, float bottom, int band) {
        int n = 0;
        for (float x = x0 - 0.2f; n < 128; x += Math.max(0.09f, (x1 - x0 + 0.4f) / 126)) {
            ax[n] = x;
            ay[n] = at(x);
            bx[n] = x;
            by[n++] = bottom - 0.1f;
            if (x > x1 + 0.2f) break;
        }
        p.strip(ax, ay, bx, by, n, k.water);
        float slide = t * 0.10f;
        int first = (int) Math.floor((x0 - slide) / WIDE) - 1;
        for (int i = first; i * WIDE + slide < x1; i++) {
            float x = i * WIDE + slide, y = at(x + WIDE * 0.5f), lift = 0.9f + 0.1f * (float) Math.sin(t * 1.9f + i * 1.7f);
            Deco.curl(p, x, y - 0.05f, WIDE, 0.44f * lift, 0.115f, k.water);
            // A thin line drawn inside the crest, as with a point.
            Deco.curl(p, x + 0.015f, y - 0.105f, WIDE * 0.92f, 0.40f * lift, 0.020f, k.wave);
        }
        // Curls in rows, thinner and sparser with the depth.
        int row = 0;
        for (float y = level - 0.52f; y > bottom - 0.4f; y -= 0.46f, row++) {
            float s = (row % 2 == 0 ? 1 : -1) * t * 0.05f + row * 0.31f;
            int f = (int) Math.floor((x0 - s) / 0.62f) - 1;
            float th = 0.036f * Math.max(0.35f, 1 - row * 0.12f);
            for (int i = f; i * 0.62f + s < x1; i++) {
                float x = i * 0.62f + s;
                Deco.curl(p, x, y + (at(x) - level) * Math.max(0, 1 - row * 0.3f), 0.50f, 0.30f, th, k.wave);
            }
        }
    }

    /** In front of the diver: spouts and drops. */
    public void drawSplash(Pen p, Look k) {
        for (int i = 0; i < jets; i++) if (jd[i] <= 0) {
            float s = jt[i], h = jv[i] * s - 5.2f * s * s, x = jx[i], g = level - 0.1f, tipX = x + ju[i] * s, side = ju[i] >= 0 ? 1 : -1;
            if (h < 0.02f) continue;
            // The spout thins as it rises and curls over at the head.
            float curl = Math.min(0.30f, 0.12f + 0.30f * Math.abs(ju[i]) * s) * Math.min(1, h * 1.4f), w = jw[i] * (1.15f - 0.35f * Math.min(1, s * 1.4f));
            o[0] = x + ju[i] * s * 0.15f; o[1] = g;
            o[2] = x + ju[i] * s * 0.38f; o[3] = g + h * 0.55f;
            o[4] = tipX; o[5] = level + h;
            o[6] = tipX + side * curl * 0.62f; o[7] = level + h + curl * 0.10f;
            o[8] = tipX + side * curl * 0.95f; o[9] = level + h - curl * 0.40f;
            o[10] = tipX + side * curl * 0.50f; o[11] = level + h - curl * 0.55f;
            p.stroke(o, w * 1.9f, w, w * 0.30f, k.water);
            p.stroke(o, w * 0.10f, w * 0.17f, w * 0.05f, k.wave);
        }
        for (int i = 0; i < drops; i++) {
            float v = (float) Math.sqrt(du[i] * du[i] + dv[i] * dv[i]), a = (float) Math.atan2(-dv[i], -du[i]);
            p.dot(dx[i], dy[i], dr[i], k.water);
            p.leaf(dx[i] - (float) Math.cos(a) * dr[i], dy[i] - (float) Math.sin(a) * dr[i], a, dr[i] * (2 + v * 0.9f), dr[i] * 1.5f, k.water);
        }
    }

    public boolean busy() { return jets + drops > 0; }
}
