package gilt.game;

import gilt.gfx.*;
import gilt.sim.*;

/**
 * The owl that teaches the few ideas that win: strike while the edge is close behind the rival, keep away from the edge yourself, rest whenever
 * nothing presses. It gives lessons in a real bowl, says why each top fell, shows some falls again slowly, and gives one piece of advice after a match.
 */
final class Coach {
    static final int EDGE = 0, MIDDLE = 1, REST = 2, LOW = 3, THREE = 4, TWO = 5, LESSONS = 6;
    private static final String[] NAME = {"Strike on gold", "Red? Get away", "Let go to rest", "Low edges", "Gold, red or wait", "Two rivals"};
    /** How many bowls must be won before a lesson is offered. */
    private static final int[] AFTER = {1, 2, 4, 6, 9, 13};
    private static final String[] FIRST = {
        "Watch my top. When the edge behind it turns gold, flick at it!",
        "Red edge behind you? I will strike! Hold a finger in the middle to get away.",
        "Holding makes your ring shrink fast. Put a finger down and see!",
        "The edge is low here. You can strike from further away. Wait for gold!",
        "Gold: flick. Red: go to the middle. Nothing: let go and rest. Now beat me!",
        "Two against one! Knock one out, and you gain spin for the other."};
    private static final int[] NEED = {2, 3, 1, 2, 1, 1};
    private static final int LOOK = 0, SPEAK = 1, GLAD = 2;
    private static final double LONGEST = 75;

    final App g; final Words w;
    int lesson = -1; private int next, good, mood, round; private String say = "", back; private float sayT;
    private static final int INTRO = 0, RUN = 1, PAUSE = 2, DONE = 3;
    private int phase; private float t, total; private boolean stage2; private float held, safe; private int flicks; private double flickAt; private float firm;
    /** Says something that stays for a moment, whatever the edge does. */
    private void firmly(String s, int m) { tell(s, m); firm = 1.1f; }
    /** The black that covers a change of bowl: grows to 1, then the change is made, then it goes. */
    private float veil; private int change = -1, changeTo; private boolean opening;
    boolean page; private float pageT;
    private float noteT; private String note = "";

    Coach(App g) { this.g = g; w = new Words(g.files.file("print.txt")); }

    boolean on() { return g.save.coach; }
    boolean busy() { return lesson >= 0 || change >= 0; }
    /** Whether the coach has something of its own on the screen. */
    boolean talks() { return busy() || page || again > 0 || summary >= 0; }

    // ---- Lessons ------------------------------------------------------------------------------------------------------
    /** The lesson to give before a bowl, or -1. */
    int due(int bowl) { if (!on() || bowl == 30) return -1; for (int k = 0; k < LESSONS; k++) if (AFTER[k] <= Math.min(g.save.won, bowl) && (g.save.seen >> k & 1) == 0) return k; return -1; }

    /** Goes to a lesson, and from there to a bowl (-1: back to the coach's page). */
    void begin(int k, int then) { change = k; changeTo = then; }
    private void enter(int k, int then) {
        lesson = k; next = then; page = false; good = round = 0; total = 0; stage2 = false; g.practice(Match.HOME[k], new Bout(Match.PRACTICE[k], Design.ALL[0], System.nanoTime() & 0xffff, 0)); place(); phase = INTRO; t = 0; tell(FIRST[k], SPEAK);
    }
    private void leaveLesson() {
        if (!stayed()) { change = 100; changeTo = next; }
    }
    private boolean stayed() { return change >= 0; }
    private void out() { int to = next; lesson = -1; if (to >= 0) g.open(to); else { g.leave(); page = to == -1; } }

    private void tell(String s, int m) { if (!s.equals(say)) { say = s; sayT = 0; } mood = m; }

    private final java.util.Random chance = new java.util.Random();
    /** Puts the tops where a try begins. */
    private void place() {
        Bout b = g.bout; World wd = b.world; Dish d = wd.dish; Top me = wd.tops[0]; float[] x = new float[4], y = new float[4], z = new float[4]; int n = wd.tops.length;
        for (int i = 0; i < n; i++) { Top o = wd.tops[i]; x[i] = (float) o.p[0]; y[i] = (float) o.p[1]; z[i] = (float) (o.p[2] - o.low); }
        round++; double[][] at = {{-Math.PI / 2, 0.30, 0.8}, {Math.PI / 2, 0.30, 0.8}, {Math.PI / 2, 0.30, 0.8}}; Brain[] h = new Brain[n];
        for (int i = 1; i < n; i++) h[i] = new Trainer(Trainer.STROLL, chance.nextInt(1000));
        if (lesson == MIDDLE) { double a = -2.2 + round * 2.1; at[0] = new double[]{a, 0.74, 0.8}; at[1] = new double[]{a + 0.6, 0.34, 0.8}; Trainer s = new Trainer(Trainer.STALK, 3); s.patience = 0.7; h[1] = s; }
        if (lesson == REST) { at[0] = new double[]{-Math.PI / 2, 0.12, 0.50}; at[1] = new double[]{Math.PI / 2, 0.55, 0.50}; h[1] = new Trainer(Trainer.ROUND, 1); }
        if (lesson == LOW) ((Trainer) h[1]).around = d.first;
        if (lesson == THREE) { at[1][2] = 0.55; h[1] = new Brain(Brain.HUNT, Math.max(0.15, 0.45 - 0.10 * round), chance.nextInt(1000)); }
        if (lesson == TWO) { at[0] = new double[]{-Math.PI / 2, 0.25, 0.55}; at[1] = new double[]{2.3, 0.40, 0.7}; at[2] = new double[]{0.8, 0.40, 0.7}; }
        for (int i = 0; i < n; i++) { double a = at[i][0], r = d.rim(a) * at[i][1], px = Math.cos(a) * r, py = Math.sin(a) * r; wd.tops[i].place(px, py, d.height(px, py) + 0.004, 0, 0, 45 + (Top.FULL - 45) * at[i][2]); }
        // Running along the edge, so that it does not roll back by itself.
        if (lesson == MIDDLE) { double a = at[0][0], v = 0.55 * (round % 2 == 0 ? 1 : -1); me.v[0] = -Math.sin(a) * v; me.v[1] = Math.cos(a) * v; }
        b.practise(h); g.fresh(); for (int i = 0; i < n; i++) if (round > 1) g.glideFrom(i, x[i], y[i], z[i]); held = safe = firm = 0; onGold = 0; stage2 = false; flicks = 0; flickAt = -1;
    }

