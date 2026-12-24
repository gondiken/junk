package tide.gfx;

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
    int alphaTexture(int w, int h, byte[] data);
    void bindTexture(int tex);
    /** A repeating picture with four channels, kept on a texture unit of its own (1 or 2) from then on. */
    void detail(int unit, int size, byte[] rgba);
    /** Tells a sampler of the program in use which unit to read. */
    void sampler(int loc, int unit);
    /** Pixels, measured from the bottom left. */
    void viewport(int x, int y, int w, int h);
    void clearDepth();
    /** Limits drawing to a band of the screen, in pixels from the bottom; a height of 0 lifts the limit. */
    void band(int y, int h);
    void clear(float r, float g, float b);
    void depth(boolean test, boolean write);
    void cull(boolean on);
    void blend(int mode);
    void stencil(int mode);
}
