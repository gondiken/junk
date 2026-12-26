package qc.gfx;

/** The small part of OpenGL ES 2 the game uses, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int BLEND_ALPHA = 0, BLEND_ADD = 1, BLEND_OFF = 2;
    int STENCIL_OFF = 0, STENCIL_ONCE = 1;

    int program(String vertex, String fragment, String[] attributes);
    int uniform(int program, String name);
    void use(int program);
    void set1(int loc, float a);
    void set4(int loc, float a, float b, float c, float d);
    void set4v(int loc, int count, float[] v);
    void setMatrix(int loc, float[] m);
    int buffer(float[] data, int length, boolean dynamic);
    void update(int buffer, float[] data, int length);
    void delete(int buffer);
    /** Binds a buffer and its float attributes in order; sizes lists the component count of each. */
    void bind(int buffer, int[] sizes);
    void drawTriangles(int first, int count);
    /** Corners of triangles as unsigned shorts, for meshes that share vertices. */
    int indices(short[] data, int length);
    void drawIndexed(int indices, int first, int count);
    int alphaTexture(int w, int h, byte[] data);
    /** A texture that tiles and is smoothed at a distance; sizes must be powers of two. */
    int tileTexture(int w, int h, byte[] data);
    /** Red, green, blue and alpha bytes. */
    int colorTexture(int w, int h, byte[] rgba, boolean tile);
    void bindTexture(int tex);
    /** Binds to one of several slots; a program's sampler is pointed at a slot with sampler. */
    void bindTexture(int slot, int tex);
    void sampler(int loc, int slot);
    /** A picture that can be drawn into: returns {frame, texture}. Depth lets solid things be drawn. */
    int[] target(int w, int h, boolean depth);
    /** An empty picture as large as the screen, for copyFrame. */
    int frameTexture(int w, int h);
    /** Copies what is on the screen into it; false if the phone cannot. */
    boolean copyFrame(int tex, int w, int h);
    /** Forgets a texture. */
    void drop(int tex);
    /** Draws into a target from now on, or onto the screen when null. */
    void into(int[] target);
    void clearTo(float r, float g, float b, float a);
    void clearDepth();
    void viewport(int w, int h);
    void viewport(int x, int y, int w, int h);
    void stencilClear();
    void clear(float r, float g, float b);
    void depth(boolean test, boolean write);
    void cull(boolean on);
    void blend(int mode);
    void stencil(int mode);
}