    /** How fast time runs in a lesson. */
    float pace() {
        if (lesson < 0) return 1; if (phase == INTRO || phase == DONE) return 0;
        if (phase != RUN || g.bout.state != Bout.RUN) return 1;
        World wd = g.bout.world;
        if ((lesson == EDGE || lesson == LOW) && g.gold > 0.2f && g.goldNow) return good == 0 ? 0.30f : 0.55f;
        if (lesson == TWO && g.goldNow) return 0.55f;
        if (lesson == THREE && (g.goldNow || g.redNow)) return 0.5f;
        if (lesson == MIDDLE && g.redNow) return good == 0 ? 0.35f : good == 1 ? 0.45f : 0.55f;
        return 1;
    }

    boolean takes() { return lesson >= 0 && phase == RUN && g.bout.state == Bout.RUN && change < 0; }
    /** Whether a streak still shows the flick, and whether a ring shows where to hold. */
    boolean shows() { return phase == RUN && good < 2; }
    boolean points() { return phase == RUN && (lesson == MIDDLE && g.redNow || lesson == REST && !stage2 && held < 0.1f || lesson == THREE && g.redNow); }

    void run(float dt) {
        sayT += dt; firm -= dt; noteT -= dt; pageT = Math.max(0, Math.min(1, pageT + (page ? dt : -dt) * 4));
        if (change >= 0) { veil = Math.min(1, veil + dt * 4); if (veil >= 1) { int c = change; change = -1; if (c == 100) out(); else enter(c, changeTo); } } else veil = Math.max(0, veil - dt * 2.6f);
        if (lesson < 0 || change >= 0 || veil > 0.6f) return;
        t += dt; Bout b = g.bout; World wd = b.world; Top me = wd.tops[0], foe = wd.tops[1];
        if (phase == INTRO) { if (t > 6) { phase = RUN; t = 0; } return; }
        if (phase == DONE) { if (t > 3.2f) leaveLesson(); return; }
        total += dt; if (total > LONGEST) { finish(false); return; }
        if (phase == PAUSE) { if (t > (back != null ? 2.6f : 1.6f)) { if (good >= NEED[lesson]) finish(true); else { place(); phase = RUN; t = 0; back = null; tell(again(), LOOK); } } return; }
        if (b.state == Bout.RUN && lesson != REST && lesson != THREE) for (int i = 0; i < wd.tops.length; i++) keep(wd.tops[i], i == 0 && lesson == TWO ? 0.35 : 0.65);
        boolean finger = me.steer;
        if (flickAt >= 0 && me.age - flickAt > 0.5) { flickAt = -1; if (lesson == EDGE || lesson == LOW) firmly("Missed. Flick towards my top!", LOOK); }
        if (firm > 0) { }
        else if (lesson == EDGE || lesson == LOW) { if (g.goldNow && good < 2) tell("Gold! Flick at it now!", SPEAK); else if (sayT > (say.startsWith("Gold!") ? 0.35f : 1.3f)) tell("Wait for the gold edge...", LOOK); }
        if (lesson == MIDDLE) {
            double r = Math.hypot(me.p[0], me.p[1]) / wd.dish.rim(Math.atan2(me.p[1], me.p[0])); if (g.redNow) { safe = 0; if (t > 0.4f) tell("Red! Hold a finger in the middle!", SPEAK); } else if (r < 0.52) safe += dt; if (finger) held += dt;
            if (safe > 0.7f && b.state == Bout.RUN && flicks > 0) { retry("Don't flick here. Hold in the middle!"); return; }
            if (safe > 1.6f && b.state == Bout.RUN && held < 0.3f) { retry("Hold a finger in the middle this time."); return; }
            if (safe > 0.7f && b.state == Bout.RUN && held >= 0.3f) { win("Safe! No edge behind you now."); return; }
        }
        if (lesson == REST && b.state == Bout.RUN) {
            if (!stage2) { keep(foe, 0.50); keep(me, 0.30); if (finger) held += dt; else if (held == 0 && t > 6) tell("Put a finger down and hold it!", SPEAK); if (held > 1.6f) { stage2 = true; tell("Now lift your finger. Spin longer than me!", SPEAK); level(me, 0.34); level(foe, 0.85); held = 0; flicks = 0; } }
            else if (finger) { held += dt; if (held > 0.5f) tell("Let go! Holding costs spin.", SPEAK); } else if (firm > 0) { } else if (sayT > 2.5f) tell("Good. Resting costs almost nothing.", LOOK);
        }
        if (lesson == THREE && b.state == Bout.RUN) { if (finger) held += dt; if (g.redNow) tell("Red: to the middle!", SPEAK); else if (g.goldNow) tell("Gold: flick!", SPEAK); else if (sayT > 0.7f) tell(Math.hypot(me.p[0], me.p[1]) > 0.085 ? "Back to the middle." : "Nothing near: let go.", LOOK); }
        if (lesson == TWO && b.state == Bout.RUN) { if (b.gains > 0 && b.gone(1) != b.gone(2) && me.landed > 0) { win("One out, and you got its spin!"); return; } else if (g.goldNow) tell("Gold! Flick!", SPEAK); else if (sayT > 1) tell("Take the one nearest the edge.", LOOK); }
    }
    private String again() { return lesson == EDGE || lesson == LOW ? "Wait for the gold edge..." : lesson == MIDDLE ? "Again. Watch for red!" : FIRST[lesson]; }
    private void win(String s) { good++; tell(s, GLAD); phase = PAUSE; t = 0; back = null; g.sound.point(); }
    private void retry(String s) { back = s; tell(s, LOOK); phase = PAUSE; t = 0; }
    private void finish(boolean well) { g.save.seen |= 1 << lesson; if (well) g.save.done |= 1 << lesson; g.store(); phase = DONE; t = 0; tell(well ? "Well done! " + LAST[lesson] : "Enough for now. " + LAST[lesson], well ? GLAD : SPEAK); if (well) g.sound.gain(); }
    private static final String[] LAST = {"Strike on gold.", "Keep off the red edge.", "Let go when nothing is near.", "Low edges turn gold sooner.", "Gold: flick. Red: middle. Else: rest.", "Take them one by one."};

