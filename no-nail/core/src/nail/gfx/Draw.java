package nail.gfx;

/** Paints the enamel, the iron filings and the iron things. Everything is lit by one lamp, up and to the left. */
public final class Draw {
    private static final String V = "#version 300 es\nprecision highp float;\nin vec2 aAt; in vec2 aUv; in vec2 aTurn; in vec4 aOne; in vec4 aTwo;\n"
        + "uniform vec4 uScreen; out vec2 vUv; out vec2 vTurn; out vec4 vOne; out vec4 vTwo; out vec2 vAt;\n"
        + "void main() { vUv = aUv; vTurn = aTurn; vOne = aOne; vTwo = aTwo; vAt = aAt; gl_Position = vec4(aAt.x * uScreen.x - 1.0, (1.0 - aAt.y * uScreen.y) * uScreen.z, 0.0, 1.0); }";
    private static final String HEAD = "#version 300 es\nprecision highp float; precision highp int; precision highp sampler2D;\nin vec2 vUv; in vec2 vTurn; in vec4 vOne; in vec4 vTwo; in vec2 vAt; out vec4 o;\n"
        + "float hash(ivec2 p) { uint n = uint(p.x * 374761 + p.y * 668265); n = (n ^ (n >> 13)) * 1274126177u; return float((n ^ (n >> 16)) & 65535u) / 65535.0; }\n"
        + "float noise(vec2 p) { ivec2 i = ivec2(floor(p)); vec2 f = fract(p); f = f * f * (3.0 - 2.0 * f);\n"
        + " return mix(mix(hash(i), hash(i + ivec2(1, 0)), f.x), mix(hash(i + ivec2(0, 1)), hash(i + ivec2(1, 1)), f.x), f.y); }\n"
        + "float fbm(vec2 p) { return noise(p) * 0.5 + noise(p * 2.03 + 7.1) * 0.25 + noise(p * 4.1 + 3.7) * 0.15 + noise(p * 8.3) * 0.10; }\n";

