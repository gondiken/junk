package fish.gfx;

import fish.sim.Kind;
import fish.sim.U;

/** Lays prints on the light-sensitive paper: everything is drawn as how much light it holds back. */
public final class Brush {
    private static final int STRIDE = 12;
    private static final String VERTEX = "#version 300 es\nin vec4 a; in vec4 b; in vec4 c; out vec2 s; out vec4 k; out vec4 f; uniform vec4 view;"
        + "void main(){ s = a.zw; k = b; f = c; gl_Position = vec4(a.xy * view.xy + view.zw, 0.0, 1.0); }";
    private static final String FRAGMENT = "#version 300 es\nprecision mediump float; precision highp sampler2D; in highp vec2 s; in vec4 k; in highp vec4 f; uniform sampler2D t; out vec4 o;"
        + "void main(){ vec4 p = texture(t, s, k.w);"
        // Fins ripple.
        + "if (f.z != 0.0) p = texture(t, s + vec2(0.0, f.z * p.b * sin(s.x * 34.0 + f.w)), k.w);"
        + "float d = min(1.0, 0.17 + 0.92 * p.r) * k.x + p.g * k.z;"
        // A tiring fish prints through, from the tail on.
        + "float lit = smoothstep(-0.05, 0.05, f.x - f.y + 0.035 * sin(s.y * 47.0 + s.x * 9.0) + 0.02 * sin(s.y * 131.0)) * step(0.001, f.x);"
        + "d = min(1.0, mix(d, p.r * 0.95 + 0.34, lit)); float c = p.a * mix(k.y, 1.0, lit); o = vec4(d * c, 0.0, 0.0, c); }";

    public final Gl gl;
    private final int program, view, sampler;
    private float[] v = new float[STRIDE * 6000];
    private int n, buffer = -1, bound = -1;
    private final int[] sheets = new int[Assets.SHEETS.length];
    private final int[] fish = new int[64];
    private final boolean[] wanted = new boolean[64];
    private int w, h;
    /** What comes next: how bright, how solid, how much of the bones, how far out of focus. */
    public float gain = 1, cover = 1, bones, soft, fill, along, flutter, phase;
    // Where units lie on the screen.
    private float zoom = 1, ox, oy;

    public Brush(Gl gl) {
        this.gl = gl;
        program = gl.program(VERTEX, FRAGMENT, new String[]{"a", "b", "c"});
        view = gl.uniform(program, "view");
        sampler = gl.uniform(program, "t");
        int[] z = new int[2];
        for (int i = 0; i < sheets.length; i++) {
            byte[] d = Assets.source.picture(Assets.SHEETS[i] + ".png", z);
            Assets.SIZES[i * 2] = z[0];
            Assets.SIZES[i * 2 + 1] = z[1];
            sheets[i] = gl.texture(z[0], z[1], 1, d, false, true);
        }
        Assets.index();
        java.util.Arrays.fill(fish, -1);
    }

    /**
     * Has a species' own print ready from the next picture on, until dropped. Safe to call while a finger is being
     * handled: phones only take pictures in on the thread that draws, and elsewhere quietly hand back a wrong one.
     */
    public void ready(int kind) { wanted[kind] = true; }

    public void drop(int kind) { wanted[kind] = false; }

    private void load(int kind) {
        int[] z = new int[2];
        byte[] d = Assets.source.picture("fish/" + Kind.ALL[kind].name.toLowerCase(java.util.Locale.ROOT) + ".png", z);
        fish[kind] = gl.texture(z[0], z[1], 1, d, false, true);
        wanted[kind] = true;
    }

    /** Starts a picture; only on the thread that draws. */
    public void begin(int w, int h) {
        this.w = w;
        this.h = h;
        n = 0;
        bound = -1;
        plain();
        for (int k = 0; k < Kind.ALL.length; k++) {
            if (wanted[k] && fish[k] < 0) load(k);
            else if (!wanted[k] && fish[k] >= 0) {
                gl.deleteTexture(fish[k]);
                fish[k] = -1;
            }
        }
    }

