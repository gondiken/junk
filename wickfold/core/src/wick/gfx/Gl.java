package wick.gfx;

/** The few graphics calls the game needs, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int program(String vertex, String fragment);
    int uniform(int program, String name);
    void use(int program);
    void set4(int at, float a, float b, float c, float d);
    void setSampler(int at, int unit);
    /** Four-channel picture. Repeating ones must have sides that are powers of two. */
    int texture(int w, int h, byte[] rgba, boolean mips, boolean repeat);
    void delete(int texture);
    void bind(int unit, int texture);
    void clear(float r, float g, float b);
    /** Draws quads. Each corner is 8 ints: x, y, u, v, two more numbers as float bits, then two colours as ABGR bytes. */
    void quads(int[] data, int corners);
}
