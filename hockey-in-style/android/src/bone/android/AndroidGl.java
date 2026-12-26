package bone.android;

import android.opengl.GLES20;
import android.opengl.GLES30;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import bone.gfx.Gl;

/** The game's graphics calls on the phone's OpenGL ES 3. */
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
    public void sampler(int l, int unit) { GLES20.glUniform1i(l, unit); }

    private void upload(int b, float[] d, int n, boolean changing) {
        FloatBuffer f = tmp;
        if (n > f.capacity()) {
            f = floats(n);
            if (changing && n < 400000) tmp = f;
        }
        f.clear();
        f.put(d, 0, n);
        f.flip();
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, b);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, f, changing ? GLES20.GL_DYNAMIC_DRAW : GLES20.GL_STATIC_DRAW);
    }

    public int buffer(float[] d, int n, boolean changing) {
        GLES20.glGenBuffers(1, one, 0);
        int b = one[0];
        upload(b, d, n, changing);
        return b;
    }

    public void update(int b, float[] d, int n) { upload(b, d, n, true); }

    public int indices(int[] d) {
        IntBuffer b = ByteBuffer.allocateDirect(d.length * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
        b.put(d);
        b.flip();
        GLES20.glGenBuffers(1, one, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, one[0]);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, d.length * 4, b, GLES20.GL_STATIC_DRAW);
        return one[0];
    }

    public void delete(int b) {
        one[0] = b;
        GLES20.glDeleteBuffers(1, one, 0);
    }

    public void bind(int b, int first, int[] sizes, boolean perCopy) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, b);
        int stride = 0, at = 0;
        for (int s : sizes) stride += s * 4;
        for (int i = 0; i < sizes.length; i++) {
            GLES20.glEnableVertexAttribArray(first + i);
            GLES20.glVertexAttribPointer(first + i, sizes[i], GLES20.GL_FLOAT, false, stride, at);
            GLES30.glVertexAttribDivisor(first + i, perCopy ? 1 : 0);
            at += sizes[i] * 4;
        }
    }

    public void unbind(int first) {
        for (int i = first; i < 10; i++) {
            GLES20.glDisableVertexAttribArray(i);
            GLES30.glVertexAttribDivisor(i, 0);
        }
    }

    public void triangles(int first, int n) { GLES20.glDrawArrays(GLES20.GL_TRIANGLES, first, n); }
    public void strip(int first, int n) { GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, first, n); }

    public void indexed(int i, int n, int copies) {
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, i);
        if (copies > 0) GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, n, GLES20.GL_UNSIGNED_INT, 0, copies);
        else GLES20.glDrawElements(GLES20.GL_TRIANGLES, n, GLES20.GL_UNSIGNED_INT, 0);
    }

    public int texture(int w, int h, int layers, byte[] d, boolean repeat, boolean mips) {
        int k = layers > 1 ? GLES30.GL_TEXTURE_2D_ARRAY : GLES20.GL_TEXTURE_2D;
        GLES20.glGenTextures(1, one, 0);
        int t = one[0];
        GLES20.glActiveTexture(GLES20.GL_TEXTURE7);
        GLES20.glBindTexture(k, t);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        ByteBuffer b = ByteBuffer.allocateDirect(d.length);
        b.put(d);
        b.flip();
        if (layers > 1) GLES30.glTexImage3D(k, 0, GLES30.GL_RGBA8, w, h, layers, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b);
        else GLES20.glTexImage2D(k, 0, GLES30.GL_RGBA8, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b);
        if (mips) GLES20.glGenerateMipmap(k);
        GLES20.glTexParameteri(k, GLES20.GL_TEXTURE_MIN_FILTER, mips ? GLES20.GL_LINEAR_MIPMAP_LINEAR : GLES20.GL_LINEAR);
        GLES20.glTexParameteri(k, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(k, GLES20.GL_TEXTURE_WRAP_S, repeat ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(k, GLES20.GL_TEXTURE_WRAP_T, repeat ? GLES20.GL_REPEAT : GLES20.GL_CLAMP_TO_EDGE);
        // Keeps the cracks crisp on ice seen at a low angle, where the phone can do it.
        if (mips) GLES20.glTexParameterf(k, 0x84FE, 4);
        GLES20.glGetError();
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        return t;
    }

    private ByteBuffer rows = ByteBuffer.allocateDirect(4096);

    public void patch(int t, int y, int w, int h, byte[] d) {
        int n = w * h * 4;
        if (rows.capacity() < n) rows = ByteBuffer.allocateDirect(n);
        rows.clear();
        rows.put(d, 0, n);
        rows.flip();
        GLES20.glActiveTexture(GLES20.GL_TEXTURE7);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, y, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, rows);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
    }

    public void bindTexture(int unit, int t, boolean array) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(array ? GLES30.GL_TEXTURE_2D_ARRAY : GLES20.GL_TEXTURE_2D, t);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
    }

    public void deleteTexture(int t) {
        one[0] = t;
        GLES20.glDeleteTextures(1, one, 0);
    }

    public int[] target(int w, int h) {
        int[] o = new int[4], t = new int[2];
        GLES20.glGenFramebuffers(1, one, 0);
        o[0] = one[0];
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, o[0]);
        GLES20.glGenTextures(1, t, 0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE7);
        for (int i = 0; i < 1; i++) {
            o[1 + i] = t[i];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t[i]);
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
            int q = i == 0 ? GLES20.GL_LINEAR : GLES20.GL_NEAREST;
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, q);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, q);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0 + i, GLES20.GL_TEXTURE_2D, t[i], 0);
        }
        GLES20.glGenRenderbuffers(1, one, 0);
        o[3] = one[0];
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, o[3]);
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES30.GL_DEPTH24_STENCIL8, w, h);
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES30.GL_DEPTH_STENCIL_ATTACHMENT, GLES20.GL_RENDERBUFFER, o[3]);
                int s = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
        if (s != GLES20.GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("Drawing surface: " + s);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        return o;
    }

    public void dropTarget(int[] t) {
        GLES20.glDeleteFramebuffers(1, t, 0);
        GLES20.glDeleteTextures(1, t, 1);
        GLES20.glDeleteRenderbuffers(1, t, 3);
    }

    public void into(int[] t) {
        if (t == null) {
            // Depth is not needed any more; phones save the work of storing it.
            GLES30.glInvalidateFramebuffer(GLES20.GL_FRAMEBUFFER, 1, new int[]{GLES30.GL_DEPTH_STENCIL_ATTACHMENT}, 0);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        } else GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, t[0]);
    }

    public void viewport(int w, int h) { GLES20.glViewport(0, 0, w, h); }

    public void clear(float r, float g, float b) {
        GLES20.glDepthMask(true);
        GLES20.glStencilMask(255);
        GLES20.glClearColor(r, g, b, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT | GLES20.GL_STENCIL_BUFFER_BIT);
    }

    public void clearDepth() {
        GLES20.glDepthMask(true);
        GLES20.glStencilMask(255);
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT | GLES20.GL_STENCIL_BUFFER_BIT);
    }

    private static void enable(int cap, boolean on) {
        if (on) GLES20.glEnable(cap); else GLES20.glDisable(cap);
    }

    public void depth(boolean test, boolean write) {
        enable(GLES20.GL_DEPTH_TEST, test);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        GLES20.glDepthMask(write);
    }

    public void offset(float a) {
        enable(GLES20.GL_POLYGON_OFFSET_FILL, a != 0);
        if (a != 0) GLES20.glPolygonOffset(a, a);
    }

    public void cull(boolean on) { enable(GLES20.GL_CULL_FACE, on); }

    public void blend(int mode) {
        enable(GLES20.GL_BLEND, mode != OFF);
        if (mode == MULTIPLY) GLES20.glBlendFuncSeparate(GLES20.GL_DST_COLOR, GLES20.GL_ZERO, GLES20.GL_ZERO, GLES20.GL_ONE);
        else if (mode != OFF) GLES20.glBlendFunc(GLES20.GL_ONE, mode == ADD ? GLES20.GL_ONE : GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

    public void once(boolean on) {
        enable(GLES20.GL_STENCIL_TEST, on);
        if (!on) return;
        GLES20.glStencilFunc(GLES20.GL_EQUAL, 0, 255);
        GLES20.glStencilOp(GLES20.GL_KEEP, GLES20.GL_KEEP, GLES20.GL_INCR);
    }

    public void band(int y, int h) {
        enable(GLES20.GL_SCISSOR_TEST, h > 0);
        if (h > 0) GLES20.glScissor(0, y, 16384, h);
    }
}
