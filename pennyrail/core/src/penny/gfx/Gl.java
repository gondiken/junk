package penny.gfx;

/** The few OpenGL ES 2 calls the game needs, so that it can also be drawn without a phone. */
public interface Gl {
    int OPAQUE = 0, BLEND = 1, SHADE = 2;

    int program(String vertex, String fragment, String[] attributes);

    int uniform(int program, String name);

    void use(int program);

    void set1(int at, float a);

    void set2(int at, float a, float b);

    void set3(int at, float a, float b, float c);

    void set4(int at, float a, float b, float c, float d);

    void matrix(int at, float[] m);

    void sampler(int at, int unit);

    /** A fixed buffer of vertices: place 3, normal 3, tangent 3, texture 2. */
    int buffer(float[] data);

    void draw(int buffer, int vertices);

    int texture(Picture p, boolean repeat);

    void delete(int texture);

    void deleteBuffer(int buffer);

    void bind(int unit, int texture);

    /** A square picture to draw into, with depth: returns its frame and its texture. */
    int[] target(int size);

    /** Draws into a target, or on the screen with 0. */
    void into(int frame, int w, int h);

    void clear(float r, float g, float b);

    void clearDepth();

    /** How new pixels meet old ones, and whether depth is tested and written. */
    void mode(int blend, boolean test, boolean write);
}
