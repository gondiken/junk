package sis.gfx;

import sis.sim.Kind;

/** Draws lit paper figures, eyes, strings and scraps. Places are in pixels, y up from the bottom of the screen. */
public final class Draw {
    private static final String FIG_V = "attribute vec2 p; uniform vec4 o, b, s; varying vec2 t, c;"
        + "void main() { vec2 q = o.xy + p.x * b.xy + p.y * b.zw; t = vec2(p.x, 1.0 - p.y); c = q * s.xy; gl_Position = vec4(c * 2.0 - 1.0, 0.0, 1.0); }";
    /** Colour, slope and shade of the figure, lit from the upper left; darker where a neighbour comes close. */
    private static final String FIG_F = "precision mediump float; uniform sampler2D a, n, m; uniform vec4 r, k, l; varying vec2 t, c;"
        + "void main() { vec4 x = texture2D(a, t); if (x.a < 0.01) discard; vec4 y = texture2D(n, t); vec2 q = y.xy * 2.0 - 1.0; q.x *= r.z;"
        + "q = vec2(r.x * q.x - r.y * q.y, r.y * q.x + r.x * q.y); float z = sqrt(max(0.0, 1.0 - dot(q, q)));"
        + "vec3 e = vec3(q, z); float d = max(0.0, dot(e, vec3(-0.450, 0.680, 0.579))), h = pow(max(0.0, dot(e, vec3(-0.253, 0.383, 0.889))), 34.0) * y.w, u = q.y * 0.5 + 0.5;"
        + "float near = clamp(texture2D(m, c).r - texture2D(a, t, 4.0).a, 0.0, 1.0) * r.w;"
        + "vec3 g = d * (1.0 - 0.45 * near) * vec3(1.24, 1.13, 0.96) + y.z * mix(vec3(0.30, 0.23, 0.19), vec3(0.43, 0.48, 0.56), u);"
        + "vec3 f = x.rgb * x.rgb * g * (0.45 + 0.55 * y.z) * (1.0 - 0.62 * near) + h * 0.2; f = mix(f * k.rgb, l.rgb, l.a); gl_FragColor = vec4(sqrt(f), x.a * k.a); }";
    private static final String SIL_F = "precision mediump float; uniform sampler2D a; varying vec2 t; void main() { gl_FragColor = vec4(1.0, 1.0, 1.0, texture2D(a, t).a); }";
    private static final String BLUR_V = "attribute vec2 p; varying vec2 t; void main() { t = p; gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); }";
    private static final String BLUR_F = "precision mediump float; uniform sampler2D a; uniform vec4 d; varying vec2 t; void main() {"
        + "float s = texture2D(a, t).r * 0.20 + (texture2D(a, t + d.xy).r + texture2D(a, t - d.xy).r) * 0.17 + (texture2D(a, t + d.xy * 2.0).r + texture2D(a, t - d.xy * 2.0).r) * 0.12"
        + " + (texture2D(a, t + d.xy * 3.0).r + texture2D(a, t - d.xy * 3.0).r) * 0.07 + (texture2D(a, t + d.xy * 4.0).r + texture2D(a, t - d.xy * 4.0).r) * 0.04; gl_FragColor = vec4(s, s, s, 1.0); }";
    /** Scenery: takes the soft shadow of what stands before it. */
    private static final String PLAIN_F = "precision mediump float; uniform sampler2D a, m; uniform vec4 r, k, w; varying vec2 t, c;"
        + "void main() { vec3 x = texture2D(a, w.xy + t * w.zw).rgb; float s = texture2D(m, c + r.xy).r * r.z + texture2D(m, c + r.xy * 0.25).r * r.w; gl_FragColor = vec4(x * k.rgb * (1.0 - s), k.a); }";
    /** A bead or an eye: a lit ball with a pupil that can look about and a lid that can close. */
    private static final String BALL_F = "precision mediump float; uniform vec4 k, l, e, r; varying vec2 t;"
        + "void main() { vec2 q = vec2(t.x, 1.0 - t.y) * 2.0 - 1.0; float d = dot(q, q); if (d > 1.0) discard; float z = sqrt(1.0 - d);"
        + "float g = 0.52 + 0.62 * max(0.0, dot(vec3(q, z), vec3(-0.45, 0.68, 0.58))); vec3 f = k.rgb;"
        + "if (e.z > 0.0) { float v = length(q - e.xy); f = mix(vec3(0.05, 0.035, 0.05), f, smoothstep(e.z - 0.09, e.z, v)); f += smoothstep(0.24, 0.12, length(q - e.xy - vec2(-0.20, 0.24)) ) * 0.95; }"
        + "vec2 j = vec2(q.x * r.x + q.y * r.y, q.y * r.x - q.x * r.y); if (e.z > 0.0 && j.y > e.w + 0.22 * j.x * j.x) f = l.rgb * (j.y < e.w + 0.22 * j.x * j.x + 0.16 ? 0.45 : 1.0);"
        + "if (e.z > 0.0 && e.w < -1.0) f = mix(dot(l.rgb, vec3(0.3, 0.6, 0.1)) < 0.10 ? vec3(0.80, 0.70, 0.52) : vec3(0.05, 0.03, 0.05), f, smoothstep(0.10, 0.17, abs(j.y + 0.38 - 0.55 * j.x * j.x)));"
        + "gl_FragColor = vec4(sqrt(f * g), k.a * smoothstep(1.0, 0.86, d)); }";
    private static final String FLAT_V = "attribute vec2 p; attribute vec4 q; uniform vec4 s; varying vec4 k; void main() { k = q; gl_Position = vec4(p * s.xy * 2.0 - 1.0, 0.0, 1.0); }";
    private static final String FLAT_F = "precision mediump float; varying vec4 k; void main() { gl_FragColor = k; }";

