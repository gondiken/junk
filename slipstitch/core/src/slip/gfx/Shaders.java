package slip.gfx;

/** All the shaders. Everything is thread: a normal, a direction the thread runs in, and a sheen across it. */
final class Shaders {
    private Shaders() { }

    static final String HEAD = "#version 300 es\nprecision highp float;\n";

    /** Light for one point of a thread. T runs along it. */
    private static final String LIGHT =
        "uniform vec4 uSun;\n"        // direction to the sun, strength of sheen
        + "uniform vec4 uSunCol;\n"   // colour of sunlit cloth
        + "uniform vec4 uShade;\n"    // colour of cloth in shadow
        + "uniform vec4 uFog;\n"      // colour, density
        + "uniform vec4 uEye;\n"
        + "vec3 thread(vec3 c, vec3 N, vec3 T, vec3 V, float occ, float sh, float gloss) {\n"
        + "  float l = clamp(dot(N, uSun.xyz) * 0.72 + 0.34, 0.0, 1.0) * (1.0 - sh);\n"
        + "  vec3 light = mix(uShade.rgb, uSunCol.rgb, l);\n"
        + "  light += 0.10 * uShade.rgb * clamp(N.y, 0.0, 1.0);\n"
        + "  vec3 H = normalize(uSun.xyz + V);\n"
        + "  float th = dot(T, H);\n"
        + "  float sp = pow(max(0.0, 1.0 - th * th), 24.0) * max(0.0, dot(N, H) * 0.7 + 0.3);\n"
        + "  c *= light * mix(0.40, 1.06, occ);\n"
        + "  c += (c * 0.7 + 0.12) * uSunCol.rgb * sp * gloss * uSun.w * (1.0 - 0.75 * sh) * occ;\n"
        + "  return c;\n}\n"
        + "vec3 haze(vec3 c, float d) { float f = 1.0 - exp(-pow(d * uFog.w, 1.6)); return mix(c, uFog.rgb, f); }\n";

    // ---- Snow ------------------------------------------------------------------------------------------------------

    static final String GROUND_V = HEAD
        + "in vec3 aPos; in vec3 aNrm; in vec2 aG; uniform mat4 uVP; uniform vec4 uChunk;\n"
        + "out vec3 vPos; out vec3 vNrm; out vec2 vG; out vec2 vMap;\n"
        + "void main() { vPos = aPos; vNrm = aNrm; vG = aG; vMap = vec2((aG.x + 46.0) / 92.0, (aG.y - uChunk.x) / 92.0);\n"
        + "  gl_Position = uVP * vec4(aPos, 1.0); }\n";

