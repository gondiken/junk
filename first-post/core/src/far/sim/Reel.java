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
    private float[] ball = new float[3 * 1024];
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
        acts.clear(); marks.clear(); held = -1;
        n = 0; over = spilt = -1;
        keep();
        field.open();
        run();
    }

    private void keep() {
        if (n * 3 + 3 > ball.length) ball = java.util.Arrays.copyOf(ball, ball.length * 2);
        ball[n * 3] = field.ballX; ball[n * 3 + 1] = field.ballY; ball[n * 3 + 2] = field.ballZ;
        for (int i = 0; i < who.length; i++) who[i].add(field.men[i]);
        if (field.held() >= 0) { if (held < 0 || until < n) { held = n; holds = field.held(); } until = n + 1; }
        if (field.scrambling() && spilt < from) spilt = n;
        n++;
        for (int i = acts.size(); i < field.acts.size(); i++) acts.add(field.acts.get(i));
    }

    /** Films on to the next decision or to the end of the attack. */
    private void run() {
        while (!field.tick()) keep();
        keep();
        if (field.result == Field.RECEIVED) {
            Mark k = new Mark();
            k.at = n - 1; k.acts = acts.size(); k.f = field.copy();
            marks.add(k);
        } else over = n - 1;
    }

    private int from;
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
        field.acts.addAll(acts);
        n = k.at + 1; over = held = spilt = -1; from = 0;
        for (Track t : who) t.cut(n);
    }

    /** Who has the ball in their arms at a step, or -1. */
    public int held(int i) { return held >= 0 && i >= held && i < until ? holds : -1; }
    /** A ball in somebody's arms is where the arms are, once the body has been worked out; it gets there over a few steps. */
    public void carried(int i, float x, float y, float z) {
        float q = Math.min(1, (i - held + 1) / 7f);
        ball[i * 3] += (x - ball[i * 3]) * q; ball[i * 3 + 1] += (y - ball[i * 3 + 1]) * q; ball[i * 3 + 2] += (z - ball[i * 3 + 2]) * q;
    }

    private float at(int i, int c) { return ball[Math.max(0, Math.min(n - 1, i)) * 3 + c]; }
    /** The ball at a time between steps. */
    public float ball(float t, int c) { int i = (int) Math.floor(t); float q = t - i, a = at(i, c); return a + (at(i + 1, c) - a) * q; }
}
