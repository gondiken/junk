package cut.game;

import cut.sim.Duel;
import cut.sim.Kite;

/**
 * One lesson: the old tortoise flies the other kite and sets up one real situation, again and again, until it has been answered well.
 * The rules are those of every match; only the tortoise's strength and patience are set, so that the idea is what works.
 */
final class Drill {
    static final int MOVES = 0, ABOVE = 1, LETGO = 2, WHEN = 3, READ = 4, COUNT = 5;
    /** The rival each lesson comes before; the movements are part of the very first match. */
    static final int[] BEFORE = {-1, 1, 2, 5, 3};
    static final String[] NAME = {"First moves", "Get above", "Let go", "Climb or let go?", "Surprise them"};
    /** What is worth keeping from each, said at its end. */
    static final String[][] KEEP = {{"Color cuts pale."}, {"The higher kite cuts.", "Fly above, then across."}, {"Color on your pale? Let go.", "A loose line is hard to cut."},
        {"Not touching yet? Climb.", "Already cutting you? Let go."}, {"They learn moves you repeat.", "Eyes shut? Do something else."}};
    /** The hand that shows what to do: none, a drag up, across, a lift, to and fro, a drag down. */
    static final int NONE = 0, UP = 1, ACROSS = 2, LIFT = 3, SWING = 4, DOWN = 5;
    private static final String CLIMB = "Not touching: climb!";
    /** Nobody is kept longer than this. */
    static final float LONGEST = 75;

    final int kind, need;
    /** How often it has gone well, and whether the lesson is over. */
    int good;
    boolean over;
    String words;
    int hand;
    /** Kind words after something went well or badly, for a moment. */
    private String said;
    private float saying;
    /** How fast time runs. */
    float pace = 1;
    float time;
    /** Where the kite should go, as a pale shape in the sky; not shown when aimX is below 0. */
    float aimX = -1, aimY;
    private float t, held, loose, slowed, end, sx, resting;
    /** The word on show and how long it has been there. */
    private String shown;
    private int shownHand;
    private float standing, cutting, moving, touching, ready, apart;
    private int phase, round, climbs, lets;
    private boolean fast, hit;
    private static final int HOVER = 0, COME = 1, SAW = 2, LEAVE = 3;

    Drill(int kind) {
        this.kind = kind;
        need = kind == ABOVE ? 2 : kind == LETGO ? 3 : kind == WHEN || kind == READ ? 3 : 1;
    }

    /** Sets both kites: the tortoise is mild where it only shows something. */
    void fit(Kite me, Kite it) {
        Gear.fit(it, 0, 0);
        me.tough = kind == LETGO || kind == WHEN ? 2.2f : 3;
        it.bite = kind == LETGO || kind == WHEN ? 1 : 0.2f;
        it.tough = kind == MOVES ? 0.4f : kind == READ ? 0.7f : 0.6f;
        me.steady = kind != READ;
    }

    private void say(String s, float long_) { said = s; saying = long_; }

    private void well(String s) {
        good++;
        say(s, 1.6f);
        if (good >= need) end = 1.7f;
    }

    /** Once a frame, before the kites move. */
    void step(Match m, boolean finger, float real) {
        time += real;
        saying -= real;
        t += real;
        pace = 1;
        hand = NONE;
        aimX = -1;
        words = null;
        if (end > 0) {
            end -= real;
            if (end <= 0) over = true;
        } else if (time > LONGEST) over = true;
        if (over) return;
        standing += real;
        if (m.state != Match.FIGHT) { words = shown = saying > 0 ? said : null; return; }
        Duel d = m.d;
        Kite me = d.kites[0], it = d.kites[1];
        boolean x = d.cross[1];
        boolean mine = x && Duel.colour(me, d.fromA[1]) > 0.5f, theirs = x && Duel.colour(it, d.fromB[1]) > 0.5f, danger = theirs && !mine, cuts = mine && !theirs && d.hurtB[1] > 0.12f;
        cutting = cuts ? 0.3f : cutting - real;
        held = finger ? held + real : 0;
        loose = finger ? 0 : loose + real;
        if (kind == ABOVE) above(me, it, x, mine, theirs, cuts);
        else if (kind == LETGO || kind == WHEN) attack(m, d, me, it, x, danger, finger, real);
        else if (kind == READ) read(m, me, it, x, mine, theirs, cuts, finger, real);
        else fly(it, 6.8f + 0.6f * (float) Math.sin(time * 0.7f), 8.5f, 0.5f);
        if (saying > 0) { words = said; hand = NONE; }
        // A word stays long enough to be read, unless it is time to let go, something was just done, or it is no longer true.
        if (CLIMB.equals(shown) && x || words != null && words.equals(shown) || shown == null || saying > 0 || hand == LIFT || standing > 0.9f) {
            if (words == null || !words.equals(shown)) standing = 0;
            shown = words;
            shownHand = hand;
        } else {
            words = shown;
            hand = shownHand;
        }
    }

