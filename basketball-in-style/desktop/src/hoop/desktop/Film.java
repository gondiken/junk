package hoop.desktop;

import hoop.M;
import hoop.gfx.*;
import hoop.sim.*;

/** Pictures of two computer players: Film dir place a-side seconds every(s) [from]. */
public final class Film {
    static Look look(int i) {
        Look l = new Look();
        l.cut = new int[]{0, 1, 4, 3, 7, 2}[i % 6];
        l.skin = new int[]{0xB4693F, 0x6B3A2A, 0xE0A070, 0x8A4B2E, 0xC9845A, 0x4E2A24}[i % 6];
        boolean us = i < 3;
        l.shirt = us ? 0xF2B21B : 0x2B59B8;
        l.trim = us ? 0xE4502F : 0xF6EBD6;
        l.shorts = us ? 0xE4502F : 0xF6EBD6;
        l.stripe = us ? 0xF6EBD6 : 0x2B59B8;
        l.shoe = us ? 0xF6EBD6 : 0xE4502F;
        l.print = us ? 0 : 1;
        l.number = 3 + i * 4;
        return l;
    }

    public static void main(String[] a) {
        int W = 1600, H = 720, side = Integer.parseInt(a[2]);
        Desk.files();
        DesktopGl gl = new DesktopGl(W, H);
        Letters.load();
        Clip.load();
        Paper p = new Paper(gl);
        p.size(W, H);
        Scene s = new Scene(p);
        s.place = new Place(Integer.parseInt(a[1]));
        Man[] x = new Man[side], y = new Man[side];
        for (int k = 0; k < side; k++) { x[k] = Robots.man(0, k, .045f, .22f); y[k] = Robots.man(1, k + 3, .045f, .22f); }
        Match g = new Match(Robots.court(), x, y, 11, 0);
        s.court(g.court);
        Body[] b = new Body[side * 2];
        for (int i = 0; i < b.length; i++) b[i] = new Body(look(i < side ? i : i - side + 3), i);
        float every = Float.parseFloat(a[4]), next = a.length > 5 ? Float.parseFloat(a[5]) : 0, end = next + Float.parseFloat(a[3]);
        int n = 0;
        for (float t = 0; t < end; t += 1 / 60f) {
            g.step();
            g.step();
            g.events.clear();
            for (int i = 0; i < b.length; i++) {
                Man h = g.handler();
                Man m = g.men[i];
                b[i].lookX = g.ball.x;
                b[i].lookZ = g.ball.z;
                Man d = null;
                for (Man o : g.men) if (o.team != m.team && (d == null || M.len(o.x - m.x, o.z - m.z) < M.len(d.x - m.x, d.z - m.z))) d = o;
                b[i].update(1 / 60f, m, g.ball, h != null && h.team != m.team && g.phase == Match.LIVE, M.len(d.x - m.x, d.z - m.z) < 1.8f);
            }
            if (t < next) continue;
            next += every;
            s.clock = t;
            s.lineGlow = g.mustClear ? 1 : 0;
            s.eye.fov = 33;
            s.eye.aim(g.ball.x * .4f, 5.4f, 16.6f, g.ball.x * .32f, 1.15f, 3.6f);
            s.eye.ready(W, H);
            s.begin();
            s.shadows(b, g.ball);
            s.backdrop();
            s.players(b, g.men, g.ball);
            p.flush();
            Desk.save(gl.image(), String.format("%s/%03d.jpg", a[0], n++));
        }
        System.out.println(n + " pictures, corners " + p.corners);
    }
}
