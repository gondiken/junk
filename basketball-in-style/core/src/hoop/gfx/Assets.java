package hoop.gfx;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.zip.InflaterInputStream;

/** Files that come with the game. */
public final class Assets {
    public interface Source {
        byte[] read(String name);
        /** A picture as red, green, blue, cover; size gets its width and height. */
        byte[] picture(String name, int[] size);
    }

    public static Source source;

    private Assets() {}

    public static DataInputStream open(String name) {
        try (InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(source.read(name)))) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
            return new DataInputStream(new ByteArrayInputStream(o.toByteArray()));
        } catch (IOException e) {
            throw new RuntimeException(name, e);
        }
    }
}
