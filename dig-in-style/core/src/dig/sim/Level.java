package dig.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * One bottle, read from assets/bottles.txt. A line is a word and numbers, in grid cells:
 * bottle KIND TOP, pic N (TOP is the row where the sand begins), then things in the order they are put in:
 * loose, cave, water, ice, ember, lava, slab, sand, each with a shape: o x y rx ry | c x0 y0 x1 y1 r | b x0 y0 x1 y1 | p x y x y x y ... ;
 * pool x y rx ry LEVEL (a cave with water up to that row); a colour can follow water, pool and ice: red, yellow.
 * moss NEED and a shape (drinks NEED drops); gate PLANT x0 y0 x1 y1 r (gone once that plant, from 0, blooms);
 * pot x y NEED [red|yellow|mix|green|purple] [over]; fox x y; ball x y r; cork x y r. words TEXT. best N: grains for the finest flower.
 * do ...: an answer, for the robots: rub x y x y ..., settle, wait N, turn.
 */
public final class Level {
    public int kind, top = 60, pic, best = 3000;
    public String words = "";
    public final List<String[]> put = new ArrayList<String[]>();
    public final List<String[]> answer = new ArrayList<String[]>();
    public boolean turns;
    /** The first sixty bottles are gentle with their flowers; the puzzles after them are not. */
    public float second = 1.5f, third = 2;
    /** Flowers for this much dug sand. */
    public int stars(int dug) { return dug <= best ? 3 : dug <= best * second ? 2 : 1; }

    public static List<Level> read(String text) {
        List<Level> all = new ArrayList<Level>();
        Level l = null;
        for (String raw : text.split("\n")) {
            int c = raw.indexOf('#');
            String s = (c >= 0 ? raw.substring(0, c) : raw).trim();
            if (s.isEmpty()) continue;
            String[] w = s.split("\\s+");
            if (w[0].equals("bottle")) {
                all.add(l = new Level());
                l.kind = Integer.parseInt(w[1]);
                l.top = Integer.parseInt(w[2]);
                l.turns = Shape.turns(l.kind);
                if (all.size() > 60) { l.second = 1.3f; l.third = 1.6f; }
            } else if (w[0].equals("pic")) l.pic = Integer.parseInt(w[1]);
            else if (w[0].equals("best")) l.best = Integer.parseInt(w[1]);
            else if (w[0].equals("words")) l.words = s.substring(6);
            else if (w[0].equals("rub") || w[0].equals("settle") || w[0].equals("wait") || w[0].equals("turn")) l.answer.add(w);
            else l.put.add(w);
        }
        return all;
    }

