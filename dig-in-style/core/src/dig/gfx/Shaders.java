package dig.gfx;

/** What the graphics chip runs. Inside the bottle one unit is one grid cell; there are about eight grains of sand to a cell. */
final class Shaders {
    private Shaders() {}

    static final String VERTEX = "#version 300 es\n"
        + "in vec2 aAt, aUv, aTurn; in vec4 aOne, aTwo; uniform vec4 uSize; out vec2 vUv, vTurn; out vec4 vOne, vTwo;\n"
        + "void main() { vUv = aUv; vTurn = aTurn; vOne = aOne; vTwo = aTwo; gl_Position = vec4(aAt.x * uSize.x - 1.0, uSize.z * (1.0 - aAt.y * uSize.y), 0.0, 1.0); }";

    private static final String HEAD = "#version 300 es\nprecision highp float; precision highp sampler2D;\n"
        + "in vec2 vUv, vTurn; in vec4 vOne, vTwo; out vec4 o;\n";

    /** A picture, coloured by aOne. */
    static final String PICTURE = HEAD + "uniform sampler2D uPic;\n"
        + "void main() { vec4 c = texture(uPic, vUv); float a = c.a * vOne.a; o = vec4(c.rgb * vOne.rgb * a, a); }";

    /** The same, made of grains: uGrain.x is the size of a grain, w how far the colours are still missing. */
    static final String GRAINY = HEAD + "uniform sampler2D uPic, uNoise; uniform vec4 uGrain;\n"
        + "void main() { vec2 g = floor(gl_FragCoord.xy / uGrain.x); vec4 h = texelFetch(uNoise, ivec2(g) & 255, 0);\n"
        + "vec2 d = (g + 0.5 + (h.xy - 0.5) * 2.2) * uGrain.x - gl_FragCoord.xy; d.y = -d.y; vec4 c = texture(uPic, vUv + d * uGrain.yz);\n"
        + "float a = step(0.5, c.a) * vOne.a; vec3 k = c.rgb * vOne.rgb * (0.84 + 0.32 * h.z); k = mix(k, vec3(0.86, 0.76, 0.56) * (0.7 + 0.4 * dot(k, vec3(0.33))) * (0.86 + 0.28 * h.z), uGrain.w); if (h.w > 0.97) k = mix(k, vec3(1.0, 0.96, 0.86), 0.5); o = vec4(k * a, a); }";

    /** The wall behind: a grey picture that takes the shelf's colour, and leaf shadows that sway. */
    static final String WALL = HEAD + "uniform sampler2D uPic, uLeaf; uniform vec4 uTint, uTime;\n"
        + "void main() { vec4 c = texture(uPic, vUv); float t = uTime.x; vec2 q = vUv * vec2(1.0, 1.0);\n"
        + "float s = texture(uLeaf, q + vec2(sin(t * 0.5) * 0.012 + sin(t * 0.83 + q.y * 3.0) * 0.006, sin(t * 0.37) * 0.008)).r;\n"
        + "vec3 k = c.rgb * uTint.rgb; k *= mix(vec3(0.50, 0.50, 0.62), vec3(1.0), s); o = vec4(k * vOne.rgb, 1.0); }";

