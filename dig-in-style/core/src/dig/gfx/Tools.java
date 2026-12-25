package dig.gfx;

/** Shared small pictures. */
public final class Tools {
    private Tools() {}
    public static Bottle bottle(Gl gl) {
        int a = gl.texture(256, 256, Noise.grains(), false), b = gl.texture(256, 256, Noise.soft(), true);
        gl.repeat(b);
        return new Bottle(gl, a, b);
    }
}
