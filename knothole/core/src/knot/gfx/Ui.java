package knot.gfx;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.InflaterInputStream;
import knot.game.Platform;

/** Draws the flat parts: wood plaques, brass lines, letters and faces. The screen is 400 units wide, y runs down. */
public final class Ui {
    public static final char BACK = '\ue000', FLAG = '\ue001', BAG = '\ue002', MAP = '\ue003', SOUND = '\ue004', NOTE = '\ue005', BUZZ = '\ue006', LEAF = '\ue007', FEATHER = '\ue008', CHECK = '\ue009',
        AGAIN = '\ue00a', CROSS = '\ue00b', CLUB = '\ue00c', BALL = '\ue010', CROWN = '\ue011', LEVEL = '\ue012', SOLO = '\ue013';
    /** Colours used everywhere: yours is coral, the rival's is blue. */
    public static final float[] MINE = {0.90f, 0.36f, 0.22f}, THEIRS = {0.22f, 0.45f, 0.66f}, BRASS = {0.90f, 0.70f, 0.36f}, HOLLY = {0.97f, 0.92f, 0.80f}, WALNUT = {0.36f, 0.23f, 0.15f}, DARK = {0.13f, 0.09f, 0.07f},
        MAPLE = {0.90f, 0.78f, 0.56f}, OAK = {0.66f, 0.47f, 0.28f};

    private static final int MAX = 3000, F = 14;
    private final Gl gl;
    private final int prog, mesh, atlas, faces, panels, wood;
    private final float[] v = new float[MAX * 6 * F];
    private int n;
    public float height = 800, unit = 1;
    private int pw, ph;
    private final float[][] glyph = new float[0x180][];
    private final float[][] sign = new float[64][];
    private float size;
    private int tw, th;
    public float alpha = 1;
    private float turnC = 1, turnS;

