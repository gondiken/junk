package knot.gfx;

/** All drawing programs. Colours are given as they look on screen and squared for the light sums. */
final class Shaders {
    private Shaders() {}

    static final String HEAD = "#version 300 es\nprecision highp float;\nprecision highp int;\n";

    /** Veneer, light and distance, shared by land and things. */
    private static final String COMMON = HEAD
        + "precision mediump sampler2DArray;\nprecision mediump sampler2DShadow;\n"
        + "uniform sampler2DArray uWood;\nuniform sampler2DShadow uShade, uNear;\nuniform mat4 uNearVP;\n"
        + "uniform vec4 uEye, uSun, uSunCol, uAmb, uHaze;\n"
        + "float hash(vec2 p) { vec3 q = fract(vec3(p.xyx) * .1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }\n"
        + "float noise(vec2 p) { vec2 i = floor(p), f = p - i; f = f * f * (3. - 2. * f);\n"
        + "  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }\n"
        // One sheet of wood: p in metres, grain turned by a, tile size s. fib gets the way its fibres lie and tilt.
        + "vec3 veneer(vec2 p, vec2 dx, vec2 dy, float a, float layer, float s, vec3 col, out vec3 fib) {\n"
        + "  float c = cos(a), n = sin(a); vec2 q = s > 2.7 && layer < 5.5 ? vec2(.42, 1.45) : vec2(1); mat2 r = mat2(c * q.x, -n * q.y, n * q.x, c * q.y) / s;\n"
        + "  vec3 t = textureGrad(uWood, vec3(r * p, layer), r * dx, r * dy).rgb;\n"
        + "  fib = vec3(c, n, (t.b - .5) * 1.5);\n"
        + "  vec3 l = col * col;\n"
        + "  vec3 dark = l * mix(vec3(.34, .27, .24), vec3(.62), step(5.5, layer));\n"
        + "  return mix(dark, l * 1.16, t.r) * (.7 + .3 * t.g); }\n"
        + "float shade(vec4 s, float nl) { vec3 q = s.xyz * .5 + .5; if (q.x < .0 || q.y < .0 || q.x > 1. || q.y > 1.) return 1.;\n"
        + "  float b = .0006; const float e = .00042;\n"
        + "  return .25 * (texture(uShade, vec3(q.xy + vec2(-e, -e * .4), q.z - b)) + texture(uShade, vec3(q.xy + vec2(e * .4, -e), q.z - b))\n"
        + "    + texture(uShade, vec3(q.xy + vec2(e, e * .4), q.z - b)) + texture(uShade, vec3(q.xy + vec2(-e * .4, e), q.z - b))); }\n"
        // Players, clubs, balls and the flag throw their own fine shadows, drawn anew for every picture.
        + "float close(vec3 p, vec3 n) { vec3 q = (uNearVP * vec4(p + n * .035 + uSun.xyz * .02, 1)).xyz * .5 + .5; if (q.x < .0 || q.y < .0 || q.x > 1. || q.y > 1. || q.z > 1.) return 1.;\n"
        + "  const float e = .0011; float b = .0008; float a = texture(uNear, vec3(q.xy, q.z - b)) * 2.;\n"
        + "  for (int i = 0; i < 6; i++) { float t = float(i) * 1.0472 + .4; a += texture(uNear, vec3(q.xy + vec2(cos(t), sin(t)) * e, q.z - b)); } return a / 8.; }\n"
        // Sun, sky, the shimmer of the fibres and a thin varnish.
        + "vec3 light(vec3 c, vec3 n, vec3 v, vec3 t, float shimmer, float gloss, float sh) {\n"
        + "  float nl = max(dot(n, uSun.xyz), 0.) * sh;\n"
        + "  vec3 h = normalize(uSun.xyz + v); t = normalize(t - n * dot(n, t) * .75);\n"
        + "  float th = dot(t, h), an = pow(max(1. - th * th, 0.), 14.);\n"
        + "  float up = n.y * .5 + .5;\n"
        + "  vec3 o = c * (uAmb.rgb * (.40 + .52 * up) + uSunCol.rgb * nl * (1.04 + shimmer * an));\n"
        + "  float f = pow(1. - max(dot(n, v), 0.), 5.);\n"
        + "  o += gloss * (uSunCol.rgb * pow(max(dot(n, h), 0.), 90.) * .5 * sh + uHaze.rgb * uHaze.rgb * (.02 + .3 * f));\n"
        + "  return o; }\n"
        + "vec3 finish(vec3 c, float dist) { float f = 1. - exp(-max(dist - 60., 0.) * uHaze.a);\n"
        + "  c = mix(c, uHaze.rgb * uHaze.rgb, f); c = c / (1. + c * .18) * 1.1; return sqrt(c); }\n";

