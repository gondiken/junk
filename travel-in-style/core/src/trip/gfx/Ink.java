package trip.gfx;

import java.util.ArrayList;
import java.util.List;

/** Draws pictures and letters. Everything is placed in design points: the screen is W wide and H high, at least 1080 by 1800. */
public final class Ink {
    private static final String VERTEX = "#version 300 es\nin vec2 aAt; in vec2 aUv; in vec2 aTurn; in vec4 aOne; in vec4 aTwo; uniform vec4 uSize; out vec2 vUv; out vec2 vHalf; out vec4 vOne; out vec4 vTwo; out vec2 vAt;\n"
        + "void main() { vUv = aUv; vHalf = aTurn; vOne = aOne; vTwo = aTwo; vAt = aAt * uSize.xy; gl_Position = vec4(aAt * uSize.xy * 2.0 - 1.0, 0.0, 1.0); gl_Position.y *= uSize.z; }";
    private static final String HEAD = "#version 300 es\nprecision highp float; in vec2 vUv; in vec4 vOne; in vec4 vTwo; in vec2 vAt; out vec4 o; uniform sampler2D uPic;\n";
    /** Colour times the first tint, then towards the second by its alpha. */
    private static final String PLAIN = HEAD + "void main() { vec4 c = texture(uPic, vUv); c.rgb = mix(c.rgb * vOne.rgb, vTwo.rgb, vTwo.a); float a = c.a * vOne.a; o = vec4(c.rgb * a, a); }";
    /**
     * A strip of tape: vUv runs in pixels from the middle of a box whose half sizes are vTurn; the second colour holds the radius of its corners.
     * All its edges are soft by one pixel. uShine is a light that runs over everything: how far it is, and how strong.
     */
    private static final String TAPE = HEAD.replace("in vec4 vOne;", "in vec2 vHalf; in vec4 vOne;") + "uniform vec4 uShine;\n"
        + "void main() { float r = (vTwo.r * 65280.0 + vTwo.g * 255.0) / 16.0; vec2 q = abs(vUv) - vHalf + r; float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r; float a = clamp(0.5 - d, 0.0, 1.0) * vOne.a;\n"
        + " vec3 c = vOne.rgb; float s = abs(vAt.x + vAt.y * 0.6 - uShine.x); c += (0.25 + 0.75 * c) * uShine.y * smoothstep(0.30, 0.0, s) * vTwo.b; o = vec4(min(c, 1.0) * a, a); }";

    public Gl gl;
    public final Batch b = new Batch();
    private int plain, tape, sizePlain, sizeTape, shine, program, texture;
    public float W = 1080, H = 2340, k = 1;
    private int pw, ph;
    private float flip = -1;
    /** The camera: design points are enlarged by it, then moved. */
    public float zoom = 1, ox, oy;
    /** Turns laid one into the other: the bus tilts, and somebody floats in it. */
    private float spin, sc = 1, ss, stx, sty;
    private final float[] kept = new float[64];
    private int held;
    /** Light running over the tape: where it is (0 to 1.6) and how strong. */
    public float shineAt, shineBy;

    public void start(Gl gl) {
        this.gl = gl;
        plain = make(PLAIN); tape = make(TAPE);
        sizePlain = gl.uniform(plain, "uSize"); sizeTape = gl.uniform(tape, "uSize"); shine = gl.uniform(tape, "uShine");
        program = texture = 0;
    }
    private int make(String f) { int p = gl.program(VERTEX, f); gl.use(p); gl.setSampler(gl.uniform(p, "uPic"), 0); return p; }

    public void size(int w, int h) { pw = w; ph = h; k = Math.min(w / 1080f, h / 1800f); W = w / k; H = h / k; }
    /** For a small picture: its size and how many of its points one design point takes. */
    public void view(int w, int h, float k) { pw = w; ph = h; this.k = k; W = w / k; H = h / k; }
    public int pw() { return pw; }
    public int ph() { return ph; }

    /** The first call for each picture: where to draw. */
    public void into(int frame, float r, float g, float bl) { flush(); held = 0; spin = ss = stx = sty = 0; sc = 1; flip = frame < 0 ? -1 : 1; gl.into(frame, pw, ph); gl.clear(r, g, bl, 1); program = 0; }
    public void flush() { if (b.n > 0) b.draw(gl); }

    private void with(int p, int t) {
        if (p == program && (t == texture || p == tape)) return;
        flush();
        if (p != program) {
            gl.use(p); program = p;
            gl.set4(p == plain ? sizePlain : sizeTape, 1f / pw, 1f / ph, flip, 0);
            if (p == tape) gl.set4(shine, shineAt, shineBy, 0, 0);
        }
        if (p != tape) { gl.bind(0, t); texture = t; }
    }