    /** What the plate looks like before anything happens on it. vUv: field units; uPlate: pattern, seed, width, height. */
    private static final String PLATE = HEAD
        + "uniform vec4 uPlate; uniform vec4 uBase; uniform vec4 uInk; uniform vec4 uRim;\n"
        + "float petal(vec2 p, float a, float l, float w) { float c = cos(a), s = sin(a); p = vec2(c * p.x + s * p.y, c * p.y - s * p.x); p.x -= l * 0.5; p /= vec2(l * 0.5, w * (0.75 + 0.5 * p.x / l)); return length(p) - 1.0; }\n"
        // A stencilled rose: whorls of petals, with leaves.
        + "float rose(vec2 p, float r) { float d = 9.0; float ink = 0.0; for (int k = 0; k < 3; k++) { float R = r * (1.0 - float(k) * 0.30); for (int i = 0; i < 5; i++) { float a = float(i) * 1.2566 + float(k) * 0.7; float e = petal(p, a, R, R * 0.36);\n"
        + "   if (e < 0.0) ink = max(ink * step(-0.0, -e) * 0.0, 0.42 + 0.5 * smoothstep(-0.55, 0.0, e) - float(k) * 0.02); } }\n"
        + "  float in0 = step(length(p), r * 0.13); return mix(ink, 0.95, in0); }\n"
        + "float leaf(vec2 p, float a, float r) { float c = cos(a), s = sin(a); vec2 q = vec2(c * p.x + s * p.y, c * p.y - s * p.x); q.x -= r * 1.45; float e = abs(q.y) - r * 0.26 * (1.0 - pow(abs(q.x) / (r * 0.62), 2.0)); return (step(e, 0.0) * step(abs(q.x), r * 0.62)) * (0.62 + 0.35 * step(abs(q.y), r * 0.02 + 0.006)); }\n"
        + "float sprig(vec2 p, float r, float a) { float k = rose(p, r); if (k > 0.0) return k; float m = 0.0; for (int i = 0; i < 4; i++) m = max(m, leaf(p, a + float(i) * 1.7 + 0.4 * float(i / 2), r)); return m; }\n"
        + "void main() {\n"
        + " vec2 p = vUv, size = uPlate.zw; int kind = int(uPlate.x);\n"
        + " vec2 w = p + (vec2(noise(p * 9.0), noise(p * 9.0 + 40.0)) - 0.5) * 0.035;\n"
        + " vec3 c = uBase.rgb; float seed = uPlate.y;\n"
        // The coat was dipped by hand: a little thicker here and there.
        + " c *= 0.965 + 0.07 * fbm(p * 0.35 + seed);\n"
        + " float ink = 0.0;\n"
        // Cobalt lines by hand along the edge, with a row of dabs between them.
        + " if (kind == 1) { vec2 n = min(w, size - w); float R = 1.1; vec2 k = R - n; float q = k.x > 0.0 && k.y > 0.0 ? R - length(k) : min(n.x, n.y); ink = (1.0 - smoothstep(0.045, 0.07, abs(q - 0.50))) * 0.9; ink = max(ink, (1.0 - smoothstep(0.018, 0.04, abs(q - 0.98))) * 0.8); float along = n.x < n.y ? w.y : w.x; vec2 u = vec2((fract(along * 1.9) - 0.5) / 1.9, q - 0.74); u = vec2(u.x + u.y * 0.7, u.y - u.x * 0.2); ink = max(ink, (1.0 - smoothstep(0.075, 0.105, length(u * vec2(1.0, 0.62)))) * 0.75 * step(0.9, max(n.x, n.y))); }\n"
        + " if (kind == 2) { vec2 g = abs(fract(w * 0.5) - 0.5) * 2.0; float a = step(0.5, g.x), b = step(0.5, g.y); ink = (a + b) * 0.16; }\n"
        + " if (kind == 3) { vec2 q = w * 5.2; ivec2 i = ivec2(floor(q)); float best = 0.0; for (int y = -1; y < 2; y++) for (int x = -1; x < 2; x++) { ivec2 n = i + ivec2(x, y); float r = hash(n + int(seed)); vec2 at = vec2(n) + vec2(hash(n + 31), hash(n + 57)); float s = 0.03 + 0.17 * r * r * r; best = max(best, 1.0 - smoothstep(s, s + 0.12, length(q - at))); } ink = best * (0.95 - 0.55 * step(uBase.r + uBase.g + uBase.b, 1.1)); }\n"
        + " if (kind == 4) { float d = abs(length(w - size * vec2(0.5, 0.5)) - 3.6); ink = (1.0 - smoothstep(0.10, 0.13, d)) * 0.8; d = abs(length(w - size * vec2(0.5, 0.5)) - 3.25); ink = max(ink, (1.0 - smoothstep(0.03, 0.05, d)) * 0.8); }\n"
        + " if (kind == 5) { float s = abs(fract(w.y * 0.32 + 0.06 * sin(w.x * 1.1 + seed)) - 0.5); ink = (1.0 - smoothstep(0.10, 0.125, s)) * 0.30; }\n"
        // Stencil paint is thin at places and never quite covers.
        + " ink *= 0.80 + 0.30 * fbm(p * 5.0); c = mix(c, uInk.rgb, clamp(ink, 0.0, 1.0) * uInk.a);\n"
        // The rim, rolled over a wire.
        + " vec2 e = min(p, size - p); float R = 0.9; vec2 k = R - e; float d = k.x > 0.0 && k.y > 0.0 ? R - length(k) : min(e.x, e.y); d += (noise(p * 2.2) - 0.5) * 0.03;\n"
        + " float rim = 1.0 - smoothstep(0.235, 0.265, d); vec3 rc = uRim.rgb; float t = clamp(d / 0.25, -0.1, 1.0);\n"
        + " float slope = (0.5 - t) * 2.0; bool up = e.x < e.y ? p.x < size.x * 0.5 : p.y < size.y * 0.5; float lit = 0.92 + 0.38 * (up ? slope : -slope);\n"
        + " rc *= lit; rc += pow(max(0.0, 1.0 - abs(t - (up ? 0.30 : 0.72)) * 5.0), 2.0) * (up ? 0.5 : 0.10);\n"
        + " c *= 1.0 - 0.28 * (1.0 - smoothstep(0.24, 0.62, d)) * (up ? 1.0 : 0.55);\n"
        + " c = mix(c, rc, rim);\n"
        // Small chips on the rim and dark hairlines, as on anything that was used.
        + " float ch = fbm(p * 3.1 + seed * 3.0) + (rim > 0.5 ? 0.02 : -0.30); float edge = smoothstep(0.70, 0.715, ch); c = mix(c, vec3(0.10, 0.11, 0.14), edge); c = mix(c, vec3(0.30, 0.27, 0.26), smoothstep(0.735, 0.75, ch));\n"
        + " float sc = noise(vec2(p.x * 0.9 + p.y * 0.4, p.y * 1.1 - p.x * 0.6) * 1.0 + seed); vec2 l = vec2(p.x * 0.96 + p.y * 0.27, p.y * 0.96 - p.x * 0.27); float hair = noise(vec2(l.x * 0.7, l.y * 40.0)); c *= 1.0 - 0.05 * smoothstep(0.86, 0.93, hair) * smoothstep(0.45, 0.7, sc);\n"
        // Light lies across the glossy coat in one soft bank.
        + " float bank = p.x * 0.80 + p.y * 0.60 + (fbm(p * 0.5 + seed) - 0.5) * 1.6; float shine = smoothstep(4.6, 5.6, bank) * (1.0 - smoothstep(6.4, 7.8, bank));\n"
        + " c += (vec3(1.0) - c) * shine * uRim.a * 0.42 * (1.0 - rim);\n"
        + " o = vec4(c, 1.0) * smoothstep(-0.02, 0.01, d);\n"
        + "}";

