package wire.sim;

import java.util.Random;

/** Fences for the computer. It sees the other only after its reaction time, and answers by its habits. */
public final class Brain {
    public final Duel d; public final Fencer me, it; public Habit h;
    /** Makes a rival attack less often, and leave more openings to one who mixes attack and defence, after the player has lost to it. */
    public float ease = 0;
    private final Random r;
    private float feet, next, wait = 0.6f;
    private float answerAt = -1; private int answer, answerLine; private float seenAt = -1;
    private int sawAct = -1; private float feintAt = -1; private int feintTurns; private boolean follow;
    private float openAt = -1;
    /** What the other tends to do: plain lunges, parries at the first sign, and lunges taken back. */
    private float plain = 0.25f, jumpy = 0, tricky = 0;
    private static final int NONE = 0, PARRY = 1, HOP = 2, COUNTER = 3, BACK = 4;

    public Brain(Duel d, int side, Habit h, long seed) { this.d = d; me = d.f[side]; it = d.f[1 - side]; this.h = h; r = new Random(seed); }
    private boolean roll(float p) { return r.nextFloat() < p; }
    private float react() { return Math.max(0.12f, (h.react + (r.nextFloat() - 0.4f) * h.wobble) * (1 - 0.40f * read())); }
    /** How well it reads one who always lunges the same way: it is ready before the point comes. */
    private float read() { return Math.min(1, h.learn * Math.max(0, plain - 0.35f) * 2.2f); }
    /** The help after lost fights is for those who fence, not for those who only lunge. */
    private float mild() { return Math.max(0, 1 - 1.5f * plain); }
    /** Comes forward and lunges now, when a lesson waits for it. */
    public void go() { if (me.act == Fencer.GUARD && answerAt < 0) { feet = -0.35f; next = 0.5f; if (d.gap() < me.kit.reach() - 0.1f) attack(false, false); } }
    public void reset() { answerAt = openAt = feintAt = -1; wait = 0.4f + 0.5f * r.nextFloat(); sawAct = -1; follow = false; }

    public void step(float dt) {
        if (d.phase != Duel.FIGHT) { sawAct = -1; return; }
        if (me.act == Fencer.FALL || me.act == Fencer.STRUCK) return;
        float gap = d.gap(), mine = me.kit.reach(), its = it.kit.reach(); wait -= dt;
        watch(gap, mine, its);
        // A lunge that was only meant to be seen is taken back; then comes the real one.
        if (feintAt >= 0 && me.act == Fencer.WIND && me.t >= feintAt) { feintAt = -1; me.feint(); follow = true; wait = 0.06f + 0.06f * r.nextFloat(); }
        if (answerAt >= 0 && d.clock >= answerAt) act(gap, mine);
        if (openAt >= 0 && d.clock >= openAt) { openAt = -1; if ((it.exposed() || me.chance > 0 || it.sinceFeint < 0.35f) && soon(gap) < mine + 0.02f) attack(false, false); }
        if (me.chance > 0 && me.act == Fencer.GUARD && openAt < 0 && gap < mine + 0.1f) { openAt = (float) d.clock + 0.10f + 0.12f * r.nextFloat() + ease * 0.15f; if (!roll(Math.max(0.45f + 0.55f * h.punish, read()))) openAt += 0.6f; }
        if (me.act == Fencer.GUARD && wait <= 0 && answerAt < 0) {
            float per = h.eager * dt * (1 - 0.45f * ease * mild()) * (1 - 0.6f * h.learn * plain) * (1 - 0.35f * read());
            if (follow) { follow = false; wait = 0.5f; if (gap < mine + 0.1f) attack(false, false); }
            else if (gap < mine - 0.08f && roll(per * (1.2f + d.quiet * 0.12f))) attack(true, false);
            else if (h.run > 0 && gap > mine && gap < mine + 0.85f && roll(per * h.run * 1.6f * (1 - 0.8f * read()))) attack(false, true);
        }
        walk(dt, gap, mine, its);
    }

