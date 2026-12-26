package rule.gfx;

/** Turns knots into wool: draws cloths, plain words and the floor they lie on. */
public final class Loom {
    private static final String V = "#version 300 es\nprecision highp float;\nin vec2 aAt; in vec2 aUv; in vec2 aTurn; in vec4 aOne; in vec4 aTwo;\n"
        + "uniform vec4 uScreen; out vec2 vUv; out vec4 vOne; out vec2 vAt; out vec4 vTwo;\n"
        + "void main() { vUv = aUv; vOne = aOne; vTwo = aTwo; vAt = aAt; gl_Position = vec4(aAt.x * uScreen.x - 1.0, 1.0 - aAt.y * uScreen.y, 0.0, 1.0); }";
    private static final String HEAD = "#version 300 es\nprecision highp float; precision highp int; precision highp sampler2D;\nin vec2 vUv; in vec4 vOne; in vec2 vAt; in vec4 vTwo; out vec4 o;\n"
        + "float hash(ivec2 p) { uint n = uint(p.x * 374761 + p.y * 668265); n = (n ^ (n >> 13)) * 1274126177u; return float((n ^ (n >> 16)) & 65535u) / 65535.0; }\n"
        + "float noise(vec2 p) { ivec2 i = ivec2(floor(p)); vec2 f = fract(p); f = f * f * (3.0 - 2.0 * f);\n"
        + " return mix(mix(hash(i), hash(i + ivec2(1, 0)), f.x), mix(hash(i + ivec2(0, 1)), hash(i + ivec2(1, 1)), f.x), f.y); }\n";

