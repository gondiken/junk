package cut.gfx;

/**
 * The sky: pigment floating on water. A fine net remembers, for every spot, where its pigment came from. Kites drag it along like the
 * marbler's comb, drops push it aside, gusts draw whole bands of it, and it slowly settles back.
 */
public final class Sky {
    /** Points to a unit. */
    private final float FINE;
    /** Leaves the pigment alone; for checks of the rules only. */
    public boolean asleep;
    public final int gw, gh;
    private final float wide, tall;
    /** Where the pigment came from, less where it is; and how far to the edge of each side's ink, less than 0 inside it. */
    private final float[] dx, dy, mine, theirs;
    private final float[] t0, t1, t2, t3;
    private final short[] half;
    private final Gl gl;
    private final int program, uView, uFlow, uRed, uBlue;
    private int net;
    private static final float NONE = 0.6f;
    private float drift;
    public int tile;
    /** Colours of the two inks, each a dark and a light. */
    public final float[] red = {0.80f, 0.20f, 0.15f}, blue = {0.07f, 0.27f, 0.32f};
    /** How dark the place is, for the rings of ink. */
    public float night;

    private static final String V = "#version 300 es\nin vec2 aAt, aUv; uniform vec4 uView; out vec2 vAt, vNet;\n"
        + "void main() { vAt = aAt; vNet = aUv; gl_Position = vec4(aAt * uView.xy + uView.zw, 0., 1.); }";
    private static final String F = "#version 300 es\nprecision highp float; in vec2 vAt, vNet; out vec4 o; uniform sampler2D uTile, uNet; uniform vec4 uFlow, uRed, uBlue;\n"
        + "vec3 rings(vec3 k, float d, vec3 ink, float w) { float t = -d; if (t < -w) return k; float e = clamp(t / w * .5 + .5, 0., 1.);\n"
        + " vec3 pale = vec3(.97, .92, .82), c = ink * (.52 + .48 * smoothstep(.07 - w, .07 + w, t)); float u = t - .15, i = floor(u / .37), f = u - i * .37;\n"
        + " if (u > -w) { float thin = .055 - .006 * min(i, 5.); c = mix(c, i < 0. ? c : mod(i, 2.) < .5 ? pale : mix(pale, ink, .45), i < 0. ? 0. : smoothstep(-w, w, f) - smoothstep(thin - w, thin + w, f));\n"
        + "  c *= 1. + .16 * sin(u * 8.) * step(thin, f); } return mix(k, c, e); }\n"
        // Between the points of the net everything runs in smooth curves (a cubic B-spline out of four looks).
        + "vec4 smoothly(vec2 u) { vec2 z = vec2(textureSize(uNet, 0)), p = u * z - .5, i = floor(p), f = p - i, g = 1. - f; vec2 a = g * g * g / 6., d = f * f * f / 6., b = 2. / 3. - f * f * .5 * (2. - f), c = 1. - a - b - d;\n"
        + " vec2 s = a + b, t = c + d, l = (i - .5 + b / s) / z, h = (i + 1.5 + d / t) / z; return (texture(uNet, l) * s.x + texture(uNet, vec2(h.x, l.y)) * t.x) * s.y + (texture(uNet, vec2(l.x, h.y)) * s.x + texture(uNet, h) * t.x) * t.y; }\n"
        + "void main() { vec4 n = smoothly(vNet); vec2 s = vAt + n.xy; vec2 q = vec2(s.x, -s.y) / vec2(10., 20.) + uFlow.xy;\n"
        + " vec3 k = mix(texture(uTile, q).rgb, textureLod(uTile, q, 9.).rgb, .24); float w = max(fwidth(n.z), .004) + .004; k = rings(k, n.z, uRed.rgb, w); w = max(fwidth(n.w), .004) + .004; k = rings(k, n.w, uBlue.rgb, w);\n"
        + " float up = clamp(vAt.y / uFlow.z, 0., 1.); k *= mix(1.03, .95, up); o = vec4(k, 1.); }";

    public Sky(Gl gl, float wide, float tall) { this(gl, wide, tall, 12); }

    public Sky(Gl gl, float wide, float tall, float fine) {
        FINE = fine;
        this.gl = gl;
        this.wide = wide;
        this.tall = tall;
        gw = (int) Math.ceil(wide * FINE) + 1;
        gh = (int) Math.ceil(tall * FINE) + 1;
        int n = gw * gh;
        dx = new float[n]; dy = new float[n]; mine = new float[n]; theirs = new float[n];
        t0 = new float[n]; t1 = new float[n]; t2 = new float[n]; t3 = new float[n];
        half = new short[n * 4];
        program = gl.program(V, F);
        uView = gl.uniform(program, "uView");
        uFlow = gl.uniform(program, "uFlow");
        uRed = gl.uniform(program, "uRed");
        uBlue = gl.uniform(program, "uBlue");
        gl.use(program);
        gl.setSampler(gl.uniform(program, "uTile"), 0);
        gl.setSampler(gl.uniform(program, "uNet"), 1);
        net = gl.fine(gw, gh);
        clear();
    }

