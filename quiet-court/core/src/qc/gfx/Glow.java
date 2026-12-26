package qc.gfx;

/** Finishes each picture like a photograph taken at dusk: the place's own range of colours, and light that spills
 *  over from whatever is bright. The scene is drawn on the screen as usual, copied, and laid down again. */
final class Glow {
    /** Widths of the three small pictures the light is spread in; they stay the same on sharper screens. */
    private static final int[] WIDTH = {360, 135, 45};
    private final Gl gl;
    private final int down, downSet, blur, blurSet, last, quad;
    private final int[] lastTex = new int[4];
    private final int lastSet, lastTone;
    private final int[][] a = new int[3][], b = new int[3][];
    private final int[] h = new int[3];
    private int frame = -1, fw, fh, count;
    private float shape;
    private boolean broken;

    Glow(Gl gl, int quad) {
        this.gl = gl;
        this.quad = quad;
        String v = "attribute vec2 aP;varying vec2 vL;void main(){vL=aP*0.5+0.5;gl_Position=vec4(aP,0.0,1.0);}", p = "precision highp float;varying vec2 vL;uniform sampler2D uT;";
        String[] at = {"aP"};
        // Makes the picture smaller; the first time only what is bright comes through.
        down = gl.program(v, p + "uniform vec4 uD;void main(){vec3 s=texture2D(uT,vL+uD.xy*vec2(-0.25,-0.25)).rgb+texture2D(uT,vL+uD.xy*vec2(0.25,-0.25)).rgb"
            + "+texture2D(uT,vL+uD.xy*vec2(-0.25,0.25)).rgb+texture2D(uT,vL+uD.xy*vec2(0.25,0.25)).rgb;s*=0.25;"
            + "if(uD.z>0.5)s*=smoothstep(0.66,0.98,max(s.r,max(s.g,s.b)));gl_FragColor=vec4(s,1.0);}", at);
        // Thirteen neighbours in seven reads, by reading between two of them
        float[] k = new float[7];
        float sum = 0;
        for (int i = 0; i < 7; i++) {
            k[i] = (float) Math.exp(-i * i / 14.0);
            sum += i == 0 ? k[i] : 2 * k[i];
        }
        String taps = "vec3 s=texture2D(uT,vL).rgb*" + f(k[0] / sum) + ";";
        for (int i = 1; i < 7; i += 2) {
            String o = f(i + k[i + 1] / (k[i] + k[i + 1]));
            taps += "s+=(texture2D(uT,vL+uD.xy*" + o + ").rgb+texture2D(uT,vL-uD.xy*" + o + ").rgb)*" + f((k[i] + k[i + 1]) / sum) + ";";
        }
        blur = gl.program(v, p + "uniform vec4 uD;void main(){" + taps + "gl_FragColor=vec4(s,1.0);}", at);
        last = gl.program(v, p + "uniform sampler2D uA;uniform sampler2D uB;uniform sampler2D uC;uniform vec4 uS;uniform vec4 uQ[4];"
            + "float h(vec2 p){return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453);}"
            + "void main(){vec3 e=texture2D(uT,vL).rgb;float mx=max(e.r,max(e.g,e.b)),mn=min(e.r,min(e.g,e.b)),lm=dot(e,vec3(0.30,0.55,0.15));"
            // Dark to light runs through the four colours of the place; strong bright colours, such as a gold ball, stay themselves.
            + "float v=clamp(pow(lm,0.85)*1.02,0.0,1.0)*3.0;vec3 d=v<1.0?mix(uQ[0].rgb,uQ[1].rgb,v):v<2.0?mix(uQ[1].rgb,uQ[2].rgb,v-1.0):mix(uQ[2].rgb,uQ[3].rgb,v-2.0);"
            + "float keep=smoothstep(0.35,0.8,mx-mn)*smoothstep(0.55,0.9,mx);e=mix(e,d,0.62*(1.0-0.8*keep));"
            // The sky darkens behind the score.
            + "e*=1.0-uS.y*smoothstep(0.80,0.95,vL.y)*(1.0-smoothstep(0.68,0.86,lm));"
            + "vec3 c=e;if(uS.x>0.5){vec3 g=0.55*texture2D(uA,vL).rgb+0.45*texture2D(uB,vL).rgb+0.30*texture2D(uC,vL).rgb;c=1.0-(1.0-e)*(1.0-clamp(g,0.0,1.0));}"
            + "vec2 q=(vL-0.5)*vec2(0.9,1.0);c*=1.0-0.32*dot(q,q);float gr=h(floor(gl_FragCoord.xy)+uS.z)-0.5,lu=dot(c,vec3(0.33));c+=gr*(0.008+0.03*lu*(1.0-lu));gl_FragColor=vec4(c,1.0);}", at);
        downSet = gl.uniform(down, "uD");
        blurSet = gl.uniform(blur, "uD");
        String[] n = {"uT", "uA", "uB", "uC"};
        for (int i = 0; i < 4; i++) lastTex[i] = gl.uniform(last, n[i]);
        lastSet = gl.uniform(last, "uS");
        lastTone = gl.uniform(last, "uQ");
    }