    /** The plate with what has happened on it: rust, water, the shine of a closing ring. The mask holds rust, water, shine, ring colour. */
    private static final String GROUND = HEAD
        + "uniform sampler2D uPlateMap; uniform sampler2D uMask; uniform vec4 uField; uniform vec4 uTime;\n"
        + "void main() {\n"
        + " vec2 p = vUv, uv = p / uField.xy; vec4 m = texture(uMask, uv);\n"
        + " float n = fbm(p * 2.6), f = fbm(p * 9.0 + 4.0);\n"
        + " vec2 px = vec2(1.0) / uField.zw;\n"
        + " float wl = m.g + (noise(p * 3.0) - 0.5) * 0.10; float wx = texture(uMask, uv + vec2(px.x, 0.0)).g - texture(uMask, uv - vec2(px.x, 0.0)).g, wy = texture(uMask, uv + vec2(0.0, px.y)).g - texture(uMask, uv - vec2(0.0, px.y)).g;\n"
        + " float wet = smoothstep(0.47, 0.50, wl); vec2 grad = vec2(wx, wy); float shore = 1.0 - smoothstep(0.50, 0.66, wl);\n"
        // The plate under water is seen a little moved.
        + " vec2 rip = vec2(noise(p * 2.3 + uTime.x * 0.35), noise(p * 2.3 + 20.0 - uTime.x * 0.31)) - 0.5;\n"
        + " vec3 c = texture(uPlateMap, uv + wet * (rip * 0.012 - grad * 0.02)).rgb; float whole = texture(uPlateMap, uv).a;\n"
        // Rust: a dark heart, orange around it, and a thin tide line where it ends.
        + " float r = m.r * 1.15 + (n - 0.5) * 0.62 + (f - 0.5) * 0.22; float stain = smoothstep(0.30, 0.56, r);\n"
        + " vec3 rust = mix(vec3(0.86, 0.50, 0.20), vec3(0.62, 0.25, 0.07), smoothstep(0.50, 0.95, r)); rust = mix(rust, vec3(0.27, 0.10, 0.045), smoothstep(0.98, 1.35, r + (f - 0.5) * 0.5));\n"
        + " vec3 soaked = c * mix(vec3(1.0), rust * 1.12, stain * 0.93); soaked = mix(soaked, rust * (0.72 + 0.5 * f), smoothstep(0.62, 1.05, r) * 0.80);\n"
        + " float tide = smoothstep(0.27, 0.33, r) * (1.0 - smoothstep(0.33, 0.44, r)); soaked *= 1.0 - tide * vec3(0.10, 0.22, 0.34); c = soaked;\n"
        // Water stands on enamel in a thick edge.
        + " float rimw = wet * shore; vec2 g = normalize(grad + 1e-4); float to = dot(g, vec2(0.64, 0.77));\n"
        + " vec3 sea = mix(c * vec3(0.55, 0.80, 0.92), vec3(0.20, 0.47, 0.62), 0.42); float deep = smoothstep(0.5, 1.0, wl); sea = mix(sea, vec3(0.10, 0.33, 0.50), 0.30 * deep);\n"
        + " float w1 = noise(p * 1.7 + vec2(uTime.x * 0.30, uTime.x * 0.13)), w2 = noise(p * 1.9 + vec2(9.0 - uTime.x * 0.21, uTime.x * 0.26)); float web = 1.0 - smoothstep(0.0, 0.055, abs(w1 - w2)); sea += web * vec3(0.16, 0.19, 0.18) * smoothstep(0.5, 0.75, wl);\n"
        + " sea *= 1.0 - 0.34 * rimw * max(0.0, to); sea += rimw * max(0.0, -to) * 0.40 * smoothstep(0.52, 0.56, wl) + rimw * max(0.0, to) * 0.22 * smoothstep(0.60, 0.66, wl);\n"
        + " float under = smoothstep(0.40, 0.49, texture(uMask, uv - vec2(0.05, 0.065) / uField.xy).g + (noise(p * 3.0) - 0.5) * 0.10) * (1.0 - wet); c *= 1.0 - 0.30 * under;\n"
        + " c = mix(c, sea, wet);\n"
        // A ring that is closing: the enamel begins to gleam inside.
        + " float ring = m.b; float sweep = smoothstep(0.35, 0.0, abs(fract((p.x + p.y) * 0.12 - uTime.x * 0.55) - 0.5)); vec3 gl = m.a > 0.5 ? vec3(1.0, 0.98, 0.86) : vec3(0.95, 0.38, 0.10);\n"
        + " c = mix(c, gl, ring * (0.34 + 0.40 * sweep));\n"
        + " c *= uTime.y; o = (vec4(c, 1.0)) * whole;\n"
        + "}";

