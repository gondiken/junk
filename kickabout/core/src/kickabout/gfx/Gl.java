package kickabout.gfx;

import java.nio.ByteBuffer;

/** The small slice of OpenGL ES 3.0 the game uses. Backed by android.opengl on the phone and by LWJGL in tests. */
public interface Gl {
    int program(String vs, String fs, String[] attribs);
    int uniform(int prog, String name);
    void use(int prog);
    void u1i(int loc, int v);
    void u1f(int loc, float a);
    void u2f(int loc, float a, float b);
    void u3f(int loc, float a, float b, float c);
    void u4f(int loc, float a, float b, float c, float d);
    void m4(int loc, float[] m);
    void v4(int loc, int count, float[] v);
    /** layout: per attribute {size, type (0 float, 1 ubyte normalised, 2 byte normalised, 3 ubyte), offset}. Returns {vao, vbo, ibo}. */
    int[] mesh(int stride, int[][] layout);
    void upload(int[] mesh, ByteBuffer verts, int vbytes, ByteBuffer idx, int ibytes, boolean dynamic);
    void draw(int[] mesh, int firstIndex, int count);
    int texture(int w, int h, int channels, ByteBuffer data, boolean mip, boolean repeat);
    void bind(int unit, int tex);
    void viewport(int w, int h);
    void clear(float r, float g, float b);
    /** 0 off, 1 alpha, 2 additive. */
    void blend(int mode);
    void depth(boolean test, boolean write);
    void cull(boolean on);
    /** true: draw each pixel once until turned off (used so overlapping shadows do not double up). */
    void once(boolean on);
    void offset(boolean on);
}
