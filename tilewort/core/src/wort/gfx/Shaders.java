package wort.gfx;

/** The programs that make drawings look like fired clay. Positions are in screen pixels, y downwards. */
final class Shaders {
    private Shaders() { }

    private static final String HEAD =
        "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "uniform vec4 uView;\n"     // width, height, seconds, dim
        + "uniform vec4 uTilt;\n"     // how far the light has moved, x and y
        // What the glaze mirrors: a tall window with panes, a dimmer one further off, and the pale ceiling.
        + "float box(vec2 q, vec2 half_, float soft) {\n"
        + "  vec2 d = smoothstep(half_ + soft, half_ - soft, abs(q));\n"
        + "  return d.x * d.y;\n"
        + "}\n"
        + "float room(vec2 r) {\n"
        + "  vec2 q = r - vec2(-.20, -.34) - uTilt.xy;\n"
        + "  q.x += q.y * .18;\n"
        + "  float w = box(q, vec2(.095, .14), .018);\n"
        + "  w *= 1. - .85 * smoothstep(.016, .007, abs(q.x));\n"
        + "  w *= 1. - .85 * smoothstep(.016, .007, abs(q.y + .02));\n"
        + "  vec2 k = r - vec2(.42, .30) - uTilt.xy * .8;\n"
        + "  return w + .20 * box(k, vec2(.10, .30), .06) + .05 * smoothstep(.4, -1.2, r.y);\n"
        + "}\n"
        // n is the slope of the surface; at is the place on the screen in screen widths from its middle.
        + "vec3 fired(vec3 col, vec2 n, vec2 at, float shine) {\n"
        + "  vec3 N = normalize(vec3(-n, 1.));\n"
        + "  float light = max(dot(N, normalize(vec3(-.45, -.62, .75))), 0.);\n"
        + "  col *= .50 + .66 * light;\n"
        + "  vec2 r = -2. * n + at * vec2(.55, .42);\n"
        + "  return col + room(r) * shine * vec3(1., .97, .90) * (1.1 - .92 * col);\n"
        + "}\n";

    private static final String PLACE =
        "uniform vec4 uView;\n"
        + "vec4 place(vec2 p) { return vec4(p.x / uView.x * 2. - 1., 1. - p.y / uView.y * 2., 0., 1.); }\n";

    // ---- Raw clay behind everything ----

    static final String TABLE_V = PLACE
        + "attribute vec2 aPos; attribute vec2 aUv; varying vec2 vUv; varying vec2 vAt;\n"
        + "void main() { vUv = aUv; vAt = (aPos - uView.xy * .5) / uView.x; gl_Position = place(aPos); }";
    static final String TABLE_F = HEAD
        + "varying vec2 vUv; varying vec2 vAt; uniform sampler2D uClay; uniform vec4 uTone;\n"
        + "void main() {\n"
        + "  vec3 c = texture2D(uClay, vUv).rgb;\n"
        + "  vec2 n = (c.xy - .5) * .9;\n"
        + "  float light = .5 + .62 * max(dot(normalize(vec3(-n, 1.)), normalize(vec3(-.45, -.62, .55))), 0.);\n"
        + "  float glow = 1.10 - .22 * dot(vAt - vec2(-.15, -.35), vAt - vec2(-.15, -.35));\n"
        + "  gl_FragColor = vec4(uTone.rgb * (c.b + .5) * light * glow * uView.w, 1.);\n"
        + "}";

    // ---- Board tiles ----

