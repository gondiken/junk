package dig.gfx;

import dig.sim.Sim;

/** Paints what lives in the bottle, flat, into the bottle's own picture; the sand shader then lays it in grains. */
public final class Garden {
    private final Gl gl;
    private final Parts parts;
    private final int program, uSize;
    private final Batch b = new Batch();
    private static final float C = Bottle.PX, DROP = 3f;

    /** Petals, their number, outer and inner colour, the middle, the leaf, a second ring, and the height in cells. */
    private static final int[][] KIND = {
        {0, 8, 0xf2536b, 0xc92f55, 0xffd34d, 0, 0, 17}, {1, 12, 0xffc02e, 0xf08a1e, 0x7a3418, 1, 1, 18}, {2, 5, 0xf59ac4, 0xd84f95, 0xffe27a, 2, 0, 16},
        {3, 16, 0xffffff, 0xf3e3f6, 0xf7b52c, 1, 1, 18}, {4, 7, 0xb566e0, 0x7f3cb4, 0xffd34d, 0, 0, 17}, {5, 6, 0xff7a3c, 0xd9402a, 0xffe08a, 2, 1, 18},
        {1, 6, 0xffffff, 0xffd9e6, 0xf27a9a, 0, 1, 18}, {2, 8, 0xffe06a, 0xf5a82a, 0xb0481e, 2, 0, 17}, {4, 9, 0xf2536b, 0x9c1f4c, 0xffe9a8, 1, 1, 19}, {0, 5, 0xc58cf0, 0x8b4fd0, 0xfff0a0, 0, 1, 17},
    };
    /** Flowers that drink coloured water take its colour. */
    private static final int[][] DYED = {null, {0xf0355c, 0xb01440, 0xffd34d}, {0xffd42a, 0xeea010, 0x9a4a10}, {0xff8f2a, 0xdc5a10, 0xfff0a0}, {0x86d44a, 0x3f9a34, 0xfff0a0}, {0xa65cf0, 0x6a2cb8, 0xffd34d}};

    public Garden(Gl gl, Parts parts) {
        this.gl = gl;
        this.parts = parts;
        program = gl.program(Shaders.VERTEX, Shaders.PICTURE);
        gl.use(program);
        uSize = gl.uniform(program, "uSize");
        gl.setSampler(gl.uniform(program, "uPic"), 0);
    }

