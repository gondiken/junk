package bone.gfx;

/** The programs that light ivory, ice and snow. Light is added up as it is and turned into screen colours at the very end. */
final class Shaders {
    private Shaders() { }

    static final String HEAD = "#version 300 es\nprecision highp float; precision mediump sampler2D;\n";

    /** sun: where it is and how strong; warm: its colour; sky: colour from above; ice: colour thrown up from below. */
    static final String LIGHT = "uniform vec4 sun; uniform vec4 warm; uniform vec4 sky; uniform vec4 low; uniform vec4 eye;\n"
        + "vec3 film(vec3 c){ c *= 0.62; c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14); return pow(clamp(c, 0.0, 1.0), vec3(0.4545)); }\n";

    static final String CARVED_V = HEAD + "in vec3 p; in vec3 n; in vec2 k; in vec4 c; uniform mat4 eyes; uniform mat4 place; uniform vec4 clip;"
        + "out vec3 wp; out vec3 wn; out vec3 op; out vec2 hk; out vec4 col; out float cut;"
        + "void main(){ vec4 w = place * vec4(p, 1.0); wp = w.xyz; wn = mat3(place) * n; op = p; hk = k; col = c; cut = w.y * clip.x + clip.y; gl_Position = eyes * w; }";

    static final String CARVED_F = HEAD + LIGHT + "in vec3 wp; in vec3 wn; in vec3 op; in vec2 hk; in vec4 col; in float cut; uniform sampler2D grain; uniform vec4 glow; out vec4 o;\n"
        + "void main(){ if (cut < 0.0) discard;"
        + "vec3 n = normalize(wn), v = normalize(eye.xyz - wp), l = sun.xyz;"
        + "vec4 g = texture(grain, vec2(op.x + op.z * 0.7, op.y) * vec2(2.3, 1.1)); vec4 g2 = texture(grain, vec2(op.z - op.x * 0.6, op.y * 0.6) * 0.9);"
        + "float metal = col.a; vec3 a = col.rgb * (1.0 + (1.0 - metal) * ((g.r - 0.5) * 0.44 + (g2.g - 0.5) * 0.75));"
        // Wear: ridges are rubbed pale, hollows keep the dirt of centuries.
        + "float ridge = smoothstep(0.42, 0.12, hk.y), hollow = smoothstep(0.52, 0.86, hk.y);"
        + "a = mix(a, mix(a, vec3(0.86, 0.72, 0.50), 0.55) * 1.12, ridge * 0.55 * (1.0 - metal)); a = mix(a, a * vec3(0.30, 0.17, 0.10), hollow * 0.9); a = mix(a, a * vec3(0.78, 0.60, 0.40), (1.0 - metal) * smoothstep(0.95, 0.35, hk.x) * 0.8);"
        + "float d = dot(n, l), ao = hk.x * hk.x;"
        // Ivory lets some light through, so its shadow edge is soft and warm.
        + "vec3 wrap = smoothstep(vec3(-0.42, -0.24, -0.16), vec3(1.0), vec3(d)) * (1.0 - metal) + max(d, 0.0) * metal;"
        + "vec3 lit = warm.rgb * wrap * mix(0.55, 1.0, hk.x) + mix(low.rgb, sky.rgb, n.y * 0.5 + 0.5) * ao;"
        + "vec3 h = normalize(l + v); float nh = max(dot(n, h), 0.0), f = pow(1.0 - max(dot(n, v), 0.0), 4.0);"
        + "vec3 r = reflect(-v, n); vec3 env = mix(low.rgb * 0.6, sky.rgb * 1.5, smoothstep(-0.25, 0.5, r.y)) + warm.rgb * 0.55 * smoothstep(0.72, 1.0, dot(r, l));"
        + "float gloss = 0.7 + 0.6 * (g2.b - 0.5);"
        + "vec3 c = a * lit * (1.0 - 0.75 * metal) + warm.rgb * hk.x * gloss * (0.20 * pow(nh, 42.0) + 0.05 * pow(nh, 9.0)) * (1.0 - metal) + env * f * 0.42 * hk.x;"
        + "c += metal * a * (env * 1.25 * mix(0.35, 1.0, hk.x) + warm.rgb * 2.2 * pow(nh, 60.0));"
        + "c = mix(c, c * 0.4 + glow.rgb * (0.55 + 0.9 * f), glow.a);"
        + "o = vec4(film(c), 1.0); }";

