package gilt.gfx;

/** The shaders. One kind of matter runs through all of them: black lacquer with gold powder, red gold and shell under a paper window. */
final class Shade {
    private Shade() {}

    static final String HEAD =
        "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "uniform sampler2D uLight, uGrain;\nuniform vec4 uEye; uniform vec4 uGlow;\n"
        // What the room looks like in direction r: x sharp window, y soft light, z lamp.
        + "vec3 room(vec3 r) { vec2 p = r.xy / (1.0 + abs(r.z) + 0.0001); return texture2D(uLight, vec2(p.x, -p.y) * 0.5 + 0.5).xyz; }\n"
        + "vec3 pearl(float t) { return 0.78 + 0.22 * cos(6.2832 * (vec3(0.02, 0.34, 0.46) + t * vec3(1.0, 0.70, 0.62))); }\n"
        // c: how much gold, red gold and shell; g: grain at this place; n surface, v to the eye, base the lacquer's own colour.
        + "vec3 matter(vec3 c, vec4 g, vec3 n, vec3 v, vec3 base, float shade, float hue) {\n"
        + "  float edge = 0.10;\n"
        + "  float ng = dot(n, v);\n"
        + "  vec3 r = reflect(-v, n);\n"
        + "  vec3 e = room(r);\n"
        + "  float f = 0.045 + 0.95 * pow(1.0 - clamp(ng, 0.0, 1.0), 5.0);\n"
        + "  vec3 col = base * (0.30 + 0.85 * e.y + 0.4 * e.z) + vec3(1.0, 0.97, 0.90) * e.x * f * 2.6 + vec3(1.0, 0.75, 0.45) * e.z * f * 2.2;\n"
        + "  vec3 gn = normalize(n + vec3(g.x - 0.5, g.y - 0.5, 0.0) * 0.75);\n"
        + "  vec3 er = room(reflect(-v, gn));\n"
        + "  float lit = 0.40 + 1.05 * er.y + 0.40 * er.z + 0.55 * pow(g.y, 9.0) * (0.3 + er.y);\n"
        + "  float a = smoothstep(g.x - edge, g.x + edge, c.x * 1.2 - 0.10), b = smoothstep(g.x - edge, g.x + edge, c.y * 1.2 - 0.10);\n"
        + "  col = mix(col, vec3(0.98, 0.70, 0.27) * lit + vec3(0.25, 0.2, 0.1) * er.x, a);\n"
        + "  col = mix(col, vec3(0.86, 0.33, 0.15) * lit + vec3(0.2, 0.1, 0.05) * er.x, b);\n"
        + "  vec3 sh = pearl(hue + 0.55 * ng + 0.30 * g.z) * vec3(0.80, 0.96, 0.95) * (0.58 + 0.70 * e.y) + e.x * 0.35;\n"
        + "  col = mix(col, sh, smoothstep(0.15, 0.75, c.z));\n"
        + "  return col * shade;\n"
        + "}\n"
        + "vec3 finish(vec3 c) { c *= uGlow.x; c = c / (1.0 + 0.22 * max(c.r, max(c.g, c.b))); return pow(max(c, 0.0), vec3(0.90)); }\n";

