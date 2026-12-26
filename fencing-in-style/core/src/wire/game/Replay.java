package wire.game;

import wire.gfx.*;
import wire.sim.*;

/** Shows once more, slowly, how a touch came about, and stops at the moment that decided it. */
final class Replay {
    private static final int N = 260; private final float[][][] old = new float[N][2][]; private final double[] at = new double[N]; private final float[] cx = new float[N]; private int n;
    private final float[][] now = new float[2][]; private double tau, key, end, begin; private float held, x, y, size, wind, close, seen; private int why, who; boolean on;
    /** How long it stops, and how fast it runs. */
    private static final float HOLD = 1.15f;

    void clear() { n = 0; on = false; }
    /** Keeps how both stand at this moment of the duel. */
    void keep(Duel d, Body[] b, float view) {
        if (n > 0 && d.clock <= at[(n - 1) % N]) return; int i = n++ % N; at[i] = d.clock; cx[i] = view; for (int k = 0; k < 2; k++) old[i][k] = b[k].keep(old[i][k]);
    }
    void start(Duel d, Body[] b, int who) {
        if (n < 20) return; double first = at[Math.max(0, n - N) % N], last = at[(n - 1) % N]; why = d.why; this.who = who; end = last; key = Math.max(first, Math.min(last - 0.02, d.whyAt)); if (why == Duel.LINE || why == Duel.DOWN || why == Duel.BOTH) key = last - 0.02; begin = Math.max(first, key - 0.50); tau = last; held = wind = close = 0; seen = Float.NaN; on = true; for (int k = 0; k < 2; k++) now[k] = b[k].keep(now[k]);
    }
    void stop(Body[] b) { if (!on) return; on = false; for (int k = 0; k < 2; k++) b[k].set(now[k], now[k], 0); }
    boolean holds() { return on && wind >= 1 && tau >= key && held < HOLD; }
    /** Whether the reason has been reached and may be told. */
    boolean tells() { return on && wind >= 1 && tau >= key; }
    /** Sets both figures as they stood; returns where the view was. */
    float step(float dt, Body[] b) {
        // Time runs back first, quickly, from where they stand now.
        if (wind < 1) { wind = Math.min(1, wind + dt / 0.38f); float k = Math.max(0, wind - 0.25f) / 0.75f; k = k * k * (3 - 2 * k); tau = end + (begin - end) * k; if (wind < 0.25f) { for (int j = 0; j < 2; j++) b[j].set(now[j], old[(n - 1) % N][j], wind / 0.25f); return seen = cx[(n - 1) % N]; } }
        else if (close > 0) { close += dt / 0.14f; if (close >= 1) { stop(b); return Float.NaN; } for (int j = 0; j < 2; j++) b[j].set(old[(n - 1) % N][j], now[j], close); return seen; }
        else if (tau >= key && held < HOLD) { held += dt; tau = key; } else { double t = tau + dt * (tau < key ? 0.45 : 0.60); if (tau < key && t >= key) t = key; tau = t; } if (tau >= end) { tau = end; close = 0.01f; }
        int i = Math.max(0, n - N); while (i < n - 2 && at[(i + 1) % N] <= tau) i++; int p = i % N, q = (i + 1) % N; float t = (float) Math.max(0, Math.min(1, (tau - at[p]) / Math.max(1e-6, at[q] - at[p]))); for (int k = 0; k < 2; k++) b[k].set(old[p][k], old[q][k], t); return seen = cx[p] + (cx[q] - cx[p]) * t;
    }
    /** Rings what decided it. */
    void draw(Wire v, Body[] b, Duel d, int gold) {
        if (!holds()) return; Body won = b[who > 1 ? 0 : who], lost = b[who > 1 ? 1 : 1 - who]; size = 0.26f;
        switch (why) {
            case Duel.PARRIED: x = won.handX * 0.5f + won.tipX * 0.5f; y = won.handY * 0.5f + won.tipY * 0.5f; break;
            case Duel.MISSED: x = lost.tipX; y = lost.tipY; break;
            case Duel.FOOLED: case Duel.EARLY: x = lost.handX * 0.45f + lost.tipX * 0.55f; y = lost.handY * 0.45f + lost.tipY * 0.55f; size = 0.34f; break;
            case Duel.CORNERED: x = lost.dir > 0 ? d.left : d.right; y = 0.10f; break;
            case Duel.WALKED: case Duel.BACKED: case Duel.HOPPED: x = lost.headX; y = 0.35f; size = 0.34f; break;
            case Duel.LATE: x = won.handX; y = won.handY; break;
            case Duel.BOTH: x = (won.handX + lost.handX) / 2; y = (won.handY + lost.handY) / 2; size = 0.40f; break;
            default: x = won.tipX; y = won.tipY;
        }
        float k = Math.min(1, held * 5), z = 0.62f, r = size * (1.7f - 0.7f * k * (2 - k)); v.warp = null; v.sides = 6; v.sub = 3; v.color(gold, 0.8f); v.ring(x, y, z, r, 0.014f, 0, 0);
    }
}