    /** Everything inside the glass. vUv is the place in cells. */
    static final String SAND = HEAD
        + "uniform sampler2D uGrid, uField, uWater, uStill, uPic, uPaint, uNoise, uSoft, uLine, uMore;\n"
        + "uniform vec4 uTime, uEye, uBack, uShow, uTint;\n"
        // uTime: seconds, down (1 or -1), grain size in cells, glow; uEye: the middle of the view, tilt; uBack: colour of the light behind.
        + "const vec2 S = vec2(144.0, 272.0);\n"
        + "float sand(vec2 p) { return texture(uField, p / S).r; }\n"
        + "vec3 look(vec2 p, out vec4 h, out float wet) {\n"
        + "  vec2 c = floor(p), f = p - c; vec2 s = vec2(f.x < 0.5 ? -1.0 : 1.0, f.y < 0.5 ? -1.0 : 1.0);\n"
        + "  vec2 b = c; vec4 d = texelFetch(uGrid, ivec2(b), 0);\n"
        + "  if (d.b < 0.5) { b = c + vec2(s.x, 0.0); d = texelFetch(uGrid, ivec2(b), 0); }\n"
        + "  if (d.b < 0.5) { b = c + vec2(0.0, s.y); d = texelFetch(uGrid, ivec2(b), 0); }\n"
        + "  if (d.b < 0.5) { b = c + s; d = texelFetch(uGrid, ivec2(b), 0); }\n"
        + "  if (d.b < 0.5) { b = c - s; d = texelFetch(uGrid, ivec2(b), 0); }\n"
        + "  float id = floor(d.r * 255.0 + 0.5) + floor(d.g * 255.0 + 0.5) * 256.0; vec2 at = vec2(mod(id, 144.0), floor(id / 144.0));\n"
        + "  vec2 q = at + p - b; float gs = uTime.z; vec2 r = q / gs - 0.5, g = floor(r); float near = 9.0; vec2 pick = g, off = vec2(0.0); h = vec4(0.5);\n"
        + "  for (int i = 0; i < 4; i++) { vec2 n = g + vec2(i & 1, i >> 1); vec4 v = texelFetch(uNoise, ivec2(n) & 255, 0); vec2 e = r - n - (v.xy - 0.5) * 0.85; float l = dot(e, e) * (0.75 + 0.6 * v.w); if (l < near) { near = l; pick = n; h = v; off = e; } }\n"
        + "  wet = d.a; vec2 j = (pick + 0.5 + (h.zw - 0.5) * 1.6) * gs + (h.xy - 0.5) * gs; vec4 k = texelFetch(uPic, ivec2(clamp(j, vec2(0.0), S - 0.01) * 4.0), 0);\n"
        + "  float dome = 1.10 - 0.42 * near - 0.16 * dot(off, vec2(0.5, 0.8));\n"
        + "  float dry = 1.0 - k.a; vec3 col = k.rgb * (mix(0.86, 0.74, dry) + mix(0.26, 0.46, dry) * h.z) * dome;\n"
        + "  if (h.w > 0.985 - dry * 0.05) col = mix(col, vec3(1.0, 0.97, 0.90), 0.55); if (h.w < 0.02 + dry * 0.05) col *= 0.62;\n"
        + "  return col * mix(1.0, 0.60, wet); }\n"
        + "void main() {\n"
        + "  vec2 p = vUv; float t = uTime.x; vec4 line = texture(uLine, vec2(0.5, p.y / S.y)); float half_ = line.r; float x = p.x - 72.0;\n"
        + "  float edge = (half_ - abs(x)) / sqrt(1.0 + line.g * line.g); edge = min(edge, min(p.y - 5.6, 267.4 - p.y));\n"
        + "  if (edge < -1.6 || half_ < 0.0) discard;\n"
        + "  float u = x / max(half_, 1.0);\n"
        + "  vec4 st = texture(uStill, p / S), fl = texture(uField, p / S); vec3 col; vec4 h; float wet; float g = uTime.y;\n"
        + "  vec2 gcell = floor(p / uTime.z); vec4 hs = texelFetch(uNoise, ivec2(gcell) & 255, 0);\n"
        + "  float rough = (hs.x - 0.5) * 0.34; bool solid = fl.r + rough > 0.5; bool inwall = false;\n"
        // Sand.
        + "  if (solid) { col = look(p, h, wet); float above = sand(p - vec2(0.0, 1.5 * g)), below = sand(p + vec2(0.0, 1.5 * g));\n"
        + "    col *= 1.0 + 0.30 * (1.0 - smoothstep(0.35, 0.8, above)) - 0.22 * (1.0 - smoothstep(0.3, 0.8, below)); }\n"
        + "  else {\n"
        // The light behind, seen through empty glass.
        + "    float ao = sand(p + vec2(3.0, 0.0)) + sand(p - vec2(3.0, 0.0)) + sand(p + vec2(0.0, 3.0)) + 2.0 * sand(p - vec2(0.0, 3.4)) + sand(p - vec2(0.0, 7.0));\n"
        + "    col = uBack.rgb * (1.0 - 0.085 * ao) * (0.97 + 0.06 * texture(uSoft, p / 190.0 + 0.3).x) * (1.0 - 0.18 * u * u);\n"
        // The thickness of the sand: its cut walls, further back, drawn towards the middle of the view.
        + "    vec2 away = (p - uEye.xy) * 0.0105 + uEye.zw; for (int i = 1; i <= 4; i++) { vec2 r = p + away * float(i); if (sand(r) + rough > 0.5) {\n"
        + "      inwall = true; vec3 k = look(r, h, wet); col = k * (0.60 - 0.07 * float(i)) * (away.y * g > 0.0 ? 1.25 : 1.0); break; } }\n"
        // Water.
        + "    vec4 w = texture(uWater, p / S); float wob = 0.035 * sin(p.x * 0.55 + uTime.x * 3.1) + 0.03 * sin(p.x * 0.31 - uTime.x * 2.3);\n"
        + "    float lim = 0.42 + wob * (1.0 - fl.g); if (w.a > lim) {\n"
        + "      vec3 wc = w.rgb / w.a; float up = texture(uWater, (p - vec2(0.0, 1.3 * g)) / S).a, up2 = texture(uWater, (p - vec2(0.0, 6.0 * g)) / S).a;\n"
        + "      float surf = 1.0 - smoothstep(0.15, 0.55, up); float deep = smoothstep(0.2, 1.0, up2);\n"
        + "      vec4 n1 = texture(uSoft, (p + vec2(t * 2.0, t * 1.3)) / 70.0), n2 = texture(uSoft, (p * 1.3 - vec2(t * 1.7, t * 2.1)) / 70.0);\n"
        + "      float ca = pow(1.0 - abs(n1.y + n2.y - 1.0), 9.0); float rim = 1.0 - smoothstep(lim, lim + 0.28, w.a);\n"
        + "      vec3 body = wc * mix(1.12, 0.84, deep) + ca * 0.16; float run = texture(uSoft, vec2(p.x / 34.0, (p.y - g * t * 130.0) / 210.0)).y;\n"
        + "      body = mix(body, mix(wc * 1.05, vec3(1.0), 0.55 * smoothstep(0.5, 0.85, run)), 0.75 * fl.g);\n"
        + "      body = mix(body, wc * 0.62, rim * 0.5); body = mix(body, vec3(0.93, 0.98, 1.0), surf * 0.75 * (1.0 - fl.g * 0.4));\n"
        + "      col = mix(col, body, inwall ? 0.86 : 0.90); } }\n"
        // Ice.
        + "  float ic = fl.a + (hs.y - 0.5) * 0.10; if (ic > 0.5) { vec4 a = texture(uSoft, p / 46.0), b = texture(uSoft, p.yx / 31.0 + 0.4);\n"
        + "    float k = abs(a.y - b.y); float cr = 1.0 - smoothstep(0.0, 0.025, k); vec2 gr = vec2(texture(uField, (p + vec2(1.4, 0.0)) / S).a - texture(uField, (p - vec2(1.4, 0.0)) / S).a, texture(uField, (p + vec2(0.0, 1.4)) / S).a - texture(uField, (p - vec2(0.0, 1.4)) / S).a);\n"
        + "    vec3 tone = mix(vec3(0.58, 0.80, 0.90), vec3(0.86, 0.96, 0.99), smoothstep(0.35, 0.65, a.x * 0.5 + b.x * 0.5));\n"
        + "    tone = mix(tone, vec3(1.0), cr * 0.75 + step(0.62, a.y) * 0.16); tone *= 1.0 + dot(gr, vec2(0.18, 0.42)) * 0.9; tone += max(0.0, dot(gr, vec2(0.5, 0.8))) * 0.5; col = tone; }\n"
        // Glass that has set: bottle green, with bright breaks.
        + "  vec4 mo = texture(uMore, p / S); vec2 e1 = vec2(1.2, 0.0); if (mo.b > 0.40) { vec4 a = texture(uSoft, p / 34.0 + 0.21), b = texture(uSoft, p.yx / 24.0 + 0.6); float k = abs(a.y - b.y);\n"
        + "    vec2 gr = vec2(texture(uMore, (p + e1.xy) / S).b - texture(uMore, (p - e1.xy) / S).b, texture(uMore, (p + e1.yx) / S).b - texture(uMore, (p - e1.yx) / S).b);\n"
        + "    vec3 k3 = mix(vec3(0.05, 0.25, 0.22), vec3(0.13, 0.46, 0.38), smoothstep(0.3, 0.7, a.x)); k3 += (1.0 - smoothstep(0.0, 0.022, k)) * vec3(0.55, 0.75, 0.62) * 0.7; k3 = mix(vec3(0.02, 0.10, 0.10), k3, smoothstep(0.42, 0.72, mo.b)); k3 += max(0.0, dot(gr, vec2(0.45, 0.9))) * vec3(0.75, 0.85, 0.78); k3 *= 1.0 + min(0.0, dot(gr, vec2(0.45, 0.9))) * 0.6; col = k3; }\n"
        // Molten glass: bright, with darker skin that drifts.
        + "  if (mo.g > 0.34 && mo.b < 0.40) { vec4 a = texture(uSoft, p / 44.0 + vec2(t * 0.020, -g * t * 0.028)), b = texture(uSoft, p.yx / 27.0 - vec2(t * 0.016, t * 0.022)); float k = a.y * 0.6 + b.y * 0.4;\n"
        + "    float up = 1.0 - smoothstep(0.35, 0.75, texture(uMore, (p - vec2(0.0, 2.0 * g)) / S).g); vec3 k3 = mix(vec3(0.86, 0.20, 0.03), vec3(1.0, 0.56, 0.08), smoothstep(0.36, 0.54, k)); k3 = mix(k3, vec3(1.0, 0.90, 0.46), smoothstep(0.54, 0.68, k));\n"
        + "    k3 = mix(k3, vec3(0.30, 0.07, 0.05), smoothstep(0.40, 0.33, k) * 0.85); k3 = mix(k3, vec3(1.0, 0.93, 0.60), up * 0.8); k3 = mix(vec3(0.80, 0.20, 0.04), k3, smoothstep(0.34, 0.60, mo.g)); col = k3; }\n"
        + "  else col += vec3(1.0, 0.40, 0.10) * mo.a * mo.a * 0.6 * (solid || inwall ? col * 2.0 : vec3(0.35));\n"
        // Moss: tufts, straw-dry until they have drunk.
        + "  vec2 pm = p + vec2(0.0, 2.6 * g * (texture(uSoft, vec2(p.x / 9.0, 0.37)).x - 0.4)); mo.r = texture(uMore, pm / S).r; if (mo.r > 0.16) { vec2 r3 = p / vec2(1.7, 3.0) + vec2(0.35 * sin(p.y * 0.5 + p.x * 0.23), 0.0), c3 = floor(r3); float best = 9.0, tone = 0.5, up = 0.0; for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { vec2 n = c3 + vec2(i, j); vec4 v = texelFetch(uNoise, ivec2(n) & 255, 0); vec2 e = r3 - n - 0.5 - (v.xy - 0.5) * 0.8; float l = length(e) * (0.8 + 0.4 * v.w); if (l < best) { best = l; tone = v.z; up = e.y * g; } }\n"
        + "    float body = mo.r - best * 0.30; if (body > 0.12) { float lush = texelFetch(uGrid, ivec2(p), 0).a; if (mo.r < 0.7) lush = texelFetch(uGrid, ivec2(p + (texture(uMore, (p + e1.xy) / S).r > mo.r ? vec2(2.0, 0.0) : texture(uMore, (p - e1.xy) / S).r > mo.r ? vec2(-2.0, 0.0) : texture(uMore, (p + e1.yx) / S).r > mo.r ? vec2(0.0, 2.0) : vec2(0.0, -2.0))), 0).a;\n"
        + "      float own = smoothstep(tone * 0.8, tone * 0.8 + 0.2, lush); vec3 k3 = mix(mix(vec3(0.47, 0.44, 0.20), vec3(0.72, 0.68, 0.34), tone), mix(vec3(0.13, 0.42, 0.16), vec3(0.42, 0.74, 0.22), tone), own);\n"
        + "      k3 *= 1.16 - 0.52 * best - 0.45 * up + (hs.z - 0.5) * 0.24; if (own > 0.9 && hs.w > 0.965) k3 = vec3(1.0, 0.98, 0.86); col = k3; } else if (mo.r > 0.22) col = vec3(0.98, 0.91, 0.74) * (0.80 + 0.26 * hs.z); }\n"
        // Stone that stays.
        + "  if (st.r > 0.5) { vec2 e = vec2(1.0, 0.0); vec2 gr = vec2(texture(uStill, (p + e.xy) / S).r - texture(uStill, (p - e.xy) / S).r, texture(uStill, (p + e.yx) / S).r - texture(uStill, (p - e.yx) / S).r);\n"
        + "    vec4 a = texture(uSoft, p / 62.0 + 0.13), b = texture(uSoft, p.yx / 140.0 + 0.7); float vein = 1.0 - smoothstep(0.0, 0.03, abs(a.y * 0.6 + b.y * 0.4 - 0.5));\n"
        + "    vec3 k = mix(vec3(0.155, 0.150, 0.175), vec3(0.235, 0.225, 0.245), a.x) + (hs.z - 0.5) * 0.05; k = mix(k, vec3(0.80, 0.76, 0.72), vein * 0.75);\n"
        + "    float l = dot(gr, normalize(vec2(0.45, 0.9))); k *= 1.0 + clamp(l, -0.6, 1.0) * 1.1; k += pow(max(0.0, l), 2.0) * vec3(0.55, 0.52, 0.48); k *= smoothstep(0.42, 0.62, st.r) * 0.4 + 0.6; col = k; }\n"
        // Glowing coal.
        + "  float pulse = 0.8 + 0.2 * sin(t * 1.7); if (st.g > 0.5) { vec4 a = texture(uSoft, p / 40.0 + vec2(0.0, t * 0.012)), b = texture(uSoft, p.yx / 26.0 - vec2(t * 0.010, 0.2));\n"
        + "    float c = 1.0 - smoothstep(0.0, 0.16, abs(a.y - b.y)); float core = smoothstep(0.5, 1.0, st.g); vec3 k = mix(vec3(0.13, 0.06, 0.06), vec3(0.62, 0.10, 0.03), core);\n"
        + "    k = mix(k, vec3(1.0, 0.46, 0.08), c * pulse); k = mix(k, vec3(1.0, 0.88, 0.45), pow(c, 5.0) * pulse); col = k; }\n"
        + "  else col += vec3(1.0, 0.36, 0.08) * st.a * st.a * 0.55 * pulse * (solid || inwall ? col * 2.2 : vec3(0.35));\n"
        // Plants, pots and sleepers, laid in sand.
        + "  if (st.b > 0.5) { vec2 r2 = p / uTime.z - 0.5, g2 = floor(r2), of = vec2(0.0), pk = g2; float nr = 9.0; for (int i = 0; i < 4; i++) { vec2 n = g2 + vec2(i & 1, i >> 1); vec4 v = texelFetch(uNoise, ivec2(n) & 255, 0); vec2 e = r2 - n - (v.xy - 0.5) * 0.85; float l = dot(e, e) * (0.75 + 0.6 * v.w); if (l < nr) { nr = l; pk = n; hs = v; of = e; } }\n"
        + "    vec2 q = (pk + 0.5 + (hs.xy - 0.5) * 1.3) * uTime.z; vec4 k = texture(uPaint, vec2(q.x / S.x, 1.0 - q.y / S.y));\n"
        + "    vec4 k0 = texture(uPaint, vec2(p.x / S.x, 1.0 - p.y / S.y)); vec4 sh = texture(uPaint, vec2((p.x - 0.9) / S.x, 1.0 - (p.y - 1.5) / S.y)); if (!solid) col *= 1.0 - 0.30 * sh.a;\n"
        + "    float ring = 0.0; for (int i = 0; i < 8; i++) { float an = float(i) * 0.785; vec2 z = q + vec2(cos(an), sin(an)) * 1.5; ring = max(ring, texture(uPaint, vec2(z.x / S.x, 1.0 - z.y / S.y)).a); }\n"
        + "    if (ring > 0.5) col = vec3(0.98, 0.91, 0.74) * (0.82 + 0.24 * hs.z) * (1.08 - 0.3 * nr);\n"
        + "    k = mix(k0, k, 0.8); if (k.a > 0.45) { col = k.rgb / k.a * (0.88 + 0.22 * hs.z) * (1.10 - 0.34 * nr - 0.14 * dot(of, vec2(0.5, 0.8))); if (hs.w > 0.985) col = mix(col, vec3(1.0), 0.4); } }\n"
        // Steam.
        + "  if (fl.b > 0.004) { vec2 q = p + vec2(sin(p.y * 0.22 + t * 1.4), cos(p.x * 0.2 + t)) * 1.4; float s = texture(uField, q / S).b + 0.5 * (texture(uField, (q + vec2(2.2, 0.0)) / S).b + texture(uField, (q - vec2(2.2, 0.0)) / S).b + texture(uField, (q + vec2(0.0, 2.2)) / S).b + texture(uField, (q - vec2(0.0, 2.2)) / S).b);\n"
        + "    float n = texture(uSoft, (p + vec2(sin(t) * 2.0, g * t * 9.0)) / 60.0).y; float a = smoothstep(0.10, 0.9, s * (0.6 + n * 0.9)); vec3 c = mix(vec3(0.66, 0.71, 0.80), vec3(1.0), smoothstep(0.35, 0.75, n)); if (!solid && st.r < 0.5) col = mix(col, c, a * 0.88); }\n"
        // The round of the glass: darker and tighter at the sides.
        + "  float side = 1.0 - smoothstep(0.0, 9.0, edge); col *= 1.0 - 0.42 * side * side; col *= 1.0 - 0.10 * smoothstep(0.55, 1.0, abs(u)); col *= mix(vec3(1.0), uTint.rgb, 0.24 + 0.70 * side);\n"
        + "  col = mix(col, vec3(0.80, 0.90, 0.87) * uTint.rgb, 0.55 * (1.0 - smoothstep(-0.2, 0.9, edge)));\n"
        + "  float a = smoothstep(-1.6, -1.1, edge); if (edge < 0.0) { float r = -edge / 1.6; col = uTint.rgb * mix(vec3(0.88, 0.97, 0.94), vec3(0.36, 0.45, 0.45), smoothstep(0.35, 1.0, r)); a *= 0.92; }\n"
        + "  col = mix(col, vec3(1.0, 0.97, 0.88), uShow.x); a *= uShow.y; o = vec4(col * a, a); }";

