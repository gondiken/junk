package qc.android;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import qc.gfx.Gl;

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

    public void bind(int b, int[] sizes) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, b);
        int stride = 0, at = 0;
        for (int s : sizes) stride += s * 4;
        for (int i = 0; i < 6; i++) {
            if (i < sizes.length) {
                GLES20.glEnableVertexAttribArray(i);
                GLES20.glVertexAttribPointer(i, sizes[i], GLES20.GL_FLOAT, false, stride, at);
                at += sizes[i] * 4;
            } else GLES20.glDisableVertexAttribArray(i);
        }
    }

    public void drawTriangles(int first, int n) { GLES20.glDrawArrays(GLES20.GL_TRIANGLES, first, n); }

    public int indices(short[] d, int n) {
        java.nio.ShortBuffer b = ByteBuffer.allocateDirect(n * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
        b.put(d, 0, n);
        b.flip();
        GLES20.glGenBuffers(1, one, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, one[0]);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, n * 2, b, GLES20.GL_STATIC_DRAW);
        return one[0];
    }

    public void drawIndexed(int i, int first, int n) {
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, i);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, n, GLES20.GL_UNSIGNED_SHORT, first * 2);
    }

    public int alphaTexture(int w, int h, byte[] d) { return texture(w, h, d, false, GLES20.GL_ALPHA); }
    public int tileTexture(int w, int h, byte[] d) { return texture(w, h, d, true, GLES20.GL_ALPHA); }
    public int colorTexture(int w, int h, byte[] d, boolean tile) { return texture(w, h, d, tile, GLES20.GL_RGBA); }

    private int texture(int w, int h, byte[] d, boolean tile, int format) {
        GLES20.glGenTextures(1, one, 0);
        int t = one[0];
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        ByteBuffer b = null;
        if (d != null) {
            b = ByteBuffer.allocateDirect(d.length);
            b.put(d);
            b.flip();
        }
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, format, w, h, 0, format, GLES20.GL_UNSIGNED_BYTE, b);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, tile ? GLES20.GL_LINEAR_MIPMAP_LINEAR : GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, tile ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, tile ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE);
        if (tile) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        return t;
    }

    public void bindTexture(int t) { GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t); }
    public void bindTexture(int slot, int t) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + slot);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
    }

    public void sampler(int loc, int slot) { GLES20.glUniform1i(loc, slot); }

    public int[] target(int w, int h, boolean depth) {
        int t = texture(w, h, null, false, GLES20.GL_RGBA);
        GLES20.glGenFramebuffers(1, one, 0);
        int f = one[0];
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, f);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, t, 0);
        if (depth) {
            GLES20.glGenRenderbuffers(1, one, 0);
            GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, one[0]);
            GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, w, h);
            GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, one[0]);
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        return new int[]{f, t};
    }

    public int frameTexture(int w, int h) { return texture(w, h, null, false, GLES20.GL_RGB); }

    private int copies;

    public boolean copyFrame(int tex, int w, int h) {
        boolean first = copies++ < 3;
        if (first) while (GLES20.glGetError() != GLES20.GL_NO_ERROR) { }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
        GLES20.glCopyTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        // Asking for errors makes the phone wait, so only the first frames are checked.
        return !first || GLES20.glGetError() == GLES20.GL_NO_ERROR;
    }

    public void drop(int tex) {
        one[0] = tex;
        GLES20.glDeleteTextures(1, one, 0);
    }

    public void into(int[] t) { GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, t == null ? 0 : t[0]); }

    public void clearTo(float r, float g, float b, float a) {
        GLES20.glClearColor(r, g, b, a);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
    }

    public void clearDepth() {
        GLES20.glDepthMask(true);
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT);
    }

    public void viewport(int w, int h) { GLES20.glViewport(0, 0, w, h); }
    public void viewport(int x, int y, int w, int h) { GLES20.glViewport(x, y, w, h); }
    public void stencilClear() { GLES20.glStencilMask(255); GLES20.glClear(GLES20.GL_STENCIL_BUFFER_BIT); }

    public void clear(float r, float g, float b) {
        GLES20.glDepthMask(true);
        GLES20.glStencilMask(255);
        GLES20.glClearColor(r, g, b, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT | GLES20.GL_STENCIL_BUFFER_BIT);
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

    public void blend(int mode) {
        enable(GLES20.GL_BLEND, mode != BLEND_OFF);
        if (mode != BLEND_OFF)
            GLES20.glBlendFuncSeparate(GLES20.GL_SRC_ALPHA, mode == BLEND_ADD ? GLES20.GL_ONE : GLES20.GL_ONE_MINUS_SRC_ALPHA, GLES20.GL_ONE, GLES20.GL_ONE);
    }

    public void stencil(int mode) {
        enable(GLES20.GL_STENCIL_TEST, mode != STENCIL_OFF);
        if (mode == STENCIL_OFF) return;
        GLES20.glStencilFunc(GLES20.GL_EQUAL, 0, 255);
        GLES20.glStencilOp(GLES20.GL_KEEP, GLES20.GL_KEEP, GLES20.GL_INCR);
    }
}
