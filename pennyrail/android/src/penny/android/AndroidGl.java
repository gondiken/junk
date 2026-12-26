package penny.android;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import penny.gfx.Gl;
import penny.gfx.Picture;

/** The renderer's graphics calls on the phone's OpenGL ES 2. */
final class AndroidGl implements Gl {
    private static final int[] SIZES = {3, 3, 3, 2};
    private final int[] one = new int[1];

    AndroidGl() {
        GLES20.glDisable(GLES20.GL_DITHER);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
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

    @Override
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

    @Override
    public int uniform(int p, String n) {
        return GLES20.glGetUniformLocation(p, n);
    }

    @Override
    public void use(int p) {
        GLES20.glUseProgram(p);
    }

    @Override
    public void set1(int l, float a) {
        GLES20.glUniform1f(l, a);
    }

    @Override
    public void set2(int l, float a, float b) {
        GLES20.glUniform2f(l, a, b);
    }

    @Override
    public void set3(int l, float a, float b, float c) {
        GLES20.glUniform3f(l, a, b, c);
    }

    @Override
    public void set4(int l, float a, float b, float c, float d) {
        GLES20.glUniform4f(l, a, b, c, d);
    }

    @Override
    public void matrix(int l, float[] m) {
        GLES20.glUniformMatrix4fv(l, 1, false, m, 0);
    }

    @Override
    public void sampler(int l, int unit) {
        GLES20.glUniform1i(l, unit);
    }

    @Override
    public int buffer(float[] d) {
        FloatBuffer b = ByteBuffer.allocateDirect(d.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(d).flip();
        GLES20.glGenBuffers(1, one, 0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, one[0]);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, d.length * 4, b, GLES20.GL_STATIC_DRAW);
        return one[0];
    }

    @Override
    public void deleteBuffer(int b) {
        one[0] = b;
        GLES20.glDeleteBuffers(1, one, 0);
    }

    @Override
    public void draw(int b, int n) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, b);
        for (int i = 0, at = 0; i < SIZES.length; at += SIZES[i++] * 4) {
            GLES20.glEnableVertexAttribArray(i);
            GLES20.glVertexAttribPointer(i, SIZES[i], GLES20.GL_FLOAT, false, 44, at);
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, n);
    }

    @Override
    public int texture(Picture p, boolean repeat) {
        GLES20.glGenTextures(1, one, 0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, one[0]);
        int f = p.channels == 3 ? GLES20.GL_RGB : GLES20.GL_RGBA;
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, f, p.w, p.h, 0, f, GLES20.GL_UNSIGNED_BYTE, ByteBuffer.wrap(p.data));
        // Smaller copies exist only for sides that are powers of two.
        boolean two = (p.w & p.w - 1) == 0 && (p.h & p.h - 1) == 0;
        if (two) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        filter(two ? GLES20.GL_LINEAR_MIPMAP_LINEAR : GLES20.GL_LINEAR, GLES20.GL_LINEAR, repeat && two ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE);
        return one[0];
    }

    private static void filter(int min, int mag, int edge) {
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, min);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, mag);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, edge);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, edge);
    }

    @Override
    public void delete(int texture) {
        one[0] = texture;
        GLES20.glDeleteTextures(1, one, 0);
    }

    @Override
    public void bind(int unit, int texture) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
    }

    @Override
    public int[] target(int size) {
        int[] r = new int[2];
        GLES20.glGenTextures(1, r, 1);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, r[1]);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, size, size, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        filter(GLES20.GL_NEAREST, GLES20.GL_NEAREST, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glGenRenderbuffers(1, one, 0);
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, one[0]);
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, size, size);
        GLES20.glGenFramebuffers(1, r, 0);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, r[0]);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, r[1], 0);
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, one[0]);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        return r;
    }

    @Override
    public void into(int frame, int w, int h) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frame);
        GLES20.glViewport(0, 0, w, h);
    }

    @Override
    public void clear(float r, float g, float b) {
        GLES20.glDepthMask(true);
        GLES20.glClearColor(r, g, b, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
    }

    @Override
    public void clearDepth() {
        GLES20.glDepthMask(true);
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT);
    }

    @Override
    public void mode(int blend, boolean test, boolean write) {
        if (blend == OPAQUE) GLES20.glDisable(GLES20.GL_BLEND);
        else {
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(blend == BLEND ? GLES20.GL_ONE : GLES20.GL_ZERO, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        }
        if (test) {
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        } else GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(write);
    }
}
