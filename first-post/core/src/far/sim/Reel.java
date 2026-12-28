package far.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * The film of a move. The rules run ahead to the next moment that needs a person and everything on the way is kept here, step by
 * step, so that it can be shown at any speed, held back, wound back and seen again from another side.
 */
public final class Reel {
    /** A moment to decide: when, how things stood, and how much had happened. */
    private static final class Mark { int at, acts; Field f; }
    public Field field;
    public Track[] who;
    public final List<Act> acts = new ArrayList<Act>();
    /** The ball as it is seen, and where the rules had it. */
    private float[] ball = new float[3 * 1024], rules = new float[3 * 1024];
    /** The step from which somebody has the ball in their arms, and who; -1 for nobody. */
    private int held = -1, holds, until;
    private final List<Mark> marks = new ArrayList<Mark>();
    /** Steps on film; the step at which it was settled, or -1. */
    public int n, over;
    /** The step at which the ball last became anybody's. */
    public int spilt = -1;

    public void open(Move m, Boots boots) {
        field = m.start.copy();
        field.boots = boots;
        who = new Track[field.men.length];
        for (int i = 0; i < who.length; i++) who[i] = new Track();
        acts.clear(); marks.clear(); held = -1; gapX = gapZ = outX = outZ = 0; upon = -1;
        n = 0; over = spilt = -1;
        keep();
        field.open();
        run();
    }

    /** Whose body the ball is against, from which side it came to it, and how far it is kept from where it would sink in. */
    private int upon = -1;
    private float fromX, fromZ, outX, outZ;

    /** A ball on somebody's chest or hip stays in front of them, on the side it came from. */
    private void front() {
        float x = ball[n * 3], y = ball[n * 3 + 1], z = ball[n * 3 + 2], most = 0.30f, wantX = 0, wantZ = 0;
        int k = -1;
        if (field.held() < 0 && y > 0.6f && y < 1.6f) for (int i = 0; i < who.length; i++) {
            Man m = field.men[i];
            float d = (float) Math.hypot(x - m.x, z - m.z);
            if (!m.keeper && m.roll < 0.3f && m.loose <= 0 && d < most) { most = d; k = i; }
        }
        if (k >= 0) {
            Man m = field.men[k];
            if (k != upon) {
                int b = Math.max(0, n - 3);
                float px = ball[b * 3] - who[k].x(b), pz = ball[b * 3 + 2] - who[k].z(b), p = (float) Math.hypot(px, pz);
                if (p < 1e-3f) { px = (float) Math.sin(m.face); pz = -(float) Math.cos(m.face); p = 1; }
                fromX = px / p; fromZ = pz / p;
            }
            float in = 0.30f - (x - m.x) * fromX - (z - m.z) * fromZ;
            wantX = fromX * Math.max(0, in); wantZ = fromZ * Math.max(0, in);
        }
        upon = k;
        float w = k >= 0 ? 0.6f : 0.25f;
        outX += (wantX - outX) * w; outZ += (wantZ - outZ) * w;
        // Never over a line that it has not crossed.
        if (Ball.out(x + outX, z + outZ) && !Ball.out(x, z)) outX = outZ = 0;
        ball[n * 3] += outX; ball[n * 3 + 2] += outZ;
    }

    private void keep() {
        if (n * 3 + 3 > ball.length) { ball = java.util.Arrays.copyOf(ball, ball.length * 2); rules = java.util.Arrays.copyOf(rules, ball.length); }
        ball[n * 3] = field.ballX; ball[n * 3 + 1] = field.ballY; ball[n * 3 + 2] = field.ballZ;
        front();
        System.arraycopy(ball, n * 3, rules, n * 3, 3);
        for (int i = 0; i < who.length; i++) who[i].add(field.men[i]);
        if (field.held() >= 0) { if (held < 0 || until < n) { held = n; holds = field.held(); } until = n + 1; }
        if (field.scrambling() && spilt < from) spilt = n;
        n++;
        for (int i = acts.size(); i < field.acts.size(); i++) acts.add(field.acts.get(i));
    }

