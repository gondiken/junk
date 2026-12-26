package knot.gfx;

/** The small part of OpenGL ES 3 the game uses, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int BLEND_ALPHA = 0, BLEND_ADD = 1, BLEND_OFF = 2;

    int program(String vertex, String fragment, String[] attributes);
    int uniform(int program, String name);
    void use(int program);
    void set1(int loc, float a);
    void set4(int loc, float a, float b, float c, float d);
    void set4v(int loc, int count, float[] v);
    void setMatrix(int loc, float[] m);
    /** Tells a sampler of the program in use which unit to read. */
    void sampler(int loc, int unit);

    /** Float attributes one after another; sizes lists the component count of each. A null index draws in order. */
    int mesh(float[] data, int floats, int[] sizes, int[] index);
    void update(int mesh, float[] data, int floats);
    void draw(int mesh, int first, int count);
    void deleteMesh(int mesh);

    /** A stack of equal square pictures, red green blue, repeating, with smaller copies. */
    int stack(int size, int layers);
    void layer(int stack, int layer, int size, byte[] rgb);
    int texture(int w, int h, int channels, byte[] data, boolean mips);
    /** Four numbers for each point of a net, read smoothly between points. */
    int field(int w, int h, float[] rgba);
    void deleteTexture(int tex);
    void bind(int unit, int tex, boolean stack);

    /** A picture of depth seen from the sun, for shadows. */
    int shadowMap(int size);
    void shadowBegin(int map, int size);
    void shadowEnd();

    /** Pixels, measured from the bottom left. */
    void viewport(int x, int y, int w, int h);
    /** Limits drawing to a rectangle; a width of 0 lifts the limit. */
    void clip(int x, int y, int w, int h);
    void clear(float r, float g, float b);
    void clearDepth();
    void depth(boolean test, boolean write);
    void cull(boolean on);
    void blend(int mode);
}