    /** One splinter of iron. vOne: colour and how much is seen; vTwo: standing up, glint, matt. */
    private static final String SPLINTER = HEAD
        + "void main() { float x = vUv.x, y = vUv.y; float w = (1.0 - x * x * 0.75) * (0.86 + 0.14 * sin(x * 7.0 + vTwo.a * 40.0)); float a = 1.0 - smoothstep(0.62, 1.0, abs(y) / max(0.05, w)); a *= 1.0 - smoothstep(0.93, 1.0, abs(x));\n"
        + " vec2 side = vec2(-vTurn.y, vTurn.x); float s = dot(side, vec2(-0.58, -0.70)); float yy = y / max(0.05, w); float lit = 0.62 + 0.75 * max(0.0, s * yy) - 0.30 * max(0.0, -s * yy) + vTwo.r * 0.55 * x;\n"
        + " float gl = pow(max(0.0, 1.0 - abs(yy - s * 0.75)), 3.0) * pow(abs(s), 1.5) * (1.0 - vTwo.b);\n"
        + " vec3 c = vOne.rgb * lit + vec3(0.92, 0.96, 1.0) * gl * (0.42 + vTwo.g); o = vec4(c, 1.0) * a * vOne.a; }";
    private static final String DARK = HEAD
        + "void main() { float a = (1.0 - smoothstep(0.2, 1.0, abs(vUv.y))) * (1.0 - smoothstep(0.75, 1.0, abs(vUv.x))); o = vec4(vOne.rgb, 1.0) * a * vOne.a; }";