    public void ink(int hex, float a) { b.ink(hex, a); }
    public void over(int hex, float a) { b.ink2(hex, a); }
    public void clean() { b.ink(0xffffff, 1); b.ink2(0xffffff, 0); }
    /** Turns what follows about a point that then lies at tx, ty; undo ends it. */
    public void turn(float a, float x, float y, float tx, float ty) {
        kept[held] = spin; kept[held + 1] = sc; kept[held + 2] = ss; kept[held + 3] = stx; kept[held + 4] = sty; held += 5;
        float gx = sc * tx - ss * ty + stx, gy = ss * tx + sc * ty + sty;
        spin += a; sc = (float) Math.cos(spin); ss = (float) Math.sin(spin);
        stx = gx - (sc * x - ss * y); sty = gy - (ss * x + sc * y);
    }
    public void turn(float a, float x, float y) { turn(a, x, y, x, y); }
    public void undo() { held -= 5; spin = kept[held]; sc = kept[held + 1]; ss = kept[held + 2]; stx = kept[held + 3]; sty = kept[held + 4]; }

    /** From design points to pixels. */
    private float X(float x, float y) { return ((sc * x - ss * y + stx) * zoom + ox) * k; }
    private float Y(float x, float y) { return ((ss * x + sc * y + sty) * zoom + oy) * k; }
    private void at(float x, float y, float u, float v) { b.corner(X(x, y), Y(x, y), u, v); }

    // ---- Tape -------------------------------------------------------------------------------------------------------------------------------------

    /** 0 keeps the running light off what is drawn. */
    public float gloss = 1;
    private int one, two;
    /** Tape brings its own colour; afterwards the ink that was set before is set again. */
    private void tape(int colour, float a, float r) {
        with(tape, 0);
        one = b.one; two = b.two;
        b.ink(colour, a);
        int q = Math.max(0, Math.min(65535, Math.round(r * 16)));
        b.two = q >> 8 & 255 | (q & 255) << 8 | Math.round(gloss * 255) << 16;
    }
    /** A box of tape: its middle, whole sizes, the radius of its corners, and how it is turned. */
    public void bar(float x, float y, float w, float h, float r, float turn, int colour, float a) {
        if (a <= 0.003f || w <= 0 || h <= 0) return;
        float e = zoom * k, hw = w / 2 * e, hh = h / 2 * e, px = X(x, y), py = Y(x, y), t = turn + spin;
        tape(colour, a, Math.min(r * e, Math.min(hw, hh)));
        b.ca = hw; b.sa = hh;
        float c = t == 0 ? 1 : (float) Math.cos(t), s = t == 0 ? 0 : (float) Math.sin(t), X = hw + 1, Y = hh + 1;
        b.corner(px - c * X + s * Y, py - s * X - c * Y, -X, -Y); b.corner(px + c * X + s * Y, py + s * X - c * Y, X, -Y);
        b.corner(px + c * X - s * Y, py + s * X + c * Y, X, Y); b.corner(px - c * X - s * Y, py - s * X + c * Y, -X, Y);
        b.one = one; b.two = two;
    }
    public void bar(float x, float y, float w, float h, int colour) { bar(x, y, w, h, 3, 0, colour, 1); }
    public void disc(float x, float y, float r, int colour, float a) { bar(x, y, r * 2, r * 2, r, 0, colour, a); }

