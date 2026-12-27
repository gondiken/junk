package chalk.android;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import chalk.gfx.Gl;

/** The renderer's graphics calls on the phone's OpenGL ES 2. */
final class AndroidGl implements Gl {
    private FloatBuffer tmp = floats(65536);
    private final int[] one = new int[1];

    private static FloatBuffer floats(int n) {
        return ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    private static int shader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("Shader: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }

    public int program(String v, String f, String[] attributes) {
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, v));
        GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, f));
        for (int i = 0; i < attributes.length; i++) GLES20.glBindAttribLocation(p, i, attributes[i]);
        GLES20.glLinkProgram(p);
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, one, 0);
        if (one[0] == 0) throw new RuntimeException("Program: " + GLES20.glGetProgramInfoLog(p));
        return p;
    }

    public int uniform(int p, String n) { return GLES20.glGetUniformLocation(p, n); }
    public void use(int p) { GLES20.glUseProgram(p); }
    public void set1(int l, float a) { GLES20.glUniform1f(l, a); }
    public void set4(int l, float a, float b, float c, float d) { GLES20.glUniform4f(l, a, b, c, d); }
    public void set4v(int l, int n, float[] v) { GLES20.glUniform4fv(l, n, v, 0); }
    public void setMatrix(int l, float[] m) { GLES20.glUniformMatrix4fv(l, 1, false, m, 0); }

    private void upload(int b, float[] d, int n, boolean dynamic) {
        FloatBuffer f = tmp;
        if (n > f.capacity()) {
            f = floats(n);
            // Big one-off uploads (scenery) are not worth keeping memory for.
            if (dynamic) tmp = f;
        }
        f.clear();
        f.put(d, 0, n);
        f.flip();
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, b);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, f, dynamic ? GLES20.GL_DYNAMIC_DRAW : GLES20.GL_STATIC_DRAW);
    }

    public int buffer(float[] d, int n, boolean dynamic) {
        GLES20.glGenBuffers(1, one, 0);
        int b = one[0];
        upload(b, d, n, dynamic);
        return b;
    }

    public void update(int b, float[] d, int n) { upload(b, d, n, true); }

    public void delete(int b) {
        one[0] = b;
        GLES20.glDeleteBuffers(1, one, 0);
    }

    private ByteBuffer live;
    public int live(int t, int w, int h, byte[] d) {
        if (live == null || live.capacity() < d.length) live = ByteBuffer.allocateDirect(d.length);
        live.clear(); live.put(d); live.flip(); GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        if (t >= 0) { GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t); GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, live); return t; }
        GLES20.glGenTextures(1, one, 0); t = one[0]; GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t); GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, live);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE); return t;
    }

    public void freeTexture(int t) {
        one[0] = t;
        GLES20.glDeleteTextures(1, one, 0);
    }

    public void bind(int b, int[] sizes) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, b);
        int stride = 0, at = 0;
        for (int s : sizes) stride += s * 4;
        for (int i = 0; i < 4; i++) {
            if (i < sizes.length) {
                GLES20.glEnableVertexAttribArray(i);
                GLES20.glVertexAttribPointer(i, sizes[i], GLES20.GL_FLOAT, false, stride, at);
                at += sizes[i] * 4;
            } else GLES20.glDisableVertexAttribArray(i);
        }
    }

    public void drawTriangles(int first, int n) { GLES20.glDrawArrays(GLES20.GL_TRIANGLES, first, n); }

    private ShortBuffer small = shorts(65536);
    private static ShortBuffer shorts(int n) { return ByteBuffer.allocateDirect(n * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); }
    private void upload(int b, short[] d, int n, boolean dynamic) {
        if (n > small.capacity()) small = shorts(n + n / 2);
        small.clear(); small.put(d, 0, n); small.flip();
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, b);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, n * 2, small, dynamic ? GLES20.GL_DYNAMIC_DRAW : GLES20.GL_STATIC_DRAW);
    }
    public int places(short[] d, int n, boolean dynamic) { GLES20.glGenBuffers(1, one, 0); int b = one[0]; upload(b, d, n, dynamic); return b; }
    public void updatePlaces(int b, short[] d, int n) { upload(b, d, n, true); }
    public void drawPlaces(int b, int n) { GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, b); GLES20.glDrawElements(GLES20.GL_TRIANGLES, n, GLES20.GL_UNSIGNED_SHORT, 0); }

    public int alphaTexture(int w, int h, byte[] d) {
        GLES20.glGenTextures(1, one, 0);
        int t = one[0];
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        ByteBuffer b = ByteBuffer.allocateDirect(d.length);
        b.put(d);
        b.flip();
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_ALPHA, w, h, 0, GLES20.GL_ALPHA, GLES20.GL_UNSIGNED_BYTE, b);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        return t;
    }

    public void bindTexture(int t) { bindTexture(0, t); }

    public int texture(int w, int h, byte[] d, boolean repeat) {
        GLES20.glGenTextures(1, one, 0);
        int t = one[0];
        bindTexture(0, t);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        ByteBuffer b = ByteBuffer.allocateDirect(d.length);
        b.put(d);
        b.flip();
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b);
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        int wrap = repeat ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE;
        filter(GLES20.GL_LINEAR_MIPMAP_LINEAR, GLES20.GL_LINEAR, wrap);
        return t;
    }

    private static void filter(int small, int large, int wrap) {
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, small);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, large);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap);
    }

    public void bindTexture(int unit, int t) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
    }

    public void sampler(int l, int unit) { GLES20.glUniform1i(l, unit); }

    public int[] target(int w, int h, boolean smooth) {
        GLES20.glGenTextures(1, one, 0);
        int t = one[0];
        bindTexture(0, t);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        filter(smooth ? GLES20.GL_LINEAR : GLES20.GL_NEAREST, smooth ? GLES20.GL_LINEAR : GLES20.GL_NEAREST, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glGenRenderbuffers(1, one, 0);
        int r = one[0];
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, r);
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, w, h);
        GLES20.glGenFramebuffers(1, one, 0);
        int f = one[0];
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, f);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, t, 0);
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, r);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        return new int[]{f, t};
    }

    public void into(int target) { GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, Math.max(0, target)); }
    public void viewport(int x, int y, int w, int h) { GLES20.glViewport(x, y, w, h); }
    public void viewport(int w, int h) { GLES20.glViewport(0, 0, w, h); }

    public void clear(float r, float g, float b) {
        GLES20.glDepthMask(true);
        GLES20.glStencilMask(255);
        GLES20.glClearColor(r, g, b, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT | GLES20.GL_STENCIL_BUFFER_BIT);
    }

    public void clear(float r, float g, float b, float a) {
        GLES20.glDepthMask(true);
        GLES20.glClearColor(r, g, b, a);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
    }

    private static void enable(int cap, boolean on) {
        if (on) GLES20.glEnable(cap); else GLES20.glDisable(cap);
    }

    public void depth(boolean test, boolean write) {
        enable(GLES20.GL_DEPTH_TEST, test);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        GLES20.glDepthMask(write);
    }

    public void cull(boolean on) { enable(GLES20.GL_CULL_FACE, on); }

    public void front(boolean usual) { GLES20.glFrontFace(usual ? GLES20.GL_CCW : GLES20.GL_CW); }

    public void blend(int mode) {
        enable(GLES20.GL_BLEND, mode != BLEND_OFF);
        if (mode == BLEND_DONE) GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        else if (mode == BLEND_RUB) GLES20.glBlendFunc(GLES20.GL_ZERO, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        else if (mode != BLEND_OFF) {
            int rest = mode == BLEND_ADD ? GLES20.GL_ONE : GLES20.GL_ONE_MINUS_SRC_ALPHA;
            GLES20.glBlendFuncSeparate(GLES20.GL_SRC_ALPHA, rest, GLES20.GL_ONE, rest);
        }
    }

    public void stencil(int mode) {
        enable(GLES20.GL_STENCIL_TEST, mode != STENCIL_OFF);
        if (mode == STENCIL_OFF) return;
        GLES20.glStencilFunc(GLES20.GL_EQUAL, 0, 255);
        GLES20.glStencilOp(GLES20.GL_KEEP, GLES20.GL_KEEP, GLES20.GL_INCR);
    }
}