    /** The heart of it. vUv counts knots; uKnot: pixels a knot, light, fade, shade; uSize: the cloth. */
    private static final String KNOTS = HEAD
        + "uniform sampler2D uCloth; uniform vec4 uSize; uniform vec4 uKnot;\n"
        + "vec4 at(ivec2 c) { return c.x < 0 || c.y < 0 || c.x >= int(uSize.x) || c.y >= int(uSize.y) ? vec4(0.0) : texelFetch(uCloth, c, 0).bgra; }\n"
        + "void main() {\n"
        + " float s = uKnot.x, near = smoothstep(1.8, 4.2, s);\n"
        + " vec2 k = vUv + (vec2(noise(vUv * 0.8), noise(vUv * 0.8 + 31.7)) - 0.5) * 0.55 * near;\n"
        // Rows of a hand-made carpet are never quite straight.
        + " k.y += (noise(vec2(vUv.x * 0.045, 3.0)) - 0.5) * 1.1;\n"
        + " ivec2 c = ivec2(floor(k)); vec2 f = fract(k);\n"
        + " vec4 t = at(c); float r = hash(c + 7);\n"
        + " vec3 col = t.rgb; float a = 1.0;\n"
        + " if (t.a < 0.1) {\n"
        // Its shadow on the floor.
        + "  float d = 0.0; for (int i = 1; i < 5; i++) d = max(d, step(0.45, at(c - ivec2(i, i + i / 2) ).a) * (1.0 - float(i) * 0.2));\n"
        + "  o = vec4(0.0, 0.0, 0.0, d * 0.42 * uSize.w); return;\n"
        + " }\n"
        + " if (t.a > 0.9) {\n"
        // Each knot is two tufts that lean downwards over the row below.
        + "  float x = abs(fract(f.x * 2.0 + r * 0.3) - 0.5) * 2.0, y = f.y;\n"
        + "  float tuft = 1.0 - 0.55 * x * x - 0.34 * smoothstep(0.55, 1.0, y + 0.22 * x) + 0.10 * (0.5 - y);\n"
        + "  float hair = noise(vec2(k.x * 7.0 + r * 9.0, k.y * 1.9)) - 0.5;\n"
        + "  float deep = mix(0.90, tuft + hair * 0.26, near);\n"
        + "  col *= deep * (1.0 + (r - 0.5) * mix(0.10, 0.17, near)) * 1.10;\n"
        // Every dye bath came out a little different: bands across the carpet.
        + "  float bath = noise(vec2(float(c.y) * 0.085, 9.0)) - 0.5, spot = noise(vec2(c) * 0.055 + 5.0) - 0.5;\n"
        + "  col *= 1.0 + bath * 0.17 + spot * 0.13; col.b *= 1.0 - bath * 0.08;\n"
        // The pile stands above bare threads and flat weave, and catches light at their edge.
        + "  if (at(c + ivec2(0, -1)).a < 0.7) col *= 1.12; if (at(c + ivec2(0, 1)).a < 0.7) col *= 0.80;\n"
        + " } else if (t.a > 0.5) {\n"
        + "  float rib = abs(fract(k.y * 2.0 + 0.5 * step(0.5, fract(k.x * 1.0))) - 0.5) * 2.0;\n"
        + "  col *= mix(0.97, 1.03 - 0.13 * rib * rib + 0.05 * (noise(k * vec2(1.2, 6.0)) - 0.5), near) * (1.0 + (noise(vec2(c) * 0.12) - 0.5) * 0.06);\n"
        + " } else {\n"
        + "  float x = fract(k.x * 0.5), e = abs(x - 0.42) / 0.36;\n"
        + "  float over = max(at(c - ivec2(1, 1)).a, at(c - ivec2(0, 1)).a) > 0.7 ? 0.62 : 1.0;\n"
        + "  float weft = smoothstep(0.75, 1.0, abs(fract(k.y / 9.0 + 0.5 * floor(k.x * 0.5) * 0.0) - 0.5) * 2.0);\n"
        + "  float twist = 0.90 + 0.14 * sin((k.y * 1.4 + x * 3.0) * 3.14159);\n"
        + "  vec3 gap = vec3(0.17, 0.115, 0.09);\n"
        + "  vec3 cord = col * twist * (1.0 - 0.45 * e * e) * (0.93 + 0.14 * hash(ivec2(c.x / 2, 3)));\n"
        + "  col = mix(gap, cord, mix(0.62, 1.0 - smoothstep(0.85, 1.05, e), near));\n"
        + "  col = mix(col, vec3(0.62, 0.50, 0.36), weft * 0.35);\n"
        + "  col *= over;\n"
        + " }\n"
        // Window light from the upper left.
        + " vec2 q = vAt * uSize.z; col *= uKnot.y * (1.07 - 0.17 * smoothstep(0.1, 1.5, length(q - vec2(0.25, 0.35))));\n"
        + " col = mix(col, vec3(0.13, 0.085, 0.07), uKnot.w);\n"
        + " o = vec4(col, 1.0) * uKnot.z;\n"
        + "}";

    private static final String WORDS = HEAD
        + "uniform sampler2D uCloth;\n"
        + "void main() { float a = texture(uCloth, vUv).r; a = smoothstep(0.30, 0.70, a) * vOne.a; o = vec4(vOne.rgb * (0.95 + 0.10 * noise(vAt * vec2(0.18, 0.6))), 1.0) * a; }";

    /** A floor of old boards, dark and quiet. */
    private static final String FLOOR = HEAD
        + "void main() { vec2 p = vUv; float b = floor(p.x / 3.2), g = fract(p.x / 3.2);\n"
        + " float n = noise(vec2(p.x * 5.0 + b * 7.0, p.y * 0.35 + b * 3.0)) * 0.6 + noise(vec2(p.x * 17.0, p.y * 0.9 + b)) * 0.4;\n"
        + " vec3 c = mix(vec3(0.165, 0.105, 0.078), vec3(0.25, 0.165, 0.115), n) * (0.9 + 0.2 * hash(ivec2(int(b), 1)));\n"
        + " c *= 0.55 + 0.45 * smoothstep(0.0, 0.035, min(g, 1.0 - g));\n"
        + " vec2 q = vAt * vOne.x * 0.002; c *= 1.0; o = vec4(c * vTwo.x * 1.0, 1.0); }";