    /** An iron thing. vOne: rust, light, flash, seen; vTwo: shadow only, how blurred. */
    private static final String THING = HEAD
        + "uniform sampler2D uRelief; uniform sampler2D uColour; uniform vec4 uRoom;\n"
        + "void main() {\n"
        + " if (vTwo.r > 0.5) { float a = textureLod(uRelief, vUv, vTwo.g * 8.0).a; o = vec4(0.05, 0.05, 0.09, 1.0) * a * vOne.a * 0.55; o.rgb *= 0.5; return; }\n"
        + " vec4 n = texture(uRelief, vUv, -0.5); if (n.a < 0.01) { o = vec4(0.0); return; } vec4 k = texture(uColour, vUv, -0.5) / n.a; vec3 q = n.rgb / n.a;\n"
        + " vec2 t = q.xy * 2.0 - 1.0; vec2 r = vec2(vTurn.x * t.x - vTurn.y * t.y, vTurn.y * t.x + vTurn.x * t.y); float z = sqrt(max(0.0, 1.0 - dot(r, r)));\n"
        + " vec2 cell = vUv * vec2(textureSize(uRelief, 0)) / 512.0; float g = fbm(cell * 5.0), h = fbm(cell * 21.0);\n"
        + " float wool = 1.0 - smoothstep(0.02, 0.10, k.a);\n"
        + " float cover = smoothstep(0.0, 0.10, vOne.r * 1.16 - 0.06 - (g * 0.62 + (1.0 - q.z) * 0.38)); cover *= 1.0 - wool * 0.75;\n"
        + " vec3 rust = mix(vec3(0.78, 0.36, 0.11), vec3(0.36, 0.13, 0.05), smoothstep(0.35, 0.68, h)); vec3 col = mix(k.rgb, rust, cover); float pol = k.a * (1.0 - cover);\n"
        + " float d = max(0.0, dot(vec3(r, z), normalize(vec3(-0.50, -0.60, 0.62)))); float sky = 0.5 - 0.5 * r.y;\n"
        // What polished iron mirrors: a bright window and a dark room.
        + " vec2 m = r * 2.0; float win = smoothstep(0.55, 0.0, abs(m.x + 0.75 + 0.2 * m.y)) * smoothstep(0.75, 0.1, abs(m.y + 0.85)); float back = smoothstep(0.35, 0.0, abs(length(m - vec2(0.7, 0.9)) - 0.25)) * 0.22;\n"
        + " vec3 c = col * (0.34 + 0.86 * d + 0.22 * sky) * mix(0.55, 1.0, q.z) + (vec3(1.0, 0.98, 0.94) * win * 0.85 + vec3(0.55, 0.65, 0.85) * back) * pol;\n"
        + " c = c * (0.55 + 0.9 * vOne.g) + vOne.b * vec3(1.0, 0.95, 0.80); o = vec4(c, 1.0) * n.a * vOne.a; }";

