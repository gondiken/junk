package hoop.game;

import hoop.M;
import hoop.gfx.Look;
import hoop.sim.*;

/** Ten small lessons. The coach sets up one moment on the court, and only the idea of the lesson works. */
public final class Coach {
    public static final int SPACE = 0, PAST = 1, BIG = 2, FAKE = 3, GUARD = 4, WAIT = 5, OUT = 6, CROSS = 7, STEAL = 8, PASS = 9, COUNT = 10;

    public static final String[] TITLES = {"Space", "Go past", "High numbers", "Fake", "Stand close", "Wait", "Bring it out", "Sharp turn", "Steal", "Pass"};
    /** What to do and when, in one or two short sentences. */
    public static final String[] SAY = {
        "Nobody near you? Hold Shoot, and let go in the gold.",
        "Somebody close? Run past them and tap Shoot at the hoop.",
        "A basket gives the number you stand on. Go to a 3, then shoot.",
        "They jump when you lift the ball? Tap Shoot for a fake, then go.",
        "Stand close to them, on the way to the hoop. No space, no gold.",
        "They may fake. Jump only when their feet leave the ground.",
        "You caught their miss? Take the ball out over the line first.",
        "They run beside you? Go one way, then turn sharply.",
        "The ball is on your side? Press Steal.",
        "They are all near you? Pass to the one with space."};
    /** The same idea afterwards, as advice. */
    public static final String[] ADVICE = {
        "When you have space, wait for the gold.",
        "When they stand close, run past them.",
        "Shoot from high numbers first.",
        "Tap for a fake when they like to jump.",
        "Stay close to them, so they have no gold.",
        "Jump when their feet leave the ground.",
        "Be under the hoop when they miss.",
        "Turn sharply when they run beside you.",
        "Steal when the ball is on your side.",
        "Look for the friend with space."};

    /** The same once more, for the list of lessons. */
    static final String[] SHORT = {"Free? Wait for gold", "Close? Run past them", "Shoot from a 3 or 4", "A tap makes them jump", "Give them no space", "Jump when they do", "Catch what they miss", "Lose them with a turn", "Take the ball away", "Find a friend with space"};

    static final int[] NEED = {2, 2, 2, 2, 2, 2, 1, 2, 2, 2};
    /** Which finger the hand points at: 0 none, 1 the big pad, 2 the small one, 3 the left thumb. */
    static final int[] HAND = {1, 3, 3, 1, 3, 0, 3, 3, 2, 2};

    public final int lesson;
    public final Match g;
    public int got;
    public float t, slow = 1;
    public boolean done;
    /** Said after a try. */
    public String word;
    public boolean good;
    public float wordT = 9;
    private float again = -1, close, gone, sinceFake = 9;
    private int tries;
    private boolean waited;

    static Look look() {
        Look l = new Look();
        l.skin = 0x8A4B2E; l.hair = 0xE8E0D2; l.cut = 0; l.beard = 1; l.shirt = 0x1F8A6B; l.trim = Kit.CREAM; l.shorts = Kit.INK; l.stripe = Kit.CREAM; l.print = 0; l.number = 0; l.band = 0; l.shoe = Kit.CREAM;
        l.wide = 1.06f;
        return l;
    }

    public Coach(int lesson) {
        this.lesson = lesson;
        int side = lesson == PASS ? 2 : 1;
        Man[] a = Road.mates(side, .3f), b = new Man[side];
        for (int i = 0; i < side; i++) { b[i] = Road.man(Road.PIP, 1, 3 + i, .3f); b[i].shaky = .02f; b[i].size = 1; b[i].hands = 1; b[i].spring = 1; b[i].sag = .1f; b[i].lag = .2f; }
        a[0].touch = 1.25f;
        g = new Match(new Court(lesson == BIG ? new float[][]{{0, 2.4f, 1}, {2.4f, 0, 1, 1, 1}, {-1, 99, 3, 1, 3}} : Road.FIRST, 0), a, b, 99, 0);
        g.lesson = true;
        g.help = .4f;
        stage();
    }

