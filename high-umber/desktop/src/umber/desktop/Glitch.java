package umber.desktop;

import java.awt.image.BufferedImage;
import java.util.*;
import umber.game.*;

/**
 * Looks for things that jump, blink or pop. While a shaky finger climbs, every frame is moved to where the view is in the next one and
 * compared with it; whatever else changes far from the climber is a fault. Glitch place climb frames [out.png]: writes the worst pair.
 * With -Dlook two fingers pinch and push the view about instead.
 */
public final class Glitch {
    static final int W = 270, H = 585, B = 9;

    public static void main(String[] a) throws Exception {
        final int place = Integer.parseInt(a[0]), climb = Integer.parseInt(a[1]), most = Integer.parseInt(a[2]);
        final Tour o = new Tour(W, H, null);
        final BufferedImage[] last = new BufferedImage[1], worst = new BufferedImage[2];
        final float[] was = new float[3], sum = new float[4];
        final int[] n = new int[2];
        Runnable watch = new Runnable() { public void run() {
            if (!Hand.climbing(o.app)) { last[0] = null; return; }
            float[] v = Hand.view(o.app);
            n[0]++;
            if (System.getProperty("body") != null) { body(o, n[0]); return; }
            BufferedImage now = o.gl.image();
            if (last[0] != null && n[0] > 100 && Hand.topped(o.app) < 0) {
                int bad = compare(last[0], was, now, v, Hand.climber(o.app).cx, Hand.climber(o.app).cy, Hand.route(o.app));
                sum[0] += bad;
                if (bad > 3) { n[1]++; if (System.getProperty("tell") != null) System.out.println("  frame " + n[0] + ": " + bad + " blocks"); }
                if (bad > sum[1]) { sum[1] = bad; worst[0] = last[0]; worst[1] = now; }
            }
            last[0] = now;
            System.arraycopy(v, 0, was, 0, 3);
        } };
        Finger.watch = watch;
        Finger.most = most;
        if (System.getProperty("look") != null) {
            Hand.begin(o.app, place, climb);
            for (int i = 0; i < 160; i++) { o.app.frame(1 / 60f); watch.run(); }
            Random r = new Random(3);
            for (int g = 0; n[0] < most; g++) {
                // Apart, together, up, down, sideways: quickly, as people do.
                float x = W * 0.5f, y = H * 0.5f, wide0 = W * (g % 2 == 0 ? 0.12f : 0.42f), wide1 = W * (g % 2 == 0 ? 0.42f : 0.12f), dx = (r.nextFloat() - 0.5f) * W * 0.8f, dy = (r.nextFloat() - 0.2f) * H * 0.5f;
                for (int i = 0; i <= 18; i++) {
                    float t = i / 18f, d = wide0 + (wide1 - wide0) * t;
                    for (int k = 0; k < 2; k++) o.app.touch(i == 0 ? App.DOWN : i == 18 ? App.UP : App.MOVE, k, x + dx * t + (k == 0 ? -d : d), y + dy * t);
                    o.app.frame(1 / 60f);
                    watch.run();
                }
                for (int i = 0; i < 25; i++) { o.app.frame(1 / 60f); watch.run(); }
            }
        } else Finger.climb(o, place, climb, 100 + place * 6 + climb, 0.1f, null, 0, 1, 0);
        System.out.printf("%d.%d: %d frames, %d with a jump, %.0f blocks at worst%n", place, climb, n[0], n[1], sum[1]);
        if (a.length > 3 && worst[0] != null) Tour.sheet(Arrays.asList(worst), 2, a[3]);
    }

    private static float[] old;
    private static float bx, by;

    /** With -Dbody: how far knees, elbows, hands and feet go in one frame, against the body. */
    private static void body(Tour o, int n) {
        float[] j = umber.gfx.Joints.of(Hand.figure(o.app));
        umber.sim.Climber c = Hand.climber(o.app);
        if (old != null && n > 60) for (int i = 0; i < 8; i++) {
            float dx = j[2 * i] - old[2 * i] - (c.cx - bx), dy = j[2 * i + 1] - old[2 * i + 1] - (c.cy - by), d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d > 0.13f) System.out.printf("  frame %d: %s %d goes %.2f m, state %d%s%n", n, i < 4 ? "bend" : "end", i % 4, d, c.limbs[i % 4].state, c.hanging ? ", on the rope" : "");
        }
        old = j; bx = c.cx; by = c.cy;
    }

    /** How many blocks differ between a frame, moved to the next view, and the next frame. */
    static int compare(BufferedImage p, float[] pv, BufferedImage q, float[] qv, float cx, float cy, umber.sim.Route r) {
        int[] a = p.getRGB(0, 0, W, H, null, 0, W), b = q.getRGB(0, 0, W, H, null, 0, W);
        int bad = 0;
        float s = W / 2f, tall = H / (float) W;
        // The sky and the grass move by themselves: only the rock counts.
        for (int j = B; j + 2 * B <= H; j += B) for (int i = B; i + 2 * B <= W; i += B) {
            float[] d = new float[3];
            boolean in = true;
            for (int y = j; y < j + B && in; y += 2) for (int x = i; x < i + B; x += 2) {
                float wx = qv[0] + (x + 0.5f - s) / s * qv[2], wy = qv[1] + (H / 2f - y - 0.5f) / s * qv[2];
                float ox = (wx - pv[0]) / pv[2] * s + s - 0.5f, oy = H / 2f - (wy - pv[1]) / pv[2] * s - 0.5f;
                int x0 = (int) Math.floor(ox), y0 = (int) Math.floor(oy);
                if (x0 < 0 || y0 < 0 || x0 + 1 >= W || y0 + 1 >= H || wy > r.height - 0.3f || wy < 0.4f || wx < r.left(wy) + 0.25f || wx > r.right(wy) - 0.25f || Math.abs(wx - cx) < 1.1f && Math.abs(wy - cy) < 1.5f) { in = false; break; }
                float u = ox - x0, v = oy - y0;
                for (int k = 0; k < 3; k++) {
                    int f = 8 * k;
                    float old = ((a[y0 * W + x0] >> f & 255) * (1 - u) + (a[y0 * W + x0 + 1] >> f & 255) * u) * (1 - v)
                        + ((a[y0 * W + W + x0] >> f & 255) * (1 - u) + (a[y0 * W + W + x0 + 1] >> f & 255) * u) * v;
                    d[k] += old - (b[y * W + x] >> f & 255);
                }
            }
            if (in && Math.abs(d[0]) + Math.abs(d[1]) + Math.abs(d[2]) > 25 * 36) bad++;
        }
        return bad;
    }
}
