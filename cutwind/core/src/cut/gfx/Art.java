package cut.gfx;

import java.util.HashMap;

/**
 * Cuts shapes out of marbled paper. A cut (cuts.png) says where paper is, how the light falls on it and where it is bare white; the
 * colour comes from a sheet of marbled paper laid under it. Everything on screen but the sky is made this way.
 */
public final class Art {
    /** One cut in the picture of cuts. */
    public static final class Cut {
        public float u, v, du, dv, w, h, ax, ay;
        public int sheet;
    }

    /** Where a paper lies: which picture, which cell of it, and how many cells there are across. */
    public static final class Paper {
        public int texture, cell, across;
        /** Sheet widths for each unit of the cut's size; larger shows more of the pattern. */
        public float dense = 1;
        /** Lay the whole sheet over the cut, once. */
        public boolean whole;
        public Paper(int texture, int cell, int across) { this.texture = texture; this.cell = cell; this.across = across; }
    }

    private static final String V = "#version 300 es\nin vec2 aAt, aUv, aTurn; in vec4 aOne, aTwo; uniform vec4 uView; out vec2 vUv, vPaper; out vec4 vOne; flat out vec4 vTwo;\n"
        + "void main() { vUv = aUv; vPaper = aTurn; vOne = aOne; vTwo = aTwo; gl_Position = vec4(aAt * uView.xy + uView.zw, 0., 1.); }";
    private static final String F = "#version 300 es\nprecision highp float; in vec2 vUv, vPaper; in vec4 vOne; flat in vec4 vTwo; out vec4 o; uniform sampler2D uCut, uPaper; uniform vec4 uAir;\n"
        + "void main() { float m = floor(vTwo.a * 255. + .5);\n"
        + " if (m > 254.) { float a = texture(uCut, vUv, 2.6).a; o = vec4(vOne.rgb * vOne.a * a, vOne.a * a); return; }\n"
        + " vec4 c = texture(uCut, vUv); if (c.a < .004) discard;\n"
        + " float n = m < 16. ? 4. : m < 32. ? 2. : 1., i = mod(m, 16.); vec2 cell = vec2(mod(i, n), floor(i / n));\n"
        + " vec2 g1 = dFdx(vPaper) / n, g2 = dFdy(vPaper) / n; vec3 p = textureGrad(uPaper, (cell + clamp(1. - abs(mod(vPaper, 2.) - 1.), .004, .996)) / n, g1, g2).rgb;\n"
        + " float l = dot(p, vec3(.3, .55, .15)); vec3 k = mix(p * vOne.rgb, vTwo.rgb * (.78 + .5 * l), c.b);\n"
        + " k = mix(k, vec3(.975, .945, .875), c.g) * c.r * 2. * uAir.rgb; float a = c.a * vOne.a; o = vec4(k * a, a); }";

    private final Gl gl;
    private final int program, view, air;
    private int cuts;
    private final HashMap<String, Cut> all = new HashMap<String, Cut>();
    private int[] data = new int[8 * 4 * 1200];
    private int n, paper, sheet;
    /** Units to screen: x * sx + ox. */
    private float sx, sy, ox, oy;
    /** The light of the place, on all paper. */
    public float airR = 1, airG = 1, airB = 1;

    public Art(Gl gl) {
        this.gl = gl;
        program = gl.program(V, F);
        view = gl.uniform(program, "uView");
        air = gl.uniform(program, "uAir");
        gl.use(program);
        gl.setSampler(gl.uniform(program, "uCut"), 0);
        gl.setSampler(gl.uniform(program, "uPaper"), 1);
    }

    /** Takes the picture of cuts and its table. */
    public void cuts(int texture, int w, int h, String table) {
        cuts = texture;
        for (String line : table.split("\n")) {
            String[] f = line.trim().split(" ");
            if (f.length < 7) continue;
            all.put(f[0], cut(texture, Float.parseFloat(f[1]) / w, Float.parseFloat(f[2]) / h, Float.parseFloat(f[3]), Float.parseFloat(f[4]), w, h, Float.parseFloat(f[5]), Float.parseFloat(f[6])));
        }
    }

