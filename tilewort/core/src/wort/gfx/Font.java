package wort.gfx;

/** Places of the letters on the lettering picture. */
public final class Font {
    final float[][] glyph = new float[512][];
    final float space;
    final float w, h;

    Font(String table, Picture p) {
        String[] lines = table.trim().split("\n");
        space = Float.parseFloat(lines[0].split(" ")[1]);
        w = p.w;
        h = p.h;
        for (int i = 1; i < lines.length; i++) {
            String[] f = lines[i].split(" ");
            int code = Integer.parseInt(f[0]);
            float[] g = new float[7];
            for (int k = 0; k < 7; k++) g[k] = Float.parseFloat(f[k + 1]);
            if (code == 0x2013) code = 1;
            if (code < 512) glyph[code] = g;
        }
    }

    float[] get(char c) {
        return c == '\u2013' ? glyph[1] : c < 512 ? glyph[c] : null;
    }

    public float width(String s) {
        float x = 0;
        for (int i = 0; i < s.length(); i++) {
            float[] g = get(s.charAt(i));
            x += g == null ? space : g[6];
        }
        return x;
    }
}
