package ashore.game;

import ashore.gfx.*;
import ashore.sim.*;
import java.util.*;

/** Looks for two surfaces lying in exactly the same place in different colours: they would flicker. Flush */
public final class Flush {
    public static void main(String[] a) {
        for (int n = 0; n < 54; n++) {
            Level l = Levels.make(n); Map<Long, Integer> at = new HashMap<Long, Integer>(); Map<String, Integer> bad = new TreeMap<String, Integer>(); Map<String, String> where = new HashMap<String, String>();
            for (Body b : new Props().still(l)) { int k = STRIDE; for (int t = 0; t + 2 < b.nTris * 3; t += 3) { float[][] p = new float[3][]; int slot = 0; for (int i = 0; i < 3; i++) { int v = (b.tris[t + i] & 0xffff) * k; p[i] = new float[]{b.verts[v], b.verts[v + 1], b.verts[v + 2]}; slot = (int) b.verts[v + 6]; }
                float ux = p[1][0] - p[0][0], uy = p[1][1] - p[0][1], uz = p[1][2] - p[0][2], vx = p[2][0] - p[0][0], vy = p[2][1] - p[0][1], vz = p[2][2] - p[0][2], nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, len = V.len(nx, ny, nz); if (len < .02f) continue; nx /= len; ny /= len; nz /= len; int axis = ny > .999f ? 1 : nz < -.999f ? 2 : nx > .999f ? 0 : nx < -.999f ? 3 : -1; if (axis < 0) continue; int side = axis; axis %= 3; int e = (axis + 1) % 3, f = (axis + 2) % 3;
                float e0 = Math.min(p[0][e], Math.min(p[1][e], p[2][e])), e1 = Math.max(p[0][e], Math.max(p[1][e], p[2][e])), f0 = Math.min(p[0][f], Math.min(p[1][f], p[2][f])), f1 = Math.max(p[0][f], Math.max(p[1][f], p[2][f]));
                for (int i = (int) Math.ceil(e0 / .2f); i * .2f < e1; i++) for (int j = (int) Math.ceil(f0 / .2f); j * .2f < f1; j++) { float x = i * .2f + .013f, y = j * .2f + .017f; if (!in(p, e, f, x, y)) continue; long key = ((long) Math.round(p[0][axis] * 250) + 100000) * 4 + side; key = (key * 4096 + i + 2048) * 65536 + j + 2048; Integer old = at.put(key, slot); if (old != null && old != slot) { String s = Math.min(old, slot) + "/" + Math.max(old, slot) + " side " + side; Integer c = bad.get(s); bad.put(s, c == null ? 1 : c + 1); if (c == null) where.put(s, String.format("%.1f %.1f %.1f", p[0][0], p[0][1], p[0][2])); } } } }
            StringBuilder o = new StringBuilder(); for (Map.Entry<String, Integer> q : bad.entrySet()) if (q.getValue() > 9) o.append("  ").append(q.getKey()).append(" x").append(q.getValue()).append(" at ").append(where.get(q.getKey())); if (o.length() > 0) System.out.println(n + o.toString());
        }
    }
    private static final int STRIDE = 7;
    private static boolean in(float[][] p, int e, int f, float x, float y) { boolean pos = false, neg = false; for (int i = 0; i < 3; i++) { float[] a = p[i], b = p[(i + 1) % 3]; float c = (b[e] - a[e]) * (y - a[f]) - (b[f] - a[f]) * (x - a[e]); if (c > 0) pos = true; else neg = true; } return !(pos && neg); }
}
