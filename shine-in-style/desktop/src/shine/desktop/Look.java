package shine.desktop;

import shine.gfx.*;
import shine.sim.*;
import java.io.File;

/** A room without the pages round it: Look out.png room seconds. */
public final class Look {
    public static void main(String[] a) throws Exception {
        int w = 540, h = 1170; DesktopGl gl = new DesktopGl(w, h); Desk d = new Desk(); gl.viewport(w, h); Stock st = new Stock(d); Pen pen = new Pen(gl);
        Room[] rooms = Room.read(new String(d.file("rooms.txt"), "UTF-8")); World.Kit kit = new World.Kit(); World wd = new World(rooms[Integer.parseInt(a[1])], kit, new World.Ear() { public void on(int e, float x, float y, float k) { } });
        Scene s = new Scene(pen, st, wd, new Dust()); int n = 0;
        for (float t = 0; t < 40; t += 1 / 30f) { wd.steerX = 0; wd.steerY = t < 2 ? 1 : 0; if (t > 2.6 && wd.held() && wd.sinceHeld > .25f) for (Body b : wd.all) if (b.foe() && b.seen && Math.hypot(b.x - wd.hero.x, b.y - wd.hero.y) < 8) { wd.toss(b.x, b.mid()); break; } wd.run(1 / 30f); s.camera(1 / 30f, 4.7f, 4.7f * h / w);
            for (int i = 2; i < a.length; i++) if (Math.abs(t - Float.parseFloat(a[i])) < 1 / 60f) { s.draw(t); javax.imageio.ImageIO.write(gl.image(), "png", new File(a[0] + n++ + ".png")); System.out.println(t + " drawn " + pen.drawn + " life " + wd.life + " free " + wd.have() + "/" + wd.needed()); } }
    }
}
