package heist.gfx;

/** The part of OpenGL ES 3 the game uses, so the same renderer runs on a phone and in desktop checks. */
public interface Gl {
    int OFF = 0, OVER = 1, ADD = 2;

    int program(String vertex, String fragment, String[] attributes);
    int uniform(int program, String name);
    void use(int program);
    void set4(int loc, float a, float b, float c, float d);
    void set4v(int loc, int count, float[] v);
    void sampler(int loc, int unit);
    /** Makes a buffer of floats. */
    int buffer(float[] data, int length, boolean dynamic);
    void update(int buffer, float[] data, int length);
    int places(short[] data, int length);
    void delete(int buffer);
    /** Reads attributes of these sizes one after the other from a buffer. */
    void bind(int buffer, int[] sizes);
    void triangles(int first, int count);
    void triangles(int places, int first, int count);
    /** A picture with 1 or 4 channels. */
    int texture(int w, int h, int channels, byte[] data, boolean smooth);
    void bindTexture(int unit, int tex);
    /** The film: ten bits a colour, smoothed edges. Returns {where to draw, where it is gathered, its picture, two more to throw away}. */
    int[] film(int w, int h, int samples);
    void dropFilm(int[] film);
    /** Starts an empty film. */
    void expose(int[] film, int w, int h);
    /** Gathers the film into its picture. */
    void develop(int[] film, int w, int h);
    /** Back to the screen. */
    void screen(int w, int h, float r, float g, float b);
    void blend(int mode);
}
