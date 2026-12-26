package farpost.android;

import android.opengl.GLES30;

import java.nio.ByteBuffer;

import farpost.gfx.Gl;

import static android.opengl.GLES30.*;

/** The game's drawing calls on the phone's own OpenGL ES 3. */
final class PhoneGl implements Gl {
    private final int[] one = new int[1];

    private int shader(int type, String src) {
        int s = glCreateShader(type);
        glShaderSource(s, src);
        glCompileShader(s);
        glGetShaderiv(s, GL_COMPILE_STATUS, one, 0);
        if (one[0] == 0) throw new RuntimeException("Shader: " + glGetShaderInfoLog(s));
        return s;
    }

    public int program(String vs, String fs) {
        int p = glCreateProgram();
        glAttachShader(p, shader(GL_VERTEX_SHADER, vs));
        glAttachShader(p, shader(GL_FRAGMENT_SHADER, fs));
        glLinkProgram(p);
        glGetProgramiv(p, GL_LINK_STATUS, one, 0);
        if (one[0] == 0) throw new RuntimeException("Program: " + glGetProgramInfoLog(p));
        return p;
    }

    public int uniform(int prog, String name) { return glGetUniformLocation(prog, name); }
    public void use(int prog) { glUseProgram(prog); }
    public void u1i(int l, int v) { glUniform1i(l, v); }
    public void u1f(int l, float a) { glUniform1f(l, a); }
    public void u2f(int l, float a, float b) { glUniform2f(l, a, b); }
    public void u3f(int l, float a, float b, float c) { glUniform3f(l, a, b, c); }
    public void u4f(int l, float a, float b, float c, float d) { glUniform4f(l, a, b, c, d); }
    public void m4(int l, float[] m) { glUniformMatrix4fv(l, 1, false, m, 0); }
    public void v4(int l, int n, float[] v) { glUniform4fv(l, n, v, 0); }

