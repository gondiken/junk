package wort.android;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import wort.gfx.Gl;
import wort.gfx.Picture;

/** The renderer's graphics calls on the phone's OpenGL ES 2. */
final class AndroidGl implements Gl {
    private FloatBuffer tmp = floats(65536);
    private final int[] one = new int[1];

    AndroidGl() {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_DITHER);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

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
    public void set4(int l, float a, float b, float c, float d) {
        GLES20.glUniform4f(l, a, b, c, d);
    }

    @Override
    public void set3v(int l, int n, float[] v) {
        GLES20.glUniform3fv(l, n, v, 0);
    }

    @Override
    public void sampler(int l, int unit) {
        GLES20.glUniform1i(l, unit);
    }

    @Override
    public int buffer() {
        GLES20.glGenBuffers(1, one, 0);
        return one[0];
    }

    @Override
    public void stream(int buffer, float[] d, int n, int[] sizes) {
        if (n > tmp.capacity()) tmp = floats(n * 2);
        tmp.clear();
        tmp.put(d, 0, n);
        tmp.flip();
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, tmp, GLES20.GL_DYNAMIC_DRAW);
        int stride = 0, at = 0;
        for (int s : sizes) stride += s * 4;
        for (int i = 0; i < 6; i++) {
            if (i >= sizes.length) {
                GLES20.glDisableVertexAttribArray(i);
                continue;
            }
            GLES20.glEnableVertexAttribArray(i);
            GLES20.glVertexAttribPointer(i, sizes[i], GLES20.GL_FLOAT, false, stride, at);
            at += sizes[i] * 4;
        }
    }

    @Override
    public void drawTriangles(int n) {
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, n);
    }

    @Override
    public int texture(Picture p, boolean repeat) {
        GLES20.glGenTextures(1, one, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, one[0]);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        int f = p.channels == 1 ? GLES20.GL_LUMINANCE : p.channels == 3 ? GLES20.GL_RGB : GLES20.GL_RGBA;
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, f, p.w, p.h, 0, f, GLES20.GL_UNSIGNED_BYTE, ByteBuffer.wrap(p.data));
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        int edge = repeat ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE;
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, edge);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, edge);
        return one[0];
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
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
    }

    @Override
    public void viewport(int w, int h) {
        GLES20.glViewport(0, 0, w, h);
    }

    @Override
    public void clear(float r, float g, float b) {
        GLES20.glClearColor(r, g, b, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
    }

    @Override
    public void band(int y, int h) {
        if (h > 0) {
            GLES20.glEnable(GLES20.GL_SCISSOR_TEST);
            GLES20.glScissor(0, y, 16384, h);
        } else GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
    }
}
