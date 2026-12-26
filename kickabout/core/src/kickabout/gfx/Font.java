package kickabout.gfx;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.Inflater;

import kickabout.Platform;

/** Glyph metrics and the shared distance-field texture. */
public final class Font {
    static final class Glyph { float u0, v0, u1, v1, w, h, ox, oy, adv; }
    /** Sizes from here up are set in the headline face. */
    public static final float HEAD = 27;
    /** Headline letters are narrow, so they are set taller for the same nominal size. */
    static final float TALL = 1.30f;
    private final Glyph[] g = new Glyph[0x180], head = new Glyph[0x180];
    private final Map<Character, Glyph> extra = new HashMap<Character, Glyph>();
    private final Map<String, Glyph> icons = new HashMap<String, Glyph>();
    float size, pad;
    public int tex;

    public Font(Gl gl, Platform p) {
        String[] lines = new String(p.asset("font.txt"), Charset.forName("UTF-8")).split("\n");
        int tw = 0, th = 0;
        for (String s : lines) {
            String[] a = s.trim().split(" ");
            if (a[0].equals("tex")) { tw = Integer.parseInt(a[1]); th = Integer.parseInt(a[2]); }
            else if (a[0].equals("size")) { size = Float.parseFloat(a[1]); pad = Float.parseFloat(a[3]); }
            else if (a[0].equals("g") || a[0].equals("d") || a[0].equals("i")) {
                Glyph q = new Glyph();
                float x = Float.parseFloat(a[2]), y = Float.parseFloat(a[3]);
                q.w = Float.parseFloat(a[4]); q.h = Float.parseFloat(a[5]);
                q.u0 = x / tw; q.v0 = y / th; q.u1 = (x + q.w) / tw; q.v1 = (y + q.h) / th;
                if (a[0].equals("i")) { icons.put(a[1], q); continue; }
                q.ox = Float.parseFloat(a[6]); q.oy = Float.parseFloat(a[7]); q.adv = Float.parseFloat(a[8]);
                int c = Integer.parseInt(a[1]);
                if (a[0].equals("d")) { if (c < head.length) head[c] = q; }
                else if (c < g.length) g[c] = q; else extra.put((char) c, q);
            }
        }
        byte[] raw = new byte[tw * th];
        try {
            Inflater inf = new Inflater();
            inf.setInput(p.asset("font.dat"));
            int n = 0;
            while (n < raw.length && !inf.finished()) { int k = inf.inflate(raw, n, raw.length - n); if (k == 0) break; n += k; }
            inf.end();
        } catch (java.util.zip.DataFormatException e) { throw new RuntimeException(e); }
        ByteBuffer b = ByteBuffer.allocateDirect(raw.length);
        b.put(raw).flip();
        tex = gl.texture(tw, th, 1, b, false, false);
    }

    Glyph glyph(char c) {
        Glyph q = c < g.length ? g[c] : extra.get(c);
        return q != null ? q : g['?'];
    }
    Glyph icon(String n) { return icons.get(n); }
    public boolean has(char c) { return c < g.length ? g[c] != null : extra.containsKey(c); }

    Glyph headline(char c) { Glyph q = c < head.length ? head[c] : null; return q != null ? q : glyph(c); }

    public float width(String s, float px) { return width(s, px, px >= HEAD); }
    public float width(String s, float px, boolean big) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += (big ? headline(s.charAt(i)) : glyph(s.charAt(i))).adv;
        return w * px * (big ? TALL : 1) / size;
    }
}