    private void above(Kite me, Kite it, boolean x, boolean mine, boolean theirs, boolean cuts) {
        // The tortoise drifts, lower at first.
        fly(it, 6.3f + 0.9f * (float) Math.sin(time * 0.6f), (good == 0 ? 7 : 9.5f) + 0.5f * (float) Math.sin(time * 0.9f), 0.55f);
        float up = me.y - it.y;
        // A rule, not a report: it is still true while it is being read.
        if (cutting > 0 && up > 0) words = "Color cuts pale!";
        else if (up > 0 && mine && !theirs) { words = "Now pull across!"; hand = ACROSS; }
        else if (up < 1.2f && !(x && mine && !theirs)) {
            words = "Fly above their kite";
            hand = UP;
        } else if (!x) {
            boolean past = me.x > it.x + 0.7f;
            words = past ? "Now come down on it" : "Now fly across";
            hand = past ? DOWN : ACROSS;
        } else if (theirs) words = "Still color. Higher!";
        else words = "Swing over their kite";
        if (!cuts) { aimX = Math.min(9, it.x + (up < 1.2f && me.x < it.x ? -0.6f : 1.7f)); aimY = it.y + 3.4f; }
        if (good == 0 && x) pace = 0.65f;
    }

    /** The tortoise comes from above and saws; in the second lesson it comes slowly every other time, so that there is time to climb. */
    private void attack(Match m, Duel d, Kite me, Kite it, boolean x, boolean danger, boolean finger, float real) {
        // A loose line is safe enough here to see that it helps.
        it.bite = phase == HOVER || phase == LEAVE ? 0 : finger ? 1 : 0.25f;
        if (phase == HOVER) {
            // Everyone starts from the same place, with room above and the lines apart.
            float px = 3.6f, py = Math.min(8.5f, d.top - 4), dx = me.x - px, dy = me.y - py;
            fly(it, 8.6f, py + 2.6f, 0.9f);
            ready = finger && !x && dx * dx + dy * dy < 5 ? ready + real : 0;
            words = !finger ? "Hold and fly" : ready > 0 ? "Here it comes" : "Fly to the ghost kite";
            hand = finger ? NONE : SWING;
            if (ready == 0) { aimX = px; aimY = py; }
            if (ready > 0.6f && t > (round == 0 ? 2 : 1) || t > 9 && finger && !x) {
                ready = 0;
                phase = COME;
                t = 0;
                hit = false;
                resting = 0;
                // Every round begins with a whole line.
                me.strands = 3;
                m.looks[0].mend();
                fast = kind == LETGO || climbs > lets;
                sx = it.y;
                slowed = apart = 0;
            }
            return;
        }
        if (phase == COME) {
            // Past the pupil's kite and above it, so that its colour lies on the pale end of the line.
            if (fast) fly(it, me.x - 2.0f, me.y + 2.6f, 1); else fly(it, Math.max(1, me.x - 1.8f), Math.min(d.top - 1.8f, Math.max(sx, me.y + 1.6f)), 0.17f);
            if (!x) apart += real;
            words = fast ? "Here it comes" : x ? "Higher!" : CLIMB;
            if (!fast) {
                hand = UP;
                sx = Math.max(sx - real * 0.3f, 6);
                if (!danger && finger && held > 0.3f && t > 0.8f && me.y > it.y + 0.4f) {
                    climbed();
                    return;
                }
            }
            if (danger) { phase = SAW; t = 0; hit = finger; }
            else if (t > 7) leave();
            return;
        }
        if (phase == SAW) {
            float a = (float) Math.atan2(it.y - it.hy, it.x - it.hx), s = Math.sin(t * 5) > 0 ? 1 : -1;
            fly(it, me.x - 1.9f + 1.6f * s * (float) Math.cos(a), me.y + 2.8f + 1.6f * s * (float) Math.sin(a), 0.75f);
            if (finger && danger) {
                hit = true;
                words = "Let go!";
                hand = LIFT;
                // Time nearly stops the first times, so that there is time to see it.
                if (round < 2 && slowed < 3) { pace = 0.16f; slowed += real; }
                else if (round < 4 && slowed < 1) { pace = 0.4f; slowed += real; }
            } else if (!finger) words = "Loose: hard to cut";
            else { words = "Let go!"; hand = LIFT; }
            touching = x ? 0.5f : touching - real;
            if (!finger && touching > 0) resting += real;
            if (hit && resting > 0.75f) {
                leave();
                if (kind == WHEN && !fast) say(apart > 1.3f ? "Safe. Next time, climb!" : "Safe!", 1.6f);
                else if (kind == WHEN && ++lets > 1) say("Safe!", 1);
                else well(kind == WHEN ? "Yes! It touched you." : good == 0 ? "Good! Harder to cut." : "Good! Now fly again.");
            } else if (!hit && t > 3 || !danger && t > (hit ? 6 : 2.5f)) leave();
            return;
        }
        fly(it, 8.2f, Math.min(d.top - 1.5f, me.y + 3), 1);
        words = finger ? "Fly on" : "Now hold again";
        if (t > 1.6f) { phase = HOVER; t = 0; }
    }

