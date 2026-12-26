package bone.gfx;

import java.util.HashMap;

/** Tablets of bone, signs and letters on the glass. The glass is always 1000 units wide in the middle; tall is its height. */
public final class Ui {
    public static final int INK = 0x33190F, PALE = 0xF6E9CC, GOLD = 0xFFC04A, RED = 0xB03426;
    private static final String VERTEX = Shaders.HEAD + "in vec2 p; in vec2 t; in vec4 c; in vec2 k; uniform vec4 glass; out vec2 uv; out vec4 col; out vec2 kind; void main(){ uv = t; col = c; kind = k; gl_Position = vec4(p.x * glass.x - 1.0, 1.0 - p.y * glass.y, 0.0, 1.0); }";
    private static final String FRAGMENT = Shaders.HEAD + "in vec2 uv; in vec4 col; in vec2 kind; uniform sampler2D a; uniform sampler2D b; out vec4 o;"
        + "void main(){ if (kind.x > 2.5) { vec2 q = abs(uv) - vec2(1.0 - kind.y); float d = length(max(q, 0.0)) / kind.y; o = vec4(col.rgb, 1.0) * col.a * (1.0 - smoothstep(0.0, 1.0, d)); return; }"
        + "if (kind.x > 1.5) { o = vec4(col.rgb, 1.0) * col.a; return; }"
        + "vec4 s = kind.x > 0.5 ? texture(b, uv) : texture(a, uv, -0.35);"
        // Letters are cut in: a thin light edge below them.
        + "if (kind.y > 0.0) { float e = texture(a, uv - vec2(0.0, kind.y), -0.35).a; vec4 cut = vec4(1.0, 0.95, 0.80, 1.0) * 0.45 * e * col.a; vec4 ink = vec4(col.rgb, 1.0) * s.a * col.a; o = ink + cut * (1.0 - ink.a) * (1.0 - s.a); return; }"
        + "o = vec4(s.rgb * col.rgb, 1.0) * s.a * col.a; }";

    private static final class Bit { float u, v, w, h, step, left, px; }

    private final Gl gl;
    private final int program, glass, sheet, title;
    private float sw, sh;
    private final HashMap<String, Bit> bits = new HashMap<String, Bit>();
    private final Bit[][] letters = new Bit[2][128];
    private float[] v = new float[10 * 6 * 900];
    private int n, buffer = -1;
    private float w, h;
    /** Units to pixels, left edge of the middle column, height in units, room for the camera hole above and the bar below. */
    public float unit = 1, left, tall, top, bottom, wide;
    /** Everything drawn from now on is this visible, and moved down by this much. */
    public float alpha = 1, drop;

    public Ui(Gl gl) {
        this.gl = gl;
        program = gl.program(VERTEX, FRAGMENT, new String[]{"p", "t", "c", "k"});
        glass = gl.uniform(program, "glass");
        int[] z = new int[2];
        byte[] d = Assets.source.picture("signs.png", z);
        sw = z[0];
        sh = z[1];
        sheet = gl.texture(z[0], z[1], 1, d, false, true);
        title = Assets.texture(gl, "title.png", false);
        for (String l : new String(Assets.source.read("signs.txt")).split("\n")) {
            String[] q = l.split(" ");
            Bit b = new Bit();
            b.u = Float.parseFloat(q[1]);
            b.v = Float.parseFloat(q[2]);
            b.w = Float.parseFloat(q[3]);
            b.h = Float.parseFloat(q[4]);
            if (q[0].startsWith("letter.")) {
                b.step = Float.parseFloat(q[5]);
                b.left = Float.parseFloat(q[6]);
                b.px = Float.parseFloat(q[7]);
                letters[q[0].charAt(7) == 'h' ? 0 : 1][q[0].charAt(9)] = b;
            } else bits.put(q[0], b);
        }
    }

    public void size(float w, float h, float top, float bottom) {
        this.w = w;
        this.h = h;
        unit = Math.min(w, h * 0.60f) / 1000;
        left = (w / unit - 1000) / 2;
        wide = w / unit;
        tall = h / unit;
        this.top = top / unit;
        this.bottom = bottom / unit;
    }

    public float ux(float px) { return px / unit - left; }
    public float uy(float py) { return py / unit; }