    public void clear() {
        for (int i = 0; i < dx.length; i++) {
            dx[i] = dy[i] = 0;
            mine[i] = theirs[i] = NONE;
        }
    }

    public void free() { gl.deleteTexture(net); }

    /** Draws the stick through the pigment from x, y by mx, my; reach is how wide it drags. */
    public void drag(float x, float y, float mx, float my, float reach) {
        float l = (float) Math.sqrt(mx * mx + my * my);
        if (l < 1e-4f) return;
        if (l > 0.25f) {
            int k = (int) Math.ceil(l / 0.25f);
            if (k > 12) return;
            for (int i = 0; i < k; i++) drag(x + mx * i / k, y + my * i / k, mx / k, my / k, reach);
            return;
        }
        patch(0, x + mx / 2, y + my / 2, reach * 3, mx, my, reach);
    }

    /** A drop of ink spreads at x, y from radius a to radius b; whose is 0 for yours, 1 for theirs, 2 for plain water. */
    public void drop(float x, float y, float a, float b, int whose) {
        patch(1 + whose, x, y, Math.min(6, b * 4 + 0.5f), a, b, 0);
    }

    /** A whirl turns the pigment around x, y by this angle at its middle. */
    public void whirl(float x, float y, float angle, float reach) { patch(4, x, y, reach * 2.4f, angle, reach, 0); }