    private static void level(Top o, double life) { double k = (45 + (Top.FULL - 45) * life) / Math.max(1, Math.abs(o.spin())); for (int i = 0; i < 3; i++) o.l[i] *= k; }
    private static void keep(Top o, double life) { if (!o.out && !o.down && o.life() < life) level(o, life); }

    /** A flick by the player; gold: whether the edge behind a rival was lit; at: whether it went towards such a rival. */
    void flicked(boolean gold, boolean at) {
        if (lesson < 0) { strikes++; if (gold && !at) astray++; used |= gold; counted = at; if (at) { golds++; aimed = g.bout.world.tops[0].age; } return; }
        if (phase != RUN) return; flicks++; if (at) onGold++;
        if (gold && !at && (lesson == EDGE || lesson == LOW)) { firmly("Flick towards my top!", LOOK); return; }
        if ((lesson == EDGE || lesson == LOW) && !gold) firmly("Too soon. Wait until it is gold.", LOOK); else if (lesson == EDGE || lesson == LOW) flickAt = g.bout.world.tops[0].age;
        else if (lesson == REST && stage2) firmly("Flicking costs spin too. Just rest!", SPEAK);
    }
    /** Whether the last flick already counts as one on gold; a flick just before the edge lights up counts when it lands. */
    private boolean counted; private int golden, met, onGold; private double aimed = -1;
    /** Looks whether a strike of the player has landed, and whether the edge behind the rival was lit then. */
    void landed() {
        Top me = g.bout.world.tops[0]; if (me.golden < golden || me.met < met) golden = met = 0; boolean good = me.golden > golden, hit = me.met > met; golden = me.golden; met = me.met;
        if (hit) aimed = -1; if (aimed >= 0 && me.age - aimed > 0.5) { aimed = -1; wide++; }
        if (good) { onGold++; if (!counted) { counted = true; golds++; } if (g.save.golds < 99) g.save.golds++; }
        if (hit) flickAt = -1; if (lesson >= 0 && phase == RUN && good && (lesson == EDGE || lesson == LOW)) firmly("Good strike! Once more on gold.", SPEAK);
    }

    /** A top has fallen in a lesson. */
    void fell(boolean won) {
        World wd = g.bout.world; Top me = wd.tops[0], foe = wd.tops[1]; int why = why(g.bout, won);
        if (won) {
            if (lesson == EDGE) { if (why == GOLD) win("Out! It had no room to roll back."); else retry("Out! But wait for gold this time."); }
            else if (lesson == LOW) { if (why == GOLD) win("Out, over the low edge!"); else retry("Out! But wait for gold this time."); }
            else if (lesson == MIDDLE) retry("Nice! But now try to get away.");
            else if (lesson == REST) win("You spun longer. Resting won it!");
            else if (lesson == THREE) { if (onGold > 0) win("You beat me!"); else retry("Good! Now win with a flick on gold."); } else win("Both out! One by one.");
        } else retry(why == LEAPT && lesson == MIDDLE ? "Don't flick here. Hold in the middle!" : me.out && lesson == REST ? "Over the edge! No flick now, just rest." : why == LEAPT && lesson != THREE && lesson != TWO ? "You flew over! Flick towards my top." : lesson == REST ? held > 0.5f ? "You held too long. Rest more this time." : flicks > 0 ? "Each flick costs spin. Rest this time." : "Mine spun longer. Once more!" : why == EDGED ? "I struck while your edge was red. Get away sooner!" : why == LEAPT ? "You flew over the edge yourself!" : me.out ? "Over the edge! Keep nearer the middle." : held + flicks < 0.5f ? "Your spin ran out. Flick when it is gold!" : "Your spin ran out. Rest more.");
    }

