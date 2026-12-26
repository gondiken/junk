package tub.gfx;

/** What the graphics chip runs. First everything is drawn as warmth only; then the whole screen gets its colours from one scale. */
final class Shaders {
    private Shaders() {}

    static final String VERTEX = "#version 300 es\n"
        + "in vec2 aAt, aUv, aTurn; in vec4 aOne, aTwo; uniform vec4 uSize; out vec2 vUv, vAt; out vec4 vOne, vTwo;\n"
        + "void main() { vUv = aUv; vAt = aAt; vOne = aOne; vTwo = aTwo; gl_Position = vec4(aAt.x * uSize.x - 1.0, 1.0 - aAt.y * uSize.y, 0.0, 1.0); }";

    /**
     * Pictures hold warmth in red and water in green. vOne: one warmth for all of it, how much of that, whether it only adds warmth, strength.
     * vTwo: how much warmer, how far it has come in, how little the night touches it, how far it has faded to a cold shape.
     * uNight: how dark, noise size. uLamp: place, reach and strength of what warms the rooms at night.
     */
    static final String HEAT = "#version 300 es\nprecision highp float; precision highp sampler2D;\n"
        + "in vec2 vUv, vAt; in vec4 vOne, vTwo; out vec4 o;\n"
        + "uniform sampler2D uPic, uNoise; uniform vec4 uNight, uLamp0, uLamp1, uLamp2;\n"
        + "float lamp(vec4 l) { float d = distance(vAt, l.xy) / max(l.z, 1.0); return l.w * (1.0 - smoothstep(0.0, 1.0, d)); }\n"
        + "void main() {\n"
        + "  if (vOne.b > 0.5) { float d = 1.0 - dot(vUv, vUv); if (d <= 0.0) discard; o = vec4(vOne.a * d * d, 0.0, 0.0, 0.0); return; }\n"
        + "  vec4 c = texture(uPic, vUv); float a = c.a * vOne.a;\n"
        + "  if (vTwo.g < 0.999) { float n = texture(uNoise, vAt / uNight.y).r; a *= smoothstep(n - 0.08, n + 0.08, vTwo.g * 1.18 - 0.09); }\n"
        + "  if (a < 0.002) discard;\n"
        + "  float t = mix(c.r, vOne.r, vOne.g); t = mix(t, 0.02 + t * 0.2, vTwo.a); t += (vTwo.r * 255.0 - 128.0) / 254.0;\n"
        + "  if (uNight.x > 0.0) t = mix(t, t * 0.80 + 0.10 * clamp(lamp(uLamp0) + lamp(uLamp1) + lamp(uLamp2), 0.0, 1.0), uNight.x * (1.0 - vTwo.b));\n"
        + "  o = vec4(clamp(t, 0.0, 1.0) * a, c.g * a * (1.0 - vOne.g) * (1.0 - vTwo.a), 0.0, a); }";

    /** uLook: time, how far the screen is covered, eleven years ago or now, screen width. uFrom: where the cover spreads from, and the screen's height. */
    static final String LOOK = "#version 300 es\nprecision highp float; precision highp sampler2D;\n"
        + "in vec2 vUv, vAt; in vec4 vOne, vTwo; out vec4 o; uniform sampler2D uPic, uNoise; uniform vec4 uLook, uFrom;\n"
        + "vec3 now(float t) {\n"
        + "  vec3 c = mix(vec3(0.043, 0.063, 0.188), vec3(0.106, 0.110, 0.369), smoothstep(0.0, 0.12, t)); c = mix(c, vec3(0.227, 0.165, 0.580), smoothstep(0.12, 0.25, t));\n"
        + "  c = mix(c, vec3(0.478, 0.184, 0.682), smoothstep(0.25, 0.38, t)); c = mix(c, vec3(0.769, 0.192, 0.612), smoothstep(0.38, 0.50, t)); c = mix(c, vec3(0.941, 0.275, 0.431), smoothstep(0.50, 0.61, t));\n"
        + "  c = mix(c, vec3(1.0, 0.478, 0.235), smoothstep(0.61, 0.72, t)); c = mix(c, vec3(1.0, 0.710, 0.180), smoothstep(0.72, 0.83, t)); c = mix(c, vec3(1.0, 0.894, 0.369), smoothstep(0.83, 0.93, t)); return mix(c, vec3(1.0, 0.984, 0.878), smoothstep(0.93, 1.0, t)); }\n"
        + "vec3 then(float t) {\n"
        + "  vec3 c = mix(vec3(0.020, 0.090, 0.110), vec3(0.035, 0.200, 0.220), smoothstep(0.0, 0.12, t)); c = mix(c, vec3(0.040, 0.330, 0.330), smoothstep(0.12, 0.25, t));\n"
        + "  c = mix(c, vec3(0.110, 0.480, 0.360), smoothstep(0.25, 0.38, t)); c = mix(c, vec3(0.350, 0.610, 0.310), smoothstep(0.38, 0.50, t)); c = mix(c, vec3(0.620, 0.690, 0.250), smoothstep(0.50, 0.61, t));\n"
        + "  c = mix(c, vec3(0.850, 0.720, 0.230), smoothstep(0.61, 0.72, t)); c = mix(c, vec3(0.970, 0.790, 0.330), smoothstep(0.72, 0.83, t)); c = mix(c, vec3(1.0, 0.890, 0.560), smoothstep(0.83, 0.93, t)); return mix(c, vec3(1.0, 0.980, 0.880), smoothstep(0.93, 1.0, t)); }\n"
        + "vec3 scale(float t) { return uLook.z > 0.5 ? then(t) : now(t); }\n"
        + "void main() {\n"
        + "  vec4 c = texelFetch(uPic, ivec2(gl_FragCoord.xy), 0); float t = c.r;\n"
        // The air is never quite still.
        + "  float n = texture(uNoise, vAt / (uLook.w * 0.9) + vec2(uLook.x * 0.006, -uLook.x * 0.011)).r - 0.5; t += n * 0.022 * (1.0 - smoothstep(0.30, 0.55, t)) * smoothstep(0.0, 0.05, t);\n"
        + "  float water = c.g;\n"
        + "  if (uLook.y > 0.0) { float d = distance(vAt, uFrom.xy) / length(vec2(uLook.w, uFrom.z)); float r = uLook.y * 1.5 - d - n * 0.16 - 0.10; t = mix(t, 0.09 + n * 0.05, smoothstep(0.0, 0.05, r)); t += 1.1 * uFrom.w * exp(-r * r * 260.0); water *= 1.0 - smoothstep(-0.05, 0.05, r); }\n"
        + "  float v = clamp(t, 0.0, 0.9999) * 16.0, w = fwidth(v), i = floor(v), f = v - i;\n"
        + "  float e = clamp((f - 1.0) / max(w, 0.0001) + 1.0, 0.0, 1.0);\n"
        + "  vec3 k = mix(scale((i + 0.5) / 16.0), scale((min(i + 1.0, 15.0) + 0.5) / 16.0), e);\n"
        + "  k = mix(k, scale(clamp(t, 0.0, 1.0)), clamp((w - 0.7) * 1.4, 0.0, 1.0));\n"
        + "  k = mix(k, mix(vec3(0.03, 0.40, 0.62), vec3(0.50, 0.98, 0.94), clamp(t, 0.0, 1.0)), water);\n"
        + "  o = vec4(k, 1.0); }";
}