    static final String SHADOW_V = HEAD + "in vec3 p; uniform mat4 eyes; uniform mat4 place; uniform vec4 sun;"
        + "void main(){ vec4 w = place * vec4(p, 1.0); float h = max(w.y, 0.0); w.xz -= sun.xz / sun.y * h; w.y = 0.012; gl_Position = eyes * w; }";
    static final String SHADOW_F = HEAD + "uniform vec4 tint; out vec4 o; void main(){ o = tint; }";

    static final String ICE_V = HEAD + "in vec3 p; uniform mat4 eyes; out vec3 wp; void main(){ wp = p; gl_Position = eyes * vec4(p, 1.0); }";
    static final String ICE_F = HEAD + LIGHT + "in vec3 wp; uniform sampler2D ice; uniform sampler2D worn; uniform sampler2D mirror; uniform sampler2D grain;"
        + "uniform vec4 rink; uniform vec4 deep; uniform vec4 size; uniform vec4 lines; uniform vec4 gold; out vec4 o;\n"
        + "float ring(float d, float r, float w, float aa){ return 1.0 - smoothstep(w - aa, w + aa, abs(d - r)); }"
        + "void main(){ vec2 p = wp.xz; vec3 v = normalize(eye.xyz - wp); vec2 slip = -v.xz / max(v.y, 0.25);"
        + "vec4 a = texture(ice, p / 11.0); vec4 b = texture(ice, (p + slip * 0.35) / 11.0 + vec2(0.37, 0.61)); vec4 c = texture(ice, (p + slip * 0.9) / 15.0 + vec2(0.11, 0.83));"
        + "float cloud = texture(grain, p / 23.0).b; float cloud2 = texture(grain, p / 9.0 + 0.3).g;"
        // Looking down into it: dark water, walls of old cracks, bubbles frozen in stacks.
        + "vec3 k = deep.rgb * (0.35 + 1.5 * cloud * cloud2 * 2.0); vec3 pale = mix(deep.rgb * 6.0, vec3(0.55, 0.72, 0.76), 0.55);"
        + "k += pale * (a.g * 0.26 + b.g * 0.18 + c.g * 0.10); k += pale * (b.b * 0.30 + c.b * 0.22);"
        + "k += vec3(0.75, 0.86, 0.88) * (a.r * 0.36 + c.r * 0.10) * (sky.rgb * 1.2 + warm.rgb * 0.35);"
        // Marks painted under the ice.
        + "float aa = 0.02 + 0.0015 * length(eye.xyz - wp); float q = length(p); float m = ring(p.y, 0.0, 0.07, aa) * step(q, 40.0); m = max(m, ring(q, 2.4, 0.05, aa)); m = max(m, 1.0 - smoothstep(0.16, 0.16 + 2.0 * aa, q));"
        + "float g = abs(p.y) - lines.x; m = max(m, ring(g, 0.0, 0.05, aa)); float cr = length(vec2(p.x, g)); m = max(m, ring(cr, 1.9, 0.045, aa) * step(g, 0.0));"
        + "vec2 inside = rink.xy - abs(p); m *= step(0.0, min(inside.x, inside.y)) * lines.w; k = mix(k, lines.y * vec3(0.34, 0.035, 0.03) + 0.4 * k, m * 0.62);"
        // What the skates have done.
        + "vec4 w = texture(worn, p * rink.zw + 0.5); float powder = a.a * 0.6 + texture(ice, p / 2.7).a * 0.4;"
        + "float white = smoothstep(0.10, 0.62, w.g + (powder - 0.5) * 0.45 * smoothstep(0.02, 0.2, w.g)) * 0.92; float cuts = w.r * (0.55 + 0.6 * powder);"
        + "vec2 px = gl_FragCoord.xy * size.xy; float e = (powder - 0.5) * 0.010 + (a.r + w.r) * 0.004;"
        // Pools: open water in a rim of slush, with slow rings running outwards.
        + "float water = smoothstep(0.44, 0.56, w.b + (powder - 0.5) * 0.05), rim = smoothstep(0.30, 0.46, w.b + (powder - 0.5) * 0.16) * (1.0 - water); float wave = sin(w.b * 34.0 + eye.w * 2.6) * 0.6 + sin(p.x * 5.0 - eye.w * 1.7 + p.y * 3.0) * 0.4; e += water * wave * 0.007;"
        + "vec3 r = texture(mirror, px + vec2(e, e * 1.6)).rgb * 0.5 + texture(mirror, px + vec2(-0.004, 0.006) + e).rgb * 0.25 + texture(mirror, px + vec2(0.004, 0.012) + e).rgb * 0.25; r *= r;"
        + "float f = 0.05 + 0.34 * pow(1.0 - v.y, 3.0);"
        + "vec3 h = normalize(sun.xyz + v); float s = pow(max(h.y, 0.0), 240.0) * 0.5 + pow(max(h.y, 0.0), 26.0) * 0.025;"
        + "k = k + r * (f + 0.13) * 1.5 * (1.0 - 0.85 * white) + warm.rgb * s * (1.0 - white);"
        + "vec3 snow = vec3(0.74, 0.83, 0.88) * (sky.rgb * 1.05 + warm.rgb * 0.62 * sun.y) * (0.84 + 0.32 * powder); float glint = texture(grain, p * 0.9).a * texture(grain, p * 0.37 + v.xz * 0.2).a; snow += warm.rgb * glint * 5.0;"
        + "k = mix(k, snow, clamp(max(white, cuts), 0.0, 1.0));"
        + "vec3 wet = deep.rgb * 0.40 + r * (f + 0.42) * 1.5 + (sky.rgb * 0.05 + warm.rgb * 0.05) * smoothstep(0.55, 1.0, wave) + warm.rgb * s * 1.5; k = mix(k, wet, water); k = mix(k, snow * 0.85, rim * 0.75);"
        + "o = vec4(film(k), 1.0); }";