    private void climbed() {
        leave();
        if (climbs == 2) say("Good! You are above.", 1.4f); else { climbs++; well("Good! You are above."); }
    }

    private void leave() { phase = LEAVE; t = 0; round++; }

    private void read(Match m, Kite me, Kite it, boolean x, boolean mine, boolean theirs, boolean cuts, boolean finger, float real) {
        fly(it, 6.6f + 0.7f * (float) Math.sin(time * 0.5f), 8.5f + 0.5f * (float) Math.sin(time * 0.8f), 0.55f);
        float sure = m.beat.sure;
        if (good == 0) {
            words = "Swing left and right";
            hand = SWING;
            if (t > 12) words = "The same swing, again";
            if (sure > 0.55f) { well("Eyes shut: it knows!"); saying = 1.1f; t = 0; }
        } else if (good == 1) {
            words = sure > 0.5f ? t < 3 ? "Now nothing cuts" : "Change your move!" : "Fly a new way";
            // Only flying on in a new way counts, not holding still.
            moving = sure < 0.35f && finger && me.speed() > 2 ? moving + real : moving;
            if (moving > 0.5f) well("Good! It lost you.");
        } else {
            // The hard part is done; the cut itself should not take long.
            it.tough = 0.4f;
            above(me, it, x, mine, theirs, cuts);
            if (sure > 0.5f) { words = "Again? Change!"; hand = NONE; }
        }
    }

    /** One strand parted. */
    void strand(boolean own, boolean fromAbove, int left) {
        if (over || end > 0) return;
        if (own) {
            if ((kind == LETGO || kind == WHEN) && (left == 0 || held > 0.4f)) { say(held > 0.4f ? "You held on too long" : "Ouch! Try again", 1.6f); leave(); }
        } else if (kind == WHEN) {
            if (fromAbove && phase != LEAVE) climbed();
        } else if (kind == READ && good == 2) well("Cut! Well done.");
        else if (left == 0 && (kind == ABOVE || kind == MOVES)) {
            if (kind == ABOVE && !fromAbove) say("Good. Now from above", 1.8f); else well(good + 1 < need ? "Good! Once more" : "Well done!");
        }
    }

    private static void fly(Kite k, float x, float y, float most) {
        float ax = x - k.x, ay = y - k.y, l = (float) Math.sqrt(ax * ax + ay * ay) + 1e-4f, p = Math.min(most, l / 1.3f);
        k.hold = true;
        k.cx = ax / l * p;
        k.cy = ay / l * p;
    }
}
