package rule.gfx;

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
    /** Works out the smaller versions of a picture that has been painted into, and uses them from now on. */
    void mips(int texture);
    /** A picture of one number a point, smooth between points, and new numbers for all of it. */
    int field(int w, int h);
    void renewField(int texture, int w, int h, float[] a);
    /** Keeps quads on the graphics side: fills a kept list (or makes one, for 0) and returns it; and draws one. */
    int keep(int list, int[] data, int corners);
    void kept(int list, int corners);
    void forget(int list);
    /** Replaces rows of a picture; each knot is a whole number 0xAARRGGBB, which arrives as blue, green, red, alpha. */
    void renew(int texture, int w, int y, int rows, int[] knots);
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
