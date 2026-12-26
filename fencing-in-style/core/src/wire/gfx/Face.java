package wire.gfx;

/** A face in profile, drawn with a few wires: one line for brow, nose, lips and chin, an eye, an ear, hair, and what grows or sits on it. */
public final class Face {
    public interface Put { void p(Wire w, float x, float y, float z); void bead(Wire w, float x, float y, float z, float r); }
    private Face() { }
    private static float sin(float a) { return (float) Math.sin(a); }
    private static float cos(float a) { return (float) Math.cos(a); }
    /** Noses: how far out, how high the tip, how long. */
    private static final float[][] NOSE = {{0.040f, 0.000f, 0}, {0.062f, -0.012f, 0.010f}, {0.034f, 0.016f, -0.008f}, {0.074f, 0.004f, 0.016f}, {0.052f, -0.024f, 0.014f}, {0.028f, 0.004f, -0.004f}, {0.088f, 0.022f, 0.004f}};

    /** Mood from -1 to 1. The head is about 0.27 tall round its own middle, looking along x. */
    public static void bend(Wire w, Put f, Look l, float mood, float clock, float R) {
        float[] n = NOSE[l.nose % NOSE.length]; float j = l.jaw * 0.02f, lip = 0.006f * mood; w.sub = 3;
        // The outline runs from the nape over the crown and down the face to the throat.
        w.begin(R * 0.95f); f.p(w, -0.070f, -0.085f, 0); f.p(w, -0.112f, -0.015f, 0); f.p(w, -0.106f, 0.070f, 0); f.p(w, -0.040f, 0.128f, 0); f.p(w, 0.040f, 0.118f, 0); f.p(w, 0.080f, 0.068f, 0); f.p(w, 0.080f, 0.034f, 0); // brow
        f.p(w, 0.082f + n[0] * 0.55f, 0.012f + n[1] * 0.6f, 0); f.p(w, 0.082f + n[0], -0.012f + n[1] - n[2], 0); f.p(w, 0.086f + n[0] * 0.25f, -0.028f - n[2], 0); f.p(w, 0.096f, -0.044f - n[2] * 0.7f, 0); f.p(w, 0.080f, -0.055f, 0); f.p(w, 0.094f, -0.068f, 0); f.p(w, 0.080f, -0.080f, 0); f.p(w, 0.090f + j, -0.104f, 0); f.p(w, 0.062f + j, -0.126f, 0); f.p(w, 0.010f, -0.108f, 0.02f); f.p(w, -0.035f, -0.060f, 0.05f); w.end(false);
        // Mouth: turns up or down with the mood.
        w.begin(R * 0.62f); f.p(w, 0.084f, -0.056f, 0.012f); f.p(w, 0.062f, -0.058f - Math.max(0, mood) * 0.006f, 0.045f); f.p(w, 0.034f, -0.058f + mood * 0.026f, 0.062f); w.end(false); if (mood > 0.45f) { w.begin(R * 0.55f); f.p(w, 0.084f, -0.064f, 0.012f); f.p(w, 0.062f, -0.082f, 0.045f); f.p(w, 0.034f, -0.058f + mood * 0.026f, 0.062f); w.end(false); }
        w.seed = w.seed / 100 * 100 + 95; // the grin has one wire more
        // Eye: a ring with a bead, which blinks; brow above it.
        float blink = (clock * 0.37f) % 1 > 0.965f ? 0.15f : 1, ex = 0.045f, ey = 0.026f, open = blink * (1 + 0.15f * Math.abs(mood)); w.begin(R * 0.55f); for (int i = 0; i < 8; i++) { float a = i * 0.7854f; f.p(w, ex + cos(a) * 0.021f, ey + sin(a) * 0.017f * open * (mood > 0.5f && sin(a) < 0 ? 0.5f : 1), 0.066f - cos(a) * 0.012f); } w.sub = 3; w.end(true);
        if (blink > 0.5f) f.bead(w, ex + 0.008f, ey - 0.003f * Math.max(0, -mood), 0.070f, R * 0.72f); w.seed = w.seed / 100 * 100 + 97; // whether it blinks or not
        w.begin(R * (0.75f + 0.25f * l.brow)); f.p(w, ex - 0.032f, ey + 0.034f + (mood < 0 ? mood * 0.016f : mood * 0.010f), 0.070f); f.p(w, ex - 0.002f, ey + 0.044f + 0.012f * Math.max(0, mood), 0.074f); f.p(w, ex + 0.030f, ey + 0.036f - Math.min(0, mood) * 0.018f, 0.052f); w.end(false);
        // Ear.
        w.begin(R * 0.62f); f.p(w, -0.030f, 0.030f, 0.088f); f.p(w, -0.050f, 0.034f, 0.098f); f.p(w, -0.056f, 0.006f, 0.098f); f.p(w, -0.038f, -0.020f, 0.090f); f.p(w, -0.030f, -0.004f, 0.090f); f.p(w, -0.042f, 0.012f, 0.094f); w.end(false);
        hair(w, f, l, clock, R); beard(w, f, l, R); hat(w, f, l, R); w.sub = 3;
    }
    private static void curl(Wire w, Put f, float x, float y, float z, float size, float turns, float from, float t) { w.begin(t); int n = (int) (turns * 8); for (int i = 0; i <= n; i++) { float a = from + i * 0.7854f, r = size * (0.25f + 0.75f * i / n); f.p(w, x + cos(a) * r, y + sin(a) * r, z); } w.sub = 3; w.end(false); }
    private static void hair(Wire w, Put f, Look l, float clock, float R) {
        float t = R * 0.62f;
        switch (l.hair) {
            case 1: for (int i = 0; i < 6; i++) { float a = 0.9f + i * 0.42f; curl(w, f, -0.01f + cos(a) * 0.125f, 0.015f + sin(a) * 0.125f, 0.03f * (i % 2 == 0 ? 1 : -1), 0.030f, 1.6f, a, t); } break; // curls
            case 2: for (int i = 0; i < 4; i++) { w.begin(t); float z = -0.05f + i * 0.034f; f.p(w, 0.070f, 0.105f, z); f.p(w, 0.0f, 0.142f + 0.006f * i, z); f.p(w, -0.090f, 0.100f, z); f.p(w, -0.125f, 0.0f, z); f.p(w, -0.122f - 0.01f * i, -0.090f, z); f.p(w, -0.150f, -0.130f + 0.008f * i, z); w.end(false); } break; // long and smooth
            case 3: curl(w, f, -0.115f, 0.105f, 0, 0.055f, 2.2f, 0, t * 1.1f); for (int i = 0; i < 3; i++) { w.begin(t); f.p(w, 0.066f, 0.102f, -0.04f + 0.04f * i); f.p(w, -0.01f, 0.136f, -0.04f + 0.04f * i); f.p(w, -0.085f, 0.112f, -0.02f + 0.02f * i); w.end(false); } break; // a bun
            case 4: for (int i = 0; i < 7; i++) { float a = 0.55f + i * 0.33f; w.begin(t); f.p(w, cos(a) * 0.110f - 0.012f, sin(a) * 0.112f + 0.012f, 0.02f - 0.04f * (i % 2)); f.p(w, cos(a + 0.06f) * 0.160f - 0.012f, sin(a + 0.06f) * 0.165f + 0.01f, 0.02f - 0.04f * (i % 2)); w.end(false); } break; // bristles
            case 5: w.begin(t); for (int i = 0; i <= 16; i++) f.p(w, -0.110f - 0.012f * sin(i * 1.57f) - 0.003f * i, 0.055f - i * 0.018f, 0.018f * cos(i * 1.57f)); w.end(false); w.begin(t); for (int i = 0; i <= 16; i++) f.p(w, -0.110f + 0.012f * sin(i * 1.57f) - 0.003f * i, 0.055f - i * 0.018f, -0.018f * cos(i * 1.57f)); w.end(false); for (int i = 0; i < 3; i++) { w.begin(t); f.p(w, 0.068f, 0.100f, -0.04f + 0.04f * i); f.p(w, -0.01f, 0.136f, -0.04f + 0.04f * i); f.p(w, -0.105f, 0.060f, 0); w.end(false); } break; // a plait
            case 6: w.begin(t * 1.1f); f.p(w, -0.10f, 0.02f, 0.03f); f.p(w, -0.06f, 0.118f, 0.03f); f.p(w, 0.03f, 0.130f, 0.02f); f.p(w, 0.10f, 0.150f, 0.01f); f.p(w, 0.125f, 0.120f, 0); f.p(w, 0.105f, 0.105f, 0); w.end(false); w.begin(t); f.p(w, -0.09f, 0.06f, 0.03f); f.p(w, -0.03f, 0.140f, 0.02f); f.p(w, 0.06f, 0.158f, 0.02f); f.p(w, 0.11f, 0.170f, 0); w.end(false); break; // a quiff
            case 7: curl(w, f, -0.075f, -0.02f, 0.07f, 0.030f, 1.6f, 1.5f, t); curl(w, f, -0.105f, 0.03f, 0.05f, 0.028f, 1.6f, 1.5f, t); break; // bald but for the sides
            default: for (int i = 0; i < 4; i++) { w.begin(t); float z = -0.045f + i * 0.03f; f.p(w, 0.072f + 0.006f * i, 0.092f, z); f.p(w, 0.020f, 0.138f, z); f.p(w, -0.055f, 0.138f, z); f.p(w, -0.112f, 0.075f - 0.02f * i, z); w.end(false); }
        }
    }
    private static void beard(Wire w, Put f, Look l, float R) {
        float t = R * 0.62f;
        switch (l.beard) {
            case 1: w.begin(R * 0.75f); f.p(w, 0.098f, -0.036f, 0); f.p(w, 0.085f, -0.050f, 0.040f); f.p(w, 0.050f, -0.052f, 0.075f); f.p(w, 0.028f, -0.030f, 0.085f); f.p(w, 0.040f, -0.018f, 0.085f); w.end(false); break; // a curled moustache
            case 2: for (int i = 0; i < 5; i++) { w.begin(t); float x = 0.085f - i * 0.024f; f.p(w, x, -0.100f + i * 0.006f, 0.01f + i * 0.012f); f.p(w, x + 0.012f, -0.140f + i * 0.005f, 0.01f + i * 0.012f); f.p(w, x + 0.004f, -0.175f + i * 0.014f, 0.01f + i * 0.01f); w.end(false); } break; // a full beard
            case 3: w.begin(t * 1.1f); f.p(w, 0.074f, -0.118f, 0.012f); f.p(w, 0.100f, -0.150f, 0); f.p(w, 0.112f, -0.185f, 0); f.p(w, 0.086f, -0.150f, -0.01f); f.p(w, 0.058f, -0.122f, -0.012f); w.end(false); break; // a pointed one
            case 4: for (int i = 0; i < 4; i++) { w.begin(t); f.p(w, 0.100f - i * 0.012f, -0.036f, 0.01f + 0.018f * i); f.p(w, 0.102f - i * 0.014f, -0.062f, 0.015f + 0.02f * i); w.end(false); } break; // a brush
            default:
        }
    }
    private static void hat(Wire w, Put f, Look l, float R) {
        if (l.hat == 0) return; float t = R * 0.8f; w.color(l.color, 0.5f);
        switch (l.hat) {
            case 1: brim(w, f, 0.145f, 0.110f, 0.0f, t); brim(w, f, 0.085f, 0.120f, 0, t * 0.8f); w.begin(t); f.p(w, -0.095f, 0.115f, 0); f.p(w, -0.098f, 0.270f, 0); f.p(w, 0.072f, 0.270f, 0); f.p(w, 0.070f, 0.115f, 0); w.sub = 3; w.end(false); brim(w, f, 0.085f, 0.265f, 0, t * 0.8f); break; // top hat
            case 2: w.begin(t); f.p(w, -0.115f, 0.060f, 0); f.p(w, -0.100f, 0.140f, 0); f.p(w, -0.150f, 0.190f, 0); f.p(w, -0.020f, 0.190f, 0); f.p(w, 0.085f, 0.110f, 0); f.p(w, 0.0f, 0.100f, 0.06f); f.p(w, -0.08f, 0.070f, 0.05f); w.end(true); f.bead(w, -0.045f, 0.205f, 0, 0.012f); break; // beret
            case 3: w.begin(t); for (int i = 0; i <= 10; i++) f.p(w, -0.095f + i * 0.018f, 0.105f + (i % 2 == 1 ? 0.085f : 0) - 0.004f * Math.abs(i - 5), 0.03f); w.sub = 1; w.end(false); w.sub = 3; brim(w, f, 0.095f, 0.103f, 0, t); for (int i = 1; i < 10; i += 2) f.bead(w, -0.095f + i * 0.018f, 0.198f, 0.03f, 0.010f); break; // crown
            case 4: brim(w, f, 0.175f, 0.095f, 0.02f, t); w.begin(t); f.p(w, -0.100f, 0.095f, 0); f.p(w, -0.060f, 0.185f, 0); f.p(w, 0.030f, 0.185f, 0); f.p(w, 0.075f, 0.095f, 0); w.end(false); break; // straw hat
            case 5: w.begin(t); f.p(w, -0.108f, 0.070f, 0.03f); f.p(w, -0.060f, 0.140f, 0.03f); f.p(w, 0.030f, 0.142f, 0.03f); f.p(w, 0.084f, 0.080f, 0.03f); f.p(w, 0.150f, 0.072f, 0.02f); f.p(w, 0.084f, 0.074f, 0.04f); f.p(w, -0.03f, 0.080f, 0.09f); w.end(true); break; // cap
            case 6: curl(w, f, -0.075f, 0.150f, 0.02f, 0.040f, 1.4f, 0, t); curl(w, f, -0.120f, 0.140f, 0.02f, 0.040f, 1.4f, 3, t); f.bead(w, -0.098f, 0.142f, 0.02f, 0.013f); break; // bow
            case 7: w.begin(t); f.p(w, -0.110f, 0.080f, 0); f.p(w, 0.010f, 0.330f, 0); f.p(w, 0.085f, 0.095f, 0); w.sub = 1; w.end(true); w.sub = 3; f.bead(w, 0.010f, 0.340f, 0, 0.018f); brim(w, f, 0.095f, 0.095f, 0, t * 0.8f); break; // cone
            default:
        }
        w.color(l.metal, l.polish);
    }
    private static void brim(Wire w, Put f, float r, float y, float tilt, float t) { w.begin(t); for (int i = 0; i < 10; i++) { float a = i * 0.62831853f; f.p(w, -0.012f + cos(a) * r, y + tilt * cos(a), sin(a) * r * 0.9f); } w.sub = 3; w.end(true); }
}