    public static Cut cut(int texture, float u, float v, float w, float h, float tw, float th, float ax, float ay) {
        Cut c = new Cut();
        c.sheet = texture; c.u = u; c.v = v; c.w = w; c.h = h; c.du = w / tw; c.dv = h / th; c.ax = ax; c.ay = ay;
        return c;
    }

    public Cut get(String name) {
        Cut c = all.get(name);
        if (c == null) throw new RuntimeException("No cut " + name);
        return c;
    }

    public void view(float sx, float sy, float ox, float oy) {
        flush();
        this.sx = sx; this.sy = sy; this.ox = ox; this.oy = oy;
    }

    private void need(int sheet, int paper) {
        if (n > 0 && (sheet != this.sheet || paper != this.paper)) flush();
        this.sheet = sheet;
        this.paper = paper;
        if ((n + 4) * 8 > data.length) {
            int[] d = new int[data.length * 2];
            System.arraycopy(data, 0, d, 0, n * 8);
            data = d;
        }
    }

    private int one, two;

    static int abgr(int rgb, float a) {
        return (int) (Math.max(0, Math.min(1, a)) * 255 + 0.5f) << 24 | (rgb & 255) << 16 | rgb & 0xff00 | rgb >> 16 & 255;
    }

    private void corner(float x, float y, float u, float v, float pu, float pv) {
        int o = n++ * 8;
        data[o] = Float.floatToRawIntBits(x);
        data[o + 1] = Float.floatToRawIntBits(y);
        data[o + 2] = Float.floatToRawIntBits(u);
        data[o + 3] = Float.floatToRawIntBits(v);
        data[o + 4] = Float.floatToRawIntBits(pu);
        data[o + 5] = Float.floatToRawIntBits(pv);
        data[o + 6] = one;
        data[o + 7] = two;
    }

    private void colours(Paper p, int tint, int accent, float alpha) {
        one = abgr(tint, alpha);
        two = abgr(accent, 0) | (p.cell + (p.across == 4 ? 0 : p.across == 2 ? 16 : 32)) << 24;
    }

    /** Lays a cut at x, y (its own middle point), size units for each 100 dots of it, turned by a, mirrored if flip is -1. */
    public void lay(Cut c, Paper p, float x, float y, float size, float a, float flip, int tint, int accent, float alpha) {
        need(c.sheet, p.texture);
        colours(p, tint, accent, alpha);
        box(c, x, y, size, a, flip, p.dense, 1, p.whole);
    }

    public void lay(Cut c, Paper p, float x, float y, float size, float a) { lay(c, p, x, y, size, a, 1, 0xffffff, 0xf0d9a8, 1); }

    /** The soft shadow of a cut. */
    public void shade(Cut c, float x, float y, float size, float a, float flip, int colour, float alpha) {
        need(c.sheet, paper);
        one = abgr(colour, alpha);
        two = 255 << 24;
        box(c, x, y, size, a, flip, 1, 1, false);
    }

    /** A big sheet, squeezed sideways to thin of its width; its shadow if p is null. */
    public void tilt(Cut c, Paper p, float x, float y, float size, float a, float thin, int tint, int accent) {
        need(c.sheet, p == null ? paper : p.texture);
        if (p == null) { one = abgr(tint, 0.35f); two = 255 << 24; } else colours(p, tint, accent, 1);
        box(c, x, y, size, a, 1, p == null ? 1 : p.dense, thin, p != null && p.whole);
    }