    // ---- Bowl and table ----
    static final String SETTING_V =
        "attribute vec3 aPos, aNor; attribute vec4 aMore; uniform mat4 uVp; uniform vec4 uAt;\n"
        + "varying vec3 vPos, vNor; varying vec4 vMore;\n"
        + "void main() { vPos = aPos * vec3(uAt.w, uAt.w, uAt.w) + uAt.xyz; vNor = aNor; vMore = aMore; gl_Position = uVp * vec4(vPos, 1.0); }\n";
    static final String SETTING_F = HEAD
        + "varying vec3 vPos, vNor; varying vec4 vMore;\n"
        + "uniform sampler2D uArt, uTrail; uniform vec4 uBase, uTops[4], uLamp, uAt2, uMine, uTheirs, uPatch[6], uArtBox;\n"
        // vMore: art place, how much of the gold lip, kind.
        + "void main() {\n"
        + "  vec3 v = normalize(uEye.xyz - vPos), n = normalize(vNor);\n"
        + "  vec2 q = vMore.xy; float t = uArtBox.x;\n"
        + "  vec3 c = texture2D(uArt, q).rgb;\n"
        + "  float s0 = smoothstep(0.1, 0.7, dot(c, vec3(1.0, 1.0, 0.7))), sx = smoothstep(0.1, 0.7, dot(texture2D(uArt, q + vec2(t, 0.0)).rgb, vec3(1.0, 1.0, 0.7))), sy = smoothstep(0.1, 0.7, dot(texture2D(uArt, q + vec2(0.0, t)).rgb, vec3(1.0, 1.0, 0.7)));\n"
        + "  n = normalize(n + vec3(s0 - sx, sy - s0, 0.0) * 0.55);\n"
        + "  vec4 g = texture2D(uGrain, vPos.xy * uArtBox.y); g.z = texture2D(uGrain, vPos.xy * 1.7).z;\n"
        + "  c *= uArtBox.z * (1.0 - vMore.z);\n"
        + "  c.x = max(c.x, vMore.z);\n"
        + "  float hue = dot(vPos.xy, vec2(0.9, 0.6));\n"
        // Hills and ridges carry gold on their backs, wells hold shell; rings around them show the slope.
        + "  if (vMore.w < 2.0) { float s = mod(vMore.w, 1.0), k = (s + 0.004) / 0.0115, l = 1.0 - smoothstep(0.045, 0.085, abs(fract(k) - 0.35)); l *= 1.0 - smoothstep(0.030, 0.062, s); l = max(l * 0.85, 0.75 * (1.0 - smoothstep(0.0, 0.016, s)));\n"
        + "    if (vMore.w > 0.9) c = vec3(c.xy * (1.0 - l), max(c.z, l)); else c.x = max(c.x, l); }\n"
        // The table around the last bowl is gold all over.
        + "  if (uArtBox.w < -0.01) c.x = max(c.x, 0.75 * min(1.0, -uArtBox.w));\n"
        + "  if (uArtBox.w > 0.5) for (int i = 0; i < 6; i++) { vec4 p = uPatch[i]; float d = length(vPos.xy - uAt2.xy - p.xy) / max(p.z, 0.0001); if (d < 1.0 && p.z > 0.0) {\n"
        + "    if (p.w > 0.5) { c = vec3(0.0, 0.0, 0.92); vec2 h = fract((vPos.xy - uAt2.xy - p.xy) / 0.011 * mat2(0.8, 0.6, -0.6, 0.8)); if (h.x < 0.07 || h.y < 0.07) c.z = 0.2; } else c = vec3(0.0, 0.62, 0.0);\n"
        + "    if (d > 0.93) c = vec3(1.0, 0.0, 0.0); } }\n"
        // Lines drawn by the feet of the tops: red channel mine, green theirs, blue loose dust.
        + "  vec2 tq = (vPos.xy - uAt2.xy) / uAt2.z * 0.5 + 0.5; vec3 tr = vec3(0.0);\n"
        + "  if (vMore.z < 0.5) tr = texture2D(uTrail, tq).rgb * uAt2.w;\n"
        + "  float dim = 1.0, near = 0.0;\n"
        + "  for (int i = 0; i < 4; i++) { vec4 p = uTops[i]; if (p.w <= 0.0) continue; vec2 at = vPos.xy + uLamp.xy * max(0.0, p.z - vPos.z); float d = length(at - p.xy) / p.w;\n"
        + "    dim *= 1.0 - 0.62 * (1.0 - smoothstep(0.55, 1.30, d)); float e = length(vPos.xy - p.xy) / p.w; dim *= 1.0 - 0.55 * exp(-e * e * 2.2) * clamp(1.0 - (p.z - vPos.z - 0.012) * 14.0, 0.0, 1.0); }\n"
        + "  vec3 col = matter(c, g, n, v, uBase.rgb, dim, hue);\n"
        + "  float mine = smoothstep(g.x * 0.75, g.x * 0.75 + 0.22, tr.r), theirs = smoothstep(g.x * 0.75, g.x * 0.75 + 0.22, tr.g), loose = smoothstep(g.x * 0.8, g.x * 0.8 + 0.2, tr.b);\n"
        + "  float m = 0.55 + 0.5 * g.y; col = mix(col, uTheirs.rgb * m * dim, theirs * uTheirs.w); col = mix(col, uMine.rgb * m * dim, mine * uMine.w); col = mix(col, vec3(1.0, 0.80, 0.42) * m * dim, loose);\n"
        + "  gl_FragColor = vec4(finish(col) * uBase.w, 1.0);\n"
        + "}\n";

