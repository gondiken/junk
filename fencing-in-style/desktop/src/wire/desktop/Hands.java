package wire.desktop;

import java.awt.image.BufferedImage;
import java.util.*;
import wire.game.App;
import wire.sim.*;

/** Plays through the touch screen with two thumbs: one drags to step, the other flicks and taps. */
final class Hands {
    final App app; final int W, H; final Random r; final double lag, shake; final String kind; private boolean held; private float hx; private final Deque<double[]> plan = new ArrayDeque<double[]>(); private int saw = -1; private double parryAt = -1, strikeAt = -1, next, feetAt; private int parryLine; private float feet = 0.3f; private boolean fake;
    Hands(App a, int w, int h, String kind, long seed) { app = a; W = w; H = h; this.kind = kind; r = new Random(seed); boolean b = kind.equals("beginner"); lag = b ? 0.40 : 0.28; shake = b ? 0.2 : 0.09; }
    private void at(double t, int k, double x, double y) { plan.add(new double[]{t, k, x, y}); }
    void flick(double dx, double dy, boolean back) { double t = Tour.clock, x = 0.7 * W, y = 0.6 * H, u = H / 384.0; at(t, App.DOWN, x, y); for (int i = 1; i <= 5; i++) at(t + i * 0.0085, App.MOVE, x + dx * u * i * 14, y - dy * u * i * 14); if (back) for (int i = 1; i <= 6; i++) at(t + 0.13 + i * 0.009, App.MOVE, x + dx * u * (70 - i * 12), y - dy * u * 70); at(t + (back ? 0.2 : 0.05), App.UP, x + dx * u * (back ? 0 : 70), y - dy * u * 70); }
    void tap(int line) { if (line == Fencer.LOW) { flick(0.05, -1, false); return; } double t = Tour.clock; at(t, App.DOWN, 0.7 * W, 0.6 * H); at(t + 0.07, App.UP, 0.7 * W, 0.6 * H); }
    void step() {
        while (!plan.isEmpty() && plan.peek()[0] <= Tour.clock + 1e-6) { double[] q = plan.poll(); app.touch((int) q[1], 1, (float) q[2], (float) q[3], q[0]); }
        Duel d = app.duel(); String w = app.where(); double c = Tour.clock; if (d == null || d.phase != Duel.FIGHT) { saw = -1; parryAt = strikeAt = -1; return; }
        Fencer me = d.f[0], it = d.f[1]; float g = d.gap(), reach = me.kit.reach();
        if (it.act != saw) { int old = saw; saw = it.act; if (it.act == Fencer.WIND) { parryLine = it.line; parryAt = c + Math.max(lag, it.wind - 0.10) + shake * (r.nextFloat() - 0.4); if (kind.equals("beginner") && r.nextFloat() < 0.25) parryAt = -1; } else if (old == Fencer.WIND && it.act == Fencer.GUARD && parryAt - c > 0.18) parryAt = -1; else if (it.act == Fencer.RECOVER || it.act == Fencer.PARRY || it.act == Fencer.OPEN) strikeAt = c + lag * 0.7 + shake * r.nextFloat(); }
        if (plan.isEmpty()) {
            if (parryAt >= 0 && c >= parryAt) { parryAt = -1; if (g < it.kit.reach() + 0.3f || it.running) tap(parryLine); }
            else if (me.chance > 0 && me.chance < 0.42) tap(0); else if (strikeAt >= 0 && c >= strikeAt) { strikeAt = -1; if (g < reach && it.exposed()) { flick(1, 0, false); next = c + 0.7; } }
            else if (parryAt < 0 && c > next && g < reach - 0.06f && it.act == Fencer.GUARD) { boolean f = !kind.equals("beginner") && r.nextFloat() < 0.45; flick(1, r.nextFloat() < 0.25 && !kind.equals("beginner") ? -0.9 : 0.1, f); next = c + (f ? 0.36 : 0.8) + 0.6 * r.nextFloat(); }
        }
        if (c > feetAt) { feetAt = c + 0.5 + 0.7 * r.nextFloat(); feet = r.nextFloat() < 0.42 ? -0.25f : 0.05f + 0.25f * r.nextFloat(); }
        float want = it.body() - (it.kit.reach() + feet), need = want - me.x; if (it.act == Fencer.WIND) need = -0.3f; if (!held || hx < 0.05 * W || hx > 0.6 * W) { if (held) app.touch(App.UP, 0, hx, 0.8f * H, c); hx = 0.3f * W; app.touch(App.DOWN, 0, hx, 0.8f * H, c); held = true; } else { float m = Math.max(-1, Math.min(1, need * 3)) * 0.006f * W; hx += m; app.touch(App.MOVE, 0, hx, 0.8f * H, c); }
    }
    /** Hands out w h save kind seed seconds from step cols: plays from the given save and makes a sheet of 12 pictures every step seconds from a moment on; with step 0 only the results are told. */
    public static void main(String[] v) throws Exception {
        int w = Integer.parseInt(v[1]), h = Integer.parseInt(v[2]); Tour.open(v[3], w, h); App a = Tour.app; Hands p = new Hands(a, w, h, v[4], Long.parseLong(v[5])); double end = Double.parseDouble(v[6]), from = Double.parseDouble(v[7]), gap = Double.parseDouble(v[8]); int cols = Integer.parseInt(v[9]), n = 0, fights = 0; List<BufferedImage> all = new ArrayList<BufferedImage>(); Tour.gl.skip = true; double t0 = Tour.clock, shot = from; String was = ""; int won = a.wins();
        while (Tour.clock - t0 < end && a.wins() < 30) {
            String now = a.where(); if (now.startsWith("home") || now.startsWith("rack") || now.startsWith("road")) { Tour.run(0.6); int next = a.wins(); a.fightNext(); fights++; } else if (now.endsWith("over")) { Tour.run(gap > 0 ? 0 : 1.2); if (gap <= 0) { if (a.wins() != won) { System.out.print((a.wins()) + ":" + fights + " "); won = a.wins(); fights = 0; } a.go2(); } }
            p.step(); Duel q = a.duel(); if (from < 0 && shot < 0 && q != null) { boolean hit = from == -1 ? q.phase == Duel.POINT : from == -2 ? q.f[0].sinceClash < 0.03 || q.f[1].sinceClash < 0.03 : from == -3 ? q.phase == Duel.OVER : from == -4 ? q.f[1].act == Fencer.WIND && q.f[1].line == Fencer.LOW : q.f[1].running && q.f[1].act == Fencer.THRUST; if (hit) shot = Tour.clock - t0; } boolean pic = gap > 0 && shot >= 0 && Tour.clock - t0 >= shot && all.size() < 12; Tour.gl.skip = !pic; Tour.step(1 / 60.0); if (pic) { all.add(Tour.gl.image()); shot += gap; }
            if (all.size() == 12) break;
        }
        System.out.println(a.where() + " wins " + a.wins() + " after " + Math.round(Tour.clock - t0) + " s");
        if (!all.isEmpty()) { int r = (all.size() + cols - 1) / cols; BufferedImage o = new BufferedImage(cols * w, r * h, BufferedImage.TYPE_INT_RGB); for (int j = 0; j < all.size(); j++) o.getGraphics().drawImage(all.get(j), j % cols * w, j / cols * h, null); javax.imageio.ImageIO.write(o, "png", new java.io.File(v[0])); }
    }
}
