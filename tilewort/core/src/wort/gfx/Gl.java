package wort.gfx;

/** The small part of OpenGL ES 2 the game uses, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int program(String vertex, String fragment, String[] attributes);
    int uniform(int program, String name);
    void use(int program);
    void set1(int loc, float a);
    void set4(int loc, float a, float b, float c, float d);
    void set3v(int loc, int count, float[] v);
    /** Tells a sampler of the program in use which unit to read. */
    void sampler(int loc, int unit);
    int buffer();
    /** Fills a buffer that changes every frame and binds its float attributes in order. */
    void stream(int buffer, float[] data, int length, int[] sizes);
    void drawTriangles(int count);
    /** Uploads a picture; channels is 1, 3 or 4. */
    int texture(Picture p, boolean repeat);
    void delete(int texture);
    void bind(int unit, int texture);
    void viewport(int w, int h);
    void clear(float r, float g, float b);
    /** Limits drawing to a band of the screen, in pixels from the bottom; a height of 0 lifts the limit. */
    void band(int y, int h);
}
