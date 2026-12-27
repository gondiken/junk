package far.sim;

/**
 * How somebody plays the ball: which foot, which part of it, and how far the body has to turn for it. Every part of the foot can send the
 * ball one way only, straight out from itself, and hips turn only so far, so the choice follows from where the player is heading and where
 * the ball is to go. What is awkward for the body is awkward for the ball: less pace, less bend, a less steady line.
 */
public final class Touch {
    /** Names for what is being done; the exact place on the foot is in at. */
    public static final int LACES = 0, INSTEP = 1, INSIDE = 2, OUTSIDE = 3, TOE = 4, HEEL = 5, SOLE = 6, CHIP = 7, HEAD = 8, THIGH = 9;
    private static final float DEG = (float) Math.PI / 180, PI = (float) Math.PI;

    /** Ways of meeting a ball in the air: standing or running as usual, a volley, over one's own head lying in the air, or with the heels from behind. */
    public static final int PLAIN = 0, VOLLEY = 1, OVERHEAD = 2, SCORPION = 3;
    public int how, form;
    /** 1 for the right foot, -1 for the left. */
    public int foot = 1;
    /** Place on the foot, as the way it faces in degrees: 0 the laces, 90 the inside, -80 the outside, 180 the heel. */
    public float at;
    /** Way the body faces when the ball is struck. */
    public float face;
    /** Shares of the full pace and bend; how awkward it is, from 0 to 1. */
    public float pace = 1, curl = 1, hard;

    /** Places on the foot that are tried, and what each is worth: for a short pass, a long one, one through the air, a shot from near, one from far; then pace and bend. */
    private static final float[][] PARTS = {
        //at   short  long   air    near   far    pace   curl
        {90,   .00f,  .30f,  .60f,  .10f,  .80f,  .76f,  .80f},
        {75,   .02f,  .18f,  .32f,  .04f,  .50f,  .82f,  .95f},
        {60,   .07f,  .08f,  .10f,  .01f,  .26f,  .89f,  1.12f},
        {45,   .15f,  .03f,  .00f,  .00f,  .10f,  .94f,  1.18f},
        {30,   .23f,  .02f,  .02f,  .01f,  .04f,  .98f,  1.05f},
        {15,   .30f,  .05f,  .12f,  .03f,  .00f,  1.00f, .85f},
        {0,    .36f,  .10f,  .20f,  .06f,  .00f,  1.02f, .65f},
        {-20,  .28f,  .20f,  .30f,  .20f,  .16f,  .95f,  .80f},
        {-40,  .21f,  .26f,  .36f,  .26f,  .30f,  .88f,  .95f},
        {-60,  .15f,  .46f,  .70f,  .50f,  .70f,  .76f,  .70f},
        {-80,  .13f,  .80f,  1.2f,  .80f,  1.2f,  .62f,  .35f},
        {180,  .36f,  1.6f,  2.5f,  .75f,  2.0f,  .60f,  .12f},
        {160,  .42f,  1.7f,  2.5f,  .85f,  2.0f,  .56f,  .12f},
        {-160, .42f,  1.7f,  2.5f,  .85f,  2.0f,  .56f,  .12f}};

