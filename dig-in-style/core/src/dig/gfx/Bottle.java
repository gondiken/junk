package dig.gfx;

import dig.sim.Shape;
import dig.sim.Sim;

/** Draws one bottle from its grid. */
public final class Bottle {
    private static final int W = Sim.W, H = Sim.H, N = Sim.N;
    public static final int PX = 5;
    /** The waters, as they shine: blue, red, yellow, then what they make: orange, green, purple. */
    public static final int[] WATER = {0x1ea0ee, 0xe0244e, 0xf6c414, 0xf47c14, 0x2fb04c, 0x8a3ed6};

    private final Gl gl;
    private final int sand, glass, ball;
    private final int[] uSand = new int[6], uGlass = new int[3];
    private final int ballSize;
    private final int grid, field, water, still, more, line, noise, soft;
    private int picture;
    public final int[] paint;
    private final byte[] g = new byte[N * 4], f = new byte[N * 4], w = new byte[N * 4], e = new byte[N * 4];
    private final float[] moss = new float[N], lava = new float[N], hard = new float[N], heat = new float[N];
    private final float[] flow = new float[N];
    private int moltenAt = -1, quietFor;
    private final float[] dens = new float[N], fast = new float[N], fog = new float[N], ice = new float[N], tmp = new float[N], damp = new float[N];
    private final int[] shade = new int[N];
    /** For each point of glass the nearest inside. */
    private final int[] inner = new int[N];
    private final float[] occ = new float[N], thick = new float[N];
    private final Batch b = new Batch();
    /** Place on the screen: the middle, the size of a cell, how far it is turned. */
    public float cx, cy, cell, turn;
    public float tiltX, tiltY, white, alpha = 1, glow;
    public int back = 0xf3e6cc, tint = 0xffffff;
    private int iceCount = -1;

    public Bottle(Gl gl, int noise, int soft) {
        this.gl = gl;
        this.noise = noise;
        this.soft = soft;
        sand = gl.program(Shaders.VERTEX, Shaders.SAND);
        gl.use(sand);
        String[] names = {"uSize", "uTime", "uEye", "uBack", "uShow", "uTint"};
        for (int i = 0; i < names.length; i++) uSand[i] = gl.uniform(sand, names[i]);
        String[] pics = {"uGrid", "uField", "uWater", "uStill", "uPic", "uPaint", "uNoise", "uSoft", "uLine", "uMore"};
        for (int i = 0; i < pics.length; i++) gl.setSampler(gl.uniform(sand, pics[i]), i);
        glass = gl.program(Shaders.VERTEX, Shaders.GLASS);
        gl.use(glass);
        uGlass[0] = gl.uniform(glass, "uSize"); uGlass[1] = gl.uniform(glass, "uTime"); uGlass[2] = gl.uniform(glass, "uEye");
        gl.setSampler(gl.uniform(glass, "uLine"), 0);
        ball = gl.program(Shaders.VERTEX, Shaders.BALL);
        gl.use(ball);
        ballSize = gl.uniform(ball, "uSize");
        gl.setSampler(gl.uniform(ball, "uSoft"), 0);
        grid = gl.texture(W, H, new byte[N * 4], false);
        field = gl.texture(W, H, new byte[N * 4], false);
        water = gl.texture(W, H, new byte[N * 4], false);
        still = gl.texture(W, H, new byte[N * 4], false);
        more = gl.texture(W, H, new byte[N * 4], false);
        line = gl.fine(1, H);
        paint = gl.target(W * PX, H * PX);
    }

    static short half(float v) {
        int b = Float.floatToIntBits(v), s = b >>> 16 & 0x8000, e = (b >>> 23 & 255) - 112;
        if (e <= 0) return (short) s;
        return (short) (s | e << 10 | b >>> 13 & 1023);
    }