    // ---- Tops ----
    static final String TOP_V =
        "attribute vec3 aPos, aNor; attribute vec4 aMore; uniform mat4 uVp, uTurn; uniform vec4 uTeeth;\n"
        + "varying vec3 vPos, vNor; varying vec4 vMore; varying vec2 vFlat;\n"
        // aMore: matter, along the side, angle, how far teeth cut here. uTeeth: number, depth, own turning, size.
        + "void main() { float w = 1.0 - uTeeth.y * aMore.w * (0.5 - 0.5 * cos(uTeeth.x * (aMore.z - uTeeth.z))); vec3 p = vec3(aPos.xy * w, aPos.z) * uTeeth.w;\n"
        + "  vPos = (uTurn * vec4(p, 1.0)).xyz; vNor = (uTurn * vec4(aNor, 0.0)).xyz; vMore = aMore; vFlat = aPos.xy; gl_Position = uVp * vec4(vPos, 1.0); }\n";
    static final String TOP_F = HEAD
        + "varying vec3 vPos, vNor; varying vec4 vMore; varying vec2 vFlat;\n"
        // uCrown: cell corner and size in the picture, 1/radius of the picture on the body. uWhirl: turning, blur angle, blur amount, ring row.
        + "uniform sampler2D uArt, uRings; uniform vec4 uBase, uCrown, uWhirl, uFade, uSecond;\n"
        + "vec3 crown(float a) { float c = cos(a), s = sin(a); vec2 p = vec2(c * vFlat.x + s * vFlat.y, -s * vFlat.x + c * vFlat.y) * uCrown.w; p = clamp(p, -1.0, 1.0); return texture2D(uArt, uCrown.xy + uCrown.z * (vec2(p.x, -p.y) * 0.47 + 0.5)).rgb; }\n"
        + "void main() {\n"
        + "  vec3 v = normalize(uEye.xyz - vPos), n = normalize(vNor); float kind = vMore.x;\n"
        + "  vec3 c = vec3(0.0); vec3 base = uBase.rgb;\n"
        + "  float r = length(vFlat);\n"
        + "  if (kind < 0.5) {\n"
        + "    float a = uWhirl.x, b = uWhirl.y;\n"
        + "    c = (crown(a) + crown(a - b * 0.2) + crown(a - b * 0.4) + crown(a - b * 0.6) + crown(a - b * 0.8)) * 0.2;\n"
        + "    vec3 ring = texture2D(uRings, vec2(clamp(r * uCrown.w, 0.0, 1.0) * 0.98 + 0.01, uWhirl.w)).rgb;\n"
        + "    c = mix(c, ring, uWhirl.z);\n"
        + "  } else if (kind < 1.5) c = vec3(0.0); else if (kind < 2.5) c = vec3(1.0, 0.0, 0.0); else if (kind < 3.5) c = vec3(0.0, 0.0, 1.0); else { base = uSecond.rgb; }\n"
        + "  float ang = vMore.z - uWhirl.x; vec2 gq = kind < 0.5 ? vFlat * 24.0 : vec2(ang * 0.7, vMore.y * 6.0);\n"
        + "  vec4 g = texture2D(uGrain, gq); vec4 still = vec4(0.5, 0.5, 0.5, 1.0); float sm = uWhirl.z;\n"
        // While it whirls, powder blurs into an even sheen.
        + "  g.y = mix(g.y, 0.5, sm); g.x = mix(g.x, 0.5, sm * 0.85); g.z = 0.5;\n"
        + "  vec3 r0 = reflect(-v, n); vec3 e = room(r0); float ng = clamp(dot(n, v), 0.0, 1.0); float f = 0.05 + 0.95 * pow(1.0 - ng, 5.0);\n"
        + "  vec3 er = room(reflect(-v, normalize(n + vec3(g.x - 0.5, g.y - 0.5, 0.0) * 0.5)));\n"
        + "  float lit = 0.42 + 1.15 * er.y + 0.5 * er.z + 0.4 * pow(g.y, 9.0);\n"
        + "  float low = 0.60 + 0.40 * smoothstep(-0.7, 0.5, n.z);\n"
        + "  vec3 col = base * (0.50 + 1.15 * e.y + 0.5 * e.z) * low;\n"
        + "  float ka = mix(smoothstep(g.x - 0.10, g.x + 0.10, c.x * 1.2 - 0.10), c.x, sm), kb = mix(smoothstep(g.x - 0.10, g.x + 0.10, c.y * 1.2 - 0.10), c.y, sm), kc = mix(smoothstep(0.15, 0.75, c.z), c.z, sm);\n"
        + "  col = mix(col, vec3(1.0, 0.72, 0.28) * lit * low, ka); col = mix(col, uSecond.rgb * 1.5 * lit * low, kb);\n"
        + "  col = mix(col, pearl(0.55 * ng + r * 9.0) * vec3(0.78, 1.0, 0.98) * (0.50 + 0.80 * e.y) * low, kc);\n"
        // Clear lacquer over everything.
        + "  col += vec3(1.0, 0.97, 0.90) * e.x * f * 3.2 + vec3(1.0, 0.75, 0.45) * e.z * f * 2.0;\n"
        + "  col += e.x * e.x * 0.10;\n"
        + "  gl_FragColor = vec4(finish(col) * uFade.x, uFade.y);\n"
        + "}\n";

