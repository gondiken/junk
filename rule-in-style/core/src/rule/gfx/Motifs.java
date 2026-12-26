package rule.gfx;

import java.util.HashMap;

/** The pictures from assets/motifs.png, ready to be tied into a cloth. */
public final class Motifs {
    private final int[] a;
    private final int w;
    private final HashMap<String, int[]> at = new HashMap<String, int[]>();

    public Motifs(byte[] rgba, int w, int h, String index) {
        this.w = w;
        a = new int[w * h];
        for (int i = 0; i < a.length; i++) a[i] = (rgba[i * 4 + 3] & 255) < 128 ? 0 : 0xFF000000 | (rgba[i * 4] & 255) << 16 | (rgba[i * 4 + 1] & 255) << 8 | rgba[i * 4 + 2] & 255;
        for (String l : index.split("\n")) {
            String[] p = l.trim().split(" ");
            if (p.length == 5) at.put(p[0], new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4])});
        }
    }

    public int[] size(String n) { int[] r = at.get(n); if (r == null) throw new RuntimeException("No picture " + n); return r; }

    /** Options for drawing. */
    public boolean flip;
    /** How much of the picture is woven, 1 for all of it; what is missing shows as bare threads if holes is set. */
    public float woven = 1;
    public boolean holes, flat;
    /** Mixes every colour towards this one. */
    public int wash;
    public float washed;
    /** Every knot in this one colour, if not 0. */
    public int single;

    public void plain() { flip = holes = flat = false; woven = 1; washed = 0; single = 0; }

    public void draw(Cloth c, String name, int x, int y, int[] team) {
        int[] r = size(name);
        for (int j = Math.max(0, c.top - y); j < Math.min(r[3], c.bottom - y); j++) for (int i = Math.max(0, c.left - x); i < Math.min(r[2], c.right - x); i++) {
            int p = a[(r[1] + j) * w + r[0] + (flip ? r[2] - 1 - i : i)];
            if (p == 0) continue;
            if (team != null) { if (p == 0xFFFA0000) p = team[0]; else if (p == 0xFF780000) p = team[1]; else if (p == 0xFFFA7878) p = team[2]; }
            if (woven < 1 && Cloth.order(i, j, r[3]) >= woven) { if (!holes) continue; p = Cloth.warp(Look.WARP); }
            else {
                if (single != 0) p = single;
                if (washed > 0) p = Cloth.mix(p, wash, washed);
                p = flat ? Cloth.flat(p) : Cloth.wool(p);
            }
            c.a[(y + j) * c.w + x + i] = p;
        }
    }
}
