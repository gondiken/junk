package umber.sim;

import java.util.List;

/**
 * The climber: a body with weight that hangs from, and stands on, whatever its four limbs hold.
 *
 * Every step the muscles ask for the forces that would bring the body to a good posture, the holds give what they can in the
 * directions they can, and the body moves by what it actually gets. Leaning, swinging, barn-dooring and slipping all follow from
 * that. Lengths are metres, weight is 1, gravity is real.
 */
public final class Climber {
    public static final float G = 9.81f, DT = 1 / 240f;
    public static final float ARM = 0.70f, LEG = 0.92f;
    /** From the centre of mass to the shoulders and the hips, along the back; and half their widths. */
    public static final float UP = 0.33f, DOWN = 0.13f, SHOULDER = 0.17f, HIP = 0.09f;
    private static final float INERTIA = 0.055f;
    public static final int ON = 0, DRAG = 1, REACH = 2, FREE = 3;

    public final class Limb {
        public final int index;
        public final boolean foot;
        public int state = FREE;
        public Hold hold, last;
        /** The point on the hold, measured from its middle. */
        float grip;
        public float x, y;
        private float vx, vy;
        /** Where the finger wants it. */
        public float wantX, wantY;
        /** The force the hold gives now, and that as a share of what it could give. */
        public float fx, fy, strain;
        /** 0 is fresh; at 1 the limb slips off. */
        public float slipping;
        /** How spent the arm is: 0 fresh, 1 empty. It fills by pulling, more on a poor hold, and drains whenever the legs carry the weight. */
        public float tired;
        private float since;
        /** A hand that was in the water holds less until it has dried: 1 wet, 0 dry. */
        public float wet;
        /** A hand that caught the hold at full stretch: how much further than an arm it still is, for a moment. */
        float slack;

        Limb(int i) {
            index = i;
            foot = i > 1;
        }

        /** The share of its strength an arm still has. */
        float left() { return foot ? 1 : (1 - 0.68f * Hold.ramp(tired, 0.5f, 1f)) * (1 - 0.22f * wet); }
        public boolean on() { return state == ON; }
        public float gripX() { return hold.x + grip; }
        public float gripY() { return hold.y; }
        float length() { return foot ? LEG : ARM; }
        float side() { return index % 2 == 0 ? -1 : 1; }
        /** The shoulder or hip it hangs from, for a body at (cx, cy) tilted by angle a. */
        float rootX(float cx, float a) { return cx + side() * (foot ? HIP : SHOULDER) * cos(a) - (foot ? -DOWN : UP) * sin(a); }
        float rootY(float cy, float a) { return cy + side() * (foot ? HIP : SHOULDER) * sin(a) + (foot ? -DOWN : UP) * cos(a); }
        public float rootX() { return rootX(x0(), turn); }
        public float rootY() { return rootY(cy, turn); }
        private float x0() { return cx; }
    }

    /** What just happened, for sound, touch and paint. */
    public interface Listener {
        void grabbed(Limb l, float speed);
        void slipped(Limb l);
        void caught(float speed);
        void leapt();
        /** A crust gave way. */
        void crumbled(Hold h);
    }

    public final Limb[] limbs = {new Limb(0), new Limb(1), new Limb(2), new Limb(3)};
    public float cx, cy, turn, vx, vy, spin;
    /** The posture the muscles aim for. */
    public float goalX, goalY, goalTurn;
    public Listener listener;
    /** Better shoes and chalk: a share added to what holds give. */
    public float handBonus, footBonus;
    /** The rope: the ring it runs through, and how much is out. */
    public float ringX, ringY, rope = 3;
    public boolean roped, hanging;
    /** Seconds since the rope took the weight. */
    public float hung;
    /** Pulling the body itself: on, and where to. */
    public boolean lean;
    public float leanX, leanY;
    /** A leap being made: the limb, the hold and the time in it. */
    public Limb leaper;
    private float leapTime, leapX, leapY;
    private boolean pushed;
    /** 0 to 1: gathering for a leap while the finger is out of reach. */
    public float crouch;
    /** Standing on the top, or on the ground: 0 to 1. */
    public float stand;
    public boolean standing;
    public float standX, standY;
    private int tick;
    /** The strongest gust here; the wind now, to the right above 0; and the time in its rhythm, which never varies. */
    public float gusts, wind, windTime;
    /** Seconds from one gust to the next, and into that time: when it can first be felt, is strong, weakens and ends. */
    public static final float EVERY = 8.5f, STIRS = 4.2f, BLOWS = 5.6f, WANES = 7.5f;

    /** The wind at a time, -1 to 1: a long calm, a stir that says from where, a gust; from either side in turn. */
    public static float gust(float t) {
        int n = (int) (t / EVERY);
        float u = t - n * EVERY, k = u < STIRS ? 0 : u < BLOWS - 0.5f ? 0.16f * Hold.ramp(u, STIRS, STIRS + 0.4f) : u < WANES ? 0.16f + 0.84f * Hold.ramp(u, BLOWS - 0.5f, BLOWS) : 1 - Hold.ramp(u, WANES, EVERY);
        return n % 3 == 1 ? -k : k;
    }

