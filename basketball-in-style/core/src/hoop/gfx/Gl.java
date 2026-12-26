package hoop.gfx;

/** The part of OpenGL ES 3 the game uses, so that the same pictures can be drawn on a phone and checked on a desktop. */
public interface Gl {
    int ALPHA = 0, MOST = 1;

    int program(String vertex, String fragment, String[] attributes);
    int uniform(int program, String name);
    void use(int program);
    void set2(int at, float a, float b);
    void set4(int at, float a, float b, float c, float d);
    void sampler(int at, int unit);
    int buffer();
    /** Sends corners and draws the triangles between them; sizes are the floats of each attribute. */
    void draw(int buffer, float[] data, int floats, int[] sizes, short[] corners, int count);
    int texture(int w, int h, byte[] rgba, boolean repeat);
    void bindTexture(int unit, int texture);
    /** A picture to draw into: {surface, picture}. */
    int[] target(int w, int h);
    void dropTarget(int[] t);
    /** Draws into a target from now on, or onto the screen for null. */
    void into(int[] t);
    void viewport(int w, int h);
    /** Clears colour and the sheet marks. */
    void clear(float r, float g, float b, float a);
    /** ALPHA lays one sheet over another; MOST keeps the darker of two shadows. */
    void blend(int mode);
    /** mark &gt; 0: remembers what is drawn as this sheet. mark &lt; 0: draws only where that sheet is. 0: neither. */
    void sheet(int mark);
    /** Limits drawing to a rectangle in pixels from the bottom left; w 0 lifts it. */
    void window(int x, int y, int w, int h);
}