    public final Art art;
    public Gl gl;
    public float w, h;
    private int quad, fig, sil, blur, plain, ball, flat, batch;
    private final int[] figU = new int[9], silU = new int[4], blurU = new int[2], plainU = new int[8], ballU = new int[7];
    private int flatU;
    private int[][] shade;
    private static final int SOFT = 256;
    private float[] pts = new float[6 * 6 * 256];
    private int used;
    private boolean casting;
    private static final int[] TWO = {2}, SIX = {2, 4};

    public Draw(Art a) { art = a; }

    public void created(Gl g) {
        gl = g;
        art.created(g);
        quad = g.buffer(new float[]{0, 0, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1}, 12, false);
        batch = g.buffer(pts, pts.length, true);
        String[] p = {"p"};
        fig = g.program(FIG_V, FIG_F, p); names(fig, figU, "o", "b", "s", "r", "k", "l", "a", "n", "m");
        sil = g.program(FIG_V, SIL_F, p); names(sil, silU, "o", "b", "s", "a");
        blur = g.program(BLUR_V, BLUR_F, p); names(blur, blurU, "a", "d");
        plain = g.program(FIG_V, PLAIN_F, p); names(plain, plainU, "o", "b", "s", "r", "k", "w", "a", "m");
        ball = g.program(FIG_V, BALL_F, p); names(ball, ballU, "o", "b", "s", "k", "l", "e", "r");
        flat = g.program(FLAT_V, FLAT_F, new String[]{"p", "q"}); flatU = g.uniform(flat, "s");
        print(g);
        shade = new int[][]{g.target(SOFT, true), g.target(SOFT, true)};
        used = 0;
    }

    private void names(int p, int[] u, String... n) { for (int i = 0; i < n.length; i++) u[i] = gl.uniform(p, n[i]); }

    /** How far above its place everything is drawn, while a new scene comes down. */
    public float lift;

    public void begin(float w, float h) {
        this.w = w; this.h = h;
        if (lift == 0) gl.viewport((int) w, (int) h); else gl.viewport(0, (int) lift, (int) w, (int) h);
        gl.depth(false, false); gl.cull(false); gl.stencil(Gl.STENCIL_OFF); gl.blend(Gl.BLEND_ALPHA);
    }

    // ---- The soft shadow of whatever stands on the stage --------------------------------------------------------

    /** From here to endCast figures only leave their outline in the shadow picture. */
    public void cast() {
        flush();
        gl.into(shade[0][0]); gl.viewport(SOFT, SOFT); gl.clear(0, 0, 0, 1);
        gl.blend(Gl.BLEND_ALPHA);
        casting = true;
    }

    public void endCast() {
        casting = false;
        gl.blend(Gl.BLEND_OFF);
        gl.use(blur); gl.sampler(blurU[0], 0);
        for (int i = 0; i < 2; i++) {
            gl.into(shade[1 - i][0]); gl.viewport(SOFT, SOFT);
            gl.bindTexture(0, shade[i][1]);
            // The same width on the screen both ways.
            float px = 0.0062f;
            gl.set4(blurU[1], i == 0 ? px : 0, i == 0 ? 0 : px * w / h, 0, 0);
            gl.bind(quad, TWO); gl.drawTriangles(0, 6);
        }
        gl.into(-1);
        begin(w, h);
    }

