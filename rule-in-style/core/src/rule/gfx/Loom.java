package rule.gfx;

import java.util.ArrayList;
import java.util.HashMap;

/** Draws everything that is made of cord: the world's woven ground, live figures, still drawings kept ready in pictures, wound mats and words. */
public final class Loom {
    private static final String V = "#version 300 es\nprecision highp float;\nin vec2 aAt; in vec2 aUv; in vec2 aTurn; in vec4 aOne; in vec4 aTwo;\n"
        + "uniform vec4 uView; uniform vec4 uScreen; out vec2 vUv; out vec2 vTurn; out vec4 vOne; out vec4 vTwo; out vec2 vAt;\n"
        + "void main() { vUv = aUv; vOne = aOne; vTwo = aTwo; vTurn = aTurn; vAt = aAt; vec2 p = aAt * uView.xy + uView.zw; gl_Position = vec4(p.x * uScreen.x - 1.0, (1.0 - p.y * uScreen.y) * uScreen.z, 0.0, 1.0); }";
    private static final String HEAD = "#version 300 es\nprecision highp float; precision highp int; precision highp sampler2D;\nin vec2 vUv; in vec2 vTurn; in vec4 vOne; in vec4 vTwo; in vec2 vAt; out vec4 o;\n"
        + "float hash(ivec2 p) { uint n = uint(p.x * 374761 + p.y * 668265); n = (n ^ (n >> 13)) * 1274126177u; return float((n ^ (n >> 16)) & 65535u) / 65535.0; }\n"
        + "float noise(vec2 p) { ivec2 i = ivec2(floor(p)); vec2 f = fract(p); f = f * f * (3.0 - 2.0 * f);\n"
        + " return mix(mix(hash(i), hash(i + ivec2(1, 0)), f.x), mix(hash(i + ivec2(0, 1)), hash(i + ivec2(1, 1)), f.x), f.y); }\n";

    /** One shader for cords, beads, their shadows and still drawings, so that all of them can lie over each other in any order. vTurn tells which. */
    private static final String CORD = HEAD
        + "uniform sampler2D uPic;\n"
        + "void main() {\n"
        + " vec4 t = texture(uPic, vTurn.x > 4.0 ? vUv : vec2(0.0)); float v = vUv.y, e = 1.0 - vTwo.a, aa = max(fwidth(v), 0.001);\n"
        + " if (vTurn.x > 4.0) { o = vec4(mix(t.rgb * vOne.rgb, vTwo.rgb * t.a, vTwo.a), t.a) * vOne.a; return; }\n"
        + " float r = vTurn.y > 0.5 && vTurn.x > 2.0 ? length(vUv) : sqrt(v * v + e * e);\n"
        + " if (vTurn.x > 2.0) { float s = 1.0 - smoothstep(0.25, 1.0, r); o = vec4(vOne.rgb, 1.0) * (s * vOne.a); return; }\n"
        + " float a = 1.0 - smoothstep(1.0 - aa * 0.5, 1.0 + aa * 0.5, r); if (a <= 0.0) discard;\n"
        + " float z = sqrt(max(0.0, 1.0 - min(r * r, 1.0)));\n"
        + " if (dot(vTurn, vTurn) < 0.5) {\n"
        // A glass bead.
        + "  vec2 n = vUv; z = sqrt(max(0.0, 1.0 - dot(n, n))); a = 1.0 - smoothstep(1.0 - aa, 1.0, length(n)); if (a <= 0.0) discard;\n"
        + "  float l = max(0.0, dot(vec3(n, z), normalize(vec3(-0.5, -0.65, 0.6)))); vec3 c = vOne.rgb * (0.42 + 0.72 * l) + pow(l, 24.0) * 0.9 + 0.10 * smoothstep(0.5, 1.0, dot(n, vec2(0.5, 0.65)));\n"
        + "  o = vec4(c, 1.0) * (a * vOne.a); return; }\n"
        + " bool two = distance(vOne.rgb, vTwo.rgb) > 0.02;\n"
        // The plies wind around each other; where they meet there is a groove.
        + " float ply = two ? 0.42 : 0.80, p = vUv.x * ply + asin(clamp(v, -1.0, 1.0)) * 0.30, f = fract(p); bool odd = (int(floor(p)) & 1) == 1;\n"
        + " vec3 c = odd && two ? vTwo.rgb : vOne.rgb;\n"
        + " float g = abs(f - 0.5) * 2.0, fine = 1.0 - smoothstep(0.10, 0.45, aa);\n"
        + " float groove = 1.0 - (two ? 0.42 : 0.26) * smoothstep(0.55, 1.0, g) * fine;\n"
        + " vec2 side = vec2(-vTurn.y, vTurn.x), n = side * v + vTurn * ((f - 0.5) * 0.55 * fine);\n"
        + " float l = dot(normalize(vec3(n, z * 0.9 + 0.15)), normalize(vec3(-0.48, -0.66, 0.62)));\n"
        + " float hair = (noise(vec2(p * 9.0, v * 5.0 + vUv.x * 2.2)) - 0.5) * 0.20 * (1.0 - smoothstep(0.03, 0.14, aa));\n"
        + " c *= (0.50 + 0.66 * smoothstep(-0.45, 1.0, l) + hair) * groove; c += pow(max(l, 0.0), 9.0) * 0.13;\n"
        + " c = mix(c, c * vec3(0.52, 0.42, 0.58), smoothstep(0.62, 1.0, r) * 0.75);\n"
        + " o = vec4(c, 1.0) * (a * vOne.a);\n"
        + "}";