    /** Units from now on: pixel = unit * zoom + offset. */
    public void place(float zoom, float ox, float oy) {
        this.zoom = zoom;
        this.ox = ox;
        this.oy = oy;
    }

    public Brush plain() {
        gain = cover = 1;
        bones = soft = fill = along = flutter = phase = 0;
        return this;
    }

    public Brush tone(float gain, float cover) {
        this.gain = gain;
        this.cover = cover;
        return this;
    }

    private void sheet(int texture) {
        if (texture == bound) return;
        flush();
        bound = texture;
    }

    public void fishSheet(int kind) {
        if (fish[kind] < 0) load(kind);
        sheet(fish[kind]);
    }

    public void corner(float x, float y, float s, float t) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        float[] q = v;
        int i = n;
        q[i] = x * zoom + ox;
        q[i + 1] = y * zoom + oy;
        q[i + 2] = s;
        q[i + 3] = t;
        q[i + 4] = gain;
        q[i + 5] = cover;
        q[i + 6] = bones;
        q[i + 7] = soft;
        q[i + 8] = fill;
        q[i + 9] = along;
        q[i + 10] = flutter;
        q[i + 11] = phase;
        n += STRIDE;
    }

    /** Repeats the last corners to close a four-sided piece: a b / c d in reading order. */
    private void quad(float ax, float ay, float au, float av, float bx, float by, float bu, float bv, float cx, float cy, float cu, float cv, float dx, float dy, float du, float dv) {
        corner(ax, ay, au, av);
        corner(bx, by, bu, bv);
        corner(cx, cy, cu, cv);
        corner(cx, cy, cu, cv);
        corner(bx, by, bu, bv);
        corner(dx, dy, du, dv);
    }

    public void flush() {
        if (n == 0) return;
        gl.use(program);
        gl.set4(view, 2f / w, -2f / h, -1, 1);
        gl.sampler(sampler, 0);
        gl.bindTexture(0, bound, false);
        gl.blend(Gl.ALPHA);
        if (buffer < 0) buffer = gl.buffer(v, n, true);
        else gl.update(buffer, v, n);
        gl.bind(buffer, 0, new int[]{4, 4, 4}, false);
        gl.triangles(0, n / STRIDE);
        n = 0;
    }

    /** A print with its point (px, py), in shares of its size, put at x, y; high units high; turned; flipped for side < 0. */
    public void print(String name, float x, float y, float high, float px, float py, float turn, float side) { print(Assets.get(name), x, y, high, px, py, turn, side); }

    public void print(Assets.Print p, float x, float y, float high, float px, float py, float turn, float side) {
        sheet(sheets[p.sheet]);
        float wide = high * p.w / p.h, c = U.cos(turn), s = U.sin(turn);
        float l = -px * wide * side, r = (1 - px) * wide * side, t = -py * high, b = (1 - py) * high;
        quad(x + l * c - t * s, y + l * s + t * c, p.u0, p.v0, x + r * c - t * s, y + r * s + t * c, p.u1, p.v0,
            x + l * c - b * s, y + l * s + b * c, p.u0, p.v1, x + r * c - b * s, y + r * s + b * c, p.u1, p.v1);
    }

    /** A stroke through points, x y half-width each, with a print laid along it. */
    public void strip(String name, float[] q, int count, float cover0, float cover1) {
        Assets.Print p = Assets.get(name);
        sheet(sheets[p.sheet]);
        float keep = cover;
        // Stay inside the print, or its neighbours on the sheet would shine in.
        float e = 1.5f / Assets.SIZES[p.sheet * 2], u0 = p.u0 + e, u1 = p.u1 - e;
        float lx = 0, ly = 0, rx = 0, ry = 0, lu = 0, lc = 0;
        for (int i = 0; i < count; i++) {
            int a = Math.max(0, i - 1) * 3, b = Math.min(count - 1, i + 1) * 3, o = i * 3;
            float dx = q[b] - q[a], dy = q[b + 1] - q[a + 1], l = Math.max(1e-5f, U.len(dx, dy)), nx = -dy / l * q[o + 2], ny = dx / l * q[o + 2];
            float k = i / (float) (count - 1), u = U.mix(u0, u1, k), c = keep * U.mix(cover0, cover1, k);
            float ax = q[o] + nx, ay = q[o + 1] + ny, bx = q[o] - nx, by = q[o + 1] - ny;
            if (i > 0) {
                cover = lc;
                corner(lx, ly, lu, p.v1);
                corner(rx, ry, lu, p.v0);
                cover = c;
                corner(ax, ay, u, p.v1);
                corner(ax, ay, u, p.v1);
                cover = lc;
                corner(rx, ry, lu, p.v0);
                cover = c;
                corner(bx, by, u, p.v0);
            }
            lx = ax;
            ly = ay;
            rx = bx;
            ry = by;
            lu = u;
            lc = c;
        }
        cover = keep;
    }

    private final float[] two = new float[6];

    public void line(float x0, float y0, float x1, float y1, float half) {
        two[0] = x0;
        two[1] = y0;
        two[2] = half;
        two[3] = x1;
        two[4] = y1;
        two[5] = half;
        strip("stroke", two, 2, 1, 1);
    }

    /** A plant standing at x, y (its foot), bent by sway at the top; lean pushes it aside at a height. */
    public void plant(String name, float x, float y, float high, float side, float sway, float phase) {
        Assets.Print p = Assets.get(name);
        sheet(sheets[p.sheet]);
        int m = 9;
        float half = high * p.w / p.h * 0.5f, lx = 0, ly = 0, c0 = 1, s0 = 0, px = x, py = y;
        for (int i = 0; i <= m; i++) {
            float k = i / (float) m, a = sway * k * (0.6f + 0.5f * U.sin(phase - k * 2.2f)), c = U.cos(a), s = U.sin(a);
            if (i > 0) {
                px += s * high / m;
                py -= c * high / m;
            }
            float ax = px - half * side * c, ay = py - half * side * s, bx = px + half * side * c, by = py + half * side * s;
            float v = U.mix(p.v1, p.v0, k), w = U.mix(p.v1, p.v0, k - 1f / m);
            if (i == 1) {
                // The foot lies off the paper and fades, so that no stem ends in a cut.
                float g = gain, c1 = cover;
                corner(ax, ay, p.u0, v);
                corner(bx, by, p.u1, v);
                gain = cover = 0;
                corner(lx, ly, p.u0, w);
                corner(lx, ly, p.u0, w);
                gain = g;
                cover = c1;
                corner(bx, by, p.u1, v);
                gain = cover = 0;
                corner(c0, s0, p.u1, w);
                gain = g;
                cover = c1;
            } else if (i > 0) quad(ax, ay, p.u0, v, bx, by, p.u1, v, lx, ly, p.u0, w, c0, s0, p.u1, w);
            lx = ax;
            ly = ay;
            c0 = bx;
            s0 = by;
        }
    }

    /** How wide a line of text is, for letters of the given size. */
    public static float width(String s, float size) {
        float x = 0;
        for (int i = 0; i < s.length(); i++) x += s.charAt(i) == ' ' ? 26 : letter(s.charAt(i)).step;
        return x * size / 84;
    }

    private static Assets.Letter letter(char c) {
        Assets.Letter e = c < 128 ? Assets.LETTERS[c] : null;
        return e == null ? Assets.LETTERS['.'] : e;
    }

    /** Text with its base line at y; mid 0 starts at x, 0.5 is centred on it. */
    public void text(String s, float x, float y, float size, float mid) {
        float k = size / 84;
        x -= width(s, size) * mid;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == ' ') { x += 26 * k; continue; }
            Assets.Letter e = letter(s.charAt(i));
            print(e.p, x - e.left * k, y - 72 * k, 100 * k, 0, 0, 0, 1);
            x += e.step * k;
        }
    }
}
