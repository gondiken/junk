package rule.android;

import android.opengl.GLES20;
import android.opengl.GLES30;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import rule.gfx.Gl;

/** The renderer's graphics calls on the phone's OpenGL ES 3. */
final class AndroidGl implements Gl {
    private static final String[] CORNER = {"aAt", "aUv", "aTurn", "aOne", "aTwo"};
    /** The most corners one draw can count with 16 bits, in whole quads. */
    private static final int MOST = 65536;
    private final int[] one = new int[1];
    private static final int CORNERS = 5;
    private final int[] buffers = new int[CORNERS + 1];
    private int turn;
    private IntBuffer room = ints(8 * 4096);
    private int w, h;

    AndroidGl() {
        GLES20.glGenBuffers(buffers.length, buffers, 0);
        ShortBuffer s = ByteBuffer.allocateDirect(MOST / 4 * 12).order(ByteOrder.nativeOrder()).asShortBuffer();
        for (int i = 0; i < MOST; i += 4) {
            s.put((short) i).put((short) (i + 1)).put((short) (i + 2));
            s.put((short) i).put((short) (i + 2)).put((short) (i + 3));
        }
        s.flip();
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, buffers[CORNERS]);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, MOST / 4 * 12, s, GLES20.GL_STATIC_DRAW);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
    }

    /** The size of the screen in pixels. */
    void size(int w, int h) {
        this.w = w;
        this.h = h;
        into(-1, 0, 0);
    }

    private static IntBuffer ints(int n) { return ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asIntBuffer(); }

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

    @Override
    public int texture(int w, int h, byte[] rgba, boolean mips) {
        GLES20.glGenTextures(1, one, 0);
        int t = one[0];
        bind(0, t);
        ByteBuffer b = null;
        if (rgba != null) {
            b = ByteBuffer.allocateDirect(rgba.length);
            b.put(rgba);
            b.flip();
        }
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b);
        if (mips) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, mips ? GLES20.GL_LINEAR_MIPMAP_LINEAR : GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        return t;
    }

    @Override
    public int[] target(int w, int h) {
        int t = texture(w, h, null, false);
        GLES20.glGenFramebuffers(1, one, 0);
        int f = one[0];
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, f);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, t, 0);
        into(-1, 0, 0);
        return new int[]{f, t};
    }

    @Override
    public void delete(int[] target) {
        one[0] = target[0];
        GLES20.glDeleteFramebuffers(1, one, 0);
        one[0] = target[1];
        GLES20.glDeleteTextures(1, one, 0);
    }

    @Override
    public void deleteTexture(int texture) {
        one[0] = texture;
        GLES20.glDeleteTextures(1, one, 0);
    }

    private IntBuffer fresh;

    @Override
    public void renew(int texture, int w, int y, int rows, int[] knots) {
        if (fresh == null || fresh.capacity() < w * rows) fresh = ints(w * rows);
        fresh.clear();
        fresh.put(knots, w * y, w * rows);
        fresh.flip();
        bind(0, texture);
        GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, y, w, rows, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, fresh);
    }

    @Override
    public void repeat(int texture) {
        bind(0, texture);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT);
    }

    @Override
    public void bind(int unit, int texture) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
    }

    @Override
    public void into(int frame, int w, int h) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, Math.max(0, frame));
        if (frame < 0) GLES20.glViewport(0, 0, this.w, this.h); else GLES20.glViewport(0, 0, w, h);
    }

    @Override
    public void clear(float r, float g, float b, float a) {
        GLES20.glClearColor(r, g, b, a);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
    }

    @Override
    public void quads(int[] data, int n) {
        if (n * 8 > room.capacity()) room = ints(n * 12);
        room.clear();
        room.put(data, 0, n * 8);
        room.flip();
        // A few buffers in turn, so that the phone need not wait for the last frame's.
        turn = (turn + 1) % CORNERS;
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffers[turn]);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 32, room, GLES20.GL_STREAM_DRAW);
        draw(n);
    }

    @Override
    public void mips(int texture) {
        bind(0, texture);
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR);
    }

    @Override
    public int field(int w, int h) {
        int t = texture(1, 1, null, false);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_R16F, w, h, 0, GLES30.GL_RED, GLES20.GL_FLOAT, null);
        return t;
    }

    @Override
    public void renewField(int texture, int w, int h, float[] a) {
        FloatBuffer b = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(a, 0, w * h);
        b.flip();
        bind(0, texture);
        GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, w, h, GLES30.GL_RED, GLES20.GL_FLOAT, b);
    }

    @Override
    public int keep(int list, int[] data, int n) {
        if (list == 0) { GLES20.glGenBuffers(1, one, 0); list = one[0]; }
        IntBuffer b = ints(Math.max(8, n * 8));
        b.put(data, 0, n * 8);
        b.flip();
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, list);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 32, b, GLES20.GL_STATIC_DRAW);
        return list;
    }

    @Override
    public void kept(int list, int n) { GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, list); draw(n); }

    @Override
    public void forget(int list) { one[0] = list; GLES20.glDeleteBuffers(1, one, 0); }

    private static void draw(int n) {
        for (int s = 0; s < n; s += MOST) {
            int o = s * 32, m = Math.min(MOST, n - s);
            for (int i = 0; i < 5; i++) {
                GLES20.glEnableVertexAttribArray(i);
                if (i < 3) GLES20.glVertexAttribPointer(i, 2, GLES20.GL_FLOAT, false, 32, o + i * 8);
                else GLES20.glVertexAttribPointer(i, 4, GLES20.GL_UNSIGNED_BYTE, true, 32, o + 24 + (i - 3) * 4);
            }
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, m / 4 * 6, GLES20.GL_UNSIGNED_SHORT, 0);
        }
    }
}