    /**
     * The ground. uTiles: a point for each tile, its colour, and in alpha how it is made (0-63 open weave, 64-127 wound mat, 128-191 water, each with how far it is woven).
     * uField: how far it is to the edge of the same stuff, in tiles.
     */
    private static final String GROUND = HEAD
        + "uniform sampler2D uTiles; uniform sampler2D uField; uniform vec4 uMap; uniform vec4 uTime; uniform vec4 uNight; uniform vec4 uString; uniform vec4 uPluck;\n"
        + "vec4 at(ivec2 c) { return c.x < 0 || c.y < 0 || c.x >= int(uMap.x) || c.y >= int(uMap.y) ? vec4(0.0) : texelFetch(uTiles, c, 0).bgra; }\n"
        + "bool woven(vec2 p, vec4 t) { int a = int(t.a * 255.0 + 0.5) & 63; if (a >= 63) return true; if (a == 0) return false;\n"
        + " vec2 f = fract(p); float n = 9.0, row = floor((1.0 - f.y) * n), k = float(a) / 63.0 * (n + 1.0) - row; float x = mod(row, 2.0) < 1.0 ? f.x : 1.0 - f.x; return x < k; }\n"
        + "int kind(vec4 t) { return int(t.a * 255.0 + 0.5) >> 6; }\n"
        + "bool same(vec4 a, vec4 b) { return kind(a) == kind(b) && (a.a > 0.0) == (b.a > 0.0) && (kind(a) == 2 || distance(a.rgb, b.rgb) < 0.004); }\n"
        + "vec4 look(vec2 p) {\n"
        + " ivec2 c = ivec2(floor(p)); vec2 f = fract(p) - 0.5; ivec2 s = ivec2(f.x > 0.0 ? 1 : -1, f.y > 0.0 ? 1 : -1); vec4 t = at(c);\n"
        // Corners are round: the corner of a tile that sticks out belongs to its neighbours.
        + " vec2 d = abs(f) - 0.28; if (d.x > 0.0 && d.y > 0.0 && dot(d, d) > 0.0484) { vec4 a = at(c + ivec2(s.x, 0)), b = at(c + ivec2(0, s.y)); if (!same(a, t) && !same(b, t)) t = same(a, b) ? a : kind(t) == 0 ? t : kind(a) == 0 && a.a > 0.0 ? a : b.a > 0.0 ? b : a; }\n"
        + " if (!woven(p, t)) t = vec4(0.0); return t; }\n"
        + "void main() {\n"
        + " vec2 p = vUv; float px = uMap.w; vec4 t = look(p); vec3 c;\n"
        + " vec2 b = max(-p, p - uMap.xy); float out_ = max(b.x, b.y);\n"
        + " if (t.a < 0.002) {\n"
        // Bare strings that swing when something touches them.
        + "  float n = 5.0; vec2 q = p - uPluck.xy; float age = uPluck.z; float sw = uPluck.w * exp(-age * 3.2) * exp(-q.x * q.x * 0.9) * cos(age * 46.0 - abs(q.y) * 1.6) * exp(-abs(q.y) * 0.22);\n"
        + "  float x = (p.x + sw * 0.11) * n, f = fract(x) - 0.5; int i = int(floor(x)); float w = 0.17, aa = max(n / px, 0.02), v = f / w;\n"
        + "  c = uNight.rgb * (0.90 + 0.12 * noise(p * vec2(1.2, 0.35)));\n"
        + "  float sh = 1.0 - smoothstep(0.0, 0.20, abs(f - 0.14)); c *= 1.0 - 0.34 * sh;\n"
        + "  float in_ = (1.0 - smoothstep(w, w + aa, abs(f))) * step(out_, 0.42);\n"
        + "  float tw = 0.86 + 0.14 * sin((p.y * 26.0 + v * 1.4) * 3.0) * (1.0 - smoothstep(18.0, 60.0, 5400.0 / max(px, 1.0)));\n"
        + "  c = mix(c, uString.rgb * (0.82 + 0.36 * hash(ivec2(i, 5))) * (1.05 - 0.5 * v * v - 0.24 * v) * tw, in_);\n"
        + "  float over = step(0.002, look(p - vec2(0.05, 0.085)).a) + step(0.002, look(p - vec2(0.03, 0.045)).a); c *= 1.0 - 0.24 * over;\n"
        + "  o = vec4(c, 1.0); return; }\n"
        + " int kind = int(t.a * 255.0 + 0.5) >> 6; float d = texture(uField, p / uMap.xy).r;\n"
        + " vec2 L = normalize(vec2(-0.55, -0.80));\n"
        + " if (kind == 0) {\n"
        // Open land: one cord after the other, over and under the strings.
        + "  float n = 9.0, wob = (noise(vec2(p.x * 0.9, floor(p.y) * 1.0)) - 0.5) * 0.35, y = p.y * n + wob * 0.6; int row = int(floor(y)); float v = fract(y) * 2.0 - 1.0; float near = smoothstep(2.0, 6.5, px / n);\n"
        + "  float x = p.x * 5.0, over = ((int(floor(x)) + row) & 1) == 0 ? 1.0 : -1.0; float hump = cos((fract(x) - 0.5) * 3.1416) * over;\n"
        + "  c = t.rgb * (0.965 + 0.07 * hash(ivec2(row, 11)) + 0.05 * (noise(p * 0.55) - 0.5));\n"
        + "  c *= mix(1.0, 1.035 - 0.15 * v * v - 0.075 * v + 0.045 * hump + 0.03 * (noise(vec2(p.x * 42.0 + v * 3.0, y * 2.0)) - 0.5), near);\n"
        + " } else {\n"
        // Owned land and water: wound from the edge to the middle, row by row.
        + "  float n = kind == 1 ? 8.0 : 7.0, y = d * n; if (kind == 2) y += (noise(p * 1.7 + vec2(uTime.x * 0.16, uTime.x * 0.11)) - 0.5) * 0.9;\n"
        + "  int row = int(floor(y)); float v = fract(y) * 2.0 - 1.0; float near = smoothstep(2.0, 6.5, px / n);\n"
        + "  vec2 g = vec2(dFdx(d), dFdy(d)); float gl = length(g); g = gl > 1e-6 ? g / gl : vec2(0.0); g.y = -g.y * uTime.w; float lit = dot(g, L) * v;\n"
        + "  c = t.rgb * ((row & 1) == 1 ? 1.045 : 0.985) * (0.985 + 0.05 * (noise(p * 0.7) - 0.5));\n"
        + "  c *= mix(1.0, 1.04 - 0.17 * v * v + 0.12 * lit, near);\n"
        + "  if (kind == 2) { float w = noise(p * vec2(2.2, 3.4) + vec2(uTime.x * 0.35, -uTime.x * 0.22)); c += vec3(0.10, 0.13, 0.13) * smoothstep(0.66, 0.92, w) * (1.0 - v * v) * near; c *= 0.94 + 0.10 * smoothstep(0.0, 0.5, d); }\n"
        + " }\n"
        // The edge that was woven last.
        + " if (look(p + vec2(0.0, 0.05)).a < 0.002 || look(p + vec2(0.035, 0.0)).a < 0.002) c *= 0.80;\n"
        + " c *= uNight.a; o = vec4(c, 1.0);\n"
        + "}";

