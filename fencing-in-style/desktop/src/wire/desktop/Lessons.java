package wire.desktop;

import java.awt.image.BufferedImage;
import java.util.*;
import wire.game.App;
import wire.sim.*;

/**
 * Pupils in the coach's lessons, through the touch screen. "idea" does what the lesson is about with slow hands (0.45 s to notice anything), "flick" only
 * lunges and "tap" only parries and strikes back. The idea must pass each lesson; flicking alone must pass none (the lesson gives up after 75 s), but for the corner, where walking forward is the idea.
 * Lessons [pupil] runs one or all. Lessons [picture lesson gap]: with a name for a picture, draws 24 moments of one lesson that lie gap seconds apart.
 */
final class Lessons {
    private static int W = 640, H = 288; private static final double LAG = 0.45; private static final String[] NAME = {"miss", "fake", "corner", "low", "parry", "when"};
    private static void flick(double dx, double dy, boolean back) {
        double x = 0.5 * W, y = 0.6 * H, u = H / 384.0; App a = Tour.app; a.touch(App.DOWN, 1, (float) x, (float) y, Tour.clock); for (int i = 1; i <= 5; i++) { go(1 / 120.0); a.touch(App.MOVE, 1, (float) (x + dx * u * i * 14), (float) (y + dy * u * i * 14), Tour.clock); }
        if (back) { go(0.10); for (int i = 1; i <= 6; i++) { go(1 / 120.0); a.touch(App.MOVE, 1, (float) (x + dx * u * (70 - i * 12)), (float) y, Tour.clock); } } go(1 / 120.0); a.touch(App.UP, 1, (float) (x + dx * u * (back ? 0 : 70)), (float) (y + dy * u * 70), Tour.clock);
    }
    private static void tap() { Tour.app.touch(App.DOWN, 1, 0.5f * W, 0.6f * H, Tour.clock); go(0.06); Tour.app.touch(App.UP, 1, 0.5f * W, 0.6f * H, Tour.clock); }
    private static double gap, shot; private static final List<BufferedImage> all = new ArrayList<BufferedImage>();
    private static void go(double s) { double end = Tour.clock + s - 1e-6; while (Tour.clock < end) { boolean pic = gap > 0 && Tour.clock >= shot && all.size() < 24; Tour.gl.skip = !pic; Tour.step(1 / 120.0); if (pic) { all.add(Tour.gl.image()); shot += gap; } } }
    /** A slow drag that lasts a while: feet. */
    private static void walk(double by) { App a = Tour.app; float x = (by > 0 ? 0.25f : 0.7f) * W; a.touch(App.DOWN, 1, x, 0.6f * H, Tour.clock); for (int i = 1; i <= 20; i++) { go(1 / 60.0); a.touch(App.MOVE, 1, (float) (x + by * W * i / 20), 0.6f * H, Tour.clock); } go(0.02); a.touch(App.UP, 1, (float) (x + by * W), 0.6f * H, Tour.clock); }

    private static double play(int kind, String how) {
        Tour.open("seen=1;won=12;taught=7;offered=63", W, H); Tour.gl.skip = true; Tour.app.lesson(kind); double t0 = Tour.clock; shot = t0 + 0.6; int saw = -1; double since = 0;
        while (Tour.clock - t0 < 90) {
            go(1 / 60.0); Duel d = Tour.app.duel(); if (d.phase == Duel.OVER) { if (gap > 0) go(gap * 4); int got = Integer.parseInt(Tour.app.where().replaceAll(".*lesson \\d (\\d).*", "$1")); return got >= (kind == 2 ? 2 : kind == 5 ? 4 : 3) ? Tour.clock - t0 : -1; } if (d.phase != Duel.FIGHT) { saw = -1; continue; } Fencer me = d.f[0], it = d.f[1]; if (it.act != saw) { saw = it.act; since = Tour.clock; } boolean seen = Tour.clock - since > LAG; float g = d.gap(), reach = me.kit.reach();
            if (how.equals("flick")) { if (g < reach - 0.05f) { flick(1, 0, false); go(0.3); } else walk(0.12); continue; }
            if (how.equals("tap")) { if (it.act == Fencer.WIND && seen) tap(); if (me.chance > 0) { go(0.2); flick(1, 0, false); } continue; }
            if (me.act != Fencer.GUARD) continue;
            // Steps back from far away and parries from close by, told apart by the distance alone.
            if (kind == 5) { boolean close = g < it.kit.reach() - 0.40f; if (me.chance > 0 || it.act == Fencer.OPEN) { go(0.3); flick(1, 0, false); } else if (it.act == Fencer.WIND && seen) { if (close) tap(); else if (me.v > -0.3f) walk(-0.2); } else if (it.act == Fencer.RECOVER && it.exposed() && seen && g < reach) flick(1, 0, false); else if (it.act == Fencer.GUARD && me.x < -1.2f) walk(0.08); }
            else if (kind == 0) { if (it.act == Fencer.WIND && seen && me.v > -0.3f) walk(-0.2); else if (it.exposed() && seen && g < reach) flick(1, 0, false); else if (it.act == Fencer.GUARD && g > it.kit.reach() && me.x < 0) walk(0.08); }
            else if (kind == 1) { if (g > reach - 0.1f) walk(0.12); else { flick(1, 0, true); double w = Tour.clock; while (!it.exposed() && Tour.clock - w < 1.5) go(1 / 60.0); go(0.2); if (it.exposed()) flick(1, 0, false); go(0.9); } }
            else if (kind == 2) { if (d.right - it.x < 0.25f && g < reach - 0.1f) { go(0.3); flick(1, 0, false); } else walk(0.15); }
            else { if (me.chance > 0 || it.act == Fencer.OPEN) { go(0.3); flick(1, 0, false); } else if (it.act == Fencer.WIND && seen) { if (kind == 3) flick(0.05, 1, false); else tap(); } }
        }
        return -1;
    }
    public static void main(String[] v) throws Exception {
        final String only = v.length == 1 ? v[0] : null; if (v.length > 3) { W = 1600; H = 720; } if (v.length > 2) { gap = Double.parseDouble(v[2]); int k = Integer.parseInt(v[1]); System.out.println(NAME[k] + " " + play(k, "idea")); int c = 3, r = (all.size() + c - 1) / c; BufferedImage o = new BufferedImage(c * W, r * H, BufferedImage.TYPE_INT_RGB); for (int j = 0; j < all.size(); j++) o.getGraphics().drawImage(all.get(j), j % c * W, j / c * H, null); javax.imageio.ImageIO.write(o, "png", new java.io.File(v[0])); return; }
        boolean fine = true; for (String how : new String[]{"idea", "flick", "tap"}) if (only == null || only.equals(how)) for (int k = 0; k < 6; k++) { double t = play(k, how); boolean ok = how.equals("idea") ? t > 0 : how.equals("flick") ? t < 0 || k == 2 : t < 0 || k == 3 || k == 4; fine &= ok; System.out.printf("%-6s %-7s %s%s%n", how, NAME[k], t < 0 ? "not learnt" : Math.round(t) + " s", ok ? "" : "   WRONG"); }
        if (!fine) System.exit(1);
    }
}
