package qc.game;

import qc.gfx.Look;
import qc.sim.*;

/**
 * The coach sets up one real situation a few times. Only the idea of the lesson beats the coach; anything else comes
 * back. The help (time that waits, a finger that shows the swipe) fades as it works and returns after two misses.
 */
public final class Lesson extends Task {
    public static final int OPEN = 0, GOLD = 1, HIGH = 2, DROP = 3, NET = 4, COME = 5, WHICH = 6, COUNT = 7;
    /** How many rivals have been beaten when each lesson is due. */
    static final int[] AFTER = {2, 1, 3, 4, 6, 8, 10};
    /** The order in which they are given before matches: the gold ball first, because it shows up at once. */
    static final int[] ORDER = {GOLD, OPEN, HIGH, DROP, NET, COME, WHICH};
    static final String[] NAME = {"Hit where they are not", "Gold ball: hit hard", "In trouble: go high", "Far away: drop it short", "At the net: past or over", "Come in and finish", "Which shot now?"};
    static final String[] ABOUT = {"Make them run. A player on the run sends back a weak ball.", "A weak ball turns gold. Then swipe fast. Other balls, swipe easy.",
        "Stretched or late? A high ball gives you time to get back.", "When they are far off to one side, play it just over the net.",
        "Never hit it straight at someone at the net.", "When your ball sends them far wide, step to the net and hit the next one in the air.", "All of it together. You choose."};
    /** Seconds after which a lesson ends by itself: without a touch, and in any case. */
    static final float ALONE = 40, LONGEST = 120;

    public final int kind, need;
    public int got, tries;
    private int flaws;
    /** What the coach says now, and for how much longer when it is an answer to a stroke. */
    String told = "";
    float toldT, spent, alone;
    /** The ball has been answered: what the coach says about it stays until the next one. */
    boolean touched;

    public Lesson(int kind) {
        this.kind = kind;
        need = kind == GOLD || kind == WHICH ? 4 : 3;
    }

    static Look look() {
        Look l = new Look(0xA66F4A, 0xE8E4DC, Look.CAP, 0xF6F2E8, 0x2F3E57, 0xD8563A, false, 1.06f);
        l.pattern = Look.BAND_WIDE;
        l.second = 0xD8563A;
        l.racket = 0xD8563A;
        l.racketTip = 0xF6F2E8;
        return l;
    }

    /** The situation of the ball to come. The last lesson goes through four of them. */
    int now() {
        return kind != WHICH ? kind : new int[]{GOLD, HIGH, OPEN, NET}[got & 3];
    }

    private boolean plain() {
        return kind == GOLD && got == 2;
    }

    private boolean over() {
        return now() == NET && (got & 1) == 1 && kind == NET;
    }

    private int side() {
        return (got & 1) == 0 ? 1 : -1;
    }

    /** 1 while everything is shown, 0 when the pupil is alone. */
    float help() {
        if (flaws >= 2) return 1;
        if (kind == WHICH) return 1; // here thinking is what matters
        return got == 0 || plain() || over() ? 1 : got == 1 || kind == GOLD ? 0.7f : 0.45f;
    }

    boolean shows() {
        return flaws >= 2 || kind != WHICH && (got == 0 || plain() || over());
    }

    /** What to do, in as few words as possible. */
    String ask() {
        if (kind == WHICH && flaws < 2) return "What now?";
        switch (now()) {
            case OPEN: return got == 0 ? "Hit it away from me" : "Away from me again";
            case GOLD: return plain() ? "Not gold: swipe easy" : "Gold! Swipe fast";
            case HIGH: return "In trouble! Swipe long and slow";
            case DROP: return "I am far away. Swipe short and slow";
            case NET: return over() ? "Now over me: long and slow" : "I am at the net. Hit it past me";
            default: return came ? "Hit it before it bounces" : "Tap the court near the net";
        }
    }

    /** The swipe that would answer this ball: where to, and how fast. */
    void show(Shot s, Match m) {
        int d = side();
        switch (now()) {
            case OPEN: s.set(-d * 2.9f, -8.6f, 0.35f, 0, false); break;
            case GOLD: s.set(d * 2.6f, -8.4f, plain() ? 0.35f : 0.9f, 0, false); break;
            case HIGH: s.set(0, -10, 0.1f, 0, false); break;
            case DROP: s.set(-d * 1.8f, -3.1f, 0.12f, 0, false); break;
            case NET: if (over()) s.set(0, -10, 0.1f, 0, false); else s.set(3.3f, -8.2f, 0.4f, 0, false); break;
            default: s.set(-d * 2.6f, -7, 0.5f, 0, false);
        }
    }

    /** For checks: the same, from outside. */
    public void answer(Shot s, Match m) {
        show(s, m);
    }