    /** A mat wound with cord: vUv from its middle, vTurn half its size, vOne its cord, vTwo its middle; how many rows of cord is in vTwo.a, how pressed in vOne.a's place. */
    private static final String MAT = HEAD
        + "uniform vec4 uPx;\n"
        + "void main() {\n"
        + " vec2 h = vTurn; float R = min(7.0, min(h.x, h.y) * 0.72); vec2 q = abs(vUv) - (h - R); float d = -(length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - R);\n"
        + " float aa = uPx.x; float a = smoothstep(-aa, aa, d);\n"
        + " if (a <= 0.0) { vec2 s = abs(vUv - vec2(1.6, 2.6)) - (h - R); float e = length(max(s, 0.0)) + min(max(s.x, s.y), 0.0) - R; o = vec4(0.03, 0.01, 0.06, 1.0) * (0.36 * (1.0 - smoothstep(-1.5, 3.4, e)) * vOne.a); return; }\n"
        + " float rows = floor(vTwo.a * 255.0 + 0.5), w = 2.5, y = d / w; float row = floor(y), v = fract(y) * 2.0 - 1.0; vec2 g = vec2(dFdx(d), dFdy(d)); g = normalize(g + 1e-7); g.y = -g.y * uPx.w;\n"
        + " float lit = dot(-g, vec2(-0.55, -0.80)) * -v; vec3 c;\n"
        + " if (row < rows) {\n"
        + "  c = vOne.rgb * (mod(row, 2.0) < 1.0 ? 1.0 : 1.10); float along = dot(vUv, vec2(-g.y, g.x)); float f = abs(fract(along / 3.4 + v * 0.22) - 0.5) * 2.0;\n"
        + "  float rope = row < 1.0 && rows < 90.0 || row < 1.0 ? 0.24 : 0.09; c *= (1.06 - 0.30 * v * v + 0.20 * lit) * (1.0 - rope * smoothstep(0.55, 1.0, f));\n"
        + " } else {\n"
        // The middle is tightly plaited and quiet, so that words read well.
        + "  float e = d - rows * w; c = vTwo.rgb * (0.985 + 0.03 * noise(vUv * vec2(0.5, 1.7))) * (0.90 + 0.10 * smoothstep(0.0, 1.6, e));\n"
        + " }\n"
        + " o = vec4(c, 1.0) * (a * vOne.a);\n"
        + "}";

