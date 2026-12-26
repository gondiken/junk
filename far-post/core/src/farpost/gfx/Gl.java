package farpost.gfx;

import java.nio.ByteBuffer;

/** The small slice of OpenGL ES 3.0 the game uses. Backed by android.opengl on the phone and by LWJGL in tests. */
public interface Gl {
    int program(String vs, String fs);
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
    /** vbytes below zero frees the mesh. */
    void upload(int[] mesh, ByteBuffer verts, int vbytes, ByteBuffer idx, int ibytes, boolean dynamic);
    void draw(int[] mesh, int firstIndex, int count);
    int texture(int w, int h, int channels, ByteBuffer data, boolean mip, boolean repeat);
    void bind(int unit, int tex);
    void viewport(int w, int h);
    void clear(float r, float g, float b);
    /** 0 off, 1 alpha, 2 additive. */
    void blend(int mode);
    void depth(boolean test, boolean write);
    /** Points instead of triangles, straight from the vertices. */
    void points(int[] mesh, int first, int count);
    /** Changes part of what a mesh holds. */
    void patch(int[] mesh, int offset, ByteBuffer verts, int bytes);
    /** A picture to draw into: {framebuffer, texture, depth, width, height}. */
    int[] target(int w, int h, boolean depth);
    void freeTarget(int[] t);
    void beginTarget(int[] t);
    /** Empties the picture being drawn into. */
    void wipe();
    /** Back to the screen; the depth is not kept. */
    void endTarget(int[] t, int w, int h);
    /** Depth-only target for shadows: {framebuffer, texture}. The texture compares when sampled. */
    int[] shadowMap(int size);
    void beginShadow(int[] map, int size);
    /** Back to the screen. */
    void endShadow(int w, int h);
}
