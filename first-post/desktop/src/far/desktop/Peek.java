package far.desktop;

import far.gfx.*;
import far.sim.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Still pictures of the islands, for looking at the art on its own. Usage: Peek out.png w h island... */
final class Peek {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), n = a.length - 3;
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Shaders(gl), new Ui.Font(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/font.bin"))));
        BufferedImage all = new BufferedImage(w * n, h, BufferedImage.TYPE_INT_RGB);
        o.ballLook(0, 0xFFFBF0, 0x1E3444, 0);
        for (int i = 0; i < n; i++) {
            Island is = new Island(Integer.parseInt(a[3 + i]));
            o.island(is);
            Field f = new Move("500,40,450,30|a:20,190;a:-70,150:1:-40,80;a:80,140;d:20,120;m1:-50,120;d:60,90;k:5,16").start;
            Look[] l = new Look[f.men.length];
            int[] skin = {0xF0C4A0, 0x8A5A3C, 0xC98F62, 0x5B3A29, 0xE0AC80};
            for (int k = 0; k < l.length; k++) l[k] = f.men[k].ours ? new Look(skin[k % 5], 0x2A1E1C, k == 0 ? 6 : k, 0xE4604C, 0xFFFBEF, k == 0 ? 7 : 1, 0x1E3444, 0xFFFBEF, 0xF3CF7F, 0x1E3444) : new Look(skin[k % 5], 0x6B4030, k % 8, f.men[k].keeper ? 0xF3CF4F : 0x3E7CB1, 0xF6F1E2, 3, 0xF6F1E2, 0x3E7CB1, 0x222222, 0xFFFFFF);
            for (int k = 0; k < l.length; k++) { l[k].number(k * 3 + 7); if (f.men[k].keeper) l[k].keeper(); }
            o.cam.size(w, h);
            o.cam.tanV = 0.52f; o.cam.x = 4.5f; o.cam.y = 12; o.cam.z = 38; o.cam.yaw = 0.10f; o.cam.pitch = -0.30f;
            o.cam.update();
            for (int k = 0; k < 20; k++) { o.begin(1 / 30f); }
            o.ballAt(f.ballX, f.ballY, f.ballZ);
            Kick kk = new Kick(-3, 2, 0, -2, false, true);
            f.strike(kk);
            o.cast(f.men, l, l.length, 0, 0.1f, null, null, false);
            o.scenery();
            for (Man m : f.men) if (!m.ours && !m.keeper) o.spot(m.x, m.z, f.cover(), 0xFFFFFF, 0.5f, true);
            o.dashes(-7, 15, -4, 8, 0, 0xFFFFFF, 0.9f); o.head(-4, 8, 3, -7, 0.6f, 0xFFFFFF, 0.9f);
            o.ballShade();
            o.marks(0, 0xD5495A, 0x35507E, false);
            o.people();
            o.drawBall();
            o.ribbon(f.flight, 0, f.flight.end, 0.2f, 0xFFFBF0, 1, 0);
            o.marks(0, 0xD5495A, 0x35507E, false);
            o.particles();
            all.getRaster().setRect(i * w, 0, gl.image().getRaster());
            System.out.println(is.NAME[is.id] + " triangles " + o.triangles());
        }
        javax.imageio.ImageIO.write(all, "png", new File(a[0]));
    }
}
