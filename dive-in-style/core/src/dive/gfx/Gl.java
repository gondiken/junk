package dive.gfx;

/** The few graphics calls the game needs, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int program(String vertex, String fragment);
    int uniform(int program, String name);
    void use(int program);
    void set4(int at, float a, float b, float c, float d);
    void setSampler(int at, int unit);
    /** Four-channel picture that repeats; its sides are powers of two. */
    int texture(int w, int h, byte[] rgba);
    /** A sheet that can be painted on; mips makes smaller copies when asked. Returns its number, texture first: see sheet(). */
    int[] sheet(int w, int h);
    void deleteSheet(int[] sheet);
    /** Paint on a sheet from now on, or on the screen with null. */
    void onto(int[] sheet, int w, int h);
    void bind(int unit, int texture);
    void clear(float r, float g, float b);
    /** Paint only between two heights, in pixels from the top of the present target; high < 0 for everywhere. */
    void band(int top, int bottom);
    /** Triangles of flat colour. Each corner is 3 ints: x and y as float bits, colour as ABGR bytes, alpha multiplied in. */
    void paint(int[] data, int corners);
    /** Triangles of a turned surface. Each corner is 9 floats: place 2, picture 2, normal 3, two more numbers. */
    void solid(float[] data, int corners);
}
