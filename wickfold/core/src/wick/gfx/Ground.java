package wick.gfx;

import wick.sim.Land;

/** The painted land: one big hide, dyed by what lies where. The edges are drawn from distances, so they stay sharp at any size. */
public final class Ground {
    /** For each place: two shades of ground, path, water, deep, wood. */
    public static final int[][] DYES = {
        {0xA9A456, 0xC6B566, 0xEAC987, 0x4E8C8A, 0x24121A, 0x4F5C2A},
        {0x7FA277, 0xA2B47C, 0xE4CB92, 0x2E7280, 0x24121A, 0x2F5A4C},
        {0xC98F50, 0xDDAA64, 0xF2D296, 0x4C7F84, 0x241018, 0x6A5236},
        {0xB07F66, 0xC89A72, 0xEFD0A0, 0x5C7496, 0x241018, 0x5F6A3A},
        {0x546E7C, 0x6D8688, 0xB8B090, 0x2C4E6C, 0x140C18, 0x1D2A3A},
        {0x84709A, 0x9F86A4, 0xDDBFC0, 0x3E4886, 0x180C20, 0x40304E},
    };
    private static final String VERTEX = "attribute vec2 aAt; attribute vec2 aUv; attribute vec2 aTurn; varying vec2 vP; varying vec2 vS; varying float vMix; uniform vec4 uSize;\n"
        + "void main() { vP = aUv; vS = aAt; vMix = aTurn.x; gl_Position = vec4(aAt.x * uSize.x - 1.0, 1.0 - aAt.y * uSize.y, 0.0, 1.0); }";
    private static final String FRAGMENT = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "varying vec2 vP; varying vec2 vS; varying float vMix; uniform sampler2D uMap; uniform sampler2D uMore;\n" + Brush.LAMP
        + "uniform vec4 uLand; uniform vec4 uA0, uA1, uA2, uA3, uA4, uA5, uB0, uB1, uB2, uB3, uB4, uB5; uniform vec4 uTime;\n"
        + "float line(float d, float at, float w, float e) { return 1.0 - smoothstep(w, w + e, abs(d - at)); }\n"
        + "void main() {\n"
        + " vec2 g = (vP / 0.25 + 0.5) / uLand.zw; vec4 m = texture2D(uMap, g) * 4.0 - 2.0; vec4 o = texture2D(uMore, g) * 4.0 - 2.0; float e = uTime.y;\n"
        + " float k = smoothstep(0.0, 1.0, vMix);\n"
        + " vec3 tl = texture2D(uTile, vP * 0.0625).rgb; float mot = tl.r; vec4 ts = texture2D(uTile, vP * 0.125); float fine = texture2D(uTile, vP * 0.31).r;\n"
        + " vec3 c = mix(mix(uA0.rgb, uA1.rgb, mot), mix(uB0.rgb, uB1.rgb, mot), k) * (0.90 + 0.2 * fine);\n"
        + " float soft = texture2D(uTile, vP * 0.31, 3.0).r; float edgy = (soft - 0.5) * 0.14;\n"
        // Clover: a deeper patch with little lights.
        + " float cl = smoothstep(0.10, -0.35, o.r + edgy * 3.0); c = mix(c, c * vec3(0.62, 0.86, 0.50), cl * 0.9);\n"
        + " float dots = smoothstep(0.55, 0.9, texture2D(uTile, vP * 0.36 + 0.3).g); c = mix(c, vec3(1.0, 0.80, 0.74), cl * dots);\n"
        + " float grass = ts.g * smoothstep(0.1, 0.5, m.a) * (1.0 - cl); c *= 1.0 - 0.42 * grass;\n"
        // The path: worn pale, with a dotted seam along both sides.
        + " vec3 pc = mix(uA2.rgb, uB2.rgb, k) * (0.92 + 0.14 * fine); float pa = smoothstep(0.05, -0.20, m.a + edgy * 2.0); c = mix(c, pc, pa * 0.72);\n"
        // Woods: dark ground under the trees.
        + " vec3 wc = mix(uA5.rgb, uB5.rgb, k); c = mix(c, wc * (0.8 + 0.4 * fine), smoothstep(0.12, -0.12, m.b + edgy)); c *= 1.0 - 0.5 * line(m.b + edgy, 0.0, 0.0, 0.10);\n"
        // Water: carved scales, moving slowly, a scorched bank and a cut line inside it.
        + " float d = m.r + edgy * 0.8; vec3 w = mix(uA3.rgb, uB3.rgb, k) * (0.84 + 0.30 * texture2D(uTile, vP * 0.05 + uTime.x * 0.004).r); float sc = texture2D(uTile, vec2(vP.x + sin(uTime.x * 0.7 + vP.y) * 0.06, vP.y - uTime.x * 0.05) * 0.16).b;\n"
        + " w = mix(w, vec3(0.86, 0.94, 0.84), sc * 0.55 * smoothstep(-0.10, -0.5, d)); w = mix(w, vec3(1.0, 0.97, 0.86), line(d, -0.20, 0.018, e) * 0.85); c = mix(c * (1.0 - 0.30 * smoothstep(0.30, 0.0, d)), w, smoothstep(e, -e, d)); c *= 1.0 - 0.85 * line(d, 0.0, 0.022, e);\n"
        // The deep: no light comes through; its lips are torn bright.
        + " d = m.g + (soft - 0.5) * 0.42; vec3 lip = vec3(1.0, 0.80, 0.52); c = mix(c * (1.0 - 0.35 * smoothstep(0.45, 0.0, d)), lip, line(d, 0.05, 0.030, e) * 0.9);\n"
        + " vec3 dk = mix(uA4.rgb, uB4.rgb, k); vec3 in1 = mix(c * 0.42, dk, smoothstep(-0.05, -0.55, d)); in1 = mix(in1, in1 * 0.45, line(d + (mot - 0.5) * 0.3, -0.30, 0.02, e) + line(d + (mot - 0.5) * 0.4, -0.55, 0.015, e)); c = mix(c, in1, smoothstep(e, -e, d));\n"
        // The hide ends: a scorched rim and a punched border, then bare screen.
        + " vec2 q = min(vP, uLand.xy - vP); float r = min(q.x, q.y) + edgy * 0.4; vec2 al = vec2(q.x < q.y ? vP.y : vP.x, r);\n"
        + " float punch = 1.0 - smoothstep(0.045, 0.045 + e, length(vec2((fract(al.x * 2.2) - 0.5) / 2.2, al.y - 0.17))); c *= 1.0 - 0.35 * smoothstep(0.34, 0.28, r); c = mix(c, vec3(1.0, 0.97, 0.86), punch); c *= 1.0 - 0.6 * line(r, 0.31, 0.010, e);\n"
        + " vec3 bare = uTime.z * vec3(0.93, 0.80, 0.58) * (0.86 + 0.2 * mot); c = mix(bare, c, smoothstep(-e, e, r)); c *= 1.0 - 0.8 * line(r, 0.0, 0.02, e);\n"
        + " gl_FragColor = vec4(c * lamp(vS), 1.0); }";