    /** Films on to the next decision or to the end of the attack. */
    private void run() {
        int last = n + LONGEST;
        while (!field.tick()) { if (n > last) { field.enough(); break; } keep(); }
        keep();
        if (field.result == Field.RECEIVED) {
            Mark k = new Mark();
            k.at = n - 1; k.acts = acts.size(); k.f = field.copy();
            marks.add(k);
            // Goes on from exactly what a second try would start from, so that the same touch always has the same end.
            field = k.f.copy();
            field.acts.addAll(acts);
        } else over = n - 1;
    }

    private int from;
    /** No attack goes this many steps without anything to decide; a minute, against a dozen seconds for the longest seen. */
    private static final int LONGEST = 3600;
    public void strike(Kick k) { from = n; field.strike(k); run(); }

    /** Films more of what follows the end, up to a step. */
    public void after(int to) { while (over >= 0 && n <= to) { field.after(); keep(); } }

    /** Decisions so far, and the step of one of them. */
    public int marks() { return marks.size(); }
    public int mark(int i) { return marks.get(i).at; }
    public Field then(int i) { return marks.get(i).f; }

    /** Winds back to a decision: what came after it never happened. */
    public void back(int i) {
        while (marks.size() > i + 1) marks.remove(marks.size() - 1);
        Mark k = marks.get(i);
        field = k.f.copy();
        while (acts.size() > k.acts) acts.remove(acts.size() - 1);
        for (Act a : acts) if (a.off > k.at) a.off = Integer.MAX_VALUE;
        field.acts.addAll(acts);
        gapX = gapZ = outX = outZ = 0; upon = -1;
        n = k.at + 1; over = held = spilt = -1; from = 0;
        for (Track t : who) t.cut(n);
    }

    /** Who has the ball in their arms at a step, or -1. */
    public int held(int i) { return held >= 0 && i >= held && i < until ? holds : -1; }
    /** A ball in somebody's arms is where the arms are, once the body has been worked out; it gets there over a few steps. */
    public void carried(int i, float x, float y, float z) {
        float q = Math.min(1, (i - held + 1) / 7f);
        gapX = (x - rules[i * 3]) * q; gapZ = (z - rules[i * 3 + 2]) * q;
        ball[i * 3] = rules[i * 3] + gapX; ball[i * 3 + 1] = rules[i * 3 + 1] + (y - rules[i * 3 + 1]) * q; ball[i * 3 + 2] = rules[i * 3 + 2] + gapZ;
    }

    /** Who is dropping the ball onto their own boot at a step, or -1. */
    public int drops(int i) { return held >= 0 && i >= until && i <= until + 15 ? holds : -1; }
    /** On its way down the ball comes to where whoever dropped it really is, x and z away from where the rules have them, so that the boot meets it. */
    public void dropped(float x, float z) { gapX += (x - gapX) * 0.3f; gapZ += (z - gapZ) * 0.3f; }

    /**
     * How far from where the rules had it the ball last was in somebody's arms, because a fall had carried them there. It is let go and
     * kicked where they really are, and comes back to its reckoned way as it flies.
     */
    private float gapX, gapZ;
    private float at(int i, int c) {
        i = Math.max(0, Math.min(n - 1, i));
        float v = ball[i * 3 + c];
        if (c == 1 || held < 0 || i < until || i > until + 75) return v;
        float u = Math.max(0, (i - until - 17) / 58f);
        return v + (c == 0 ? gapX : gapZ) * (1 - u * u * (3 - 2 * u));
    }
    /** The ball at a time between steps. */
    public float ball(float t, int c) { int i = (int) Math.floor(t); float q = t - i, a = at(i, c); return a + (at(i + 1, c) - a) * q; }
}
