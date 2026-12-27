package ashore.gfx;

/** The part of OpenGL ES 3 the game uses, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int OFF = 0, OVER = 1, ADD = 2;

    int program(String vertex, String fragment, String[] attributes);
    int uniform(int program, String name);
    void use(int program);
    void set1(int loc, float a);
    void set4(int loc, float a, float b, float c, float d);
    void set4v(int loc, int count, float[] v);
    void setMatrix(int loc, float[] m);
    void sampler(int loc, int unit);
    /** Makes a buffer of floats, or fills an old one again. */
    int buffer(float[] data, int length, boolean dynamic);
    void update(int buffer, float[] data, int length);
    int places(short[] data, int length);
    void delete(int buffer);
    /** Reads attributes one after the other from a buffer, starting at a row; perCopy moves on once for each drawn copy, not for each corner. */
    void bind(int buffer, int[] sizes, int firstRow, boolean perCopy);
    void triangles(int first, int count);
    void triangles(int places, int first, int count);
    /** Draws many copies of one strip. */
    void strips(int corners, int copies);
    /** A picture with 1, 2 or 4 channels. */
    int texture(int w, int h, int channels, byte[] data, boolean smooth);
    void bindTexture(int unit, int tex);
    void freeTexture(int tex);
    /** Something to draw only depth into; returns {target, texture}. */
    int[] depthTarget(int size);
    void into(int target);
    void viewport(int w, int h);
    void clear(float r, float g, float b);
    void depth(boolean test, boolean write);
    void blend(int mode);
}
