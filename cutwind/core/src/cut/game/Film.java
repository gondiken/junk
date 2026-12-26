package cut.game;

import cut.sim.Duel;
import cut.sim.Kite;

/** The last seconds of a fight, kept so that the moment that decided it can be shown again, slowly. */
final class Film {
    private static final int N = 420, EACH = 8, PAIR = 7;
    private final float[][] f = new float[N][];
    private final float[] at = new float[N];
    private int n;
    private final int kites;
    /** Whether the rival knew the player's moves at the moment shown. */
    boolean knew;

    Film(int kites) {
        this.kites = kites;
        for (int i = 0; i < N; i++) f[i] = new float[kites * EACH + kites * PAIR + 1];
    }

    void clear() { n = 0; }

    /** time: seconds of the fight. */
    void keep(Duel d, float time, float[] burst, int[] of, float[] force, float[] clink, boolean knew) {
        float[] o = f[n % N];
        at[n % N] = time;
        n++;
        int p = 0;
        for (Kite k : d.kites) { o[p++] = k.x; o[p++] = k.y; o[p++] = k.vx; o[p++] = k.vy; o[p++] = k.a; o[p++] = k.taut; o[p++] = k.strands; o[p++] = k.cut ? 1 : 0; }
        for (int j = 0; j < kites; j++) { o[p++] = d.cross[j] ? 1 : 0; o[p++] = d.atX[j]; o[p++] = d.atY[j]; o[p++] = burst[j]; o[p++] = of[j]; o[p++] = force[j]; o[p++] = clink[j]; }
        o[p] = knew ? 1 : 0;
    }

    float first() { return n == 0 ? 0 : at[Math.max(0, n - N) % N]; }
    float last() { return n == 0 ? 0 : at[(n - 1) % N]; }

    /** When the cutting that fits this reason was strongest; -1 if it can't be shown. */
    float moment(int why) {
        boolean lost = why >= Why.HELD;
        int from = Math.max(0, n - N), best = -1;
        float most = 0;
        for (int i = from + 6; i < n - 6; i++) for (int j = 1; j < kites; j++) {
            float[] o = f[i % N];
            int me = 0, it = j * EACH, pair = kites * EACH + j * PAIR;
            if (o[pair] == 0 || why == Why.READ && o[o.length - 1] == 0) continue;
            int hurt = lost ? me : it, by = lost ? it : me;
            float much = f[(i - 6) % N][hurt + 6] - f[(i + 6) % N][hurt + 6];
            // How far down the line it was, from the kite that was hurt.
            float line = far(o[hurt], o[hurt + 1], lost ? 2.35f : 7.65f, 2.5f), down = far(o[hurt], o[hurt + 1], o[pair + 1], o[pair + 2]) / line;
            boolean above = o[by + 1] > o[hurt + 1] + 0.4f && down < 0.4f, low = down > 0.5f;
            if ((why == Why.OVER || why == Why.THEY_ABOVE) && !above || (why == Why.LOW || why == Why.THEY_LOW) && !low) continue;
            if (much > most) { most = much; best = i; }
        }
        return most < 0.05f ? -1 : at[best % N];
    }

    private static float far(float x, float y, float u, float v) { return (float) Math.sqrt((x - u) * (x - u) + (y - v) * (y - v)); }

    /** Puts everything where it was at this time. */
    void show(Duel d, float time, float[] burst, int[] of, float[] force, float[] clink) {
        int i = Math.max(0, n - N);
        while (i < n - 1 && at[i % N] < time) i++;
        float[] o = f[i % N];
        int p = 0;
        for (Kite k : d.kites) { k.x = o[p++]; k.y = o[p++]; k.vx = o[p++]; k.vy = o[p++]; k.a = o[p++]; k.taut = o[p++]; k.strands = o[p++]; k.cut = o[p++] > 0; if (!k.cut) k.lay(); }
        for (int j = 0; j < kites; j++) { d.cross[j] = o[p++] > 0; d.atX[j] = o[p++]; d.atY[j] = o[p++]; burst[j] = o[p++]; of[j] = (int) o[p++]; force[j] = o[p++]; clink[j] = o[p++]; }
        knew = o[p] > 0;
    }
}
