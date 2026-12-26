package umber.gfx;

/** Colours as 0xRRGGBB. */
public final class Tint {
    private Tint() { }

    public static int rgb(float r, float g, float b) {
        return clip(r) << 16 | clip(g) << 8 | clip(b);
    }

    private static int clip(float v) { return v < 0 ? 0 : v > 255 ? 255 : (int) (v + 0.5f); }

    public static int mix(int a, int b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        return rgb((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t, (a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t,
            (a & 255) + ((b & 255) - (a & 255)) * t);
    }

    public static int times(int a, float k) {
        return rgb((a >> 16 & 255) * k, (a >> 8 & 255) * k, (a & 255) * k);
    }

    /** A place on a list of colours, 0 to 1. */
    public static int ramp(int[] c, float t) {
        t = Math.max(0, Math.min(0.9999f, t)) * (c.length - 1);
        int i = (int) t;
        return mix(c[i], c[i + 1], t - i);
    }

    /** Shadow, dark, middle, light and highlight of one paint. */
    public static int[] paint(int base) {
        return new int[]{mix(times(base, 0.26f), 0x231A3C, 0.5f), mix(times(base, 0.58f), 0x3A2E5C, 0.25f), base,
            mix(times(base, 1.18f), 0xFFDFA8, 0.28f), mix(base, 0xFFF4DC, 0.72f)};
    }
}
