package wick.gfx;

import java.util.HashMap;

/** All the cut pieces, by name, on one sheet. */
public final class Art {
    public static final int WIDE = 4096, HIGH = 2048;

    public static final class Piece {
        /** Corners relative to the joint, in units, and on the sheet. */
        public float x0, y0, x1, y1, u0, v0, u1, v1;
        /** For letters: how far to the next one. */
        public float wide;
    }

    private final HashMap<String, Piece> all = new HashMap<String, Piece>();

    public Art(String text) {
        for (String line : text.split("\n")) {
            String[] p = line.trim().split(" ");
            if (p.length < 9) continue;
            float x = Float.parseFloat(p[1]), y = Float.parseFloat(p[2]), w = Float.parseFloat(p[3]), h = Float.parseFloat(p[4]);
            float px = Float.parseFloat(p[5]), py = Float.parseFloat(p[6]), s = Float.parseFloat(p[7]);
            Piece q = new Piece();
            q.x0 = -px / s;
            q.y0 = -py / s;
            q.x1 = (w - px) / s;
            q.y1 = (h - py) / s;
            q.u0 = x / WIDE;
            q.v0 = y / HIGH;
            q.u1 = (x + w) / WIDE;
            q.v1 = (y + h) / HIGH;
            q.wide = Float.parseFloat(p[8]);
            all.put(p[0], q);
        }
    }

    public Piece get(String name) {
        Piece p = all.get(name);
        if (p == null) throw new IllegalArgumentException("No piece " + name);
        return p;
    }

    public boolean has(String name) { return all.containsKey(name); }

    /** A piece that comes in several cuts. */
    public Piece one(String name, int seed) {
        int n = 0;
        while (all.containsKey(name + "." + n)) n++;
        return n == 0 ? get(name) : get(name + "." + (seed & 0x7fffffff) % n);
    }
}
