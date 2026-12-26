package hoop.gfx;

import java.io.DataInputStream;
import java.io.IOException;

/** Words cut from paper, letter by letter: big ones uneven like snipped by hand, small ones plain and easy to read. */
public final class Letters {
    public static final int BIG = 0, SMALL = 1;
    private static String chars;
    private static float[][] wide;
    private static Cut[][] cut;

    private Letters() {}

    public static void load() {
        if (cut != null) return;
        try (DataInputStream in = Assets.open("letters.bin")) {
            int n = in.readShort();
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < n; i++) s.append(in.readChar());
            chars = s.toString();
            float[][] ww = new float[2][n];
            Cut[][] cc = new Cut[2][n];
            for (int f = 0; f < 2; f++)
                for (int i = 0; i < n; i++) {
                    ww[f][i] = in.readFloat();
                    int[] end = new int[in.readShort()];
                    int points = in.readShort();
                    int[] tri = new int[in.readShort()];
                    for (int k = 0, a = 0; k < end.length; k++) end[k] = a += in.readShort();
                    float[] x = new float[points], y = new float[points];
                    for (int k = 0; k < points; k++) {
                        x[k] = in.readShort() / 8000f;
                        y[k] = in.readShort() / 8000f;
                    }
                    for (int k = 0; k < tri.length; k++) tri[k] = in.readShort();
                    cc[f][i] = new Cut(x, y, end, tri);
                }
            wide = ww;
            cut = cc;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static int at(char c) {
        int i = chars.indexOf(c);
        return i < 0 ? chars.indexOf('?') : i;
    }

    public static Cut letter(int face, char c) { return cut[face][at(c)]; }
    public static float width(int face, char c) { return wide[face][at(c)]; }

    /** Width of a word whose capitals are one high. */
    public static float width(int face, String s) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += width(face, s.charAt(i));
        return w;
    }

    /** Writes on the screen; y is the middle of the capitals, align 0 left, 0.5 middle, 1 right. Lift is the height of the shadow, 0 for none. */
    public static float write(Paper p, int face, String s, float x, float y, float size, float align, int color, float lift) {
        float at = x - width(face, s) * size * align;
        for (int pass = lift > 0 ? 0 : 1; pass < 2; pass++) {
            float q = at;
            for (int i = 0; i < s.length(); i++) {
                char ch = s.charAt(i);
                int k = at(ch);
                Cut c = cut[face][k];
                if (c.tri.length > 0) {
                    p.flat(c, q, y + size / 2, size, 0, k * 7 + i);
                    if (pass == 0) p.shade(c, lift * 0.55f, lift, lift * 0.8f, 0x1a1330, 0.32f);
                    else p.lay(c, color, 1, Math.min(p.edge, size * 0.05f));
                }
                q += wide[face][k] * size;
            }
        }
        return width(face, s) * size;
    }

    /** Breaks words into lines no wider than this and writes them from the top; returns the height used. */
    public static float lines(Paper p, int face, String s, float x, float y, float size, float align, float most, int color) {
        String line = "";
        float gone = 0;
        for (String word : (s + " \n").split(" ")) {
            if (word.equals("\n") || (line.length() > 0 && width(face, line + " " + word) * size > most)) {
                if (line.length() > 0) {
                    write(p, face, line, x, y + gone + size / 2, size, align, color, 0);
                    gone += size * 1.62f;
                }
                line = word;
            } else line = line.length() == 0 ? word : line + " " + word;
        }
        return gone;
    }
}