    // ---- Figures -------------------------------------------------------------------------------------------------

    /** How the next figures look: colour factor and cover, and a colour to mix in. */
    public float red = 1, green = 1, blue = 1, alpha = 1, mixR, mixG, mixB, mix, near = 0;
    public void plainLook() { red = green = blue = alpha = 1; mix = 0; near = 0; }
    public void dim(float k) { red = green = blue = k; }

    /**
     * A figure whose model point (ax, ay) lies at x, y; scale is pixels for one measure of the model, sx and sy stretch it along its own axes.
     */
    public void figure(Kind k, int coat, float x, float y, float scale, float a, boolean flip, float ax, float ay, float sx, float sy) {
        Art.Skin s = art.skin(k.name, Math.min(coat, k.coats - 1));
        if (s == null) return;
        flush();
        float c = (float) Math.cos(a), i = (float) Math.sin(a), f = flip ? -1 : 1;
        float wide = k.size, tall = k.size * k.h / k.w, lx = (k.x0 - ax) * f * sx * scale, ly = (k.y0 - ay) * sy * scale;
        float ox = x + c * lx - i * ly, oy = y + i * lx + c * ly, bx = wide * f * sx * scale, by = tall * sy * scale;
        int[] u = casting ? silU : figU;
        gl.use(casting ? sil : fig);
        gl.set4(u[0], ox, oy, 0, 0); gl.set4(u[1], c * bx, i * bx, -i * by, c * by); gl.set4(u[2], 1 / w, 1 / h, 0, 0);
        if (casting) gl.sampler(silU[3], 0);
        else {
            float in = Math.min(1, s.since * 6);
            gl.set4(figU[3], c, i, f, near); gl.set4(figU[4], red, green, blue, alpha * in); gl.set4(figU[5], mixR, mixG, mixB, mix);
            gl.sampler(figU[6], 0); gl.sampler(figU[7], 1); gl.sampler(figU[8], 2);
            gl.bindTexture(2, shade[0][1]); gl.bindTexture(1, s.slope);
        }
        gl.bindTexture(0, s.colour);
        gl.bind(quad, TWO); gl.drawTriangles(0, 6);
    }

    public void figure(Kind k, int coat, float x, float y, float scale, float a) { figure(k, coat, x, y, scale, a, false, 0, 0, 1, 1); }

    /** How far its picture has faded in since it was read (0 before that), so that its eyes never show ahead of it. */
    public float shown(Kind k, int coat) { Art.Skin s = art.skin(k.name, Math.min(coat, k.coats - 1)); return s == null ? 0 : Math.min(1, s.since * 6); }

    /** A sign or prop by name, its middle at x, y and its picture `size` pixels wide. */
    public void prop(String name, int coat, float x, float y, float size, float a) {
        Kind k = art.kind(name);
        figure(k, coat, x, y, size / k.size, a, false, k.x0 + k.size / 2, k.y0 + k.size * k.h / k.w / 2, 1, 1);
    }

    /** A bead. */
    public void bead(float x, float y, float r, int colour, float a) { ball(x, y, r, colour, 0, 0, 0, 0, 2, 0, a); }

    /** An eye: where the pupil is in it, how far open (-1 shut to 1) and how the head is turned. */
    public void eye(float x, float y, float r, float px, float py, float open, int lid, float turn, float a) { ball(x, y, r, 0xfbf6e6, lid, px, py, 0.56f, open * 1.3f, turn, a); }

    private void ball(float x, float y, float r, int colour, int lid, float px, float py, float pupil, float open, float turn, float a) {
        if (casting) return;
        flush();
        gl.use(ball);
        gl.set4(ballU[0], x - r, y - r, 0, 0); gl.set4(ballU[1], 2 * r, 0, 0, 2 * r); gl.set4(ballU[2], 1 / w, 1 / h, 0, 0);
        gl.set4(ballU[3], lin(colour >> 16) * red, lin(colour >> 8) * green, lin(colour) * blue, a); gl.set4(ballU[4], lin(lid >> 16) * red, lin(lid >> 8) * green, lin(lid) * blue, 1);
        gl.set4(ballU[5], px, py, pupil, open); gl.set4(ballU[6], (float) Math.cos(turn), (float) Math.sin(turn), 0, 0);
        gl.bind(quad, TWO); gl.drawTriangles(0, 6);
    }