    static final String LAND_V = HEAD
        + "in vec3 aPos; in vec3 aNor;\nuniform mat4 uVP, uSunVP; uniform float uWater;\n"
        + "out vec3 vP; out vec3 vN; out vec4 vS; out float vDeep;\n"
        + "void main() { vP = aPos; vDeep = uWater - aPos.y; if (vDeep > 0.) vP.y = uWater; vN = aNor; vS = uSunVP * vec4(vP, 1); gl_Position = uVP * vec4(vP, 1); }\n";

    static final String LAND_F = COMMON
        + "in vec3 vP; in vec3 vN; in vec4 vS; in float vDeep;\nout vec4 oC;\n"
        + "uniform highp sampler2D uArea; uniform vec4 uAreaMap;\n"
        // 0-3 rough, 4 5 fairway, 6 green, 7 sand, 8 9 water, 10 cliff, 11 smooth; the fourth number is the wood.
        + "uniform vec4 uPal[13]; uniform vec4 uStyle; uniform vec4 uDisc[6]; uniform vec4 uCup; uniform float uTime;\n"
        + "float seam(float px, float w) { return (1. - smoothstep(w * .5 - .5, w * .5 + .5, px)) * min(w, 1.); }\n"
        // The outlines are kept on a half-metre net; reading it smoothly keeps close-up edges free of steps.
        + "vec4 areas(vec2 p) { vec2 n = vec2(textureSize(uArea, 0)), u = (p - uAreaMap.xy) * uAreaMap.zw * n - .5, i = floor(u), f = u - i, g = 1. - f;\n"
        + "  vec2 w0 = g * g * g / 6., w1 = (4. - 6. * f * f + 3. * f * f * f) / 6., w3 = f * f * f / 6., w2 = 1. - w0 - w1 - w3, a = w0 + w1, b = w2 + w3;\n"
        + "  vec2 q0 = (i - .5 + w1 / a) / n, q1 = (i + 1.5 + w3 / b) / n;\n"
        + "  return mix(mix(texture(uArea, q1), texture(uArea, vec2(q0.x, q1.y)), a.x), mix(texture(uArea, vec2(q1.x, q0.y)), texture(uArea, q0), a.x), a.y); }\n"
        // Hollows left by a round gouge, row beside row: which way the floor of each one leans.
        + "vec2 gouge(vec2 p, float a, float w, float l) { float c = cos(a), n = sin(a); vec2 q = vec2(c * p.x + n * p.y, c * p.y - n * p.x) / vec2(l, w); float k = floor(q.y); q.x += hash(vec2(k, 4.)) * 5.; float j = floor(q.x);\n"
        + "  vec2 g = vec2(q.x - j, q.y - k) - .5; g.y += (hash(vec2(j, k)) - .5) * .25; g *= vec2(.5, 1.); return vec2(c * g.x - n * g.y, n * g.x + c * g.y); }\n"
        + "void main() {\n"
        + "  vec2 p = vP.xz, dx = dFdx(p), dy = dFdy(p); float mpp = max(length(dx), length(dy)) + 1e-5, near = 1. / mpp;\n"
        + "  vec3 V = uEye.xyz - vP; float dist = length(V); V /= dist; vec3 N = normalize(vN);\n"
        + "  float slope = 1. - N.y; vec4 z = areas(p), zx = dFdx(z), zy = dFdy(z), zp = 1. / max(sqrt(zx * zx + zy * zy), vec4(.004)); \n"
        + "  vec3 fib, c; float shimmer = .5, gloss = .5, line = 0., sh = min(shade(vS, 0.), close(vP, vN)); vec3 lineC = uPal[12].rgb;\n"
        + "  float thin = clamp(.07 * near, .35, 2.6); vec2 lean = vec2(0); float det = dx.x * dy.y - dx.y * dy.x; det = abs(det) < 1e-9 ? 1e-9 : det;\n"
        + "  if (vDeep > 0.) {\n"
        // Water: long waves cut from dyed wood, with mother-of-pearl where it meets the land.
        + "    N = vec3(0, 1, 0); float t = uTime * .35;\n"
        + "    float w1 = p.y * .30 + sin(p.x * .16 + t * .6) * .55 + sin(p.x * .37 - t) * .22 + t * .35, k = floor(w1), f = w1 - k;\n"
        + "    float cut = p.x * .055 + hash(vec2(k, 3.)) * 7. + .12 * sin(w1 * 6.28), j = floor(cut), g = cut - j;\n"
        + "    float r = hash(vec2(k, j)); vec3 col = mix(uPal[8].rgb, uPal[9].rgb, r) * (.92 + .16 * hash(vec2(j, k)));\n"
        + "    c = veneer(p + r * 31., dx, dy, .12 * sin(p.x * .16 + k), uPal[8].a, 7., col, fib);\n"
        + "    float fw = fwidth(w1); fw = fw > .5 ? .5 : fw; c *= mix(1., .6 + .4 * smoothstep(0., .45, f), clamp(1.4 - fw * 5., 0., 1.));\n"
        + "    float a = seam(min(f, 1. - f) / max(fw, 1e-4), clamp(.1 * near, .3, 2.4)) * clamp(1.5 - fw * 4., 0., 1.);\n"
        + "    float pl = smoothstep(.62, .9, r) * (1. - smoothstep(.13 - fw * .5, .13 + fw * .5, abs(f - .13))) * (1. - smoothstep(.1, .25, fw));\n"
        + "    vec3 pearl = .55 + .45 * cos(vec3(0, 2.1, 4.2) + texture(uWood, vec3(p * .11, 6.)).b * 6. + dot(V, vec3(3, 5, 2)));\n"
        + "    float sd = vDeep / max(fwidth(vDeep), 1e-4), ring = smoothstep(.0, 1., sd) * (1. - smoothstep(.10, .16, vDeep - .05 * sin(uTime * .8 + p.x * .3)));\n"
        + "    c = mix(c, uPal[9].rgb * uPal[9].rgb * .25, a * .55);\n"
        + "    c = mix(c, vec3(.78, .8, .76) + pearl * .22, max(ring, pl * .8)); shimmer = 1.1; gloss = 1.4; sh = mix(sh, 1., .25);\n"
        + "  } else {\n"
        + "    float rock = smoothstep(.26, .3, slope), H = mix(uStyle.x, uStyle.y, step(.28, slope));\n"
        + "    vec2 wq = p * .06; float hh = (vP.y + (noise(wq) + .5 * noise(wq * 2.7)) * uStyle.z) / H, b = floor(hh), f = hh - b, fw = fwidth(hh);\n"
        // Rough: the hill cut along its contours, each layer its own wood, burnt dark where the next one lies over it.
        + "    float L = 15. + 9. * hash(vec2(b, 1.)), cut = (p.x * cos(b * 1.3) + p.y * sin(b * 1.3)) / L + .35 * noise(p * .13) + b * .37, j = floor(cut), g = cut - j;\n"
        + "    float r = hash(vec2(b, j) + 5.); int q = int(floor(r * 3.999)); vec4 m = mix(uPal[q], uPal[10], rock);\n"
        + "    vec3 col = m.rgb * (.88 + .24 * hash(vec2(j, b)));\n"
        + "    c = veneer(p + r * 57. + vec2(0, vP.y * rock * 1.7), dx, dy, mix(r * 9., 0., rock), rock > .5 ? 2. : uPal[q].a, 6., col, fib);\n"
        + "    float vis = clamp(1.6 - fw * 3., 0., 1.);\n"
        + "    c *= mix(1., 1. - .5 * smoothstep(.5, 1., f), vis);\n"
        + "    line = max(seam(min(f, 1. - f) / max(fw, 1e-4), thin) * vis, seam(min(g, 1. - g) / max(fwidth(cut), 1e-4), thin * .8) * vis * .8) * .75;\n"
        + "    lean = gouge(p, b * 1.3 + 1.57 + r * .6, 1.1, 4.6) * .95 * clamp(near * .16 - .25, 0., 1.) * (1. - rock * .4);\n"
        + "    if (z.a > 0.) { lean *= .3; c = veneer(p, dx, dy, .3, uPal[11].a, 6., uPal[11].rgb, fib); c *= .72 + .28 * smoothstep(0., 1.6, z.a); shimmer = 1.; gloss = 1.; line = 0.;\n"
        + "      float ba = vP.y * 1.4 + .3 * noise(p * .2); line = seam(min(fract(ba), 1. - fract(ba)) / max(fwidth(ba), 1e-4), thin) * .5; }\n"
        + "    float px = zp.r, e = z.r;\n"
        + "    if (e > -1.5) {\n"
        // First cut, then the fairway laid as a herringbone in two pale woods.
        + "      c = mix(c, veneer(p, dx, dy, 1.2, uPal[5].a, 6., uPal[5].rgb * .74, fib), smoothstep(-1.5 * px - .5, -1.5 * px + .5, e * px)); line *= step(e, -1.5);\n"
        + "      float wx = p.x / 5.6, cx = floor(wx), s = (p.y + abs(wx - cx - .5) * 5.6) / 2.6, k = floor(s), fs = s - k, side = step(.5, wx - cx), rr = hash(vec2(k, cx * 2. + side));\n"
        + "      vec4 fa = mod(k, 2.) < .5 ? uPal[4] : uPal[5]; vec3 fc = fa.rgb * (.93 + .14 * rr);\n"
        + "      vec3 fb, fv = veneer(p + rr * 40., dx, dy, side > .5 ? .785 : -.785, fa.a, 5., fc, fb);\n"
        + "      float in1 = smoothstep(-.5, .5, e * px); lean *= 1. - smoothstep(-1.6, -1.3, e);\n"
        // The fairway is a thick board with a rounded edge.
        + "      vec2 gr = (zx.r * vec2(dy.y, -dy.x) + zy.r * vec2(-dx.y, dx.x)) / det; lean -= gr / max(length(gr), 1.) * (smoothstep(-1.5, -.9, e) - smoothstep(-.1, .5, e)) * .8 * clamp(near * .3, 0., 1.);\n"
        + "      c = mix(c, fv * (.8 + .2 * smoothstep(0., 1.4, e)), in1); if (e > 0.) fib = fb;\n"
        + "      float fv2 = clamp(1.5 - fwidth(s) * 4., 0., 1.), ln = max(seam(min(fs, 1. - fs) / max(fwidth(s), 1e-4), thin * .7), seam(min(abs(wx - cx - .5), .5 - abs(wx - cx - .5)) * 5.6 * px, thin * .7)) * fv2 * .42;\n"
        + "      line = mix(line, ln, in1); float br = seam(abs(e) * px, clamp(.16 * px, .8, 5.));\n"
        + "      if (br > 0.) { lineC = mix(lineC, vec3(.80, .60, .27), step(.01, br)); line = max(line, br * .9); }\n"
        + "      shimmer = mix(shimmer, .8, in1); }\n"
        + "    if (z.b > -.8) { px = zp.b;\n"
        // Sand: bird's-eye wood, burnt dark under its lip.
        + "      float in2 = smoothstep(-.5, .5, z.b * px); vec3 fb, sv = veneer(p, dx, dy, .9, uPal[7].a, 4., uPal[7].rgb, fb);\n"
        + "      c = mix(c * mix(1., .75, smoothstep(-.8, 0., z.b)), sv * (.42 + .58 * smoothstep(0., 1.3, z.b)), in2); line = mix(line, 0., in2); if (z.b > 0.) { fib = fb; shimmer = .7; lean = gouge(p, .9, .42, 1.6) * .55 * clamp(near * .08 - .4, 0., 1.); vec2 gs = (zx.b * vec2(dy.y, -dy.x) + zy.b * vec2(-dx.y, dx.x)) / det; lean += gs / max(length(gs), 1.) * (1. - smoothstep(0., 1.3, z.b)) * .7; } line = max(line, seam(abs(z.b) * px, thin)); }\n"
        + "    px = near; for (int i = 0; i < 6; i++) { vec2 q2 = p - uDisc[i].xy; float R = uDisc[i].z, d = length(q2); if (R > 0. && d < R + .5) {\n"
        // Turning plates: a wheel of alternating woods in a brass rim.
        + "      float an = (atan(q2.y, q2.x) + uDisc[i].w) / 6.2832 * 12.; float k = floor(an), ff = an - k; float ringi = step(R * .55, d); k += ringi * 7.;\n"
        + "      c = veneer(q2 + k * 9., dx, dy, (k + .5) / 12. * 6.2832 - uDisc[i].w, mod(k, 2.) < .5 ? 5. : 1., 5., mod(k, 2.) < .5 ? vec3(.62, .36, .24) : vec3(.93, .82, .62), fib);\n"
        + "      line = max(seam(min(ff, 1. - ff) * d * .52 * px, thin), seam(abs(d - R * .55) * px, thin * 2.)); float rim = smoothstep(R - .7, R - .7 + mpp, d);\n"
        + "      c = mix(c, veneer(p, dx, dy, 0., 7., 3., vec3(.86, .66, .32), fib), max(rim, 1. - smoothstep(.7, .7 + mpp, d))); shimmer = 1.; gloss = 1.3; } }\n"
        + "    if (z.g > -1.) { px = zp.g;\n"
        // Green: one fine pale sheet, with hair lines every 12 cm of height, in a double brass string.
        + "      float g1 = z.g, in3 = smoothstep(-.5, .5, g1 * px); vec3 fb, gv = veneer(p, dx, dy, .5, uPal[6].a, 7., uPal[6].rgb, fb);\n"
        + "      float ch = vP.y / .12, cf = fract(ch), cw = fwidth(ch); float cl = seam(min(cf, 1. - cf) / max(cw, 1e-4), clamp(.03 * px, .5, 1.6)) * clamp(1.4 - cw * 3., 0., 1.) * .30;\n"
        + "      c = mix(c, gv, in3); lean *= 1. - in3; if (g1 > 0.) { fib = fb; shimmer = .7; line = cl; lineC = uPal[6].rgb * .42; }\n"
        + "      float br = max(seam(abs(g1) * px, clamp(.16 * px, 1., 6.)), seam(abs(g1 + .55) * px, clamp(.07 * px, .7, 3.)));\n"
        + "      if (br > 0.) { lineC = vec3(.86, .66, .30); line = max(line, br); } }\n"
        + "  }\n"
        + "  if (vDeep <= 0.) { N = normalize(N + vec3(lean.x, 0, lean.y));\n"
        // Close by, the pores of the wood show.
        + "    float fine = clamp(near / 90. - .25, 0., 1.); if (fine > 0.) { mat2 r = mat2(fib.x, -fib.y, fib.y, fib.x) / 1.7; float po = textureGrad(uWood, vec3(r * p, 0.), r * dx, r * dy).r; c *= 1. + (po - .72) * .55 * fine; } }\n"
        + "  c = mix(c, lineC * lineC, line);\n"
        + "  vec3 T = vec3(fib.x, 0, fib.y) + N * fib.z;\n"
        + "  c = light(c, N, V, T, shimmer, gloss, sh);\n"
        + "  oC = vec4(finish(c, dist), 1); }\n";