    // ---- Why a top fell -----------------------------------------------------------------------------------------------
    static final int GOLD = 0, PUSHED = 1, ITSELF = 2, LONGER = 3, EDGED = 4, SHOVED = 5, LEAPT = 6, SLID = 7, EMPTY = 8;
    private static final String[] WHY = {"Struck on gold!", "Pushed over the edge", "It flew out by itself", "You spun longer", "Struck on your red edge", "Pushed over the edge", "You flew over the edge", "You ran over the edge", "Your spin ran out"};
    /** Looks at what happened to the last top that fell. */
    static int why(Bout b, boolean won) {
        World wd = b.world; Top o = wd.tops[0];
        if (won) { o = null; for (int i = 1; i < wd.tops.length; i++) { Top q = wd.tops[i]; if (o == null || q.goneAt > o.goneAt) o = q; } }
        if (!o.out) return won ? LONGER : EMPTY;
        double since = o.goneAt - o.struckAt; boolean leapt = o.goneAt - o.leaptAt < 0.9 && o.leaptAt > o.struckAt;
        // A strike, not a shove: whoever hit it had thrown itself forward just before.
        Top by = o.struckBy >= 0 && o.struckBy < wd.tops.length ? wd.tops[o.struckBy] : null; boolean strike = by != null && o.struckByLeap && (!won || by == wd.tops[0]);
        if (since < 1.3 && o.struckOpen && !leapt && strike) return won ? GOLD : EDGED;
        if (leapt) return won ? ITSELF : LEAPT;
        return since < 1.3 ? won ? PUSHED : SHOVED : won ? ITSELF : SLID;
    }

    // ---- What happened in a match -------------------------------------------------------------------------------------
    /** Flicks, those of them made on gold, those of these that touched nothing, those made while an edge was gold but not towards that top, moments with a gold edge that went by, how long the finger was down, how long the falls lasted, and how the player's falls were lost. */
    private int strikes, golds, wide, astray, missed; private float hold, fight; private final int[] lost = new int[9], fell = new int[9]; private int falls; private int shown; private float goldFor; private boolean used;
    private int reason = -1;
    void match() { strikes = golds = astray = missed = shown = golden = met = wide = falls = 0; aimed = -1; used = false; goldFor = 0; hold = fight = 0; java.util.Arrays.fill(lost, 0); reason = -1; summary = -1; again = 0; summed = false; reel.end(); reel.clear(); }
    /** The bowl is left: whatever was being said about it ends. */
    void left() { summary = -1; again = 0; reel.end(); reason = -1; }
    void watch(float dt, boolean run) {
        landed(); if (!run) return;
        fight += dt; if (g.pressed()) hold += dt;
        if (g.goldNow) goldFor += dt; else { if (goldFor > 0.35f && !used) missed++; goldFor = 0; used = false; }
    }
    /** A fall in a match has ended. */
    void fall(boolean won) { reason = why(g.bout, won); if (!won) lost[reason]++; if (falls < fell.length) fell[falls++] = reason; reel.stop(); again = 0; }
    String reason() { return !on() || reason < 0 ? null : WHY[reason]; }

    // ---- Once more, slowly --------------------------------------------------------------------------------------------
    final Reel reel = new Reel(); private float again;
    /** Whether the last fall should be shown again; then plays it. */
    boolean show(float dt) {
        if (!on() || g.bout.chain) return false;
        if (again == 0) { again = -1; boolean blow = reason == GOLD || reason == EDGED; if (blow && shown < 2 && g.save.told[reason] < 3 && reel.ready(g.bout, g.bout.lastWon)) { again = 1; shown++; g.save.told[reason]++; g.store(); } }
        if (again <= 0) return false;
        if (!reel.play(dt)) { again = -1; return false; }
        return true;
    }
    void skip() { reel.end(); }