    private static final String WORDS = HEAD
        + "uniform sampler2D uPic;\n"
        + "void main() { float a = texture(uPic, vUv).r; a = smoothstep(0.30, 0.70, a) * vOne.a; o = vec4(vOne.rgb, 1.0) * a; }";
    private static final String PLAIN = HEAD + "void main() { o = vec4(vOne.rgb, 1.0) * vOne.a; }";

    public final Gl gl;
    public final Cords cords;
    private final int cord, ground, mat, words, plain;
    private final int[][] at = new int[5][];
    private final int gTiles, gField, gMap, gTime, gNight, gString, gPluck, mPx;
    public int w, h;
    /** From the drawing's measure to pixels. */
    private float vk = 1, vx, vy;
    private int screenW, screenH;
    private boolean up = true;

    private int[] d = new int[8 * 4 * 4096];
    private int n, using = -1, picture, sheet;

    public Loom(Gl gl, Cords c) {
        this.gl = gl;
        cords = c;
        cord = gl.program(V, CORD); ground = gl.program(V, GROUND); mat = gl.program(V, MAT); words = gl.program(V, WORDS); plain = gl.program(V, PLAIN);
        int[] p = {cord, ground, mat, words, plain};
        for (int i = 0; i < 5; i++) at[i] = new int[]{p[i], gl.uniform(p[i], "uView"), gl.uniform(p[i], "uScreen"), gl.uniform(p[i], "uPic")};
        gTiles = gl.uniform(ground, "uTiles"); gField = gl.uniform(ground, "uField"); gMap = gl.uniform(ground, "uMap"); gTime = gl.uniform(ground, "uTime"); gNight = gl.uniform(ground, "uNight"); gString = gl.uniform(ground, "uString"); gPluck = gl.uniform(ground, "uPluck");
        mPx = gl.uniform(mat, "uPx");
    }

    public void size(int w, int h) { this.w = w; this.h = h; screenW = w; screenH = h; for (Page p : pages) gl.delete(p.target); pages.clear(); slots.clear(); picture = 0; fine = Math.max(1f, Math.min(2.3f, w / 1080f * 1.75f)); }
    /** From now on everything is measured so that (x, y) lands on pixel (k x + ox, k y + oy). */
    public void view(float k, float ox, float oy) { flush(); vk = k; vx = ox; vy = oy; }

    // ---- Collecting quads --------------------------------------------------------------------------------------------------------------------------

