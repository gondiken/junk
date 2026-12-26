package penny.gfx;

final class Shaders {
    static final String[] ATTRIBUTES = {"aPlace", "aNormal", "aAlong", "aUv"};

    static final String TIN_V = "attribute vec3 aPlace, aNormal, aAlong; attribute vec2 aUv;"
        + "uniform mat4 uView, uModel, uSun; varying vec3 vPlace, vNormal, vAlong, vSun; varying vec2 vUv;"
        + "void main() {"
        + "  vec4 p = uModel * vec4(aPlace, 1.0); vPlace = p.xyz; vNormal = (uModel * vec4(aNormal, 0.0)).xyz; vAlong = (uModel * vec4(aAlong, 0.0)).xyz; vUv = aUv;"
        + "  vSun = (uSun * vec4(p.xyz + normalize(vNormal) * .025, 1.0)).xyz * .5 + .5; gl_Position = uView * p; }";

    /** Printed tin: ink under varnish under a playroom window, bare metal where it is rubbed. */
    static final String TIN_F = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "varying vec3 vPlace, vNormal, vAlong, vSun; varying vec2 vUv;"
        + "uniform sampler2D tInk, tPress, tRoom, tShade; uniform vec3 uEye, uTint, uLamp; uniform vec4 uLook, uLean, uFade; uniform float uSoft;"
        + "float open(vec2 p, float z) { vec4 d = texture2D(tShade, p); return step(z, dot(d, vec4(1.0, 1.0 / 255.0, 1.0 / 65025.0, 0.0)) + .0022); }"
        + "vec3 room(vec3 r, float blur) { r = normalize(r + vec3(uLean.x, 0.0, uLean.y)); return texture2D(tRoom, vec2(atan(r.x, -r.z) * .15915 + .5, .5 - asin(clamp(r.y, -1.0, 1.0)) * .3183), blur).rgb; }"
        + "void main() {"
        + "  vec4 ink = texture2D(tInk, vUv); vec3 press = texture2D(tPress, vUv).xyz;"
        + "  if (uLook.w > .5 && ink.a < .5) discard;"
        + "  vec3 N = normalize(vNormal); if (dot(N, uEye - vPlace) < 0.0) N = -N; vec3 T = normalize(vAlong - N * dot(N, vAlong)), B = cross(T, N);"
        + "  vec2 d = (press.xy - .502) * uLook.z; vec3 n = normalize(N + T * d.x - B * d.y);"
        + "  vec3 V = normalize(uEye - vPlace); float nv = max(dot(n, V), 0.0);"
        + "  vec3 c = ink.rgb * ink.rgb; c *= mix(vec3(1.0), uTint * uTint, uLook.w > .5 ? 0.0 : ink.a);"
        + "  float metal = max(press.z, uLook.x);"
        + "  vec2 px = vec2(1.0 / 1024.0); float z = min(vSun.z, 1.0), s = 0.0; vec2 q = vSun.xy;"
        + "  s += open(q + px * vec2(-.9, -.4), z) + open(q + px * vec2(.4, -.9), z) + open(q + px * vec2(.9, .4), z) + open(q + px * vec2(-.4, .9), z);"
        + "  s += open(q + px * vec2(-1.7, 1.1), z) + open(q + px * vec2(1.1, 1.7), z) + open(q + px * vec2(1.7, -1.1), z) + open(q + px * vec2(-1.1, -1.7), z);"
        + "  s = mix(1.0, s * .125, uSoft);"
        + "  float l = max(dot(n, uLamp), 0.0) * s; float up = n.y * .5 + .5;"
        + "  float low = mix(.52, 1.0, clamp(vPlace.y * 5.0 + N.y * N.y * 1.2, 0.0, 1.0)); low = mix(1.0, low, uSoft);"
        + "  vec3 light = vec3(1.42, 1.30, 1.10) * l + mix(vec3(.21, .17, .15), vec3(.44, .47, .52), up) * low;"
        + "  vec3 R = reflect(-V, n); float f = .035 + .75 * pow(1.0 - nv, 5.0);"
        + "  vec3 shine = room(R, 0.0); vec3 dull = room(R, 2.5);"
        + "  vec3 o = c * light + shine * shine * f * uLook.y * mix(.45, 1.0, s);"
        + "  vec3 h = normalize(uLamp + V); float g = pow(max(dot(n, h), 0.0), 90.0); o += vec3(1.0, .93, .8) * g * .55 * uLook.y * s;"
        + "  vec3 m = mix(vec3(.72, .70, .66), c * 1.25, uLook.x * .9); vec3 bare = m * (shine * shine * 1.3 + dull * dull * 1.3 + light * .3) * low + vec3(1.0, .95, .85) * g * 1.3 * s;"
        + "  o = mix(o, bare, metal);"
        + "  o = mix(o, uFade.rgb, uFade.a);"
        + "  o = o / (1.0 + max(o - .72, 0.0) * .7);"
        + "  gl_FragColor = vec4(sqrt(max(o, 0.0)), 1.0); }";

    static final String DEPTH_V = "attribute vec3 aPlace, aNormal, aAlong; attribute vec2 aUv; uniform mat4 uSun, uModel; varying float vZ; varying vec2 vUv;"
        + "void main() { gl_Position = uSun * uModel * vec4(aPlace, 1.0); vZ = gl_Position.z * .5 + .5; vUv = aUv + aNormal.xy * .0 + aAlong.xy * .0; }";
    static final String DEPTH_F = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "varying float vZ; varying vec2 vUv; uniform sampler2D tInk; uniform vec4 uLook;"
        + "void main() { if (uLook.w > .5 && texture2D(tInk, vUv).a < .5) discard;"
        + "  vec3 e = fract(vZ * vec3(1.0, 255.0, 65025.0)); e.xy -= e.yz / 255.0; gl_FragColor = vec4(e, 1.0); }";

    /** Soft dark and light spots: contact shadows, glows and the closing curtain. */
    static final String SPOT_V = "attribute vec3 aPlace, aNormal, aAlong; attribute vec2 aUv; uniform mat4 uView, uModel; varying vec2 vUv;"
        + "void main() { gl_Position = uView * uModel * vec4(aPlace + aNormal * .0 + aAlong * .0, 1.0); vUv = aUv; }";
    static final String SPOT_F = "precision mediump float; varying vec2 vUv; uniform vec4 uTone, uShape;"
        + "void main() { vec2 p = abs(vUv * 2.0 - 1.0); float d;"
        + "  if (uShape.x > 2.5) d = 1.0 - smoothstep(uShape.y, 1.0, length(p));"
        + "  else if (uShape.x < .5) { vec2 q = max(p - uShape.y, 0.0) / (1.0 - uShape.y); d = 1.0 - smoothstep(0.0, 1.0, length(q)); }"
        + "  else if (uShape.x < 1.5) { float r = length(p); d = smoothstep(uShape.y - uShape.z, uShape.y, r) * (1.0 - smoothstep(uShape.y, uShape.y + uShape.z, r)); }"
        + "  else d = 1.0;"
        + "  gl_FragColor = vec4(uTone.rgb * uTone.a * d, uTone.a * d); }";
}