    static final String TILE_V = PLACE
        + "attribute vec2 aPos; attribute vec2 aUv; attribute vec4 aState; attribute vec4 aFlow;\n"
        + "uniform vec3 uGlaze[48];\n"
        + "varying vec2 vUv; varying vec2 vAt; varying vec4 vFlow; varying vec4 vLook; varying vec2 vSeed;\n"
        + "varying vec3 vFrom, vFromDeep, vTo, vToDeep;\n"
        + "void main() {\n"
        + "  vUv = aUv; vAt = (aPos - uView.xy * .5) / uView.x; vFlow = aFlow;\n"
        // state: glaze before, glaze after, seed, look (0 tile, 1 bed under the tiles, +2 gilded, +4 winner)
        + "  int a = int(aState.x + .5) * 2, b = int(aState.y + .5) * 2;\n"
        + "  vFrom = uGlaze[a]; vFromDeep = uGlaze[a + 1]; vTo = uGlaze[b]; vToDeep = uGlaze[b + 1];\n"
        + "  float s = aState.z;\n"
        + "  vSeed = vec2(fract(s * .754877), fract(s * .569840));\n"
        + "  float win = aState.w > 3.5 ? 1. : 0.;\n"
        + "  float look = aState.w - win * 4.;\n"
        + "  float water = aState.x > 3.5 && aState.x < 4.5 ? 1. : 0.;\n"
        + "  vLook = vec4(mod(look, 2.), look > 1.5 ? 1. : 0., water, win);\n"
        + "  gl_Position = place(aPos);\n"
        + "}";
    static final String TILE_F = HEAD
        + "varying vec2 vUv; varying vec2 vAt; varying vec4 vFlow; varying vec4 vLook; varying vec2 vSeed;\n"
        + "varying vec3 vFrom, vFromDeep, vTo, vToDeep;\n"
        + "uniform sampler2D uShape; uniform sampler2D uCrackle; uniform vec4 uBed;\n"
        + "void main() {\n"
        + "  vec3 s = texture2D(uShape, vUv / 1.7 + .5).rgb;\n"
        + "  float d = (s.b - .5) * .4;\n"
        + "  if (vLook.x > .5) {\n"          // the mortar the tiles sit in, sunk into the clay
        + "    float a = smoothstep(-.105, -.090, d);\n"
        + "    float dark = smoothstep(.03, -.02, d);\n"
        + "    float rim = smoothstep(-.105, -.075, d);\n"
        + "    vec3 c = uBed.rgb * mix(.45, 1., dark) * mix(.55, 1., rim);\n"
        + "    gl_FragColor = vec4(c * uView.w, 1.) * a; return;\n"
        + "  }\n"
        + "  float edge = fwidthless(d);\n"
        + "  if (edge <= 0.) discard;\n"
        + "  vec2 turn = vSeed.x > .5 ? vUv : vec2(-vUv.y, vUv.x);\n"
        + "  vec3 k = texture2D(uCrackle, turn * .30 + vSeed).rgb;\n"
        + "  vec2 wob = (k.xy - .5);\n"
        // The new glaze runs in from one side; its front is wet and slightly raised.
        + "  float along = dot(vUv, vFlow.xy) + .5 + wob.x * .30 + wob.y * .18 + .28 * (abs(dot(vUv, vec2(-vFlow.y, vFlow.x))));\n"
        + "  float front = vFlow.z * 1.75 - .25 - along;\n"
        + "  float mixing = smoothstep(-.012, .012, front) * step(.001, vFlow.z);\n"
        + "  if (vFlow.z > .999) mixing = 1.;\n"
        + "  float lip = vFlow.z > .001 && vFlow.z < .999 ? exp(-front * front * 700.) : 0.;\n"
        + "  float pool = clamp(1.15 - d * 5.2, 0., 1.);\n"
        + "  pool = clamp(pool * .85 + vUv.y * .25 + (wob.x + wob.y) * .35, 0., 1.);\n"
        + "  vec3 light = mix(vFrom, vTo, mixing), deep = mix(vFromDeep, vToDeep, mixing);\n"
        + "  vec3 col = mix(light, deep, pool);\n"
        + "  vec2 n = (s.xy - .5) * 2.5 + wob * .03 + (vSeed - .5) * .12 - vUv * .46;\n"
        + "  if (vLook.z > .5) {\n"          // ponds are thick glass with a slow swell
        + "    float t = uView.z;\n"
        + "    vec2 q = vUv * 9. + vSeed * 6.;\n"
        + "    vec2 swell = vec2(sin(q.x + t * .9 + sin(q.y * .7 + t * .5)), cos(q.y * 1.1 - t * .7 + sin(q.x * .8)));\n"
        + "    n += swell * .055; col *= .92 + .14 * swell.x * swell.y; k.b *= .15;\n"
        + "  }\n"
        + "  n += normalize(vFlow.xy + .001) * lip * .55;\n"
        + "  col = mix(col, mix(col * .52, vec3(.36, .22, .12), .35), k.b * .55 * (1. - lip));\n"
        + "  float shine = .46;\n"
        // The winner's cracks fill with gold.
        + "  float vein = smoothstep(.10, .45, k.b) * vLook.w * smoothstep(0., .25, uBed.a * 1.3 - fract(vSeed.x * 7.) * .3);\n"
        + "  col = mix(col, vec3(1., .74, .26) * (.85 + 1.2 * room(-3. * n + vAt)), vein);\n"
        + "  float rest = smoothstep(.0, .035, d);\n"
        + "  col = mix(col * 1.12 + .05, col, rest);\n"    // glaze thins and pales on the shoulder
        + "  if (vLook.y > .5) {\n"          // a band of gold
        + "    float g = smoothstep(.050, .056, d) * smoothstep(.092, .086, d);\n"
        + "    float r = room(-3.2 * (n + wob * .3) + vAt * 1.4);\n"
        + "    col = mix(col, vec3(.80, .52, .13) * (.75 + 1.3 * r) + .10, g);\n"
        + "  }\n"
        + "  col = fired(col, n, vAt, shine);\n"
        + "  col *= mix(1., .62, vFlow.w);\n"
        + "  gl_FragColor = vec4(col * uView.w, 1.) * edge;\n"
        + "}";