    // ---- After a match ------------------------------------------------------------------------------------------------
    private int summary = -1; private boolean summed; private float sumT; private String line1, line2, tip; private int tipLesson;
    /** True while the coach still speaks about the match that has ended. */
    boolean speaks(float dt) {
        if (!on()) return false;
        if (summary < 0 && !summed) { summed = true; summary = 0; sumT = 0; advice(); }
        if (summary < 0) return false;
        sumT += dt; if (sumT > 7) { summary = -1; return false; }
        return true;
    }
    /** Advice beyond that of the first three lessons, by the number kept in the save. */
    private static final int COSTLY = 6, WELL = 7, WIDE = 8, STRAY = 9, KINDS = 10;
    private void advice() {
        boolean won = g.bout.lastWon, two = g.bout.world.tops.length > 2; line1 = g.bout.chain ? "You're out" : won ? "You win!" : "You lose"; tip = null; tipLesson = -1;
        line2 = g.bout.chain ? "Tops beaten: " + g.bout.beaten : strikes == 0 ? null : "Flicks on gold: " + golds + " of " + strikes;
        int[] score = new int[KINDS]; float share = strikes == 0 ? 0 : golds / (float) strikes; int struckOut = 0; for (int i = 0; i < falls; i++) if (fell[i] == GOLD) struckOut++;
        // Only what the falls really show: each piece of advice needs its own proof.
        if (lost[EDGED] > 0) score[MIDDLE] = 4 + 2 * lost[EDGED]; else if (lost[SHOVED] + lost[SLID] + lost[LEAPT] > 0) score[MIDDLE] = 3;
        if (lost[EMPTY] > 0) { if (hold > fight * 0.5f) score[REST] = 5; if (strikes - golds >= 3) score[COSTLY] = 5 + lost[EMPTY]; if (two) score[TWO] = 2; if (missed > 1) score[EDGE] = 3; }
        if (strikes >= 3 && share < 0.3f && score[COSTLY] == 0) score[EDGE] = won ? 2 : 4; else if (!won && missed >= 3 && golds < missed) score[EDGE] = 3;
        if (wide >= 3 || wide == 2 && golds <= 3) score[WIDE] = won ? 2 : 5;
        if (astray >= 2 && astray * 2 >= strikes - golds) { score[STRAY] = won ? 2 : Math.max(5, score[COSTLY] + 1); score[COSTLY] = 0; if (strikes > 0) score[EDGE] = 0; }
        if (won && struckOut == 0 && golds == 0) score[EDGE] = Math.max(score[EDGE], 1);
        if (!won && strikes == 0) score[EDGE] = Math.max(score[EDGE], 4);
        if (won && struckOut >= g.bout.match.falls && share >= 0.6f) { java.util.Arrays.fill(score, 0); score[WELL] = 1; }
        int best = -1; for (int k = 0; k < KINDS; k++) if (score[k] > 0 && (best < 0 || score[k] > score[best]) && k != g.save.tip) best = k;
        if (best == EDGE) tip = strikes >= 3 && share < 0.3f ? "Wait. Strike when its edge is gold." : missed > 1 ? "You let gold go by " + missed + " times. Flick then!" : "Flick when its edge turns gold.";
        if (best == MIDDLE) tip = lost[EDGED] > 0 ? "Red edge behind you? Go to the middle." : "Keep nearer the middle.";
        if (best == REST) tip = "You held for long. Let go to save spin.";
        if (best == COSTLY) tip = "Every flick costs spin. Save it for gold.";
        if (best == WIDE) tip = "Good timing, but " + wide + " flicks missed. Aim well!";
        if (best == STRAY) tip = "Flick at the top whose edge is gold.";
        if (best == TWO) tip = "Knock one out early: you gain its spin.";
        if (best == WELL) tip = "Great timing!";
        // The way to a won top is not cut short by a lesson; the coach's page has them all.
        if (best >= 0 && !won) tipLesson = best == COSTLY || best == WIDE || best == STRAY ? EDGE : best; g.save.tip = best; g.store();
    }

