package bone.gfx;

/** The files the game comes with. */
public final class Assets {
    private Assets() { }

    /** Set by the device. */
    public interface Source {
        byte[] read(String name);
        /** Opens a picture: width and height go to size, the answer is four bytes a pixel, not multiplied by cover. */
        byte[] picture(String name, int[] size);
    }

    public static Source source;

    public static int le(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | (b[o + 3] & 255) << 24; }
    public static int le2(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8; }

    static int texture(Gl gl, String name, boolean repeat) {
        int[] z = new int[2];
        byte[] d = source.picture(name, z);
        return gl.texture(z[0], z[1], 1, d, repeat, true);
    }
}