    static String tile() {
        return TILE_F.replace("fwidthless(d)", "smoothstep(.000, .012, d)");
    }

    // ---- Motifs: flowers, portraits, signs ----

    static final String MOTIF_V = PLACE
        + "attribute vec2 aPos; attribute vec2 aUv; attribute vec4 aTint; attribute vec4 aMore;\n"
        + "varying vec2 vUv; varying vec2 vAt; varying vec4 vTint; varying vec4 vMore;\n"
        + "void main() { vUv = aUv; vAt = (aPos - uView.xy * .5) / uView.x; vTint = aTint; vMore = aMore; gl_Position = place(aPos); }";
    static final String MOTIF_F = HEAD
        + "varying vec2 vUv; varying vec2 vAt; varying vec4 vTint; varying vec4 vMore;\n"   // more: shown, cos, sin, shine
        + "uniform sampler2D uPaint; uniform sampler2D uSlope;\n"
        + "void main() {\n"
        + "  vec4 p = texture2D(uPaint, vUv);\n"
        + "  if (p.a < .004) discard;\n"
        + "  vec3 s = texture2D(uSlope, vUv).rgb;\n"
        + "  float front = vMore.x * 1.12 - s.b;\n"
        + "  float a = p.a * smoothstep(0., .05, front);\n"
        + "  float lip = vMore.x < .999 ? exp(-front * front * 260.) : 0.;\n"
        + "  vec2 n = (s.xy - .5) * 2.;\n"
        + "  n = vec2(n.x * vMore.y - n.y * vMore.z, n.x * vMore.z + n.y * vMore.y);\n"
        + "  vec3 col = p.rgb / max(p.a, .01) * vTint.rgb;\n"
        + "  col = fired(col * (1. + lip * .5), n * .85, vAt, vMore.w);\n"
        + "  a *= vTint.a;\n"
        + "  gl_FragColor = vec4(col * uView.w * a, a);\n"
        + "}";

    // ---- Lettering ----

    static final String TEXT_V = PLACE
        + "attribute vec2 aPos; attribute vec2 aUv; attribute vec4 aTint; attribute vec2 aMore;\n"
        + "varying vec2 vUv; varying vec2 vAt; varying vec4 vTint; varying vec2 vMore;\n"
        + "void main() { vUv = aUv; vAt = (aPos - uView.xy * .5) / uView.x; vTint = aTint; vMore = aMore; gl_Position = place(aPos); }";
    static final String TEXT_F = HEAD
        + "varying vec2 vUv; varying vec2 vAt; varying vec4 vTint; varying vec2 vMore;\n"   // more: pixels per field unit, relief
        + "uniform sampler2D uField;\n"
        + "void main() {\n"
        + "  float f = texture2D(uField, vUv).r - .5;\n"
        + "  float a = clamp(f * vMore.x + .5, 0., 1.);\n"
        + "  if (a < .004) discard;\n"
        + "  const float e = 1. / 1024.;\n"
        + "  vec2 g = vec2(texture2D(uField, vUv + vec2(e, 0.)).r - texture2D(uField, vUv - vec2(e, 0.)).r,\n"
        + "                texture2D(uField, vUv + vec2(0., e * 2.)).r - texture2D(uField, vUv - vec2(0., e * 2.)).r);\n"
        + "  vec3 col = fired(vTint.rgb, g * vMore.y, vAt, .5 * vMore.y);\n"
        + "  a *= vTint.a;\n"
        + "  gl_FragColor = vec4(col * uView.w * a, a);\n"
        + "}";

    // ---- Soft shadows and light, without a texture ----

    static final String SOFT_V = PLACE
        + "attribute vec2 aPos; attribute vec2 aUv; attribute vec4 aTint; varying vec2 vUv; varying vec4 vTint;\n"
        + "void main() { vUv = aUv; vTint = aTint; gl_Position = place(aPos); }";
    static final String SOFT_F = HEAD
        + "varying vec2 vUv; varying vec4 vTint;\n"
        + "void main() {\n"
        + "  float a = max(0., 1. - dot(vUv, vUv)); a = a * a * vTint.a;\n"
        + "  gl_FragColor = vec4(vTint.rgb * a, a);\n"
        + "}";
}