    /** Light on the glass itself, over everything inside. */
    static final String GLASS = HEAD + "uniform sampler2D uLine; uniform vec4 uTime, uEye;\n"
        + "void main() { vec2 p = vUv; vec4 line = texture(uLine, vec2(0.5, p.y / 272.0)); float x = p.x - 72.0; if (line.r < 0.0) discard; float edge = (line.r - abs(x)) / sqrt(1.0 + line.g * line.g); edge = min(edge, min(p.y - 5.6, 267.4 - p.y)); if (edge < 0.0) discard;\n"
        + "  float u = x / max(line.r, 1.0) + uEye.z * 0.05; float bend = 1.0 - smoothstep(0.0, 0.7, abs(line.g)); float a = 0.0;\n"
        + "  float k = smoothstep(-0.885, -0.875, u) * (1.0 - smoothstep(-0.835, -0.825, u)); float k2 = smoothstep(-0.80, -0.79, u) * (1.0 - smoothstep(-0.785, -0.775, u));\n"
        + "  float win = 1.0 - smoothstep(0.0, 0.35, abs(sin(p.y * 0.0231 + 0.35)) - 0.93); a += (k * 0.40 + k2 * 0.22) * (0.75 + 0.25 * win);\n"
        + "  a += smoothstep(0.905, 0.915, u) * (1.0 - smoothstep(0.945, 0.955, u)) * 0.24;\n"
        + "  a += exp(-pow((edge - 1.6) * 0.9, 2.0)) * 0.30; a += max(0.0, line.g) * smoothstep(0.0, -24.0, x) * exp(-pow((edge - 5.0) * 0.45, 2.0)) * 0.5;\n"
        + "  a += 0.05 * smoothstep(-0.2, -0.9, u); a *= 0.9; o = vec4(vec3(1.0, 0.99, 0.95) * a, a * 0.75); }";