    // ---- Fingers ------------------------------------------------------------------------------------------------------
    /** A finger comes down: true when it was meant for the coach. */
    boolean touch(float x, float y) {
        if (veil > 0 || change >= 0) return true;
        if (page) { pageTouch(x, y); return true; }
        if (lesson >= 0) {
            if (owlSign(x, y)) { toggle(); if (!on()) { g.save.seen |= 1 << lesson; g.store(); leaveLesson(); } return true; }
            if (g.backSign(x, y)) { g.sound.tap(); g.save.seen |= 1 << lesson; g.store(); leaveLesson(); return true; }
            if (phase == INTRO) { if (t > 0.35f) { phase = RUN; t = 0; return false; } return true; }
            if (phase == DONE) { if (t > 0.5f) leaveLesson(); return true; }
            if (phase == PAUSE) { if (t > 0.6f) t = 9; return true; }
            return false;
        }
        if (g.inBowl && owlSign(x, y)) { toggle(); return true; }
        if (again > 0) { skip(); return true; }
        if (summary >= 0 && !g.backSign(x, y)) { if (tipLesson >= 0 && in(practise, x, y)) { g.sound.tap(); int bowl = g.at; summary = -1; begin(tipLesson, bowl); } else if (sumT > 0.5f) { summary = -1; g.sound.tap(); } return true; }
        if (!g.inBowl && owlSign(x, y)) { g.sound.tap(); page = true; return true; }
        return false;
    }
    /** The phone's back button: true when the coach used it. */
    boolean back() { if (page) { page = false; g.sound.tap(); return true; } if (busy()) { if (lesson >= 0) { g.save.seen |= 1 << lesson; g.store(); leaveLesson(); } return true; } return false; }
    private void toggle() { g.save.coach = !g.save.coach; g.store(); g.sound.tap(); note = on() ? "Coach on" : "Coach off"; noteT = 1.4f; if (!on()) { summary = -1; reel.end(); again = -1; } }
    private final float[] practise = new float[4], onOff = new float[4]; private final float[][] row = new float[LESSONS][4];
    private static boolean in(float[] r, float x, float y) { return x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3]; }
    private static void put(float[] r, float a, float b, float c, float d) { r[0] = a; r[1] = b; r[2] = c; r[3] = d; }
    private boolean owlSign(float x, float y) { float s = g.signSize(), top = g.insetTop + s * 0.25f; if (y > top + s * 1.25f) return false; return g.inBowl ? x > g.width - s * 1.5f : x < g.width - s * 2.6f && x > g.width - s * 3.9f; }
    private void pageTouch(float x, float y) {
        if (pageT < 0.8f) return; if (in(onOff, x, y)) { toggle(); noteT = 0; return; }
        for (int k = 0; k < LESSONS; k++) if (in(row[k], x, y)) { if (open(k)) { g.sound.tap(); begin(k, -1); } else g.sound.no(); return; }
        page = false; g.sound.tap();
    }
    private boolean open(int k) { return AFTER[k] <= g.save.won || (g.save.seen >> k & 1) == 1 || k < 3; }

    // ---- Drawing ------------------------------------------------------------------------------------------------------
    private float u() { return Math.min(g.width, g.height * 0.62f); }
    private void owl(int m, float x, float y, float s, float a) { g.signs.color(1, 1, 1, a); g.signs.quad(x - s / 2, y - s / 2, x + s / 2, y + s / 2, m * 340 / 1024f, 6 / 512f, (m + 1) * 340 / 1024f, 346 / 512f); }
    private void flushOwl() { g.stage.loose(g.signs, Stage.OWL, true, false, g.time); }
    private void flush() { g.stage.loose(w.soup, Stage.PRINT, true, false, g.time); }
    private void black(float x0, float y0, float x1, float y1, float a) { g.soup.color(0.012f, 0.008f, 0.007f, a); g.soup.shade(x0, y0, x1, y1, 1, 1); g.stage.loose(g.soup, Stage.GRAINS, true, false, g.time); }

    /** The owl's small sign at the top: opens its page over the table, and in a bowl turns it on or off. */
    void sign(float a) {
        float s = g.signSize(), top = g.insetTop + s * 0.25f, x = g.inBowl ? g.width - s * 1.25f : g.width - s * 3.65f; a *= on() ? 1 : 0.38f;
        g.signs.color(1, 1, 1, a); g.signs.quad(x - s * 0.06f, top - s * 0.04f, x + s * 1.06f, top + s * 0.92f, 72 / 1024f, 12 / 512f, 268 / 1024f, 178 / 512f); flushOwl();
    }

    void draw() {
        float u = u(), wd = g.width, h = g.height;
        if (lesson >= 0 && veil < 1) panel(say, mood, Math.min(1, sayT * 6), true);
        if (again > 0) { w.say(WHY[reason], wd / 2f, low(), u * 0.92f, u * 0.062f, 1); flush(); }
        if (summary >= 0) sum(Math.min(1, sumT * 5));
        if (noteT > 0) { w.say(note, wd / 2f, g.insetTop + g.signSize() * 0.8f, u * 0.6f, u * 0.05f, Math.min(1, noteT * 4)); flush(); }
        if (pageT > 0) page(pageT);
        if (veil > 0) black(0, 0, wd, h, veil);
    }
    /** The middle of the free place below the bowl. */
    float low() { float[] o = new float[3]; g.stage.cam.project(g.bx, g.by - (float) g.bout.match.dish.rim(-Math.PI / 2) - 0.02f, Dish.TABLE_F, o); float y = (o[1] + g.height - g.insetBottom) / 2; return Math.min(Math.max(y, o[1] + u() * 0.08f), g.height - g.insetBottom - u() * 0.15f); }

    private void panel(String s, int m, float a, boolean beads) {
        float u = u(), size = u * 0.056f, own = u * 0.30f, x0 = g.width / 2f - u * 0.48f, y = low(), left = x0 + own * 0.92f, right = g.width / 2f + u * 0.48f; java.util.List<String> l = w.lines(s, size, right - left - size * 1.5f);
        float hh = size * (1.25f * l.size() + 0.8f), foot = beads && NEED[lesson] > 1 ? size * 0.9f : 0; y = Math.min(y, g.height - g.insetBottom - u * 0.03f - (hh + foot) / 2); g.soup.color(0.012f, 0.008f, 0.007f, 0.88f); g.soup.shade(0, y - u * 0.30f, g.width, y - u * 0.14f, 0, 1); g.soup.shade(0, y - u * 0.14f, g.width, g.height, 1, 1); g.stage.loose(g.soup, Stage.GRAINS, true, false, g.time);
        w.card(left, y - (hh + foot) / 2, right, y + (hh + foot) / 2, 1);
        for (int i = 0; i < l.size(); i++) w.dark(l.get(i), (left + right) / 2, y - foot / 2 + (i - (l.size() - 1) / 2f) * size * 1.25f, size, a);
        if (foot > 0) for (int i = 0; i < NEED[lesson]; i++) { float bx = (left + right) / 2 + (i - (NEED[lesson] - 1) / 2f) * size * 1.0f, by = y + (hh + foot) / 2 - size * 0.75f; if (i < good) w.tick(bx, by, size * 0.95f, 1); else { w.soup.color(0.13f, 0.065f, 0.04f, 0.35f); w.line(".", bx, by - size * 0.30f, size * 1.3f, 0.13f, 0.065f, 0.04f, 0.4f); } }
        flush(); float hop = m == GLAD ? u * 0.012f * (float) Math.abs(Math.sin(g.time * 7)) : u * 0.004f * (float) Math.sin(g.time * 2); owl(m, x0 + own * 0.46f, y - hop, own, 1); flushOwl();
    }

    /** A small tablet of black lacquer with gold print. */
    private void tablet(String s, float[] r, float size, float a, boolean lit) { float e = size * 0.09f; w.soup.color(lit ? 0.74f : 0.42f, lit ? 0.50f : 0.38f, lit ? 0.16f : 0.32f, a); w.plate(r[0] - e, r[1] - e, r[2] + e, r[3] + e); w.soup.color(0.03f, 0.02f, 0.017f, a); w.plate(r[0], r[1], r[2], r[3]); w.line(s, (r[0] + r[2]) / 2, (r[1] + r[3]) / 2, size, lit ? 1 : 0.62f, lit ? 0.80f : 0.58f, lit ? 0.42f : 0.52f, a); }

    /** How the match went, fall by fall: a disc in the colour of the ring of whoever won it, and why. */
    private void sum(float a) {
        float u = u(), cx = g.width / 2f, size = u * 0.056f, step = u * 0.068f; java.util.List<String> l = tip == null ? new java.util.ArrayList<String>() : w.lines(tip, size, u * 0.78f);
        float ch = u * 0.155f + step * falls + (line2 != null ? u * 0.075f : 0) + (l.isEmpty() ? 0 : u * 0.03f + l.size() * size * 1.2f) + (tipLesson >= 0 ? u * 0.15f : 0) + u * 0.02f, y0 = g.height * 0.56f - ch / 2; black(0, 0, g.width, g.height, 0.62f * a);
        w.card(cx - u * 0.45f, y0, cx + u * 0.45f, y0 + ch, a); w.dark(line1, cx, y0 + u * 0.075f, size * 1.35f, a); float y = y0 + u * 0.165f, wide = 0; for (int i = 0; i < falls; i++) wide = Math.max(wide, w.wide(WHY[fell[i]], size)); float x = cx - (wide + size * 1.5f) / 2;
        for (int i = 0; i < falls; i++) {
            boolean mine = fell[i] <= LONGER; float r = size * 0.42f; if (mine) w.soup.color(0.95f, 0.52f, 0.08f, a); else w.soup.color(0.05f, 0.62f, 0.58f, a); w.disc(x + r, y, r);
            w.dark(WHY[fell[i]], x + size * 1.5f + w.wide(WHY[fell[i]], size) / 2, y, size, a); y += step;
        }
        if (line2 != null) { w.line(line2, cx, y + u * 0.005f, size * 0.88f, 0.13f, 0.065f, 0.04f, a * 0.72f); y += u * 0.075f; }
        y += u * 0.012f; for (String q : l) { w.dark(q, cx, y, size, a); y += size * 1.2f; }
        if (tipLesson >= 0) { put(practise, cx - u * 0.24f, y0 + ch - u * 0.145f, cx + u * 0.24f, y0 + ch - u * 0.03f); tablet("Practise this", practise, size, a, true); }
        flush(); owl(g.bout.lastWon ? GLAD : tip == null ? LOOK : SPEAK, cx, y0 - u * 0.15f, u * 0.36f, a); flushOwl();
    }

    private void page(float a) {
        float u = u(), cx = g.width / 2f, size = u * 0.054f, y = g.insetTop + u * 0.07f, room = g.height - g.insetTop - g.insetBottom, k = Math.min(1, room / (u * 1.96f)); black(0, 0, g.width, g.height, 0.90f * a);
        owl(on() ? SPEAK : LOOK, cx - u * 0.235f, y + u * 0.17f * k, u * 0.31f * k, a * (on() ? 1 : 0.5f)); flushOwl();
        w.line("Your coach", cx + u * 0.16f, y + u * 0.09f * k, size * 1.25f, 1, 0.80f, 0.42f, a);
        put(onOff, cx - u * 0.08f, y + u * 0.155f * k, cx + u * 0.40f, y + u * 0.29f * k); tablet(on() ? "Coach is on" : "Coach is off", onOff, size, a, on()); y += u * 0.38f * k; flush();
        w.line("Lessons: tap one to play it", cx, y, size * 0.92f, 1, 0.80f, 0.42f, a); y += u * 0.055f * k; float hh = u * 0.205f * k;
        for (int i = 0; i < LESSONS; i++) {
            float x0 = cx - u * 0.46f, x1 = cx + u * 0.46f; put(row[i], x0, y, x1, y + hh); boolean can = open(i); w.card(x0, y, x1, y + hh, a, can ? 0.93f : 0.50f, can ? 0.88f : 0.47f, can ? 0.76f : 0.42f);
            // The picture lies on a small black plate.
            float p = hh * 0.80f, px = x0 + hh * 0.72f, py = y + hh / 2; w.soup.color(0.03f, 0.02f, 0.017f, a); w.plate(px - p * 0.52f, py - p * 0.52f, px + p * 0.52f, py + p * 0.52f); flush();
            g.signs.color(1, 1, 1, a * (can ? 1 : 0.5f)); g.signs.quad(px - p / 2, py - p / 2, px + p / 2, py + p / 2, i * 160 / 1024f, 348 / 512f, (i + 1) * 160 / 1024f, 508 / 512f); flushOwl();
            float tx = (x0 + hh * 1.25f + x1 - (can ? hh * 0.75f : hh * 0.2f)) / 2; if (can) w.dark(NAME[i], tx, py, size * 1.02f, a); else { w.dark(NAME[i], tx, py - size * 0.55f, size, a); w.dark("After bowl " + AFTER[i], tx, py + size * 0.65f, size * 0.8f, a); }
            if ((g.save.done >> i & 1) == 1) w.tick(x1 - hh * 0.45f, py, hh * 0.42f, a); y += hh + u * 0.018f * k;
        }
        flush(); g.icon(0, g.signSize() * 0.30f, g.insetTop + g.signSize() * 0.25f, g.signSize(), a); g.stage.loose(g.signs, Stage.SIGNS, true, false, g.time);
    }

    /** Keeps the last seconds of a fall, to show the blow that decided it once more. */
    static final class Reel {
        private static final int N = 300, V = 9; private final float[][] pose = new float[N][V * 4]; private final double[] when = new double[N]; private int n; private boolean live = true; private double now;
        private double from, at, to, clock; private float still; private Bout b; private final double[][] kept = new double[4][];
        void clear() { n = 0; live = true; now = 0; }
        void add(Bout b, double[] angle, double dt) {
            if (!live || dt <= 0) return; now += dt; float[] p = pose[n % N]; when[n % N] = now;
            for (int i = 0; i < Math.min(4, b.world.tops.length); i++) { Top t = b.world.tops[i]; for (int k = 0; k < 3; k++) { p[i * V + k] = (float) t.p[k]; p[i * V + 3 + k] = (float) t.a[k]; } p[i * V + 6] = (float) angle[i]; p[i * V + 7] = (float) t.spin(); p[i * V + 8] = t.out ? 1 : 0; } n++;
        }
        void stop() { }
        /** Looks whether the blow that threw the top out is still kept. */
        boolean ready(Bout b, boolean won) {
            Top o = b.world.tops[0]; if (won) for (int i = 1; i < b.world.tops.length; i++) if (i == 1 || b.world.tops[i].goneAt > o.goneAt) o = b.world.tops[i];
            at = now - (o.age - o.struckAt); from = Math.max(at - 0.55, n > N ? when[n % N] : when[0]); to = Math.min(now, now - (o.age - o.goneAt) + 0.25); if (n < 20 || at < from + 0.1 || to < at) return false;
            this.b = b; clock = from; still = 1.1f; live = false; for (int i = 0; i < Math.min(4, b.world.tops.length); i++) kept[i] = null; return true;
        }
        boolean play(float dt) {
            if (b == null) return false;
            if (clock < at) clock = Math.min(at, clock + dt * 0.45); else if (still > 0) still -= dt; else clock += dt * 0.5;
            if (clock >= to) { end(); return false; } return true;
        }
        boolean on() { return b != null; }
        void end() { b = null; live = true; n = 0; }
        /** Puts the tops where they were at this moment. Call back() after drawing. */
        void pose(double[] angle) {
            int first = Math.max(0, n - N), i = first; while (i < n - 1 && when[(i + 1) % N] <= clock) i++; int j = Math.min(n - 1, i + 1); double d = when[j % N] - when[i % N]; float f = d > 1e-6 ? (float) Math.max(0, Math.min(1, (clock - when[i % N]) / d)) : 0; float[] p = pose[i % N], q = pose[j % N];
            for (int m = 0; m < Math.min(4, b.world.tops.length); m++) {
                Top t = b.world.tops[m]; kept[m] = new double[]{t.p[0], t.p[1], t.p[2], t.a[0], t.a[1], t.a[2], angle[m], t.l[0], t.l[1], t.l[2], t.out ? 1 : 0, t.down ? 1 : 0};
                for (int k = 0; k < 3; k++) { t.p[k] = p[m * V + k] * (1 - f) + q[m * V + k] * f; t.a[k] = p[m * V + 3 + k] * (1 - f) + q[m * V + 3 + k] * f; } angle[m] = p[m * V + 6] * (1 - f) + q[m * V + 6] * f; double s = p[m * V + 7]; for (int k = 0; k < 3; k++) t.l[k] = t.a[k] * t.i3 * s; t.out = p[m * V + 8] > 0; t.down = false;
            }
        }
        void back(double[] angle) { for (int m = 0; m < Math.min(4, b.world.tops.length); m++) { double[] k = kept[m]; Top t = b.world.tops[m]; if (k == null) continue; for (int i = 0; i < 3; i++) { t.p[i] = k[i]; t.a[i] = k[3 + i]; t.l[i] = k[7 + i]; } angle[m] = k[6]; t.out = k[10] > 0; t.down = k[11] > 0; } }
    }

    // ---- For checks ---------------------------------------------------------------------------------------------------
    String where() { return lesson >= 0 ? "lesson " + lesson + " phase " + phase + " good " + good + " \"" + say + "\"" : page ? "coach's page" : again > 0 ? "once more" : summary >= 0 ? "summary " + why() + line2 + " | " + tip : ""; }
    private String why() { String s = ""; for (int i = 0; i < falls; i++) s += WHY[fell[i]] + ", "; return s; }
    String say() { return say; }
    boolean first() { return lesson == REST && !stage2 && phase == RUN; }
    int result() { return reason; }
}
