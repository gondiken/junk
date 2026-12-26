package gh.desktop;

import gh.gfx.*;
import java.awt.image.BufferedImage;

/** The stone of the icon by itself on clear ground: Stamp out.png size */
public final class Stamp {
    public static void main(String[] a) throws Exception {
        int n = Integer.parseInt(a[1]);
        DesktopGl gl = new DesktopGl(n, n);
        World d = new World(new Desk());
        d.created(gl);
        d.cam.set(0, 1.02f, 11.55f, 0.52f, 0);
        d.cam.wide = 0.262f;
        World.Cut c = new World.Cut(1, 0xDC1030, 0xFF6248, 0xF0304A);
        BufferedImage[] im = new BufferedImage[2];
        for (int k = 0; k < 2; k++) {
            d.begin(0, n, n);
            gl.clear(k, k, k);
            d.stones(false);
            d.stone(0, 0, 13f, 0.55f, 1.9f, c, 1, 0.86f, false);
            im[k] = gl.image();
        }
        BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int p = im[0].getRGB(x, y), q = im[1].getRGB(x, y);
            int al = 255 - Math.max(0, (q >> 8 & 255) - (p >> 8 & 255));
            int v = al << 24;
            for (int s = 0; s <= 16; s += 8) v |= Math.min(255, al == 0 ? 0 : (p >> s & 255) * 255 / al) << s;
            o.setRGB(x, y, v);
        }
        javax.imageio.ImageIO.write(o, "png", new java.io.File(a[0]));
    }
}