    private static String f(float v) {
        return String.format(java.util.Locale.ROOT, "%.5f", v);
    }

    private void pass(int program, int set, int from, int[] to, int w, int h, float x, float y, float z) {
        gl.into(to);
        gl.viewport(w, h);
        gl.use(program);
        gl.bindTexture(from);
        gl.set4(set, x, y, z, 0);
        gl.bind(quad, new int[]{2});
        gl.drawTriangles(0, 3);
    }

    private final float[] tone = new float[16];

    /** Finishes what is on the screen. spill: let light spread; top: how much to darken the top. */
    void finish(int w, int hh, Venue v, boolean spill, float top) {
        if (broken) return;
        if (frame < 0 || w != fw || hh != fh) {
            if (frame >= 0) gl.drop(frame);
            frame = gl.frameTexture(w, hh);
            fw = w;
            fh = hh;
        }
        if (!gl.copyFrame(frame, w, hh)) {
            broken = true;
            return;
        }
        gl.blend(Gl.BLEND_OFF);
        gl.depth(false, false);
        gl.cull(false);
        if (spill) {
            float now = hh / (float) w;
            if (Math.abs(now - shape) > 0.02f) {
                for (int i = 0; i < 3; i++) {
                    if (a[i] != null) {
                        gl.drop(a[i][1]);
                        gl.drop(b[i][1]);
                    }
                    h[i] = Math.max(1, Math.round(WIDTH[i] * now));
                    a[i] = gl.target(WIDTH[i], h[i], false);
                    b[i] = gl.target(WIDTH[i], h[i], false);
                }
                shape = now;
            }
            int from = frame;
            for (int i = 0; i < 3; i++) {
                float x = 1f / WIDTH[i], y = 1f / h[i];
                pass(down, downSet, from, a[i], WIDTH[i], h[i], x, y, i == 0 ? 1 : 0);
                pass(blur, blurSet, a[i][1], b[i], WIDTH[i], h[i], x, 0, 0);
                pass(blur, blurSet, b[i][1], a[i], WIDTH[i], h[i], 0, y, 0);
                from = a[i][1];
            }
        }
        gl.into(null);
        gl.viewport(w, hh);
        // Nothing of the old picture is needed, which saves phones from loading it back.
        gl.clear(0, 0, 0);
        gl.use(last);
        for (int i = 1; i < 4; i++) {
            gl.sampler(lastTex[i], i);
            if (spill) gl.bindTexture(i, a[i - 1][1]);
        }
        gl.bindTexture(frame);
        gl.set4(lastSet, spill ? 1 : 0, top, ++count % 61, 0);
        for (int i = 0; i < 16; i++) tone[i] = i % 4 == 3 ? 1 : (v.tone[i / 4] >> 16 - 8 * (i % 4) & 255) / 255f;
        gl.set4v(lastTone, 4, tone);
        gl.bind(quad, new int[]{2});
        gl.drawTriangles(0, 3);
    }
}
