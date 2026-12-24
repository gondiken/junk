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

    /** A baked surface: {width, height, layers} go to head. The file holds the four channels one after another. */
    public static byte[] tile(String name, int[] head) {
        byte[] f = source.read(name);
        int w = head[0] = le(f, 0), h = head[1] = le(f, 4), planes = 4 * (head[2] = le(f, 8));
        byte[] out = new byte[w * h * planes], one = new byte[w * h];
        int at = 12 + planes * 8;
        for (int p = 0; p < planes; p++) {
            inflate(f, at, one);
            at += le(f, 16 + p * 8);
            boolean steps = le(f, 12 + p * 8) == 1;
            int o = p / 4 * w * h * 4 + p % 4;
            for (int i = 0; i < one.length; i++, o += 4)
                out[o] = steps && i % w > 0 ? (byte) (out[o - 4] + one[i]) : one[i];
        }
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
