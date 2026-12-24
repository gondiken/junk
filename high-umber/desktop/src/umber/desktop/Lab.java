package umber.desktop;

import umber.sim.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** Stick-figure films of the climber, to judge the movement before any paint. */
public final class Lab {
    static void draw(Graphics2D g, Route r, Climber c, int w, int h, float camY) {
        float k = w / 2.8f;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xd8c8a8)); g.fillRect(0, 0, w, h);
        AffineTransform t = g.getTransform();
        g.translate(w / 2.0, h * 0.55); g.scale(k, -k); g.translate(-r.middle(camY), -camY);
        for (Hold q : r.holds) {
            if (Math.abs(q.y - camY) > 3) continue;
            g.setColor(new Color[]{Color.WHITE, Color.YELLOW, Color.ORANGE, Color.PINK, Color.GRAY, Color.GREEN, Color.WHITE, Color.WHITE}[q.type]);
            g.setStroke(new BasicStroke(0.035f));
            if (q.type == Hold.ROOT) g.draw(new Line2D.Float(q.px, q.py, q.x, q.y));
            float ex = Math.max(0.03f, q.wide);
            if (q.type == Hold.SIDE) g.draw(new Line2D.Float(q.x - q.ny * 0.07f, q.y + q.nx * 0.07f, q.x + q.ny * 0.07f, q.y - q.nx * 0.07f));
            else g.draw(new Line2D.Float(q.x - ex, q.y, q.x + ex, q.y));
        }
        g.setStroke(new BasicStroke(0.05f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Climber.Limb l : c.limbs) {
            float rx = l.rootX(), ry = l.rootY(), dx = l.x - rx, dy = l.y - ry, d = (float) Math.sqrt(dx * dx + dy * dy), a = l.foot ? 0.47f : 0.35f;
            float bend = (float) Math.sqrt(Math.max(0, a * a - d * d / 4)) * 0.7f, s = l.index % 2 == 0 ? -1 : 1;
            float nx = -dy / d, ny = dx / d; if (nx * s < 0) { nx = -nx; ny = -ny; }
            g.setColor(l.slipping > 0.05f ? Color.RED : l.index % 2 == 0 ? new Color(0x204080) : new Color(0x205030));
            Path2D.Float p = new Path2D.Float(); p.moveTo(rx, ry); p.lineTo(rx + dx / 2 + nx * bend, ry + dy / 2 + ny * bend); p.lineTo(l.x, l.y); g.draw(p);
            if (l.on()) { g.setColor(Color.RED); g.setStroke(new BasicStroke(0.015f)); g.draw(new Line2D.Float(l.x, l.y, l.x + l.fx * 0.4f, l.y + l.fy * 0.4f)); g.setStroke(new BasicStroke(0.05f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); }
        }
        g.setColor(Color.BLACK);
        double s = Math.sin(c.turn), o = Math.cos(c.turn);
        g.draw(new Line2D.Double(c.cx + 0.13 * s, c.cy - 0.13 * o, c.cx - 0.33 * s, c.cy + 0.33 * o));
        g.fill(new Ellipse2D.Double(c.cx - 0.5 * s - 0.1, c.cy + 0.5 * o - 0.1, 0.2, 0.22));
        if (c.roped) { g.setStroke(new BasicStroke(0.01f)); g.draw(new Line2D.Float(c.cx, c.cy - 0.05f, c.ringX, c.ringY)); }
        g.setTransform(t);
    }

    /** Plays planned moves through the live climber. Returns how many worked. */
    static int play(Route r, Maker.Way w, List<BufferedImage> film, float every) { return play(r, r.start(), w, film, every, true) ? 1 : 0; }

    /** Whether play stops to rest, and the most spent an arm was in it. */
    static final ThreadLocal<Boolean> NONSTOP = new ThreadLocal<Boolean>();
    static final ThreadLocal<Float> BURNT = new ThreadLocal<Float>();

    /** Where in the rhythm of the wind play starts. */
    static final ThreadLocal<Float> PHASE = new ThreadLocal<Float>();

    /** Whether the climber stands or hangs on something that will not bear it for long. */
    static boolean crusty(Climber c) {
        for (Climber.Limb l : c.limbs) if (l.on() && l.hold.trait == Hold.CRUST) return true;
        return false;
    }

    static float spent(Climber c) { return Math.max(c.limbs[0].tired, c.limbs[1].tired); }

    static boolean play(Route r, Hold[] st, Maker.Way w, List<BufferedImage> film, float every, boolean tell) {
        Climber c = new Climber();
        final int[] slips = {0, 0};
        c.listener = new Climber.Listener() {
            public void grabbed(Climber.Limb l, float s) { }
            public void slipped(Climber.Limb l) { slips[l.foot ? 1 : 0]++; }
            public void caught(float s) { }
            public void leapt() { }
            public void crumbled(Hold h) { }
        };
        for (Hold h : r.holds) h.renew();
        c.gusts = r.wind;
        c.windTime = r.wind > 0 ? PHASE.get() == null ? 0 : PHASE.get() : 0;
        c.place(st, st[0].x + 0.2f, st[0].y - 0.75f);
        float t = 0, next = 0, cam = c.cy;
        int ok = 0;
        for (Maker.Spot m : w.moves) {
            Climber.Limb l = c.limbs[m.limb];
            Hold h = m.on[m.limb];
            // Arms that burn get a rest first, when the stance gives one.
            if (NONSTOP.get() == null && spent(c) > 0.55f && !crusty(c)) for (int i = 0; i < 360 && spent(c) > 0.3f; i++) c.step(1 / 60f, r.holds);
            BURNT.set(Math.max(BURNT.get() == null ? 0 : BURNT.get(), spent(c)));
            c.drag(l);
            float sx = l.x, sy = l.y;
            for (int i = 0; i < 130; i++) {
                if (i <= 27) { float u = i / 27f; u = u * u * (3 - 2 * u); l.wantX = sx + (h.at(c.cx) - sx) * u; l.wantY = sy + (h.y - sy) * u; }
                if (i == 32) c.release(l, h);
                if (i > 32 && l.on() && i > 45) break;
                c.step(1 / 60f, r.holds);
                t += 1 / 60f;
                cam += (c.cy - cam) * 0.06f;
                if (film != null && t >= next) {
                    next += every;
                    BufferedImage im = new BufferedImage(270, 480, BufferedImage.TYPE_INT_RGB);
                    draw(im.createGraphics(), r, c, 270, 480, cam);
                    film.add(im);
                }
            }
            if (l.on() && l.hold == h) ok++;
            else { if (tell) System.out.println("  move " + ok + " failed: limb " + m.limb + " to type " + h.type + " leap " + m.leap + String.format(" body %.2f,%.2f hold %.2f,%.2f", c.cx, c.cy, h.x, h.y)); break; }
        }
        if (tell) System.out.printf("  played %d of %d moves in %.0f s, slips hands %d feet %d%n", ok, w.moves.size(), t, slips[0], slips[1]);
        return ok == w.moves.size() && slips[0] == 0;
    }

    static void sheet(List<BufferedImage> f, int cols, String out) throws Exception {
        int w = f.get(0).getWidth(), h = f.get(0).getHeight(), rows = (f.size() + cols - 1) / cols;
        BufferedImage all = new BufferedImage(w * cols, h * rows, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < f.size(); i++) all.getRaster().setRect(i % cols * w, i / cols * h, f.get(i).getRaster());
        javax.imageio.ImageIO.write(all, "png", new java.io.File(out));
    }

    /** Leaps to holds all over the place, from a good stance. */
    static void leaps() throws Exception {
        List<BufferedImage> film = new ArrayList<BufferedImage>();
        int tried = 0, made = 0;
        for (float dx = -0.7f; dx < 0.75f; dx += 0.2f) for (float dy = 0.9f; dy < 1.7f; dy += 0.1f) {
            Route r = Route.read(Maker.draw(new Maker.Plan(1)).write());
            r.holds.clear();
            Hold[] s = r.start(); r.holds.addAll(Arrays.asList(s));
            Hold t = new Hold(Hold.JUG, dx, 1.75f + dy, 0, 1, 0.1f, 9); r.holds.add(t);
            Climber c = new Climber(); c.place(s, 0, 1);
            for (int i = 0; i < 60; i++) c.step(1 / 60f, r.holds);
            Climber.Limb l = c.limbs[dx < 0 ? 0 : 1]; c.drag(l);
            l.wantX = t.x; l.wantY = t.y; c.crouch = 1;
            for (int i = 0; i < 30; i++) c.step(1 / 60f, r.holds);
            if (c.reaches(l, t) || !c.leapable(l, t)) continue;
            tried++; c.release(l, t);
            boolean on = false, keep = Math.abs(dx - 0.3f) < 0.01f && Math.abs(dy - 1.4f) < 0.01f;
            for (int i = 0; i < 180; i++) { c.step(1 / 60f, r.holds); if (keep && i % 5 == 0 && film.size() < 30) { BufferedImage im = new BufferedImage(200, 360, 1); draw(im.createGraphics(), r, c, 200, 360, 1.6f); film.add(im); } }
            on = l.on() && l.hold == t; if (on) made++; else System.out.printf("  leap %.1f %.1f missed%n", dx, dy);
        }
        System.out.println("leaps made " + made + " of " + tried);
        if (!film.isEmpty()) sheet(film, 15, "/tmp/leap.png");
    }

    public static void main(String[] a) throws Exception {
        leaps();
        for (int seed = 1; seed <= 6; seed++) {
            Maker.Plan p = new Maker.Plan(seed);
            if (seed > 2) { p.edges = 0.4f; p.sides = 0.15f; p.gap = 0.46f; p.feet = 0.8f; }
            if (seed > 4) { p.roots = 1; p.leaps = 1; p.height = 12; }
            Route r = Route.read(Maker.draw(p).write());
            long t = System.nanoTime();
            Maker.Way w = Maker.find(r, r.start(), 3000);
            System.out.printf("seed %d: done %b looked %d moves %d best %.1f of %.1f, %.1f s%n", seed, w.done, w.looked, w.moves.size(), w.best, r.height, (System.nanoTime() - t) / 1e9);
            List<BufferedImage> film = seed == 3 || seed == 5 ? new ArrayList<BufferedImage>() : null;
            play(r, w, film, 0.45f);
            if (film != null) sheet(film.subList(0, Math.min(40, film.size())), 10, "/tmp/lab" + seed + ".png");
        }
    }
}
