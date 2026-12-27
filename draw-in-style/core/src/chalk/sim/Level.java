package chalk.sim;

import java.util.*;

/** One level as written in levels.txt. */
public final class Level {
    public int index, land; public String id = "", name = ""; public float len = 40, chase; /** Seconds between two blows of the eraser from above, or 0. */ public float strike; /** As much line as she may draw to earn the star for little chalk; 0: no star. */ public float par; public boolean dark, boss; /** The door stays shut until the dots of this name are joined. */ public String lock = ""; public String kind = ""; /** Chalk she starts with, and colours she may use from the start. */ public float hair = 6; public float[] extra = new float[4];
    public float sx = 2, sy = 0, ex, ey = Float.NaN; public final List<float[]> ground = new ArrayList<float[]>(); public final List<String[]> things = new ArrayList<String[]>(); public final List<String> play = new ArrayList<String>(); public String said = "", when = ""; public final List<String[]> hints = new ArrayList<String[]>();
    public int greens() { int n = 0; for (String[] s : things) if (s[0].equals("green")) n++; return n; }
    public static List<Level> read(String text) {
        List<Level> all = new ArrayList<Level>(); Level l = null; int no = 0; for (String row : text.split("\n")) { no++; int c = row.indexOf('#'); if (c >= 0) row = row.substring(0, c); row = row.trim(); if (row.isEmpty()) continue; String[] w = row.split("\\s+"); try {
                if (w[0].equals("level")) { l = new Level(); l.index = all.size(); l.id = w[1]; l.land = Integer.parseInt(w[1].substring(0, 1)) - 1; l.name = row.substring(row.indexOf(w[1]) + w[1].length()).trim(); all.add(l); }
                else if (w[0].equals("len")) { l.len = f(w[1]); l.ex = l.len - 3; } else if (w[0].equals("start")) { l.sx = f(w[1]); l.sy = f(w[2]); } else if (w[0].equals("exit")) { l.ex = f(w[1]); l.ey = f(w[2]); } else if (w[0].equals("hair")) { l.hair = f(w[1]); for (int i = 2; i < w.length; i++) l.extra[i - 1] = f(w[i]); }
                else if (w[0].equals("dark")) l.dark = true; else if (w[0].equals("lock")) l.lock = w[1]; else if (w[0].equals("par")) l.par = f(w[1]); else if (w[0].equals("strike")) l.strike = f(w[1]); else if (w[0].equals("chase")) l.chase = f(w[1]); else if (w[0].equals("boss")) { l.boss = true; l.kind = w[1]; l.things.add(w); }
                else if (w[0].equals("g")) { float[] p = new float[w.length - 1]; for (int i = 0; i < p.length; i++) p[i] = f(w[i + 1]); if (p.length % 2 != 0) throw new IllegalArgumentException("odd"); int from = 0; for (int i = 2; i + 1 < p.length; i += 2) if (p[i] <= p[i - 2]) { if (i - from > 2) l.ground.add(Arrays.copyOfRange(p, from, i)); from = i; } if (p.length - from > 2) l.ground.add(Arrays.copyOfRange(p, from, p.length)); }
                else if (w[0].equals("play")) l.play.add(row.substring(4).trim()); else if (w[0].equals("hint")) l.hints.add(w); else l.things.add(w);
            } catch (RuntimeException e) { throw new IllegalArgumentException("levels.txt line " + no + ": " + row, e); } }
        for (Level q : all) if (Float.isNaN(q.ey)) q.ey = q.height(q.ex);
        return all;
    }
    /** The ground at x as it was laid out. */
    private float height(float x) { float h = 0; for (float[] g : ground) for (int i = 0; i + 3 < g.length; i += 2) if (x >= g[i] && x <= g[i + 2]) h = g[i + 1] + (g[i + 3] - g[i + 1]) * (x - g[i]) / Math.max(.01f, g[i + 2] - g[i]); return h; }
    public static float f(String s) { return Float.parseFloat(s); }
}