    private static float lin(int c) { float v = (c & 255) / 255f; return v * v; }

    /** Scenery in a box; the part of the picture is given from its upper left, and shadow says how deep the stage's shadow falls. */
    public void scenery(String name, float x, float y, float bw, float bh, float u, float v, float uw, float vh, float shadow, float touch, float light, float a) {
        Art.Skin s = art.plain(name);
        if (s == null) return;
        flush();
        gl.use(plain);
        gl.set4(plainU[0], x, y, 0, 0); gl.set4(plainU[1], bw, 0, 0, bh); gl.set4(plainU[2], 1 / w, 1 / h, 0, 0);
        gl.set4(plainU[3], -0.045f, 0.03f, shadow, touch); gl.set4(plainU[4], light, light, light, a); gl.set4(plainU[5], u, v, uw, vh);
        gl.sampler(plainU[6], 0); gl.sampler(plainU[7], 2);
        gl.bindTexture(2, shade[0][1]); gl.bindTexture(0, s.colour);
        gl.bind(quad, TWO); gl.drawTriangles(0, 6);
    }

    // ---- Flat bits: strings, scraps, shadows ---------------------------------------------------------------------

    private void point(float x, float y, float r, float g, float b, float a) {
        if (used + 6 > pts.length) flush();
        pts[used++] = x; pts[used++] = y; pts[used++] = r; pts[used++] = g; pts[used++] = b; pts[used++] = a;
    }

    public void four(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c, float light, float a) {
        if (used + 36 > pts.length) flush();
        float r = Math.min(1, (c >> 16 & 255) / 255f * light), g = Math.min(1, (c >> 8 & 255) / 255f * light), b = Math.min(1, (c & 255) / 255f * light);
        point(x0, y0, r, g, b, a); point(x1, y1, r, g, b, a); point(x2, y2, r, g, b, a); point(x0, y0, r, g, b, a); point(x2, y2, r, g, b, a); point(x3, y3, r, g, b, a);
    }

