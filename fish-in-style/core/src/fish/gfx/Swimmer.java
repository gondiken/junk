package fish.gfx;

import fish.sim.*;

/** Draws a fish from its one print: it bends, turns, opens its mouth and rolls over. */
public final class Swimmer {
    private static final int N = 24;
    private final Brush b;
    private final float[] px = new float[N + 1], py = new float[N + 1], nx = new float[N + 1], ny = new float[N + 1], sh = new float[N + 1];
    private final float[] pz = new float[N + 1], yaw = new float[N + 1], round = new float[N + 1];
    /** Where the mouth of the fish drawn last is. */
    public float mouthX, mouthY;
    /** The bow of the fish drawn next, see Fish.bow; and whether only its mouth is wanted, without drawing. */
    public float over = 1;
    public boolean dry;
    /** Where the jaws part, as a share of the print's height, and how much each kind swings up and down as it swims. */
    private static final float[] JAW = new float[64], SWING = new float[64];
    static {
        java.util.Arrays.fill(JAW, 0.502f);
        java.util.Arrays.fill(SWING, 0.25f);
        JAW[Kind.STURGEON] = 0.507f;
        JAW[Kind.FLOUNDER] = 0.506f;
        SWING[Kind.EEL] = 2.2f;
        SWING[Kind.FLOUNDER] = 1.0f;
        SWING[Kind.BURBOT] = 0.7f;
        SWING[Kind.CATFISH] = 0.6f;
        SWING[Kind.OCTOPUS] = 0.5f;
        SWING[Kind.SQUID] = 0.2f;
    }

    public Swimmer(Brush b) { this.b = b; }

    /** Drawn this much higher, for the dark edge round a fish that swims in front of another. */
    public float stout = 1;