    static final String GROUND_F = HEAD + LIGHT
        + "in vec3 vPos; in vec3 vNrm; in vec2 vG; in vec2 vMap; out vec4 o;\n"
        + "uniform mediump sampler2DArray uStitch; uniform sampler2D uQuilt; uniform sampler2D uMap;\n"
        + "uniform vec4 uSnow, uSnow2, uDeep, uSeam, uSize;\n"  // cloth colours; w: patch contrast, thread contrast, deep-snow gloss, seam strength
        + "void main() {\n"
        + "  vec2 uv = vG * 0.25;\n"
        + "  vec4 t = texture(uStitch, vec3(uv, 0.0));\n"
        + "  vec4 k = texture(uStitch, vec3(uv, 1.0));\n"
        + "  vec2 mid = (k.rg * 2.0 - 1.0) * 0.25;\n"             // metres to the middle of this stitch
        + "  vec4 m = texture(uMap, vMap + mid / 92.0);\n"        // colour goes by whole stitches
        + "  vec4 q = texture(uQuilt, vG * 0.1);\n"
        + "  m.r *= 1.0 - smoothstep(43.0, 45.5, abs(vG.x));\n"
        + "  float off = m.g;\n"
        + "  vec2 dir = k.ba * 2.0 - 1.0; float dl = length(dir); dir = dl > 0.1 ? dir / dl : vec2(0.0, 1.0);\n"
        + "  float dist = length(uEye.xyz - vPos);\n"
        + "  float near = 1.0 - smoothstep(18.0, 60.0, dist);\n"
        + "  dir = mix(vec2(0.0, 1.0), dir, 0.1 + 0.9 * near);\n"
        + "  vec3 N = normalize(vNrm);\n"
        + "  vec3 T = normalize(vec3(dir.x, 0.0, dir.y) - N * dot(N, vec3(dir.x, 0.0, dir.y)));\n"
        + "  float far = 1.0 - smoothstep(70.0, 200.0, dist);\n"
        + "  vec2 pf = (q.rg * 2.0 - 1.0) * (1.0 - off) * 0.85 * far;\n"
        + "  vec2 nt = (t.rg * 2.0 - 1.0) * (0.36 + 0.22 * off) * (0.25 + 0.75 * near) + pf;\n"
        + "  N = normalize(N + vec3(nt.x, 0.0, nt.y));\n"
        + "  vec3 c = mix(uSnow.rgb, uSnow2.rgb, q.a * uSnow.w * (1.0 - off));\n"
        + "  c = mix(c, uDeep.rgb, off);\n"
        + "  c *= 1.0 + (t.a - 0.5) * uSnow2.w * (0.35 + 0.65 * near);\n"
        // Far off the snow is worked in longer stitches, or it would look bare.
        + "  float big = uSize.x > 1.5 ? 1.0 : smoothstep(45.0, 130.0, dist) * 0.8;\n"
        + "  vec4 t2 = texture(uStitch, vec3(vG * 0.25 / uSize.y, 0.0));\n"
        + "  c *= 1.0 + (t2.a - 0.5) * 0.20 * big;\n"
        + "  N = normalize(N + vec3(t2.r * 2.0 - 1.0, 0.0, t2.g * 2.0 - 1.0) * 0.38 * big);\n"
        + "  c *= mix(1.0, 0.80 + 0.26 * t2.b, big);\n"
        + "  c = mix(c, uSeam.rgb, q.b * uSeam.w * (1.0 - off) * far);\n"
        + "  c = mix(c, uDeep.rgb * 0.86, m.b * 0.8);\n"
        + "  float occ = mix(0.86, clamp(t.b * 0.95 + 0.22, 0.0, 1.0), 0.35 + 0.65 * near);\n"
        + "  vec3 V = normalize(uEye.xyz - vPos);\n"
        + "  o = vec4(haze(thread(c, N, T, V, occ, m.r, (0.55 + 0.3 * t.a) * (0.3 + 0.7 * near)), dist), 1.0);\n"
        + "}\n";

    // ---- Cloth things that stand about: one mesh, many copies --------------------------------------------------

    static final String PROP_V = HEAD
        + "in vec3 aPos; in vec3 aNrm; in vec3 aTan; in vec2 aUv; in vec4 aCol; in vec4 aAt; in vec4 aHow;\n"
        + "uniform mat4 uVP; uniform vec4 uPal[20]; uniform float uTime;\n"
        + "out vec3 vPos; out vec3 vNrm; out vec3 vTan; out vec2 vUv; out vec4 vCol; out float vCloth;\n"
        + "void main() {\n"
        + "  float s = aHow.x, cs = cos(aAt.w), sn = sin(aAt.w);\n"
        + "  mat3 r = mat3(cs, 0.0, -sn, 0.0, 1.0, 0.0, sn, 0.0, cs);\n"
        + "  vec3 p = r * aPos * s;\n"
        + "  float h = p.y;\n"
        + "  p.xz += aHow.zw * h * h * 0.06;\n"                                            // bent by a knock
        + "  p.x += sin(uTime * 1.3 + aAt.x * 0.3 + aAt.z * 0.2) * h * h * 0.0011 * step(0.0, aHow.y);\n"
        + "  vPos = p + aAt.xyz; vNrm = r * aNrm; vTan = r * aTan; vUv = aUv;\n"
        + "  int i = int(aCol.x + 0.5);\n"
        + "  vec3 c = uPal[i].rgb;\n"
        + "  if (i >= 1 && i <= 3) c = mix(c, uPal[i == 3 ? 2 : i + 1].rgb, abs(aHow.y) * 0.7);\n"
        + "  if (i == 6 && aHow.y < -0.5) c = uPal[7].rgb;\n"
        + "  vCol = vec4(c * aCol.y, uPal[i].w); vCloth = aCol.z;\n"
        + "  gl_Position = uVP * vec4(vPos, 1.0); }\n";