    private static final String WORDS = HEAD
        + "uniform sampler2D uSheet;\n"
        + "void main() { float a = texture(uSheet, vUv).r; float e = fwidth(a) * 0.8 + 0.02; a = smoothstep(0.5 - e, 0.5 + e, a) * vOne.a; o = vec4(vOne.rgb, 1.0) * a; }";
    private static final String PLAIN = HEAD + "void main() { o = vec4(vOne.rgb, 1.0) * vOne.a; }";
    /** A small enamel plate, a disc or a ring: vUv in pixels from the middle; vTwo: kind, corner, border; vTurn: half size. */
    private static final String SIGN = HEAD
        + "uniform vec4 uEdge; void main() { vec2 q = abs(vUv) - vTurn + uEdge.x; float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - uEdge.x; bool plate = uEdge.z > 0.5; if (plate) { vec2 k = abs(vUv) - vTurn; d = max(max(k.x, k.y), uEdge.x * 0.85 - length(k)); } d += (noise(vAt * 0.02) - 0.5) * 1.5;\n"
        + " float aa = 1.0 - smoothstep(-0.75, 0.75, d); float b = uEdge.y; float up = -(vUv.x / vTurn.x * 0.45 + vUv.y / vTurn.y * 0.9);\n"
        + " vec3 c = vOne.rgb * (0.97 + 0.06 * fbm(vAt * 0.011)); c += (1.0 - c) * 0.16 * smoothstep(0.15, 0.0, abs(vUv.x / vTurn.x * 0.3 + vUv.y / vTurn.y + 0.55));\n"
        + " vec3 r = vTwo.rgb * (0.95 + 0.30 * up) + smoothstep(b * 0.35, 0.0, abs(d + b * 0.62)) * 0.45 * max(0.0, up);\n"
        // A real enamel sign: a dark edge, a thin painted line, two screws, and chips where it was knocked.
        + " if (plate) { float e = smoothstep(-b * 0.62 - 0.7, -b * 0.62 + 0.7, d), ln = smoothstep(b * 0.24 + 0.7, b * 0.24 - 0.2, abs(d + b * 1.75)); c *= 1.0 - 0.10 * smoothstep(-b * 5.0, 0.0, d); c = mix(c, vTwo.rgb, max(e, ln * 0.92));\n"
        + "  if (vTurn.x > vTurn.y * 2.4 && vTurn.x > b * 26.0) { vec2 sc = vec2(abs(vUv.x) - vTurn.x + b * 4.6, vUv.y); float r = length(sc); float R = b * 1.25; vec3 m = vec3(0.60, 0.61, 0.63) * (1.0 - 0.45 * (sc.x + sc.y) / R * sign(1.0)); m *= 1.0 - 0.6 * smoothstep(0.8, 0.0, abs(sc.x * 0.8 - sc.y * 0.6) - b * 0.12); c *= 1.0 - 0.35 * smoothstep(R * 1.9, R, r); c = mix(c, m, smoothstep(R + 0.7, R - 0.7, r)); }\n"
        + "  float ed = smoothstep(-b * 3.2, 0.0, d), kn = fbm(vAt * 0.045 / max(0.5, b * 0.22)) + ed * 0.17 - (1.0 - smoothstep(-b * 5.0, -b * 3.2, d)); c = mix(c, vec3(0.52, 0.24, 0.09), smoothstep(0.80, 0.815, kn)); c = mix(c, vec3(0.13, 0.12, 0.14), smoothstep(0.825, 0.84, kn)); o = vec4(c, 1.0) * aa * vOne.a; return; }\n"
        + " float inb = smoothstep(-b - 0.75, -b + 0.75, d); c *= 1.0 - 0.22 * smoothstep(-b * 2.4, -b, d) * (1.0 - inb); c = mix(c, r, inb);\n"
        + " float ch = fbm(vAt * 0.055) + inb * 0.05; c = mix(c, vec3(0.13, 0.13, 0.16), smoothstep(0.765, 0.785, ch) * uEdge.w);\n"
        + " float sh = (1.0 - smoothstep(-2.0, b * 1.6 + 6.0, d)) * 0.0; o = vec4(c, 1.0) * aa * vOne.a; }";

    public final Gl gl;
    private final int plate, ground, splinter, dark, thing, words, plain, sign;
    private final int[] screen = new int[8];
    private final int pPlate, pBase, pInk, pRim, gMap, gMask, gField, gTime, tRelief, tColour, wSheet, sEdge;
    public int w, h;
    private int[] d = new int[32 * 6000];
    private int n;
    private int relief, colour;
    public static final int CELL = 512;
    private int across, down;