    private void corner(float x, float y, float u, float v, float tx, float ty, int one, int two) {
        int o = n * 8;
        d[o] = Float.floatToRawIntBits(x); d[o + 1] = Float.floatToRawIntBits(y); d[o + 2] = Float.floatToRawIntBits(u); d[o + 3] = Float.floatToRawIntBits(v);
        d[o + 4] = Float.floatToRawIntBits(tx); d[o + 5] = Float.floatToRawIntBits(ty); d[o + 6] = one; d[o + 7] = two;
        n++;
    }
    private void room() { if ((n + 4) * 8 > d.length) d = java.util.Arrays.copyOf(d, d.length * 2); }
    private void use(int program) { if (using != program) { flush(); using = program; } }

    private void ready(int k) {
        gl.use(at[k][0]);
        gl.set4(at[k][1], vk, vk, vx, vy);
        gl.set4(at[k][2], 2f / screenW, 2f / screenH, up ? 1 : -1, 0);
        if (at[k][3] >= 0) gl.setSampler(at[k][3], 0);
    }
    public void flush() {
        if (n == 0) return;
        int m = n;
        n = 0;
        begin(using);
        gl.quads(d, m);
    }
    private void begin(int k) {
        ready(k);
        if (k == 0) {
            Page p = pages.isEmpty() ? null : pages.get(Math.min(pages.size() - 1, picture));
            if (p != null) { if (p.stale) { gl.mips(p.target[1]); p.stale = false; } gl.bind(0, p.target[1]); }
        } else if (k == 3) gl.bind(0, sheet);
        else if (k == 2) gl.set4(mPx, 0.55f / vk, 0, 0, up ? 1 : -1);
    }

    // ---- Cords -----------------------------------------------------------------------------------------------------------------------------------------

    private float[] bx = new float[2048], by = new float[2048], ba = new float[2048];
    private final float[] spot = new float[2];
    private static final int DARK = 0x160C24;

    /** Lays a cord through n points of bx, by (ba: how far along they are). */
    private void lay(int m, float w, int one, int two, boolean shade) {
        use(0);
        float r = w * (shade ? 0.80f : 0.5f), mode = shade ? 3 : 0;
        int full = two | 0xFF000000, open = two & 0xFFFFFF;
        float grow = 1 + (shade ? 0 : 0.6f / Math.max(0.5f, r * vk));
        float rr = r * grow;
        if (m == 1 || m == 2 && Math.abs(bx[0] - bx[1]) + Math.abs(by[0] - by[1]) < 0.02f) {
            room();
            float t = shade ? 3 : 0, round = shade ? 1 : 0;
            corner(bx[0] - rr, by[0] - rr, -grow, -grow, t, round, one, full); corner(bx[0] + rr, by[0] - rr, grow, -grow, t, round, one, full);
            corner(bx[0] + rr, by[0] + rr, grow, grow, t, round, one, full); corner(bx[0] - rr, by[0] + rr, -grow, grow, t, round, one, full);
            return;
        }
        float px = 0, py = 0, pnx = 0, pny = 0, ptx = 0, pty = 0, pu = 0;
        for (int i = 0; i < m; i++) {
            int a = Math.max(0, i - 1), b = Math.min(m - 1, i + 1);
            float tx = bx[b] - bx[a], ty = by[b] - by[a], l = (float) Math.sqrt(tx * tx + ty * ty);
            if (l < 1e-5f) { tx = ptx; ty = pty; if (i == 0) tx = 1; } else { tx /= l; ty /= l; }
            float nx = -ty * rr, ny = tx * rr, u = ba[i] / w, x = bx[i], y = by[i];
            if (i == 0) cap(x, y, -tx, -ty, nx, ny, rr, u, -grow, tx, ty, grow, one, full, open, shade);
            else {
                room();
                float ax = shade ? 3 : ptx, ay = shade ? 0 : pty, cx = shade ? 3 : tx, cy = shade ? 0 : ty;
                corner(px - pnx, py - pny, pu, -grow, ax, ay, one, full); corner(x - nx, y - ny, u, -grow, cx, cy, one, full);
                corner(x + nx, y + ny, u, grow, cx, cy, one, full); corner(px + pnx, py + pny, pu, grow, ax, ay, one, full);
            }
            if (i == m - 1) cap(x, y, tx, ty, nx, ny, rr, u, grow, tx, ty, grow, one, full, open, shade);
            px = x; py = y; pnx = nx; pny = ny; ptx = tx; pty = ty; pu = u;
        }
    }
    private void cap(float x, float y, float dx, float dy, float nx, float ny, float r, float u, float du, float tx, float ty, float grow, int one, int full, int open, boolean shade) {
        room();
        float a = shade ? 3 : tx, b = shade ? 0 : ty, ux = u + du * 0.5f;
        corner(x - nx, y - ny, u, -grow, a, b, one, full); corner(x - nx + dx * r, y - ny + dy * r, ux, -grow, a, b, one, open);
        corner(x + nx + dx * r, y + ny + dy * r, ux, grow, a, b, one, open); corner(x + nx, y + ny, u, grow, a, b, one, full);
    }