    /** Snow lying round the rink. */
    static final String SNOW_V = HEAD + "in vec3 p; in vec3 n; in vec2 t; uniform mat4 eyes; out vec3 wp; out vec3 wn; out vec2 uv; void main(){ wp = p; wn = n; uv = t; gl_Position = eyes * vec4(p, 1.0); }";
    static final String SNOW_F = HEAD + LIGHT + "in vec3 wp; in vec3 wn; in vec2 uv; uniform sampler2D ice; uniform sampler2D grain; uniform vec4 far; out vec4 o;"
        + "void main(){ vec3 v = normalize(eye.xyz - wp); float a = texture(ice, wp.xz / 5.0).a, b = texture(ice, wp.xz / 1.4 + wp.y).a, c = texture(grain, wp.xz / 17.0).b;"
        + "vec3 n = normalize(wn + vec3(a - 0.5, 0.0, b - 0.5) * 0.55); float d = dot(n, sun.xyz);"
        + "vec3 k = vec3(0.80, 0.86, 0.92) * (warm.rgb * smoothstep(-0.15, 1.0, d) * 0.85 + mix(low.rgb, sky.rgb, n.y * 0.5 + 0.5) * (0.55 + 0.45 * uv.x)) * (0.86 + 0.28 * c);"
        + "float glint = texture(grain, wp.xz * 0.8).a * texture(grain, wp.xz * 0.31 + v.xz * 0.2).a; k += warm.rgb * glint * 6.0;"
        + "k = mix(k, far.rgb, clamp((length(eye.xyz - wp) - 30.0) / 60.0, 0.0, 1.0) * far.a); o = vec4(film(k), 1.0); }";

