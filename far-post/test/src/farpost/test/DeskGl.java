package farpost.test;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import farpost.gfx.Gl;
import org.lwjgl.egl.EGL;
import org.lwjgl.egl.EGL10;
import org.lwjgl.egl.EGL12;
import org.lwjgl.egl.EGL13;
import org.lwjgl.opengles.GLES;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengles.GLES30.*;

/** A real OpenGL ES 3 context off screen, so tests run the same shaders and calls as the phone. */
public final class DeskGl implements Gl {
    public final int w, h;
    private final int fbo, rfbo;
    /** Skip the actual rasterising between stills; everything else still runs. */
    public boolean mute;

    public DeskGl(int w, int h, int samples) {
        this.w = w; this.h = h;
        try (MemoryStack st = MemoryStack.stackPush()) {
            long d = EGL10.eglGetDisplay(0); // run with EGL_PLATFORM=surfaceless
            IntBuffer a = st.mallocInt(1), b = st.mallocInt(1);
            if (!EGL10.eglInitialize(d, a, b)) throw new RuntimeException("egl init");
            EGL.createDisplayCapabilities(d, a.get(0), b.get(0));
            EGL12.eglBindAPI(EGL12.EGL_OPENGL_ES_API);
            org.lwjgl.PointerBuffer cfg = st.mallocPointer(1);
            EGL10.eglChooseConfig(d, st.ints(EGL12.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_SURFACE_TYPE, EGL10.EGL_PBUFFER_BIT, EGL10.EGL_NONE), cfg, a);
            long ctx = EGL10.eglCreateContext(d, cfg.get(0), 0, st.ints(EGL13.EGL_CONTEXT_CLIENT_VERSION, 3, EGL10.EGL_NONE));
            if (!EGL10.eglMakeCurrent(d, 0, 0, ctx)) throw new RuntimeException("egl current " + EGL10.eglGetError());
        }
        GLES.createCapabilities();
        fbo = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        int c = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, c); glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_RGBA8, w, h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, c);
        int z = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, z); glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_DEPTH24_STENCIL8, w, h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, z);
        rfbo = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, rfbo);
        int r = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glViewport(0, 0, w, h);
    }

    public ByteBuffer read() {
        glBindFramebuffer(GL_READ_FRAMEBUFFER, fbo); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, rfbo);
        glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT, GL_NEAREST);
        glBindFramebuffer(GL_FRAMEBUFFER, rfbo);
        ByteBuffer b = ByteBuffer.allocateDirect(w * h * 4);
        glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, b);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        check("read");
        return b;
    }

    public void save(String path) {
        ByteBuffer b = read();
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int o = ((h - 1 - y) * w + x) * 4; im.setRGB(x, y, (b.get(o) & 255) << 16 | (b.get(o + 1) & 255) << 8 | b.get(o + 2) & 255); }
        try { javax.imageio.ImageIO.write(im, "png", new java.io.File(path)); } catch (java.io.IOException e) { throw new RuntimeException(e); }
    }

    public void check(String at) { int e = glGetError(); if (e != 0) throw new RuntimeException("GL error " + Integer.toHexString(e) + " at " + at); }

    private int shader(int type, String src) {
        int s = glCreateShader(type); glShaderSource(s, src); glCompileShader(s);
        if (glGetShaderi(s, GL_COMPILE_STATUS) == 0) throw new RuntimeException(glGetShaderInfoLog(s) + "\n" + src);
        return s;
    }
    public int program(String vs, String fs) {
        int p = glCreateProgram(); glAttachShader(p, shader(GL_VERTEX_SHADER, vs)); glAttachShader(p, shader(GL_FRAGMENT_SHADER, fs)); glLinkProgram(p);
        if (glGetProgrami(p, GL_LINK_STATUS) == 0) throw new RuntimeException(glGetProgramInfoLog(p));
        return p;
    }
    public int uniform(int prog, String name) { return glGetUniformLocation(prog, name); }
    public void use(int prog) { glUseProgram(prog); }
    public void u1i(int l, int v) { glUniform1i(l, v); }
    public void u1f(int l, float a) { glUniform1f(l, a); }
    public void u2f(int l, float a, float b) { glUniform2f(l, a, b); }
    public void u3f(int l, float a, float b, float c) { glUniform3f(l, a, b, c); }
    public void u4f(int l, float a, float b, float c, float d) { glUniform4f(l, a, b, c, d); }
    public void m4(int l, float[] m) { glUniformMatrix4fv(l, false, m); }
    public void v4(int l, int n, float[] v) { try (MemoryStack st = MemoryStack.stackPush()) { glUniform4fv(l, st.mallocFloat(n * 4).put(v, 0, n * 4).flip()); } }
    public int[] mesh(int stride, int[][] layout) {
        int vao = glGenVertexArrays(), vbo = glGenBuffers(), ibo = glGenBuffers();
        glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ibo);
        int[] t = {GL_FLOAT, GL_UNSIGNED_BYTE, GL_BYTE, GL_UNSIGNED_BYTE};
        for (int i = 0; i < layout.length; i++) { int[] a = layout[i]; glEnableVertexAttribArray(i); glVertexAttribPointer(i, a[0], t[a[1]], a[1] == 1 || a[1] == 2, stride, a[2]); }
        glBindVertexArray(0);
        return new int[]{vao, vbo, ibo};
    }
    public void upload(int[] m, ByteBuffer v, int vb, ByteBuffer ix, int ib, boolean dyn) {
        if (vb < 0) { glDeleteVertexArrays(m[0]); glDeleteBuffers(m[1]); glDeleteBuffers(m[2]); return; }
        glBindVertexArray(m[0]); glBindBuffer(GL_ARRAY_BUFFER, m[1]);
        int u = dyn ? GL_DYNAMIC_DRAW : GL_STATIC_DRAW;
        if (v == null) glBufferData(GL_ARRAY_BUFFER, vb, u);
        else if (dyn) glBufferData(GL_ARRAY_BUFFER, v, u);
        else glBufferData(GL_ARRAY_BUFFER, v, u);
        if (ix != null) glBufferData(GL_ELEMENT_ARRAY_BUFFER, ix, GL_STATIC_DRAW);
        glBindVertexArray(0);
    }
    public void draw(int[] m, int first, int n) { if (mute) return; glBindVertexArray(m[0]); glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_INT, first * 4L); glBindVertexArray(0); }
    public int texture(int w, int h, int ch, ByteBuffer d, boolean mip, boolean rep) {
        int t = glGenTextures(); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexImage2D(GL_TEXTURE_2D, 0, ch == 1 ? GL_R8 : GL_RGBA8, w, h, 0, ch == 1 ? GL_RED : GL_RGBA, GL_UNSIGNED_BYTE, d);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, mip ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        int wr = rep ? GL_REPEAT : GL_CLAMP_TO_EDGE; glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wr); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wr);
        if (mip) glGenerateMipmap(GL_TEXTURE_2D);
        return t;
    }
    public void bind(int unit, int tex) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(GL_TEXTURE_2D, tex); }
    public void viewport(int w, int h) { glViewport(0, 0, w, h); }
    public void clear(float r, float g, float b) { glDepthMask(true); glStencilMask(255); glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT); }
    public void blend(int m) { if (m == 0) glDisable(GL_BLEND); else { glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, m == 1 ? GL_ONE_MINUS_SRC_ALPHA : GL_ONE, GL_ONE, GL_ONE_MINUS_SRC_ALPHA); } }
    public void depth(boolean t, boolean w) { if (t) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthMask(w); }
    public int[] shadowMap(int size) {
        int t = glGenTextures(), f = glGenFramebuffers();
        glBindTexture(GL_TEXTURE_2D, t);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, size, size, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL);
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, t, 0);
        glDrawBuffers(GL_NONE); glReadBuffer(GL_NONE);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("shadow target");
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        return new int[]{f, t};
    }
    public void beginShadow(int[] m, int size) { glActiveTexture(GL_TEXTURE2); glBindTexture(GL_TEXTURE_2D, 0); glBindFramebuffer(GL_FRAMEBUFFER, m[0]); glViewport(0, 0, size, size); glDepthMask(true); glClear(GL_DEPTH_BUFFER_BIT); glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(1.5f, 3); }
    public void endShadow(int w, int h) { glDisable(GL_POLYGON_OFFSET_FILL); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glViewport(0, 0, w, h); }
    public void points(int[] m, int first, int n) { if (mute) return; glBindVertexArray(m[0]); glDrawArrays(GL_POINTS, first, n); glBindVertexArray(0); }
    public void patch(int[] m, int off, ByteBuffer v, int bytes) { glBindBuffer(GL_ARRAY_BUFFER, m[1]); glBufferSubData(GL_ARRAY_BUFFER, off, v); }
    public int[] target(int w, int h, boolean depth) {
        int t = glGenTextures();
        int f = glGenFramebuffers();
        int z = 0;
        glBindTexture(GL_TEXTURE_2D, t);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
        if (depth) {
            int r = glGenRenderbuffers(); z = r;
            glBindRenderbuffer(GL_RENDERBUFFER, z); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, z);
        }
        int ok = glCheckFramebufferStatus(GL_FRAMEBUFFER);
        glClearColor(0, 0, 0, 0); glClear(GL_COLOR_BUFFER_BIT);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        if (ok != GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("Picture target " + ok);
        return new int[]{f, t, z, w, h};
    }
    public void freeTarget(int[] t) { glDeleteFramebuffers(t[0]); glDeleteTextures(t[1]); if (t[2] != 0) glDeleteRenderbuffers(t[2]); }
    public void beginTarget(int[] t) { glBindFramebuffer(GL_FRAMEBUFFER, t[0]); glViewport(0, 0, t[3], t[4]); }
    public void wipe() { glClearColor(0, 0, 0, 0); glClear(GL_COLOR_BUFFER_BIT); }
    public void endTarget(int[] t, int w, int h) { if (t[2] != 0) glInvalidateFramebuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glViewport(0, 0, w, h); }
}
