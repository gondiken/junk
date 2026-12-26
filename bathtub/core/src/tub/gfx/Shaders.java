package tub.gfx;

/** What the graphics chip runs: ink on paper that can be marked in the one colour, bleed in, and stand in lamplight at night. */
final class Shaders {
    private Shaders() {}

    static final String VERTEX = "#version 300 es\n"
        + "in vec2 aAt, aUv, aTurn; in vec4 aOne, aTwo; uniform vec4 uSize; out vec2 vUv, vAt; out vec4 vOne, vTwo;\n"
        + "void main() { vUv = aUv; vAt = aAt; vOne = aOne; vTwo = aTwo; gl_Position = vec4(aAt.x * uSize.x - 1.0, 1.0 - aAt.y * uSize.y, 0.0, 1.0); }";

    /**
     * vOne: colour and strength. vTwo: how much of the one colour, how far the ink has come in, how little the night touches it, and how much is only an outline of paper.
     * uNight: how dark, noise size, unused, blue instead of yellow. uLamp: place, reach and strength of each light.
     */
    static final String INK = "#version 300 es\nprecision highp float; precision highp sampler2D;\n"
        + "in vec2 vUv, vAt; in vec4 vOne, vTwo; out vec4 o;\n"
        + "uniform sampler2D uPic, uNoise; uniform vec4 uNight, uLamp0, uLamp1, uLamp2;\n"
        + "float lamp(vec4 l, float n) { float d = distance(vAt, l.xy) / max(l.z, 1.0); return l.w * (1.0 - smoothstep(0.25, 1.0, d + (n - 0.5) * 0.18)); }\n"
        + "void main() {\n"
        + "  vec4 c = texture(uPic, vUv); float n = texture(uNoise, vAt / uNight.y).r;\n"
        + "  float a = c.a * vOne.a * smoothstep(n - 0.08, n + 0.08, vTwo.g * 1.18 - 0.09);\n"
        + "  if (a < 0.002) discard;\n"
        + "  vec3 mark = mix(vec3(1.0, 0.76, 0.14), vec3(0.42, 0.70, 0.98), uNight.w);\n"
        + "  vec3 k = c.rgb * vOne.rgb; k = mix(k, vec3(dot(k, vec3(0.34))) * 0.4 + 0.58, vTwo.a); k *= mix(vec3(1.0), mark, vTwo.r);\n"
        + "  if (uNight.x > 0.0) { float l = clamp(lamp(uLamp0, n) + lamp(uLamp1, n) + lamp(uLamp2, n), 0.0, 1.0);\n"
        + "    vec3 dark = vec3(0.27, 0.31, 0.43); vec3 warm = mix(vec3(1.08, 0.97, 0.70), vec3(0.88, 1.0, 1.14), uNight.w);\n"
        + "    k *= mix(vec3(1.0), mix(dark, warm, l), uNight.x * (1.0 - vTwo.b)); }\n"
        + "  o = vec4(k * a, a); }";
}