    private final Gl gl;
    private final Brush brush;
    private final int program, uSize, uLamp, uGlow, uLand, uTime, tile;
    private final int[] uA = new int[6], uB = new int[6];
    private int map, more;
    private Land land;
    private final int[] data = new int[32 * 16];
    private int n;

    public Ground(Gl gl, Brush brush, int tile) {
        this.gl = gl;
        this.brush = brush;
        this.tile = tile;
        program = gl.program(VERTEX, FRAGMENT);
        gl.use(program);
        gl.setSampler(gl.uniform(program, "uMap"), 0);
        gl.setSampler(gl.uniform(program, "uTile"), 1);
        gl.setSampler(gl.uniform(program, "uMore"), 2);
        uSize = gl.uniform(program, "uSize");
        uLamp = gl.uniform(program, "uLamp");
        uGlow = gl.uniform(program, "uGlow");
        uLand = gl.uniform(program, "uLand");
        uTime = gl.uniform(program, "uTime");
        for (int i = 0; i < 6; i++) {
            uA[i] = gl.uniform(program, "uA" + i);
            uB[i] = gl.uniform(program, "uB" + i);
        }
    }

    public void take(Land l) {
        if (land == l) return;
        if (land != null) {
            gl.delete(map);
            gl.delete(more);
        }
        land = l;
        byte[] a = new byte[l.gw * l.gh * 4], b = new byte[l.gw * l.gh * 4];
        for (int i = 0; i < l.gw * l.gh; i++) {
            a[i * 4] = code(l.water[i]);
            a[i * 4 + 1] = code(l.gorge[i]);
            a[i * 4 + 2] = code(l.wood[i]);
            a[i * 4 + 3] = code(l.path[i]);
            b[i * 4] = code(l.clover[i]);
            b[i * 4 + 3] = -1;
        }
        map = gl.texture(l.gw, l.gh, a, false, false);
        more = gl.texture(l.gw, l.gh, b, false, false);
    }

    private static byte code(float d) { return (byte) Math.max(0, Math.min(255, Math.round((d + 2) / 4 * 255))); }

    private void corner(float x, float y, float u, float v, float mix) {
        data[n] = Float.floatToRawIntBits(x);
        data[n + 1] = Float.floatToRawIntBits(y);
        data[n + 2] = Float.floatToRawIntBits(u);
        data[n + 3] = Float.floatToRawIntBits(v);
        data[n + 4] = Float.floatToRawIntBits(mix);
        n += 8;
    }

    /** Fills a band of the screen; the dyes go over from one place's to another's down the band. */
    public void band(View v, float top, float bottom, int from, int to, float time, float bare) {
        gl.use(program);
        gl.bind(2, more);
        gl.bind(1, tile);
        gl.bind(0, map);
        gl.set4(uSize, 2f / v.w, 2f / v.h, 0, 0);
        brush.lampTo(uLamp, uGlow);
        gl.set4(uLand, land.w, land.h, land.gw, land.gh);
        gl.set4(uTime, time % 1000, 1.3f / v.s, bare, 0);
        for (int i = 0; i < 6; i++) {
            dye(uA[i], DYES[from][i]);
            dye(uB[i], DYES[to][i]);
        }
        n = 0;
        float y0 = v.toWorldY(top), y1 = v.toWorldY(bottom), x0 = v.toWorldX(0), x1 = v.toWorldX(v.w);
        corner(0, top, x0, y0, 0);
        corner(v.w, top, x1, y0, 0);
        corner(v.w, bottom, x1, y1, 1);
        corner(0, bottom, x0, y1, 1);
        gl.quads(data, 4);
    }

    private void dye(int at, int c) { gl.set4(at, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1); }
}
