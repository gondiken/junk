package knot.desktop;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import knot.gfx.World;
import knot.sim.*;

/** Draws the eight landscape pictures of the map from the game itself: Panels assets/panels.jpg */
public final class Panels {
    /** World's hole, metres short of the cup, height, aside, how far the aim is above the cup. */
    private static final float[][] VIEW = {{1, 62, 20, 14, 4}, {3, 74, 24, -26, 2}, {1, 66, 19, -14, 5}, {4, 80, 22, 20, 3}, {1, 80, 20, -24, 3}, {4, 70, 26, -22, 2}, {2, 86, 26, 24, 0}, {0, 70, 16, -16, 6}};

    public static void main(String[] a) throws Exception {
        int w = 1024, h = 512;
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Desk());
        BufferedImage im = new BufferedImage(1024, 1024, 1);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        for (int i = 0; i < 8; i++) {
            float[] v = VIEW[i];
            Hole q = Courses.make(i, (int) v[0]);
            o.show(World.build(q));
            o.time = 3.3f;
            float dx = q.cupX - q.teeX, dz = q.cupZ - q.teeZ, d = (float) Math.hypot(dx, dz);
            dx /= d; dz /= d;
            o.cam.aspect = 2; o.cam.tan = 0.30f;
            o.cam.x = q.cupX - dx * v[1] - dz * v[3]; o.cam.z = q.cupZ - dz * v[1] + dx * v[3];
            o.cam.y = Math.max(q.cupY + v[2], q.height(o.cam.x, o.cam.z) + 5);
            o.cam.lookAt(q.cupX, q.cupY + v[4], q.cupZ);
            o.cam.update();
            o.begin();
            o.flag(q.cupX, q.cupY, q.cupZ, 2.2f, 3, 1, knot.gfx.Ui.MINE, 0);
            o.castNear(q.cupX, q.cupY, q.cupZ, 12);
            gl.viewport(0, 0, w, h);
            gl.clear(0, 0, 0);
            o.scene();
            Image s = gl.image().getScaledInstance(512, 256, Image.SCALE_AREA_AVERAGING);
            g.drawImage(s, i % 2 * 512, i / 2 * 256, null);
        }
        javax.imageio.ImageWriter t = ImageIO.getImageWritersByFormatName("jpg").next();
        javax.imageio.ImageWriteParam p = t.getDefaultWriteParam();
        p.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
        p.setCompressionQuality(0.9f);
        new File(a[0]).delete();
        t.setOutput(ImageIO.createImageOutputStream(new File(a[0])));
        t.write(null, new javax.imageio.IIOImage(im, null, null), p);
        t.dispose();
    }
}