    static final String THING_V = HEAD
        + "in vec3 aPos; in vec3 aNor; in vec2 aUv; in vec3 aCol; in vec3 aMat;\nuniform mat4 uVP, uSunVP, uM;\n"
        + "out vec3 vP, vN, vC; out vec4 vS; out vec2 vUv; flat out vec3 vMat;\n"
        + "void main() { vec4 w = uM * vec4(aPos, 1); vP = w.xyz; vN = mat3(uM) * aNor; vC = aCol; vUv = aUv; vMat = aMat; vS = uSunVP * w; gl_Position = uVP * w; }\n";

    /** Turned and carved things, glued up from segments: uv counts segments, aMat is wood, segment width, segment height. */
    static final String THING_F = COMMON
        + "in vec3 vP, vN, vC; in vec4 vS; in vec2 vUv; flat in vec3 vMat;\nuniform vec4 uGlow;\nout vec4 oC;\n"
        + "void main() {\n"
        + "  vec3 V = uEye.xyz - vP; float dist = length(V); V /= dist; vec3 N = normalize(vN); if (dot(N, V) < 0.) N = -N;\n"
        // Things right in front of the camera thin out, so nothing blocks the view.
        + "  if (dist < 9. && uGlow.w < .5) { float a = (dist - 4.) / 5.; vec2 k = mod(floor(gl_FragCoord.xy), 4.); float th = mod(k.x * 5. + k.y * 7. + 2. * floor(k.x * .5) * floor(k.y * .5), 16.) / 16.; if (th > a) discard; }\n"
        + "  float layer = mod(vMat.x, 10.), thin = step(19.5, vMat.x), turn = step(10., vMat.x) - thin;\n"
        + "  vec2 id = floor(vUv), f = vUv - id, sz = vMat.yz, m = vUv * sz; float r = hash(id + 3.);\n"
        + "  vec2 dx = dFdx(m), dy = dFdy(m); vec3 fib;\n"
        + "  vec3 col = vC * (.86 + .28 * r);\n"
        + "  vec3 c = veneer(m + r * 23., dx, dy, turn * 1.5708 + (r - .5) * .3, layer, 2.6, col, fib);\n"
        + "  if (layer > 5.5 && layer < 6.5) c *= .93 + .16 * cos(vec3(0, 2.1, 4.2) + texture(uWood, vec3(m * .1, 6.)).b * 5. + dot(V, vec3(3, 4, 2)) + N.y * 2.);\n"
        + "  vec2 g = min(f, 1. - f) / max(fwidth(vUv), vec2(1e-4)); float near = 1. / (length(dx) + length(dy) + 1e-5), w = clamp(.035 * near, .3, 1.8);\n"
        + "  float s = (1. - smoothstep(w * .5 - .5, w * .5 + .5, min(g.x, g.y))) * min(w, 1.);\n"
        + "  c = mix(c, c * .22, s * .8);\n"
        + "  float cut = step(uGlow.w, .5) * step(layer, 5.5) * (1. - thin) * clamp(near / 14. - .3, 0., 1.);\n"
        + "  vec3 a = normalize(cross(vec3(.01, 1, .02), N)); N = normalize(N + (a * (f.x - .5) - cross(N, a) * (f.y - .5)) * .62 * cut); vec3 T = mix(a, cross(N, a), turn) + N * fib.z;\n"
        + "  float sh = min(shade(vS, 0.), close(vP, N)); vec3 wc = c;\n"
        + "  c = light(c, N, V, T, layer > 6.5 ? 1.8 : .7, layer > 5.5 ? 2.2 : 1., sh);\n"
        // Shavings are thin enough for the sun to shine through.
        + "  c += thin * wc * uSunCol.rgb * (.75 * max(-dot(N, uSun.xyz), 0.) * (.35 + .65 * sh) + .10);\n"
        + "  c += uGlow.rgb;\n"
        + "  oC = vec4(finish(c, dist), 1); }\n";

