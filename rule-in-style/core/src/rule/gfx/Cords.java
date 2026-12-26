package rule.gfx;

import java.util.HashMap;

/** The drawings from assets/cords.bin: each one a few cords laid in curves. A drawing is about 100 units wide and stands on y = 96. */
public final class Cords {
    /** One cord: points along it and how far along they are, its thickness, and its two plies (0xRRGGBB, or -1 to -4 for the owner's colours). */
    public static final class Cord { public float[] x, y, at; public float w, length; public int a, b; }
    public static final class Drawing { public Cord[] cords; public float length, left = 1e9f, top = 1e9f, right = -1e9f, bottom = -1e9f; }
    private final HashMap<String, Drawing> all = new HashMap<String, Drawing>();

    private final byte[] d;
    private int o;
    private int u8() { return d[o++] & 255; }
    private int u16() { return u8() << 8 | u8(); }
    private int colour() { int k = u8(), c = u8() << 16 | u8() << 8 | u8(); return k == 0 ? c : -k; }

    public Cords(byte[] data) {
        d = data;
        int n = u16();
        for (int i = 0; i < n; i++) {
            char[] c = new char[u8()];
            for (int k = 0; k < c.length; k++) c[k] = (char) u8();
            Drawing q = new Drawing();
            q.cords = new Cord[u16()];
            for (int k = 0; k < q.cords.length; k++) {
                Cord s = q.cords[k] = new Cord();
                int m = u16();
                s.w = u16() / 32f;
                s.a = colour(); s.b = colour();
                float[] x = new float[m], y = new float[m];
                for (int j = 0; j < m; j++) { x[j] = (short) u16() / 32f; y[j] = (short) u16() / 32f; }
                smooth(s, x, y);
                q.length += s.length;
                for (int j = 0; j < s.x.length; j++) { q.left = Math.min(q.left, s.x[j] - s.w); q.right = Math.max(q.right, s.x[j] + s.w); q.top = Math.min(q.top, s.y[j] - s.w); q.bottom = Math.max(q.bottom, s.y[j] + s.w); }
            }
            all.put(new String(c), q);
        }
    }

    public Drawing get(String n) { Drawing q = all.get(n); if (q == null) throw new RuntimeException("No drawing " + n); return q; }
    public boolean has(String n) { return all.containsKey(n); }

    /** Rounds the corners between points and measures the cord. */
    public static void smooth(Cord s, float[] x, float[] y) {
        int m = x.length, n = 0;
        if (m < 3) { s.x = x; s.y = y; }
        else {
            float[] px = new float[m * 4], py = new float[m * 4];
            px[n] = x[0]; py[n++] = y[0];
            for (int i = 1; i < m - 1; i++) {
                float ax = i == 1 ? x[0] : (x[i - 1] + x[i]) / 2, ay = i == 1 ? y[0] : (y[i - 1] + y[i]) / 2, bx = i == m - 2 ? x[m - 1] : (x[i] + x[i + 1]) / 2, by = i == m - 2 ? y[m - 1] : (y[i] + y[i + 1]) / 2;
                double turn = Math.abs(Math.atan2((x[i] - ax) * (by - y[i]) - (y[i] - ay) * (bx - x[i]), (x[i] - ax) * (bx - x[i]) + (y[i] - ay) * (by - y[i])));
                int k = turn > 0.7 ? 3 : turn > 0.25 ? 2 : 1;
                for (int j = 1; j <= k; j++) { float t = j / (float) k, u = 1 - t; px[n] = u * u * ax + 2 * u * t * x[i] + t * t * bx; py[n++] = u * u * ay + 2 * u * t * y[i] + t * t * by; }
            }
            s.x = java.util.Arrays.copyOf(px, n); s.y = java.util.Arrays.copyOf(py, n);
        }
        s.at = new float[s.x.length];
        for (int i = 1; i < s.x.length; i++) s.at[i] = s.at[i - 1] + (float) Math.hypot(s.x[i] - s.x[i - 1], s.y[i] - s.y[i - 1]);
        s.length = Math.max(s.at[s.at.length - 1], s.w);
    }
}