    // ---- Dust, rings and other loose things: x y z, place on the grain or in the picture, colour ----
    static final String LOOSE_V =
        "attribute vec3 aPos; attribute vec2 aUv; attribute vec4 aCol; uniform mat4 uVp; varying vec2 vUv; varying vec4 vCol;\n"
        + "void main() { vUv = aUv; vCol = aCol; gl_Position = uVp * vec4(aPos, 1.0); }\n";
    /** uKind.x: 0 round grains, 1 powdered bands (v across), 2 a picture in gold, red and shell, 3 print and cards in one colour. */
    static final String LOOSE_F = HEAD
        + "varying vec2 vUv; varying vec4 vCol; uniform vec4 uKind; uniform sampler2D uArt;\n"
        + "void main() {\n"
        + "  if (uKind.x < 0.5) { vec2 p = vUv * 2.0 - 1.0; float a = 1.0 - smoothstep(0.55, 1.0, dot(p, p)); gl_FragColor = vec4(vCol.rgb, vCol.a * a); }\n"
        + "  else if (uKind.x < 1.5) { float g = texture2D(uGrain, vUv * vec2(1.0, 0.045)).x, w = 1.0 - abs(vUv.y * 2.0 - 1.0); float a = smoothstep(g * 0.35 - 0.05, g * 0.35 + 0.22, w * vCol.a * 1.25); gl_FragColor = vec4(vCol.rgb * (0.75 + 0.45 * g), a * min(1.0, vCol.a * 1.6)); }\n"
        + "  else if (uKind.x > 2.5) { gl_FragColor = vec4(vCol.rgb * (0.95 + 0.07 * texture2D(uGrain, gl_FragCoord.xy / 512.0).y), vCol.a * texture2D(uArt, vUv).x); }\n"
        + "  else { vec3 c = texture2D(uArt, vUv).rgb; vec4 g = texture2D(uGrain, gl_FragCoord.xy / 512.0);\n"
        + "    float a = smoothstep(g.x - 0.12, g.x + 0.12, c.x * 1.25 - 0.13), b = smoothstep(g.x - 0.12, g.x + 0.12, c.y * 1.25 - 0.13), s = smoothstep(0.15, 0.75, c.z);\n"
        + "    float lit = 0.72 + 0.35 * g.y + 0.30 * sin(gl_FragCoord.x * 0.004 + gl_FragCoord.y * 0.002 + uKind.y);\n"
        + "    vec3 col = vec3(1.0, 0.74, 0.31) * lit * a; col = mix(col, vec3(0.90, 0.33, 0.15) * lit, b); col = mix(col, pearl(gl_FragCoord.x * 0.0021 + gl_FragCoord.y * 0.0013 + uKind.y * 0.2) * vec3(0.78, 1.0, 0.98), s);\n"
        + "    float k = max(a, max(b, s)); gl_FragColor = vec4(col * vCol.rgb / max(k, 0.001), k * vCol.a); }\n"
        + "}\n";
}