    /** A cord with a light side and a dark one. */
    public void cord(float x0, float y0, float x1, float y1, float t, int c, float a) {
        if (casting) return;
        float dx = x1 - x0, dy = y1 - y0, l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < 0.01f) return;
        float nx = -dy / l * t / 2, ny = dx / l * t / 2;
        four(x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1, y1, x0, y0, c, 1.12f, a);
        four(x0, y0, x1, y1, x1 - nx, y1 - ny, x0 - nx, y0 - ny, c, 0.78f, a);
    }

    public void flush() {
        if (used == 0) return;
        gl.use(flat); gl.set4(flatU, 1 / w, 1 / h, 0, 0);
        gl.update(batch, pts, used);
        gl.bind(batch, SIX); gl.drawTriangles(0, used / 6);
        used = 0;
    }

    /** A soft dark oval, for the foot of things on the table. */
    public void smudge(float x, float y, float rx, float ry, float a) {
        if (casting) return;
        if (used + 24 * 18 > pts.length) flush();
        for (int i = 0; i < 24; i++) {
            float p = i * 0.2618f, q = p + 0.2618f;
            point(x, y, 0.12f, 0.06f, 0.05f, a); point(x + rx * (float) Math.cos(p), y + ry * (float) Math.sin(p), 0.12f, 0.06f, 0.05f, 0); point(x + rx * (float) Math.cos(q), y + ry * (float) Math.sin(q), 0.12f, 0.06f, 0.05f, 0);
        }
    }

    // ---- Plain print on pale cards -------------------------------------------------------------------------------

    /** Torn paper with a soft shadow; places are in card heights from the middle. */
    private static final String CARD_F = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\nuniform vec4 r, k; varying vec2 t, c;"
        + "float n(float x) { return sin(x * 5.1 + r.w) * 0.5 + sin(x * 11.7 + r.w * 2.3) * 0.3 + sin(x * 27.0 + r.w * 0.7) * 0.2; }"
        + "float b(vec2 q) { vec2 e = abs(q) - vec2(r.x, r.y) + 0.10; return length(max(e, 0.0)) + min(max(e.x, e.y), 0.0) - 0.10; }"
        + "void main() { vec2 q = (vec2(t.x, 1.0 - t.y) - 0.5) * 2.0 * (r.xy + r.z); float d = b(q) + 0.018 * n(q.x + q.y * 1.7) + 0.012 * n(q.y * 3.0 - q.x * 2.0 + 4.0);"
        + "float s = 0.42 * smoothstep(0.10, -0.10, b(q - vec2(0.035, -0.06))), a = smoothstep(0.012, -0.012, d), g = fract(sin(dot(floor(q * 46.0), vec2(12.9, 78.2))) * 43758.5);"
        + "vec3 f = k.rgb * (0.97 + 0.03 * g + 0.02 * n(q.x * 0.7 + q.y)); f = mix(f, vec3(1.0, 0.985, 0.95), smoothstep(-0.055, -0.02, d)); f *= 1.0 - 0.10 * smoothstep(0.35, -0.6, q.y / max(0.01, r.y));"
        + "float o = a + s * (1.0 - a); gl_FragColor = vec4(mix(vec3(0.10, 0.05, 0.04), f, a / max(o, 0.001)), o * k.a); }";
    private static final String TEXT_F = "precision mediump float; uniform sampler2D a; uniform vec4 w, k; uniform vec4 e; varying vec2 t, c;"
        + "void main() { float s = texture2D(a, w.xy + t * w.zw).r; gl_FragColor = vec4(k.rgb, k.a * smoothstep(0.5 - e.x, 0.5 + e.x, s)); }";
    private int card, text, letters;
    private final int[] cardU = new int[5], textU = new int[7];
    private final float[] advance = new float[256];
    private final int[] cell = new int[256];

    private void print(Gl g) {
        String[] p = {"p"};
        card = g.program(FIG_V, CARD_F, p); names(card, cardU, "o", "b", "s", "r", "k");
        text = g.program(FIG_V, TEXT_F, p); names(text, textU, "o", "b", "s", "a", "w", "k", "e");
        Pic l = art.device.picture("art/print.png"); letters = g.texture(l.w, l.h, l.rgba, false);
        String[] q; try { q = new String(art.device.file("art/print.txt"), "UTF-8").trim().split("\n"); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        for (int i = 0; i < q.length; i++) { String[] v = q[i].split(" "); int c = Integer.parseInt(v[0]); advance[c] = Float.parseFloat(v[1]); cell[c] = c == 32 ? -1 : i; }
    }

    /** A card with its middle at x, y; seed gives each its own torn edge. */
    public void card(float x, float y, float cw, float ch, int colour, float seed, float a) {
        if (casting || a <= 0) return;
        flush();
        float m = 0.14f, bw = cw + 2 * m * ch, bh = ch + 2 * m * ch;
        gl.use(card);
        gl.set4(cardU[0], x - bw / 2, y - bh / 2, 0, 0); gl.set4(cardU[1], bw, 0, 0, bh); gl.set4(cardU[2], 1 / w, 1 / h, 0, 0);
        gl.set4(cardU[3], cw / ch / 2, 0.5f, m, seed % 6.28f); gl.set4(cardU[4], (colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, a);
        gl.bind(quad, TWO); gl.drawTriangles(0, 6);
    }

    /** How wide a line of print is, for letters of one em. */
    public float width(String s) { float t = 0; for (int i = 0; i < s.length(); i++) t += advance[s.charAt(i) & 255]; return t; }

    /** A line of print with its middle at x and its foot at y; size is one em in pixels. */
    public void text(String s, float x, float y, float size, int colour, float a) {
        if (casting || a <= 0) return;
        flush();
        x -= width(s) * size / 2;
        gl.use(text); gl.sampler(textU[3], 0); gl.bindTexture(0, letters);
        gl.set4(textU[2], 1 / w, 1 / h, 0, 0); gl.set4(textU[5], (colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, a);
        gl.set4(textU[6], Math.min(0.4f, 24f / 255 * 40 / size * 0.7f), 0, 0, 0);
        gl.bind(quad, TWO);
        for (int i = 0; i < s.length(); i++) {
            int c = s.charAt(i) & 255, n = cell[c]; float b = size * 64 / 40;
            if (n >= 0 && advance[c] > 0) {
                gl.set4(textU[0], x - size * 10 / 40, y - size * 18 / 40, 0, 0); gl.set4(textU[1], b, 0, 0, b); gl.set4(textU[4], n % 16 / 16f, n / 16 / 8f, 1 / 16f, 1 / 8f);
                gl.drawTriangles(0, 6);
            }
            x += advance[c] * size;
        }
    }
}