    /** A new bottle: its outline, its picture (RGBA, 4 points to a cell) and what never moves in it. */
    public void load(Sim s, int kind, byte[] pic) {
        float[] h = Shape.half(kind);
        short[] l = new short[H * 4];
        for (int y = 0; y < H; y++) {
            float a = h[Math.max(6, Math.min(267, y - 1))], c = h[Math.max(6, Math.min(267, y + 1))];
            l[y * 4] = half(y < 6 ? h[6] : y > 267 ? h[267] : h[y]);
            l[y * 4 + 1] = half((c - a) / 2);
        }
        gl.pour(line, 1, 0, H, l);
        for (int i = 0; i < N; i++) {
            int y = Math.max(7, Math.min(H - 7, i / W)), x = i % W, a = y * W + x;
            while (s.mat[a] == Sim.WALL && a % W != W / 2) a += x < W / 2 ? 1 : -1;
            inner[i] = a;
        }
        // Loose sand is pale straw with grains of every colour in it, and never part of the picture.
        byte[] p = pic.clone();
        java.util.Random r = new java.util.Random(5);
        int[] mix = {0xf4dc98, 0xf0d388, 0xf7e4b0, 0xe9c878, 0xf2d890, 0xd8a860};
        for (int i = 0; i < N; i++) {
            if (s.mat[i] != Sim.LOOSE) continue;
            for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
                int o = ((i / W * 4 + y) * W * 4 + i % W * 4 + x) * 4, c = mix[r.nextInt(mix.length)];
                p[o] = (byte) (c >> 16); p[o + 1] = (byte) (c >> 8); p[o + 2] = (byte) c; p[o + 3] = 0;
            }
        }
        if (picture != 0) gl.deleteTexture(picture);
        picture = gl.texture(W * 4, H * 4, p, false);
        stills(s);
        java.util.Arrays.fill(dens, 0);
        java.util.Arrays.fill(fog, 0);
        java.util.Arrays.fill(fast, 0);
        java.util.Arrays.fill(damp, 0);
        iceCount = moltenAt = -1;
        more(s);
        for (int i = 0; i < 12; i++) feed(s);
    }

    /** The whole picture, without pockets of straw: for a finished bottle. */
    public void whole(byte[] pic) { gl.renew(picture, W * 4, H * 4, pic); }

    private void stills(Sim s) {
        byte[] q = new byte[N * 4];
        float[] a = new float[N], e = new float[N], o = new float[N];
        for (int i = 0; i < N; i++) { a[i] = s.mat[i] == Sim.SLAB ? 1 : 0; e[i] = o[i] = s.mat[i] == Sim.EMBER ? 1 : 0; }
        blur(a, 1); blur(a, 1); blur(e, 1); blur(e, 1);
        for (int k = 0; k < 3; k++) blur(o, 5);
        for (int i = 0; i < N; i++) { q[i * 4] = (byte) (a[i] * 255); q[i * 4 + 1] = (byte) (e[i] * 255); q[i * 4 + 3] = (byte) (Math.min(1, o[i] * 2.2f) * 255); }
        for (Sim.Plant p : s.plants) mark(q, p.x, p.y - p.up * 14, 30, 40);
        for (Sim.Fox p : s.foxes) mark(q, p.x, p.y - 12, 26, 24);
        for (Sim.Gate p : s.gates) mark(q, Math.round((p.x0 + p.x1) / 2), Math.round((p.y0 + p.y1) / 2), Math.round(Math.abs(p.x1 - p.x0) / 2) + 12, Math.round(Math.abs(p.y1 - p.y0) / 2) + 12);
        gl.renew(still, W, H, q);
    }

    /** Moss, molten glass and the glass it has become. Only drawn again when some of it has moved. */
    private void more(Sim s) {
        int at = 0, n = 0;
        for (int i = 0; i < N; i++) if (s.mat[i] == Sim.LAVA) { at = at * 31 + i; n++; }
        // Where it runs, it is drawn from the last few moments together, so that it stays whole.
        if (at + s.set != moltenAt || moltenAt == -1) { quietFor = 0; if (moltenAt == -1) java.util.Arrays.fill(flow, 0); }
        if (moltenAt != -1 && ++quietFor > 24) return;
        boolean first = moltenAt == -1;
        moltenAt = at + s.set;
        for (int i = 0; i < N; i++) {
            byte m = s.mat[i];
            moss[i] = m == Sim.MOSS ? 1 : 0; boolean hot = m == Sim.LAVA; flow[i] = first ? hot ? 1 : 0 : Math.max(0, Math.min(1, flow[i] + (hot ? 0.5f : -0.14f))); if (m == Sim.GLASS || m == Sim.WATER || m == Sim.PACK || m == Sim.SLAB) flow[i] = 0; lava[i] = heat[i] = flow[i]; hard[i] = m == Sim.GLASS ? 1 : 0;
        }
        blur(moss, 1); blur(moss, 1);
        if (n > 0 || quietFor < 24) { blur(lava, 1); blur(lava, 1); for (int k = 0; k < 2; k++) blur(heat, 5); }
        if (s.set > 0) blur(hard, 1);
        for (int i = 0; i < N; i++) {
            int o = i * 4;
            e[o] = (byte) (moss[i] * 255); e[o + 1] = (byte) (lava[i] * 255); e[o + 2] = (byte) (hard[i] * 255); e[o + 3] = (byte) (Math.min(1, heat[i] * 1.6f) * 255);
        }
        gl.renew(more, W, H, e);
    }

    /** Where plants, gates and sleepers are painted. */
    private static void mark(byte[] q, int x, int y, int rx, int ry) {
        for (int j = Math.max(0, y - ry); j < Math.min(H, y + ry); j++) for (int i = Math.max(0, x - rx); i < Math.min(W, x + rx); i++) q[(j * W + i) * 4 + 2] = (byte) 255;
    }

    private void blur(float[] a, int r) {
        for (int pass = 0; pass < 2; pass++) {
            int step = pass == 0 ? 1 : W, rows = pass == 0 ? H : W, len = pass == 0 ? W : H, next = pass == 0 ? W : 1;
            for (int y = 0; y < rows; y++) {
                float sum = 0;
                int o = y * next;
                for (int x = -r; x < len; x++) {
                    if (x + r < len) sum += a[o + (x + r) * step];
                    if (x - r - 1 >= 0) sum -= a[o + (x - r - 1) * step];
                    if (x >= 0) tmp[x] = sum / (2 * r + 1);
                }
                for (int x = 0; x < len; x++) a[o + x * step] = tmp[x];
            }
        }
    }

    /** Takes over how the grid stands now; once a frame. */
    public void feed(Sim s) {
        int n = 0, up = s.down * W;
        for (int i = 0; i < N; i++) {
            byte m = s.mat[i];
            int o = i * 4, from = s.from[i] & 0xffff;
            boolean grain = m == Sim.PACK || m == Sim.LOOSE;
            g[o] = (byte) from; g[o + 1] = (byte) (from >> 8); g[o + 2] = grain ? (byte) 255 : 0;
            damp[i] += (Math.min(1, s.wet[i] / 60f) - damp[i]) * 0.08f;
            g[o + 3] = (byte) (damp[i] * 255);
            // Under the glass the sand goes on, so that its edge is not eaten away.
            byte in = m == Sim.WALL ? s.mat[inner[i]] : m;
            occ[i] = in == Sim.PACK || in == Sim.LOOSE ? 1 : 0;
            if (m == Sim.WALL && occ[i] > 0) { int q = s.from[inner[i]] & 0xffff; g[o] = (byte) q; g[o + 1] = (byte) (q >> 8); g[o + 2] = (byte) 255; }
            boolean wet = m == Sim.WATER;
            dens[i] += ((wet ? 1 : 0) - dens[i]) * (wet ? 0.55f : 0.42f);
            boolean falls = wet && i > W && i < N - W && (s.mat[i + up] == Sim.AIR || s.mat[i - up] == Sim.AIR && s.loose(i));
            if (wet && s.loose(i)) falls = true;
            fast[i] += ((falls ? 1 : 0) - fast[i]) * 0.2f;
            fog[i] += ((m == Sim.STEAM ? 1 : 0) - fog[i]) * 0.16f;
            f[o + 1] = (byte) (fast[i] * 255); f[o + 2] = (byte) (fog[i] * 255);
            if (m == Sim.ICE) n++;
            if (wet) shade[i] = WATER[s.hue[i]]; else if (dens[i] < 0.02f) shade[i] = 0;
        }
        for (Sim.Moss m : s.mosses) {
            // How green it is goes the way of the wet sand.
            float share = Math.min(1, m.had / (float) m.need);
            for (int i : m.cells) { damp[i] += (share - damp[i]) * 0.10f; g[i * 4 + 3] = (byte) (damp[i] * 255); }
        }
        more(s);
        soften(occ);
        for (int i = 0; i < N; i++) f[i * 4] = (byte) (Math.max(thick[i], s.mat[i] == Sim.LOOSE ? 0.62f : 0) * 255);
        soften(dens);
        for (int i = 0; i < N; i++) {
            int o = i * 4, c = shade[i];
            float d = thick[i];
            if (c == 0 && d > 0) c = i >= W && shade[i - W] != 0 ? shade[i - W] : i < N - W && shade[i + W] != 0 ? shade[i + W] : i > 0 && shade[i - 1] != 0 ? shade[i - 1] : i < N - 1 && shade[i + 1] != 0 ? shade[i + 1] : near(i);
            w[o] = (byte) ((c >> 16 & 255) * d); w[o + 1] = (byte) ((c >> 8 & 255) * d); w[o + 2] = (byte) ((c & 255) * d); w[o + 3] = (byte) (d * 255);
        }
        if (n != iceCount) {
            for (int i = 0; i < N; i++) ice[i] = s.mat[i] == Sim.ICE ? 1 : 0;
            if (n > 0) { blur(ice, 1); blur(ice, 1); }
            iceCount = n;
        }
        for (int i = 0; i < N; i++) f[i * 4 + 3] = (byte) (ice[i] * 255);
        gl.renew(grid, W, H, g);
        gl.renew(field, W, H, f);
        gl.renew(water, W, H, w);
    }

    private int near(int i) {
        for (int k = 0; k < 4; k++) { int n = i + (k == 0 ? W + 1 : k == 1 ? W - 1 : k == 2 ? -W + 1 : -W - 1); if (n >= 0 && n < N && shade[n] != 0) return shade[n]; }
        return WATER[0];
    }
    /** Rounds the steps of the grid: each point with its eight neighbours. */
    private void soften(float[] a) {
        for (int i = 1; i < N - 1; i++) tmp[i] = (a[i - 1] + a[i] * 1.4f + a[i + 1]) / 3.4f;
        for (int i = W; i < N - W; i++) thick[i] = (tmp[i - W] + tmp[i] * 1.4f + tmp[i + W]) / 3.4f;
    }

    public float px(float x, float y) { return cx + ((x - W / 2f) * (float) Math.cos(turn) - (y - H / 2f) * (float) Math.sin(turn)) * cell; }
    public float py(float x, float y) { return cy + ((x - W / 2f) * (float) Math.sin(turn) + (y - H / 2f) * (float) Math.cos(turn)) * cell; }
    public float gx(float x, float y) { return W / 2f + ((x - cx) * (float) Math.cos(turn) + (y - cy) * (float) Math.sin(turn)) / cell; }
    public float gy(float x, float y) { return H / 2f + (-(x - cx) * (float) Math.sin(turn) + (y - cy) * (float) Math.cos(turn)) / cell; }

    private void quad() {
        float m = 2;
        b.corner(px(-m, 0), py(-m, 0), -m, 0); b.corner(px(W + m, 0), py(W + m, 0), W + m, 0);
        b.corner(px(W + m, H), py(W + m, H), W + m, H); b.corner(px(-m, H), py(-m, H), -m, H);
        b.draw(gl);
    }

    /** sw, sh: the screen. */
    public void draw(Sim s, float time, int sw, int sh) {
        gl.use(sand);
        gl.set4(uSand[0], 2f / sw, 2f / sh, 1, 0);
        gl.set4(uSand[1], time, s.down, Math.max(0.30f, 2.6f / cell), glow);
        gl.set4(uSand[2], 72 + tiltX * 22, s.down > 0 ? 96 : 176, tiltX * 0.35f, 0);
        gl.set4(uSand[3], (back >> 16 & 255) / 255f, (back >> 8 & 255) / 255f, (back & 255) / 255f, 0);
        gl.set4(uSand[4], white, alpha, 0, 0);
        gl.set4(uSand[5], (tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, 0);
        int[] t = {grid, field, water, still, picture, paint[1], noise, soft, line, more};
        for (int i = 0; i < t.length; i++) gl.bind(i, t[i]);
        quad();
        gl.use(ball);
        gl.set4(ballSize, 2f / sw, 2f / sh, 1, 0);
        gl.bind(0, soft);
        for (int i = 0; i < s.balls.length; i++) {
            Sim.Ball q = s.balls[i];
            float r = (q.r + 0.75f) * cell, x = px(q.x + 0.5f, q.y + 0.5f), y = py(q.x + 0.5f, q.y + 0.5f), a = q.turn / q.r + turn;
            b.ca = (float) Math.cos(a); b.sa = (float) Math.sin(a);
            b.one = 0xff000000 | i * 0x3f571d & 0xffffff;
            b.two = q.cork ? 0xffffffff : 0xff000000;
            float ca = b.ca, sa = b.sa;
            b.box(x - r, y - r, x + r, y + r, -1, -1, 1, 1);
        }
        b.draw(gl);
        shine(time, sw, sh);
    }

    private void shine(float time, int sw, int sh) {
        gl.use(glass);
        gl.set4(uGlass[0], 2f / sw, 2f / sh, 1, 0);
        gl.set4(uGlass[1], time, 0, 0, 0);
        gl.set4(uGlass[2], 0, 0, tiltX, 0);
        gl.bind(0, line);
        quad();
    }
}