    /** A cord through points given in the present measure. */
    public void cord(float[] x, float[] y, int m, float w, int a, int b, float alpha, float shadow) {
        fit(m);
        float s = 0;
        for (int i = 0; i < m; i++) { if (i > 0) s += Math.hypot(x[i] - x[i - 1], y[i] - y[i - 1]); ba[i] = s; }
        if (shadow > 0) { for (int i = 0; i < m; i++) { bx[i] = x[i] + w * 0.30f; by[i] = y[i] + w * 0.48f; } lay(m, w, Look.abgr(DARK, shadow * alpha), 0, true); }
        System.arraycopy(x, 0, bx, 0, m); System.arraycopy(y, 0, by, 0, m);
        lay(m, w, Look.abgr(a, alpha), Look.abgr(b, alpha), false);
    }
    private final float[] lx = new float[2], ly = new float[2];
    public void line(float x0, float y0, float x1, float y1, float w, int a, int b, float alpha, float shadow) { lx[0] = x0; lx[1] = x1; ly[0] = y0; ly[1] = y1; cord(lx, ly, 2, w, a, b, alpha, shadow); }
    public void bead(float x, float y, float r, int c, float alpha, float shadow) {
        ba[0] = 0;
        if (shadow > 0) { bx[0] = x + r * 0.3f; by[0] = y + r * 0.5f; lay(1, r * 2, Look.abgr(DARK, shadow * alpha), 0, true); }
        bx[0] = x; by[0] = y;
        lay(1, r * 2, Look.abgr(c, alpha), Look.abgr(c, alpha), false);
    }
    private void fit(int m) { if (m > bx.length) { bx = new float[m * 2]; by = new float[m * 2]; ba = new float[m * 2]; } }

    private static int colour(int c, int[] team) { return c >= 0 ? c : team[-c - 1]; }

    /** A drawing laid cord by cord right now, in whatever pose it has. */
    public void live(Cords.Drawing q, int[] team, Bend b) {
        float left = b.wound >= 1 ? 1e9f : q.length * b.wound;
        if (b.shadow > 0) lay(q, team, b, left, true, 0);
        if (b.edge > 0) lay(q, team, b, left, false, b.edge);
        lay(q, team, b, left, false, 0);
    }
    public void live(String name, int[] team, Bend b) { live(cords.get(name), team, b); }
    private void lay(Cords.Drawing q, int[] team, Bend b, float left, boolean shade, float edge) {
        float dx = shade ? 3 * b.k : 0, dy = shade ? 4.5f * b.k : 0;
        for (Cords.Cord s : q.cords) {
            if (left <= 0) return;
            int m = s.x.length;
            fit(m + 12);
            int k = 0;
            for (int i = 0; i < m; i++) {
                float px = s.x[i], py = s.y[i], at = s.at[i];
                boolean end = at > left;
                if (end) { float t = (left - s.at[i - 1]) / Math.max(1e-4f, at - s.at[i - 1]); px = s.x[i - 1] + (px - s.x[i - 1]) * t; py = s.y[i - 1] + (py - s.y[i - 1]) * t; at = left; }
                b.put(px, py, at, spot);
                bx[k] = spot[0] + dx; by[k] = spot[1] + dy; ba[k] = at * b.k;
                k++;
                if (end) break;
            }
            // The end that is still to be laid hangs loose.
            if (b.wound < 1 && left < s.length && b.wound > 0 && m > 1) {
                float x0 = bx[k - 1], y0 = by[k - 1];
                for (int i = 1; i <= 9; i++) { float t = i / 9f; bx[k] = x0 + (b.flip ? -1 : 1) * b.k * (t * 34 + (float) Math.sin(b.clock * 9 + t * 5) * 7 * t); by[k] = y0 + b.k * (t * t * 26 + (float) Math.sin(b.clock * 7 + t * 7) * 6 * t); ba[k] = (left + t * 40) * b.k; k++; }
            }
            left -= s.length;
            int one = colour(s.a, team), two = colour(s.b, team);
            if (b.washed > 0) { one = Look.mix(one, b.wash, b.washed); two = Look.mix(two, b.wash, b.washed); }
            if (edge > 0) { one = two = 0xFFF8E6; }
            lay(k, s.w * b.k + edge, shade ? Look.abgr(DARK, b.shadow * b.alpha) : Look.abgr(one, b.alpha), Look.abgr(two, b.alpha), shade);
        }
    }