    static final String PROP_F = HEAD + LIGHT
        + "in vec3 vPos; in vec3 vNrm; in vec3 vTan; in vec2 vUv; in vec4 vCol; in float vCloth; out vec4 o;\n"
        + "uniform mediump sampler2DArray uCloth; uniform float uClear;\n"
        + "void main() {\n"
        // What comes between the eye and the skier is unpicked, stitch by stitch.
        + "  if (smoothstep(uClear * 0.62, uClear, length(uEye.xyz - vPos)) < fract(52.98 * fract(dot(floor(gl_FragCoord.xy / 2.0), vec2(0.0671, 0.00584)))) * 0.99 + 0.005) discard;\n"
        + "  vec4 t = texture(uCloth, vec3(vUv, floor(vCloth + 0.5)));\n"
        + "  vec3 N = normalize(gl_FrontFacing ? vNrm : -vNrm), T = normalize(vTan), B = cross(N, T);\n"
        + "  vec2 n = t.rg * 2.0 - 1.0;\n"
        + "  N = normalize(N + (T * n.x + B * n.y) * 0.75);\n"
        + "  vec3 c = vCol.rgb * (0.88 + 0.24 * t.a);\n"
        + "  vec3 e = uEye.xyz - vPos; float d = length(e);\n"
        + "  vec3 r = thread(c, N, T, e / d, clamp(t.b * 1.15, 0.0, 1.0), 0.0, 0.8);\n"
        + "  o = vec4(haze(mix(r, c * 1.25, vCol.w), d), 1.0);\n"
        + "}\n";

    // ---- Skiers ------------------------------------------------------------------------------------------------

    static final String SKIER_V = HEAD
        + "in vec3 aPos; in vec3 aNrm; in vec3 aTan; in vec2 aUv; in vec2 aInfo; in vec2 aW;\n"
        + "uniform mat4 uVP; uniform vec4 uB[45]; uniform vec4 uFlat; uniform vec4 uFlatN; uniform float uFlex;\n"
        + "out vec3 vPos; out vec3 vNrm; out vec3 vTan; out vec2 vUv; out vec3 vRest; flat out vec2 vPart;\n"
        + "vec3 by(int b, vec4 p) { return vec3(dot(uB[b * 3], p), dot(uB[b * 3 + 1], p), dot(uB[b * 3 + 2], p)); }\n"
        + "void main() {\n"
        + "  int k = int(aInfo.y + 0.5); int a = k & 15, b = (k >> 4) & 15, c = (k >> 8) & 15;\n"
        + "  float w3 = max(0.0, 1.0 - aW.x - aW.y);\n"
        + "  int part = int(aInfo.x + 0.5); vPart = vec2(float(part & 15), float(part >> 4));\n"
        + "  vec4 p = vec4(aPos, 1.0);\n"
        + "  if ((part & 15) == 10) p.y += uFlex * p.z * p.z;\n"
        + "  vec3 q = by(a, p) * aW.x + by(b, p) * aW.y + by(c, p) * w3;\n"
        + "  vec4 n = vec4(aNrm, 0.0), t = vec4(aTan, 0.0);\n"
        + "  vNrm = by(a, n) * aW.x + by(b, n) * aW.y + by(c, n) * w3;\n"
        + "  vTan = by(a, t) * aW.x + by(b, t) * aW.y + by(c, t) * w3;\n"
        + "  if (uFlat.w > 0.5) { float h = dot(q - uFlatN.xyz * uFlatN.w, uFlatN.xyz); q -= uFlat.xyz * (h - 0.01) / dot(uFlat.xyz, uFlatN.xyz); }\n"
        + "  vPos = q; vUv = aUv; vRest = aPos;\n"
        + "  gl_Position = uVP * vec4(q, 1.0); }\n";