    private static int blend(int a, int c, float t) {
        int o = 0;
        for (int s = 0; s <= 16; s += 8) o |= Math.round((a >> s & 255) + ((c >> s & 255) - (a >> s & 255)) * t) << s;
        return o;
    }
    private static float smooth(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    /** life: how far each plant has straightened, 0 to 1; open: how far its flower is open, up to 1; kinds: which flower. */
    public void paint(int[] target, Sim s, float time, float[] life, float[] open, int kinds, float[] upset, boolean[] refused, float[] away) {
        for (int i = 0; i < s.gates.length; i++) gate(s, s.gates[i], time, away[i], kinds);
        for (int i = 0; i < s.plants.length; i++) plant(s.plants[i], time + i * 1.7f, life[i], open[i], kind(s, kinds, i), refused[i], s.burnt && !s.plants[i].full());
        for (Sim.Gate q : s.gates) if (!q.open) {
            Sim.Plant p = s.plants[q.plant];
            badge((p.x + 0.5f) * C, (p.y + 5.5f * p.up) * C, 0.30f * C / 5f, kind(s, kinds, q.plant), DYED[p.hue], time);
        }
        for (int i = 0; i < s.foxes.length; i++) fox(s.foxes[i], time, upset[i]);
        gl.into(target[0], Sim.W * Bottle.PX, Sim.H * Bottle.PX);
        gl.clear(0, 0, 0, 0);
        gl.use(program);
        gl.set4(uSize, 2f / (Sim.W * C), 2f / (Sim.H * C), 1, 0);
        gl.bind(0, parts.texture);
        b.draw(gl);
        gl.into(-1, 0, 0);
    }

    private void strip(float[] x, float[] y, int n, float w0, float w1, int color) {
        float[] f = parts.get("solid");
        float u = (f[0] + f[2]) / 2, v = (f[1] + f[3]) / 2;
        b.ink(color, 1);
        for (int i = 0; i + 1 < n; i++) {
            float dx = x[i + 1] - x[i], dy = y[i + 1] - y[i], l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f, a = w0 + (w1 - w0) * i / n, c = w0 + (w1 - w0) * (i + 1) / n;
            float nx = -dy / l, ny = dx / l, ex = dx / l * 0.5f, ey = dy / l * 0.5f;
            b.corner(x[i] + nx * a - ex, y[i] + ny * a - ey, u, v); b.corner(x[i + 1] + nx * c + ex, y[i + 1] + ny * c + ey, u, v);
            b.corner(x[i + 1] - nx * c + ex, y[i + 1] - ny * c + ey, u, v); b.corner(x[i] - nx * a - ex, y[i] - ny * a - ey, u, v);
        }
    }

    /** Where a flower opens a gate, the flowers are the ones that differ most. */
    private static int[] kind(Sim s, int kinds, int i) { return KIND[s.gates.length > 0 ? new int[]{0, 1, 4, 2}[i % 4] : (kinds + i * 3) % KIND.length]; }

    /** A gate of willow with the flower it waits for in the middle. When that one blooms, both halves draw back. */
    private void gate(Sim s, Sim.Gate q, float time, float away, int kinds) {
        if (away >= 1) return;
        float x0 = (q.x0 + 0.5f) * C, y0 = (q.y0 + 0.5f) * C, x1 = (q.x1 + 0.5f) * C, y1 = (q.y1 + 0.5f) * C, dx = x1 - x0, dy = y1 - y0, l = (float) Math.sqrt(dx * dx + dy * dy), nx = -dy / l, ny = dx / l, r = (q.r + 0.6f) * C;
        float in = smooth(away) * 0.5f;
        int n = 13;
        for (int half = 0; half < 2; half++) {
            float a = half == 0 ? -0.02f : 0.5f + in, c = half == 0 ? 0.5f - in : 1.02f;
            if (c - a < 0.03f) continue;
            for (int k = 0; k < 2; k++) {
                // Two rods, and between them a plait.
                float o = (k == 0 ? -1 : 1) * r * 0.72f;
                sx[0] = x0 + dx * a + nx * o; sy[0] = y0 + dy * a + ny * o; sx[1] = x0 + dx * c + nx * o; sy[1] = y0 + dy * c + ny * o;
                strip(sx, sy, 2, r * 0.34f, r * 0.34f, 0x3a1e16);
                strip(sx, sy, 2, r * 0.20f, r * 0.20f, 0xa8683a);
            }
            for (int k = 0; k < 2; k++) {
                float turns = l * (c - a) / (r * 2.4f);
                for (int pass = 0; pass < 2; pass++) {
                    for (int i = 0; i < n; i++) {
                        float t = a + (c - a) * i / (n - 1), o = (float) Math.sin(i / (float) (n - 1) * turns * Math.PI + k * Math.PI) * r * 0.62f;
                        sx[i] = x0 + dx * t + nx * o; sy[i] = y0 + dy * t + ny * o;
                    }
                    strip(sx, sy, n, r * (pass == 0 ? 0.30f : 0.17f), r * (pass == 0 ? 0.30f : 0.17f), pass == 0 ? 0x3a1e16 : k == 0 ? 0xd89a54 : 0x7f9a3e);
                }
            }
        }
        Sim.Plant p = s.plants[q.plant];
        int[] k = kind(s, kinds, q.plant), d = DYED[p.hue];
        float mx = (x0 + x1) / 2, my = (y0 + y1) / 2, g = 0.40f * C / 5f * (1 - smooth(away * 1.6f)), beat = 1 + 0.03f * (float) Math.sin(time * 2.2f);
        if (g > 0.02f) badge(mx, my, g * beat, k, d, time);
    }
    /** The sign that ties a gate to its plant: both wear it. */
    private void badge(float x, float y, float g, int[] k, int[] d, float time) {
        b.ink(0x1e2a1a, 1);
        parts.put(b, "disc", x, y, g * 2.10f, 0);
        b.ink(0x35522c, 1);
        parts.put(b, "disc", x, y, g * 1.84f, 0);
        flower(b, parts, x, y, g * 0.72f, 1, time, k[0], k[1], false, d != null ? d[0] : k[2], d != null ? d[1] : k[3], d != null ? d[2] : k[4], 0);
    }

    private final float[] sx = new float[16], sy = new float[16];

    private void plant(Sim.Plant p, float time, float life, float open, int[] k, boolean refused, boolean burnt) {
        float up = p.up, x0 = (p.x + 0.5f) * C, y0 = (p.y + 3 * up) * C, turned = up > 0 ? 0 : (float) Math.PI;
        boolean dyed = p.hue != Sim.BLUE;
        int[] d = DYED[p.hue];
        int outer = dyed ? d[0] : k[2], inner = dyed ? d[1] : k[3], mid = dyed ? d[2] : k[4];
        // Thirsty, it hangs over and is dull; every sip lifts it.
        float sad = 1 - smooth(life), sway = (float) Math.sin(time * 1.3f) * (0.05f + 0.05f * life) + (refused ? 0.42f * (float) Math.sin(time * 15) * Math.max(0, (float) Math.sin(time * 2.2f)) : 0);
        int stem = blend(0x4f9a3a, 0x7a6428, sad), leafy = blend(0x6cbf45, 0x8f7a30, sad);
        if (burnt) { sad = 1; stem = 0x2c1e1c; leafy = 0x3a2622; outer = inner = mid = 0x46302a; }
        float len = (14.5f + 1.0f * life + (k[7] - 13f) * smooth(open)) * C, a = 0, x = x0, y = y0;
        int n = 12;
        float hang = 2.05f * sad;
        for (int i = 0; i < n; i++) {
            sx[i] = x; sy[i] = y;
            float t = i / (float) (n - 1);
            a += (hang * t * t * 3.1f + sway * 2) / (n - 1);
            x += Math.sin(a) * len / (n - 1);
            y -= Math.cos(a) * len / (n - 1) * up;
        }
        for (int s = -1; s <= 1; s += 2) {
            int i = s < 0 ? 4 : 6;
            float droop = 0.75f * sad - 0.38f * life + (float) Math.sin(time * 1.1f + s) * 0.05f, g = (0.24f + 0.10f * life + 0.08f * open), ang = s > 0 ? droop : (float) Math.PI - droop;
            if (up < 0) ang = -ang;
            float[] f = parts.get("leaf" + k[5]);
            float hw = f[4] / 2 * g, hh = f[5] / 2 * g * (s * up);
            b.ink(leafy, 1);
            b.spun(sx[i] + (float) Math.cos(ang) * hw * 0.94f, sy[i] + (float) Math.sin(ang) * hw * 0.94f, hw, hh, ang, f[0], f[1], f[2], f[3]);
        }
        strip(sx, sy, n, 2.9f, 2.1f, stem);
        float hx = sx[n - 1], hy = sy[n - 1], ha = up > 0 ? a : (float) Math.PI - a;
        if (open < 0.02f) {
            float g = 0.40f - 0.02f * life;
            float bx = hx + (float) Math.sin(ha) * 32 * g, by = hy - (float) Math.cos(ha) * 32 * g;
            b.ink(blend(outer, 0x7a4a3a, sad * 0.35f), 1);
            parts.put(b, "bud", bx, by, g, ha);
            b.ink(leafy, 1);
            parts.put(b, "husk", bx, by, g, ha);
        } else flower(b, parts, hx, hy, 0.47f * C / 5f * (0.4f + 0.6f * open), open, time, k[0], k[1], k[6] > 0, outer, inner, mid, ha);
        // What it asks for: a drop of its own water, until the first sip.
        if (life < 0.5f && !burnt) {
            float g = 0.135f * C * (1 + (refused ? 0.30f : 0.10f) * (float) Math.sin(time * (refused ? 12 : 4))) * Math.min(1, (0.5f - life) * 4) / 5f * DROP;
            b.ink(0x3a1e26, 1);
            parts.put(b, "drop", x0 - 7.2f * C, (p.y - 13 * up) * C, g * 1.32f, 0);
            b.ink(Bottle.WATER[p.hue], 1);
            parts.put(b, "drop", x0 - 7.2f * C, (p.y - 13 * up) * C, g, 0);
        }
        // The bowl stands in front of its water.
        float py = (p.y + 3.9f * up) * C;
        float ks = C / 10f * 0.98f;
        b.ink(0xffffff, 1);
        parts.put(b, "pot", x0, py, ks, turned);
        b.ink(Bottle.WATER[p.hue], 1);
        parts.put(b, "glaze", x0, py, ks, turned);
    }

    static void flower(Batch b, Parts parts, float x, float y, float g, float open, float time, int petal, int n, boolean two, int outer, int inner, int mid, float turn) {
        String name = "petal" + petal;
        for (int ring = 0; ring < (two ? 2 : 1); ring++) {
            float q = g * (ring == 0 ? 1 : 0.66f), wide = n > 10 ? 0.72f : n > 7 ? 0.9f : 1.12f;
            for (int i = 0; i < n; i++) {
                float a = turn + (float) (2 * Math.PI * (i + ring * 0.5f) / n) + (float) Math.sin(time * 0.9f) * 0.05f;
                float o = Math.min(1.12f, open * (1 + 0.03f * (float) Math.sin(time * 1.7f + i * 2)));
                float r = 62 * q * o;
                b.ink(ring == 0 ? (i & 1) == 0 || n % 2 == 1 ? outer : blend(outer, inner, 0.35f) : inner, 1);
                parts.put(b, name, x + (float) Math.sin(a) * r, y - (float) Math.cos(a) * r, q * wide * (0.35f + 0.65f * o), q * o, a);
            }
        }
        b.ink(mid, 1);
        parts.put(b, "disc", x, y, g * 0.62f, turn);
    }

    private void fox(Sim.Fox f, float time, float upset) {
        float x = (f.x + 0.5f) * C, y = f.y * C, k = 0.56f * C / 5f;
        b.ink(0xffffff, 1);
        if (upset > 0) {
            float s = (float) Math.sin(time * 46) * Math.max(0, 1 - upset) * 0.10f, hop = (float) Math.sin(Math.min(1, upset * 3) * Math.PI) * 18;
            parts.put(b, "foxup", x + s * 40, y - 52 * k * 2 - hop + 2, k, s);
            return;
        }
        float br = (float) Math.sin(time * 1.6f), up = 1 + 0.035f * br;
        parts.put(b, "foxbody", x, y - 62 * k * up + 2, k, k * up, 0);
        parts.put(b, "foxtail", x + 4 * k, y - 74 * k + 3, k, 0);
        parts.put(b, "foxhead", x - 52 * k, y - 48 * k - 1.2f * br * k + 1, k * 0.92f, 0.03f * br);
    }
}