    static final String SHADOW_V = HEAD + "in vec3 aPos;\nuniform mat4 uVP;\nvoid main() { gl_Position = uVP * vec4(aPos, 1); }\n";
    static final String SHADOW_F = HEAD + "void main() {}\n";

    /** A carved figure: every point follows one or two joints. The wood is solid, so its grain runs through from facet to facet. */
    static final String FIG_V = HEAD
        + "in vec3 aPos, aNor, aCol; in vec2 aMat; in vec3 aBone;\nuniform mat4 uVP, uSunVP; uniform vec4 uB[48];\n"
        + "out vec3 vP, vN, vC, vR; out vec4 vS; out float vAo; flat out float vWood;\n"
        + "void main() { int a = int(aBone.x + .5) * 3, b = int(aBone.y + .5) * 3; vec4 r0 = mix(uB[b], uB[a], aBone.z), r1 = mix(uB[b + 1], uB[a + 1], aBone.z), r2 = mix(uB[b + 2], uB[a + 2], aBone.z), p = vec4(aPos, 1);\n"
        + "  vP = vec3(dot(r0, p), dot(r1, p), dot(r2, p)); vN = vec3(dot(r0.xyz, aNor), dot(r1.xyz, aNor), dot(r2.xyz, aNor)); vC = aCol; vR = aPos; vWood = aMat.x; vAo = aMat.y; vS = uSunVP * vec4(vP, 1); gl_Position = uVP * vec4(vP, 1); }\n";

