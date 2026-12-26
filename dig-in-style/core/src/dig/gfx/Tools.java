package dig.gfx;

/** Makes the shared programs and small pictures. */
public final class Tools {
    private Tools() {}
    public static Bottle bottle(Gl gl) {
        int a = gl.texture(256, 256, Noise.grains(), false), b = gl.texture(256, 256, Noise.soft(), true);
        gl.repeat(b);
        return new Bottle(gl, a, b);
    }
    public static int picture(Gl gl) { return with(gl, Shaders.PICTURE, "uPic", null); }
    public static int grainy(Gl gl) { return with(gl, Shaders.GRAINY, "uPic", "uNoise"); }
    public static int wall(Gl gl) { return with(gl, Shaders.WALL, "uPic", "uLeaf"); }
    private static int with(Gl gl, String fragment, String one, String two) {
        int p = gl.program(Shaders.VERTEX, fragment);
        gl.use(p);
        gl.setSampler(gl.uniform(p, one), 0);
        if (two != null) gl.setSampler(gl.uniform(p, two), 1);
        return p;
    }
}
