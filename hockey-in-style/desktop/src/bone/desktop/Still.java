package bone.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import bone.gfx.*;
import bone.sim.*;

/** Looks at carvings close up: Still out.png w h piece,... */
public final class Still {
    public static void main(String[] a) throws Exception {
        Desk.assets();
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        DesktopGl gl = new DesktopGl(w, h);
        World v = new World(gl);
        v.size(w, h);
        Rink r = new Rink(8.2f, 17.5f, a.length > 4 && a[4].equals("planks") ? 0.75f : 0.2f, 1, 0, 0, new float[0][], new float[0][]);
        v.set(r, new Light(-0.55f, 0.62f, 0xFFE2B8, 2.3f, 0x9CC4DA, 0.75f, 0x4A7480, 0.45f, 0x0B3A42, 1.0f, 0xBFD3DC, 0xE6D3AE, 0xE8D6B2, 0x2C1C14, 0, "mill.png"));
        Coat home = new Coat("home", 0xE8D5AE, 0x2E6F78, 0x8A5A2E), away = new Coat("away", 0xA5281F, 0x4A1712, 0x3A2418);
        String[] k = a[3].split(",");
        for (int i = 0; i < k.length; i++) {
            String[] q = k[i].split(":");
            Actor c = new Actor(q[0], i % 2 == 0 ? home : away);
            c.x = (i - (k.length - 1) / 2f) * 1.9f;
            c.z = 6;
            c.fine = true;
            c.face = 0.25f - i * 0.12f;
            if (q.length > 1) c.mood = Integer.parseInt(q[1]);
            if (q.length > 2) c.face = Float.parseFloat(q[2]);
            v.actors.add(c);
        }
        v.camY = 1.9f;
        v.camZ = 6 + Math.max(4.2f, k.length * 1.9f / 2 * h / w / 0.32f * 0.55f);
        v.pitch = -0.17f;
        v.tan = 0.32f;
        if (a.length > 5) { v.camX = Float.parseFloat(a[5]); v.camY = Float.parseFloat(a[6]); v.camZ = Float.parseFloat(a[7]); v.pitch = Float.parseFloat(a[8]); v.tan = Float.parseFloat(a[9]); }
        v.draw();
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