    /** The line that ribbons follow: x, y, and the way across (longer in a bend, so that bands keep their width). */
    private float[] lx = new float[512], ly = new float[512], nx = new float[512], ny = new float[512], len = new float[512];
    private int ln;
    private boolean ring;
    public void line() { ln = 0; ring = false; }
    public void to(float x, float y) {
        if (ln > 0 && Math.abs(lx[ln - 1] - x) + Math.abs(ly[ln - 1] - y) < 0.01f) return;
        if (ln + 1 >= lx.length) { int m = lx.length * 2; lx = java.util.Arrays.copyOf(lx, m); ly = java.util.Arrays.copyOf(ly, m); nx = new float[m]; ny = new float[m]; len = new float[m]; }
        lx[ln] = x; ly[ln++] = y;
    }
    /** An arc: middle, radius, from one angle to another (0 is right, a quarter turn is down). */
    public void arc(float x, float y, float r, float a0, float a1) {
        int n = Math.max(3, (int) Math.ceil(Math.abs(a1 - a0) * Math.min(7, 1.6f + (float) Math.sqrt(r * zoom * k) * 0.35f)));
        for (int i = 0; i <= n; i++) { float a = a0 + (a1 - a0) * i / n; to(x + r * (float) Math.cos(a), y + r * (float) Math.sin(a)); }
    }
    /** A line through these points with rounded corners. */
    public void bent(float[] p, int n, float r) {
        line();
        to(p[0], p[1]);
        for (int i = 1; i < n - 1; i++) {
            float ax = p[i * 2 - 2] - p[i * 2], ay = p[i * 2 - 1] - p[i * 2 + 1], bx = p[i * 2 + 2] - p[i * 2], by = p[i * 2 + 3] - p[i * 2 + 1], al = (float) Math.hypot(ax, ay), bl = (float) Math.hypot(bx, by);
            if (al < 0.01f || bl < 0.01f) continue;
            ax /= al; ay /= al; bx /= bl; by /= bl;
            float cos = ax * bx + ay * by, half = (float) Math.acos(Math.max(-1, Math.min(1, cos))) / 2, d = Math.min(r / Math.max(0.05f, (float) Math.tan(half)), Math.min(al, bl) * 0.49f);
            if (half > 1.55f) { to(p[i * 2], p[i * 2 + 1]); continue; }
            float x0 = p[i * 2] + ax * d, y0 = p[i * 2 + 1] + ay * d, x2 = p[i * 2] + bx * d, y2 = p[i * 2 + 1] + by * d;
            // A curve close to an arc: a parabola drawn to the corner's own roundness.
            float w = (float) Math.sin(half); int m = 7;
            for (int j = 0; j <= m; j++) { float t = j / (float) m, a = (1 - t) * (1 - t), q = 2 * t * (1 - t) * w, c = t * t, s = a + q + c; to((a * x0 + q * p[i * 2] + c * x2) / s, (a * y0 + q * p[i * 2 + 1] + c * y2) / s); }
        }
        to(p[n * 2 - 2], p[n * 2 - 1]);
        ready();
    }
    public void closed() { ring = true; ready(); }
    public void ready() {
        for (int i = 0; i < ln; i++) {
            int a = i > 0 ? i - 1 : ring ? ln - 2 : 0, c = i < ln - 1 ? i + 1 : ring ? 1 : ln - 1;
            float ux = lx[i] - lx[a], uy = ly[i] - ly[a], vx = lx[c] - lx[i], vy = ly[c] - ly[i], ul = (float) Math.hypot(ux, uy), vl = (float) Math.hypot(vx, vy);
            if (ul < 1e-4f) { ux = vx; uy = vy; ul = vl; } if (vl < 1e-4f) { vx = ux; vy = uy; vl = ul; }
            ux /= ul; uy /= ul; vx /= vl; vy /= vl;
            float mx = -uy - vy, my = ux + vx, q = 2 / Math.max(0.5f, mx * mx + my * my);
            nx[i] = mx * q; ny[i] = my * q;
            len[i] = i < ln - 1 ? (float) Math.hypot(lx[i + 1] - lx[i], ly[i + 1] - ly[i]) : 0;
        }
    }
    /** One band along the line: d to the right of it (as one walks), w wide. */
    public void band(float d, float w, int colour, float a) {
        if (a <= 0.003f || ln < 2) return;
        tape(colour, a, 0);
        float e = zoom * k, hh = w / 2 * e, over = hh + 1, o = over / e;
        b.sa = hh;
        for (int i = 0; i < ln - 1; i++) {
            float x0 = lx[i] + nx[i] * (d - o), y0 = ly[i] + ny[i] * (d - o), x3 = lx[i] + nx[i] * (d + o), y3 = ly[i] + ny[i] * (d + o);
            float x1 = lx[i + 1] + nx[i + 1] * (d - o), y1 = ly[i + 1] + ny[i + 1] * (d - o), x2 = lx[i + 1] + nx[i + 1] * (d + o), y2 = ly[i + 1] + ny[i + 1] * (d + o);
            float L = len[i] * e, u0 = 0, u1 = 0; b.ca = 1e4f;
            boolean first = i == 0 && !ring, last = i == ln - 2 && !ring;
            if (first && last) { b.ca = L / 2; u0 = -L / 2; u1 = L / 2; } else if (first) { b.ca = L; u0 = -L; } else if (last) { b.ca = L; u1 = L; }
            at(x0, y0, u0, -over); at(x1, y1, u1, -over); at(x2, y2, u1, over); at(x3, y3, u0, over);
        }
        b.one = one; b.two = two;
    }
    /** A bundle of bands side by side along the line, middle on it; -1 leaves a gap. thin is what shows between two of them. */
    public void ribbon(int[] colours, float w, float thin, float a) { float t = w * colours.length; for (int i = 0; i < colours.length; i++) if (colours[i] >= 0) band((i + 0.5f) * w - t / 2, w - thin, colours[i], a); }

