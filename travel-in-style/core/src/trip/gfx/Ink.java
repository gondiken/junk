package trip.gfx;

import java.util.ArrayList;
import java.util.List;

/** Draws pictures and letters. Everything is placed in design points: the screen is W wide and H high, at least 1080 by 1800. */
public final class Ink {
    private static final String VERTEX = "#version 300 es\nin vec2 aAt; in vec2 aUv; in vec2 aTurn; in vec4 aOne; in vec4 aTwo; uniform vec4 uSize; out vec2 vUv; out vec4 vOne; out vec4 vTwo; out vec2 vAt;\n"
        + "void main() { vUv = aUv; vOne = aOne; vTwo = aTwo; vAt = aAt * uSize.xy; gl_Position = vec4(aAt * uSize.xy * 2.0 - 1.0, 0.0, 1.0); gl_Position.y *= uSize.z; }";
    private static final String HEAD = "#version 300 es\nprecision highp float; in vec2 vUv; in vec4 vOne; in vec4 vTwo; in vec2 vAt; out vec4 o; uniform sampler2D uPic;\n";
    /** Colour times the first tint, then towards the second by its alpha. */
    private static final String PLAIN = HEAD + "void main() { vec4 c = texture(uPic, vUv); c.rgb = mix(c.rgb * vOne.rgb, vTwo.rgb, vTwo.a); float a = c.a * vOne.a; o = vec4(c.rgb * a, a); }";
    /**
     * The land. Each of six families of colour can be washed out; what is left is a drawing in dusk blue and cream. uA and uB say how much
     * of red, orange, yellow, green, blue and violet is there.
     */
    private static final String LAND = HEAD + "uniform vec4 uA; uniform vec4 uB;\n"
        + "float near(float h, float at, float w) { float d = abs(h - at); d = min(d, 6.0 - d); return max(0.0, 1.0 - d / w); }\n"
        + "void main() { vec4 c = texture(uPic, vUv); float l = dot(c.rgb, vec3(0.30, 0.55, 0.15)); float mx = max(c.r, max(c.g, c.b)), mn = min(c.r, min(c.g, c.b)), d = mx - mn + 1e-4;\n"
        + " float h = mx == c.r ? (c.g - c.b) / d : mx == c.g ? 2.0 + (c.b - c.r) / d : 4.0 + (c.r - c.g) / d; if (h < 0.0) h += 6.0;\n"
        + " float r = near(h, 0.0, 0.55) + near(h, 5.6, 0.5), g = near(h, 0.55, 0.5), y = near(h, 1.05, 0.7), n = near(h, 2.1, 0.95), b = near(h, 3.45, 0.95), v = near(h, 4.6, 0.95), s = r + g + y + n + b + v + 1e-4;\n"
        + " float k = (r * uA.x + g * uA.y + y * uA.z + n * uA.w + b * uB.x + v * uB.y) / s;\n"
        + " vec3 dusk = mix(vec3(0.17, 0.19, 0.33), vec3(0.52, 0.55, 0.64), smoothstep(0.0, 0.55, l)); dusk = mix(dusk, vec3(0.97, 0.93, 0.86), smoothstep(0.45, 1.0, l));\n"
        + " c.rgb = mix(c.rgb, c.rgb * mat3(0.45, 0.95, 0.10, 0.18, 0.62, 0.0, 0.05, 0.12, 0.45), clamp(n / s, 0.0, 1.0) * uB.z);\n"
        + " vec3 q = mix(dusk, c.rgb, clamp(k, 0.0, 1.0)); q = mix(q * vOne.rgb, vTwo.rgb, vTwo.a); float a = c.a * vOne.a; o = vec4(q * a, a); }";
    /** One picture brushed over what is there: uT runs from 0 to 1. */
    private static final String WIPE = HEAD + "uniform sampler2D uTwo; uniform vec4 uT;\n"
        + "void main() { vec4 c = texture(uPic, vUv); float s = texture(uTwo, vec2(vAt.x * 1.1, vAt.y * 3.0)).a * 5.5; float t = (uT.x * 1.7 - (1.0 - vAt.x) - 0.12) * 3.0 + (s - 0.35); o = vec4(c.rgb, 1.0) * smoothstep(0.0, 0.25, t); }";

    public Gl gl;
    public final Batch b = new Batch();
    private int plain, land, wipe, landA, landB, wipeT, sizePlain, sizeLand, sizeWipe, program, texture;
    public float W = 1080, H = 2340, k = 1;
    private int pw, ph;
    private float flip = -1;
    private int frame = -1;
    /** The camera: design points are enlarged by it, then moved. */
    public float zoom = 1, ox, oy;
    public final float[] wash = {1, 1, 1, 1, 1, 1};
    /** 1 turns the greens of the land to rust and gold. */
    public float autumn;

