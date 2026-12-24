package slip.gfx;

import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Reads the files the game comes with. */
public final class Assets {
    private Assets() { }

    /** Set by the device. */
    public interface Source {
        byte[] read(String name);
        /** Opens a JPEG or PNG: width and height go to size, the answer is four bytes a pixel. */
        byte[] picture(String name, int[] size);
    }

    public static Source source;

    public static int le(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | (b[o + 3] & 255) << 24; }

    /** A baked surface: {width, height, layers} go to head. */
    public static byte[] tile(String name, int[] head) {
        byte[] f = source.read(name), out = new byte[le(f, 12)];
        head[0] = le(f, 0);
        head[1] = le(f, 4);
        head[2] = le(f, 8);
        inflate(f, 16, out);
        return out;
    }

    public static void inflate(byte[] f, int at, byte[] out) {
        Inflater i = new Inflater();
        i.setInput(f, at, f.length - at);
        try {
            int n = 0;
            while (n < out.length && !i.finished()) n += i.inflate(out, n, out.length - n);
        } catch (DataFormatException e) {
            throw new RuntimeException(e);
        } finally {
            i.end();
        }
    }
}
