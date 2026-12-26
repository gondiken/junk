package wax.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import wax.game.Journey;
import wax.gfx.*;
import wax.sim.*;

/** One picture of a race sailed by robots: Still OUT.png race seconds width [metres in view] [fine] */
public final class Still {
    static void assets() {
        final String dir = System.getProperty("wax.assets", "assets");
        Assets.source = new Assets.Source() {
            public byte[] read(String n) {
                try {
                    return Files.readAllBytes(Paths.get(dir, n));
                } catch (java.io.IOException e) {
                    throw new RuntimeException(e);
                }
            }
            public byte[] picture(String n, int[] s) { throw new UnsupportedOperationException(); }
        };
    }

    public static void main(String[] a) throws Exception {
        assets();
        int race = Integer.parseInt(a[1]) - 1, w = Integer.parseInt(a[3]), h = w * 20 / 9;
        float until = Float.parseFloat(a[2]);
        DesktopGl gl = new DesktopGl(w, h);
        Cloth cloth = new Cloth(gl);
        cloth.size(w, h);
        cloth.dyes(Journey.sea(race));
        World world = new World(gl, cloth);
        Race r = Journey.make(race, 1);
        Boats.Look[] l = new Boats.Look[r.boats.length];
        for (int i = 0; i < l.length; i++) l[i] = new Boats.Look(i == 0 ? new Livery(7, Livery.RED, Livery.GOLD, 11, Livery.GOLD, Livery.RED, 5, Livery.PALE, Livery.NIGHT, 0, Livery.STRAW) : Livery.RIVALS[i - 1], i * 11);
        Cam c = new Cam();
        c.width = a.length > 4 ? Float.parseFloat(a[4]) : 46;
        Rival me = new Rival(r.boats[0], 0.6f, false, 0);
        World.Show s = new World.Show();
        s.you = r.boats[0];
        s.finger = true;
        s.fine = a.length > 5;
        r.begin();
        float dt = 1 / 60f;
        while (r.time < until) {
            me.think(r, dt);
            r.step(dt);
            c.x = r.boats[0].x;
            c.y = r.boats[0].y + (s.fine ? 2 : 10);
            c.set(w, h);
            world.step(r, l, c, dt);
        }
        cloth.begin();
        world.draw(r, l, c, s);
        cloth.show(s.fine ? 2.6f : 1.9f);
        BufferedImage im = gl.image();
        ImageIO.write(im, "png", new File(a[0]));
    }
}