    static final String SKIER_F = HEAD + LIGHT
        + "in vec3 vPos; in vec3 vNrm; in vec3 vTan; in vec2 vUv; in vec3 vRest; flat in vec2 vPart; out vec4 o;\n"
        + "uniform mediump sampler2DArray uCloth; uniform vec4 uCol[16]; uniform vec4 uCol2[16]; uniform float uShadow; uniform float uDim; uniform float uClear;\n"
        // The motifs worked into the clothes: how much of the second colour shows. u runs round, v up.
        + "float motif(float kind, vec2 p) {\n"
        + "  if (kind < 0.5) return 0.0;\n"
        + "  if (kind < 1.5) return step(abs(p.y), 0.055);\n"                                                  // a band
        + "  if (kind < 2.5) { float z = abs(fract(p.x * 2.0) - 0.5) * 0.16; return step(abs(p.y - z + 0.04), 0.036); }\n"  // zigzag
        + "  if (kind < 3.5) return step(0.5, fract(p.y * 6.2));\n"                                            // stripes
        + "  if (kind < 4.5) return step(0.0, p.y);\n"                                                          // two halves
        + "  if (kind < 5.5) { vec2 g = vec2(p.x * 4.0, p.y * 7.0); g = abs(fract(g) - 0.5); return step(g.x + g.y, 0.36); }\n" // diamonds
        + "  if (kind < 6.5) { float z = abs(fract(p.x * 5.0) - 0.5); float r = fract(p.y * 7.5); return step(r, 0.16) + step(abs(r - 0.58 - (z - 0.25) * 0.5), 0.09); }\n" // folk knit
        + "  if (kind < 7.5) { vec2 g = vec2(p.x * 5.0, p.y * 9.0); g.x += 0.5 * mod(floor(g.y), 2.0); g = fract(g) - 0.5; return step(dot(g, g), 0.055); }\n" // dots
        + "  if (kind < 8.5) { vec2 g = vec2(fract(p.x * 2.0) - 0.5, p.y * 3.2); float a = atan(g.y, g.x); return step(length(g), 0.22 + 0.13 * cos(a * 8.0)); }\n" // star
        + "  if (kind < 9.5) return step(0.72, fract(p.y * 9.0)) * step(-0.12, p.y);\n"                       // pin stripes
        + "  { float z = fract(p.x * 1.0 + 0.5) - 0.5; return smoothstep(0.02, 0.0, abs(abs(z) * 0.62 - p.y - 0.06) - 0.045); }\n" // great chevron
        + "}\n"
        + "void main() {\n"
        // A rival right in front of the eye must not hide you.
        + "  if (uShadow == 0.0 && smoothstep(uClear * 0.62, uClear, length(uEye.xyz - vPos)) < fract(52.98 * fract(dot(floor(gl_FragCoord.xy / 2.0), vec2(0.0671, 0.00584)))) * 0.99 + 0.005) discard;\n"
        + "  if (uShadow > 0.0) { o = vec4(uShade.rgb * 0.92, uShadow); return; }\n"
        + "  int part = int(vPart.x + 0.5); float cloth = vPart.y;\n"
        + "  vec2 sc = cloth < 0.5 ? vec2(1.0, 4.6) : cloth < 1.5 ? vec2(1.0, 4.4) : cloth < 2.5 ? vec2(1.4, 6.0) : vec2(1.0, 4.0);\n"
        + "  if (part == 10) sc = vec2(1.0, 1.0);\n"
        + "  vec4 t = texture(uCloth, vec3(vUv * sc, cloth));\n"
        + "  vec3 N = normalize(vNrm), T = normalize(vTan), B = cross(N, T);\n"
        + "  vec2 n = t.rg * 2.0 - 1.0;\n"
        + "  N = normalize(N + (T * n.x + B * n.y) * 0.62);\n"
        + "  vec4 c1 = uCol[part], c2 = uCol2[part];\n"
        + "  float base = part == 0 ? 1.20 : part == 2 ? 0.62 : part == 8 ? 1.70 : part == 4 ? 0.90 : part == 3 ? 0.18 : 1.4;\n"
        + "  vec2 rep = part == 2 || part == 3 || part == 4 ? vec2(0.5) : vec2(1.0);\n"
        + "  float m = part == 10 ? motif(c1.w, vec2(vRest.x * 3.0, vRest.z * 0.55)) : motif(c1.w, vec2(vUv.x * 0.5 * rep.x, vRest.y - base));\n"
        + "  vec3 c = mix(c1.rgb, c2.rgb, clamp(m, 0.0, 1.0)) * (0.90 + 0.20 * t.a);\n"
        + "  if (part == 6) { float s = smoothstep(-0.02, 0.05, vRest.y - 1.59 + vRest.x * 0.35); c = mix(c1.rgb, c2.rgb, s) * (0.9 + 0.2 * t.a); }\n"
        + "  if (part == 5 && vRest.z > 0.06) {\n"                                                             // cheeks and a sewn smile
        + "    vec2 f = vec2(abs(vRest.x), vRest.y - 1.575);\n"
        + "    c = mix(c, vec3(0.86, 0.42, 0.36), 0.55 * smoothstep(0.034, 0.016, length(f - vec2(0.070, -0.045))));\n"
        + "    float sm = abs(length(vec2(vRest.x, f.y + 0.040)) - 0.046); if (f.y < -0.062 && sm < 0.006) c = vec3(0.42, 0.16, 0.16);\n"
        + "  }\n"
        + "  vec3 e = uEye.xyz - vPos; float d = length(e); vec3 V = e / d;\n"
        + "  vec3 r = thread(c, N, T, V, clamp(t.b * 1.18, 0.0, 1.0), 0.0, part == 6 ? 2.2 : 1.0);\n"
        + "  r += uSunCol.rgb * c * 0.35 * pow(1.0 - clamp(dot(normalize(vNrm), V), 0.0, 1.0), 3.0);\n"
        + "  o = vec4(haze(r, d), 1.0);\n"
        + "}\n";