    public void start(Gl gl) {
        this.gl = gl;
        plain = make(PLAIN); land = make(LAND); wipe = make(WIPE);
        sizePlain = gl.uniform(plain, "uSize"); sizeLand = gl.uniform(land, "uSize"); sizeWipe = gl.uniform(wipe, "uSize");
        landA = gl.uniform(land, "uA"); landB = gl.uniform(land, "uB"); wipeT = gl.uniform(wipe, "uT");
        gl.setSampler(gl.uniform(wipe, "uTwo"), 1);
        program = texture = 0;
    }
    private int make(String f) { int p = gl.program(VERTEX, f); gl.use(p); gl.setSampler(gl.uniform(p, "uPic"), 0); return p; }

    public void size(int w, int h) { pw = w; ph = h; k = Math.min(w / 1080f, h / 1800f); W = w / k; H = h / k; }
    public int pw() { return pw; }
    public int ph() { return ph; }

    /** The first call for each picture: where to draw. */
    public void into(int frame, float r, float g, float bl) { flush(); this.frame = frame; flip = frame < 0 ? -1 : 1; gl.into(frame, pw, ph); gl.clear(r, g, bl, 1); program = 0; }
    public void flush() { if (b.n > 0) b.draw(gl); }

    private void with(int p, int t) {
        if (p == program && t == texture) return;
        flush();
        if (p != program) {
            gl.use(p); program = p;
            int s = p == plain ? sizePlain : p == land ? sizeLand : sizeWipe;
            gl.set4(s, 1f / pw, 1f / ph, flip, 0);
            if (p == land) { gl.set4(landA, wash[0], wash[1], wash[2], wash[3]); gl.set4(landB, wash[4], wash[5], autumn, 0); }
        }
        gl.bind(0, t); texture = t;
    }

    /** Another season from here on. */
    public void again(float season) { autumn = season; program = 0; }
    public void ink(int hex, float a) { b.ink(hex, a); }
    public void over(int hex, float a) { b.ink2(hex, a); }
    public void clean() { b.ink(0xffffff, 1); b.ink2(0xffffff, 0); }

    private float X(float x) { return (x * zoom + ox) * k; }
    private float Y(float y) { return (y * zoom + oy) * k; }

    /** The whole picture, or a window of it, on a box. */
    public void box(Pic p, boolean wash, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        if (!p.ready()) return;
        with(wash ? land : plain, p.texture);
        b.box(X(x0), Y(y0), X(x1), Y(y1), u0, v0, u1, v1);
    }
    /** Each corner with its own cover, for what is rubbed away. */
    public void cell(Pic p, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float a00, float a10, float a11, float a01) {
        with(plain, p.texture);
        b.ink(0xffffff, a00); b.corner(X(x0), Y(y0), u0, v0); b.ink(0xffffff, a10); b.corner(X(x1), Y(y0), u1, v0);
        b.ink(0xffffff, a11); b.corner(X(x1), Y(y1), u1, v1); b.ink(0xffffff, a01); b.corner(X(x0), Y(y1), u0, v1); b.ink(0xffffff, 1);
    }

    /** A cut-out: ax, ay is the point of its first picture that lies at x, y. flip mirrors it about that point. */
    public void part(Pic p, String n, float x, float y, float ax, float ay, float sx, float sy, float turn) {
        if (!p.ready()) return;
        with(plain, p.texture);
        float[] f = p.part(n);
        float x0 = (f[4] - ax) * sx, y0 = (f[5] - ay) * sy, x1 = x0 + f[2] * sx, y1 = y0 + f[3] * sy;
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        float u0 = f[0] / p.w, v0 = f[1] / p.h, u1 = (f[0] + f[2]) / p.w, v1 = (f[1] + f[3]) / p.h;
        b.corner(X(x + c * x0 - s * y0), Y(y + s * x0 + c * y0), u0, v0);
        b.corner(X(x + c * x1 - s * y0), Y(y + s * x1 + c * y0), u1, v0);
        b.corner(X(x + c * x1 - s * y1), Y(y + s * x1 + c * y1), u1, v1);
        b.corner(X(x + c * x0 - s * y1), Y(y + s * x0 + c * y1), u0, v1);
    }
    /** Plain colour from edge to edge. */
    public void fill(Pic p, float x0, float y0, float x1, float y1) {
        if (!p.ready() || x1 <= x0 || y1 <= y0) return;
        float[] f = p.part("square");
        float u = (f[0] + f[2] / 2) / p.w, v = (f[1] + f[3] / 2) / p.h;
        with(plain, p.texture);
        b.box(X(x0), Y(y0), X(x1), Y(y1), u, v, u, v);
    }
    /** A cut-out with its middle at x, y. */
    public void mid(Pic p, String n, float x, float y, float s, float turn) { if (!p.ready()) return; float[] f = p.part(n); part(p, n, x, y, f[6] / 2, f[7] / 2, s, s, turn); }

