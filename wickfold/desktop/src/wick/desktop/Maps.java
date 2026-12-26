package wick.desktop;

import java.awt.image.BufferedImage;
import java.util.*;
import wick.gfx.*;
import wick.sim.*;

/** Every valley as a small picture: Maps out.png [from to]. A robot's track can be drawn in: -Dwho=mid. */
public final class Maps {
    public static void main(String[] a) throws Exception {
        String text = Season.text();
        Land[] l = Land.read(text);
        int from = a.length > 1 ? Integer.parseInt(a[1]) - 1 : 0, to = a.length > 2 ? Integer.parseInt(a[2]) : l.length, w = 300, h = 520;
        DesktopGl gl = new DesktopGl(w, h);
        Desk d = new Desk(null);
        Art art = new Art(d.text("art.txt"));
        int sheet = gl.texture(Art.WIDE, Art.HIGH, d.picture("art"), true, false), tile = gl.texture(1024, 1024, d.picture("tile"), true, true);
        Brush b = new Brush(gl, sheet, tile);
        b.size(w, h);
        Ground g = new Ground(gl, b, tile);
        List<BufferedImage> out = new ArrayList<BufferedImage>();
        for (int i = from; i < to; i++) {
            if (System.getProperty("only") != null && !(" " + System.getProperty("only").replace('_', ' ') + " ").contains(" " + (i + 1) + " ")) continue;
            Scene s = new Scene(art, l[i]);
            World v = new World(l[i], i + 1);
            s.world = v;
            s.flock = new Puppet[v.flock.size()];
            for (int k = 0; k < s.flock.length; k++) { Beast q = v.flock.get(k); s.flock[k] = new Puppet(art, q.kind.art, q.kind.size, 1, 0); s.flock[k].wash = q.kind.wash; }
            s.dogs = new Puppet[v.dogs.size()];
            for (int k = 0; k < s.dogs.length; k++) s.dogs[k] = new Puppet(art, k == 1 && l[i].duel ? "kelpie" : "collie", 1.12f, 1, 0);
            s.wolves = new Puppet[0];
            v.wolves.clear();
            s.keepers = new Keeper[0];
            View q = new View();
            q.w = w; q.h = h;
            q.s = Math.min(w / (l[i].w + 0.6f), h / (l[i].h + 0.6f) / View.FLAT);
            q.x = l[i].w / 2f; q.y = l[i].h / 2f;
            for (int k = 0; k < s.flock.length; k++) s.flock[k].step(v.flock.get(k).x, v.flock.get(k).y, 0, 0, 0.016f);
            for (int k = 0; k < s.dogs.length; k++) s.dogs[k].step(v.dogs.get(k).x, v.dogs.get(k).y, 0, 0, 0.016f);
            gl.clear(0, 0, 0);
            b.lamp(w / 2, h / 2, 9999, 0xFFF0D2, 1);
            g.take(l[i]);
            g.band(q, 0, h, l[i].region - 1, l[i].region - 1, 0, 1);
            s.draw(b, q, 0);
            for (float[] f : l[i].wolves) b.piece(art.get("blob"), 40, 0, 0, 40, q.toX(f[0]), q.toY(f[1]), 0xFFFF2020);
            b.flush();
            BufferedImage im = gl.image();
            String who = System.getProperty("who");
            if (who != null) {
                java.awt.Graphics2D p = im.createGraphics();
                World r = new World(l[i], 1);
                Herder me = new Herder(r, r.dogs.get(0), l[i].duel ? 0 : -1, who.equals("good") ? 1 : 0.55f), o = r.rival == null ? null : new Herder(r, r.rival, 1, l[i].rivalSkill);
                while (r.over == 0 && r.time < 90) {
                    me.step(); if (o != null) o.step(); r.step(); r.told = 0;
                    p.setColor(new java.awt.Color(0, 0, 0)); p.fillRect((int) q.toX(r.dogs.get(0).x), (int) q.toY(r.dogs.get(0).y), 2, 2);
                    p.setColor(new java.awt.Color(255, 255, 255));
                    for (Beast z : r.flock) if (z.free()) p.fillRect((int) q.toX(z.x), (int) q.toY(z.y), 1, 1);
                }
                p.setColor(java.awt.Color.RED);
                for (Beast z : r.flock) if (z.free()) p.fillRect((int) q.toX(z.x) - 2, (int) q.toY(z.y) - 2, 5, 5);
                p.drawString((i + 1) + ": " + r.over + " " + (int) r.time, 6, 14);
            }
            out.add(im);
        }
        Tour.sheet(out, 6, a[0]);
    }
}
