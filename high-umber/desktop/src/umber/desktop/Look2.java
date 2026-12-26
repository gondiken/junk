package umber.desktop;

import umber.gfx.*;
import umber.sim.*;
import java.nio.file.*;

/** Test pictures of single pieces of the art. */
public final class Look2 {
    static Maker.Plan plan(int i) { Maker.Plan p = new Maker.Plan(i + 1); p.edges = 0.25f; p.sides = 0.2f; p.domes = 0.2f; return p; }

    public static void main(String[] a) throws Exception {
        int w = 540, h = 1170;
        DesktopGl gl = new DesktopGl(w, h);
        Paint p = new Paint(gl, Files.readAllBytes(Paths.get("assets/strokes.bin")));
        java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * 6, h, 1);
        for (int i = 0; i < 6; i++) {
            Look l = Look.of(i); Scene sc = new Scene(p); sc.make(l, 5 + i);
            Route r = Route.read(Maker.draw(plan(i)).write());
            Cliff c = new Cliff(p, l, r, 512, 14, false);
            p.lampX = l.lampX; p.lampY = l.lampY; System.arraycopy(l.warm, 0, p.warmth, 0, 3);
            gl.clear(0.6f, 0.75f, 0.75f, 1);
            float hw = 1.3f, hh = hw * h / w, x = r.middle(4), y = 4;
            p.look(x, y, hw, hh);
            long t = System.nanoTime();
            c.draw(x - hw, y - hh, x + hw, y + hh, 1e9f, 1, 1, x, y, hw, hh);
            System.out.printf("%d: %.0f ms%n", i, (System.nanoTime() - t) / 1e6);
            if (a.length > 1) {
                Maker.Way way = Maker.find(r, r.start(), 1500);
                Climber b = new Climber(); b.place(way.moves.get(Math.min(way.moves.size() - 1, 6 + i)).on, way.moves.get(Math.min(way.moves.size() - 1, 6 + i)).gx, way.moves.get(Math.min(way.moves.size() - 1, 6 + i)).gy);
                if (i == 5) { b.standAt(0, 3); b.cy = 3.9f; b.cx = 0; }
                for (int k = 0; k < 40; k++) b.step(1 / 60f, r.holds);
                float z = a.length > 2 ? 0.55f : 1; p.look(b.cx, b.cy, hw * z, hh * z); 
                sc.draw(b.cx, b.cy, hw * z, hh * z, i / 6f, 0, 0, 0);
                c.draw(b.cx - hw, b.cy - hh, b.cx + hw, b.cy + hh, 1e9f, 1, 1, b.cx, b.cy, hw * z, hh * z);
                Props q = new Props(p); q.look = l;
                for (Hold o : r.holds) if (Math.abs(o.y - b.cy) < 4) { if (o.type == Hold.ROOT) q.root(o, 0, 0, 0); else q.hold(o, 0, o == r.near(b.cx, b.cy + 1.1f, 1) ? 1 : 0, 0); }
                q.ring(b.cx + 0.6f, b.cy + 0.9f, true, 0); q.rope(b.cx + 0.6f, b.cy + 0.9f, b.cx, b.cy - 0.05f, 0.5f, 0xF0E4C8, 0xD8452E);
                q.turf(b.cx - 1.4f, b.cx + 1.4f, b.cy - 2.3f, 0.5f, 4, 0);
                new Letters(p).write(new String[]{"HIGH UMBER", "QUARRY", "SLATE", "123456", "7890 JKW", "FXZCDGV"}[i], b.cx, b.cy + 2, i == 0 ? 0.3f : 0.4f, 0.2f, 0xFFF3D6, 0xF1C56A, 0x241028, 1, 0.7f, 1);
                p.lay();
                Figure f = new Figure(p); f.wear.head = i; f.wear.pattern = i % 3;
                for (int k = 0; k < 30; k++) { if (k == 29) { p.lay(); } f.draw(b, 0.03f, 1, b.limbs[0].x + (i % 2 == 0 ? -1 : 1), b.limbs[0].y); if (k < 29) p.drop(); }
                System.out.println(p.waiting() + " strokes");
                p.lay();
            }
            all.getRaster().setRect(i * w, 0, gl.image().getRaster());
            c.free();
        }
        javax.imageio.ImageIO.write(all, "png", new java.io.File(a[0]));
    }
}
