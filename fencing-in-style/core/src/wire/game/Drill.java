package wire.game;

import wire.gfx.*;
import wire.sim.*;

/**
 * A lesson: the coach sets up one real situation again and again until the idea has worked a few times. The coach plays by the same rules as
 * everyone and is always on guard, so only the idea works. Help (slower time, a hand that shows the movement) fades as it succeeds.
 */
final class Drill {
    static final int MISS = 0, FAKE = 1, ROOM = 2, LOW = 3, PARRY = 4, WHEN = 5, COUNT = 6;
    /** The rival before whom each is given. */
    static final int[] BEFORE = {1, 2, 3, 10, 4, 5};
    private static final String[] IDEA = {"Strike after a miss", "Fool a ready blade", "Leave them no room", "Parry low, strike", "Parry, then strike", "Far: back off. Close: parry."};
    final int kind, need; int got; private final App a; private float wait = 0.9f, t, shown, idle, told, spent; private int fails, flaws; private String last = "", tell; private boolean tried, away, answer;

    Drill(App a, int kind) { this.a = a; this.kind = kind; need = kind == ROOM ? 2 : kind == WHEN ? 4 : 3; }
    static Look look() { Look l = Cast.look(Save.ROAD - 1); l.hat = 0; l.mask = 0; l.tall = 1; l.metal = 0x3a4250; l.color = 0x6a4a9a; l.sash = 0; l.cheer = 2; return l; }
    static Kit kit() { Kit k = new Kit(); k.wind = 0.60f; k.recover = 0.85f; k.speed = 1.7f; k.cover = 0.30f; k.stray = 0.62f; return k; }
    void shelf(Duel d) { d.left = kind == ROOM ? -2.2f : -3.0f; d.right = kind == ROOM ? 2.0f : 2.8f; d.startGap = 1.32f; d.goal = 99; if (kind == ROOM) d.f[1].kit.speed = 2.2f; }
    String idea() { return IDEA[kind]; }
    /** What the coach says after a loss that this lesson is about. */
    static String advice(int kind) { return kind == ROOM ? "Keep room behind you" : IDEA[kind]; }
    boolean done() { return got >= need; }

    /** The coach's moves. */
    void step(float dt) {
        Duel d = a.d; if (d.phase != Duel.FIGHT) return; if (spent > 75 || done() && told <= 0) { d.stop(); return; } Fencer me = d.f[1], it = d.f[0]; float g = d.gap(), mine = me.kit.reach(), its = it.kit.reach(); wait -= dt; me.pace = 1;
        // Always ready: a plain lunge meets the blade, unless it is away already.
        if (it.act == Fencer.WIND && it.t > 0.12f && g < its + (kind == ROOM ? 0.02f : 0.35f) && me.act == Fencer.GUARD && !(kind == ROOM && cornered(d))) { me.parry(it.line); return; }
        // From far away there is time to take a lunge back when it is parried: that is why a step back is better there.
        if (kind == WHEN && far() && me.act == Fencer.WIND && it.act == Fencer.PARRY && !answer && me.feint()) return;
        if (me.act == Fencer.GUARD) answer = false;
        if (me.act != Fencer.GUARD) { me.want = me.x; return; }
        if (kind == FAKE) { me.want = it.body() + its - 0.30f; me.pace = 0.6f; return; }
        if (kind == ROOM) { me.want = it.body() + its + 0.10f; if (me.want > d.right) me.want = d.right; return; }
        // Which answer is right depends on the distance alone. Twice it is told, then it is for the pupil to see.
        if (kind == WHEN) {
            if (me.act == Fencer.GUARD && it.act == Fencer.PARRY && far() && it.exposed() && g < mine && me.lunge(Fencer.HIGH, false)) { me.wind = 0.20f; wait = 1.5f; answer = true; return; }
        }
        // The others wait for a lunge: it comes from just within reach, at a steady beat.
        if (it.x < d.left + 0.9f && it.act == Fencer.GUARD) { away = true; me.want = Math.min(me.x + 0.6f, 0.4f); wait = Math.max(wait, 0.5f); return; }
        if (it.x > d.left + 1.2f) away = false;
        float in = kind == WHEN ? far() ? 0.12f : 0.80f : 0.24f; me.want = it.body() + mine - in - 0.06f; me.pace = in > 0.5f ? 1 : 0.6f; if (wait <= 0 && it.act == Fencer.GUARD && g < mine - (kind == WHEN ? in : 0.10f) && (kind != WHEN || g > mine - in - 0.16f) && me.lunge(kind == LOW ? Fencer.LOW : Fencer.HIGH, false)) wait = 1.5f;
    }
    /** Whether the next lunge comes from the edge of reach: far, close, close, far. */
    private boolean far() { return got == 0 || got == 3; }
    private static boolean cornered(Duel d) { return d.right - d.f[1].x < 0.28f; }
    /** The help is full the first time, half the second, and comes back after two failures. */
    private float help() { return flaws >= 2 || got == 0 || kind == WHEN && got == 1 ? 1 : got == 1 && need > 2 ? 0.5f : 0; }
    private boolean gold() { return a.d.f[1].exposed() || a.d.f[0].chance > 0 || kind == ROOM && cornered(a.d); }

