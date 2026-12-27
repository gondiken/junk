package heist.android;

import android.opengl.GLES30;
import heist.gfx.Gl;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/** The renderer's graphics calls on the phone's OpenGL ES 3. */
final class AndroidGl implements Gl {
    private FloatBuffer tmp = floats(65536);
    private final int[] one = new int[1];

    private static FloatBuffer floats(int n) { return ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); }

    private static int shader(int type, String src) {
        int s = GLES30.glCreateShader(type); GLES30.glShaderSource(s, src); GLES30.glCompileShader(s); int[] ok = new int[1]; GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("Shader: " + GLES30.glGetShaderInfoLog(s));
        return s;
    }

    public int program(String v, String f, String[] attributes) {
        int p = GLES30.glCreateProgram(); GLES30.glAttachShader(p, shader(GLES30.GL_VERTEX_SHADER, v)); GLES30.glAttachShader(p, shader(GLES30.GL_FRAGMENT_SHADER, f));
        for (int i = 0; i < attributes.length; i++) GLES30.glBindAttribLocation(p, i, attributes[i]);
        GLES30.glLinkProgram(p); GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, one, 0);
        if (one[0] == 0) throw new RuntimeException("Program: " + GLES30.glGetProgramInfoLog(p));
        return p;
    }

    public int uniform(int p, String n) { return GLES30.glGetUniformLocation(p, n); }
    public void use(int p) { GLES30.glUseProgram(p); }
    public void set4(int l, float a, float b, float c, float d) { GLES30.glUniform4f(l, a, b, c, d); }
    public void set4v(int l, int n, float[] v) { GLES30.glUniform4fv(l, n, v, 0); }
    public void sampler(int l, int u) { GLES30.glUniform1i(l, u); }

    private void upload(int b, float[] d, int n, boolean dynamic) {
        FloatBuffer f = tmp;
        if (n > f.capacity()) { f = floats(n); if (dynamic) tmp = f; }      // big one-off uploads are not worth keeping memory for
        f.clear(); f.put(d, 0, n); f.flip(); GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, b);
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, n * 4, f, dynamic ? GLES30.GL_DYNAMIC_DRAW : GLES30.GL_STATIC_DRAW);
    }

    public int buffer(float[] d, int n, boolean dynamic) { GLES30.glGenBuffers(1, one, 0); int b = one[0]; upload(b, d, n, dynamic); return b; }
    public void update(int b, float[] d, int n) { upload(b, d, n, true); }

    public int places(short[] d, int n) {
        GLES30.glGenBuffers(1, one, 0); int b = one[0]; ShortBuffer s = ByteBuffer.allocateDirect(n * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); s.put(d, 0, n); s.flip();
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, b); GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, n * 2, s, GLES30.GL_STATIC_DRAW); return b;
    }

    public void delete(int b) { one[0] = b; GLES30.glDeleteBuffers(1, one, 0); }

    public void bind(int b, int[] sizes) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, b); int stride = 0, o = 0; for (int s : sizes) stride += s * 4;
        for (int i = 0; i < 6; i++) { if (i >= sizes.length) { GLES30.glDisableVertexAttribArray(i); continue; } GLES30.glEnableVertexAttribArray(i); GLES30.glVertexAttribPointer(i, sizes[i], GLES30.GL_FLOAT, false, stride, o); o += sizes[i] * 4; }
    }

    public void triangles(int f, int n) { GLES30.glDrawArrays(GLES30.GL_TRIANGLES, f, n); }
    public void triangles(int b, int f, int n) { GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, b); GLES30.glDrawElements(GLES30.GL_TRIANGLES, n, GLES30.GL_UNSIGNED_SHORT, f * 2); }

    private static void look(boolean s) {
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, s ? GLES30.GL_LINEAR_MIPMAP_LINEAR : GLES30.GL_NEAREST);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, s ? GLES30.GL_LINEAR : GLES30.GL_NEAREST);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE); GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
    }

    public int texture(int w, int h, int ch, byte[] d, boolean smooth) {
        GLES30.glGenTextures(1, one, 0); int t = one[0]; GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t); GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1);
        ByteBuffer b = ByteBuffer.allocateDirect(d.length).order(ByteOrder.nativeOrder()); b.put(d); b.flip();
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, ch == 1 ? GLES30.GL_R8 : ch == 2 ? GLES30.GL_RG8 : GLES30.GL_RGBA8, w, h, 0, ch == 1 ? GLES30.GL_RED : ch == 2 ? GLES30.GL_RG : GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, b);
        if (smooth) GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D);
        look(smooth); return t;
    }

    public void bindTexture(int u, int t) { GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + u); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t); }

    public int[] film(int w, int h, int samples) {
        int[] v = new int[4]; GLES30.glGetIntegerv(GLES30.GL_MAX_SAMPLES, one, 0); int n = Math.min(samples, one[0]);
        GLES30.glGenFramebuffers(2, v, 0); GLES30.glGenTextures(1, v, 2); GLES30.glGenRenderbuffers(1, v, 3);
        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, v[3]); GLES30.glRenderbufferStorageMultisample(GLES30.GL_RENDERBUFFER, n, GLES30.GL_RGB10_A2, w, h);
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, v[0]); GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_RENDERBUFFER, v[3]); whole("film");
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, v[2]); GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGB10_A2, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_INT_2_10_10_10_REV, null); look(false);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR); GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, v[1]); GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, v[2], 0); whole("picture");
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0); return v;
    }
    private static void whole(String what) { int s = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER); if (s != GLES30.GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException(what + " " + s); }
    public void dropFilm(int[] v) { GLES30.glDeleteFramebuffers(2, v, 0); GLES30.glDeleteTextures(1, v, 2); GLES30.glDeleteRenderbuffers(1, v, 3); }
    public void expose(int[] v, int w, int h) { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, v[0]); GLES30.glViewport(0, 0, w, h); GLES30.glClearColor(0, 0, 0, 0); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT); }
    public void develop(int[] v, int w, int h) {
        GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, v[0]); GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, v[1]); GLES30.glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GLES30.GL_COLOR_BUFFER_BIT, GLES30.GL_NEAREST);
        one[0] = GLES30.GL_COLOR_ATTACHMENT0; GLES30.glInvalidateFramebuffer(GLES30.GL_READ_FRAMEBUFFER, 1, one, 0);     // the gathered rays need not be kept, which saves a phone much work
    }
    public void screen(int w, int h, float r, float g, float b) { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0); GLES30.glViewport(0, 0, w, h); GLES30.glClearColor(r, g, b, 1); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT); }
    public void blend(int m) { GLES30.glDisable(GLES30.GL_DEPTH_TEST); if (m == OFF) { GLES30.glDisable(GLES30.GL_BLEND); return; } GLES30.glEnable(GLES30.GL_BLEND); GLES30.glBlendFunc(GLES30.GL_ONE, m == ADD ? GLES30.GL_ONE : GLES30.GL_ONE_MINUS_SRC_ALPHA); }
}
