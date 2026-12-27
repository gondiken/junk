package chalk.gfx;

/** The small part of OpenGL ES 2 the game uses, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    /** OVER: usual colours. DONE: the source is already multiplied by its cover. RUB: takes away what is there. */
    int BLEND_ALPHA = 0, BLEND_ADD = 1, BLEND_OFF = 2, BLEND_DONE = 3, BLEND_RUB = 4;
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
    /** Draws from the bound buffer by place numbers. */
    int places(short[] data, int length, boolean dynamic);
    void updatePlaces(int buffer, short[] data, int length);
    void drawPlaces(int buffer, int count);
    int alphaTexture(int w, int h, byte[] data);
    void bindTexture(int tex);
    /** A picture with four channels, smaller copies made for distance; repeat for tiling. Sizes are powers of two. */
    int texture(int w, int h, byte[] rgba, boolean repeat);
    /** Puts a texture in one of the numbered places, and tells a program which place to read. */
    void bindTexture(int unit, int tex);
    void sampler(int loc, int unit);
    /** A picture that can be drawn into; returns {handle, texture}. smooth allows blending between its pixels. */
    int[] target(int w, int h, boolean smooth);
    /** Drawing goes into this target from now on; -1 is the screen. */
    void into(int target);
    void viewport(int w, int h);
    void viewport(int x, int y, int w, int h);
    void clear(float r, float g, float b);
    void clear(float r, float g, float b, float a);
    void depth(boolean test, boolean write);
    void cull(boolean on);
    /** Which way round counts as the front when culling. */
    void front(boolean usual);
    void blend(int mode);
    void stencil(int mode);
    void freeTexture(int tex);
    /** A small picture that is sent again every frame; tex is -1 the first time. */
    int live(int tex, int w, int h, byte[] rgba);
}