    private static float cos(float a) { return (float) Math.cos(a); }
    private static float sin(float a) { return (float) Math.sin(a); }
    private static float len(float x, float y) { return (float) Math.sqrt(x * x + y * y); }
    private static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }

    /** Puts the climber on four holds at once, at rest. */
    public void place(Hold[] on, float x, float y) {
        cx = goalX = x;
        cy = goalY = y;
        turn = goalTurn = vx = vy = spin = 0;
        leaper = null;
        hanging = lean = standing = false;
        for (Limb l : limbs) {
            Hold h = on[l.index];
            l.slipping = l.strain = l.tired = l.wet = 0;
            if (h == null) {
                free(l);
                l.x = x + l.side() * 0.2f;
                l.y = y + (l.foot ? -0.95f : -0.2f);
            } else attach(l, h, false);
        }
        for (int i = 0; i < 80; i++) seek();
        cx = goalX;
        cy = goalY;
        turn = goalTurn;
    }

    // ---- Forces ------------------------------------------------------------------------------------------------

    private final float[] hx = new float[4], hy = new float[4], c2 = new float[4], bx = new float[4], by = new float[4], fx = new float[4], fy = new float[4];
    private final Hold[] who = new Hold[4];
    private float gotX, gotY, gotT, effort;

    /**
     * Shares a wanted force and turning force on the body between the holds, for a body at (x, y): the least effort that does it,
     * inside what each hold can give. What the holds cannot give is missing from gotX, gotY and gotT.
     */
    private void share(float x, float y, float wantX, float wantY, float wantT, int rounds) {
        for (int i = 0; i < 4; i++) {
            fx[i] = fy[i] = bx[i] = by[i] = 0;
            if (who[i] == null) continue;
            float c = who[i].most(i > 1) * (i > 1 ? 1 + footBonus : 1 + handBonus) * (i > 1 ? 1.5f : limbs[i].left());
            c2[i] = c * c;
        }
        for (int r = 0; r < rounds; r++) {
            // (A C A' + e) l = b - A p, three rows: across, up, turning.
            float a00 = 1e-3f, a01 = 0, a02 = 0, a11 = 1e-3f, a12 = 0, a22 = 0.02f, b0 = wantX, b1 = wantY, b2 = wantT;
            for (int i = 0; i < 4; i++) {
                if (who[i] == null) continue;
                float rx = hx[i] - x, ry = hy[i] - y, c = c2[i];
                a00 += c;
                a11 += c;
                a02 -= c * ry;
                a12 += c * rx;
                a22 += c * (rx * rx + ry * ry);
                b0 -= bx[i];
                b1 -= by[i];
                b2 -= rx * by[i] - ry * bx[i];
            }
            float m00 = a11 * a22 - a12 * a12, m01 = a02 * a12 - a01 * a22, m02 = a01 * a12 - a02 * a11;
            float det = a00 * m00 + a01 * m01 + a02 * m02;
            float m11 = a00 * a22 - a02 * a02, m12 = a01 * a02 - a00 * a12, m22 = a00 * a11 - a01 * a01;
            float l0 = (m00 * b0 + m01 * b1 + m02 * b2) / det, l1 = (m01 * b0 + m11 * b1 + m12 * b2) / det, l2 = (m02 * b0 + m12 * b1 + m22 * b2) / det;
            boolean bent = false;
            for (int i = 0; i < 4; i++) {
                if (who[i] == null) continue;
                float rx = hx[i] - x, ry = hy[i] - y;
                float ax = bx[i] + c2[i] * (l0 - ry * l2), ay = by[i] + c2[i] * (l1 + rx * l2);
                float d = len(ax, ay);
                if (d > 1e-5f) {
                    boolean foot = i > 1;
                    float nx = foot ? 0 : who[i].nx, ny = foot ? 1 : who[i].ny, lim = who[i].limit(foot);
                    float dot = (ax * nx + ay * ny) / d;
                    if (dot < lim) {
                        // Bend the force back to the edge of what the hold can do, and lean on the others more.
                        float s = (float) Math.sqrt(1 - lim * lim), tx = -ny, ty = nx;
                        float sg = ax * tx + ay * ty > 0 ? 1 : -1;
                        float ex = nx * lim + tx * s * sg, ey = ny * lim + ty * s * sg;
                        float k = Math.max(0, ax * ex + ay * ey);
                        ax = ex * k;
                        ay = ey * k;
                        c2[i] *= 0.25f;
                        bent = true;
                    }
                }
                fx[i] = ax;
                fy[i] = ay;
            }
            if (!bent) break;
            for (int i = 0; i < 4; i++) {
                bx[i] = fx[i];
                by[i] = fy[i];
            }
        }
        gotX = gotY = gotT = effort = 0;
        for (int i = 0; i < 4; i++) {
            if (who[i] == null) continue;
            float s = strainOf(i);
            if (s > 1.3f) {
                fx[i] *= 1.3f / s;
                fy[i] *= 1.3f / s;
            }
            gotX += fx[i];
            gotY += fy[i];
            gotT += (hx[i] - x) * fy[i] - (hy[i] - y) * fx[i];
            effort += (i > 1 ? 0.12f : 1f) * s * s;
        }
    }

    private float strainOf(int i) {
        float d = len(fx[i], fy[i]);
        if (d < 0.02f) return 0;
        float s = who[i].strength(i > 1, fx[i] / d, fy[i] / d) * (i > 1 ? 1 + footBonus : 1 + handBonus) * limbs[i].left();
        return Math.min(4, d / Math.max(0.05f, s));
    }

    // ---- Posture -----------------------------------------------------------------------------------------------

    private float over(float v, float most) { return v > most ? (v - most) * (v - most) : 0; }

    /** How bad it would be to hold still in this posture. */
    private float cost(float x, float y, float a) {
        float e = 1.6f * a * a + 14 * over(Math.abs(a), 0.55f);
        for (Limb l : limbs) {
            float tx, ty, weight = 1;
            if (l.state == ON) {
                tx = l.gripX();
                ty = l.gripY();
            } else if (l.state == DRAG || l.state == REACH) {
                tx = l.state == DRAG ? l.wantX : l.gripX();
                ty = l.state == DRAG ? l.wantY : l.gripY();
                weight = 0.55f;
            } else continue;
            float rx = l.rootX(x, a), ry = l.rootY(y, a), dx = tx - rx, dy = ty - ry, d = len(dx, dy);
            if (weight < 1) {
                // Close to a full stretch, but willing to go there: a hold just within reach is worth the stretch.
                e += 26 * over(d, l.foot ? 0.78f : 0.62f) + (l.state == REACH ? 1400 : 260) * over(Math.min(d, l.length() + 0.12f), l.length() * 0.95f);
                if (l.foot) e += 14 * over(-d, -0.30f);
                continue;
            }
            if (l.foot) {
                e += 120 * over(d, 0.86f) + 5 * over(d, 0.74f) + 16 * over(-d, -0.42f);
                // Feet belong below the hips.
                e += 7 * over(dy, -0.12f);
                // Knees do not like to cross.
                e += 5 * over(-dx * l.side(), 0.12f);
            } else {
                e += 160 * over(d, 0.655f) + 7 * over(d, 0.56f) + 5 * over(-d, -0.36f);
                e += 2.2f * over(-dy, 0.05f);
                e += 4 * over(-dx * l.side(), 0.16f);
            }
        }
        // Without feet the arms do all the lifting: two pull the shoulders up to the hands, one alone not even near them.
        if (feet() == 0 && hands() > 0) {
            float low = hands() == 1 ? 0.42f : 0.10f;
            for (int i = 0; i < 2; i++) if (limbs[i].on()) e += 90 * over(low - (limbs[i].gripY() - limbs[i].rootY(y, a)), 0);
        }
        if (lean) e += 30 * ((x - leanX) * (x - leanX) + (y - leanY) * (y - leanY));
        if (crouch > 0) e += 9 * crouch * over(y - (feetY() + 0.62f), 0);
        gather();
        // Into the wind the body leans by itself.
        float lean0 = -0.7f * wind / G;
        share(x, y, lean0, 1, 0, 3);
        float miss = Math.abs(gotX - lean0) + Math.abs(1 - gotY) + 1.6f * Math.abs(gotT);
        return e + 0.75f * effort + 3.2f * miss;
    }

    private float feetY() {
        float y = -1e9f;
        for (int i = 2; i < 4; i++) if (limbs[i].on()) y = Math.max(y, limbs[i].gripY());
        return y > -1e8f ? y : cy - 0.7f;
    }

    private void gather() {
        for (Limb l : limbs) {
            who[l.index] = l.state == ON ? l.hold : null;
            if (l.state == ON) {
                hx[l.index] = l.gripX();
                hy[l.index] = l.gripY();
            }
        }
    }

    private static final float[] STEPS = {0.07f, 0.025f, 0.008f};

    /** Improves the posture the muscles aim for, a few small tries at a time. Returns its cost. */
    private float seek() {
        float best = cost(goalX, goalY, goalTurn);
        for (float s : STEPS)
            for (int k = 0; k < 8; k++) {
                float dx = k == 0 ? s : k == 1 ? -s : k == 6 ? s : k == 7 ? -s : 0, dy = k == 2 ? s : k == 3 ? -s : k == 6 || k == 7 ? s : 0;
                float da = k == 4 ? s * 1.5f : k == 5 ? -s * 1.5f : 0;
                float c = cost(goalX + dx, goalY + dy, goalTurn + da);
                if (c < best - 1e-6f) {
                    best = c;
                    goalX += dx;
                    goalY += dy;
                    goalTurn += da;
                }
            }
        return best;
    }

    private boolean anchored() {
        for (Limb l : limbs) if (l.on()) return true;
        return false;
    }

    public int hands() { return (limbs[0].on() ? 1 : 0) + (limbs[1].on() ? 1 : 0); }
    public int feet() { return (limbs[2].on() ? 1 : 0) + (limbs[3].on() ? 1 : 0); }

    /** How far the limb would stay from the hold in the best posture for it, and the strain on the other hand then. */
    public float shortBy, strainThen;

    private float gap(Limb l) {
        return len(l.wantX - l.rootX(goalX, goalTurn), l.wantY - l.rootY(goalY, goalTurn)) - l.length() * 0.985f;
    }

    /** The posture before the drag. */
    private float calmX, calmY, calmTurn;
    /** The posture found by reaches. */
    private float wayX, wayY, wayTurn;

    /** Takes up the posture that reaches found. */
    public void follow() {
        goalX = wayX;
        goalY = wayY;
        goalTurn = wayTurn;
    }

    /** Whether the limb gets to the hold without leaping. Leaves the climber as it was. */
    public boolean reaches(Limb l, Hold h) {
        if (h.gone()) return false;
        float gx = goalX, gy = goalY, gt = goalTurn, wx = l.wantX, wy = l.wantY, cr = crouch;
        int s = l.state;
        boolean le = lean;
        crouch = 0;
        lean = false;
        l.state = DRAG;
        l.wantX = h.at(l.rootX());
        l.wantY = h.y;
        for (int i = 0; i < 16; i++) seek();
        shortBy = gap(l);
        // Another way to stand may do it: how the body was before the drag, then the middle of all the holds.
        for (int go = 0; go < 2 && shortBy > 0; go++) {
            float ax = goalX, ay = goalY, at = goalTurn;
            if (go == 0) {
                goalX = calmX;
                goalY = calmY;
                goalTurn = calmTurn;
            } else {
                float mx = l.wantX, my = l.foot ? 0 : l.wantY, n = 1, m = l.foot ? 0 : 1;
                for (Limb o : limbs) if (o != l && o.on()) {
                    mx += o.gripX();
                    n++;
                    if (!o.foot) {
                        my += o.gripY();
                        m++;
                    }
                }
                goalX = mx / n;
                goalY = m > 0 ? my / m - 0.85f : ay;
                goalTurn = 0;
            }
            for (int i = 0; i < 16; i++) seek();
            float other = gap(l);
            if (other < shortBy) shortBy = other;
            else {
                goalX = ax;
                goalY = ay;
                goalTurn = at;
            }
        }
        wayX = goalX;
        wayY = goalY;
        wayTurn = goalTurn;
        gather();
        share(goalX, goalY, 0, 1, 0, 5);
        strainThen = 0;
        for (int i = 0; i < 2; i++) if (who[i] != null) strainThen = Math.max(strainThen, strainOf(i));
        float miss = Math.abs(gotX) + Math.abs(1 - gotY) + Math.abs(gotT);
        if (miss > 0.25f) strainThen += 2 * miss;
        l.state = s;
        l.wantX = wx;
        l.wantY = wy;
        goalX = gx;
        goalY = gy;
        goalTurn = gt;
        crouch = cr;
        lean = le;
        return shortBy <= 0;
    }

    /** Whether a leap from here could bring this hand to the hold. */
    public boolean leapable(Limb l, Hold h) {
        if (l.foot || h.gone() || hanging || leaper != null || standing) return false;
        int hands = limbs[1 - l.index].on() ? 1 : 0;
        if (hands + feet() == 0) return false;
        float dy = h.y - 0.60f - UP - cy, dx = h.at(cx) - cx;
        // Two feet push best, and spent arms add little.
        float up = feet() > 1 ? 0.72f : feet() > 0 ? 0.45f : 0.14f;
        up *= 1 - 0.6f * Math.max(0, Math.max(limbs[0].tired, limbs[1].tired) - 0.4f);
        // Swinging towards it helps.
        float along = vx * Math.signum(dx);
        return dy < up && dy > -0.7f && Math.abs(dx) < 0.62f + clamp(along * 0.35f, 0, 0.6f) && h.y - l.rootY() < 1.5f;
    }

    // ---- What the player does ------------------------------------------------------------------------------------

    public void drag(Limb l) {
        if (l.state == ON) l.last = l.hold;
        calmX = goalX;
        calmY = goalY;
        calmTurn = goalTurn;
        l.state = DRAG;
        l.slack = 0;
        l.wantX = l.x;
        l.wantY = l.y;
        l.vx = l.vy = 0;
        l.slipping = 0;
        l.fx = l.fy = l.strain = 0;
    }

    /** Lets go of a dragged limb over a hold; null puts it back, if it still can be. */
    public void release(Limb l, Hold h) {
        crouch = 0;
        if (h == null) {
            h = l.last;
            if (h == null || !reaches(l, h)) {
                free(l);
                return;
            }
        } else if (!reaches(l, h)) {
            if (leapable(l, h)) leap(l, h);
            else if (l.last != null && reaches(l, l.last)) to(l, l.last);
            else free(l);
            return;
        }
        to(l, h);
        follow();
    }

    /** Sends a limb to a hold; the body follows as it must. */
    public void to(Limb l, Hold h) {
        if (l.state == ON) l.last = l.hold;
        l.state = REACH;
        l.slack = 0;
        l.hold = h;
        l.grip = place(l, h);
        l.since = 0;
        l.slipping = 0;
        l.fx = l.fy = l.strain = 0;
    }

    /** Where along the hold it lands: beside another limb already there. */
    private float place(Limb l, Hold h) {
        float g = clamp(l.x - h.x, -h.wide, h.wide);
        for (Limb o : limbs)
            if (o != l && o.hold == h && (o.state == ON || o.state == REACH) && Math.abs(o.grip - g) < 0.085f) {
                float s = l.foot == o.foot ? (l.index > o.index ? 1 : -1) : l.side();
                g = o.grip + 0.09f * s;
            }
        return g;
    }

    /** Rests a limb that is on a hold at the place nearest to where it is. */
    public void grip(Limb l) {
        l.grip = place(l, l.hold);
        l.x = l.gripX();
        l.y = l.gripY();
    }

    /** The posture for these four holds, and the most strained hand in it: x, y, turn, strain. For planning, not play. */
    public float[] settle(Hold[] on, float x, float y, float a) {
        goalX = x;
        goalY = y;
        goalTurn = a;
        for (Limb l : limbs) {
            l.state = on[l.index] == null ? FREE : ON;
            l.hold = on[l.index];
            if (l.hold != null) {
                l.x = x + l.side() * 0.15f;
                grip(l);
            }
        }
        for (int i = 0; i < 24; i++) seek();
        gather();
        share(goalX, goalY, 0, 1, 0, 5);
        float worst = 0;
        for (int i = 0; i < 4; i++) if (who[i] != null) worst = Math.max(worst, strainOf(i) * (i > 1 ? 0.9f : 1));
        float miss = Math.abs(gotX) + Math.abs(1 - gotY) + Math.abs(gotT);
        if (miss > 0.12f) worst += 2 * miss;
        for (Limb l : limbs) {
            if (l.state != ON) continue;
            float d = len(l.gripX() - l.rootX(goalX, goalTurn), l.gripY() - l.rootY(goalY, goalTurn));
            if (d > l.length()) worst += 1;
        }
        return new float[]{goalX, goalY, goalTurn, worst};
    }

    public void free(Limb l) {
        l.state = FREE;
        l.hold = null;
        l.slack = 0;
        l.fx = l.fy = l.strain = l.slipping = 0;
        l.vx = vx;
        l.vy = vy;
    }

    private void attach(Limb l, Hold h, boolean tell) {
        if (l.hold != h || l.state != REACH) {
            l.hold = h;
            l.grip = place(l, h);
        }
        float speed = len(l.vx, l.vy);
        l.state = ON;
        l.last = h;
        l.x = l.gripX();
        l.y = l.gripY();
        l.since = 0;
        l.slipping = 0;
        if (h.trait == Hold.WET && !l.foot) l.wet = 1;
        if (tell && listener != null) listener.grabbed(l, speed);
        if (hanging && !l.foot) hanging = false;
    }

    private void leap(Limb l, Hold h) {
        l.state = DRAG;
        l.last = null;
        l.hold = h;
        l.grip = 0;
        leaper = l;
        leapTime = 0;
        pushed = false;
        leapX = h.x;
        leapY = h.y;
        // Up to just below the hold, arriving there with almost no upward speed left.
        float rise = Math.max(0.05f, h.y - 0.58f - UP - cy), t = (float) Math.sqrt(2 * (rise + 0.05f) / G);
        launchY = t * G;
        launchX = clamp((h.x - l.side() * SHOULDER * 0.6f - cx) / t, -3.4f, 3.4f);
    }

    private float launchX, launchY;

    /** Stands upright at a point: the ground before a climb, the top after it. */
    public void standAt(float x, float y) {
        standing = true;
        standX = x;
        standY = y;
    }

    // ---- Time ----------------------------------------------------------------------------------------------------

    private float carry;

    public void step(float dt, List<Hold> holds) {
        carry += Math.min(dt, 0.05f);
        while (carry >= DT) {
            carry -= DT;
            if (tick++ % 4 == 0) {
                if (!anchored()) {
                    goalX = cx;
                    goalY = cy;
                    goalTurn *= 0.9f;
                } else seek();
                // The aim never runs far ahead of the body, so that it cannot get lost.
                goalX = clamp(goalX, cx - 0.6f, cx + 0.6f);
                goalY = clamp(goalY, cy - 0.6f, cy + 0.6f);
            }
            if (standing) stand(); else sub();
            if (gusts > 0) {
                windTime += DT;
                wind = gusts * gust(windTime) * (1 + 0.22f * sin(windTime * 7));
            }
            for (int i = 0; i < holds.size(); i++) {
                Hold h = holds.get(i);
                if (h.moves()) sway(h);
                if (h.trait == Hold.CRUST) wear(h);
            }
        }
    }

    /** A crust breaks after bearing the climber for a while; left alone it slowly closes again. */
    private void wear(Hold h) {
        if (h.away > 0) {
            h.away = Math.max(0, h.away - DT);
            if (h.away == 0) h.worn = 0;
            return;
        }
        float load = 0;
        for (Limb l : limbs) if (l.on() && l.hold == h) load += l.foot ? 0.5f : 1;
        if (load == 0) {
            h.worn = Math.max(0, h.worn - DT * 0.08f);
            return;
        }
        h.worn += Math.min(1, load) * DT / Hold.BEARS;
        if (h.worn < 1) return;
        h.worn = 1;
        h.away = Hold.GROWS;
        for (Limb l : limbs) if (l.hold == h && l.state != FREE) {
            if (l == leaper) leaper = null;
            free(l);
            l.last = null;
        }
        if (listener != null) listener.crumbled(h);
    }

    /** A root swings from its top; when held, the climber's weight moves it. */
    private void sway(Hold h) {
        boolean held = false;
        for (Limb l : limbs) if (l.on() && l.hold == h) held = true;
        float x = h.x, y = h.y, k = held ? 0.9995f : 0.997f;
        h.x += (h.x - h.ox) * k + 0.8f * wind * DT * DT;
        h.y += (h.y - h.oy) * k - G * DT * DT;
        h.ox = x;
        h.oy = y;
        hangTight(h);
    }

    private void hangTight(Hold h) {
        float dx = h.x - h.px, dy = h.y - h.py, d = len(dx, dy);
        h.x = h.px + dx / d * h.length;
        h.y = h.py + dy / d * h.length;
        h.nx = -dx / d;
        h.ny = -dy / d;
    }

    private void stand() {
        float ty = standY + LEG * 0.955f + DOWN;
        cx += clamp(standX - cx, -DT * 0.9f, DT * 0.9f);
        vy += ((ty - cy) * 60 - vy * 15) * DT;
        cy += vy * DT;
        vx = spin = 0;
        turn *= 0.985f;
        goalX = cx;
        goalY = cy;
        float walk = clamp(Math.abs(standX - cx) * 6, 0, 1);
        for (Limb l : limbs) {
            float s = l.side(), step = l.foot ? walk * 0.14f * sin(cx * 9 + s) : 0;
            float tx = cx + s * (l.foot ? 0.13f : 0.27f) + step, y = l.foot ? standY + Math.max(0, step) * 0.5f : cy - 0.27f;
            l.state = FREE;
            l.hold = null;
            l.strain = l.slipping = 0;
            float k = l.foot ? 0.06f : 0.02f;
            l.x += (tx - l.x) * k;
            l.y += (y - l.y) * k;
        }
    }

    private void sub() {
        float ax = wind, ay = -G, at = 0;
        gather();
        int on = hands() + feet();
        boolean flying = false;
        if (leaper != null) flying = leapStep();
        if (on > 0 && !flying) {
            float dx = goalX - cx, dy = goalY - cy, da = goalTurn - turn;
            // Muscles: quick but not springy. On the arms alone they are weaker, so the body swings.
            float k = feet() > 0 ? 62 : 30, d = feet() > 0 ? 13.5f : 6.5f;
            float wx = clamp((dx * k - vx * d - wind * (feet() > 0 ? 0.45f : 0.15f)) / G, -0.9f, 0.9f), wy = clamp(1 + (dy * k - vy * d) / G, 0, 2.3f);
            float wt = clamp((da * 70 - spin * 13) * INERTIA / G, -0.14f, 0.14f);
            share(cx, cy, wx, wy, wt, 5);
            ax += gotX * G;
            ay += gotY * G;
            at += gotT * G / INERTIA * 0.55f + (da * 34 - spin * 7);
            // Hanging from the arms alone, the body swings under its shoulders like any weight.
            if (feet() == 0) at -= UP * G * sin(turn) / INERTIA * 0.6f + spin * 2;
            for (Limb l : limbs) {
                if (!l.on()) continue;
                float s = strainOf(l.index);
                l.fx += (fx[l.index] - l.fx) * 0.06f;
                l.fy += (fy[l.index] - l.fy) * 0.06f;
                l.strain += (s - l.strain) * 0.03f;
                tire(l);
            }
        } else at -= spin * 2f + sin(turn) * 9;
        if (lean && on > 0) {
            ax += clamp((leanX - cx) * 14, -3.4f, 3.4f);
            ay += clamp((leanY - cy) * 8, -1.5f, 1.5f);
        }
        // A hand that nearly has the next hold: the body gives it the last push.
        if (on > 0 && !flying) for (Limb l : limbs) if (l.state == REACH && l.since > 0.3f) {
            float dx = l.gripX() - l.x, dy = l.gripY() - l.y, d = len(dx, dy);
            if (d < 0.02f || d > 0.4f) continue;
            float push = Math.min(1, (l.since - 0.3f) * 2.5f) * 11;
            ax += dx / d * push - vx * 2;
            ay += dy / d * push - vy * 2;
        }
        vx += ax * DT;
        vy += ay * DT;
        spin += at * DT;
        vx *= 0.9996f;
        vy *= 0.9998f;
        float ox = cx, oy = cy, ot = turn;
        cx += vx * DT;
        cy += vy * DT;
        turn += spin * DT;
        for (int r = 0; r < 4; r++)
            for (Limb l : limbs) if (l.on()) tie(l);
        ropeStep();
        vx = (cx - ox) / DT;
        vy = (cy - oy) / DT;
        spin = clamp((turn - ot) / DT, -4.5f, 4.5f);
        for (Limb l : limbs) limb(l);
        burn();
        // With no hand on the wall the body tips away from it.
        if (!flying && hands() == 0 && feet() > 0 && limbs[0].state != REACH && limbs[1].state != REACH) {
            tipping += DT;
            if (tipping > 0.9f) for (int i = 2; i < 4; i++) if (limbs[i].on()) let(limbs[i]);
        } else tipping = 0;
    }

    /** An arm that pulls hard burns; one that only steadies the body gets its strength back. */
    private void burn() {
        for (int i = 0; i < 2; i++) {
            Limb l = limbs[i];
            if (!l.on() || l.hold.trait != Hold.WET) l.wet = Math.max(0, l.wet - DT / 5);
            if (standing || hanging) { l.tired = Math.max(0, l.tired - DT * 0.5f); continue; }
            if (!l.on()) {
                // Shaken out, as long as there is something to stand on.
                if (feet() > 0) l.tired = Math.max(0, l.tired - DT * 0.16f);
                continue;
            }
            float work = 0.6f * len(l.fx, l.fy) + 0.45f * Math.min(2, l.strain * l.left()) - EASY;
            // Holding on in a gust costs strength, the more so with one hand.
            if (gusts > 0) work += Math.abs(wind) * (hands() > 1 ? 0.10f : 0.16f);
            l.tired = clamp(l.tired + DT * work * (work > 0 ? BURN : 1.1f), 0, 1);
        }
    }

    private static final float EASY = 0.24f, BURN = 0.32f;

    /** Seconds without a hand on the wall. */
    public float tipping;

    private void tire(Limb l) {
        if (l.foot) {
            if (l.strain > 1.05f) l.slipping += DT * 2.2f * Math.min(2, l.strain); else l.slipping = Math.max(0, l.slipping - DT * 3);
        } else {
            if (l.strain > 1) l.slipping += DT * clamp((l.strain - 1) * 0.9f + 0.18f, 0, 0.6f);
            else l.slipping = Math.max(0, l.slipping - DT * 0.8f);
        }
        if (l.slipping >= 1) let(l);
    }

    private void let(Limb l) {
        free(l);
        l.last = null;
        if (listener != null) listener.slipped(l);
    }

    /** Arms and legs end somewhere: keeps the body within reach of a limb that holds on. */
    private void tie(Limb l) {
        float rx = l.rootX(), ry = l.rootY(), dx = l.gripX() - rx, dy = l.gripY() - ry, d = len(dx, dy), most = l.length() + l.slack;
        if (d <= most) return;
        if (l.foot && d > most + 0.03f) {
            let(l);
            return;
        }
        dx /= d;
        dy /= d;
        float cxr = rx - cx, cyr = ry - cy, arm = cxr * dy - cyr * dx, w = 1 + arm * arm / INERTIA * 0.5f;
        float root = l.hold.moves() ? 6 : 0, p = (d - most) / (w + root);
        cx += dx * p;
        cy += dy * p;
        turn += arm * p / INERTIA * 0.5f;
        if (root > 0) {
            l.hold.x -= dx * p * root;
            l.hold.y -= dy * p * root;
            hangTight(l.hold);
        }
    }

    /** The lowest the body goes: standing on the ground. */
    public float floor = 0.86f;

    private void ropeStep() {
        if (!roped) return;
        if (cy < floor && hands() == 0 && leaper == null) {
            // Nobody lands hard; the rope then brings the climber back up.
            cy = floor;
            if (!hanging) {
                hanging = true;
                hung = 0;
                rope = Math.max(rope, len(ringX - cx, ringY - cy));
                if (listener != null) listener.caught(0);
            }
        }
        float dx = ringX - cx, dy = ringY - cy, d = len(dx, dy);
        if (!hanging) {
            boolean held = hands() + feet() > 0 || leaper != null;
            // While climbing the rope only follows, with a little to spare.
            if (held) {
                rope = Math.max(0.75f, d + 0.35f);
                return;
            }
        }
        if (d > rope) {
            if (!hanging) {
                hanging = true;
                hung = 0;
                if (listener != null) listener.caught(len(vx, vy));
            }
            // A long, soft catch.
            float over = d - rope, along = (vx * dx + vy * dy) / d, a = over * 34 - along * 6.5f;
            if (a > 0) {
                cx += dx / d * a * DT * DT;
                cy += dy / d * a * DT * DT;
            }
        }
        if (hanging) {
            hung += DT;
            cx -= vx * DT * 0.004f;
            if (hung > 0.9f) rope += clamp(0.8f - rope, -0.9f * DT, 0.9f * DT);
        }
    }

    /** Coils, pushes off, flies and catches. Returns true once the body is in the air. */
    private boolean leapStep() {
        Limb l = leaper;
        leapTime += DT;
        if (!pushed) {
            // The push: legs straighten over about a third of a metre.
            float k = clamp(leapTime / 0.16f, 0, 1);
            vx += (launchX * k - vx) * 0.12f;
            vy += (launchY * k - vy) * 0.12f;
            boolean stretched = false;
            for (Limb o : limbs)
                if (o.on()) {
                    float d = len(o.gripX() - o.rootX(), o.gripY() - o.rootY());
                    if (d > o.length() * 0.97f && leapTime > 0.08f) stretched = true;
                }
            if (leapTime > 0.2f || stretched) {
                pushed = true;
                // A leap takes a lot out of both arms, most of all without feet to push from.
                float spent = feet() > 0 ? 0.24f : 0.38f;
                for (int i = 0; i < 2; i++) limbs[i].tired = Math.min(1, limbs[i].tired + spent);
                vx = launchX;
                vy = Math.max(vy, launchY * 0.98f);
                float t = 0.02f;
                for (Limb o : limbs) if (o.on()) {
                    free(o);
                    o.vy -= t;
                }
                if (listener != null) listener.leapt();
            }
        }
        l.wantX = l.hold.x;
        l.wantY = l.hold.y;
        float d = len(l.hold.x - l.rootX(), l.hold.y - l.rootY());
        if (pushed && d < ARM * 0.97f) {
            l.state = REACH;
            attach(l, l.hold, true);
            leaper = null;
            l.tired = Math.min(1, l.tired + 0.20f / l.hold.most(false));
            // The arm gives a little as it takes the weight.
            goalX = cx;
            goalY = cy - 0.08f;
            return false;
        }
        if (leapTime > 1.1f || (pushed && vy < -1.2f)) {
            free(l);
            leaper = null;
        }
        return true;
    }

    /** Moves a hand or foot: held, dragged by the finger, on its way, or loose. */
    private void limb(Limb l) {
        float rx = l.rootX(), ry = l.rootY(), most = l.length() * 0.985f;
        if (l.state == ON) {
            l.x = l.gripX();
            l.y = l.gripY();
            l.slack = Math.max(0, l.slack - 0.15f * DT);
            return;
        }
        if (l.state == FREE) {
            // A loose arm or leg: a weight on a string, with some stiffness.
            float ox = l.x, oy = l.y;
            float tx = rx + l.side() * (l.foot ? 0.05f : 0.10f), ty = ry - most * 0.93f;
            l.vx += ((tx - l.x) * 26 - l.vx * 2.6f + vx * 2.6f) * DT;
            l.vy += ((ty - l.y) * 26 - l.vy * 2.6f + vy * 2.6f) * DT;
            l.x += l.vx * DT;
            l.y += l.vy * DT;
            leash(l, rx, ry, most);
            l.vx = (l.x - ox) / DT;
            l.vy = (l.y - oy) / DT;
            return;
        }
        float tx = l.wantX, ty = l.wantY;
        if (l.state == REACH) {
            tx = l.gripX();
            ty = l.gripY();
            l.since += DT;
        }
        float dx = tx - l.x, dy = ty - l.y, d = len(dx, dy), ox = l.x, oy = l.y;
        // The hand arrives fast and settles; the finger is followed at once.
        float k = l.state == DRAG ? 0.16f : 0.045f + l.since * 0.12f, move = Math.min(d * k, (l.state == DRAG ? 9f : 4.2f) * DT);
        if (d > 1e-5f) {
            l.x += dx / d * move;
            l.y += dy / d * move;
        }
        leash(l, rx, ry, most);
        l.vx = (l.x - ox) / DT;
        l.vy = (l.y - oy) / DT;
        if (l.state == REACH) {
            float left = len(tx - l.x, ty - l.y);
            if (left < 0.022f || (l.since > 0.55f && left < 0.10f)) {
                l.slack = left;
                attach(l, l.hold, true);
            }
            else if (l.since > 1.4f) {
                Hold back = l.last;
                if (back != null && back != l.hold && len(back.x - rx, back.y - ry) < l.length() * 1.05f) to(l, back);
                else free(l);
            }
        }
    }

    private void leash(Limb l, float rx, float ry, float most) {
        float dx = l.x - rx, dy = l.y - ry, d = len(dx, dy);
        if (d > most) {
            l.x = rx + dx / d * most;
            l.y = ry + dy / d * most;
        }
    }
}