    /** A cut stretched to half and tall to each side of x, y; its shadow if p is null. */
    public void stretch(Cut c, Paper p, float x, float y, float half, float tall, int tint, float alpha) {
        need(c.sheet, p == null ? paper : p.texture);
        if (p == null) { one = abgr(tint, alpha); two = 255 << 24; } else colours(p, tint, tint, alpha);
        float pu = half * 0.35f, pv = tall * 0.35f;
        corner(x - half, y + tall, c.u, c.v, 0, 0);
        corner(x + half, y + tall, c.u + c.du, c.v, pu, 0);
        corner(x + half, y - tall, c.u + c.du, c.v + c.dv, pu, pv);
        corner(x - half, y - tall, c.u, c.v + c.dv, 0, pv);
    }

    private void box(Cut c, float x, float y, float size, float a, float flip, float dense, float thin, boolean whole) {
        float s = size / 100, ca = (float) Math.cos(a) * s, sa = (float) Math.sin(a) * s;
        flip *= thin;
        float l = -c.ax * c.w * flip, r = (1 - c.ax) * c.w * flip, t = c.ay * c.h, b = -(1 - c.ay) * c.h;
        float q = dense / 512, pu = c.w * q, pv = c.h * q, e = c.u * 7, f = c.v * 7;
        if (whole) { pu = pv = 0.998f; e = f = 0.001f; }
        corner(x + l * ca - t * sa, y + l * sa + t * ca, c.u, c.v, e, f);
        corner(x + r * ca - t * sa, y + r * sa + t * ca, c.u + c.du, c.v, e + pu, f);
        corner(x + r * ca - b * sa, y + r * sa + b * ca, c.u + c.du, c.v + c.dv, e + pu, f + pv);
        corner(x + l * ca - b * sa, y + l * sa + b * ca, c.u, c.v + c.dv, e, f + pv);
    }

    /** A cut bent over a net of (m + 1) x (m + 1) points, given row by row from its upper left. Shadow if p is null. */
    public void bent(Cut c, Paper p, float[] px, float[] py, int m, int tint, int accent, float alpha) {
        need(c.sheet, p == null ? paper : p.texture);
        if (p == null) { one = abgr(tint, alpha); two = 255 << 24; } else colours(p, tint, accent, alpha);
        float q = p == null ? 0 : p.dense / 512;
        for (int j = 0; j < m; j++) for (int i = 0; i < m; i++) {
            need(sheet, paper);
            for (int k = 0; k < 4; k++) {
                int ii = i + (k == 1 || k == 2 ? 1 : 0), jj = j + (k > 1 ? 1 : 0), o = jj * (m + 1) + ii;
                float fu = ii / (float) m, fv = jj / (float) m;
                corner(px[o], py[o], c.u + c.du * fu, c.v + c.dv * fv, fu * c.w * q, fv * c.h * q);
            }
        }
    }

    /** One stretch of line from point to point, width wide, showing the twist from s to t (in lengths of the picture). */
    public void strand(Cut c, Paper p, float x1, float y1, float nx1, float ny1, float x2, float y2, float nx2, float ny2, float s, float t, int tint, float alpha) {
        need(c.sheet, p.texture);
        colours(p, tint, tint, alpha);
        float f = (float) Math.floor(s);
        s -= f; t = Math.min(1, t - f);
        corner(x1 + nx1, y1 + ny1, c.u + c.du * s, c.v, 0.3f, 0.3f);
        corner(x2 + nx2, y2 + ny2, c.u + c.du * t, c.v, 0.3f, 0.3f);
        corner(x2 - nx2, y2 - ny2, c.u + c.du * t, c.v + c.dv, 0.3f, 0.3f);
        corner(x1 - nx1, y1 - ny1, c.u + c.du * s, c.v + c.dv, 0.3f, 0.3f);
    }

    public void flush() {
        if (n == 0) return;
        gl.use(program);
        gl.set4(view, sx, sy, ox, oy);
        gl.set4(air, airR, airG, airB, 1);
        gl.bind(1, paper);
        gl.bind(0, sheet);
        gl.quads(data, n);
        n = 0;
    }
}
