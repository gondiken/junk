package dive.gfx;

import java.util.HashMap;

/** Letters as painters wrote them on pots: a few strokes of the brush each, thick at the ends. */
public final class Letters {
    private static final HashMap<Character, float[][]> ALL = new HashMap<Character, float[][]>();
    private static final HashMap<Character, Float> WIDE = new HashMap<Character, Float>();

    /** Strokes of points on a grid, 0 at the foot and 1 at the head; a closed bow is marked by ending where it began. */
    private static void add(char c, float wide, String s) {
        String[] p = s.split("\\|");
        float[][] o = new float[p.length][];
        for (int i = 0; i < p.length; i++) {
            String[] n = p[i].trim().split("[ ,]+");
            o[i] = new float[n.length];
            for (int k = 0; k < n.length; k++) o[i][k] = Integer.parseInt(n[k]) / 100f;
        }
        ALL.put(c, o);
        WIDE.put(c, wide);
    }

    static {
        add('A', 0.74f, "2,0 34,100|34,100 72,0|14,34 60,40");
        add('B', 0.60f, "6,0 6,100|6,98 40,92 48,76 38,58 8,53|8,53 46,48 56,28 44,6 6,2");
        add('C', 0.70f, "64,82 48,98 24,92 8,70 6,36 20,8 46,2 66,20");
        add('D', 0.70f, "7,0 7,100|7,98 40,90 62,64 62,36 42,10 7,2");
        add('E', 0.56f, "8,0 8,100|8,98 52,94|8,52 42,50|8,2 54,5");
        add('F', 0.54f, "8,0 8,100|8,97 52,93|8,52 42,49");
        add('G', 0.74f, "64,82 48,98 24,92 8,70 6,36 20,8 46,2 64,18 66,42|66,42 42,42");
        add('H', 0.70f, "8,0 8,100|62,0 62,100|8,50 62,52");
        add('I', 0.20f, "10,0 10,100");
        add('J', 0.50f, "42,100 42,24 28,4 6,12");
        add('K', 0.66f, "8,0 8,100|58,98 10,46|22,56 62,0");
        add('L', 0.54f, "8,100 8,0|8,3 52,6");
        add('M', 0.84f, "4,0 14,100|14,100 42,30|42,30 68,100|68,100 80,0");
        add('N', 0.72f, "8,0 8,100|8,100 62,4|62,0 62,100");
        add('O', 0.78f, "39,99 16,86 5,50 16,14 39,1 62,14 73,50 62,86 39,99");
        add('P', 0.58f, "8,0 8,100|8,98 44,92 54,72 42,50 8,46");
        add('Q', 0.78f, "39,99 16,86 5,50 16,14 39,1 62,14 73,50 62,86 39,99|46,22 76,-10");
        add('R', 0.64f, "8,0 8,100|8,98 44,92 54,74 42,54 8,50|26,51 60,0");
        add('S', 0.58f, "52,84 36,99 14,92 10,72 28,56 46,40 50,20 34,2 6,12");
        add('T', 0.62f, "2,97 60,97|31,97 31,0");
        add('U', 0.70f, "8,100 9,30 34,1 60,30 62,100");
        add('V', 0.70f, "2,100 34,0|34,0 68,100");
        add('W', 0.94f, "2,100 24,0|24,0 47,80|47,80 70,0|70,0 92,100");
        add('X', 0.66f, "4,100 62,0|62,100 4,0");
        add('Y', 0.66f, "2,100 33,50|64,100 33,50|33,50 33,0");
        add('Z', 0.62f, "4,96 58,98|58,98 4,2|4,2 60,4");
        add('0', 0.66f, "33,99 13,84 6,50 13,16 33,1 53,16 60,50 53,84 33,99");
        add('1', 0.38f, "6,76 24,100|24,100 24,0");
        add('2', 0.60f, "8,78 26,99 48,88 48,64 26,34 6,3|6,3 56,5");
        add('3', 0.58f, "8,90 30,99 48,84 42,62 22,54|22,54 48,46 52,22 32,1 6,10");
        add('4', 0.66f, "42,0 42,100|42,100 4,32|4,32 60,34");
        add('5', 0.58f, "50,97 14,97|14,97 12,58|12,58 38,60 52,38 44,10 8,3");
        add('6', 0.62f, "50,96 22,72 7,36 20,4 42,4 54,26 42,52 18,50 9,32");
        add('7', 0.58f, "4,97 54,97|54,97 20,0");
        add('8', 0.62f, "31,53 12,66 12,88 31,99 50,88 50,66 31,53 8,36 8,14 31,1 54,14 54,36 31,53");
        add('9', 0.62f, "53,66 42,46 20,48 8,72 20,95 42,95 54,68 44,28 16,2");
        add('+', 0.62f, "31,80 31,22|4,51 58,51");
        add('-', 0.50f, "4,50 44,50");
        add('/', 0.44f, "36,100 6,0");
        add('!', 0.24f, "12,100 11,34|11,8 12,2");
        add(',', 0.20f, "12,8 6,-14");
        add(' ', 0.34f, "0,0 0,0");
    }

