package bone.gfx;

/** The part of OpenGL ES 3 the game uses, so that the same pictures can be drawn on a phone and checked on a desktop. */
public interface Gl {
    int ALPHA = 0, ADD = 1, OFF = 2, MULTIPLY = 3;
    /** The rink is drawn straight onto the screen, so the screen needs these: without depth the ice covers whatever stands on it. */
    int SCREEN_DEPTH = 24, SCREEN_STENCIL = 8;

    int program(String vertex, String fragment, String[] attributes);
    int uniform(int program, String name);
    void use(int program);
    void set1(int at, float a);
    void set4(int at, float a, float b, float c, float d);
    void set4v(int at, int count, float[] v);
    void setMatrix(int at, float[] m);
    void sampler(int at, int unit);

    int buffer(float[] data, int length, boolean changing);
    void update(int buffer, float[] data, int length);
    int indices(int[] data);
    void delete(int buffer);
    /** Binds a buffer's float attributes from slot first on; each is one value per vertex, or per copy. */
    void bind(int buffer, int first, int[] sizes, boolean perCopy);
    /** Turns off all attributes from slot first on. */
    void unbind(int first);
    void triangles(int first, int count);
    void strip(int first, int count);
    void indexed(int indices, int count, int copies);

    /** A picture with four channels; layers over 1 makes an array of them. */
    int texture(int w, int h, int layers, byte[] rgba, boolean repeat, boolean mips);
    /** Replaces rows of a picture; rgba holds just those rows. */
    void patch(int texture, int row, int w, int rows, byte[] rgba);
    void bindTexture(int unit, int texture, boolean array);
    void deleteTexture(int texture);

    /** A drawing surface with two pictures, depth and stencil: {surface, first picture, second picture, depth}. */
    int[] target(int w, int h);
    void dropTarget(int[] t);
    /** Draws into a target from now on, or onto the screen for null. */
    void into(int[] t);
    void viewport(int w, int h);
    void clear(float r, float g, float b);
    void clearDepth();
    void depth(boolean test, boolean write);
    void offset(float amount);
    void cull(boolean on);
    void blend(int mode);
    /** Draws every pixel at most once, for shadows. */
    void once(boolean on);
    /** Limits drawing to a band of the screen, pixels from the bottom; height 0 lifts it. */
    void band(int y, int h);
}