    /**
     * way: where the player is heading; sp: how fast; near: metres to the closest rival; room: how much there is to aim at, from 0 to 1; first: the ball is still coming; strong: the better
     * foot; len, to: how far and which way the ball goes; hint: a number that is this player's own, for habits.
     */
    public static Touch of(float way, float sp, float near, float room, boolean first, boolean still, int strong, float len, float to, float ballY, Kick k, float hint) {
        Touch best = new Touch();
        float t = wrap(to - way), least = 1e9f, lim = Math.max(0.1f, Flight.maxBend(len, k, false, Boots.PLAIN)), bend = clamp(k.bend / lim, -1, 1), press = clamp((3.0f - near) / 2.0f, 0, 1);
        if (still) t = 0;
        float far = k.shot ? clamp((len - 9) / 11, 0, 1) : clamp((len - 9) / 13, 0, 1), turned = 0;
        for (int side = -1; side <= 1; side += 2) for (float[] p : PARTS) {
            boolean heel = Math.abs(p[0]) > 120;
            // The way the foot points, then the least the body has to turn so that hip and leg can do that.
            float foot = t + p[0] * DEG * side;
            if (heel) foot = wrap(foot);
            float lo = side * foot - 72 * DEG, hi = side * foot + 38 * DEG;
            if (!heel) { lo = Math.max(lo, side * t - (p[0] < -50 ? 92 : 62) * DEG); hi = Math.min(hi, side * t + 98 * DEG); }
            if (lo > hi) continue;
            float turn = lo > 0 ? lo : hi < 0 ? -hi : 0, b = lo > 0 ? lo : hi < 0 ? hi : 0;
            float cost = k.lift && !k.shot ? p[3] : k.shot ? p[4] + (p[5] - p[4]) * far : p[1] + (p[2] - p[1]) * far;
            cost += 1.15f * (float) Math.pow(turn / (PI / 2), 1.4) * (0.75f + 0.05f * Math.min(8, sp) + 0.25f * press + (first ? 0.2f : 0));
            if (side != strong) cost += k.shot ? 0.26f : 0.17f;
            // Out to the right and back to the left is the inside of a right foot, or the outside of a left one.
            float want = bend * side, on = heel || p[0] == 0 ? 0 : p[0] > 0 ? 1 : -1;
            cost += Math.abs(want) * (on == 0 ? 0.35f : on * want < 0 ? 0.80f : on < 0 ? 0.34f : Math.abs(p[0]) > 70 ? 0.22f : 0);
            // And no foot can do the opposite: a ball that clearly bends is struck off its middle, on the side that turns it that way.
            if (Math.abs(want) > 0.18f && on * want <= 0) cost += 3 + Math.abs(want) + (on * want < 0 ? 1 : 0);
            if (ballY > 0.3f) cost += heel ? 1.5f : p[0] < -30 ? 0.4f : 0;
            // Everybody has favourites.
            cost += 0.07f * odd(hint * 7.3f + p[0] * 0.13f + side);
            if (cost < least) { least = cost; best.foot = side; best.at = p[0]; best.face = way + b * side; best.pace = p[6]; best.curl = p[7]; turned = turn; }
        }
        if (still) best.face += to - way;
        float a = Math.abs(best.at);
        best.how = a > 120 ? HEEL : best.at < -10 ? OUTSIDE : a < 20 ? LACES : a < 65 ? INSTEP : INSIDE;
        if (best.how == HEEL && !k.shot && len < 9 && (sp < 3.4f || odd(hint + 5) < 0.35f)) best.how = SOLE;
        if (k.lift && !k.shot && len < 15 && best.at >= 0 && best.at < 50) best.how = CHIP;
        // No room and no time: a jab with the toe.
        if (k.shot && best.how == LACES && len < 13 && near < 1.7f) { best.how = TOE; best.pace *= 0.93f; best.curl *= 0.4f; }
        boolean weak = best.foot != strong;
        if (still) { best.pace = Math.max(best.pace, 0.97f); return best; }
        best.hard = clamp(0.62f * turned / (110 * DEG) + (weak ? 0.12f : 0) + 0.34f * press + 0.12f * clamp((sp - 5) / 2.5f, 0, 1) + (a > 120 ? 0.22f : best.at < -10 ? 0.10f : 0) + (first ? 0.12f : 0) + (ballY > 0.3f ? 0.14f : 0) + 0.32f * (1 - room) - 0.10f, 0, 1);
        best.pace *= 1.03f - 0.16f * best.hard;
        best.curl *= 1 - 0.45f * best.hard;
        return best;
    }

    /** Taking a ball: face is the way it comes from, hard this player's habit; the body decides the rest when it gets there. */
    static Touch take(float fromX, float fromZ, float habit) {
        Touch t = new Touch();
        t.foot = 0; t.how = INSIDE; t.face = (float) Math.atan2(fromX, -fromZ); t.hard = habit;
        return t;
    }

    static float wrap(float a) { return a - Math.round(a / (2 * PI)) * 2 * PI; }
    private static float clamp(float a, float lo, float hi) { return Math.max(lo, Math.min(hi, a)); }
    private static float odd(float a) { int h = Math.round(a * 1000) * 374761393; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535f; }
}