    // ---- Drawings kept ready ------------------------------------------------------------------------------------------------------------------------------

    private static final int PAGE = 2048;
    private static final class Page { int[] target; int x, y, tall; boolean stale; }
    private static final class Slot { int page; float u0, v0, u1, v1, left, top, right, bottom; }
    private final ArrayList<Page> pages = new ArrayList<Page>();
    private final HashMap<String, Slot> slots = new HashMap<String, Slot>();
    /** Pixels a unit in the pictures. */
    private float fine = 1.6f;
    private final Bend stand = new Bend();

    /** For checks: how many pictures are full of drawings. */
    public int pages() { return pages.size(); }

    private Slot slot(String name, int[] team) {
        String key = team == null ? name : name + team[0];
        Slot s = slots.get(key);
        if (s != null) return s;
        Cords.Drawing q = cords.get(name);
        s = new Slot();
        s.left = q.left - 2; s.top = q.top - 2; s.right = q.right + 6; s.bottom = q.bottom + 8;
        float f = Math.min(fine, (PAGE - 4) / Math.max(s.right - s.left, s.bottom - s.top));
        int pw = (int) Math.ceil((s.right - s.left) * f) + 4, ph = (int) Math.ceil((s.bottom - s.top) * f) + 4;
        Page p = pages.isEmpty() ? null : pages.get(pages.size() - 1);
        if (p != null && p.x + pw > PAGE) { p.x = 0; p.y += p.tall; p.tall = 0; }
        boolean fresh = p == null || p.y + ph > PAGE;
        flush();
        int holdW = screenW, holdH = screenH;
        float k = vk, x = vx, y = vy;
        int pic = picture;
        if (fresh) { p = new Page(); p.target = gl.target(PAGE, PAGE); pages.add(p); }
        gl.into(p.target[0], PAGE, PAGE);
        if (fresh) gl.clear(0, 0, 0, 0);
        screenW = screenH = PAGE; up = false; vk = 1; vx = vy = 0; picture = pages.size() - 1;
        // While painting into a picture its own smaller versions are not looked at.
        boolean stale = p.stale;
        p.stale = false;
        int keep = p.target[1];
        paint(q, team == null ? Look.PLAIN : team, p.x + 2 - s.left * f, p.y + 2 - s.top * f, f);
        ready(0);
        gl.bind(0, blank());
        int m = n;
        n = 0;
        gl.quads(d, m);
        p.stale = true;
        gl.into(-1, 0, 0);
        screenW = holdW; screenH = holdH; up = true; vk = k; vx = x; vy = y; picture = pic;
        s.page = pages.size() - 1;
        s.u0 = (p.x + 2) / (float) PAGE; s.v0 = (p.y + 2) / (float) PAGE; s.u1 = s.u0 + (s.right - s.left) * f / PAGE; s.v1 = s.v0 + (s.bottom - s.top) * f / PAGE;
        p.x += pw; p.tall = Math.max(p.tall, ph);
        slots.put(key, s);
        return s;
    }
    private void paint(Cords.Drawing q, int[] team, float x, float y, float f) { using = 0; live(q, team, stand.at(x + 50 * f, y + 96 * f, f)); }
    private int none = -1;
    private int blank() { if (none < 0) none = gl.texture(1, 1, new byte[4], false); return none; }

    /** A still drawing standing with its feet at x, y; k: the size of a unit. */
    public void still(String name, int[] team, float x, float y, float k, float alpha) { still(name, team, x, y, k, alpha, false, 0, 0); }
    public void still(String name, int[] team, float x, float y, float k, float alpha, boolean flip, int wash, float washed) {
        Slot s = slot(name, team);
        use(0);
        if (picture != s.page) { flush(); picture = s.page; }
        room();
        float f = flip ? -k : k, x0 = x + (s.left - 50) * f, x1 = x + (s.right - 50) * f, y0 = y + (s.top - 96) * k, y1 = y + (s.bottom - 96) * k;
        int one = Look.abgr(0xFFFFFF, alpha), two = Look.abgr(wash, washed);
        corner(x0, y0, s.u0, s.v0, 5, 0, one, two); corner(x1, y0, s.u1, s.v0, 5, 0, one, two); corner(x1, y1, s.u1, s.v1, 5, 0, one, two); corner(x0, y1, s.u0, s.v1, 5, 0, one, two);
    }
    /** A still drawing fitted into a square around x, y. */
    public void sign(String name, int[] team, float x, float y, float size, float alpha, int wash, float washed) {
        Cords.Drawing q = cords.get(name);
        float k = size / Math.max(q.right - q.left, q.bottom - q.top);
        still(name, team, x - ((q.left + q.right) / 2 - 50) * k, y - ((q.top + q.bottom) / 2 - 96) * k, k, alpha, false, wash, washed);
    }

