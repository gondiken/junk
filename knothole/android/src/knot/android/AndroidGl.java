package knot.android;

import android.opengl.GLES30;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import knot.gfx.Gl;

/** The renderer's graphics calls on the phone's OpenGL ES 3. */
final class AndroidGl implements Gl {
    private FloatBuffer tmp = floats(65536);
    private final int[] one = new int[1];
    private final float[] four = new float[4];
    private final ArrayList<int[]> meshes = new ArrayList<int[]>();
    private final HashMap<Integer, HashMap<String, Integer>> places = new HashMap<Integer, HashMap<String, Integer>>();
    private HashMap<String, Integer> now;
    private int nowId = -1, shadowFrame;

    private static ByteBuffer bytes(int n) { return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder()); }
    private static FloatBuffer floats(int n) { return bytes(n * 4).asFloatBuffer(); }

    private static int shader(int type, String src) {
        int s = GLES30.glCreateShader(type);
        GLES30.glShaderSource(s, src);
        GLES30.glCompileShader(s);
        int[] ok = new int[1];
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("Shader: " + GLES30.glGetShaderInfoLog(s));
        return s;
    }

    public int program(String v, String f, String[] attributes) {
        int p = GLES30.glCreateProgram();
        GLES30.glAttachShader(p, shader(GLES30.GL_VERTEX_SHADER, v));
        GLES30.glAttachShader(p, shader(GLES30.GL_FRAGMENT_SHADER, f));
        for (int i = 0; i < attributes.length; i++) GLES30.glBindAttribLocation(p, i, attributes[i]);
        GLES30.glLinkProgram(p);
        GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, one, 0);
        if (one[0] == 0) throw new RuntimeException("Program: " + GLES30.glGetProgramInfoLog(p));
        places.put(p, new HashMap<String, Integer>());
        return p;
    }

    public int uniform(int p, String n) {
        if (p != nowId) { now = places.get(p); nowId = p; }
        Integer i = now.get(n);
        if (i == null) { i = GLES30.glGetUniformLocation(p, n); now.put(n, i); }
        return i;
    }

    public void use(int p) { GLES30.glUseProgram(p); }
    public void set1(int l, float a) { GLES30.glUniform1f(l, a); }
    public void set4(int l, float a, float b, float c, float d) { four[0] = a; four[1] = b; four[2] = c; four[3] = d; GLES30.glUniform4fv(l, 1, four, 0); }
    public void set4v(int l, int n, float[] v) { GLES30.glUniform4fv(l, n, v, 0); }
    public void setMatrix(int l, float[] m) { GLES30.glUniformMatrix4fv(l, 1, false, m, 0); }
    public void sampler(int l, int unit) { GLES30.glUniform1i(l, unit); }

    private void upload(int b, float[] d, int n, boolean often) {
        FloatBuffer f = tmp;
        if (n > f.capacity()) {
            f = floats(n);
            // The land is sent once and its memory given back.
            if (often) tmp = f;
        }
        f.clear();
        f.put(d, 0, n);
        f.flip();
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, b);
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, n * 4, f, often ? GLES30.GL_STREAM_DRAW : GLES30.GL_STATIC_DRAW);
    }

    /** Kept as vertex array, corners, order. */
    public int mesh(float[] d, int n, int[] sizes, int[] index) {
        int[] m = new int[3];
        GLES30.glGenVertexArrays(1, m, 0);
        GLES30.glGenBuffers(index == null ? 1 : 2, m, 1);
        GLES30.glBindVertexArray(m[0]);
        upload(m[1], d, n, false);
        int stride = 0, at = 0;
        for (int s : sizes) stride += s * 4;
        for (int i = 0; i < sizes.length; i++) {
            GLES30.glEnableVertexAttribArray(i);
            GLES30.glVertexAttribPointer(i, sizes[i], GLES30.GL_FLOAT, false, stride, at);
            at += sizes[i] * 4;
        }
        if (index != null) {
            IntBuffer b = bytes(index.length * 4).asIntBuffer();
            b.put(index);
            b.flip();
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, m[2]);
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, index.length * 4, b, GLES30.GL_STATIC_DRAW);
        }
        GLES30.glBindVertexArray(0);
        for (int i = 0; i < meshes.size(); i++) if (meshes.get(i) == null) { meshes.set(i, m); return i; }
        meshes.add(m);
        return meshes.size() - 1;
    }

    public void update(int mesh, float[] d, int n) { upload(meshes.get(mesh)[1], d, n, true); }

    public void draw(int mesh, int first, int count) {
        int[] m = meshes.get(mesh);
        GLES30.glBindVertexArray(m[0]);
        if (m[2] != 0) GLES30.glDrawElements(GLES30.GL_TRIANGLES, count, GLES30.GL_UNSIGNED_INT, first * 4);
        else GLES30.glDrawArrays(GLES30.GL_TRIANGLES, first, count);
    }

    public void deleteMesh(int mesh) {
        int[] m = meshes.get(mesh);
        GLES30.glDeleteVertexArrays(1, m, 0);
        GLES30.glDeleteBuffers(m[2] == 0 ? 1 : 2, m, 1);
        meshes.set(mesh, null);
    }

    // ---- Pictures --------------------------------------------------------------------------------------------

    private int layers;

    public int stack(int size, int n) {
        layers = n;
        GLES30.glGenTextures(1, one, 0);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D_ARRAY, one[0]);
        int levels = 1;
        while (size >> levels > 0) levels++;
        GLES30.glTexStorage3D(GLES30.GL_TEXTURE_2D_ARRAY, levels, GLES30.GL_RGB8, size, size, n);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D_ARRAY, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D_ARRAY, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
        return one[0];
    }

    public void layer(int stack, int layer, int size, byte[] rgb) {
        ByteBuffer b = bytes(rgb.length);
        b.put(rgb);
        b.flip();
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D_ARRAY, stack);
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1);
        GLES30.glTexSubImage3D(GLES30.GL_TEXTURE_2D_ARRAY, 0, 0, 0, layer, size, size, 1, GLES30.GL_RGB, GLES30.GL_UNSIGNED_BYTE, b);
        if (layer == layers - 1) GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D_ARRAY);
    }

    private void edges(int filter) {
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, filter);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
    }

    public int texture(int w, int h, int channels, byte[] d, boolean mips) {
        GLES30.glGenTextures(1, one, 0);
        int t = one[0], in = channels == 1 ? GLES30.GL_R8 : channels == 3 ? GLES30.GL_RGB8 : GLES30.GL_RGBA8, out = channels == 1 ? GLES30.GL_RED : channels == 3 ? GLES30.GL_RGB : GLES30.GL_RGBA;
        ByteBuffer b = bytes(d.length);
        b.put(d);
        b.flip();
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t);
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1);
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, in, w, h, 0, out, GLES30.GL_UNSIGNED_BYTE, b);
        if (mips) GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D);
        edges(mips ? GLES30.GL_LINEAR_MIPMAP_LINEAR : GLES30.GL_LINEAR);
        return t;
    }

    public int field(int w, int h, float[] d) {
        GLES30.glGenTextures(1, one, 0);
        int t = one[0];
        FloatBuffer b = floats(d.length);
        b.put(d);
        b.flip();
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t);
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 4);
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA16F, w, h, 0, GLES30.GL_RGBA, GLES30.GL_FLOAT, b);
        edges(GLES30.GL_LINEAR);
        return t;
    }

    public void deleteTexture(int t) { one[0] = t; GLES30.glDeleteTextures(1, one, 0); }

    public void bind(int unit, int tex, boolean stack) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit);
        GLES30.glBindTexture(stack ? GLES30.GL_TEXTURE_2D_ARRAY : GLES30.GL_TEXTURE_2D, tex);
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
    }

    // ---- Shadows ---------------------------------------------------------------------------------------------

    public int shadowMap(int size) {
        GLES30.glGenTextures(1, one, 0);
        int t = one[0];
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t);
        GLES30.glTexStorage2D(GLES30.GL_TEXTURE_2D, 1, GLES30.GL_DEPTH_COMPONENT24, size, size);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_COMPARE_MODE, GLES30.GL_COMPARE_REF_TO_TEXTURE);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_COMPARE_FUNC, GLES30.GL_LEQUAL);
        edges(GLES30.GL_LINEAR);
        GLES30.glGenFramebuffers(1, one, 0);
        shadowFrame = one[0];
        return t;
    }

    public void shadowBegin(int map, int size) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFrame);
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, map, 0);
        one[0] = GLES30.GL_NONE;
        GLES30.glDrawBuffers(1, one, 0);
        GLES30.glReadBuffer(GLES30.GL_NONE);
        GLES30.glViewport(0, 0, size, size);
        GLES30.glDepthMask(true);
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT);
        GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL);
        GLES30.glPolygonOffset(2, 4);
    }

    public void shadowEnd() {
        GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL);
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0);
    }

    // ---- Modes -----------------------------------------------------------------------------------------------

    public void viewport(int x, int y, int w, int h) { GLES30.glViewport(x, y, w, h); }
    private static void enable(int cap, boolean on) { if (on) GLES30.glEnable(cap); else GLES30.glDisable(cap); }

    public void clip(int x, int y, int w, int h) {
        enable(GLES30.GL_SCISSOR_TEST, w > 0);
        if (w > 0) GLES30.glScissor(x, y, w, h);
    }

    public void clear(float r, float g, float b) {
        GLES30.glDepthMask(true);
        GLES30.glClearColor(r, g, b, 1);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);
    }

    public void clearDepth() {
        GLES30.glDepthMask(true);
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT);
    }

    public void depth(boolean test, boolean write) {
        enable(GLES30.GL_DEPTH_TEST, test);
        GLES30.glDepthFunc(GLES30.GL_LEQUAL);
        GLES30.glDepthMask(write);
    }

    public void cull(boolean on) { enable(GLES30.GL_CULL_FACE, on); }

    public void blend(int mode) {
        enable(GLES30.GL_BLEND, mode != BLEND_OFF);
        if (mode != BLEND_OFF) GLES30.glBlendFuncSeparate(GLES30.GL_SRC_ALPHA, mode == BLEND_ADD ? GLES30.GL_ONE : GLES30.GL_ONE_MINUS_SRC_ALPHA, GLES30.GL_ONE, GLES30.GL_ONE);
    }
}