    private void stage() {
        Brain b = g.men[g.side].brain;
        Man c = g.men[g.side];
        float s = tries % 2 == 0 ? 1 : -1;
        c.pace = 1;
        switch (lesson) {
            case SPACE: g.stage(0, false, 1.5f * s, 6.6f, .5f * s, 2.8f); b.order = Brain.STAND_OFF; break;
            case PAST: g.stage(0, false, 0, 6.6f, .1f, 5.6f); b.order = Brain.STAY_CLOSE; c.pace = .82f; break;
            case BIG: g.stage(0, false, .8f * s, 6.0f, 0, 3.2f); b.order = Brain.STAND_OFF; break;
            case FAKE: g.stage(0, false, 0, 5.2f, .1f, 4.2f); b.order = Brain.BITE; c.pace = .85f; break;
            case GUARD: g.stage(1, false, 0, 3.6f, 1.2f * s, 7.4f); b.order = Brain.SHOOT_WHEN_OPEN; break;
            case WAIT: g.stage(1, false, 0, 3.9f, 0, 5.2f); b.order = Brain.FAKE_THEN_GO; c.pace = .8f; break;
            case OUT: g.stage(1, false, .3f * s, 2.9f, -2.2f * s, 5.2f); g.drop(.5f * s, 2.9f, 2.6f); b.order = Brain.STAND_OFF; break;
            case CROSS: g.stage(0, false, 0, 7.2f, 0, 6.0f); b.order = Brain.STAY_CLOSE; c.lag = .24f; break;
            case STEAL: g.stage(1, false, 0, 3.7f, 0, 6.0f); b.order = Brain.SWITCH; break;
            default: g.stage(0, false, 1.4f * s, 6.8f, -4.2f * s, 5.2f, .9f * s, 5.7f, .2f * s, 5.4f); b.order = Brain.STAY_CLOSE; g.men[3].brain.order = Brain.STILL; g.men[1].brain.order = Brain.STILL;
        }
        gone = 0;
        close = 0;
        sinceFake = 9;
        waited = false;
        again = -1;
    }

    private void yes(String w) { if (again >= 0) return; got++; say(w, true); tries++; again = 1.5f; }
    private void no(String w) { if (again >= 0) return; say(w, false); tries++; again = 1.5f; }
    private void say(String w, boolean ok) { word = w; good = ok; wordT = 0; }

    /** After each piece of time: did the idea happen? */
    public void step(Man me, float dt, float real) {
        t += real;
        gone += dt;
        wordT += dt;
        sinceFake += dt;
        if (again >= 0) {
            again -= dt;
            if (again < 0) { if (got >= NEED[lesson]) done = true; else stage(); }
        }
        // Nobody is kept here: after a while the lesson ends by itself.
        if (t > 75) done = true;
        Man c = g.men[g.side];
        slow = got == 0 ? .72f : got == 1 ? .86f : 1;
        if (again >= 0) return;
        float room = g.room(c);
        if (lesson == GUARD && g.handler() == c && gone > .6f) {
            if (room < .4f) close += dt; else close = Math.max(0, close - dt * .5f);
            if (close > 1.1f) yes("No space for me!");
        }
        if (lesson == WAIT && sinceFake > .55f && sinceFake < 5) { sinceFake = 9; if (me.state == Man.JUMP || me.state == Man.LAND) no("That was a fake"); else waited = true; }
        if (waited && me.state == Man.JUMP && c.inAir()) yes("Good. You waited");
        if (lesson == PASS && g.men[1].sinceCatch < .1f) yes("Good pass!");
        if (gone > 16) no(lesson == OUT || lesson == GUARD || lesson == WAIT ? "Once more" : lesson == STEAL ? "Go close, then Steal" : "Try it now");
    }

    public void event(Event e, Man me) {
        boolean ours = e.who != null && e.who.team == 0;
        boolean in = Math.abs(g.shotError) <= g.shotWindow;
        switch (e.what) {
            case Event.SCORE:
                if (!ours) { no(lesson == GUARD ? "Too much space" : lesson == WAIT ? "Now jump, too" : "Once more"); break; }
                if (lesson == SPACE) yes("In the gold!");
                else if (lesson == PAST) { if (g.shotFar < 2.6f) yes("You ran past me!"); else no("Now go to the hoop"); }
                else if (lesson == BIG) { if (e.value >= 3) yes("That is " + e.value + ". Now it is " + e.sheet.value); else no("Only 1. Go to a 3"); }
                else if (lesson == FAKE) { if (e.why == Why.FAKE || g.men[0].sinceFooled < 5) yes("I jumped too early!"); else no("Tap first, then go"); }
                else if (lesson == PASS) no("Good, but pass it");
                else no("Good, but try the idea");
                break;
            case Event.MISS:
                if (ours) no(g.shotWhy == Why.BLOCKED ? "Blocked. I was close" : !in ? g.shotError < 0 ? "Too early" : "Too late" : "So close. Once more");
                else if (lesson == GUARD) yes("No space, so I missed");
                else if (waited) no("Now jump, too");
                else no("Once more");
                break;
            case Event.OUT: no("Once more"); break;
            case Event.FAKED: if (!ours) sinceFake = 0; break;
            case Event.STEAL: if (ours && lesson == STEAL) yes("Got it!"); else no("Keep it away from me"); break;
            case Event.CLEARED: if (ours && lesson == OUT) yes("Now you may shoot"); break;
            case Event.CROSS: if (ours && lesson == CROSS) { if (me.sinceBeaten < .05f) yes("You lost me!"); } break;
            case Event.MUST_CLEAR: if (ours && lesson != OUT && lesson != STEAL) no("Good catch. Once more"); break;
            default:
        }
    }
}
