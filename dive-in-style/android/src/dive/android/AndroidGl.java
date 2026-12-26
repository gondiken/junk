package dive.android;

import android.opengl.GLES20;
import dive.gfx.Gl;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** The renderer's graphics calls on the phone's OpenGL ES 2. */
final class AndroidGl implements Gl {
    private static final String[] CORNER = {"aAt", "aTwo", "aThree", "aMore"};
    private static final int[] PARTS = {2, 2, 3, 2};
    private final int[] one = new int[1];
    private static final int BUFFERS = 12;
    private final int[] buffers = new int[BUFFERS];
    private int turn, wide, high, target;
    private IntBuffer ints = ByteBuffer.allocateDirect(4 * 3 * 65536).order(ByteOrder.nativeOrder()).asIntBuffer();
    private FloatBuffer floats = ByteBuffer.allocateDirect(4 * 9 * 8192).order(ByteOrder.nativeOrder()).asFloatBuffer();

    AndroidGl() {
        GLES20.glGenBuffers(BUFFERS, buffers, 0);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
    }

    /** The size of the screen in pixels. */
    void size(int w, int h) {
        wide = w;
        high = target = h;
        GLES20.glViewport(0, 0, w, h);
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
    public int program(String vertex, String fragment) {
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, vertex));
        GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, fragment));
        for (int i = 0; i < CORNER.length; i++) GLES20.glBindAttribLocation(p, i, CORNER[i]);
        GLES20.glLinkProgram(p);
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, one, 0);
        if (one[0] == 0) throw new RuntimeException("Program: " + GLES20.glGetProgramInfoLog(p));
        return p;
    }

    @Override
    public int uniform(int program, String name) { return GLES20.glGetUniformLocation(program, name); }
    @Override
    public void use(int program) { GLES20.glUseProgram(program); }
    @Override
    public void set4(int at, float a, float b, float c, float d) { GLES20.glUniform4f(at, a, b, c, d); }
    @Override
    public void setSampler(int at, int unit) { GLES20.glUniform1i(at, unit); }

    private int picture(int w, int h, ByteBuffer b, boolean repeat) {
        GLES20.glGenTextures(1, one, 0);
        int t = one[0], wrap = repeat ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE;
        bind(0, t);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b);
        if (repeat) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, repeat ? GLES20.GL_LINEAR_MIPMAP_LINEAR : GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap);
        return t;
    }

    @Override
    public int texture(int w, int h, byte[] rgba) {
        ByteBuffer b = ByteBuffer.allocateDirect(rgba.length);
        b.put(rgba);
        b.flip();
        return picture(w, h, b, true);
    }

    @Override
    public int[] sheet(int w, int h) {
        int t = picture(w, h, null, false);
        GLES20.glGenFramebuffers(1, one, 0);
        int f = one[0];
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, f);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, t, 0);
        if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) != GLES20.GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("Sheet " + w + " x " + h);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        return new int[]{t, f};
    }

    @Override
    public void deleteSheet(int[] s) {
        one[0] = s[0];
        GLES20.glDeleteTextures(1, one, 0);
        one[0] = s[1];
        GLES20.glDeleteFramebuffers(1, one, 0);
    }

    @Override
    public void onto(int[] s, int w, int h) {
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, s == null ? 0 : s[1]);
        target = s == null ? high : h;
        GLES20.glViewport(0, 0, s == null ? wide : w, target);
    }

    @Override
    public void bind(int unit, int texture) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
    }

    @Override
    public void clear(float r, float g, float b) {
        GLES20.glClearColor(r, g, b, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
    }

    @Override
    public void band(int top, int bottom) {
        if (bottom < 0) {
            GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
            return;
        }
        GLES20.glEnable(GLES20.GL_SCISSOR_TEST);
        GLES20.glScissor(0, target - bottom, 8192, Math.max(0, bottom - top));
    }

    /** A few buffers in turn, so that the phone need not wait for the last frame's. */
    private void next() {
        turn = (turn + 1) % BUFFERS;
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffers[turn]);
    }

    @Override
    public void paint(int[] data, int corners) {
        int n = corners * 3;
        if (n > ints.capacity()) ints = ByteBuffer.allocateDirect(n * 6).order(ByteOrder.nativeOrder()).asIntBuffer();
        ints.clear();
        ints.put(data, 0, n);
        ints.flip();
        next();
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, ints, GLES20.GL_STREAM_DRAW);
        GLES20.glEnableVertexAttribArray(0);
        GLES20.glEnableVertexAttribArray(1);
        GLES20.glDisableVertexAttribArray(2);
        GLES20.glDisableVertexAttribArray(3);
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 12, 0);
        GLES20.glVertexAttribPointer(1, 4, GLES20.GL_UNSIGNED_BYTE, true, 12, 8);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, corners);
    }

    @Override
    public void solid(float[] data, int corners) {
        int n = corners * 9;
        if (n > floats.capacity()) floats = ByteBuffer.allocateDirect(n * 6).order(ByteOrder.nativeOrder()).asFloatBuffer();
        floats.clear();
        floats.put(data, 0, n);
        floats.flip();
        next();
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, floats, GLES20.GL_STREAM_DRAW);
        for (int i = 0, o = 0; i < 4; i++) {
            GLES20.glEnableVertexAttribArray(i);
            GLES20.glVertexAttribPointer(i, PARTS[i], GLES20.GL_FLOAT, false, 36, o * 4);
            o += PARTS[i];
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, corners);
    }
}
