package penny.desktop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import penny.sim.Layout;
import penny.sim.Sim;

/** Lays random railways, keeps those that can be solved and are worth solving, and prints them with their hardness. */
final class Generate {
    static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};
    static final String SIDES = "nesw", HEX = "0123456789abcdef";
    /** What each world adds: crossings, bridges, rods, wagons to fetch, clockwork discs, fast trains. */
    static final int CROSS = 1, BRIDGE = 2, ROD = 4, FETCH = 8, CLOCK = 16, FAST = 32;

    final Random r;
    final int w, h, trains, must;
    int[][] arms;
    char[][] mark;

    Generate(Random r, int w, int h, int trains, int must) {
        this.r = r;
        this.w = w;
        this.h = h;
        this.trains = trains;
        this.must = must;
    }

    boolean in(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h;
    }

    void edge(int x, int y, int d) {
        arms[y][x] |= 1 << d;
        arms[y + DY[d]][x + DX[d]] |= 1 << (d + 2 & 3);
    }

    int bits(int x, int y) {
        return Integer.bitCount(arms[y][x]);
    }

    void box(int x0, int y0, int x1, int y1) {
        for (int x = x0; x < x1; x++) {
            edge(x, y0, 1);
            edge(x, y1, 1);
        }
        for (int y = y0; y < y1; y++) {
            edge(x0, y, 2);
            edge(x1, y, 2);
        }
    }

    String make() {
        arms = new int[h][w];
        mark = new char[h][w];
        for (char[] c : mark) Arrays.fill(c, '.');
        boolean mirror = w % 2 == 1 && r.nextInt(3) == 0;
        int loops = trains <= 2 ? 1 + r.nextInt(2) : 2 + r.nextInt(2);
        for (int i = 0; i < loops; i++) {
            int bw = 2 + r.nextInt(Math.max(1, w - 2)), bh = 2 + r.nextInt(Math.min(5, h - 2));
            if (bw > w - 1) bw = w - 1;
            int x0 = r.nextInt(w - bw), y0 = r.nextInt(h - bh);
            if (mirror && i == 0) {
                bw = w - 1 - 2 * r.nextInt(2);
                x0 = (w - 1 - bw) / 2;
            }
            box(x0, y0, x0 + bw, y0 + bh);
            if (mirror) box(w - 1 - x0 - bw, y0, w - 1 - x0, y0 + bh);
        }
        int stations = trains, stubs = r.nextInt(2) + (trains > 3 ? 1 : 0);
        for (int i = 0; i < stations + stubs; i++) if (!spur(i < stations ? (char) ('a' + i) : '#')) return null;
        return finish();
    }

    /** A dead end of one to three cells that leaves plain track at a right angle or straight on. */
    boolean spur(char end) {
        for (int tries = 0; tries < 60; tries++) {
            int x = r.nextInt(w), y = r.nextInt(h);
            if (bits(x, y) != 2) continue;
            int d = r.nextInt(4), n = 1 + r.nextInt(3), cx = x, cy = y;
            if (end == '#') n = 2 + r.nextInt(2);
            if ((arms[y][x] >> d & 1) != 0) continue;
            boolean ok = true;
            for (int i = 0; i < n && ok; i++) {
                cx += DX[d];
                cy += DY[d];
                ok = in(cx, cy) && arms[cy][cx] == 0;
            }
            // Room for the station house.
            for (int k = 0; k < 4 && ok; k++) if (in(cx + DX[k], cy + DY[k]) && bits(cx + DX[k], cy + DY[k]) == 1) ok = false;
            if (!ok) continue;
            for (int i = 0; i < n; i++) edge(x + DX[d] * i, y + DY[d] * i, d);
            mark[cy][cx] = end;
            return true;
        }
        return false;
    }

    /** A board where trains keep coming out of two tunnels. */
    String endless() {
        arms = new int[h][w];
        mark = new char[h][w];
        for (char[] c : mark) Arrays.fill(c, '.');
        boolean mirror = w % 2 == 1 && r.nextInt(2) == 0;
        for (int i = 0; i < 2 + r.nextInt(2); i++) {
            int bw = Math.min(w - 1, 2 + r.nextInt(w - 2)), bh = 2 + r.nextInt(5), x0 = r.nextInt(w - bw), y0 = r.nextInt(h - bh);
            box(x0, y0, x0 + bw, y0 + bh);
            if (mirror) box(w - 1 - x0 - bw, y0, w - 1 - x0, y0 + bh);
        }
        for (int i = 0; i < trains; i++) if (!spur((char) ('a' + i))) return null;
        for (int i = 0; i < 2; i++) if (!spur('o')) return null;
        String s = finish();
        if (s == null) return null;
        StringBuilder b = new StringBuilder(s).append("parade");
        for (int i = 0; i < 60; i++) b.append(' ').append((char) ('a' + (i < trains ? i : r.nextInt(trains)))).append(i < 6 ? 1 : 1 + r.nextInt(2));
        return b.append('\n').toString();
    }

    static String judgeEndless(String text) {
        Layout l;
        try {
            l = new Layout(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
        Mind m = new Mind(l);
        for (int c = 0; c < 6; c++) for (int i : l.parade) if (i / 10 == c)
            for (Layout.End e : l.ends) if (e.kind == Layout.MOUTH && Math.min(m.way[c][e.rail * 2], m.way[c][e.rail * 2 + 1]) > Mind.FAR / 2) return null;
        Random r = new Random(3);
        int lazy = m.endless(r, 0, 1);
        if (lazy > 9 || lazy < 2) return null;
        int sum = 0;
        for (int i = 0; i < 4; i++) sum += m.endless(r, .04f, 110);
        if (sum < 40) return null;
        return String.format("%d lazy=%d careful=%.1f discs=%d", sum / 4, lazy, sum / 4f, l.points.size());
    }

    String finish() {
        List<int[]> pts = new ArrayList<int[]>();
        int crossings = 0, bridges = 0, side = 0, cells = 0;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int n = bits(x, y);
                if (n > 0) cells++;
                if (n == 3) {
                    for (int d = 1; d < 3; d++) if (in(x + DX[d], y + DY[d]) && (arms[y][x] >> d & 1) != 0 && bits(x + DX[d], y + DY[d]) == 3) return null;
                    int heel;
                    do heel = r.nextInt(4); while ((arms[y][x] >> heel & 1) == 0);
                    mark[y][x] = SIDES.charAt(heel);
                    pts.add(new int[] {x, y});
                } else if (n == 4) {
                    boolean bridge = (must & BRIDGE) != 0 && r.nextInt(3) > 0;
                    if (bridge) {
                        boolean ns = r.nextBoolean();
                        if (!ramp(x, y, ns)) ns = !ns;
                        if (!ramp(x, y, ns)) return null;
                        mark[y][x] = ns ? '|' : '-';
                        bridges++;
                    } else {
                        if ((must & (CROSS | BRIDGE)) == 0) return null;
                        mark[y][x] = '+';
                        crossings++;
                    }
                } else if (n == 2) {
                    mark[y][x] = ' ';
                    // Lines that run side by side without need look like a mistake.
                    for (int d = 1; d < 3; d++)
                        if (in(x + DX[d], y + DY[d]) && bits(x + DX[d], y + DY[d]) == 2 && (arms[y][x] >> d & 1) == 0) side++;
                }
            }
        if ((must & CROSS) != 0 && crossings == 0 || (must & BRIDGE) != 0 && bridges == 0) return null;
        if (pts.size() < 2 || pts.size() > 5 + trains * 2 || side > 6 + w * h / 12) return null;
        // One railway, not two.
        boolean[][] seen = new boolean[h][w];
        for (int y = 0, go = 1; y < h && go == 1; y++)
            for (int x = 0; x < w && go == 1; x++) if (arms[y][x] != 0) {
                flood(seen, x, y);
                go = 0;
            }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (arms[y][x] != 0 && !seen[y][x]) return null;
        StringBuilder extra = new StringBuilder();
        if ((must & CLOCK) != 0) {
            int n = 1 + (pts.size() > 4 ? r.nextInt(2) : 0);
            for (int i = 0; i < n; i++) {
                int[] p = pts.get(r.nextInt(pts.size()));
                mark[p[1]][p[0]] = Character.toUpperCase(mark[p[1]][p[0]]);
            }
        }
        for (int[] p : pts) if (r.nextBoolean()) extra.append("set ").append(p[0]).append(' ').append(p[1]).append('\n');
        if ((must & ROD) != 0) {
            List<int[]> can = new ArrayList<int[]>();
            for (int[] p : pts) if (Character.isLowerCase(mark[p[1]][p[0]])) can.add(p);
            java.util.Collections.shuffle(can, r);
            int pairs = can.size() >= 6 && r.nextBoolean() ? 2 : 1, k = 0;
            for (int i = 0; i + 1 < can.size() && k < pairs; i += 2) {
                int[] a = can.get(i), b = can.get(i + 1);
                if (Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) > 5) continue;
                extra.append("link ").append(a[0]).append(' ').append(a[1]).append(' ').append(b[0]).append(' ').append(b[1]).append('\n');
                k++;
            }
            if (k == 0) return null;
        }
        // Trains and wagons on plain track, well apart.
        List<int[]> used = new ArrayList<int[]>();
        int fast = (must & FAST) != 0 ? r.nextInt(trains) : -1;
        for (int i = 0; i < trains && (must & 64) == 0; i++) {
            int cars = trains > 3 ? 1 + r.nextInt(2) : 1 + r.nextInt(3);
            int[] c = spot(used, 2 + (cars > 1 ? 1 : 0));
            if (c == null) return null;
            extra.append("train ").append((char) ('a' + i)).append(' ').append(i == fast ? 1 : cars).append(' ').append(i == fast ? 3 : 2).append(' ')
                .append(c[0]).append(' ').append(c[1]).append(' ').append(SIDES.charAt(c[2])).append('\n');
        }
        if ((must & FETCH) != 0) {
            int n = 1 + (trains > 2 ? r.nextInt(2) : 0);
            for (int i = 0; i < n; i++) {
                int[] c = spot(used, 3);
                if (c == null) return null;
                extra.append("wagon ").append((char) ('a' + i)).append(' ').append(c[0]).append(' ').append(c[1]).append(' ').append(SIDES.charAt(c[2])).append('\n');
            }
        }
        StringBuilder b = new StringBuilder("x " + w + " " + h + "\n");
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) b.append(arms[y][x] == 0 ? '.' : HEX.charAt(arms[y][x])).append(mark[y][x]);
            b.append('\n');
        }
        return b.append(extra).toString();
    }

    boolean ramp(int x, int y, boolean ns) {
        for (int s = -1; s <= 1; s += 2) {
            int a = ns ? x : x + s, b = ns ? y + s : y;
            if (!in(a, b) || bits(a, b) != 2) return false;
            int c = ns ? a : a + s, d = ns ? b + s : b;
            // A disc right behind the ramp would tilt.
            if (arms[b][a] == (ns ? 5 : 10) && in(c, d) && bits(c, d) != 2 && bits(c, d) != 3) return false;
        }
        return true;
    }

    void flood(boolean[][] seen, int x, int y) {
        if (seen[y][x]) return;
        seen[y][x] = true;
        for (int d = 0; d < 4; d++) if ((arms[y][x] >> d & 1) != 0) flood(seen, x + DX[d], y + DY[d]);
    }

    int[] spot(List<int[]> used, int apart) {
        for (int tries = 0; tries < 50; tries++) {
            int x = r.nextInt(w), y = r.nextInt(h);
            if (bits(x, y) != 2) continue;
            boolean ok = true;
            for (int[] u : used) if (Math.abs(u[0] - x) + Math.abs(u[1] - y) < apart + 1) ok = false;
            if (!ok) continue;
            int d;
            do d = r.nextInt(4); while ((arms[y][x] >> d & 1) == 0);
            int[] c = {x, y, d};
            used.add(c);
            return c;
        }
        return null;
    }

    /** A line of numbers about a layout, or null if it is not worth playing. */
    static String judge(String text, int trains, boolean easy) {
        Layout l;
        Sim s;
        try {
            l = new Layout(text);
            s = new Sim(l);
        } catch (IllegalArgumentException e) {
            return null;
        }
        Mind m = new Mind(l);
        for (Sim.Train t : s.trains) if (m.left(t) > Mind.FAR / 2) return null;
        // Nobody should be hit before the first thought.
        Sim still = s.copy();
        for (int i = 0; i < 75; i++) still.step();
        if (still.crashA >= 0) return null;
        if (!easy && m.lazy()) return null;
        Mind.Answer a = m.solve(4000, 1500);
        if (a == null || a.taps < 2 || a.ticks < 100) return null;
        Random r = new Random(5);
        int wound = 0, lost = 0, n = 10;
        for (int i = 0; i < n; i++) {
            int c = m.careful(r, .08f, 90, 40);
            if (c < 0) lost++;
            wound += c < 0 ? 40 : c;
        }
        if (lost > 5) return null;
        int luck = 0;
        for (int i = 0; i < 40; i++) if (m.random(r, 1400)) luck++;
        // Discs nobody needs are clutter: the solution or the lazy ways should pass most of them.
        int hard = a.choices + 2 * a.taps + wound * 12 / n + trains * 4 - luck / 2;
        return String.format("%d time=%.0f choices=%d taps=%d wound=%.1f lost=%d luck=%d discs=%d", hard, a.ticks / Sim.PACE, a.choices, a.taps, wound / (float) n, lost, luck, l.points.size());
    }

    /** Arguments: seed, seconds, width, height, trains, features, easy, output file. */
    public static void main(final String[] a) throws Exception {
        final int w = Integer.parseInt(a[2]), h = Integer.parseInt(a[3]), t = Integer.parseInt(a[4]), must = Integer.parseInt(a[5]);
        final boolean easy = a[6].equals("1");
        final long until = System.currentTimeMillis() + Integer.parseInt(a[1]) * 1000L;
        Random r = new Random(Long.parseLong(a[0]));
        java.io.PrintWriter out = new java.io.PrintWriter(a[7], "UTF-8");
        int made = 0, kept = 0;
        while (System.currentTimeMillis() < until) {
            Generate g = new Generate(r, w, h, t, must);
            String s = (must & 64) != 0 ? g.endless() : g.make();
            if (s == null) continue;
            made++;
            String v = (must & 64) != 0 ? judgeEndless(s) : judge(s, t, easy);
            if (v == null) continue;
            kept++;
            out.println("## " + v);
            out.println(s);
        }
        out.close();
        System.out.println(Arrays.toString(a) + " made " + made + " kept " + kept);
    }
}
