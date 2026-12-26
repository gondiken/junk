package sis.game;

import java.util.Random;
import sis.sim.*;

/**
 * A lesson: the coach sets up piles where one idea holds and other drops mostly fail, and lets you try until it has worked a few times. The first
 * time a fingertip shows the way; then you find it yourself. The coach plays by the same rules as everyone. The desktop check Lessons proves each pile.
 */
final class Drill {
    static final int SIDE = 0, CALM = 1, WAKE = 2, SOFT = 3, WHEN = 4, TURN = 5, COUNT = 6;
    /** The order they are taught in; they are saved by their number, so new ones go to the end above. */
    static final int[] ORDER = {SIDE, CALM, WAKE, TURN, SOFT, WHEN};
    /** The stop before which each is given: the next that needs it. */
    static final int[] BEFORE = {1, 3, 5, 10, 11, 7};
    static final String[] TITLE = {"Fill the high side", "Calm the one awake", "Wake one up", "Let go softly", "Wake or calm?", "Turn it first"};

    /** A pile: base; animals with their places; the one that is awake, or -1, and the way it wants; three to choose from; the idea it asks for; and what the fingertip shows: which, where, how high above. */
    static final class Pose {
        final int base, up, way, want, slot; final float[] ready; final int[] tray; final float x, lift; /** Taps that turn it right, for the lesson about turning. */ int taps;
        Pose taps(int n) { taps = n; return this; }
        Pose(int want, int base, double[] ready, int up, int way, int[] tray, int slot, double x, double lift) {
            this.want = want; this.base = base; this.up = up; this.way = way; this.tray = tray; this.slot = slot; this.x = (float) x; this.lift = (float) lift;
            this.ready = new float[ready.length]; for (int i = 0; i < ready.length; i++) this.ready[i] = (float) ready[i];
        }
        Pile pile(Kind[] kinds) {
            Pile p = new Pile(kinds, base, 2); p.seats = 99;
            for (int i = 0; i + 2 < ready.length; i += 3) { p.place((int) ready[i], ready[i + 1], ready[i + 2], -1); for (int k = 0; k < 150; k++) p.world.step(); }
            for (int k = 0; k < 200; k++) p.world.step();
            p.lull(); if (up >= 0) p.rouse(up, way, 1);
            return p;
        }
    }
    private static double[] at(double... d) { return d; }
    private static int[] of(int... d) { return d; }
    static final Pose[][] POSE = {
        { new Pose(SIDE, Pile.MELON, at(0, -.9, 0, 7, -1.05, 0, 4, -.55, 0), -1, 1, of(4, 1, 6), 1, .9, .1),
          new Pose(SIDE, Pile.BOAT, at(0, .9, 0, 7, .8, 0), -1, 1, of(4, 5, 7), 1, -.9, .1),
          new Pose(SIDE, Pile.MELON, at(2, .55, 0, 8, 1.15, 0, 5, 1.0, 0), -1, 1, of(3, 1, 5), 2, -.8, .1) },
        { new Pose(CALM, Pile.MELON, at(6, .9, 0, 0, -.4, 0, 8, .5, 0), 2, 1, of(3, 8, 2), 0, .5, .1),
          new Pose(CALM, Pile.BOAT, at(7, .05, 0, 0, .7, 0, 5, -.25, 0, 8, -.9, 0), 2, -1, of(3, 5, 4), 0, 0, .1),
          new Pose(CALM, Pile.MELON, at(1, .55, 0, 5, -.45, 0, 2, -.05, 0), 2, -1, of(1, 2, 3), 1, -.55, .1) },
        { new Pose(WAKE, Pile.MELON, at(8, -.8, 0, 1, .95, 0, 2, -.95, 0), -1, 1, of(8, 6, 4), 1, 0, 1),
          new Pose(WAKE, Pile.BOAT, at(6, .2, 0, 7, .8, 0, 1, -.65, 0), -1, 1, of(2, 8, 1), 1, 0, 1) },
        { new Pose(SOFT, Pile.MELON, at(6, -.95, 0, 5, .5, 0, 3, -.35, 0), -1, 1, of(0, 3, 7), 1, 0, .05),
          new Pose(SOFT, Pile.BOAT, at(7, .05, 0, 0, .7, 0, 5, -.25, 0, 8, -.9, 0), -1, 1, of(3, 5, 4), 0, .5, .05) },
        { new Pose(WAKE, Pile.MELON, at(8, -.65, 0, 7, .75, 0, 3, -.85, 0), -1, 1, of(2, 4, 6), 2, .05, 1),
          new Pose(CALM, Pile.MELON, at(1, -.65, 0, 2, .5, 0, 8, -.8, 0), 0, -1, of(4, 5, 8), 1, -.5, .1),
          new Pose(CALM, Pile.BOAT, at(0, -1.0, 0, 1, -.55, 0, 8, .4, 0), 2, 1, of(5, 0, 3), 2, .4, .1),
          new Pose(WAKE, Pile.MELON, at(0, -.35, 0, 6, .7, 0, 2, -.9, 0), -1, 1, of(2, 7, 5), 1, 0, 1) },
        { new Pose(TURN, Pile.MELON, at(6, -1.05, 0, 0, 1.1, 0, 5, .65, 0, 2, .2, 0), -1, 1, of(-1, 3, -1), 1, .3, .1).taps(2),
          new Pose(TURN, Pile.MELON, at(7, .45, 0, 2, .45, 0), -1, 1, of(-1, 0, -1), 1, -.6, .1).taps(4),
          new Pose(TURN, Pile.MELON, at(7, -.95, 0, 2, -.75, 0, 8, -.55, 0), -1, 1, of(-1, 6, -1), 1, .6, .1).taps(5) }
    };

