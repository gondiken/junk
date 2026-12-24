package qc.gfx;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Files packed with the game. The phone supplies its own source; desktop tools read them from the assets folder. */
public final class Assets {
    public interface Source {
        byte[] read(String name) throws IOException;
    }

    public static Source source;

    private Assets() {}

    public static byte[] get(String name) {
        try {
            if (source != null) return source.read(name);
            File f = new File("assets", name);
            byte[] b = new byte[(int) f.length()];
            DataInputStream in = new DataInputStream(new FileInputStream(f));
            in.readFully(b);
            in.close();
            return b;
        } catch (IOException e) {
            throw new RuntimeException("Missing asset " + name, e);
        }
    }

    static DataInputStream open(String name) {
        return new DataInputStream(new ByteArrayInputStream(get(name)));
    }
}
