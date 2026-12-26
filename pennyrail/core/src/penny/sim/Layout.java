package penny.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One track layout, read from text. The board is a grid of cells, two characters each: the open sides as a hex digit
 * (north 1, east 2, south 4, west 8) and a letter for what stands there. See README.md for the format.
 */
public final class Layout {
    /** Track is measured in units: this many to one cell. */
    public static final int UNIT = 32;
    public static final int NONE = 0, POINT = 1, STATION = 2, BUFFER = 3, MOUTH = 4;
    private static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};
    private static final String SIDES = "nesw";

    /** A piece of track without choices, sampled once per unit. */
    public static final class Rail {
        public float[] x, y, z;
        public int len;
        /** What each end meets: kind, index, and for points the port (0 heel, 1 and 2 branches). */
        public final int[] kind = new int[2], at = new int[2], port = new int[2];
        /** The point this rail lies inside, or -1. */
        public int inside = -1, branch;
    }

    public static final class Point {
        public int cx, cy, heel, a, b, state, group;
        /** Turns by itself after every train and cannot be tapped. */
        public boolean clockwork;
        /** The two rails on the disc, and for heel and both branches the rail that joins there with its end. */
        public final int[] rail = new int[2], out = new int[3], outEnd = new int[3];
    }

    public static final class End {
        public int cx, cy, side, colour, rail, kind;
    }

    public static final class Start {
        public int colour, cars, speed, rail, dir, off;
    }

    public static final class Wagon {
        public int colour, rail, off;
        public float x, z;
    }

    public String name = "";
    public int w, h, world;
    public int[][] arms;
    public char[][] mark;
    public final List<Rail> rails = new ArrayList<Rail>();
    public final List<Point> points = new ArrayList<Point>();
    public final List<End> ends = new ArrayList<End>();
    public final List<Start> starts = new ArrayList<Start>();
    public final List<Wagon> wagons = new ArrayList<Wagon>();
    /** Per group of discs that turn together, the points in it. */
    public int[][] groups;
    /** Trains that keep coming, for the endless boards: colour and cars of each in turn. */
    public int[] parade = {};
    private final int[][] pointAt, endAt;
    public final String source;

    public Layout(String text) {
        source = text;
        String[] lines = text.trim().split("\n");
        String[] head = lines[0].trim().split(" ");
        w = Integer.parseInt(head[1]);
        h = Integer.parseInt(head[2]);
        name = head[0];
        arms = new int[h][w];
        mark = new char[h][w];
        pointAt = new int[h][w];
        endAt = new int[h][w];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                char c = lines[1 + y].charAt(x * 2), m = lines[1 + y].charAt(x * 2 + 1);
                arms[y][x] = c == '.' ? 0 : Character.digit(c, 16);
                mark[y][x] = m;
                pointAt[y][x] = endAt[y][x] = -1;
            }
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int n = Integer.bitCount(arms[y][x]);
                if (n == 3) {
                    Point p = new Point();
                    p.cx = x;
                    p.cy = y;
                    char m = mark[y][x];
                    p.clockwork = Character.isUpperCase(m);
                    p.heel = SIDES.indexOf(Character.toLowerCase(m));
                    p.group = points.size();
                    int k = 0;
                    for (int i = 1; i < 4; i++) {
                        int s = (p.heel + i) & 3;
                        if ((arms[y][x] >> s & 1) != 0) {
                            if (k++ == 0) p.a = s;
                            else p.b = s;
                        }
                    }
                    pointAt[y][x] = points.size();
                    points.add(p);
                } else if (n == 1) {
                    End e = new End();
                    e.cx = x;
                    e.cy = y;
                    e.side = Integer.numberOfTrailingZeros(arms[y][x]);
                    char m = mark[y][x];
                    e.kind = m == '#' ? BUFFER : m == 'o' ? MOUTH : STATION;
                    e.colour = e.kind == STATION ? m - 'a' : -1;
                    endAt[y][x] = ends.size();
                    ends.add(e);
                }
            }
        for (int i = 0; i < points.size(); i++) discRails(i);
        for (int i = 0; i < points.size(); i++) {
            Point p = points.get(i);
            run(p.cx, p.cy, p.heel, POINT, i, 0);
            run(p.cx, p.cy, p.a, POINT, i, 1);
            run(p.cx, p.cy, p.b, POINT, i, 2);
        }
        for (int i = 0; i < ends.size(); i++) run(ends.get(i).cx, ends.get(i).cy, ends.get(i).side, ends.get(i).kind, i, 0);
        for (int i = 1 + h; i < lines.length; i++) extra(lines[i].trim().split("[ ,]+"));
        Map<Integer, List<Integer>> g = new HashMap<Integer, List<Integer>>();
        for (int i = 0; i < points.size(); i++) {
            int k = points.get(i).group;
            if (!g.containsKey(k)) g.put(k, new ArrayList<Integer>());
            g.get(k).add(i);
        }
        groups = new int[points.size()][];
        for (int i = 0; i < points.size(); i++) {
            List<Integer> l = g.get(points.get(i).group);
            groups[i] = new int[l.size()];
            for (int k = 0; k < l.size(); k++) groups[i][k] = l.get(k);
        }
    }

    private void extra(String[] t) {
        if (t[0].equals("train")) {
            // train colour cars speed x,y side: the nose stands in the middle of the cell and leaves by that side.
            Start s = new Start();
            s.colour = t[1].charAt(0) - 'a';
            s.cars = Integer.parseInt(t[2]);
            s.speed = Integer.parseInt(t[3]);
            int[] at = place(Integer.parseInt(t[4]), Integer.parseInt(t[5]), SIDES.indexOf(t[6]));
            s.rail = at[0];
            s.dir = at[2];
            s.off = s.dir == 0 ? at[1] : rails.get(at[0]).len - at[1];
            starts.add(s);
        } else if (t[0].equals("wagon")) {
            Wagon v = new Wagon();
            v.colour = t[1].charAt(0) - 'a';
            int[] at = place(Integer.parseInt(t[2]), Integer.parseInt(t[3]), SIDES.indexOf(t[4]));
            v.rail = at[0];
            v.off = at[1];
            v.x = rails.get(v.rail).x[v.off];
            v.z = rails.get(v.rail).z[v.off];
            wagons.add(v);
        } else if (t[0].equals("link")) {
            int first = -1;
            for (int i = 1; i + 1 < t.length; i += 2) {
                int p = pointAt[Integer.parseInt(t[i + 1])][Integer.parseInt(t[i])];
                if (first < 0) first = p;
                points.get(p).group = first;
            }
        } else if (t[0].equals("set")) {
            for (int i = 1; i + 1 < t.length; i += 2)
                points.get(pointAt[Integer.parseInt(t[i + 1])][Integer.parseInt(t[i])]).state = 1;
        } else if (t[0].equals("parade")) {
            parade = new int[t.length - 1];
            for (int i = 1; i < t.length; i++) parade[i - 1] = (t[i].charAt(0) - 'a') * 10 + (t[i].charAt(1) - '0');
        } else if (t[0].equals("world")) world = Integer.parseInt(t[1]);
    }

    /** The rail nearest the middle of a cell whose far end (dir 0) or near end (dir 1) leads towards a side. */
    private int[] place(int cx, int cy, int side) {
        float bx = cx + .5f, bz = cy + .5f, best = 9;
        int[] r = null;
        for (int i = 0; i < rails.size(); i++) {
            Rail q = rails.get(i);
            if (q.inside >= 0) continue;
            for (int k = 2; k < q.len - 2; k++) {
                float dx = q.x[k] - bx, dz = q.z[k] - bz, d = dx * dx + dz * dz;
                float tx = q.x[k + 2] - q.x[k - 2], tz = q.z[k + 2] - q.z[k - 2];
                float along = (tx * DX[side] + tz * DY[side]) / (float) Math.sqrt(tx * tx + tz * tz);
                if (Math.abs(along) < .3f) d += .2f;
                if (d < best) {
                    best = d;
                    r = new int[] {i, k, along > 0 ? 0 : 1};
                }
            }
        }
        if (r == null || best > .35f) throw new IllegalArgumentException("no track at " + cx + "," + cy);
        return r;
    }

    private static float portX(int cx, int side) {
        return cx + .5f + DX[side] * .5f;
    }

    private static float portY(int cy, int side) {
        return cy + .5f + DY[side] * .5f;
    }

    /** Appends the way through a cell from one side to another. */
    private static void cross(List<float[]> out, int cx, int cy, int from, int to) {
        float x0 = portX(cx, from), y0 = portY(cy, from), x1 = portX(cx, to), y1 = portY(cy, to), mx = cx + .5f, my = cy + .5f;
        boolean bend = ((from - to) & 1) != 0;
        for (int i = 0; i <= 16; i++) {
            float t = i / 16f, x, y;
            if (bend) {
                // A quarter circle about the corner between the two sides.
                float ox = x0 + x1 - mx, oy = y0 + y1 - my, a = t * (float) Math.PI / 2, c = (float) Math.cos(a), s = (float) Math.sin(a);
                x = ox + (x0 - ox) * c + (x1 - ox) * s;
                y = oy + (y0 - oy) * c + (y1 - oy) * s;
            } else {
                x = x0 + (x1 - x0) * t;
                y = y0 + (y1 - y0) * t;
            }
            if (i > 0 || out.isEmpty()) out.add(new float[] {x, y, 0});
        }
    }

    private void discRails(int i) {
        Point p = points.get(i);
        for (int k = 0; k < 2; k++) {
            List<float[]> l = new ArrayList<float[]>();
            cross(l, p.cx, p.cy, p.heel, k == 0 ? p.a : p.b);
            Rail r = sample(l);
            r.inside = i;
            r.branch = k;
            r.kind[0] = r.kind[1] = POINT;
            r.at[0] = r.at[1] = i;
            r.port[0] = 0;
            r.port[1] = 1 + k;
            p.rail[k] = rails.size();
            rails.add(r);
        }
    }

    /** Follows plain track from a node until the next one and makes a rail of it, unless that was done from the other end. */
    private void run(int cx, int cy, int side, int kind, int node, int port) {
        for (int i = 0; i < rails.size(); i++) {
            Rail r = rails.get(i);
            if (r.inside >= 0) continue;
            for (int e = 0; e < 2; e++) if (r.kind[e] == kind && r.at[e] == node && r.port[e] == port) return;
        }
        List<float[]> l = new ArrayList<float[]>();
        List<Float> bridges = new ArrayList<Float>();
        if (kind != POINT) stub(l, cx, cy, side, kind, false);
        int x = cx, y = cy, s = side, k1 = NONE, n1 = -1, p1 = 0;
        for (int guard = 0; guard < 400; guard++) {
            x += DX[s];
            y += DY[s];
            int in = (s + 2) & 3;
            if (x < 0 || y < 0 || x >= w || y >= h || (arms[y][x] >> in & 1) == 0)
                throw new IllegalArgumentException("track ends at " + x + "," + y);
            int n = Integer.bitCount(arms[y][x]);
            if (n == 1) {
                n1 = endAt[y][x];
                k1 = ends.get(n1).kind;
                stub(l, x, y, in, k1, true);
                break;
            }
            if (n == 3) {
                n1 = pointAt[y][x];
                k1 = POINT;
                Point p = points.get(n1);
                p1 = in == p.heel ? 0 : in == p.a ? 1 : 2;
                break;
            }
            int out = in;
            if (n == 4) out = s;
            else for (int i = 0; i < 4; i++) if (i != in && (arms[y][x] >> i & 1) != 0) out = i;
            if (n == 4 && (mark[y][x] == '|' && (s & 1) == 0 || mark[y][x] == '-' && (s & 1) == 1)) bridges.add((float) l.size() + 8);
            cross(l, x, y, in, out);
            s = out;
        }
        if (l.size() < 2) throw new IllegalArgumentException("two discs touch at " + cx + "," + cy);
        Rail r = sample(smooth(l, kind == POINT, k1 == POINT, bridges));
        r.kind[0] = kind;
        r.at[0] = node;
        r.port[0] = port;
        r.kind[1] = k1;
        r.at[1] = n1;
        r.port[1] = p1;
        int id = rails.size();
        rails.add(r);
        join(kind, node, port, id, 0);
        join(k1, n1, p1, id, 1);
    }

    private void join(int kind, int node, int port, int rail, int end) {
        if (kind == POINT) {
            points.get(node).out[port] = rail;
            points.get(node).outEnd[port] = end;
        } else ends.get(node).rail = rail;
    }

    /** The bit of track inside a station, buffer or tunnel cell. */
    private static void stub(List<float[]> l, int cx, int cy, int side, int kind, boolean inward) {
        float px = portX(cx, side), py = portY(cy, side), deep = kind == STATION ? .16f : kind == BUFFER ? .62f : .5f;
        for (int i = 0; i <= 8; i++) {
            float t = deep * (inward ? i / 8f : 1 - i / 8f);
            if (i > 0 || l.isEmpty()) l.add(new float[] {px - DX[side] * t, py - DY[side] * t, 0});
        }
    }

    /** Turns the stiff quarter circles into easier, hand-laid lines, leaving both ends and their direction alone. */
    private static List<float[]> smooth(List<float[]> in, boolean fixA, boolean fixB, List<Float> bridges) {
        int n = in.size();
        float[] x = new float[n], y = new float[n], x2 = new float[n], y2 = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = in.get(i)[0];
            y[i] = in.get(i)[1];
        }
        for (int pass = 0; pass < 70; pass++) {
            for (int i = 0; i < n; i++) {
                int e = Math.min(i, n - 1 - i);
                float k = e < 3 ? 0 : Math.min(1, (e - 2) / 9f) * .5f;
                x2[i] = k == 0 ? x[i] : x[i] + ((x[i - 1] + x[i + 1]) / 2 - x[i]) * k;
                y2[i] = k == 0 ? y[i] : y[i] + ((y[i - 1] + y[i + 1]) / 2 - y[i]) * k;
            }
            float[] t = x;
            x = x2;
            x2 = t;
            t = y;
            y = y2;
            y2 = t;
        }
        List<float[]> out = new ArrayList<float[]>();
        for (int i = 0; i < n; i++) {
            float up = 0;
            for (float b : bridges) {
                float d = Math.abs(i - b) / 16f, t = Math.max(0, Math.min(1, (1.62f - d) / 1.12f));
                up = Math.max(up, t * t * (3 - 2 * t) * .56f);
            }
            out.add(new float[] {x[i], y[i], up});
        }
        return out;
    }

    private static Rail sample(List<float[]> l) {
        float[] at = new float[l.size()];
        for (int i = 1; i < at.length; i++) {
            float dx = l.get(i)[0] - l.get(i - 1)[0], dy = l.get(i)[1] - l.get(i - 1)[1];
            at[i] = at[i - 1] + (float) Math.sqrt(dx * dx + dy * dy);
        }
        Rail r = new Rail();
        r.len = Math.max(2, Math.round(at[at.length - 1] * UNIT));
        r.x = new float[r.len + 1];
        r.y = new float[r.len + 1];
        r.z = new float[r.len + 1];
        int k = 0;
        for (int i = 0; i <= r.len; i++) {
            float d = at[at.length - 1] * i / r.len;
            while (k < at.length - 2 && at[k + 1] < d) k++;
            float t = Math.max(0, Math.min(1, (d - at[k]) / Math.max(1e-6f, at[k + 1] - at[k])));
            float[] p = l.get(k), q = l.get(k + 1);
            r.x[i] = p[0] + (q[0] - p[0]) * t;
            r.z[i] = p[1] + (q[1] - p[1]) * t;
            r.y[i] = p[2] + (q[2] - p[2]) * t;
        }
        return r;
    }
}
