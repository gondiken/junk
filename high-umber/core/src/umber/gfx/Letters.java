package umber.gfx;

import java.util.HashMap;
import java.util.Map;

/** Lettering made of pulls of the knife. Each letter is a few lines on a field 0 to 1 high; a tilde rounds a line. */
public final class Letters {
    private static final Map<Character, float[][]> SHAPES = new HashMap<Character, float[][]>();
    private static final Map<Character, Float> WIDE = new HashMap<Character, Float>();

    private static void add(char c, float wide, String lines) {
        String[] part = lines.split(";");
        float[][] o = new float[part.length][];
        for (int i = 0; i < part.length; i++) {
            boolean round = part[i].startsWith("~");
            String[] p = (round ? part[i].substring(1) : part[i]).split("[ ,]");
            float[] v = new float[p.length];
            for (int k = 0; k < v.length; k++) v[k] = Float.parseFloat(p[k]) / 100;
            o[i] = round ? smooth(v) : v;
        }
        SHAPES.put(c, o);
        WIDE.put(c, wide);
    }

    /** A soft curve through the points. */
    private static float[] smooth(float[] p) {
        int n = p.length / 2, per = 5;
        float[] o = new float[((n - 1) * per + 1) * 2];
        for (int i = 0; i + 1 < n; i++)
            for (int k = 0; k <= per; k++) {
                float t = k / (float) per;
                for (int d = 0; d < 2; d++) {
                    float a = p[2 * Math.max(0, i - 1) + d], b = p[2 * i + d], c = p[2 * i + 2 + d], e = p[2 * Math.min(n - 1, i + 2) + d];
                    o[2 * (i * per + k) + d] = 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - e) * t * t + (3 * b - a - 3 * c + e) * t * t * t);
                }
            }
        return o;
    }

    static {
        add('A', 0.80f, "4,0 40,100;40,100 76,0;17,32 64,32");
        add('B', 0.68f, "10,0 10,100;~10,97 48,94 56,75 44,55 12,53;~12,53 54,48 64,27 50,5 10,3");
        add('C', 0.74f, "~68,84 44,99 16,82 8,50 16,18 44,1 68,16");
        add('D', 0.76f, "10,0 10,100;~10,97 46,92 68,66 68,34 46,8 10,3");
        add('E', 0.62f, "10,0 10,100;10,96 56,96;10,52 48,52;10,4 58,4");
        add('F', 0.60f, "10,0 10,100;10,96 56,96;10,52 48,52");
        add('G', 0.78f, "~68,84 44,99 16,82 8,50 16,18 44,1 68,14;70,8 70,46;42,46 74,46");
        add('H', 0.78f, "10,0 10,100;68,0 68,100;10,51 68,51");
        add('I', 0.24f, "12,0 12,100");
        add('J', 0.56f, "~46,100 46,24 32,2 6,12");
        add('K', 0.72f, "10,0 10,100;64,100 12,46;28,60 68,0");
        add('L', 0.58f, "10,0 10,100;10,4 56,4");
        add('M', 0.96f, "10,0 14,100;14,100 48,22;48,22 82,100;82,100 86,0");
        add('N', 0.80f, "10,0 10,100;10,100 70,0;70,0 70,100");
        add('O', 0.84f, "~42,99 14,82 8,50 16,16 42,1 68,16 76,50 68,84 42,99");
        add('P', 0.66f, "10,0 10,100;~10,97 50,93 60,73 48,50 12,46");
        add('Q', 0.86f, "~42,99 14,82 8,50 16,16 42,1 68,16 76,50 68,84 42,99;50,26 80,-6");
        add('R', 0.70f, "10,0 10,100;~10,97 50,93 60,74 48,53 12,50;32,50 66,0");
        add('S', 0.64f, "~56,86 36,99 14,88 14,66 36,52 54,36 54,14 32,1 8,13");
        add('T', 0.70f, "35,0 35,100;2,96 68,96");
        add('U', 0.76f, "~10,100 10,32 22,5 38,1 56,6 66,32 66,100");
        add('V', 0.76f, "4,100 38,0;38,0 72,100");
        add('W', 1.04f, "4,100 26,0;26,0 52,80;52,80 78,0;78,0 100,100");
        add('X', 0.72f, "6,100 66,0;66,100 6,0");
        add('Y', 0.72f, "4,100 36,48;68,100 36,48;36,48 36,0");
        add('Z', 0.68f, "6,96 62,96;62,96 6,4;6,4 64,4");
        add('0', 0.72f, "~36,99 12,80 8,50 14,18 36,1 58,18 64,50 60,80 36,99");
        add('1', 0.44f, "26,0 26,100;26,100 6,80");
        add('2', 0.64f, "~10,78 26,98 48,92 54,70 38,42 8,4;8,4 58,4");
        add('3', 0.62f, "~10,86 30,99 50,86 46,62 26,54 50,46 54,18 32,1 8,12");
        add('4', 0.68f, "46,0 46,100;46,100 6,32;6,32 62,32");
        add('5', 0.62f, "54,96 14,96;14,96 12,56;~12,56 38,60 54,40 48,12 28,1 8,10");
        add('6', 0.66f, "~50,98 22,72 10,34 26,3 50,8 56,34 40,54 14,40");
        add('7', 0.62f, "6,96 58,96;58,96 24,0");
        add('8', 0.66f, "~32,99 12,80 24,56 50,40 54,14 32,1 10,14 16,40 42,56 52,80 32,99");
        add('9', 0.66f, "~50,60 26,46 10,68 24,96 48,90 54,62 46,26 24,1");
        add('.', 0.22f, "8,4 16,4");
        add('/', 0.5f, "4,0 44,100");
    }

    private final Paint paint;
    public Letters(Paint paint) { this.paint = paint; }

    public static float width(String s, float size) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += size * (s.charAt(i) == ' ' ? 0.4f : WIDE.get(s.charAt(i)) + 0.10f);
        return w - size * 0.10f;
    }

    private final float[] at = new float[128];

    /** Writes capitals and figures, centred on x with their feet on y. shown, 0 to 1, lays the strokes down one after another. */
    public void write(String s, float x, float y, float size, float thick, int one, int two, int shade, float alpha, float relief, float shown) {
        float px = x - width(s, size) / 2;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ') {
                px += size * 0.4f;
                continue;
            }
            float[][] f = SHAPES.get(c);
            for (int pass = 0; pass < 2; pass++) for (int k = 0; k < f.length; k++) {
                float done = shown * (s.length() + 1.5f) - i - k * 0.3f;
                if (done <= 0) continue;
                done = Math.min(1, done * 1.6f);
                int n = f[k].length / 2;
                if (n == 2) {
                    // A straight pull, a little longer than its line.
                    float ax = px + f[k][0] * size, ay = y + f[k][1] * size, bx = px + f[k][2] * size, by = y + f[k][3] * size;
                    bx = ax + (bx - ax) * done;
                    by = ay + (by - ay) * done;
                    float d = (float) Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay)), off = pass == 0 ? size * 0.05f : 0;
                    float w = size * thick * (0.94f + 0.18f * Cliff.hash(i, k, c));
                    paint.stroke(Paint.KNIFE + (int) (Cliff.hash(i, k, c + 1) * 7.9f), (ax + bx) / 2 + off, (ay + by) / 2 - off, (bx - ax) / d, (by - ay) / d, d * 1.02f + w * 0.75f, w, pass == 0 ? shade : one, pass == 0 ? shade : two, pass == 0 ? alpha * 0.55f : alpha, relief);
                } else {
                    int m = Math.max(2, Math.round(n * done));
                    float off = pass == 0 ? size * 0.05f : 0;
                    for (int q = 0; q < m; q++) {
                        at[2 * q] = px + f[k][2 * q] * size + off;
                        at[2 * q + 1] = y + f[k][2 * q + 1] * size - off;
                    }
                    paint.ribbon(at, m, size * thick * 0.96f, size * thick * 0.96f, pass == 0 ? shade : one, pass == 0 ? shade : two, pass == 0 ? alpha * 0.55f : alpha, relief);
                }
            }
            px += size * (WIDE.get(c) + 0.10f);
        }
    }
}
