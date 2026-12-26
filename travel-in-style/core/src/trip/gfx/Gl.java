package trip.gfx;

/** The few graphics calls the game needs, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int program(String vertex, String fragment);
    int uniform(int program, String name);
    void use(int program);
    void set4(int at, float a, float b, float c, float d);
    void setSampler(int at, int unit);
    /** Four-channel picture; alpha is not multiplied in. */
    int texture(int w, int h, byte[] rgba, boolean mips);
    /** A square picture to paint into: {frame, texture}. */
    int[] target(int w, int h);
    void delete(int[] target);
    void deleteTexture(int texture);
    /** A picture of four half floats a point, for the sky's drawn pigment; it repeats nowhere. */
    int fine(int w, int h);
    /** Fills whole rows of such a picture. */
    void pour(int texture, int w, int y, int rows, short[] data);
    /** Replaces the whole of a four-channel picture. */
    void renew(int texture, int w, int h, byte[] rgba);
    /** Reads back what was painted into the frame in use, from the bottom row up. */
    void look(int w, int h, byte[] rgba);
    /** Makes a picture repeat at its edges. */
    void repeat(int texture);
    void bind(int unit, int texture);
    /** Painting goes here from now on; -1 is the screen. */
    void into(int frame, int w, int h);
    void clear(float r, float g, float b, float a);
    /**
     * Draws quads. Each corner is 8 ints: x, y, u, v, cos, sin as float bits, then two colours as ABGR bytes.
     * The shader multiplies alpha in.
     */
    void quads(int[] data, int corners);
}