    /** The distance there will be when a lunge begun now arrives: one that hangs in a lunge is about to draw back. */
    private float soon(float gap) {
        float left = it.act == Fencer.RECOVER ? it.back() * 0.42f - it.t : it.act == Fencer.OPEN ? 0.62f * 0.42f - it.t : 9, arrive = (me.chance > 0 ? 0.10f : me.kit.wind) + 0.06f;
        return left > arrive ? gap : gap + it.out * Math.min(1, (arrive - left) * 5);
    }
    /** Notices what the other begins to do, once each time. */
    private void watch(float gap, float mine, float its) {
        if (it.act != sawAct) {
            int old = sawAct; sawAct = it.act;
            if (it.act == Fencer.WIND) {
                seenAt = (float) d.clock; float late = react(); if (it.riposte) late *= 0.75f;
                float learnt = h.learn * plain, p = h.parry + (1 - h.parry) * Math.max(learnt * 0.85f, read() * 0.95f); p *= 1 - 0.55f * ease * mild();
                // One who always fakes first is known by it: the lunge after the fake is the one to parry.
                if (it.sinceFeint < 1.2f) p = Math.max(p, tricky * (0.55f + h.learn) * (1 - 0.6f * ease * (1 - tricky)));
                // With no room behind, nerves fail, unless it has seen the same lunge too often.
                if ((me.dir > 0 ? me.x - d.left : d.right - me.x) < 0.35f) p *= 0.40f + 0.60f * Math.min(1, 1.5f * plain);
                boolean near = gap < its + (it.running ? 1.05f : 0.12f);
                boolean edge = !near && gap < its + 0.75f && me.v * me.dir > -0.2f;
                float q = r.nextFloat(); answer = !near ? edge ? BACK : NONE : q < p ? PARRY : q < p + h.hop ? HOP : q < p + h.hop + h.counter ? COUNTER : BACK;
                if (me.act == Fencer.OPEN || me.act == Fencer.RECOVER) answer = roll(h.again * (1 - 0.5f * ease)) ? PARRY : NONE;
                float after = late;
                if (answer == PARRY) {
                    // It aims to have the blade up when the point arrives, but never sooner than it can.
                    float need = Math.max(0.02f, gap - it.kit.arm - Duel.BODY), leapT = it.fast * Math.min(1, need / Math.max(0.1f, it.far)) * 0.6f;
                    after = Math.max(late, it.wind + leapT - 0.13f + (r.nextFloat() - 0.5f) * h.wobble * (1 - 0.6f * read()));
                }
                answerLine = it.line == Fencer.LOW && !roll(0.12f + 0.5f * ease) ? Fencer.LOW : it.line; if (roll(0.25f * h.wobble / 0.1f * (1 - read())) && h.low > 0) answerLine = 1 - answerLine;
                answerAt = answer == NONE ? -1 : (float) d.clock + after;
                if (d.clock - lastWind > 0.5) { plain += (1 - plain) * 0.26f; } lastWind = d.clock;
            } else if (old == Fencer.WIND && it.act == Fencer.GUARD) {
                // The lunge was taken back. Quick eyes stop in time.
                plain *= 0.55f; if (answerAt - d.clock > react() * 0.8f || roll(tricky * (0.45f + h.learn) * (1 - 0.6f * ease * (1 - tricky)))) { answerAt = -1; if (gap < mine - 0.02f && roll(tricky * (0.35f + 0.6f * h.learn))) openAt = (float) d.clock + 0.03f + 0.08f * r.nextFloat(); }
                // One who fakes every time is no longer believed.
                tricky += (1 - tricky) * 0.27f;
            } else if (it.act == Fencer.PARRY) { jumpy += ((me.act == Fencer.WIND || me.sinceFeint < 0.3f ? 1 : 0.5f) - jumpy) * 0.25f; if (gap < mine - 0.05f && roll(h.punish)) openAt = (float) d.clock + react() + 0.04f; }
            else if (it.act == Fencer.THRUST) { if (it.sinceFeint > 1.1f) tricky *= 0.72f; }
            else if (it.act == Fencer.RECOVER || it.act == Fencer.HOP) { if (roll(Math.max(h.punish, h.learn * plain * 1.6f) * (1 - 0.5f * ease * mild()))) openAt = (float) d.clock + react() * 0.65f; }
        }
        // One who parries is not one who only lunges.
        if (me.act == Fencer.OPEN && !beaten) plain *= 0.45f; beaten = me.act == Fencer.OPEN;
        if (it.act == Fencer.GUARD) { plain *= 0.9995f; jumpy *= 0.9995f; tricky *= 0.9998f; }
    }
    private double lastWind = -9; private boolean beaten;

    private void act(float gap, float mine) {
        answerAt = -1;
        switch (answer) {
            case PARRY: me.parry(answerLine); break;
            case HOP: if (Math.abs((me.dir > 0 ? d.left : d.right) - me.x) > 1.15f) me.hop(); else if ((me.dir > 0 ? me.x - d.left : d.right - me.x) > 0.35f || roll(0.3f)) me.parry(answerLine); break;
            case COUNTER: if (gap < mine) me.lunge(Fencer.HIGH, false); break;
            case BACK: feet = 0.75f; next = 0.45f; break;
            default:
        }
    }
    private void attack(boolean mayFeint, boolean run) {
        float learnt = h.learn * jumpy; int l = roll(h.low) ? Fencer.LOW : Fencer.HIGH;
        if (!me.lunge(l, run)) return;
        wait = 0.55f + 0.5f * r.nextFloat();
        if (mayFeint && !run && roll(h.feint + (1 - h.feint) * learnt * 0.6f)) feintAt = me.wind * (0.55f + 0.25f * r.nextFloat());
    }
    /** Chooses a distance, holds it a moment, then another: forward to threaten, back to draw the other out. */
    private void walk(float dt, float gap, float mine, float its) {
        next -= dt;
        if (next <= 0) {
            next = 0.35f + 0.75f * r.nextFloat(); float swing = (r.nextFloat() - 0.5f) * 1.1f * h.dance;
            float in = mine - 0.22f - its; // within its own reach
            boolean go = roll(0.30f + 0.4f * h.eager + 0.7f * h.rush); feet = go ? Math.min(in, h.room) - 0.10f + swing * 0.3f : h.room + swing;
            // Against one who only lunges it stays just out of reach and lets the lunges fall short.
            if (roll(h.learn * plain * 1.5f)) feet = 0.10f + 0.12f * r.nextFloat();
            else if (h.rush > 0 && go) feet = in - 0.25f * h.rush;
            // Nobody waits for ever.
            if (d.quiet > 6) feet = Math.min(feet, in);
        }
        if (openAt >= 0 && me.chance <= 0) feet = Math.min(feet, mine - its - 0.55f);
        float hold = its + feet; float target = it.body() - me.dir * hold;
        me.want = target; me.pace = 0.45f + 0.55f * Math.min(1, h.dance + h.rush * 0.6f + (feet > 0.6f ? 1 : 0));
    }
}