    /** How fast time runs. */
    float pace() {
        Duel d = a.d; if (d.phase != Duel.FIGHT) return 1; if (told > 0.25f && fails <= 3) return 0.04f; float h = help(); if (h == 0 || idle > 3.5f) return 1; Fencer me = d.f[0], it = d.f[1]; float slow = 1 - 0.75f * h;
        // Who parries when told to has done it right: the blade stays up until the coach's comes.
        if ((kind == PARRY || kind == WHEN && !far() || kind == LOW && me.line == Fencer.LOW) && me.act == Fencer.PARRY && me.t > me.kit.cover - 0.10f && (it.act == Fencer.WIND || it.act == Fencer.THRUST && !it.stopped)) me.t = me.kit.cover - 0.10f;
        if (gold() && kind != ROOM) return me.act == Fencer.GUARD || me.act == Fencer.PARRY ? slow * 0.7f : 1;
        if (kind == FAKE && me.act == Fencer.WIND) return 1 - 0.6f * h;
        if (it.act == Fencer.WIND && it.t > it.wind * 0.35f && (kind == MISS || kind == WHEN && far() ? me.v > -0.2f && d.gap() < it.kit.reach() + 0.05f : !me.covers() && (kind != WHEN || me.v > -0.2f))) return slow;
        if (it.act == Fencer.THRUST && !it.stopped && kind != MISS && !(kind == WHEN && (far() || me.v < -0.2f)) && !me.covers()) return Math.max(0.35f, slow); return 1;
    }
    void event(int kind, int who) {
        if (kind == Duel.E_PARRY && who == 1) { tried = true; fails++; flaws++; say(this.kind == ROOM ? "I had room" : "I was ready", 1.15f); }
        else if (kind == Duel.E_SHORT && who == 0 && this.kind == ROOM) { flaws++; say("I had room", 0.9f); }
        // Here the choice is the matter: from far away it is right once the coach has missed.
        else if (kind == Duel.E_SHORT && who == 1 && this.kind == WHEN && far() && !answer) { got++; flaws = 0; idle = 0; say("I missed!", 1.2f); a.sound.good(); }
        else if (kind == Duel.E_FEINT && who == 0) { idle = 0; Duel d = a.d; if (d.gap() < d.f[0].kit.reach() + 0.35f && this.kind != ROOM) d.f[1].parry(d.f[0].line); /* A quick fake is believed too. */ }
        else if (kind == Duel.E_RESET) { away = false; wait = 0.7f; idle = 0; }
    }
    private void say(String w, float time) { tell = w; told = time; }
    /** A touch: says whether it was the idea of this lesson. */
    boolean touch(int who) {
        boolean far = far();
        int w = a.d.why; boolean good = who == 0 && (kind == MISS ? w == Duel.MISSED : kind == WHEN ? w == (far() ? Duel.MISSED : Duel.PARRIED) : kind == FAKE ? w == Duel.FOOLED : kind == ROOM ? w == Duel.CORNERED || w == Duel.EDGE : w == Duel.PARRIED);
        if (good) { got++; flaws = 0; idle = 0; say(kind == MISS || kind == WHEN && far ? "I missed!" : kind == FAKE ? "I fell for it!" : kind == ROOM ? "Cornered!" : "Well parried!", 1.4f); a.sound.good(); }
        else if (kind == WHEN && w != Duel.EDGE && w != Duel.LINE && w != Duel.DOWN && !(who == 1 && (w == Duel.MISSED || w == Duel.PARRIED))) { flaws++; say(who == 0 ? w == Duel.MISSED ? "Good! Now parry me" : "Wait for me" : who == 2 ? "Both lunged" : far ? "Far: back off" : "Close: parry", 1.4f); }
        else { flaws++; say(who == 1 && w != Duel.STOOD && w != Duel.BACKED && w != Duel.LATE && w != Duel.TARDY ? w == Duel.LINE ? "Swipe down: low" : w == Duel.DOWN ? "Tap: high" : w == Duel.EDGE ? "Stay on the shelf" : Why.words(w, 1, "I") : who == 0 ? kind == MISS ? "Make me miss" : kind == FAKE ? "Fool me" : kind == ROOM ? "Corner me first" : "Parry me first" : who == 2 ? "Both lunged" : kind == MISS ? "Step back sooner" : kind == LOW ? "Swipe down sooner" : kind == PARRY ? "Tap sooner" : "Mind my point", 1.4f); }
        return good;
    }
    void draw(Stage s, float dt) {
        Duel d = a.d; if (d.phase == Duel.OVER) return; t += dt; idle += dt; spent += dt; told = Math.max(0, told - dt); Fencer me = d.f[0], it = d.f[1]; String w; int hand = -1; boolean helped = help() > 0;
        boolean low = it.act == Fencer.WIND || it.act == Fencer.THRUST && !it.stopped;
        if (told > 0) w = tell; else if (d.phase != Duel.FIGHT) w = null;
        else if (gold() && me.act != Fencer.WIND && me.act != Fencer.THRUST) { boolean near = d.gap() < me.kit.reach() - 0.03f; w = kind == ROOM ? "Now strike!" : near ? "Gold: strike!" : "Step in, strike!"; hand = near || kind == ROOM ? Coach.FLICK : Coach.DRAG; }
        else if (gold()) w = last;
        else if (away && it.act == Fencer.GUARD) { w = "Come closer"; hand = Coach.DRAG; }
        else if (kind == MISS) { w = low ? "Step back!" : "Make me miss"; hand = low ? Coach.AWAY : -1; }
        else if (kind == WHEN) { boolean say = got < 2 || flaws >= 2; w = !low ? "Far or close?" : say ? far() ? "Far: back off!" : "Close: parry!" : last.startsWith("Far or") ? last : "Far or close?"; hand = low && say ? far() ? Coach.AWAY : Coach.TAP : -1; }
        else if (kind == FAKE) { w = got > 0 ? "Fool me again" : fails >= 2 ? "Flick, pull back" : tried ? "Fool me first" : "Try to hit me"; hand = tried || got > 0 ? Coach.FEINT : -1; }
        else if (kind == ROOM) { w = "Corner me"; hand = Coach.DRAG; }
        else if (kind == LOW) { w = low ? "Swipe down!" : "Parry me low"; hand = low ? Coach.DOWN : -1; }
        else { w = low ? "Tap!" : "Parry me"; hand = low ? Coach.TAP : -1; }
        if (w == null) { shown = Math.max(0, shown - dt * 3); return; } if (!w.equals(last)) { last = w; shown = 0; t = 0; } shown = Math.min(1, shown + dt * 3.2f); Coach.words(a, s, w, shown, a.looks[1].color); if (hand >= 0 && helped) Coach.hand(s.over, s, hand, t);
    }
}
