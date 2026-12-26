package shine.gfx;

/** Bones of a figure and how it moves. The same sums as pose() in art/figure.py. */
public final class Rig {
    public static final int HIP = 0, CHEST = 1, HEAD = 2, ARU = 3, ARL = 4, ALU = 5, ALL = 6, LRU = 7, LRL = 8, LLU = 9, LLL = 10, SKR = 11, SKL = 12, CLK = 13, PROP = 14, VEIL = 15;
    private static final float[] JX = {0, 0, 0, .25f, .36f, -.25f, -.36f, .11f, .12f, -.11f, -.12f, .12f, -.12f, 0, .42f, 0}, JY = {1.10f, 1.25f, 1.78f, 1.66f, 1.30f, 1.66f, 1.30f, 1.05f, .56f, 1.05f, .56f, 1.05f, 1.05f, 1.62f, .98f, 1.95f};
    private static final int[] UP = {-1, 0, 1, 1, 3, 1, 5, 0, 7, 0, 9, 0, 0, 1, 4, 2};
    private static final int[] ORDER = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};
    public final float[] a = new float[16], m = new float[64], turn = new float[16];
    public float dx, dy;
    /** Cloth and hair follow the body late. */
    private float sway, swayV, lastX, lastY; private boolean fresh = true;
    public float t;
    public int kind; // offset, so that nobody moves in step

    public void solve() {
        for (int b : ORDER) {
            float X, Y, r = a[b]; int p = UP[b];
            if (p < 0) { X = JX[b] + dx; Y = JY[b] + dy; }
            else { float c = m[p * 4], s = m[p * 4 + 1]; X = m[p * 4 + 2] + c * JX[b] - s * JY[b]; Y = m[p * 4 + 3] + s * JX[b] + c * JY[b]; r += turn[p]; }
            turn[b] = r; float c = (float) Math.cos(r), s = (float) Math.sin(r);
            m[b * 4] = c; m[b * 4 + 1] = s; m[b * 4 + 2] = X - (c * JX[b] - s * JY[b]); m[b * 4 + 3] = Y - (s * JX[b] + c * JY[b]);
        }
    }
    /** Where a spot fixed to a bone is now. */
    public float x(int b, float px, float py) { return m[b * 4] * px - m[b * 4 + 1] * py + m[b * 4 + 2]; }
    public float y(int b, float px, float py) { return m[b * 4 + 1] * px + m[b * 4] * py + m[b * 4 + 3]; }

    private static float sin(float v) { return (float) Math.sin(v); }
    private final float[] want = new float[16];
    private float wdx, wdy;

    /** One step of time. walk: 0 to 1; phase moves with the ground covered; act: what the arms do; k: how far that has gone. */
    public void move(float dt, float x, float y, float walk, float phase, int act, float k, boolean hold, boolean still) {
        if (still) return; t += dt; float[] w = want; java.util.Arrays.fill(w, 0); float b = t + kind * 1.7f, s = sin(phase), c = sin(phase + 1.57f);
        // standing: weight shifts, breath, a look around
        float idle = 1 - walk; w[HIP] = .02f * sin(b * .7f) * idle; w[CHEST] = .025f * sin(b * 1.1f + 1) * idle - .04f * walk; w[HEAD] = .05f * sin(b * .45f + kind) * idle + .02f * s * walk;
        w[LRU] = .46f * s * walk; w[LLU] = -.46f * s * walk; w[LRL] = -(.10f + .55f * Math.max(0, c)) * walk; w[LLL] = -(.10f + .55f * Math.max(0, -c)) * walk;
        w[ALU] = .42f * s * walk - .06f + .03f * sin(b * 1.1f) * idle; w[ALL] = .12f + .22f * walk; w[ARU] = -.42f * s * walk + .06f; w[ARL] = .12f + .2f * walk;
        w[SKR] = .16f * s * walk; w[SKL] = .16f * s * walk; wdy = -.035f * walk * Math.abs(s) + .012f * sin(b * 1.1f) * idle; wdx = 0;
        if (hold) { w[ARU] = .28f + .06f * s * walk; w[ARL] = .78f + .05f * sin(b) * idle; w[PROP] = -1.06f - .05f * s * walk; }
        float e = k * k * (3 - 2 * k), p = sin(k * 3.1416f);
        switch (act) {
            case THROW: { float back = k < .3f ? k / .3f : Math.max(0, 1 - (k - .3f) * 4), fwd = k < .3f ? 0 : sin(Math.min(1, (k - .3f) / .7f) * 3.14f); w[ARU] += -.5f * back + .9f * fwd; w[ARL] += -.2f * back + .1f * fwd; w[PROP] += .55f * back - 1.0f * fwd; w[CHEST] += .16f * back - .22f * fwd; w[HIP] += .05f * back - .06f * fwd; break; }
            case CATCH: w[ARU] += .35f * p; w[CHEST] += .08f * p; w[PROP] += -.1f * p; wdy -= .04f * p; break;
            case HURT: w[CHEST] += .4f * p; w[HEAD] += .35f * p; w[ALU] -= 1.1f * p; w[LLU] -= .3f * p; wdx -= .12f * p; break;
            case REACH: w[ARU] = .4f + 1.0f * e; w[ARL] = .3f + .35f * e; w[ALU] = -.3f - 1.0f * e; w[ALL] = -.2f - .35f * e; w[CHEST] = -.08f * e; w[HEAD] = -.06f + .05f * sin(b * 2.3f); break;
            case KNEEL: w[HIP] = -.06f * e; wdy = -.42f * e; w[LRU] = 1.1f * e; w[LRL] = -1.5f * e; w[LLU] = -.2f * e; w[LLL] = -1.2f * e; w[CHEST] = -.22f * e; w[HEAD] = -.25f * e; w[ARU] = .5f * e; w[ARL] = .4f * e; w[ALU] = -.2f * e; break;
            case GIVE: w[ARU] = 1.15f * e; w[ARL] = .35f * e; w[CHEST] = -.10f * e; w[HEAD] = -.08f * e; break;
            case CHEER: { float h = Math.abs(sin(b * 5.2f)); w[ARU] = 2.3f * e + .2f * sin(b * 6); w[ARL] = .25f * e; w[ALU] = -2.2f * e + .2f * sin(b * 5.1f + 1); w[ALL] = -.3f * e; wdy = .10f * h * e; w[LRU] = .15f * h; w[LLU] = -.15f * h; w[HEAD] = .08f * sin(b * 4); break; }
            case WAVE: w[ARU] = 2.35f * e; w[ARL] = (.25f + .4f * sin(b * 8)) * e; w[HEAD] = -.06f * e; break;
            case LOOK: w[ARU] = .25f * e; w[ARL] = 0; w[HEAD] = .16f * e; w[CHEST] = .05f * e; break;
            case SHIELD: w[ARU] = .95f; w[ARL] = .5f; w[ALU] = .5f; w[ALL] = .9f; w[CHEST] = -.05f; break;
            case SAD: w[HEAD] = -.26f * e; w[CHEST] = -.12f * e; w[ARU] = .02f; w[ALU] = -.02f; break;
            case SIT: wdy = -.52f; w[LRU] = 1.35f; w[LRL] = -1.35f; w[LLU] = 1.2f; w[LLL] = -1.3f; w[SKR] = .75f; w[SKL] = .5f; w[CHEST] = -.10f + .02f * sin(b); w[ARU] = .7f; w[ARL] = .7f; w[ALU] = .55f; w[ALL] = .7f; w[HEAD] = -.22f + .05f * sin(b * .6f); break;
            case STRIKE: w[ARU] = 2.6f - 1.9f * e; w[ARL] = .4f; w[PROP] = -1.2f - .9f * e; w[CHEST] = .15f - .4f * e; break;
            case DRAG: w[CHEST] = .20f; w[ARU] = 1.0f; w[ARL] = .5f; w[ALU] = .9f; w[ALL] = .4f; w[HEAD] = .12f; break;
            case SING: w[ARU] = 1.2f + .15f * sin(b * 2.2f); w[ARL] = .5f; w[ALU] = -1.1f - .15f * sin(b * 1.9f); w[ALL] = -.4f; w[HEAD] = .12f + .06f * sin(b * 3); w[CHEST] = .06f; break;
            default:
        }
        // cloth
        float vx = fresh ? 0 : (x - lastX) / Math.max(dt, .001f), vy = fresh ? 0 : (y - lastY) / Math.max(dt, .001f); lastX = x; lastY = y; float goal = clamp(-vx * .085f + .03f * sin(b * 1.3f), -.5f, .5f);
        swayV += ((goal - sway) * 70 - swayV * 9) * Math.min(dt, .03f); sway += swayV * Math.min(dt, .03f);
        w[CLK] = sway * 1.0f + clamp(vy * .02f, -.1f, .1f); w[VEIL] = sway * .55f; w[SKR] += sway * .55f + .02f * sin(b * 1.7f); w[SKL] += sway * .55f - .02f * sin(b * 1.5f);
        float q = fresh ? 1 : 1 - (float) Math.exp(-dt * (act == THROW || act == HURT || act == STRIKE ? 34 : 15)); fresh = false;
        for (int i = 0; i < 16; i++) a[i] += (w[i] - a[i]) * (i == CLK || i == VEIL ? 1 : q); dx += (wdx - dx) * q; dy += (wdy - dy) * q;
    }
    public void jump() { fresh = true; sway = swayV = 0; }
    static float clamp(float v, float lo, float hi) { return v < lo ? lo : v > hi ? hi : v; }
    public static final int NONE = 0, THROW = 1, CATCH = 2, HURT = 3, REACH = 4, KNEEL = 5, GIVE = 6, CHEER = 7, WAVE = 8, LOOK = 9, SHIELD = 10, SAD = 11, SIT = 12, STRIKE = 13, DRAG = 14, SING = 15;
}
