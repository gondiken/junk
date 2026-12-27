package ashore.desktop;

import ashore.game.*;
import ashore.gfx.*;
import ashore.sim.*;
import java.io.File;
import java.util.List;

/** Pictures of the story: Tales folder b|a level [seconds into each] [saved text: friend=.. great=..] */
public final class Tales {
    public static void main(String[] a) throws Exception {
        int w = 450, h = 900; DesktopGl g = new DesktopGl(w, h); Paint pt = new Paint(Zoo.files()); pt.created(g); pt.size(w, h); Scene s = new Scene(pt, new People(Zoo.files()), new Props()); float at = a.length > 3 ? Float.parseFloat(a[3]) : 1.6f; Save v = Save.read(a.length > 4 ? a[4].replace(';', '\n') : ""); int n = Integer.parseInt(a[2]); List<Story.Shot> l = a[1].equals("b") ? Story.before(n, v) : Story.after(n, v); new File(a[0]).mkdirs(); int stage = -1, k = 0;
        for (Story.Shot q : l) { if (q.stage != stage) { stage = q.stage; s.enter(new World(Levels.make(stage), new World.Kit()), Levels.within(stage) / 8f); } float dt = 1 / 30f; for (float u = 0; u < at; u += dt) { s.dry = u < at - .07f; s.show(q, u, dt); } javax.imageio.ImageIO.write(g.image(), "jpg", new File(a[0], String.format("%s%02d_%02d.jpg", a[1], n, k++))); System.out.println(k + " " + q.who + ": " + q.words); }
    }
}
