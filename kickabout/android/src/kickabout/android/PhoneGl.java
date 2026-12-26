package kickabout.android;

import android.opengl.GLES30;

import java.nio.ByteBuffer;

import kickabout.gfx.Gl;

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

    public int program(String vs, String fs, String[] attribs) {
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
        glStencilMask(255);
        glClearColor(r, g, b, 1);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT);
    }

    public void blend(int m) {
        if (m == 0) { glDisable(GL_BLEND); return; }
        glEnable(GL_BLEND);
        // Destination alpha is kept at one so the window never blends with what is behind it.
        glBlendFuncSeparate(GL_SRC_ALPHA, m == 1 ? GL_ONE_MINUS_SRC_ALPHA : GL_ONE, GL_ONE, GL_ONE);
    }

    public void depth(boolean t, boolean w) { if (t) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthMask(w); }
    public void cull(boolean on) { if (on) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE); }

    public void once(boolean on) {
        if (!on) { glDisable(GL_STENCIL_TEST); return; }
        glEnable(GL_STENCIL_TEST);
        glStencilFunc(GL_EQUAL, 0, 255);
        glStencilOp(GL_KEEP, GL_KEEP, GL_INCR);
    }

    public void offset(boolean on) { if (on) { glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(1, 2); } else glDisable(GL_POLYGON_OFFSET_FILL); }
}
