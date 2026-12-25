package farpost;

/** Small maths helpers shared by everything. */
public final class U {
    private U() {}
    public static final float PI = (float) Math.PI, TAU = PI * 2;

    public static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    public static int clampi(int v, int a, int b) { return v < a ? a : (v > b ? b : v); }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    public static float len(float x, float y) { return (float) Math.sqrt(x * x + y * y); }
    public static float dist(float x0, float y0, float x1, float y1) { return len(x1 - x0, y1 - y0); }
    public static float sin(float a) { return (float) Math.sin(a); }
    public static float cos(float a) { return (float) Math.cos(a); }
    public static float atan2(float y, float x) { return (float) Math.atan2(y, x); }
    public static float sqrt(float a) { return (float) Math.sqrt(a); }
    public static float abs(float a) { return a < 0 ? -a : a; }
    public static float min(float a, float b) { return a < b ? a : b; }
    public static float max(float a, float b) { return a > b ? a : b; }
    public static float exp(float a) { return (float) Math.exp(a); }

    /** Frame-rate independent smoothing factor. */
    public static float ease(float rate, float dt) { return 1f - (float) Math.exp(-rate * dt); }

    public static float smooth(float a, float b, float v) {
        float t = clamp((v - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Wrap to -PI..PI. */
    /** What is left over, never below 0. */
    public static float mod(float a, float b) { float r = a % b; return r < 0 ? r + b : r; }
    public static float wrap(float a) {
        while (a > PI) a -= TAU;
        while (a < -PI) a += TAU;
        return a;
    }

    public static float turn(float from, float to, float max) {
        float d = wrap(to - from);
        return wrap(from + clamp(d, -max, max));
    }

    /** Distance from point p to the segment a-b. */
    public static float segDist(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float l2 = dx * dx + dy * dy;
        float t = l2 < 1e-6f ? 0 : clamp(((px - ax) * dx + (py - ay) * dy) / l2, 0, 1);
        return dist(px, py, ax + dx * t, ay + dy * t);
    }

    public static int mix(int c0, int c1, float t) {
        int r = (int) lerp((c0 >> 16) & 255, (c1 >> 16) & 255, t);
        int g = (int) lerp((c0 >> 8) & 255, (c1 >> 8) & 255, t);
        int b = (int) lerp(c0 & 255, c1 & 255, t);
        return (r << 16) | (g << 8) | b;
    }

    public static float colorDist(int a, int b) {
        float r = ((a >> 16) & 255) - ((b >> 16) & 255);
        float g = ((a >> 8) & 255) - ((b >> 8) & 255);
        float bl = (a & 255) - (b & 255);
        return (float) Math.sqrt(0.30f * r * r + 0.59f * g * g + 0.11f * bl * bl);
    }

    public static float luma(int c) {
        return (0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255)) / 255f;
    }
}
