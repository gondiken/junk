package gilt.game;

import gilt.gfx.*;
import java.util.ArrayList;
import java.util.List;

/** Everything that is to be read: plain dark print on pale cards. Places and sizes are in pixels from the top left. The signs come from tools/print.py. */
final class Words {
    private static final float W = 1024, H = 512, SIZE = 58;
    private final float[][] sign = new float[128][];
    final Soup soup = new Soup();

    Words(byte[] table) {
        for (String l : new String(table, java.nio.charset.StandardCharsets.US_ASCII).split("\n")) { String[] p = l.trim().split(" "); if (p.length < 8) continue; int c = Integer.parseInt(p[0]); if (c == 0x2019) c = 1; float[] v = new float[7]; for (int i = 0; i < 7; i++) v[i] = Float.parseFloat(p[i + 1]); sign[c] = v; }
    }

    float wide(String s, float size) { float w = 0; for (int i = 0; i < s.length(); i++) { float[] g = sign[s.charAt(i) == '\'' ? 1 : s.charAt(i)]; w += g[6]; } return w * size / SIZE; }

    /** Breaks a sentence into lines no wider than given, of about the same length. */
    List<String> lines(String s, float size, float most) {
        List<String> all = new ArrayList<String>();
        for (String part : s.split("\n")) {
            int n = Math.max(1, (int) Math.ceil(wide(part, size) / most)); List<String> out = null;
            for (float w = Math.max(most * 0.5f, wide(part, size) / n); ; w += size * 0.3f) { out = fill(part, size, Math.min(w, most)); if (out.size() <= n || w >= most) break; }
            all.addAll(out);
        }
        return all;
    }
    private List<String> fill(String s, float size, float most) {
        List<String> out = new ArrayList<String>(); String now = "";
        for (String w : s.split(" ")) { String more = now.isEmpty() ? w : now + " " + w; if (!now.isEmpty() && wide(more, size) > most) { out.add(now); now = w; } else now = more; }
        out.add(now); return out;
    }

    /** One line, its middle at x and the middle of its small letters at y. */
    void line(String s, float x, float y, float size, float r, float g, float b, float a) {
        float k = size / SIZE, at = x - wide(s, size) / 2, base = y + size * 0.26f; soup.color(r, g, b, a);
        for (int i = 0; i < s.length(); i++) {
            float[] q = sign[s.charAt(i) == '\'' ? 1 : s.charAt(i)];
            if (s.charAt(i) != ' ') { float x0 = at + q[4] * k, y0 = base + q[5] * k; soup.quad(x0, y0, x0 + q[2] * k, y0 + q[3] * k, q[0] / W, q[1] / H, (q[0] + q[2]) / W, (q[1] + q[3]) / H); }
            at += q[6] * k;
        }
    }
    void dark(String s, float x, float y, float size, float a) { line(s, x, y, size, 0.13f, 0.065f, 0.04f, a); }

    /** A card of pale shell lacquer with a gold line around it. */
    void card(float x0, float y0, float x1, float y1, float a) { card(x0, y0, x1, y1, a, 0.93f, 0.88f, 0.76f); }
    void card(float x0, float y0, float x1, float y1, float a, float r, float g, float b) {
        float c = Math.min((y1 - y0) / 2, Math.min((x1 - x0) / 2, 26f / 1080 * Math.max(400, x1 - x0) * 1.6f)); c = Math.min(c, (y1 - y0) * 0.42f);
        soup.color(0.01f, 0.006f, 0.005f, 0.55f * a); nine(x0 - c * .12f, y0 + c * .05f, x1 + c * .12f, y1 + c * .28f, c * 1.1f, 832, 8);
        soup.color(r, g, b, a); nine(x0, y0, x1, y1, c, 832, 8); soup.color(0.74f, 0.50f, 0.16f, a); float in = c * 0.13f; nine(x0 + in, y0 + in, x1 - in, y1 - in, c - in, 832, 200);
    }
    private void nine(float x0, float y0, float x1, float y1, float c, float u, float v) {
        float[] x = {x0, x0 + c, x1 - c, x1}, y = {y0, y0 + c, y1 - c, y1}, t = {0, 62, 114, 176};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) soup.quad(x[i], y[j], x[i + 1], y[j + 1], (u + t[i]) / W, (v + t[j]) / H, (u + t[i + 1]) / W, (v + t[j + 1]) / H);
    }
    /** A small rounded plate in the colour set. */
    void plate(float x0, float y0, float x1, float y1) { nine(x0, y0, x1, y1, (y1 - y0) * 0.22f, 832, 8); }
    void disc(float x, float y, float r) { nine(x - r, y - r, x + r, y + r, r, 832, 8); }
    void tick(float x, float y, float s, float a) { soup.color(0.16f, 0.50f, 0.22f, a); soup.quad(x - s / 2, y - s / 2, x + s / 2, y + s / 2, 830 / W, 392 / H, 904 / W, 460 / H); }

    /** A card just large enough for its lines around a middle; the first line may be larger. Returns its height. */
    float say(String s, float x, float y, float most, float size, float a) {
        List<String> l = lines(s, size, most - size * 1.6f); float w = 0; for (String q : l) w = Math.max(w, wide(q, size)); float h = size * (1.25f * l.size() + 0.75f), hw = w / 2 + size * 0.8f;
        card(x - hw, y - h / 2, x + hw, y + h / 2, a); for (int i = 0; i < l.size(); i++) dark(l.get(i), x, y + (i - (l.size() - 1) / 2f) * size * 1.25f, size, a); return h;
    }
}