    public Ui(Gl gl, Platform p, int wood) {
        this.gl = gl;
        this.wood = wood;
        prog = gl.program(VS, FS, new String[]{"aPos", "aUv", "aHalf", "aCol", "aPar"});
        mesh = gl.mesh(v, 6 * F, new int[]{2, 2, 2, 4, 4}, null);
        try {
            DataInputStream d = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(p.asset("atlas.bin"))));
            tw = d.readInt(); th = d.readInt(); size = d.readInt();
            int c = d.readInt();
            for (int i = 0; i < c; i++) {
                int code = d.readInt();
                float[] g = new float[7];
                for (int k = 0; k < 7; k++) g[k] = d.readFloat();
                if (code >= 0xE000) sign[code - 0xE000] = g; else if (code < glyph.length) glyph[code] = g; else glyph[code == 0x2019 ? 39 : '-'] = g;
            }
            byte[] px = new byte[tw * th];
            d.readFully(px);
            atlas = gl.texture(tw, th, 1, px, false);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        int[] s = new int[2];
        byte[] b = p.picture("faces.jpg", s);
        faces = gl.texture(s[0], s[1], 3, b, true);
        b = p.picture("panels.jpg", s);
        panels = gl.texture(s[0], s[1], 3, b, true);
    }

    public void begin(int pw, int ph) {
        this.pw = pw; this.ph = ph;
        unit = pw / 400f;
        height = ph / unit;
        n = 0;
        alpha = 1;
    }

    public void flush() {
        if (n == 0) return;
        gl.use(prog);
        gl.bind(0, wood, true);
        gl.bind(1, atlas, false);
        gl.bind(2, faces, false);
        gl.bind(3, panels, false);
        gl.sampler(gl.uniform(prog, "uWood"), 0);
        gl.sampler(gl.uniform(prog, "uAtlas"), 1);
        gl.sampler(gl.uniform(prog, "uFaces"), 2);
        gl.sampler(gl.uniform(prog, "uPanels"), 3);
        gl.set4(gl.uniform(prog, "uScreen"), 400, height, unit, 0);
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.update(mesh, v, n);
        gl.draw(mesh, 0, n / F);
        n = 0;
    }

    /** Pushes a rectangle; u and t run between the two given corners. */
    private void quad(float cx, float cy, float hw, float hh, float pad, float u0, float t0, float u1, float t1, float[] c, float a, float kind, float p1, float p2, float p3) {
        a *= alpha;
        if (a <= 0.003f || n + 6 * F > v.length) return;
        for (int k : new int[]{0, 1, 2, 0, 2, 3}) {
            float sx = k == 0 || k == 3 ? -1 : 1, sy = k < 2 ? -1 : 1, x = sx * (hw + pad), y = sy * (hh + pad);
            v[n++] = cx + x * turnC - y * turnS; v[n++] = cy + x * turnS + y * turnC;
            v[n++] = u0 == u1 ? x : u0 + (u1 - u0) * (sx + 1) / 2; v[n++] = u0 == u1 ? y : t0 + (t1 - t0) * (sy + 1) / 2;
            v[n++] = hw; v[n++] = hh;
            v[n++] = c[0]; v[n++] = c[1]; v[n++] = c[2]; v[n++] = a;
            v[n++] = kind; v[n++] = p1; v[n++] = p2; v[n++] = p3;
        }
    }

    public Ui turn(float a) { turnC = (float) Math.cos(a); turnS = (float) Math.sin(a); return this; }

    /** A plaque of wood with rounded corners, its edge burnt a little; grain is the kind of wood. */
    public void plaque(float x, float y, float w, float h, float r, float[] c, float grain, float a) { quad(x + w / 2, y + h / 2, w / 2, h / 2, 1.5f, 0, 0, 0, 0, c, a, 0, r, grain, 0); }
    public void disc(float x, float y, float r, float[] c, float grain, float a) { quad(x, y, r, r, 1.5f, 0, 0, 0, 0, c, a, 0, r, grain, 0); }
    /** A brass wire along a rounded outline. */
    public void wire(float x, float y, float w, float h, float r, float thick, float[] c, float a) { quad(x + w / 2, y + h / 2, w / 2, h / 2, thick + 1.5f, 0, 0, 0, 0, c, a, 1, r, 7, thick); }
    public void ring(float x, float y, float r, float thick, float[] c, float a) { wire(x - r, y - r, r * 2, r * 2, r, thick, c, a); }
    /** A soft dark patch, so that what lies on it can be read. */
    public void shade(float x, float y, float w, float h, float r, float soft, float a) { quad(x + w / 2, y + h / 2, w / 2, h / 2, soft, 0, 0, 0, 0, DARK, a, 2, r, 0, soft); }
    public void face(int i, float x, float y, float r, float a) { face(i, x, y, r, a, 0); }
    /** Gone fades a face to bare dark wood. */
    public void face(int i, float x, float y, float r, float a, float gone) {
        float u = i % 5 / 5f, t = i / 5 / 4f, e = 0.003f;
        quad(x, y, r, r, 0, u + e, t + e, u + 0.2f - e, t + 0.25f - e, new float[]{gone, 0, 0}, a, 4, r, 0, 0);
    }
    /** One of the eight landscape panels, cut to a rounded shape. */
    public void panel(int i, float x, float y, float w, float h, float r, float a, float gone) {
        float u = i % 2 / 2f, t = i / 2 / 4f, e = 0.002f, tall = 0.25f * Math.min(1, h / w * 2), off = (0.25f - tall) * 0.55f;
        quad(x + w / 2, y + h / 2, w / 2, h / 2, 0, u + e, t + off + e, u + 0.5f - e, t + off + tall - e, new float[]{gone, 0, 0}, a, 5, r, x + w / 2, y + h / 2);
    }

    public void line(float x0, float y0, float x1, float y1, float w, float[] c, float grain, float a) {
        float dx = x1 - x0, dy = y1 - y0, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f, oc = turnC, os = turnS;
        turnC = dx / l; turnS = dy / l;
        quad((x0 + x1) / 2, (y0 + y1) / 2, l / 2 + w / 2, w / 2, 1.5f, 0, 0, 0, 0, c, a, 0, w / 2, grain, 1);
        turnC = oc; turnS = os;
    }

    // ---- Letters ---------------------------------------------------------------------------------------------

    public float width(String s, float px) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += get(s.charAt(i))[6];
        return w * px / size;
    }
    private float[] get(char c) { if (c == 0x2019) c = 39; if (c == 0x2013) c = '-'; return c < glyph.length && glyph[c] != null ? glyph[c] : glyph['?']; }

    /** Letters cut from wood; side -1 starts at x, 0 is centred, 1 ends there. y is the foot line. rim is a dark edge for busy backgrounds. */
    public void text(String s, float x, float y, float px, int side, float[] c, float grain, float rim, float a) {
        float k = px / size, w = width(s, px);
        x -= side == 0 ? w / 2 : side > 0 ? w : 0;
        for (int i = 0; i < s.length(); i++) {
            float[] g = get(s.charAt(i));
            if (g[2] > 0) quad(x + (g[4] + g[2] / 2) * k, y + (g[5] + g[3] / 2) * k, g[2] / 2 * k, g[3] / 2 * k, 0, g[0] / tw, g[1] / th, (g[0] + g[2]) / tw, (g[1] + g[3]) / th, c, a, 3, rim, grain, k * unit);
            x += g[6] * k;
        }
    }

    /** A sign, about px units across. */
    public void sign(char s, float x, float y, float px, float[] c, float grain, float rim, float a) {
        float[] g = sign[s - 0xE000];
        float k = px / 71;
        quad(x, y, g[2] / 2 * k, g[3] / 2 * k, 0, g[0] / tw, g[1] / th, (g[0] + g[2]) / tw, (g[1] + g[3]) / th, c, a, 3, rim, grain, k * unit);
    }

    private static final String VS = Shaders.HEAD + "in vec2 aPos, aUv, aHalf; in vec4 aCol, aPar;\nuniform vec4 uScreen;\nout vec2 vUv, vP; flat out vec2 vHalf; flat out vec4 vCol, vPar;\n"
        + "void main() { vUv = aUv; vP = aPos; vHalf = aHalf; vCol = aCol; vPar = aPar; gl_Position = vec4(aPos.x / uScreen.x * 2. - 1., 1. - aPos.y / uScreen.y * 2., 0, 1); }\n";
    private static final String FS = Shaders.HEAD + "precision mediump sampler2DArray;\nin vec2 vUv, vP; flat in vec2 vHalf; flat in vec4 vCol, vPar;\n"
        + "uniform sampler2DArray uWood; uniform sampler2D uAtlas, uFaces, uPanels; uniform vec4 uScreen;\nout vec4 oC;\n"
        + "vec3 veneer(vec2 p, vec3 col, float layer) { vec3 t = texture(uWood, vec3(p / 230., layer)).rgb, l = col * col;\n"
        + "  vec3 o = mix(l * mix(vec3(.42, .34, .30), vec3(.66), step(5.5, layer)), l * 1.12, t.r) * (.78 + .22 * t.g) * (.86 + .3 * t.b); return sqrt(o); }\n"
        + "float box(vec2 p, vec2 h, float r) { vec2 q = abs(p) - h + r; return min(max(q.x, q.y), 0.) + length(max(q, 0.)) - r; }\n"
        + "void main() {\n"
        + "  float kind = vPar.x, px = 1. / uScreen.z; vec2 g = vP + vCol.rg * 170.;\n"
        + "  if (kind < 1.5) {\n"
        + "    float d = box(vUv, vHalf, vPar.y);\n"
        + "    if (kind < .5) { vec3 c = veneer(vPar.w > .5 ? vUv : g, vCol.rgb, vPar.z); float e = -d;\n"
        // A plaque has a burnt rim and a thin light line where its edge catches the lamp.
        + "      if (vPar.w < .5) { c *= .62 + .38 * smoothstep(0., 5., e); c = mix(c, c * 1.35 + .05, smoothstep(1.6, 1., abs(e - 1.4)) * .35 * step(vUv.y, 0.)); }\n"
        + "      oC = vec4(c, vCol.a * smoothstep(px * .6, -px * .6, d)); }\n"
        + "    else { float w = vPar.w * .5; vec3 c = veneer(g.yx * .6, vCol.rgb, 7.) * (1. + .22 * sin((vP.x - vP.y) * .05)); float a = smoothstep(px * .7, -px * .7, abs(d) - w);\n"
        + "      float o = smoothstep(px * 1.4, 0., abs(d) - w); oC = vec4(mix(vec3(.12, .07, .04), c, a), max(a, o * .55) * vCol.a); }\n"
        + "  } else if (kind < 2.5) { float d = box(vUv, vHalf, vPar.y); float a = clamp(.5 - d / vPar.w * .5, 0., 1.); oC = vec4(vCol.rgb, vCol.a * a * a * (3. - 2. * a)); }\n"
        + "  else if (kind < 3.5) { float s = (texture(uAtlas, vUv).r - .5) * 14. * vPar.w; float a = clamp(s + .5, 0., 1.), r = clamp(s + .5 + vPar.y * uScreen.z, 0., 1.) * step(.01, vPar.y);\n"
        + "    vec3 c = veneer(g, vCol.rgb, vPar.z) * (.78 + .22 * smoothstep(0., 2.5, s)); oC = vec4(mix(vec3(.10, .06, .04), c, a), max(a, r * .8) * vCol.a); }\n"
        + "  else { vec2 q; vec3 c; float d; vec2 f = fract(vUv * (kind < 4.5 ? vec2(5, 4) : vec2(2, 4))) * 2. - 1.;\n"
        + "    c = kind < 4.5 ? texture(uFaces, vUv).rgb : texture(uPanels, vUv).rgb;\n"
        + "    if (kind < 4.5) d = (length(f) - 1.) * vHalf.x; else d = box(vP - vPar.zw, vHalf, vPar.y);\n"
        + "    float l = dot(c, vec3(.3, .55, .15)); c = mix(c, vec3(.30, .20, .14) * (.5 + l), vCol.r);\n"
        + "    oC = vec4(c, vCol.a * smoothstep(px * .6, -px * .6, d)); }\n"
        + "}\n";
}