    final int kind, need;
    int got, misses;
    /** Seconds since it began. */
    float spent;
    Drill(int kind) { this.kind = kind; need = POSE[kind].length; }

    Pose pose() { return POSE[kind][Math.min(got, need - 1)]; }
    boolean done() { return got >= need; }
    /** Full help the first time and after two failures; for the last lesson the second idea is shown once too. */
    boolean helped() { return got == 0 || misses >= 2 || kind == WHEN && got == 1; }

    /** What to do, in a few words. */
    String task(boolean mine) {
        if (!mine) return null;
        switch (kind) {
            case SIDE: return helped() ? "One side is up. Drop there." : "Which side is up?";
            case CALM: return helped() ? "One is awake! Put yours on it or beside it." : "One is awake. Calm it.";
            case WAKE: return helped() ? "Let go from high up to wake one." : "Wake one for me.";
            case SOFT: return helped() ? "No purple dots? Then let go." : "Wake nobody.";
            case TURN: return !helped() ? "Which way up will it hold?" : "Tap it to turn it. Then set it down.";
            default: return !helped() ? "Wake or calm?" : pose().want == CALM ? "One is awake: calm it." : "All asleep: wake one.";
        }
    }

    /** After your drop: whether it was the idea, and what the coach says. fell: how many; before and after: the tilt. */
    boolean good; String word; boolean reply;
    void judge(int fell, int calmed, int leapt, int woke, int awake, float x, float turn, float before, float after, boolean low) {
        int want = pose().want; good = false; reply = false;
        if (want == SIDE) {
            boolean high = x * before > 0;
            good = fell == 0 && high && Math.abs(after) < Math.abs(before) * 0.8f;
            word = good ? "Level again!" : high ? fell > 0 ? "Right side, but it slid off." : after * before < 0 ? "Too far out. Come in a little." : "Further out." : fell > 0 ? "That side was low already." : Math.abs(after) < 0.03f ? "Nearly! Further to the high side." : "It still leans. Try the high side.";
        } else if (want == CALM) {
            good = calmed > 0 && leapt == 0 && fell == 0 && awake == 0;
            word = good ? "Calm again!" : leapt > 0 ? "It was still awake, so it jumped." : fell > 0 ? "One fell off. Try another spot." : low ? "Calm, but you woke another. Try another spot." : "Calm, but you woke another. Lower it first.";
        } else if (want == TURN) {
            boolean turned = Math.abs(Math.IEEEremainder(turn, 2 * Math.PI)) > 0.3;
            good = fell == 0 && turned;
            word = good ? "Turned, it holds!" : fell == 0 ? "It held! Now try it turned." : turned ? "Good idea, wrong spot. Try again." : "It slid off. Tap it first to turn it.";
        } else if (want == WAKE) {
            good = reply = awake > 0 && fell == 0;
            word = good ? "Now it will jump on my turn!" : fell > 0 ? Math.abs(x) > 0.8f ? "One fell. Not so far out." : "One fell. Try another spot." : "All still asleep. Let go higher.";
        } else {
            good = woke == 0 && fell == 0;
            word = good ? "Nobody woke!" : woke > 0 ? low ? "One woke up. Try another spot." : "One woke up. Lower it first." : "One fell off. Find a flat spot.";
        }
        if (good) { got++; misses = 0; } else misses++;
    }

    /** The coach's answer to a pile with somebody awake: a soft drop that does not calm it, to show what that costs. */
    static Brain.Plan careless(Pile p, int[] tray, Random r) {
        Brain.Plan best = new Brain.Plan(); best.slot = 0; while (tray[best.slot] < 0) best.slot++;
        int who = p.turn;
        for (int s = 0; s < 3; s++) if (tray[s] >= 0) for (int i = -4; i <= 4; i++) {
            float x = i * 0.32f; Shape k = p.kinds[tray[s]].shape; float y = p.world.landing(k, x, p.top() + k.reach + 0.3f, 0);
            if (y < p.world.base.body.y - 0.1f) continue;
            Pile q = p.copy(); final boolean[] calm = {false}, leap = {false}; int was = q.fallen[who];
            q.listener = new Pile.Listener() { public void event(int what, Body b, float f) { if (what == Pile.CALMED) calm[0] = true; if (what == Pile.LEAPT) leap[0] = true; } };
            Body b = q.drop(tray[s], x, y + 0.08f, 0);
            for (int k2 = 0; k2 < 500 && q.phase != Pile.READY && q.phase != Pile.OVER; k2++) q.step();
            int lost = q.fallen[who] - was;
            // Its own animal should stay put: the jump alone is to blame.
            double score = (leap[0] ? 20 : 0) - (calm[0] ? 20 : 0) + 6 * Math.min(2, lost) - (b.touchedGround ? 5 : 0) + r.nextDouble();
            if (score > best.score) { best.score = score; best.slot = s; best.x = x; best.lift = 0.08f; best.a = 0; }
        }
        return best;
    }
}
