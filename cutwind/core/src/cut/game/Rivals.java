package cut.game;

import cut.sim.Duel;
import cut.sim.Kite;
import cut.sim.Pilot;

/** The thirty rivals, five in each place, and what the wind does there. */
public final class Rivals {
    public static final int PLACES = 6, EACH = 5, ALL = PLACES * EACH;
    /** For each: shape, paper, tail, the way it fights. The second line of a pair flies at its side. */
    private static final int[][] WHO = {
        {0, 1, 0, 0}, {3, 1, 1, 0}, {0, 13, 2, 2}, {2, 1, 0, 1}, {1, 13, 1, 3},
        {3, 1, 2, 0}, {5, 13, 0, 3}, {2, 1, 3, 4}, {0, 13, 1, 1}, {4, 1, 4, 2},
        {1, 13, 0, 3}, {4, 1, 2, 4}, {3, 13, 1, 1}, {6, 1, 3, 2}, {2, 13, 4, 0},
        {5, 1, 1, 3}, {0, 13, 3, 1}, {6, 1, 2, 4}, {1, 1, 4, 2}, {6, 13, 5, 0},
        {4, 13, 3, 1}, {3, 1, 5, 3}, {1, 13, 2, 2}, {2, 1, 1, 4}, {5, 13, 5, 3},
        {0, 9, 4, 1}, {4, 7, 5, 4}, {5, 9, 3, 3}, {7, 7, 1, 2}, {7, 9, 5, 0},
    };
    /** Rivals who bring a second kite. */
    private static final int[] PAIRS = {12, 14, 19, 23, 26, 29};

    static int shape(int r) { return WHO[r][0]; }
    static int paper(int r) { return WHO[r][1]; }
    static int tail(int r) { return WHO[r][2]; }
    static boolean pair(int r) { for (int p : PAIRS) if (p == r) return true; return false; }
    static int place(int r) { return r / EACH; }
    /** Kites to cut to win. */
    static int cuts(int r) { return r % EACH == EACH - 1 && r > 4 ? 3 : 2; }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }

    /** How good rival r is, 0 to 1. ease: 0 for as meant; each lost match and the gentle setting raise it. */
    public static float skill(int r, float ease) {
        float s = r == 0 ? 0 : 0.08f + 0.53f * (float) Math.pow(r / 29f, 1.05f);
        return Math.max(0, Math.min(1.25f, s - ease * 0.09f));
    }

    /** Sets a rival's kite and pilot. */
    public static void set(int r, float ease, Kite k, Pilot p) {
        float s = skill(r, ease);
        Gear.fit(k, shape(r), Math.min(6, r / 5));
        // From dozing to sharp.
        p.think = mix(1.1f, 0.20f, Math.min(1, (float) Math.pow(s, 0.7f)));
        p.ahead = mix(0.35f, 0.7f, Math.min(1, s * 1.2f));
        p.shaky = mix(1.1f, 0.12f, Math.min(1, (float) Math.pow(s, 0.6f)));
        p.idle = mix(0.62f, 0.02f, Math.min(1, (float) Math.pow(s, 0.6f)));
        p.strong = mix(0.7f, 1, Math.min(1, s * 2.5f));
        p.high = 0;
        p.bold = p.wary = 1;
        p.near = 0.05f;
        // The better ones keep just below you, and climb above you when you hide low.
        p.plan = Math.min(1, s * 2.2f);
        switch (WHO[r][3]) {
            case 1: p.high = -0.5f; break;
            case 2: p.high = 0.3f; break;
            case 3: p.bold = 1.4f; p.wary = 0.55f; p.near = 0.09f; break;
            case 4: p.bold = 0.85f; p.wary = 1.5f; p.near = 0.03f; break;
            default:
        }
        // The first few lines part easily.
        k.tough *= mix(0.55f, 1, Math.min(1, s * 3));
        if (r == 0) k.bite *= 0.5f;
        if (r == 28) k.tough *= 0.85f;
        if (shape(r) == 6) k.tough *= 0.72f;
        if (pair(r)) { k.tough *= 0.55f; k.bite *= 0.55f; }
    }

    static void wind(int r, Duel d) { blow(place(r), r % EACH, d); }

    static void blow(int place, int step, Duel d) {
        d.side = d.gusts = d.whirl = 0;
        switch (place) {
            case 1: d.gusts = 7 + step; break;
            case 2: d.gusts = step == 1 || step == 3 ? 6 : 0; break;
            case 3: d.side = step % 2 == 0 ? 3 : -3; d.gusts = step > 2 ? 7 : 0; break;
            case 4: d.whirl = step % 2 == 0 ? 13 : -13; d.whirlWide = 1.5f + step * 0.1f; break;
            case 5: d.gusts = step % 2 == 0 ? 9 : 0; d.whirl = step % 2 == 1 || step == 4 ? 12 : 0; d.side = step == 3 ? -2 : 0; break;
            default:
        }
    }

    private Rivals() { }
}