    public Draw(Gl gl) {
        this.gl = gl;
        int[] p = {plate = gl.program(V, PLATE), ground = gl.program(V, GROUND), splinter = gl.program(V, SPLINTER), dark = gl.program(V, DARK), thing = gl.program(V, THING), words = gl.program(V, WORDS), plain = gl.program(V, PLAIN), sign = gl.program(V, SIGN)};
        for (int i = 0; i < p.length; i++) screen[i] = gl.uniform(p[i], "uScreen");
        pPlate = gl.uniform(plate, "uPlate"); pBase = gl.uniform(plate, "uBase"); pInk = gl.uniform(plate, "uInk"); pRim = gl.uniform(plate, "uRim");
        gMap = gl.uniform(ground, "uPlateMap"); gMask = gl.uniform(ground, "uMask"); gField = gl.uniform(ground, "uField"); gTime = gl.uniform(ground, "uTime");
        tRelief = gl.uniform(thing, "uRelief"); tColour = gl.uniform(thing, "uColour"); wSheet = gl.uniform(words, "uSheet"); sEdge = gl.uniform(sign, "uEdge");
    }

    /** The atlas of iron things; both pictures come with clear colours that are multiplied in here, so that small sizes have clean edges. */
    public void things(byte[] n, byte[] c, int tw, int th) {
        for (int i = 0; i < n.length; i += 4) {
            int a = n[i + 3] & 255;
            for (int k = 0; k < 4; k++) { if (k < 3) n[i + k] = (byte) ((n[i + k] & 255) * a / 255); c[i + k] = (byte) ((c[i + k] & 255) * a / 255); }
        }
        relief = gl.texture(tw, th, n, true); colour = gl.texture(tw, th, c, true);
        across = tw / CELL; down = th / CELL;
    }

    public void size(int w, int h) { this.w = w; this.h = h; }
    public static int rgba(int rgb, float a) { return Math.max(0, Math.min(255, Math.round(a * 255))) << 24 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255; }
    public static int four(float a, float b, float c, float d) { return b8(a) | b8(b) << 8 | b8(c) << 16 | b8(d) << 24; }
    private static int b8(float f) { return Math.max(0, Math.min(255, Math.round(f * 255))); }

