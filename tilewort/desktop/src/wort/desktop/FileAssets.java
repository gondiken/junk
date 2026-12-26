package wort.desktop;

import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import wort.gfx.Assets;
import wort.gfx.Picture;

/** Reads the game's files from a folder. */
public final class FileAssets implements Assets {
    private final File dir;

    public FileAssets(String dir) {
        this.dir = new File(dir);
    }

    public Picture picture(String name) {
        try {
            BufferedImage im = ImageIO.read(new File(dir, name));
            Raster r = im.getRaster();
            int w = im.getWidth(), h = im.getHeight(), c = r.getNumBands();
            int[] v = r.getPixels(0, 0, w, h, (int[]) null);
            byte[] d = new byte[v.length];
            for (int i = 0; i < v.length; i++) d[i] = (byte) v[i];
            return new Picture(w, h, c, d);
        } catch (IOException e) {
            throw new RuntimeException(name, e);
        }
    }

    public byte[] bytes(String name) {
        try {
            return Files.readAllBytes(new File(dir, name).toPath());
        } catch (IOException e) {
            throw new RuntimeException(name, e);
        }
    }

    public String text(String name) {
        return new String(bytes(name), StandardCharsets.UTF_8);
    }
}