    // ---- Kept lists -------------------------------------------------------------------------------------------------------------------------------------------

    /** Cords that stay the same for many pictures: everything laid between start() and keep() goes to the graphics side. */
    public void start() { flush(); using = 0; }
    public int[] keep(int[] old) {
        int list = gl.keep(old == null ? 0 : old[0], d, n);
        int[] r = {list, n};
        n = 0;
        return r;
    }
    public void kept(int[] list) {
        if (list == null || list[1] == 0) return;
        flush();
        using = 0;
        begin(0);
        gl.kept(list[0], list[1]);
    }

    // ---- The ground ----------------------------------------------------------------------------------------------------------------------------------------------

    /** The whole screen of ground: the view shows tiles of `tile` units; mw, mh the size of the world. */
    public void ground(int tiles, int field, int mw, int mh, float tile, float time, int night, int string, float light, float[] pluck) {
        flush();
        using = 1;
        ready(1);
        gl.setSampler(gTiles, 0); gl.setSampler(gField, 1);
        gl.bind(1, field); gl.bind(0, tiles);
        gl.set4(gMap, mw, mh, 0, tile * vk);
        gl.set4(gTime, time, 0, 0, 1);
        gl.set4(gNight, (night >> 16 & 255) / 255f, (night >> 8 & 255) / 255f, (night & 255) / 255f, light);
        gl.set4(gString, (string >> 16 & 255) / 255f, (string >> 8 & 255) / 255f, (string & 255) / 255f, 0);
        gl.set4(gPluck, pluck[0], pluck[1], pluck[2], pluck[3]);
        float x0 = -vx / vk, y0 = -vy / vk, x1 = (w - vx) / vk, y1 = (h - vy) / vk;
        corner(x0, y0, x0 / tile, y0 / tile, 0, 0, -1, -1); corner(x1, y0, x1 / tile, y0 / tile, 0, 0, -1, -1); corner(x1, y1, x1 / tile, y1 / tile, 0, 0, -1, -1); corner(x0, y1, x0 / tile, y1 / tile, 0, 0, -1, -1);
        int m = n;
        n = 0;
        gl.quads(d, m);
    }

    // ---- Mats and words ------------------------------------------------------------------------------------------------------------------------------------------------

    /** rows of cord around a plain middle; 99 for a mat that is wound all through. */
    public void mat(float x, float y, float mw, float mh, int cordColour, int middle, int rows, float alpha) {
        use(2);
        room();
        float hx = mw / 2, hy = mh / 2, cx = x + hx, cy = y + hy, m = 5;
        int one = Look.abgr(cordColour, alpha), two = middle >> 16 & 255 | middle & 0xFF00 | (middle & 255) << 16 | rows << 24;
        corner(cx - hx - m, cy - hy - m, -hx - m, -hy - m, hx, hy, one, two); corner(cx + hx + m, cy - hy - m, hx + m, -hy - m, hx, hy, one, two);
        corner(cx + hx + m, cy + hy + m, hx + m, hy + m, hx, hy, one, two); corner(cx - hx - m, cy + hy + m, -hx - m, hy + m, hx, hy, one, two);
    }
    public void shade(float x0, float y0, float x1, float y1, int rgb, float alpha) {
        use(4);
        room();
        int c = Look.abgr(rgb, alpha);
        corner(x0, y0, 0, 0, 0, 0, c, c); corner(x1, y0, 0, 0, 0, 0, c, c); corner(x1, y1, 0, 0, 0, 0, c, c); corner(x0, y1, 0, 0, 0, 0, c, c);
    }
    public void letter(int texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int colour) {
        use(3);
        if (sheet != texture) { flush(); sheet = texture; }
        room();
        corner(x0, y0, u0, v0, 0, 0, colour, colour); corner(x1, y0, u1, v0, 0, 0, colour, colour); corner(x1, y1, u1, v1, 0, 0, colour, colour); corner(x0, y1, u0, v1, 0, 0, colour, colour);
    }
}