    private void use(int which, int program) { flush(); gl.use(program); gl.set4(screen[which], 2f / w, 2f / h, 1, 0); }
    private void corner(float x, float y, float u, float v, float c, float s, int one, int two) {
        int o = n * 8;
        d[o] = Float.floatToRawIntBits(x); d[o + 1] = Float.floatToRawIntBits(y); d[o + 2] = Float.floatToRawIntBits(u); d[o + 3] = Float.floatToRawIntBits(v);
        d[o + 4] = Float.floatToRawIntBits(c); d[o + 5] = Float.floatToRawIntBits(s); d[o + 6] = one; d[o + 7] = two;
        n++;
    }
    private void room() { if ((n + 4) * 8 > d.length) d = java.util.Arrays.copyOf(d, d.length * 2); }
    private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float c, float s, int one, int two) {
        room();
        corner(x0, y0, u0, v0, c, s, one, two); corner(x1, y0, u1, v0, c, s, one, two); corner(x1, y1, u1, v1, c, s, one, two); corner(x0, y1, u0, v1, c, s, one, two);
    }
    public void flush() { if (n > 0) gl.quads(d, n); n = 0; }

    /** Paints a plate once into a picture of its own. */
    public void plate(int[] into, int tw, int th, Plate p, float fw, float fh) {
        flush(); gl.into(into[0], tw, th); gl.use(plate);
        gl.set4(screen[0], 2f / tw, 2f / th, -1, 0);
        gl.set4(pPlate, p.kind, p.seed, fw, fh); c4(pBase, p.base, 1); c4(pInk, p.ink, p.strength); c4(pRim, p.rim, p.shine);
        quad(0, 0, tw, th, 0, 0, fw, fh, 1, 0, -1, -1); flush();
        gl.into(-1, 0, 0);
    }
    private void c4(int at, int rgb, float a) { gl.set4(at, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, a); }

    /** A piece of enamel as it is, from x, y on, one unit being s wide. */
    public void sheet(int map, float x, float y, float s, float fw, float fh, float light) { if (blank < 0) blank = gl.texture(1, 1, new byte[4], false); ground(map, blank, 1, 1, x, y, s, fw, fh, 0, light); }
    private int blank = -1;
    public void ground(int map, int mask, int mw, int mh, float x, float y, float s, float fw, float fh, float time, float light) {
        flush(); gl.use(ground); gl.set4(screen[1], 2f / w, 2f / h, 1, 0);
        gl.bind(0, map); gl.setSampler(gMap, 0); gl.bind(1, mask); gl.setSampler(gMask, 1);
        gl.set4(gField, fw, fh, mw, mh); gl.set4(gTime, time, light, 0, 0);
        quad(x, y, x + fw * s, y + fh * s, 0, 0, fw, fh, 1, 0, -1, -1); flush();
    }

    public void splinters() { use(2, splinter); }
    public void shadows() { use(3, dark); }
    /** x, y: middle; c, s: direction; l, t: half length and half thickness. */
    public void splinter(float x, float y, float c, float s, float l, float t, int one, int two) {
        room();
        float ax = c * l, ay = s * l, bx = -s * t, by = c * t;
        corner(x - ax - bx, y - ay - by, -1, -1, c, s, one, two); corner(x + ax - bx, y + ay - by, 1, -1, c, s, one, two);
        corner(x + ax + bx, y + ay + by, 1, 1, c, s, one, two); corner(x - ax + bx, y - ay + by, -1, 1, c, s, one, two);
    }

    public void things() { use(4, thing); gl.bind(0, relief); gl.setSampler(tRelief, 0); gl.bind(1, colour); gl.setSampler(tColour, 1); }
    /** r: half size in pixels; a: turned by; sx, sy: squeezed. */
    public void thing(int id, float x, float y, float r, float a, float sx, float sy, float rust, float light, float flash, float seen) { put(id, x, y, r, a, sx, sy, four(rust, light * 0.5f, flash, seen), 0); }
    public void thingShadow(int id, float x, float y, float r, float a, float sx, float sy, float soft, float seen) { put(id, x, y, r, a, sx, sy, four(0, 0, 0, seen), four(1, soft / 8, 0, 0)); }
    private void put(int id, float x, float y, float r, float a, float sx, float sy, int one, int two) {
        room();
        float c = (float) Math.cos(a), s = (float) Math.sin(a), u = id % across / (float) across, v = id / across / (float) down, us = 1f / across, vs = 1f / down;
        for (int i = 0; i < 4; i++) {
            float px = (i == 1 || i == 2 ? 1 : -1), py = i > 1 ? 1 : -1, qx = px * r * sx, qy = py * r * sy;
            corner(x + qx * c - qy * s, y + qx * s + qy * c, u + (px * 0.499f + 0.5f) * us, v + (py * 0.499f + 0.5f) * vs, c, s, one, two);
        }
    }

    public void beginWords(int sheet) { use(5, words); gl.bind(0, sheet); gl.setSampler(wSheet, 0); }
    public void letter(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int one) { quad(x0, y0, x1, y1, u0, v0, u1, v1, 1, 0, one, 0); }
    public void shade(float x0, float y0, float x1, float y1, int rgb, float a) { use(6, plain); int c = rgba(rgb, a); quad(x0, y0, x1, y1, 0, 0, 1, 1, 1, 0, c, c); flush(); }
    /** An enamel sign with a rolled border. */
    public void sign(float cx, float cy, float hw, float hh, float corner, float border, int base, int rim, float chips, float seen) { sign(cx, cy, hw, hh, corner, border, base, rim, chips, seen, 0); }
    /** style 1: a sign with cut corners, a painted line and screws. */
    public void sign(float cx, float cy, float hw, float hh, float corner, float border, int base, int rim, float chips, float seen, int style) {
        use(7, sign); gl.set4(sEdge, corner, border, style, chips);
        quad(cx - hw - 1, cy - hh - 1, cx + hw + 1, cy + hh + 1, -hw - 1, -hh - 1, hw + 1, hh + 1, hw, hh, rgba(base, seen), rgba(rim, 1)); flush();
    }
}