    // ---- Lines of thread on the snow ---------------------------------------------------------------------------

    static final String TRAIL_V = HEAD
        + "in vec3 aPos; in vec4 aInfo; in vec3 aCol; uniform mat4 uVP; out vec3 vPos; out vec4 vInfo; out vec3 vCol;\n"
        + "void main() { vPos = aPos; vInfo = aInfo; vCol = aCol; gl_Position = uVP * vec4(aPos, 1.0); }\n";

    /** aInfo: across -1..1, metres along, skid 0..1, strength; strength over 1 is a single tacked line. */
    static final String TRAIL_F = HEAD + LIGHT
        + "in vec3 vPos; in vec4 vInfo; in vec3 vCol; out vec4 o; uniform mediump sampler2DArray uCloth; uniform float uWide;\n"
        + "void main() {\n"
        + "  float x = vInfo.x * 0.46, l = vInfo.y, sk = vInfo.z, a, h, d = length(uEye.xyz - vPos);\n"
        + "  vec3 T, N;\n"
        + "  float px = max(fwidth(x), 0.002);\n"
        + "  if (vInfo.w > 1.0) {\n"
        + "    float w = 0.055, f = fract(l * 0.9), e = min(f, 0.62 - f) / 0.9; if (e < 0.0) discard;\n"
        + "    float r = length(vec2(x, max(0.0, w - e))) / w; if (r > 1.0) discard;\n"
        + "    N = normalize(vec3(-x / w * 0.9, 1.0, 0.0)); T = vec3(0.0, 0.0, 1.0); h = 1.0 - 0.4 * r; a = (vInfo.w - 1.0) * smoothstep(1.0, 0.8, r);\n"
        + "  } else {\n"
        + "    float c = abs(x) - 0.20, w = 0.055 * uWide + 0.13 * sk, r = abs(c) / w;\n"
        + "    float edge = smoothstep(w + 0.03 + px, w, abs(c));\n"
        + "    if (edge <= 0.0) discard;\n"
        + "    vec2 s = vec2(c * sign(x) * 3.0 + 0.5, l * 1.7 + c * 2.4 * (1.0 - sk));\n"
        + "    vec4 t = texture(uCloth, vec3(s, 0.0)); vec2 n = t.rg * 2.0 - 1.0;\n"
        + "    N = normalize(vec3(c / w * 1.15 * (r < 1.0 ? 1.0 : 0.0) + n.x * 0.6, 1.0, n.y * 1.1)); T = vec3(1.0, 0.0, 0.0);\n"
        + "    h = r < 1.0 ? clamp(t.b * 1.5 - 0.35, 0.0, 1.0) * (1.0 - 0.45 * r * r) : 0.0;\n"
        + "    a = vInfo.w * (r < 1.0 ? smoothstep(1.0 + px / w, 1.0 - px / w, r) : edge * 0.45);\n"
        + "  }\n"
        + "  vec3 c = thread(vCol, N, T, normalize(uEye.xyz - vPos), h, 0.0, 1.1);\n"
        + "  o = vec4(haze(c, d), a);\n"
        + "}\n";