    private static final String PLAIN = HEAD + "void main() { o = vec4(vOne.rgb, 1.0) * vOne.a; }";

    private final Gl gl;
    private final int knots, words, floor, plain;
    private final int kScreen, kCloth, kSize, kKnot, wScreen, wCloth, fScreen, pScreen;
    public int w, h;
    private int[] d = new int[8 * 4 * 1024];
    private int n;

    public Loom(Gl gl) {
        this.gl = gl;
        knots = gl.program(V, KNOTS);
        words = gl.program(V, WORDS);
        floor = gl.program(V, FLOOR);
        plain = gl.program(V, PLAIN);
        kScreen = gl.uniform(knots, "uScreen"); kCloth = gl.uniform(knots, "uCloth"); kSize = gl.uniform(knots, "uSize"); kKnot = gl.uniform(knots, "uKnot");
        wScreen = gl.uniform(words, "uScreen"); wCloth = gl.uniform(words, "uCloth");
        fScreen = gl.uniform(floor, "uScreen"); pScreen = gl.uniform(plain, "uScreen");
    }

    public void size(int w, int h) { this.w = w; this.h = h; }
    public Gl gl() { return gl; }

    private void corner(float x, float y, float u, float v, int one, int two) {
        int o = n * 8;
        d[o] = Float.floatToRawIntBits(x); d[o + 1] = Float.floatToRawIntBits(y); d[o + 2] = Float.floatToRawIntBits(u); d[o + 3] = Float.floatToRawIntBits(v);
        d[o + 4] = d[o + 5] = 0; d[o + 6] = one; d[o + 7] = two;
        n++;
    }
    public void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int one, int two) {
        if ((n + 4) * 8 > d.length) d = java.util.Arrays.copyOf(d, d.length * 2);
        corner(x0, y0, u0, v0, one, two); corner(x1, y0, u1, v0, one, two); corner(x1, y1, u1, v1, one, two); corner(x0, y1, u0, v1, one, two);
    }
    private void flush() { if (n > 0) gl.quads(d, n); n = 0; }

    public void floor(float light) {
        gl.use(floor);
        gl.set4(fScreen, 2f / w, 2f / h, 0, 0);
        int k = Math.round(light * 255);
        quad(0, 0, w, h, 0, 0, 10, 10f * h / w, -1, k | 0xFF000000);
        flush();
    }

    /** A cloth on the screen: its upper left corner, pixels a knot, light 0 to 1.., how much it is there, how much it is dimmed. */
    public void cloth(int texture, int cw, int ch, float x, float y, float s, float light, float alpha, float dim, boolean shadow) {
        gl.use(knots);
        gl.set4(kScreen, 2f / w, 2f / h, 0, 0);
        gl.setSampler(kCloth, 0);
        gl.bind(0, texture);
        gl.set4(kSize, cw, ch, 1f / w, shadow ? alpha : 0);
        gl.set4(kKnot, s, light, alpha, dim);
        // A little more than the cloth itself, for its shadow and uneven edge.
        float x0 = Math.max(0, x - 6 * s), y0 = Math.max(0, y - 6 * s), x1 = Math.min(w, x + (cw + 8) * s), y1 = Math.min(h, y + (ch + 8) * s);
        if (x1 <= x0 || y1 <= y0) return;
        quad(x0, y0, x1, y1, (x0 - x) / s, (y0 - y) / s, (x1 - x) / s, (y1 - y) / s, -1, -1);
        flush();
    }

    public void shade(float x0, float y0, float x1, float y1, int rgb, float alpha) {
        gl.use(plain);
        gl.set4(pScreen, 2f / w, 2f / h, 0, 0);
        int c = Look.abgr(rgb, alpha);
        quad(x0, y0, x1, y1, 0, 0, 1, 1, c, c);
        flush();
    }

    public void beginWords(int texture) {
        gl.use(words);
        gl.set4(wScreen, 2f / w, 2f / h, 0, 0);
        gl.setSampler(wCloth, 0);
        gl.bind(0, texture);
    }
    public void endWords() { flush(); }
}
