package penny.desktop;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Every layout of the game on a few sheets: ./run.sh Sheet out first last [seconds]. */
final class Sheet {
    public static void main(String[] a) throws Exception {
        System.loadLibrary("glshim");
        int w = 270, h = 585, from = Integer.parseInt(a[1]), to = Integer.parseInt(a[2]);
        DesktopGl.init(w * 4, h * 4);
        BufferedImage o = new BufferedImage(w * 2 * 4, h * 2 * ((to - from + 4) / 4), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int i = from; i < to; i++) {
            Desk d = new Desk();
            d.saved = Tour.save((i / 8 * 8 + i % 8) + "," + i / 8 + "," + i % 8);
            d.open(w * 4, h * 4);
            d.tap(w * 2, h * 4 * .92f);
            d.run(1);
            d.app.frame(1 / 60f);
            int k = i - from;
            g.drawImage(Files.shot(w * 4, h * 4), k % 4 * w * 2, k / 4 * h * 2, null);
        }
        ImageIO.write(o, "jpg", new File(a[0]));
    }
}