    /** gain, cover, bones as in Brush; fill 0..1 how far it has printed through. */
    public void draw(int kind, float x, float y, float size, float face, float want, float pitch, float roll, float beat, float power, float gape, float curl, float gain, float cover, float bones, float fill) {
        b.fishSheet(kind);
        boolean arms = kind == Kind.OCTOPUS || kind == Kind.SQUID;
        float turning = 1 - U.abs(face), step = 1024f / 900 / N, cp = U.cos(pitch), sp = U.sin(pitch);
        float ax = 0, ay = 0, az = 0, k = SWING[kind], thick = kind == Kind.FLOUNDER ? 0.02f : arms ? 0.06f : 0.075f;
        // In a turn the whole roundness of the body shows, and it is seen a little more from above, so that it reads as a bow and not a cut;
        // from below when its nose points down, or the bow and the slope would cancel out.
        float bow = U.sat(turning * 2.2f), above = (0.24f + 0.34f * bow) * over;
        if (!arms && kind != Kind.FLOUNDER) thick += 0.045f * bow;
        cover = U.mix(cover, 1, bow);
        // Along the body from the nose; the tail swings away from the eye and back, so it looks shorter and longer. A turning fish
        // bends like a C: the head comes round first, and the body follows it.
        for (int i = 0; i <= N; i++) {
            float l = 0.567f - i * step, back = U.sat(0.45f - l), th = power * (0.08f + 1.05f * back * back) * U.sin(beat - back * 5.2f);
            if (arms) th = 0;
            float turn = U.clamp(face + (want - face) * turning * 1.6f * U.clamp(l + 0.1f, -0.5f, 0.5f), -1, 1);
            float up = k * power * (0.10f + 0.9f * back) * 0.30f * U.sin(beat * 0.9f - back * (kind == Kind.EEL ? 9 : 4.4f)) + curl * back * 0.9f;
            float dx = turn * U.cos(th) * step, dy = up * step, side = (float) Math.sqrt(1 - turn * turn);
            if (arms) dx *= 1 + 0.10f * power * U.sin(beat - l * 3);
            if (i > 0) { ax -= dx; ay -= dy; az -= side * step; }
            px[i] = ax;
            py[i] = ay;
            pz[i] = az;
            yaw[i] = turn;
            round[i] = -want * thick * size * side * U.sat(1.15f - 1.1f * back);
            sh[i] = 1 + 0.30f * U.sin(th) * U.sat(back * 2);
        }
        int mid = N / 2;
        float mx = px[mid], my = py[mid] * 0.6f, mz = pz[mid], high = 0.5f * 512f / 900 * (1 - 0.30f * roll) * stout;
        for (int i = 0; i <= N; i++) {
            // Seen from a little above: what is farther away lies higher.
            float lx = px[i] - mx, ly = py[i] - my, along = (mid - i) * step, far = pz[i] - mz;
            px[i] = x + (lx * cp - ly * sp * yaw[i]) * size;
            py[i] = y + (along * sp + (ly - above * far) * cp) * size;
        }
        for (int i = 0; i <= N; i++) {
            int p = Math.max(0, i - 1), q = Math.min(N, i + 1);
            float dir = yaw[i] >= 0 ? 1 : -1, dx = px[p] - px[q], dy = py[p] - py[q], l = Math.max(1e-5f, U.len(dx, dy));
            // Seen end on, the back still points up.
            float gx = -dy / l * dir, gy = dx / l * dir, m = U.sat(U.abs(yaw[i]) * 2.2f - 1.0f);
            nx[i] = U.mix(-sp * yaw[i], gx, m) * high * size;
            ny[i] = U.mix(cp, gy, m) * high * size;
        }
        // A squid and an octopus have their mouths where the arms begin, a swordfish behind its sword.
        float lip = kind == Kind.SQUID ? 0.31f * N : kind == Kind.OCTOPUS ? 0.47f * N : kind == Kind.SWORDFISH ? 0.27f * N : 2.3f;
        int m0 = (int) lip;
        mouthX = U.mix(px[m0] + round[m0], px[m0 + 1] + round[m0 + 1], lip - m0);
        mouthY = U.mix(py[m0], py[m0 + 1], lip - m0);
        if (dry) return;
        // No spine and ribs in a squid: its own print stays, with only a hint of what is inside.
        if (arms) bones = Math.min(bones, 0.22f);
        b.cover = cover;
        b.bones = bones;
        b.fill = fill * 1.12f;
        b.flutter = 0.006f + 0.006f * power;
        b.phase = beat * 1.3f;
        int jaw = arms ? 0 : 4;
        for (int i = 0; i < N; i++) {
            float u0 = 1 - i / (float) N, u1 = 1 - (i + 1) / (float) N;
            if (i >= jaw) {
                // Only a turning body needs its roundness.
                int rows = turning > 0.01f ? 10 : 1;
                for (int r = 0; r < rows; r++) {
                    float v0 = r / (float) rows, v1 = (r + 1) / (float) rows;
                    at(i, u0, v0, 0, gain);
                    at(i, u0, v1, 0, gain);
                    at(i + 1, u1, v0, 0, gain);
                    at(i + 1, u1, v0, 0, gain);
                    at(i, u0, v1, 0, gain);
                    at(i + 1, u1, v1, 0, gain);
                }
            } else {
                float j = JAW[kind], open = U.sat((gape - 0.13f) * 1.15f) * (kind == Kind.SWORDFISH ? 0.12f : 1), g0 = open * (jaw - i) * 0.030f, g1 = open * (jaw - i - 1) * 0.030f;
                int rows = turning > 0.01f ? 5 : 1;
                for (int r = 0; r < rows * 2; r++) {
                    boolean top = r < rows;
                    float v0 = top ? j * r / rows : j + (1 - j) * (r - rows) / rows, v1 = top ? j * (r + 1) / rows : j + (1 - j) * (r + 1 - rows) / rows;
                    float o0 = top ? -g0 * 0.45f : g0, o1 = top ? -g1 * 0.45f : g1;
                    at(i, u0, v0, o0, gain);
                    at(i, u0, v1, o0, gain);
                    at(i + 1, u1, v0, o1, gain);
                    at(i + 1, u1, v0, o1, gain);
                    at(i, u0, v1, o0, gain);
                    at(i + 1, u1, v1, o1, gain);
                }
            }
        }
        b.plain();
    }

    private void at(int i, float u, float v, float shift, float gain) {
        float s = (v - 0.5f) * 2 + shift * 2;
        b.gain = gain * sh[i];
        b.along = 1 - i / (float) N;
        float o = (v - 0.5f) * 3.4f;
        b.corner(px[i] + nx[i] * s + round[i] * (float) Math.sqrt(Math.max(0, 1 - o * o)), py[i] + ny[i] * s, u, v);
    }
}