    public static float width(String s) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += wide(s.charAt(i)) + 0.10f;
        return w - 0.10f;
    }

    private static float wide(char c) {
        Float f = WIDE.get(c);
        return f == null ? 0.4f : f;
    }

    /** x: the middle; y: the foot; tall in pixels. The pen's y runs down. */
    public static void draw(Pen p, String s, float x, float y, float tall, float thick, int col) {
        float at = x - width(s) * tall / 2;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            glyph(p, c, at, y, tall, thick, col);
            at += (wide(c) + 0.10f) * tall;
        }
    }

    private static final float[][] ROOM = new float[24][];

    public static void glyph(Pen p, char c, float x, float y, float tall, float thick, int col) {
        float[][] g = ALL.get(c);
        if (g == null || c == ' ') return;
        for (float[] s : g) {
            int n = s.length / 2;
            if (ROOM[n] == null) ROOM[n] = new float[n * 2];
            float[] o = ROOM[n];
            for (int i = 0; i < n; i++) {
                o[i * 2] = x + s[i * 2] * tall;
                o[i * 2 + 1] = y - s[i * 2 + 1] * tall;
            }
            float t = thick * tall;
            boolean ring = s[0] == s[n * 2 - 2] && s[1] == s[n * 2 - 1];
            if (n == 2) {
                // Straight strokes: narrow in the middle, spread at the ends.
                p.stroke(o, n, false, t * 1.0f, t * 1.0f, t * 1.0f, col);
                float dx = o[2] - o[0], dy = o[3] - o[1], l = (float) Math.sqrt(dx * dx + dy * dy);
                if (l > t * 3) {
                    dx /= l;
                    dy /= l;
                    for (int e = 0; e < 2; e++) {
                        float ex = o[e * 2], ey = o[e * 2 + 1], d = e == 0 ? 1 : -1;
                        four[0] = ex - dx * d * t * 0.10f - dy * t * 0.80f; four[1] = ey - dy * d * t * 0.10f + dx * t * 0.80f;
                        four[2] = ex - dx * d * t * 0.10f + dy * t * 0.80f; four[3] = ey - dy * d * t * 0.10f - dx * t * 0.80f;
                        four[4] = ex + dx * d * t * 1.5f + dy * t * 0.48f; four[5] = ey + dy * d * t * 1.5f - dx * t * 0.48f;
                        four[6] = ex + dx * d * t * 1.5f - dy * t * 0.48f; four[7] = ey + dy * d * t * 1.5f + dx * t * 0.48f;
                        p.shape(ex + dx * d * t * 0.6f, ey + dy * d * t * 0.6f, four, false, col);
                    }
                }
            } else p.stroke(o, n, true, t * (ring ? 1 : 1.3f), t * 0.95f, t * (ring ? 1 : 1.3f), col);
        }
    }

    private static final float[] four = new float[8];

    private Letters() { }
}