    /** A rolling stone or a cork: vUv from -1 to 1, vTurn how far it has rolled, vTwo.r 1 for cork. */
    static final String BALL = HEAD + "uniform sampler2D uSoft;\n"
        + "void main() { float r = length(vUv); if (r > 1.0) discard; vec2 q = vec2(vUv.x * vTurn.x + vUv.y * vTurn.y, -vUv.x * vTurn.y + vUv.y * vTurn.x); float z = sqrt(1.0 - r * r); vec3 n = vec3(vUv, z);\n"
        + "  vec3 l = normalize(vec3(-0.45, -0.75, 0.62)); float d = max(0.0, dot(n, l)); vec4 a = texture(uSoft, q * 0.11 + vOne.rg), b = texture(uSoft, q.yx * 0.06 + vOne.gb); vec3 k;\n"
        + "  if (vTwo.r > 0.5) { k = mix(vec3(0.70, 0.46, 0.26), vec3(0.88, 0.66, 0.42), a.y); float pit = smoothstep(0.60, 0.68, texture(uSoft, q * 0.33 + 0.2).y); k = mix(k, vec3(0.40, 0.23, 0.13), pit * 0.85); k *= 0.55 + 0.62 * d; k *= 1.0 - 0.35 * smoothstep(0.82, 1.0, r);\n"
        + "    float ring = smoothstep(0.03, 0.0, abs(r - 0.72)); k *= 1.0 - 0.3 * ring; }\n"
        + "  else { float v = 1.0 - smoothstep(0.0, 0.035, abs(a.y * 0.55 + b.y * 0.45 - 0.5 + q.x * 0.06)); k = mix(vec3(0.27, 0.27, 0.32), vec3(0.40, 0.39, 0.44), a.x) + (b.x - 0.5) * 0.10; k = mix(k, vec3(0.90, 0.85, 0.78), v * 0.8);\n"
        + "    float bev = smoothstep(0.62, 1.0, r); float li = dot(vUv, normalize(vec2(-0.5, -0.9))); k *= 1.0 + bev * li * 0.75; k *= 1.0 - 0.45 * smoothstep(0.86, 1.0, r); k += 0.10 * smoothstep(0.35, 0.9, li) * (1.0 - bev); }\n"
        + "  float e = 1.0 - smoothstep(0.95, 1.0, r); o = vec4(k * e, e); }";
}