    /** Planks of bone with a carved band. */
    static final String PLANK_F = HEAD + LIGHT + "in vec3 wp; in vec3 wn; in vec2 uv; uniform sampler2D frieze; uniform sampler2D grain; uniform vec4 far; uniform vec4 stain; out vec4 o;"
        + "void main(){ vec3 v = normalize(eye.xyz - wp), n = normalize(wn); vec4 f = texture(frieze, uv); vec2 e = vec2(1.0 / 1024.0, 1.0 / 512.0) * 1.5;"
        + "float hx = texture(frieze, uv + vec2(e.x, 0.0)).g - texture(frieze, uv - vec2(e.x, 0.0)).g, hy = texture(frieze, uv + vec2(0.0, e.y)).g - texture(frieze, uv - vec2(0.0, e.y)).g;"
        + "vec3 t = normalize(vec3(n.z, 0.0, -n.x) + 1e-4); n = normalize(n - (t * hx - vec3(0.0, hy, 0.0)) * 0.9 * step(abs(n.y), 0.5));"
        + "vec4 g = texture(grain, uv * vec2(1.3, 0.6)); vec3 a = stain.rgb * (1.0 + (g.r - 0.5) * 0.5 + (texture(grain, uv * 0.31).g - 0.5) * 0.5); a = mix(a, a * vec3(0.20, 0.12, 0.08), f.r * 0.9 * step(abs(n.y), 0.6));"
        + "float d = dot(n, sun.xyz); vec3 h = normalize(sun.xyz + v);"
        + "vec3 k = a * (warm.rgb * smoothstep(-0.3, 1.0, d) + mix(low.rgb, sky.rgb, n.y * 0.5 + 0.5) * 0.9) + warm.rgb * 0.16 * pow(max(dot(n, h), 0.0), 36.0);"
        + "o = vec4(film(k), 1.0); }";

    /** A picture engraved on a sheet of bone behind the rink. */
    static final String BACK_F = HEAD + LIGHT + "in vec3 wp; in vec3 wn; in vec2 uv; uniform sampler2D view; uniform sampler2D grain; uniform vec4 stain; uniform vec4 inkc; uniform vec4 fade; out vec4 o;"
        + "void main(){ float f = texture(view, uv).r; vec4 g = texture(grain, uv * vec2(5.0, 1.3)), g2 = texture(grain, uv * vec2(1.7, 0.7));"
        + "vec3 a = stain.rgb * (1.0 + (g.r - 0.5) * 0.35 + (g2.g - 0.5) * 0.45 + (g2.b - 0.5) * 0.3); a = mix(a, inkc.rgb, f * 0.92);"
        + "vec3 k = a * (warm.rgb * 0.62 + sky.rgb * 0.75) * (0.62 + 0.38 * smoothstep(1.05, 0.2, uv.y)); o = vec4(mix(film(k), fade.rgb, fade.a * smoothstep(0.95, 0.35, uv.y)), 1.0); }";

    /** Quiet marks on the ice: kind 0 a ring, 1 a soft light, 2 an arrow of dashes, 3 a disc. */
    static final String MARK_V = HEAD + "in vec3 p; in vec2 t; in vec4 c; in vec2 k; uniform mat4 eyes; out vec2 uv; out vec4 col; out vec2 kind; void main(){ uv = t; col = c; kind = k; gl_Position = eyes * vec4(p, 1.0); }";
    static final String MARK_F = HEAD + "in vec2 uv; in vec4 col; in vec2 kind; out vec4 o;"
        + "void main(){ float d = length(uv), a; float w = fwidth(d) + 0.001;"
        + "if (kind.x < 0.5) { a = 1.0 - smoothstep(kind.y - w, kind.y + w, abs(d - (1.0 - kind.y - w))); float n = atan(uv.y, uv.x) * 7.0; a *= 0.75 + 0.25 * smoothstep(-0.2, 0.2, sin(n)); }"
        + "else if (kind.x < 1.5) a = pow(max(0.0, 1.0 - d), 1.6);"
        + "else if (kind.x < 2.5) { float s = abs(uv.y); a = (1.0 - smoothstep(0.6, 1.0, s)) * smoothstep(-0.05, 0.05, sin(uv.x * 6.2832 - kind.y)); }"
        + "else if (kind.x < 3.5) a = 1.0 - smoothstep(1.0 - 2.0 * w, 1.0, d);"
        + "else { vec2 q = 1.0 - abs(uv); a = smoothstep(0.0, 0.22, q.x) * smoothstep(0.0, 0.22, q.y) * (0.62 + 0.38 * abs(uv.y)); }"
        + "a *= col.a; o = vec4(col.rgb * a, a); }";
}
