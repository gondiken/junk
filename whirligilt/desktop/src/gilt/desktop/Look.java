package gilt.desktop;

import gilt.gfx.*;
import gilt.sim.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Stills of the looks alone: Look out.png tops|bowl place */
public final class Look {
    public static void main(String[] a) throws Exception {
        int w = 1080, h = a[1].equals("tops") ? 1500 : 1900; DesktopGl gl = new DesktopGl(w, h); Stage s = new Stage(new Desk()); s.created(gl);
        int place = a.length > 2 ? Integer.parseInt(a[2]) : 0;
        if (a[1].equals("tops")) {
            s.cam.far = 2; s.cam.wide = 0.10f; s.cam.steep = 0.95f; s.begin(w, h, 0, 0, 0); s.noShade(); s.table(place, -0.5f, -0.9f, 1.0f, 0, 1);
            for (int i = 0; i < 32; i++) { double x = (i % 6 - 2.5) * 0.066, y = (3 - i / 6) * 0.084 - 0.045, sp = a.length > 3 ? Double.parseDouble(a[3]) : 0; for (int k = 0; k < 2; k++) s.top(Design.ALL[i], a.length > 4 ? Integer.parseInt(a[4]) : i % 6, x, y, Dish.TABLE, new double[]{0, 0, 1}, 0.3 * i, sp, 1, true, k == 0 ? new double[]{0, 0, 1} : null, k == 0 ? .8f : 1, k == 0 ? .3f : 1); }
        } else {
            Dish d = new Dish(); d.tall = 1.2; d.build(); Stage.Bowl b = s.bowl(d, place, true);
            s.cam.far = 2; s.cam.wide = 0.108f; s.cam.steep = 1.08f; s.cam.z = 0.02f;
            Top[] t = {Design.ALL[place * 6].top(), Design.ALL[place * 6 + 5].top()};
            t[0].place(-0.06, -0.09, d.height(-0.06, -0.09), 0, 0, 60); t[1].place(0.07, 0.08, d.height(0.07, 0.08), 0, 0, 220);
            t[1].a[0] = 0.2; t[1].a[2] = 0.98;
            s.begin(w, h, 0, 0, 0); s.noShade(); for (int i = 0; i < 2; i++) s.shadow(i, t[i], 0, 0);
            s.table(place, -0.45f, -0.9f, 0.9f, 1, 1); s.dish(b, 0, 0, null, 1, 1);
            for (int i = 0; i < 2; i++) s.top(Design.ALL[place * 6 + i * 5], i == 0 ? 0 : 1 + place % 5, t[i], 0, 0, 0.4, true, d);
            for (int i = 0; i < 2; i++) s.top(Design.ALL[place * 6 + i * 5], i == 0 ? 0 : 1 + place % 5, t[i], 0, 0, 0.4, true, null);
        }
        javax.imageio.ImageIO.write(gl.image(), "png", new java.io.File(a[0]));
    }
}
