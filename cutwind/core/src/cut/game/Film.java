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

    Film(int kites) {
        this.kites = kites;
        for (int i = 0; i < N; i++) f[i] = new float[kites * EACH + kites * PAIR];
    }

    void clear() { n = 0; }

    /** time: seconds of the fight. */
    void keep(Duel d, float time, float[] burst, int[] of, float[] force, float[] clink) {
        float[] o = f[n % N];
        at[n % N] = time;
        n++;
        int p = 0;
        for (Kite k : d.kites) { o[p++] = k.x; o[p++] = k.y; o[p++] = k.vx; o[p++] = k.vy; o[p++] = k.a; o[p++] = k.taut; o[p++] = k.strands; o[p++] = k.cut ? 1 : 0; }
        for (int j = 0; j < kites; j++) { o[p++] = d.cross[j] ? 1 : 0; o[p++] = d.atX[j]; o[p++] = d.atY[j]; o[p++] = burst[j]; o[p++] = of[j]; o[p++] = force[j]; o[p++] = clink[j]; }
    }

    float first() { return n == 0 ? 0 : at[Math.max(0, n - N) % N]; }
    float last() { return n == 0 ? 0 : at[(n - 1) % N]; }

    /** Puts everything where it was at this time. */
    void show(Duel d, float time, float[] burst, int[] of, float[] force, float[] clink) {
        int i = Math.max(0, n - N);
        while (i < n - 1 && at[i % N] < time) i++;
        float[] o = f[i % N];
        int p = 0;
        for (Kite k : d.kites) { k.x = o[p++]; k.y = o[p++]; k.vx = o[p++]; k.vy = o[p++]; k.a = o[p++]; k.taut = o[p++]; k.strands = o[p++]; k.cut = o[p++] > 0; if (!k.cut) k.lay(); }
        for (int j = 0; j < kites; j++) { d.cross[j] = o[p++] > 0; d.atX[j] = o[p++]; d.atY[j] = o[p++]; burst[j] = o[p++]; of[j] = (int) o[p++]; force[j] = o[p++]; clink[j] = o[p++]; }
    }
}
