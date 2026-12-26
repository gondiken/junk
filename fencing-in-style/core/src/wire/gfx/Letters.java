package wire.gfx;

import java.util.HashMap;
import java.util.Map;

/** Letters bent from wire: the handwriting of the title, whose strokes run on from letter to letter, and plain print for all that must be read. */
public final class Letters {
    private static final class G { float w; float[][] s; }
    private final Map<Character, G> all = new HashMap<Character, G>();

    private final boolean print;
    public Letters(Files f, boolean print) {
        this.print = print; String t; try { t = new String(f.file(print ? "print.txt" : "letters.txt"), "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        for (String l : t.split("\n")) { if (l.length() < 4 || l.charAt(0) == '#') continue; G g = new G(); int a = l.indexOf(';', 1), b = l.indexOf(';', a + 1); g.w = Float.parseFloat(l.substring(a + 1, b)); String[] s = l.substring(b + 1).split("\\|"); g.s = new float[s.length][];
            for (int i = 0; i < s.length; i++) { String[] p = s[i].trim().split(" "); g.s[i] = new float[p.length * 2]; for (int k = 0; k < p.length; k++) { int c = p[k].indexOf(','); g.s[i][k * 2] = Float.parseFloat(p[k].substring(0, c)); g.s[i][k * 2 + 1] = Float.parseFloat(p[k].substring(c + 1)); } }
            all.put(l.charAt(0), g); }
    }
    public float width(String t, float size) { float x = 0; for (int i = 0; i < t.length(); i++) { G g = all.get(t.charAt(i)); x += g == null ? 0.55f : g.w; } return x * size; }
    /** Writes text from x on the line y; shown runs from 0 to 1 as the wire is bent into place. */
    public void write(Wire w, String t, float x, float y, float z, float size, float thick, float shown) {
        if (print) { plain(w, t, x, y, z, size, thick, shown); return; } float at = x, full = 0, len = 0; w.rough = 0; int os = w.sub, sd = w.sides; w.sub = size > 0.25f ? 3 : 2; w.sides = size > 0.25f ? 8 : 6;
        if (shown < 1) { for (int i = 0; i < t.length(); i++) { G g = all.get(t.charAt(i)); if (g != null) for (float[] s : g.s) full += s.length / 2; } full *= shown; }
        float lx = -99, ly = 0; boolean on = false; int k = 0;
        for (int i = 0; i < t.length(); i++) {
            G g = all.get(t.charAt(i)); if (g == null) { if (on) { w.end(false); on = false; } at += 0.55f * size; lx = -99; continue; }
            for (float[] s : g.s) {
                if (shown < 1 && len >= full) break;
                float sx = at + s[0] * size, sy = y + s[1] * size; if (on && Math.hypot(sx - lx, sy - ly) > size * 0.09f) { w.end(false); on = false; }
                if (s.length == 10 && Math.abs(s[0] - s[4]) < 0.12f && Math.abs(s[1] - s[5]) < 0.12f) { if (on) { w.end(false); on = false; } w.bead(at + (s[0] + s[4]) / 2 * size, y + (s[1] + s[5]) / 2 * size, z, thick * 1.9f); len += 5; lx = -99; continue; }
                int from = on ? 2 : 0; if (!on) { w.begin(thick); on = true; }
                for (int q = from; q < s.length; q += 2) { if (shown < 1 && ++len > full) break; k++; float wob = size * 0.007f; lx = at + s[q] * size; ly = y + s[q + 1] * size; w.p(lx + wob * (float) Math.sin(k * 2.4), ly + wob * (float) Math.cos(k * 3.1), z + size * 0.05f * (float) Math.sin(k * 0.55)); }
                lx = at + s[s.length - 2] * size; ly = y + s[s.length - 1] * size;
            }
            at += g.w * size;
        }
        if (on) w.end(false); w.sub = os; w.sides = sd;
    }
    /** Print is bent as it is drawn: clean corners, flat on its ground. */
    private void plain(Wire w, String t, float x, float y, float z, float size, float thick, float shown) {
        int sd = w.sides; w.rough = 0; w.sides = 6; int n = Math.round(t.length() * shown);
        for (int i = 0; i < n; i++) { G g = all.get(t.charAt(i)); if (g == null) { x += 0.55f * size; continue; }
            for (float[] s : g.s) {
                if (s.length == 10 && Math.abs(s[0] - s[4]) < 0.12f && Math.abs(s[1] - s[5]) < 0.12f) { w.bead(x + (s[0] + s[4]) / 2 * size, y + (s[1] + s[5]) / 2 * size, z, thick * 1.6f); continue; }
                w.begin(thick); for (int q = 0; q < s.length; q += 2) w.p(x + s[q] * size, y + s[q + 1] * size, z); w.sharp(); }
            x += g.w * size; }
        w.sides = sd;
    }
}