    static final String FIG_F = COMMON
        + "in vec3 vP, vN, vC, vR; in vec4 vS; in float vAo; flat in float vWood;\nuniform vec4 uGlow;\nout vec4 oC;\n"
        + "void main() {\n"
        + "  vec3 V = uEye.xyz - vP; float dist = length(V); V /= dist; vec3 S = normalize(vN), F = normalize(cross(dFdx(vP), dFdy(vP))); if (dot(F, S) < 0.) F = -F;\n"
        + "  if (dist < 3.4 && uGlow.w < .5) { float a = (dist - 1.6) / 1.8; vec2 k = mod(floor(gl_FragCoord.xy), 4.); float th = mod(k.x * 5. + k.y * 7. + 2. * floor(k.x * .5) * floor(k.y * .5), 16.) / 16.; if (th > a) discard; }\n"
        // Knife cuts leave flat faces; turned parts, such as eyes, are smooth and polished.
        + "  float turned = step(9.5, vWood), layer = vWood - turned * 10.; vec3 N = normalize(mix(mix(F, S, .06), S, turned));\n"
        + "  vec3 q = vR * 2.6; vec2 m = vec2(q.y, length(q.xz + vec2(.62, .37)) * 1.6), dx = dFdx(m), dy = dFdy(m); vec3 fib;\n"
        + "  vec3 c = veneer(m, dx, dy, .06, layer, 1.5, vC, fib);\n"
        + "  c *= mix(vec3(1), vec3(.50, .40, .34), (1. - vAo) * .8);\n"
        + "  float sh = min(shade(vS, 0.), close(vP, S)); vec3 T = normalize(vec3(.05, 1, .03) + N * fib.z);\n"
        + "  c = light(c, N, V, T, .5, mix(.8, .9, turned), sh) * mix(.42 + .58 * vAo, 1., turned * .5);\n"
        + "  c += turned * .8 * smoothstep(.975, .985, dot(S, normalize(V + vec3(0, .55, 0) + uSun.xyz * .35)));\n"
        + "  float rim = (1. - turned) * pow(1. - max(dot(S, V), 0.), 3.); c += vC * vC * uSunCol.rgb * rim * .22 * vAo * (.5 + .5 * S.y);\n"
        + "  oC = vec4(finish(c + uGlow.rgb, dist), 1); }\n";

