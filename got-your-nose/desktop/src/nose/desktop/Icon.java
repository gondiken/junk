package nose.desktop;

import nose.game.Face;
import nose.gfx.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Draws the app's icon into android/res and a large one to look at: Icon out.png. */
public final class Icon {
    public static void main(String[] a) throws Exception {
        DesktopGl g = new DesktopGl(1024, 1024); Stage s = new Stage(new Disk()); s.created(g); s.size(1024, 1024); float[][] c = {{.62f, .02f, .16f}, {.90f, .16f, .30f}, {1f, .42f, .42f}}; for (int i = 0; i < 3; i++) { s.dark[i] = c[0][i]; s.mid[i] = c[1][i]; s.bright[i] = c[2][i]; } s.pattern = 1; s.dark[3] = .10f;
        Face f = new Face(s, "lemon"); Proof.dress(f, "hair-leaves", "eye-plain", "nose-mushroom", "cheek-apple", "teeth-corn"); f.head.neck = null; f.head.noseS = 1.35f; f.head.noseY = -.10f; f.head.mouthY = -.74f; f.worn[4] = null; f.worn[5] = null; f.x = 0; f.y = .12f; f.size = 1.55f; f.open = .9f; f.smile = 1; f.gazeX = .02f; f.gazeY = -.62f; f.browL = f.browR = .3f; f.stare = 1.15f; f.roll = -.10f; for (int i = 0; i < 90; i++) f.step(1 / 60f);
        f.roll = -.1f; s.clear(); s.zoom = 1; s.camera(); f.draw(); s.draw(-1); BufferedImage b = g.image(); javax.imageio.ImageIO.write(b, "png", new File(a[0]));
        String[] d = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"}; int[] n = {48, 72, 96, 144, 192}; for (int i = 0; i < 5; i++) { File o = new File("android/res/mipmap-" + d[i]); o.mkdirs(); int m = n[i] * 108 / 48; javax.imageio.ImageIO.write(small(b, 0, m, 0), "png", new File(o, "icon_back.png")); javax.imageio.ImageIO.write(small(b, 130, n[i], .22f), "png", new File(o, "icon.png")); }
        javax.imageio.ImageIO.write(small(b, 130, 512, .22f), "png", new File(a[0].replace(".png", "-round.png")));
    }
    /** Cuts cut dots off each side and makes it n large, with round corners. */
    static BufferedImage small(BufferedImage b, int cut, int n, float round) {
        BufferedImage s = b.getSubimage(cut, cut, b.getWidth() - 2 * cut, b.getHeight() - 2 * cut); while (s.getWidth() > n * 2) s = to(s, s.getWidth() / 2); s = to(s, n); if (round <= 0) return s; BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setPaint(new TexturePaint(s, new Rectangle(n, n))); int q = (int) (n * round * 2); g.fillRoundRect(0, 0, n, n, q, q); return o;
    }
    private static BufferedImage to(BufferedImage s, int n) { BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(s, 0, 0, n, n, null); return o; }
}
