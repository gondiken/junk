package dig.sim;

/** The outlines of the bottles: half the inside width at every row of the grid. */
public final class Shape {
    private Shape() {}
    public static final int KINDS = 11;
    /** Rows of each outline and half widths there, joined by smooth curves. */
    private static final float[][] LINE = {
        // A tall bottle with round shoulders.
        {6, 27, 26, 27, 34, 34, 52, 66, 62, 69, 267, 69},
        // A round flask.
        {6, 24, 34, 24, 44, 34, 70, 57, 105, 68, 150, 70, 200, 67, 235, 57, 255, 43, 267, 30},
        // A jar with a wide mouth.
        {6, 46, 22, 46, 28, 52, 38, 66, 48, 69, 267, 69},
        // A gourd: small bulb over a large one.
        {6, 22, 20, 24, 34, 42, 56, 55, 78, 55, 98, 49, 116, 53, 140, 65, 180, 70, 222, 68, 250, 55, 267, 38},
        // Two bulbs that can stand either way up.
        {5, 60, 34, 69, 84, 69, 110, 60, 128, 46, 136, 43, 144, 46, 162, 60, 188, 69, 238, 69, 268, 60},
        // Wide below, like a decanter.
        {6, 23, 40, 23, 60, 31, 96, 50, 140, 64, 180, 70, 236, 70, 267, 68},
        // Wide above, narrow foot.
        {6, 30, 24, 30, 36, 44, 56, 66, 80, 70, 120, 69, 170, 61, 220, 51, 267, 46},
        // A straight drum closed at both ends.
        {5, 70, 268, 70},
        // Stepped shoulders.
        {6, 37, 20, 37, 27, 46, 34, 47, 50, 66, 58, 69, 267, 69},
        // A thin neck on a square bottle.
        {6, 18, 30, 18, 42, 30, 52, 62, 60, 69, 267, 69},
        // A wide lip and a short waist.
        {6, 58, 14, 58, 26, 48, 34, 48, 50, 66, 60, 69, 267, 69},
    };

    public static float[] half(int kind) {
        float[] l = LINE[kind], out = new float[Sim.H];
        int n = l.length / 2;
        for (int y = 0; y < Sim.H; y++) {
            if (y < l[0] || y > l[n * 2 - 2]) { out[y] = -1; continue; }
            int k = 0;
            while (k < n - 2 && y > l[k * 2 + 2]) k++;
            float y0 = l[k * 2], y1 = l[k * 2 + 2], a = l[k * 2 + 1], b = l[k * 2 + 3], t = (y - y0) / (y1 - y0);
            float ma = k == 0 ? (b - a) / (y1 - y0) : slope(l, k), mb = k == n - 2 ? (b - a) / (y1 - y0) : slope(l, k + 1), h = y1 - y0;
            float t2 = t * t, t3 = t2 * t;
            out[y] = Math.min(70.4f, (2 * t3 - 3 * t2 + 1) * a + (t3 - 2 * t2 + t) * h * ma + (-2 * t3 + 3 * t2) * b + (t3 - t2) * h * mb);
        }
        // The foot is rounded, and so is the top of a bottle that turns over.
        float r = 16, foot = 267.4f;
        for (int y = 0; y < Sim.H; y++) {
            for (int k = 0; k < (turns(kind) ? 2 : 1); k++) {
                float d = k == 0 ? y - (foot - r) : 5.6f + r - y;
                if (d > 0 && out[y] > 0) out[y] = Math.max(2, out[y] - r + (float) Math.sqrt(Math.max(0, r * r - d * d)));
            }
        }
        return out;
    }
    /** Never overshoots: flat at a turn, otherwise the gentler of both sides. */
    private static float slope(float[] l, int k) {
        float p = (l[k * 2 + 1] - l[k * 2 - 1]) / (l[k * 2] - l[k * 2 - 2]), q = (l[k * 2 + 3] - l[k * 2 + 1]) / (l[k * 2 + 2] - l[k * 2]);
        return p * q <= 0 ? 0 : 2 * p * q / (p + q);
    }
    /** Bottles that are closed at both ends and may be turned over. */
    public static boolean turns(int kind) { return kind == 4 || kind == 7; }
}