    /** Any four corners in one colour, without soft edges: the ground under a road. */
    public void patch(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int colour, float a) {
        tape(colour, a, 0); b.ca = b.sa = 1e4f;
        at(x0, y0, 0, 0); at(x1, y1, 0, 0); at(x2, y2, 0, 0); at(x3, y3, 0, 0);
        b.one = one; b.two = two;
    }
    /** Plain colour from edge to edge. */
    public void fill(float x0, float y0, float x1, float y1, int colour, float a) { if (x1 > x0 && y1 > y0 && a > 0.003f) patch(x0, y0, x1, y0, x1, y1, x0, y1, colour, a); }

    // ---- Pictures ---------------------------------------------------------------------------------------------------------------------------------

    /** The whole of a picture painted before, on a box. */
    public void show(int picture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        with(plain, picture);
        at(x0, y0, u0, v0); at(x1, y0, u1, v0); at(x1, y1, u1, v1); at(x0, y1, u0, v1);
    }
    /** A cut-out: ax, ay is the point of its first picture that lies at x, y. flip mirrors it about that point. */
    public void part(Pic p, String n, float x, float y, float ax, float ay, float sx, float sy, float turn) {
        if (!p.ready()) return;
        with(plain, p.texture);
        float[] f = p.part(n);
        float x0 = (f[4] - ax) * sx, y0 = (f[5] - ay) * sy, x1 = x0 + f[2] * sx, y1 = y0 + f[3] * sy;
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        float u0 = f[0] / p.w, v0 = f[1] / p.h, u1 = (f[0] + f[2]) / p.w, v1 = (f[1] + f[3]) / p.h;
        at(x + c * x0 - s * y0, y + s * x0 + c * y0, u0, v0);
        at(x + c * x1 - s * y0, y + s * x1 + c * y0, u1, v0);
        at(x + c * x1 - s * y1, y + s * x1 + c * y1, u1, v1);
        at(x + c * x0 - s * y1, y + s * x0 + c * y1, u0, v1);
    }
    public float alpha() { return (b.one >>> 24) / 255f; }
    private int colour() { return (b.one & 255) << 16 | (b.one >> 8 & 255) << 8 | b.one >> 16 & 255; }
    /** Plain colour in the ink that is set. */
    public void fill(Pic p, float x0, float y0, float x1, float y1) { int o = b.one, t = b.two; fill(x0, y0, x1, y1, colour(), alpha()); b.one = o; b.two = t; }
    /** Paper with strips along its lower edge: "panel" and "say" are pale, "dark" is dark, "red" is for the main button. */
    public void panel(String kind, float x0, float y0, float x1, float y1) {
        int o = b.one, t = b.two; float a = alpha(), w = x1 - x0, h = y1 - y0, x = (x0 + x1) / 2, y = (y0 + y1) / 2, r = Math.min(26, h / 3);
        int face = kind.equals("red") ? 0xf0302f : kind.equals("dark") ? 0x3a3266 : 0xfbf7ea;
        bar(x, y + 5, w + 14, h + 20, r + 6, 0, 0x17132a, a); bar(x, y, w, h, r, 0, face, a);
        if (!kind.equals("say")) for (int i = 0; i < 2; i++) bar(x, y1 - 19 + i * 11, w - 2 * r - i * 4, 8, 2, 0, kind.equals("red") ? i == 0 ? 0xff7a1a : 0xffc21a : kind.equals("dark") ? i == 0 ? 0x4b3f86 : 0x5b4a9a : i == 0 ? 0xffc21a : 0xff7a1a, a);
        b.one = o; b.two = t;
    }
    /** A cut-out with its middle at x, y. A glow is made of rings. */
    public void mid(Pic p, String n, float x, float y, float s, float turn) {
        if (n.equals("glow")) { int o = b.one, t = b.two, c = colour(); float a = alpha(); for (int i = 0; i < 3; i++) disc(x, y, (96 - i * 21) * s, c, a * 0.38f); b.one = o; b.two = t; return; } if (!p.ready()) return; float[] f = p.part(n); part(p, n, x, y, f[6] / 2, f[7] / 2, s, s, turn); }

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
            if (t.charAt(i) != ' ') { float x0 = x + g[4] * s, y0 = y + g[5] * s, x1 = x0 + g[2] * s, y1 = y0 + g[3] * s, u0 = g[0] / fw, v0 = g[1] / fh, u1 = (g[0] + g[2]) / fw, v1 = (g[1] + g[3]) / fh; at(x0, y0, u0, v0); at(x1, y0, u1, v0); at(x1, y1, u1, v1); at(x0, y1, u0, v1); }
            x += g[6] * s;
        }
        clean();
        return shown - t.length();
    }
    public void middle(int face, float size, String t, float x, float y, int colour, float a) { t = quotes(t); text(face, size, t, x - wide(face, size, t) / 2, y, colour, a, 9999); }
}