    /** A panel whose edges keep their size. */
    public void panel(Pic p, String n, float x0, float y0, float x1, float y1) {
        if (!p.ready()) return;
        with(plain, p.texture);
        float[] f = p.part(n);
        float e = 62, m = Math.min(1, Math.min((x1 - x0) / 2, (y1 - y0) / 2) / e) * e;
        float[] px = {x0 - 10, x0 - 10 + m, x1 + 12 - m, x1 + 12}, py = {y0 - 10, y0 - 10 + m, y1 + 14 - m, y1 + 14}, u = {f[0], f[0] + e, f[0] + f[2] - e, f[0] + f[2]}, v = {f[1], f[1] + e, f[1] + f[3] - e, f[1] + f[3]};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) b.box(X(px[i]), Y(py[j]), X(px[i + 1]), Y(py[j + 1]), u[i] / p.w, v[j] / p.h, u[i + 1] / p.w, v[j + 1] / p.h);
    }

    /** Brushes a finished picture over the screen. */
    public void wipe(int picture, Pic streak, float t) {
        flush();
        gl.bind(1, streak.texture);
        program = 0; with(wipe, picture);
        gl.set4(wipeT, t, 0, 0, 0);
        b.box(0, 0, pw, ph, 0, 0, 1, 1);
        flush();
    }

    // ---- Letters --------------------------------------------------------------------------------------------------------------------------------

    public static final int TEXT = 0, BOLD = 1, TITLE = 2;
    private static final float[] MADE = {58, 58, 76};
    private final float[][][] glyph = new float[3][][];
    private int font;
    public void font(byte[] rgba, int w, int h, String list) {
        for (int i = 3; i < rgba.length; i += 4) { rgba[i] = rgba[i - 3]; rgba[i - 3] = rgba[i - 2] = rgba[i - 1] = -1; }
        font = gl.texture(w, h, rgba, true);
        for (int i = 0; i < 3; i++) glyph[i] = new float[8300][];
        for (String l : list.split("\n")) {
            String[] q = l.trim().split(" ");
            if (q.length < 9) continue;
            float[] g = new float[7];
            for (int i = 0; i < 7; i++) g[i] = Float.parseFloat(q[i + 2]);
            glyph[Integer.parseInt(q[0])][Integer.parseInt(q[1])] = g;
        }
        fw = w; fh = h;
    }
    private float fw, fh;
    private float[] glyph(int face, char c) {
        if (c == '\'') c = '\u2019';
        float[] g = c < 8300 ? glyph[face][c] : null;
        return g == null ? glyph[face]['?'] : g;
    }
    public float wide(int face, float size, String t) { float w = 0; for (int i = 0; i < t.length(); i++) w += glyph(face, t.charAt(i))[6]; return w * size / MADE[face]; }
    /** Straight quotes become curly ones. */
    public static String quotes(String t) {
        StringBuilder o = new StringBuilder();
        for (int i = 0; i < t.length(); i++) { char c = t.charAt(i); o.append(c == '"' ? (i == 0 || " (".indexOf(t.charAt(i - 1)) >= 0 ? '\u201c' : '\u201d') : c); }
        return o.toString();
    }
    public List<String> wrap(int face, float size, String t, float w) {
        List<String> o = new ArrayList<String>();
        String l = "";
        for (String q : quotes(t).split(" ")) {
            String m = l.isEmpty() ? q : l + " " + q;
            if (wide(face, size, m) > w && !l.isEmpty()) { o.add(l); l = q; } else l = m;
        }
        o.add(l);
        // Two lines of about the same length read better than a full one and a crumb.
        if (o.size() == 2 && wide(face, size, o.get(1)) < w * 0.3f) {
            String a = o.get(0); int c = a.lastIndexOf(' ');
            while (c > 0 && wide(face, size, a.substring(c + 1) + " " + o.get(1)) < wide(face, size, a.substring(0, c))) { o.set(1, a.substring(c + 1) + " " + o.get(1)); a = a.substring(0, c); o.set(0, a); c = a.lastIndexOf(' '); }
        }
        return o;
    }
    /** Writes on the line y; shown says how many letters are there already. */
    public int text(int face, float size, String t, float x, float y, int colour, float a, int shown) {
        with(plain, font);
        b.ink(colour, a); b.ink2(0xffffff, 0);
        float s = size / MADE[face];
        for (int i = 0; i < t.length() && i < shown; i++) {
            float[] g = glyph(face, t.charAt(i));
            if (t.charAt(i) != ' ') b.box(X(x + g[4] * s), Y(y + g[5] * s), X(x + (g[4] + g[2]) * s), Y(y + (g[5] + g[3]) * s), g[0] / fw, g[1] / fh, (g[0] + g[2]) / fw, (g[1] + g[3]) / fh);
            x += g[6] * s;
        }
        clean();
        return shown - t.length();
    }
    public void middle(int face, float size, String t, float x, float y, int colour, float a) { t = quotes(t); text(face, size, t, x - wide(face, size, t) / 2, y, colour, a, 9999); }
}
