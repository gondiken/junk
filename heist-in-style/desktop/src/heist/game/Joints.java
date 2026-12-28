package heist.game;

import heist.gfx.*;
import heist.sim.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Holds every arm and leg, in every frame of films and guards' rounds, against what real people were seen to do in 1,242 recordings that the
 * game itself does not use (first-post/desktop/people/limbs.bin, how it was made is told in first-post/art/motion/people.py).
 * Joints from to; endless jobs are -1, -2 and so on. Needs first-post beside this folder.
 */
public final class Joints {
    /** Further than FAR is as odd as one attitude in a hundred, ODD as one in a thousand. */ static final float FAR = .36f, ODD = .60f;
    private static final int D = 9; private final float[][] tree = new float[2][]; private final int[][] cut = new int[2][]; private final float[] q = new float[D];
    Joints() throws IOException { DataInputStream in = new DataInputStream(new BufferedInputStream(java.nio.file.Files.newInputStream(Paths.get("../first-post/desktop/people/limbs.bin")))); for (int k = 0; k < 2; k++) { int n = in.readInt(); byte[] b = new byte[n * D]; in.readFully(b); float[] v = new float[n * D]; for (int i = 0; i < v.length; i++) v[i] = b[i] / 120f; tree[k] = v; cut[k] = new int[n]; build(k, 0, n); } in.close(); }

    private void swap(float[] v, int a, int b) { if (a != b) for (int c = 0; c < D; c++) { float t = v[a * D + c]; v[a * D + c] = v[b * D + c]; v[b * D + c] = t; } }

    /** A tree in place: the middle one of a stretch parts the rest along the way they differ most. */
    private void build(int k, int lo, int hi) {
        if (hi - lo < 2) return;
        float[] v = tree[k];
        int c = 0;
        float most = -1;
        for (int d = 0; d < D; d++) { float a = 9, b = -9; for (int i = lo; i < hi; i++) { a = Math.min(a, v[i * D + d]); b = Math.max(b, v[i * D + d]); } if (b - a > most) { most = b - a; c = d; } }
        int m = (lo + hi) / 2, l = lo, h = hi - 1;
        while (l < h) {
            float p = v[(l + h) / 2 * D + c];
            int i = l, j = h;
            while (i <= j) { while (v[i * D + c] < p) i++; while (v[j * D + c] > p) j--; if (i <= j) swap(v, i++, j--); }
            if (m <= j) h = j; else if (m >= i) l = i; else break;
        }
        cut[k][m] = c;
        build(k, lo, m); build(k, m + 1, hi);
    }

    private float near(int k, int lo, int hi, float best) {
        if (lo >= hi) return best;
        int m = (lo + hi) / 2;
        float[] v = tree[k];
        float s = 0;
        for (int c = 0; c < D && s < best; c++) { float e = v[m * D + c] - q[c]; s += e * e; }
        best = Math.min(best, s);
        if (hi - lo < 2) return best;
        float e = q[cut[k][m]] - v[m * D + cut[k][m]];
        best = e < 0 ? near(k, lo, m, best) : near(k, m + 1, hi, best);
        return e * e < best ? e < 0 ? near(k, m + 1, hi, best) : near(k, lo, m, best) : best;
    }


    /** The recordings look along minus z, we along plus z. */
    float far(Rig r, boolean leg, int side) {
        int up = leg ? side == 0 ? People.THIGH_L : People.THIGH_R : side == 0 ? People.ARM_L : People.ARM_R, t = (leg ? 0 : People.CHEST) * 12; float[] m = r.bones, j = r.at; float d = side == 0 ? 1 : -1;
        for (int h = 0; h < 2; h++) { float x = j[(up + h + 1) * 3] - j[(up + h) * 3], y = j[(up + h + 1) * 3 + 1] - j[(up + h) * 3 + 1], z = j[(up + h + 1) * 3 + 2] - j[(up + h) * 3 + 2], l = V.len(x, y, z); for (int c = 0; c < 3; c++) q[h * 3 + c] = (m[t + c] * x + m[t + 4 + c] * y + m[t + 8 + c] * z) / l * (c == 0 ? d : c == 2 ? -1 : 1); }
        float x = q[1] * q[5] - q[2] * q[4], y = q[2] * q[3] - q[0] * q[5], z = q[0] * q[4] - q[1] * q[3], l = V.len(x, y, z) + 1e-6f, w = Math.min(1, l * 1.4f) * .8f / l; q[6] = x * w; q[7] = y * w; q[8] = z * w; int kind = leg ? 0 : 1; return (float) Math.sqrt(near(kind, 0, cut[kind].length, 9));
    }

    public static void main(String[] a) throws Exception {
        final Joints me = new Joints(); final Map<String, float[]> seen = new TreeMap<String, float[]>();
        final Robot r = new Robot(new heist.desktop.DesktopGl(1080, 2160), heist.desktop.Desk.FILES, null);
        r.each = new Runnable() { public void run() { if (r.a.play == null) return; Cast c = r.a.play.sc.cast; look(c.thief); look(c.guard); } void look(Actor[] l) { for (Actor o : l) if (o != null && o.key().length() > 0) for (int k = 0; k < 4; k++) { float f = me.far(o.rig, k > 1, k % 2); String s = o.key() + (k > 1 ? " leg" : " arm"); float[] v = seen.get(s); if (v == null) seen.put(s, v = new float[4]); v[0]++; if (f > FAR) v[1]++; if (f > ODD) v[2]++; v[3] = Math.max(v[3], f); } } };
        for (int n = Integer.parseInt(a[0]); n < Integer.parseInt(a[1]); n++) r.ideas(n);
        for (Map.Entry<String, float[]> e : seen.entrySet()) { float[] v = e.getValue(); System.out.println(String.format("%-16s %7d  far %5.1f%%  odd %5.1f%%  most %.2f", e.getKey(), (int) v[0], 100 * v[1] / v[0], 100 * v[2] / v[0], v[3])); }
    }
}