    // ---- Tufts of stuffing, drawn as small curls ----------------------------------------------------------------

    static final String PUFF_V = HEAD
        + "in vec3 aPos; in vec4 aInfo; in vec4 aCol; uniform mat4 uVP; out vec2 vC; out vec4 vCol; out vec3 vPos; out float vTurn;\n"
        + "void main() { vC = aInfo.xy; vTurn = aInfo.z; vCol = aCol; vPos = aPos; gl_Position = uVP * vec4(aPos, 1.0); }\n";

    static final String PUFF_F = HEAD + LIGHT
        + "in vec2 vC; in vec4 vCol; in vec3 vPos; in float vTurn; out vec4 o; uniform mediump sampler2DArray uCloth;\n"
        + "void main() {\n"
        + "  float a = atan(vC.y, vC.x) + vTurn, r = length(vC) * (1.0 + 0.13 * sin(a * 5.0 + vTurn * 3.0) + 0.09 * sin(a * 11.0));\n"
        + "  if (r > 1.0) discard;\n"
        + "  vec4 t = texture(uCloth, vec3(vC * 0.22 + vTurn, 3.0));\n"
        + "  float up = 0.5 + 0.5 * vC.y;\n"
        + "  vec3 c = vCol.rgb * mix(uShade.rgb, vec3(1.0), 0.55 + 0.45 * up) * (0.92 + 0.22 * t.b);\n"
        + "  o = vec4(haze(c, length(uEye.xyz - vPos)), vCol.a * smoothstep(1.0, 0.55, r));\n"
        + "}\n";

    // ---- The far country, a finished piece of embroidery hung behind everything ----------------------------------

    static final String SKY_V = HEAD
        + "in vec2 aPos; uniform vec4 uRay[4]; out vec3 vRay;\n"
        + "void main() { vRay = uRay[0].xyz + uRay[1].xyz * aPos.x + uRay[2].xyz * aPos.y; gl_Position = vec4(aPos, 0.9999, 1.0); }\n";
    static final String SKY_F = HEAD
        + "in vec3 vRay; out vec4 o; uniform sampler2D uSky; uniform vec4 uSpan; uniform vec4 uAir;\n"
        + "void main() {\n"
        + "  float yaw = atan(-vRay.x * uSpan.w, vRay.z * uSpan.w), pitch = atan(vRay.y, length(vRay.xz));\n"
        + "  float down = uSpan.y - pitch / uSpan.z;\n"
        + "  vec3 c = mix(texture(uSky, vec2(0.5 + yaw / uSpan.x, down)).rgb, uAir.rgb, smoothstep(0.92, 0.99, down));\n"
        + "  o = vec4(mix(c, uAir.rgb, uAir.w * (0.45 + 0.55 * smoothstep(0.12, -0.12, pitch))), 1.0);\n"
        + "}\n";

    // ---- Flat things on the glass ----------------------------------------------------------------------------------

    static final String UI_V = HEAD
        + "in vec2 aPos; in vec2 aUv; in vec4 aCol; uniform vec4 uScreen; out vec2 vUv; out vec4 vCol;\n"
        + "void main() { vUv = aUv; vCol = aCol; gl_Position = vec4(aPos.x * uScreen.x - 1.0, 1.0 - aPos.y * uScreen.y, 0.0, 1.0); }\n";
    static final String UI_F = HEAD
        + "in vec2 vUv; in vec4 vCol; out vec4 o; uniform sampler2D uSheet;\n"
        + "void main() { vec4 t = texture(uSheet, vUv, -0.4); o = vec4(vCol.rgb * t.rgb, vCol.a * t.a); }\n";
}