    boolean came;

    @Override
    public void place(Match m) {
        good = touched = came = false;
        int d = side();
        Athlete a = m.p[0], b = m.p[1];
        a.energy = b.energy = 1;
        a.go(0, 12.4f);
        switch (now()) {
            case OPEN: b.go(2.6f * d, -12.2f); break;
            case HIGH: a.go(-1.3f * d, 12.6f); b.go(0, -11.6f); break;
            case DROP: b.go(3.2f * d, -14); break;
            case NET: b.go(0, -3.3f); break;
            case COME: b.go(3.2f * d, -10.5f); break;
            default: b.go(0, -12.4f);
        }
    }

    @Override
    public boolean ready(Match m) {
        if (toldT > 0) return false;
        if (kind == COME) {
            came = m.p[0].tz < 6.2f && m.p[0].z < 6.8f;
            return came;
        }
        return true;
    }

    @Override
    public void feed(Match m) {
        int d = side();
        switch (now()) {
            case OPEN: m.send(-0.7f * d, 8.8f, 15, 0.3f, false); break;
            case GOLD: if (plain()) m.send(0.7f * d, 9.2f, 16, 0.3f, false); else m.send(0.6f * d, 6.6f, 12.5f, 0.8f, true); break;
            case HIGH: m.send(2.9f * d, 9.4f, 15, 0.3f, false); break;
            case DROP: m.send(-0.6f * d, 7.6f, 14, 0.4f, false); break;
            case NET: m.send(0.8f, 8.8f, 13, 0.3f, false); break;
            default: m.send(m.p[0].x + 0.35f * d, 7.2f, 15.5f, 0.5f, true);
        }
        tries++;
    }

    private void say(String s) {
        told = s;
        toldT = 1.7f;
    }

    @Override
    public void judge(Match m, Stroke s) {
        if (touched) return;
        touched = true;
        Athlete b = m.p[1];
        float z = Math.abs(s.shot.z), off = (s.shot.x - b.x);
        boolean w = kind == WHICH;
        switch (now()) {
            case OPEN:
                good = Math.abs(off) > 2.5f && s.shot.x * side() < 0.4f && !s.lob;
                say(good ? w ? "Right! Away from me" : "I can't get there!" : s.lob ? "Too high. I have time" : Math.abs(off) < 1.8f ? "I was standing there" : "Further away from me");
                break;
            case GOLD:
                if (plain()) {
                    good = !s.hard() && !s.lob;
                    say(good ? "Good. Wait for gold" : s.lob ? "Too slow. That goes high" : "Too hard without gold");
                } else {
                    good = s.shot.pace >= 0.42f;
                    if (good) s.shot.pace = Math.max(s.shot.pace, 0.75f);
                    say(good ? w ? "Right! Gold: hit hard" : "Too fast for me!" : w ? "It was gold: hit it hard" : "Faster! Gold is your chance");
                }
                break;
            case HIGH:
                s.trouble = true;
                s.quality = Math.min(s.quality, 0.55f);
                good = s.lob;
                say(good ? "Now you have time again" : s.shot.pace > 0.13f ? "Slower! It must go high" : "Longer! It must go high");
                break;
            case DROP:
                good = s.drop;
                say(good ? "Too far for me to run!" : s.shot.pace > 0.4f ? "Slower! Just over the net" : "Shorter! Just over the net");
                break;
            case NET:
                // Where the ball passes the coach
                float t = (s.from.z - b.z) / (s.from.z + z), by = s.from.x + (s.shot.x - s.from.x) * t - b.x;
                boolean past = Math.abs(by) > 1.75f && !s.lob;
                good = over() ? s.lob : w ? past || s.lob : past;
                say(good ? s.lob ? "Over my head!" : "Past me!" : over() ? past ? "Good, but now go over me" : s.shot.pace > 0.13f ? "Slower! It must go high" : "Longer! It must go high" : s.lob ? "Good, but now go past me" : "Straight to me!");
                break;
            default:
                good = m.bounces == 0 && Math.abs(off) > 1.8f;
                say(good ? "No time for me!" : m.bounces > 0 ? "Hit it before it bounces" : "I was standing there");
        }
        if (!Court.inSingles(s.shot.x, s.shot.z)) {
            good = false;
            say("That is over the line");
        }
    }

    @Override
    public void ended(Match m, boolean hit) {
        if (!touched) {
            say(kind == COME ? "Swipe before it bounces" : "Swipe when the ball comes");
            flaws++;
        } else if (good) {
            got++;
            flaws = 0;
        } else flaws++;
    }

    @Override
    public boolean done() {
        return got >= need || late();
    }

    boolean late() {
        return spent > LONGEST || alone > ALONE;
    }
}