    static final String FIG_SHADOW_V = HEAD + "in vec3 aPos, aNor, aCol; in vec2 aMat; in vec3 aBone;\nuniform mat4 uVP; uniform vec4 uB[48];\n"
        + "void main() { int a = int(aBone.x + .5) * 3, b = int(aBone.y + .5) * 3; vec4 p = vec4(aPos, 1); gl_Position = uVP * vec4(dot(mix(uB[b], uB[a], aBone.z), p), dot(mix(uB[b + 1], uB[a + 1], aBone.z), p), dot(mix(uB[b + 2], uB[a + 2], aBone.z), p), 1); }\n";
    static final String WARE_SHADOW_V = HEAD + "in vec3 aPos;\nuniform mat4 uVP, uM;\nvoid main() { gl_Position = uVP * uM * vec4(aPos, 1); }\n";

    static final String SKY_V = HEAD + "in vec2 aPos;\nuniform vec4 uR, uU, uF;\nout vec3 vD;\nvoid main() { vD = uF.xyz + uR.xyz * aPos.x + uU.xyz * aPos.y; gl_Position = vec4(aPos, .99999, 1); }\n";

    /** The sky as one big inlaid panel: rays from the sun, drifting clouds, and ranges of hills behind each other. */
    static final String SKY_F = COMMON
        + "in vec3 vD;\nout vec4 oC;\nuniform vec4 uSky[8]; uniform float uTime; uniform vec4 uKind;\n"
        + "float line(float d, float w) { float a = fwidth(d); return 1. - smoothstep(w * a, (w + 1.) * a, abs(d)); }\n"
        + "void main() {\n"
        + "  vec3 d = normalize(vD); float a0 = atan(d.x, -d.z), a1 = atan(-d.x, d.z), el = asin(clamp(d.y, -1., 1.));\n"
        // Behind the player the picture folds back on itself, so that it has no joint anywhere.
        + "  float az = abs(mod(a0 - 2.3 + 3.14159, 6.28319) - 3.14159) - 2.3; vec2 g0 = vec2(dFdx(a0), dFdy(a0)), g1 = vec2(dFdx(a1), dFdy(a1)); g0 = dot(g0, g0) < dot(g1, g1) ? g0 : g1; vec2 p = vec2(az, el) * 14.;\n"
        + "  vec2 s = vec2(atan(uKind.x, 1.), uKind.y), q = vec2(mod(a0 - s.x + 3.14159, 6.28319) - 3.14159, el - s.y); float a = atan(q.y, q.x), rad = length(q);\n"
        + "  vec3 fib, c; float an = a / 6.2832 * uKind.z, k = floor(an), f = an - k; float r = hash(vec2(k, 2.));\n"
        + "  vec3 col = mix(uSky[0].rgb, uSky[1].rgb, clamp(rad * 1.15 - .05, 0., 1.)); col *= mod(k, 2.) < .5 ? 1.03 : .93; col *= .97 + .06 * r;\n"
        + "  vec2 rp = vec2(rad * 14., (f - .5) * rad * 88. / uKind.z + k * 3.7), dx = vec2(g0.x, dFdx(el)) * 14., dy = vec2(g0.y, dFdy(el)) * 14.;\n"
        + "  c = veneer(rp, dx, dy, 0., uSky[0].a, 6., col, fib); c = mix(c, col * col * 1.08, .5);\n"
        + "  float ln = line((min(f, 1. - f)) * rad, .3) * .35; c = mix(c, c * .35, ln);\n"
        + "  if (uKind.w > .5) { vec2 g = p * 1.1, gi = floor(g), gf = g - gi - .5; float h = hash(gi); vec2 o = (vec2(hash(gi + 7.), hash(gi + 13.)) - .5) * .6; float st = length(gf - o) - .03 - .09 * h * h * h;\n"
        + "    vec3 pearl = .8 + .2 * cos(vec3(0, 2.1, 4.2) + h * 20. + uTime * .3); c = mix(c, pearl, (1. - smoothstep(0., fwidth(g.x) * 1.2, st)) * step(.35, h)); }\n"
        + "  float sr = uSky[2].a, disc = 1. - smoothstep(sr, sr + fwidth(rad) * 1.5, rad); vec3 sf, sc = veneer(q * 14., dx, dy, .7, uKind.w > .5 ? 6. : 7., 2.4, uSky[2].rgb, sf);\n"
        + "  c = mix(c, sc * 1.25, disc); c = mix(c, vec3(.42, .22, .07), line(rad - sr - .004, .7) * .7);\n"
        // Clouds: three long shapes in pale wood, each with a burnt lower edge.
        + "  for (int i = 0; i < 3; i++) { float fi = float(i), y = .20 + fi * .13, w = az * (3.2 - fi * .6) + uTime * (.004 + .002 * fi) + fi * 4.1;\n"
        + "    float top = max(0., noise(vec2(w, fi * 9.)) - .45) * .24 * uSky[3].a, sc1 = fract(w * 2.6 + fi * .3) * 2. - 1., sc2 = fract(w * 4.7 + .4) * 2. - 1., bump = top * (.35 + .75 * max(sqrt(1. - sc1 * sc1), .72 * sqrt(1. - sc2 * sc2))), e = el - y;\n"
        + "    if (top > 0. && e > -top * .18 && e < bump) { float v = (e + top * .18) / (bump + top * .18); vec3 cf; c = veneer(p + fi * 7., dx, dy, .06, 1., 5., uSky[3].rgb * (.97 - .05 * fi), cf) * (.62 + .38 * smoothstep(0., .5, v)); }\n"
        + "    float ed = min(abs(e + top * .18), abs(e - bump)); if (top > .006 && e > -top * .3 && e < bump * 1.2) c = mix(c, c * .3, (1. - smoothstep(.0, fwidth(el) * 1.6, ed)) * .7); }\n"
        // Hills: three ranges, further ones paler.
        + "  for (int i = 0; i < 3; i++) { float fi = float(i), w = az * (3. + fi * 2.2) + fi * 17. + uSky[7].a; float n = noise(vec2(w, 1.)) * .65 + noise(vec2(w * 2.7, 5.)) * .28 + noise(vec2(w * 7., 8.)) * .07;\n"
        + "    float st = uSky[7].x; n = mix(n, floor(n * 7.) / 7. + smoothstep(.75, 1., fract(n * 7.)) / 7., st);\n"
        + "    float h = (.17 - fi * .05) * n * uSky[7].y + .012, e = el - h; if (e < 0.) { float lay = (-e) * 22. / (1. - fi * .2) + noise(vec2(w * .7, 3.)) * 1.3, kk = floor(lay), hr = hash(vec2(kk, fi)); vec3 cf;\n"
        + "      c = veneer(p * 1.3 + hr * 20., dx * 1.3, dy * 1.3, (hr - .5) * .8, uSky[4 + i].a, 5., uSky[4 + i].rgb * (.9 + .2 * hr), cf) * (1. - .4 * smoothstep(.55, 1., lay - kk) ) * (.75 + .25 * smoothstep(0., .02, -e)); }\n"
        + "    c = mix(c, c * .3, line(e, .8) * .8); }\n"
        + "  float hz = smoothstep(.06, -.01, el); c = mix(c, uHaze.rgb * uHaze.rgb, hz * .9);\n"
        + "  oC = vec4(sqrt(c / (1. + c * .18) * 1.1), 1); }\n";
}
