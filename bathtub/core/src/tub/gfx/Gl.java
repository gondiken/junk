package tub.gfx;

/** The few graphics calls the game needs, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int program(String vertex, String fragment);
    int uniform(int program, String name);
    void use(int program);
    void set4(int at, float a, float b, float c, float d);
    void setSampler(int at, int unit);
    /** Four-channel picture; alpha is not multiplied in. */
    int texture(int w, int h, byte[] rgba, boolean mips);
    void deleteTexture(int texture);
    /** Makes a picture repeat at its edges. */
    void repeat(int texture);
    void bind(int unit, int texture);
    /** A canvas as large as the screen that holds warmth finely; what was made before is thrown away. */
    int canvas(int w, int h);
    /** Draws into the canvas, or on the screen. */
    void into(boolean canvas);
    void clear(float r, float g, float b, float a);
    /**
     * Draws quads. Each corner is 8 ints: x, y, u, v, cos, sin as float bits, then two colours as ABGR bytes.
     * The shader multiplies alpha in.
     */
    void quads(int[] data, int corners);
}