    private static boolean inside(String[] w, float[] v, float x, float y) {
        char s = w[1].charAt(0);
        if (s == 'o') { float a = (x - v[0]) / v[2], b = (y - v[1]) / v[3]; return a * a + b * b <= 1; }
        if (s == 'b') return x >= v[0] && x <= v[2] && y >= v[1] && y <= v[3];
        if (s == 'c') {
            float dx = v[2] - v[0], dy = v[3] - v[1], l = dx * dx + dy * dy, t = l == 0 ? 0 : ((x - v[0]) * dx + (y - v[1]) * dy) / l;
            t = Math.max(0, Math.min(1, t));
            float ex = v[0] + t * dx - x, ey = v[1] + t * dy - y;
            return ex * ex + ey * ey <= v[4] * v[4];
        }
        boolean in = false;
        int n = v.length / 2;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            if (v[i * 2 + 1] > y != v[j * 2 + 1] > y && x < (v[j * 2] - v[i * 2]) * (y - v[i * 2 + 1]) / (v[j * 2 + 1] - v[i * 2 + 1]) + v[i * 2]) in = !in;
        }
        return in;
    }

    private static byte hue(String[] w) {
        for (String s : w) {
            if (s.equals("red")) return Sim.RED;
            if (s.equals("yellow")) return Sim.YELLOW;
            if (s.equals("mix")) return Sim.MIX;
            if (s.equals("green")) return Sim.GREEN;
            if (s.equals("purple")) return Sim.PURPLE;
        }
        return Sim.BLUE;
    }
    private static float[] numbers(String[] w, int at) {
        float[] v = new float[w.length];
        int n = 0;
        for (int i = at; i < w.length; i++) {
            char c = w[i].charAt(w[i].length() - 1);
            if (c >= '0' && c <= '9') v[n++] = Float.parseFloat(w[i]);
        }
        float[] o = new float[n];
        System.arraycopy(v, 0, o, 0, n);
        return o;
    }

    public Sim build() {
        Sim s = new Sim();
        int W = Sim.W, H = Sim.H;
        float[] half = Shape.half(kind);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int i = y * W + x;
            boolean in = Math.abs(x + 0.5f - W / 2f) < half[y] && x > 0 && x < W - 1 && y > 0 && y < H - 1;
            s.mat[i] = !in ? Sim.WALL : y >= top ? Sim.PACK : Sim.AIR;
            s.from[i] = (short) i;
        }
        List<Sim.Ball> balls = new ArrayList<Sim.Ball>();
        List<Sim.Plant> plants = new ArrayList<Sim.Plant>();
        List<Sim.Fox> foxes = new ArrayList<Sim.Fox>();
        List<Sim.Moss> mosses = new ArrayList<Sim.Moss>();
        List<Sim.Gate> gates = new ArrayList<Sim.Gate>();
        for (String[] w : put) {
            String a = w[0];
            if (a.equals("pot")) {
                float[] v = numbers(w, 1);
                Sim.Plant p = new Sim.Plant();
                p.x = (int) v[0]; p.y = (int) v[1]; p.need = (int) v[2]; p.hue = hue(w);
                for (String q : w) if (q.equals("over")) p.up = -1;
                s.setPlant(p);
                plants.add(p);
            } else if (a.equals("fox")) {
                float[] v = numbers(w, 1);
                Sim.Fox f = new Sim.Fox();
                f.x = (int) v[0]; f.y = (int) v[1];
                s.setFox(f);
                foxes.add(f);
            } else if (a.equals("ball") || a.equals("cork")) {
                float[] v = numbers(w, 1);
                Sim.Ball b = new Sim.Ball();
                b.x = (int) v[0]; b.y = (int) v[1]; b.r = (int) v[2]; b.cork = a.equals("cork");
                s.setBall(b);
                balls.add(b);
            } else if (a.equals("moss")) {
                Sim.Moss m = new Sim.Moss();
                m.need = Integer.parseInt(w[1]);
                String[] q = java.util.Arrays.copyOfRange(w, 1, w.length);
                m.cells = fill(s, q, numbers(q, 2), Sim.MOSS);
                mosses.add(m);
            } else if (a.equals("gate")) {
                float[] v = numbers(w, 1);
                Sim.Gate q = new Sim.Gate();
                q.plant = (int) v[0]; q.x0 = v[1]; q.y0 = v[2]; q.x1 = v[3]; q.y1 = v[4]; q.r = v[5];
                q.cells = fill(s, new String[]{"", "c"}, new float[]{v[1], v[2], v[3], v[4], v[5]}, Sim.GATE);
                gates.add(q);
            } else if (a.equals("pool")) {
                float[] v = numbers(w, 1);
                for (int i = 0; i < Sim.N; i++) {
                    float x = (i % W - v[0]) / v[2], y = (i / W - v[1]) / v[3];
                    if (s.mat[i] == Sim.WALL || x * x + y * y > 1) continue;
                    s.mat[i] = i / W >= v[4] ? Sim.WATER : Sim.AIR;
                    s.hue[i] = hue(w);
                }
            } else {
                byte m = a.equals("loose") ? Sim.LOOSE : a.equals("cave") ? Sim.AIR : a.equals("water") ? Sim.WATER : a.equals("ice") ? Sim.ICE : a.equals("ember") ? Sim.EMBER
                    : a.equals("lava") ? Sim.LAVA : a.equals("slab") ? Sim.SLAB : a.equals("sand") ? Sim.PACK : (byte) -1;
                if (m < 0) throw new IllegalArgumentException("What is " + a + "?");
                float[] v = numbers(w, 2);
                for (int i = 0; i < Sim.N; i++) if (s.mat[i] != Sim.WALL && inside(w, v, i % W, i / W)) { s.mat[i] = m; s.hue[i] = hue(w); }
            }
        }
        s.balls = balls.toArray(new Sim.Ball[0]);
        s.plants = plants.toArray(new Sim.Plant[0]);
        s.foxes = foxes.toArray(new Sim.Fox[0]);
        s.mosses = mosses.toArray(new Sim.Moss[0]);
        s.gates = gates.toArray(new Sim.Gate[0]);
        s.calm();
        return s;
    }

    private static int[] fill(Sim s, String[] w, float[] v, byte m) {
        int[] c = new int[Sim.N];
        int n = 0;
        for (int i = 0; i < Sim.N; i++) if (s.mat[i] != Sim.WALL && inside(w, v, i % Sim.W, i / Sim.W)) { s.mat[i] = m; c[n++] = i; }
        return java.util.Arrays.copyOf(c, n);
    }
}