    public int[] mesh(int stride, int[][] layout) {
        glGenVertexArrays(1, one, 0); int vao = one[0];
        glGenBuffers(1, one, 0); int vbo = one[0];
        glGenBuffers(1, one, 0); int ibo = one[0];
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ibo);
        int[] t = {GL_FLOAT, GL_UNSIGNED_BYTE, GL_BYTE, GL_UNSIGNED_BYTE};
        for (int i = 0; i < layout.length; i++) {
            int[] a = layout[i];
            glEnableVertexAttribArray(i);
            glVertexAttribPointer(i, a[0], t[a[1]], a[1] == 1 || a[1] == 2, stride, a[2]);
        }
        glBindVertexArray(0);
        return new int[]{vao, vbo, ibo};
    }

    public void upload(int[] m, ByteBuffer v, int vb, ByteBuffer ix, int ib, boolean dyn) {
        if (vb < 0) {
            glDeleteVertexArrays(1, m, 0);
            glDeleteBuffers(2, m, 1);
            return;
        }
        glBindVertexArray(m[0]);
        glBindBuffer(GL_ARRAY_BUFFER, m[1]);
        glBufferData(GL_ARRAY_BUFFER, vb, v, dyn ? GL_DYNAMIC_DRAW : GL_STATIC_DRAW);
        if (ix != null) glBufferData(GL_ELEMENT_ARRAY_BUFFER, ib, ix, GL_STATIC_DRAW);
        glBindVertexArray(0);
    }

    public void draw(int[] m, int first, int n) {
        glBindVertexArray(m[0]);
        GLES30.glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_INT, first * 4);
        glBindVertexArray(0);
    }

    public int texture(int w, int h, int ch, ByteBuffer d, boolean mip, boolean rep) {
        glGenTextures(1, one, 0);
        int t = one[0];
        glBindTexture(GL_TEXTURE_2D, t);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexImage2D(GL_TEXTURE_2D, 0, ch == 1 ? GL_R8 : GL_RGBA8, w, h, 0, ch == 1 ? GL_RED : GL_RGBA, GL_UNSIGNED_BYTE, d);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, mip ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        int wr = rep ? GL_REPEAT : GL_CLAMP_TO_EDGE;
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wr);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wr);
        if (mip) glGenerateMipmap(GL_TEXTURE_2D);
        return t;
    }

    public void bind(int unit, int tex) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(GL_TEXTURE_2D, tex); }
    public void viewport(int w, int h) { glViewport(0, 0, w, h); }

    public void clear(float r, float g, float b) {
        glDepthMask(true);
        glClearColor(r, g, b, 1);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    public void blend(int m) {
        if (m == 0) { glDisable(GL_BLEND); return; }
        glEnable(GL_BLEND);
        // Alpha adds up as coverage, so an opaque window stays opaque and a picture target knows how much was laid on it.
        glBlendFuncSeparate(GL_SRC_ALPHA, m == 1 ? GL_ONE_MINUS_SRC_ALPHA : GL_ONE, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
    }

    public void depth(boolean t, boolean w) { if (t) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthMask(w); }
    public int[] shadowMap(int size) {
        glGenTextures(1, one, 0); int t = one[0];
        glGenFramebuffers(1, one, 0); int f = one[0];
        glBindTexture(GL_TEXTURE_2D, t);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, size, size, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL);
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, t, 0);
        glDrawBuffers(1, new int[]{GL_NONE}, 0);
        glReadBuffer(GL_NONE);
        int ok = glCheckFramebufferStatus(GL_FRAMEBUFFER);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        if (ok != GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("Shadow target " + ok);
        return new int[]{f, t};
    }

    public void beginShadow(int[] m, int size) {
        // Never sampled and drawn to at once.
        glActiveTexture(GL_TEXTURE2);
        glBindTexture(GL_TEXTURE_2D, 0);
        glBindFramebuffer(GL_FRAMEBUFFER, m[0]);
        glViewport(0, 0, size, size);
        glDepthMask(true);
        glClear(GL_DEPTH_BUFFER_BIT);
        glEnable(GL_POLYGON_OFFSET_FILL);
        glPolygonOffset(1.5f, 3);
    }

    public void endShadow(int w, int h) {
        glDisable(GL_POLYGON_OFFSET_FILL);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, w, h);
    }
    public void points(int[] m, int first, int n) { glBindVertexArray(m[0]); glDrawArrays(GL_POINTS, first, n); glBindVertexArray(0); }
    public void patch(int[] m, int off, ByteBuffer v, int bytes) { glBindBuffer(GL_ARRAY_BUFFER, m[1]); glBufferSubData(GL_ARRAY_BUFFER, off, bytes, v); }
    public int[] target(int w, int h, boolean depth) {
        glGenTextures(1, one, 0); int t = one[0];
        glGenFramebuffers(1, one, 0); int f = one[0];
        int z = 0;
        glBindTexture(GL_TEXTURE_2D, t);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
        if (depth) {
            glGenRenderbuffers(1, one, 0); int r = one[0]; z = r;
            glBindRenderbuffer(GL_RENDERBUFFER, z); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, z);
        }
        int ok = glCheckFramebufferStatus(GL_FRAMEBUFFER);
        glClearColor(0, 0, 0, 0); glClear(GL_COLOR_BUFFER_BIT);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        if (ok != GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("Picture target " + ok);
        return new int[]{f, t, z, w, h};
    }
    public void freeTarget(int[] t) { glDeleteFramebuffers(1, t, 0); glDeleteTextures(1, t, 1); if (t[2] != 0) glDeleteRenderbuffers(1, t, 2); }
    public void beginTarget(int[] t) { glBindFramebuffer(GL_FRAMEBUFFER, t[0]); glViewport(0, 0, t[3], t[4]); }
    public void wipe() { glClearColor(0, 0, 0, 0); glClear(GL_COLOR_BUFFER_BIT); }
    public void endTarget(int[] t, int w, int h) { if (t[2] != 0) glInvalidateFramebuffer(GL_FRAMEBUFFER, 1, new int[]{GL_DEPTH_ATTACHMENT}, 0); glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, w, h); }
}
