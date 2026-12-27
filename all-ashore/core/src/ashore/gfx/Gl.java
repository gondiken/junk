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
    /** Changes only the first numbers of a buffer. */
    void patch(int buffer, float[] data, int length);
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
    /** What a picture to draw into is made of. FINE keeps ten bits, MARKS holds whole numbers, STEPS is smooth and has smaller copies of itself. */
    int PLAIN = 0, SMOOTH = 1, STEPS = 2, FINE = 3, MARKS = 4;
    /** Pictures to draw into, all at once; returns {target, one texture for each kind, texture of the depth or 0}. */
    int[] canvas(int w, int h, int[] kinds, boolean depth);
    void freeCanvas(int[] c);
    /** Makes the smaller copies of a picture again. */
    void mips(int tex);
    /** Asks for the numbers of a small picture, which come later; false while they are not there. */
    void ask(int target, int w, int h);
    boolean answer(byte[] out);
    void into(int target);
    void viewport(int w, int h);
    void clear(float r, float g, float b);
    void depth(boolean test, boolean write);
    void blend(int mode);
}
