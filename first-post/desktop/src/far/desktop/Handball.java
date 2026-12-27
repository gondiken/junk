package far.desktop;

import far.gfx.*;
import far.sim.*;
import java.util.*;

/**
 * Whether the ball ever lies in somebody's arm or sinks into their trunk, measured on the bones as they are drawn, for everybody but the
 * keepers. A brush in passing happens in the real game too, so a few frames in a hundred thousand are let through. Usage: Handball part of.
 */
final class Handball {
    public static void main(String[] a) throws Exception {
        List<Move> all = Bones.moves();
        int part = Integer.parseInt(a[0]), of = Integer.parseInt(a[1]), arms = 0, trunks = 0, told = 0;
        long frames = 0;
        for (int n = part; n < all.size() * 2; n += of) {
            Reel r = Skins.film(all, n);
            int w = r.who.length;
            Body[] shape = new Body[w]; float[] tall = new float[w], fall = new float[w]; Motion[] o = new Motion[w]; float[][] b = new float[w][]; int[] ill = new int[w];
            for (int k = 0; k < w; k++) { shape[k] = Body.of(k % 2 == 1); tall[k] = 1; o[k] = new Motion(shape[k], 1, k); b[k] = o[k].out; }
            Flesh f = new Flesh(shape, tall);
            for (int i = 0; i < r.n; i++) {
                for (int k = 0; k < w; k++) { Skins.step(o[k], r, k, i); fall[k] = o[k].fall; }
                f.step(b, fall);
                f.carry(r, i, b);
                for (int k = 0; k < w; k++) {
                    if (r.field.men[k].keeper) continue;
                    frames++;
                    boolean arm = false;
                    for (int s = 0; s < 2; s++) arm |= apart(shape[k], b[k], Body.FARM + s * Body.LEFT, Body.HAND + s * Body.LEFT, r, i) < 0.15;
                    boolean trunk = apart(shape[k], b[k], Body.PELVIS, Body.NECK, r, i) < 0.17;
                    if (arm) arms++;
                    if (trunk) trunks++;
                    if ((arm || trunk) && ill[k] <= i) { ill[k] = i + 30; if (told++ < 6) System.out.println((arm ? "arm" : "trunk") + " of man " + k + " in attack " + n + " step " + i); }
                }
            }
            f.free();
        }
        boolean good = (arms + trunks) * 1e5 / frames < 8;
        System.out.println(frames + " frames, ball in an arm " + arms + ", in a trunk " + trunks);
        System.out.println(good ? "handball: OK" : "handball: too often");
        if (!good) System.exit(1);
    }

    /** From the ball to the line between two joints. */
    private static double apart(Body shape, float[] m, int from, int to, Reel r, int i) {
        float[] a = joint(shape, m, from), b = joint(shape, m, to);
        double on = 0, l = 0, d = 0;
        for (int c = 0; c < 3; c++) { on += (r.ball(i, c) - a[c]) * (b[c] - a[c]); l += (b[c] - a[c]) * (b[c] - a[c]); }
        on = Math.max(0, Math.min(1, on / l));
        for (int c = 0; c < 3; c++) { double e = r.ball(i, c) - a[c] - on * (b[c] - a[c]); d += e * e; }
        return Math.sqrt(d);
    }

    private static float[] joint(Body shape, float[] m, int j) {
        float[] q = shape.joint(j), o = new float[3];
        for (int y = 0; y < 3; y++) o[y] = m[j * 12 + y * 4] * q[0] + m[j * 12 + y * 4 + 1] * q[1] + m[j * 12 + y * 4 + 2] * q[2] + m[j * 12 + y * 4 + 3];
        return o;
    }
}
