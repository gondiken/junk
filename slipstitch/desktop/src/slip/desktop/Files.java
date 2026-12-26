package slip.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import slip.gfx.Assets;

/** Reads the game's files on a desktop. */
final class Files implements Assets.Source {
    static void use() { Assets.source = new Files(); }

    public byte[] read(String n) {
        try {
            return java.nio.file.Files.readAllBytes(new File("assets", n).toPath());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public byte[] picture(String n, int[] size) {
        try {
            BufferedImage im = javax.imageio.ImageIO.read(png(n));
            int w = size[0] = im.getWidth(), h = size[1] = im.getHeight();
            int[] p = im.getRGB(0, 0, w, h, null, 0, w);
            byte[] b = new byte[w * h * 4];
            for (int i = 0; i < p.length; i++) {
                b[i * 4] = (byte) (p[i] >> 16);
                b[i * 4 + 1] = (byte) (p[i] >> 8);
                b[i * 4 + 2] = (byte) p[i];
                b[i * 4 + 3] = (byte) (p[i] >> 24);
            }
            return b;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** The game's pictures are WebP, which a phone opens by itself but desktop Java does not: Pillow turns them into PNG. */
    private static File png(String n) throws IOException {
        File from = new File("assets", n), to = new File("build/pictures", n + "." + from.lastModified() + ".png");
        if (!to.exists()) convert(from, to, "");
        return to;
    }

    static void convert(File from, File to, String how) throws IOException {
        to.getParentFile().mkdirs();
        // Written beside its place first, so that two programs running at once never read half a picture.
        String[] c = {"python3", "-c", "import sys,os; from PIL import Image; t=sys.argv[2]+'.%d'%os.getpid();"
            + " Image.open(sys.argv[1]).save(t, sys.argv[2].rsplit('.')[-1]" + how + "); os.replace(t, sys.argv[2])", from.getPath(), to.getPath()};
        try {
            if (new ProcessBuilder(c).inheritIO().start().waitFor() != 0) throw new IOException("could not convert " + from);
        } catch (InterruptedException e) {
            throw new IOException(e);
        }
    }
}