    /** Moves everything within r of x, y. */
    private void patch(int how, float x, float y, float r, float p, float q, float reach) {
        if (asleep) return;
        int i0 = Math.max(0, (int) ((x - r) * FINE)), i1 = Math.min(gw - 1, (int) ((x + r) * FINE) + 1);
        int j0 = Math.max(0, (int) ((y - r) * FINE)), j1 = Math.min(gh - 1, (int) ((y + r) * FINE) + 1);
        for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) {
            int o = j * gw + i;
            float px = i / FINE, py = j / FINE, ax = px - x, ay = py - y, d2 = ax * ax + ay * ay, d = (float) Math.sqrt(d2);
            float edge = Math.max(0, Math.min(1, (r - d) / (r * 0.4f))), sx = px, sy = py, ink = 9;
            if (how == 0) {
                float f = (float) Math.exp(-d / reach * 1.1f) * edge;
                // Round the point, so that the comb leaves no spike.
                if (d < reach * 0.4f) f = Math.min(f, 0.65f);
                sx -= p * f;
                sy -= q * f;
            } else if (how == 4) {
                float g = -p * (float) Math.exp(-(d / q) * (d / q)) * edge, c = (float) Math.cos(g), s = (float) Math.sin(g);
                sx = x + ax * c - ay * s;
                sy = y + ax * s + ay * c;
            } else {
                ink = d - q;
                float k = d2 - (q * q - p * p);
                float f = d < 1e-4f ? 1 : (float) Math.sqrt(Math.max(k, d2 * 0.0004f) / d2);
                f = 1 + (f - 1) * edge;
                sx = x + ax * f;
                sy = y + ay * f;
            }
            float gx = Math.max(0, Math.min(gw - 1.001f, sx * FINE)), gy = Math.max(0, Math.min(gh - 1.001f, sy * FINE));
            int ii = (int) gx, jj = (int) gy, a = jj * gw + ii;
            float fx = gx - ii, fy = gy - jj, w0 = (1 - fx) * (1 - fy), w1 = fx * (1 - fy), w2 = (1 - fx) * fy, w3 = fx * fy;
            t0[o] = dx[a] * w0 + dx[a + 1] * w1 + dx[a + gw] * w2 + dx[a + gw + 1] * w3 + sx - px;
            t1[o] = dy[a] * w0 + dy[a + 1] * w1 + dy[a + gw] * w2 + dy[a + gw + 1] * w3 + sy - py;
            float m = mine[a] * w0 + mine[a + 1] * w1 + mine[a + gw] * w2 + mine[a + gw + 1] * w3;
            float t = theirs[a] * w0 + theirs[a + 1] * w1 + theirs[a + gw] * w2 + theirs[a + gw + 1] * w3;
            // New ink pushes other ink aside, so inside a drop there is only the drop.
            if (how == 1) { m = Math.min(m, ink); t = Math.max(t, Math.min(NONE, -ink)); }
            if (how == 2) { t = Math.min(t, ink); m = Math.max(m, Math.min(NONE, -ink)); }
            if (how == 3) { m = Math.max(m, Math.min(NONE, -ink)); t = Math.max(t, Math.min(NONE, -ink)); }
            t2[o] = m;
            t3[o] = t;
        }
        int w = i1 - i0 + 1;
        for (int j = j0; j <= j1; j++) {
            int o = j * gw + i0;
            System.arraycopy(t0, o, dx, o, w);
            System.arraycopy(t1, o, dy, o, w);
            System.arraycopy(t2, o, mine, o, w);
            System.arraycopy(t3, o, theirs, o, w);
        }
    }

    /** Draws a whole band sideways, as a gust does: m units at height y, less and less within tall of it. */
    public void band(float y, float tall, float m) {
        if (asleep || Math.abs(m) < 1e-5f) return;
        int j0 = Math.max(0, (int) ((y - tall * 2.2f) * FINE)), j1 = Math.min(gh - 1, (int) ((y + tall * 2.2f) * FINE));
        for (int j = j0; j <= j1; j++) {
            float d = (j / FINE - y) / tall, s = m * (float) Math.exp(-d * d);
            int r = j * gw;
            for (int i = 0; i < gw; i++) {
                float gx = Math.max(0, Math.min(gw - 1.001f, i - s * FINE));
                int a = (int) gx;
                float f = gx - a;
                t0[i] = dx[r + a] * (1 - f) + dx[r + a + 1] * f - s;
                t1[i] = dy[r + a] * (1 - f) + dy[r + a + 1] * f;
                t2[i] = mine[r + a] * (1 - f) + mine[r + a + 1] * f;
                t3[i] = theirs[r + a] * (1 - f) + theirs[r + a + 1] * f;
            }
            System.arraycopy(t0, 0, dx, r, gw);
            System.arraycopy(t1, 0, dy, r, gw);
            System.arraycopy(t2, 0, mine, r, gw);
            System.arraycopy(t3, 0, theirs, r, gw);
        }
    }

    private int turn;

    /** The pigment settles, and the wind carries the whole sheet along. settle: how fast, about 0.05. */
    public void step(float dt, float wind, float settle) {
        if (asleep) return;
        drift = (drift - wind * dt * 0.1f) % 1f;
        turn = (turn + 1) % 3;
        float k = 1 - settle * dt * 3, g = settle * dt * 3 * 0.28f;
        // A third of the rows at a time, every third row, so that no edge can be seen.
        for (int j = turn; j < gh; j += 3) for (int o = j * gw, e = o + gw; o < e; o++) {
            dx[o] *= k;
            dy[o] *= k;
            if (mine[o] < NONE) mine[o] += g;
            if (theirs[o] < NONE) theirs[o] += g;
        }
    }

    /** A half float: enough for the net, and every phone blends it. */
    static short half(float v) {
        int b = Float.floatToRawIntBits(v), s = b >>> 16 & 0x8000, e = (b >>> 23 & 255) - 112;
        if (e <= 0) return (short) s;
        if (e > 30) return (short) (s | 0x7bff);
        return (short) (s | e << 10 | b >>> 13 & 1023);
    }

    private final int[] quad = new int[32];

    public void draw(float sx, float sy, float ox, float oy) {
        for (int i = 0, o = 0; i < dx.length; i++) {
            half[o++] = half(dx[i]);
            half[o++] = half(dy[i]);
            half[o++] = half(mine[i]);
            half[o++] = half(theirs[i]);
        }
        gl.pour(net, gw, 0, gh, half);
        gl.use(program);
        gl.set4(uView, sx, sy, ox, oy);
        gl.set4(uFlow, drift, 0, tall, 0);
        gl.set4(uRed, red[0], red[1], red[2], 1);
        gl.set4(uBlue, blue[0] + night * .25f, blue[1] + night * .25f, blue[2] + night * .25f, 1);
        gl.bind(1, net);
        gl.bind(0, tile);
        float[] xs = {-25, wide + 25, wide + 25, -25}, ys = {tall + 1, tall + 1, -1, -1};
        for (int i = 0; i < 4; i++) {
            quad[i * 8] = Float.floatToRawIntBits(xs[i]);
            quad[i * 8 + 1] = Float.floatToRawIntBits(ys[i]);
            quad[i * 8 + 2] = Float.floatToRawIntBits((xs[i] * FINE + 0.5f) / gw);
            quad[i * 8 + 3] = Float.floatToRawIntBits((ys[i] * FINE + 0.5f) / gh);
        }
        gl.quads(quad, 4);
    }
}