    private void corner(float x, float y, float s, float t, int rgb, float a, float kind, float extra) {
        if (n + 10 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        float[] q = v;
        int i = n;
        q[i] = (x + left) * unit;
        q[i + 1] = (y + drop) * unit;
        q[i + 2] = s;
        q[i + 3] = t;
        q[i + 4] = (rgb >> 16 & 255) / 255f;
        q[i + 5] = (rgb >> 8 & 255) / 255f;
        q[i + 6] = (rgb & 255) / 255f;
        q[i + 7] = a * alpha;
        q[i + 8] = kind;
        q[i + 9] = extra;
        n += 10;
    }

    private void quad(float x, float y, float w, float h, float u0, float v0, float u1, float v1, int rgb, float a, float kind, float extra) {
        if (a * alpha < 0.004f) return;
        corner(x, y, u0, v0, rgb, a, kind, extra);
        corner(x + w, y, u1, v0, rgb, a, kind, extra);
        corner(x, y + h, u0, v1, rgb, a, kind, extra);
        corner(x, y + h, u0, v1, rgb, a, kind, extra);
        corner(x + w, y, u1, v0, rgb, a, kind, extra);
        corner(x + w, y + h, u1, v1, rgb, a, kind, extra);
    }

    public void shade(float a) { quad(-left, -drop, wide, tall, 0, 0, 0, 0, 0x0A1216, a, 2, 0); }

    /** A soft dark patch, to make words stand out from the ice. */
    public void soft(float x, float y, float w, float h, int rgb, float a) { quad(x, y, w, h, -1, -1, 1, 1, rgb, a, 3, 0.95f); }

    public void fill(float x, float y, float w, float h, int rgb, float a) { quad(x, y, w, h, 0, 0, 0, 0, rgb, a, 2, 0); }

    /** A tablet of any size: its corners keep their shape. */
    public void tablet(String kind, float x, float y, float w, float h, float a) {
        Bit b = bits.get("tablet." + kind);
        quad(x - 10, y + 6, w + 20, h + 22, -1, -1, 1, 1, 0x05090B, 0.45f * a, 3, Math.min(0.9f, 60 / Math.min(w, h)));
        float e = Math.min(50, Math.min(w, h) * 0.42f), s = 50;
        float[] px = {x, x + e, x + w - e, x + w}, py = {y, y + e, y + h - e, y + h}, pu = {b.u, b.u + s, b.u + b.w - s, b.u + b.w}, pv = {b.v, b.v + s, b.v + b.h - s, b.v + b.h};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++)
            quad(px[i], py[j], px[i + 1] - px[i], py[j + 1] - py[j], (pu[i] + 0.5f) / sw, (pv[j] + 0.5f) / sh, (pu[i + 1] - 0.5f) / sw, (pv[j + 1] - 0.5f) / sh, 0xFFFFFF, a, 0, 0);
    }

    public void token(String kind, float x, float y, float r, float a) {
        quad(x - r * 1.1f, y - r * 1.0f, r * 2.2f, r * 2.25f, -1, -1, 1, 1, 0x05090B, 0.45f * a, 3, 0.95f);
        bit("token." + kind, x, y, r, r, 0xFFFFFF, a, 0);
    }

    public void sign(String name, float x, float y, float r, int rgb, float a) { bit("sign." + name, x, y, r, r, rgb, a, rgb == INK ? 2.2f / sh : 0); }

    private void bit(String name, float x, float y, float rx, float ry, int rgb, float a, float extra) {
        Bit b = bits.get(name);
        if (b == null) throw new RuntimeException("No sign " + name);
        quad(x - rx, y - ry, rx * 2, ry * 2, b.u / sw, b.v / sh, (b.u + b.w) / sw, (b.v + b.h) / sh, rgb, a, 0, extra);
    }

    public void title(float x, float y, float w, float a) { quad(x - w / 2, y, w, w * 0.625f, 0, 0, 1, 1, 0xA02E1C, a, 1, 0); }

    /** Digits of the heading letters are old-fashioned and hard to read, so numbers always use the plain print. */
    private Bit letter(boolean head, char c) {
        if (c >= 128) c = '?';
        return letters[head && !(c >= '0' && c <= '9') ? 0 : 1][c];
    }

    public float width(boolean head, String s, float size) {
        float x = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ') { x += size * 0.26f; continue; }
            Bit b = letter(head, c);
            if (b != null) x += b.step * size / b.px;
        }
        return x;
    }

    /** One line of letters; y is the middle of the line. align: 0 from x on, 1 round x, 2 up to x. */
    public void text(boolean head, String s, float x, float y, float size, int align, int rgb, float a) {
        float l = width(head, s, size);
        if (align > 0) x -= align == 1 ? l / 2 : l;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ') { x += size * 0.26f; continue; }
            Bit b = letter(head, c);
            if (b == null) continue;
            float k = size / b.px;
            quad(x - b.left * k, y - size * (b.px > 80 ? 0.66f : 0.60f), b.w * k, b.h * k, b.u / sw, b.v / sh, (b.u + b.w) / sw, (b.v + b.h) / sh, rgb, a, 0, rgb == INK ? 1.6f / sh : 0);
            x += b.step * k;
        }
    }

    /** The same, made smaller if it would be wider than room. */
    public void fit(boolean head, String s, float x, float y, float size, float room, int align, int rgb, float a) {
        float l = width(head, s, size);
        text(head, s, x, y, l > room ? size * room / l : size, align, rgb, a);
    }

    /** Words broken into lines no wider than room; answers how many lines. With a = 0 it only counts. */
    public int lines(boolean head, String s, float x, float y, float size, float room, int align, int rgb, float a) {
        int k = 0;
        String line = "";
        for (String q : s.split(" ")) {
            String t = line.isEmpty() ? q : line + " " + q;
            if (width(head, t, size) > room && !line.isEmpty()) {
                if (a > 0) text(head, line, x, y + k * size * 1.12f, size, align, rgb, a);
                k++;
                line = q;
            } else line = t;
        }
        if (a > 0) text(head, line, x, y + k * size * 1.12f, size, align, rgb, a);
        return k + 1;
    }

    public void draw() {
        if (n == 0) return;
        gl.use(program);
        gl.set4(glass, 2 / w, 2 / h, 0, 0);
        gl.bindTexture(0, sheet, false);
        gl.sampler(gl.uniform(program, "a"), 0);
        gl.bindTexture(1, title, false);
        gl.sampler(gl.uniform(program, "b"), 1);
        if (buffer < 0) buffer = gl.buffer(v, n, true); else gl.update(buffer, v, n);
        gl.bind(buffer, 0, new int[]{2, 2, 4, 2}, false);
        gl.unbind(4);
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.ALPHA);
        gl.triangles(0, n / 10);
        gl.blend(Gl.OFF);
        gl.unbind(0);
        n = 0;
    }
}
