package hoop.android;

import android.opengl.GLES20;
import android.opengl.GLES30;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import hoop.gfx.Gl;

/** The game's graphics calls on the phone's OpenGL ES 3. */
final class AndroidGl implements Gl {
    private FloatBuffer tmp = floats(262144);
    private ShortBuffer tmpCorners = shorts(131072);
    private int cornerBuffer;
    private final int[] one = new int[1];

    private static FloatBuffer floats(int n) {
        return ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    private static ShortBuffer shorts(int n) {
        return ByteBuffer.allocateDirect(n * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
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
    public void set2(int l, float a, float b) { GLES20.glUniform2f(l, a, b); }
    public void set4(int l, float a, float b, float c, float d) { GLES20.glUniform4f(l, a, b, c, d); }
    public void sampler(int l, int unit) { GLES20.glUniform1i(l, unit); }

    public int buffer() {
        GLES20.glGenBuffers(1, one, 0);
        return one[0];
    }

    public void draw(int buffer, float[] d, int n, int[] sizes, short[] corners, int count) {
        if (n > tmp.capacity()) tmp = floats(n);
        tmp.clear();
        tmp.put(d, 0, n);
        tmp.flip();
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, tmp, GLES20.GL_STREAM_DRAW);
        int stride = 0, at = 0;
        for (int s : sizes) stride += s;
        for (int i = 0; i < sizes.length; i++) {
            GLES20.glEnableVertexAttribArray(i);
            GLES20.glVertexAttribPointer(i, sizes[i], GLES20.GL_FLOAT, false, stride * 4, at * 4);
            at += sizes[i];
        }
        if (count > tmpCorners.capacity()) tmpCorners = shorts(count);
        tmpCorners.clear();
        tmpCorners.put(corners, 0, count);
        tmpCorners.flip();
        if (cornerBuffer == 0) cornerBuffer = buffer();
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, cornerBuffer);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, count * 2, tmpCorners, GLES20.GL_STREAM_DRAW);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, count, GLES20.GL_UNSIGNED_SHORT, 0);
    }

    private static void edges(int filter, boolean repeat) {
        int e = repeat ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE;
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, e);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, e);
    }

    public int texture(int w, int h, byte[] d, boolean repeat) {
        GLES20.glGenTextures(1, one, 0);
        int t = one[0];
        GLES20.glActiveTexture(GLES20.GL_TEXTURE7);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        ByteBuffer b = ByteBuffer.allocateDirect(d.length);
        b.put(d);
        b.flip();
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b);
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        edges(GLES20.GL_LINEAR_MIPMAP_LINEAR, repeat);
        return t;
    }

    public void bindTexture(int unit, int t) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
    }

    public int[] target(int w, int h) {
        int[] o = new int[2];
        GLES20.glGenFramebuffers(1, o, 0);
        GLES20.glGenTextures(1, o, 1);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, o[0]);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE7);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, o[1]);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        edges(GLES20.GL_LINEAR, false);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, o[1], 0);
        int s = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
        if (s != GLES20.GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("Drawing surface: " + s);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        return o;
    }

    public void dropTarget(int[] t) {
        GLES20.glDeleteFramebuffers(1, t, 0);
        GLES20.glDeleteTextures(1, t, 1);
    }

    public void into(int[] t) { GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, t == null ? 0 : t[0]); }
    public void viewport(int w, int h) { GLES20.glViewport(0, 0, w, h); }

    public void clear(float r, float g, float b, float a) {
        GLES20.glStencilMask(255);
        GLES20.glClearColor(r, g, b, a);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_STENCIL_BUFFER_BIT);
    }

    public void blend(int mode) {
        GLES20.glEnable(GLES20.GL_BLEND);
        if (mode == MOST) {
            GLES20.glBlendEquation(GLES30.GL_MAX);
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE);
        } else {
            GLES20.glBlendEquation(GLES20.GL_FUNC_ADD);
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    public void sheet(int mark) {
        if (mark == 0) {
            GLES20.glDisable(GLES20.GL_STENCIL_TEST);
            return;
        }
        GLES20.glEnable(GLES20.GL_STENCIL_TEST);
        GLES20.glStencilFunc(mark > 0 ? GLES20.GL_ALWAYS : GLES20.GL_EQUAL, Math.abs(mark), 255);
        GLES20.glStencilOp(GLES20.GL_KEEP, GLES20.GL_KEEP, mark > 0 ? GLES20.GL_REPLACE : GLES20.GL_KEEP);
    }

    public void window(int x, int y, int w, int h) {
        if (w <= 0) {
            GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
            return;
        }
        GLES20.glEnable(GLES20.GL_SCISSOR_TEST);
        GLES20.glScissor(x, y, w, h);
    }
}
