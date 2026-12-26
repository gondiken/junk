package dig.desktop;

import dig.gfx.*;
import dig.sim.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Pours the icon's picture into a bottle: Icon picture.png out.png */
public final class Icon {
    public static void main(String[] a) throws Exception {
        final int S = 1296;
        DesktopGl gl = new DesktopGl(S, S);
        Level l = Level.read("bottle 2 40\npic 0\nwater c 28 40 28 176 10\nwater c 28 176 58 218 10\n").get(0);
        Sim s = l.build();
        Box box = new Box(null);
        BufferedImage im = ImageIO.read(new File(a[0]));
        byte[] pic = new byte[576 * 1088 * 4];
        for (int i = 0; i < 576 * 1088; i++) { int c = im.getRGB(i % 576, i / 576); pic[i * 4] = (byte) (c >> 16); pic[i * 4 + 1] = (byte) (c >> 8); pic[i * 4 + 2] = (byte) c; pic[i * 4 + 3] = (byte) 255; }
        Bottle b = Tools.bottle(gl);
        // Bigger grains than in the game: they have to survive the small sizes.
        b.cell = 5.1f; b.cx = S / 2f; b.cy = 1016 - 131 * b.cell;
        b.load(s, l.kind, pic);
        int wall = Tools.wall(gl), size = gl.uniform(wall, "uSize"), tint = gl.uniform(wall, "uTint"), time = gl.uniform(wall, "uTime");
        int[] z = new int[2];
        byte[] p = box.picture("wall.jpg", z);
        int w = gl.texture(z[0], z[1], p, true), leaf;
        p = box.picture("leaf.png", z);
        leaf = gl.texture(z[0], z[1], p, true);
        gl.repeat(w); gl.repeat(leaf);
        Batch q = new Batch();
        gl.clear(0, 0, 0, 1);
        gl.use(wall);
        gl.set4(size, 2f / S, 2f / S, 1, 0); gl.set4(tint, 0.40f, 0.78f, 0.74f, 0); gl.set4(time, 0, 0, 0, 0);
        gl.bind(0, w); gl.bind(1, leaf);
        q.box(0, 0, S, S, 0.1f, 0.55f, 0.6f, 0.8f);
        q.draw(gl);
        gl.into(b.paint[0], 720, 1360); gl.clear(0, 0, 0, 0); gl.into(-1, 0, 0);
        b.draw(s, 1.3f, S, S);
        ImageIO.write(gl.image(), "png", new File(a[1]));
    }
}
