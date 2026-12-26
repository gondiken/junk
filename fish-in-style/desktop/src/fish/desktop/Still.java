package fish.desktop;

import fish.gfx.*;
import fish.sim.*;
import java.io.File;
import javax.imageio.ImageIO;

/** One picture of a robot's try: Still OUT.png width seconds kind region [robot] */
public final class Still {
    public static void main(String[] a) throws Exception {
        Desk.assets();
        int w = Integer.parseInt(a[1]), h = w * 20 / 9, id = Integer.parseInt(a[3]), region = Integer.parseInt(a[4]);
        DesktopGl gl = new DesktopGl(w, h);
        Brush b = new Brush(gl);
        Paper paper = new Paper(gl);
        paper.size(w, h);
        Scene s = new Scene(b, paper);
        Water q = new Water();
        q.seed = 2;
        q.fish = new int[][]{{id, 3, 100}, {(id + 1) % 21, 2, 90}, {(id + 5) % 21, 1, 100}};
        q.want = new int[][]{{id, 1}};
        q.cover = new int[][]{{Water.WEEDS, 78, 20, 34}, {Water.ROCK, 40, 24, 13}};
        for (int l = 0; l < Lure.COUNT; l++) if ((Kind.ALL[id].likes & Lure.bit(l)) != 0) { q.box = new int[]{l}; break; }
        q.night = region == 3;
        q.on = region == 2 ? Water.ICE : region == 1 ? Water.JETTY : Water.BOAT;
        q.flow = region == 1 ? 0.5f : 0;
        q.deep = 9.6f;
        Pond p = new Pond(q, 6.8f);
        s.open(p, region);
        Robot r = new Robot(a.length > 5 ? Integer.parseInt(a[5]) : 3, 1);
        float until = Float.parseFloat(a[2]);
        while (p.time < until) {
            r.play(p, 1 / 60f);
            p.step(1 / 60f);
            s.step(1 / 60f);
            p.events = 0;
        }
        float zoom = w / 6.8f;
        s.view(zoom, 0, zoom * 3.9f, 1e6f);
        b.begin(w, h);
        long t0 = System.nanoTime();
        s.draw(new Person.Look[]{new Person.Look(), new Person.Look()});
        b.flush();
        paper.show(1, Paper.TINT[region], 1);
        ImageIO.write(gl.image(), "png", new File(a[0]));
        System.out.println("state " + p.you.state + " " + (System.nanoTime() - t0) / 1000000 + " ms");
    }
}
