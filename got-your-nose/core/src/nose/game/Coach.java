package nose.game;

import nose.gfx.*;
import nose.sim.*;

/** The worm from the apple. It has seen a lot of duels, is easily annoyed, and shows by playing what matters. */
public final class Coach {
    public static final int SPIT = 0, CATCH = 1, BACK = 2, WEAR = 3, THEIRS = 4, YOURS = 5, RESCUE = 6, CHILLI = 7, COUNT = 8;
    public static final String[] TITLE = {"Spit", "Catch", "Spit it back", "Wear a part", "Their full cheeks", "Your full cheeks", "Win it back", "Hot things"};
    /** Which lessons come before which stop of the road. */
    public static final int[][] BEFORE = {{SPIT, CATCH, BACK, WEAR}, {THEIRS}, {YOURS}, {RESCUE}, {}, {}, {}, {}, {CHILLI}};

    public int lesson = -1, done, goal; public boolean finished, gaveUp; private float age, wait, praise; private Show show; private Duel d;
    /** What it says now, and for how long; what the shown hand does: 0 nothing, 1 swipes, 2 taps; beat counts its moves. */
    public String line = ""; public float talk; public int hand, beat; public float hx0, hy0, hx1, hy1; private float handAt = 9; private final float[] w = new float[3];
    private String last = ""; private float said;

    public void say(String t, float seconds) { if (noted > 0 && lesson >= 0 && praise <= 0) return; if (t.equals(line) && talk > 0) { talk = Math.max(talk, seconds); return; } line = t; talk = seconds; said = 0; }

    /** The rival of a lesson. */
    public static Rival pupilOf(int lesson) { Rival r = Rivals.road(0); r.name = "Grumpy Spud"; r.trick = 0; r.plan = lesson == THEIRS ? "...(tt)." : "."; r.load = 3.2f; r.hp = lesson == WEAR ? 1 : 3; r.quick = .2f; r.chews = .4f; r.fly = 1.5f; r.beat = .6f; r.sway = .06f; return r; }
    public void begin(int l, Show s) {
        lesson = l; show = s; d = s.duel; done = 0; finished = gaveUp = false; noted = 0; age = 0; wait = .8f; praise = 0; hand = 0; handAt = 9; d.safe = true; s.words = l != SPIT; goal = new int[]{3, 3, 3, 1, 3, 2, 1, 2}[l]; d.still = l != THEIRS; d.asleep = l == SPIT || l == BACK || l == WEAR;
        if (l == BACK || l == YOURS) for (int i = 0; i < 3; i++) d.you.store.add(new int[]{Food.TOMATO, 0}); if (l == WEAR) d.foe.worn[Part.HAIR].hp = 9; talk = 0; clashes = 0; robbed = false;
    }
    public int clashes; private boolean robbed;
    public void end() { lesson = -1; hand = 0; if (show != null) { show.hold = 1; show.words = true; } }

    private String note = ""; private float noted;
    /** Hears what happens: a bite that came too soon or not at all gets its reason. */
    public void heard(int what, int side, int i) {
        if (what == Duel.CLASH && i == Food.CHILI) clashes++; if (lesson < 0) return; if (what == Duel.CAUGHT && side == 0 || what == Duel.HIT && side == 1) noted = 0; if (what == Duel.MISS && side == 1 && (lesson == SPIT || lesson == BACK || lesson == WEAR)) note("Missed! End your swipe on his face."); if (side != 0) return;
        boolean flies = false; for (Shot h : d.air) if (h.from == 1) flies = true; if (what == Duel.CLACK) { if (lesson == SPIT || lesson == BACK) note("Not a tap: swipe up, from your face to his!"); else if (lesson == RESCUE && !flies) note("Swipe at your nose, don't tap!"); else if (lesson == THEIRS) note(d.golden() ? "Swipe now! Up, at his face!" : "Hands off. Wait for fat cheeks, then swipe."); else if (lesson == CHILLI) note("Don't bite. Swipe at the chilli!"); else if (lesson == YOURS && d.you.full()) note("No room! Swipe up to spit first."); else note(flies ? "Too early! Wait until the ring is yellow." : lesson == WEAR ? "Swipe at his nose first!" : "Nothing there yet. Wait for food."); } else if (what == Duel.DROPPED && (lesson == WEAR || lesson == RESCUE) || (what == Duel.HIT || what == Duel.SKIN) && (lesson == CATCH || lesson == YOURS) && !d.you.full()) note(said("Too early") ? line : "Too late! Tap while the ring is yellow."); else if (what == Duel.BURN) note("Hot! Leave chillies alone, or shoot them.");
        else if (what == Duel.SPIT && lesson == YOURS && i == Food.PIP) note(PIPS[pips++ % PIPS.length]);
    }
    private static boolean lost(Duel d) { for (int i = 0; i < 7; i++) if (i != 3 && d.foe.worn[i] == null) return true; return false; }
    private int pips; private static final String[] PIPS = {"There's room now. No more swiping!", "Finger still! Food is coming.", "Watch the ring. Tap when it turns yellow.", "Tap. Not swipe. Tap."};
    private boolean said(String t) { return noted > 0 && note.startsWith(t); }
    private void note(String t) { note = t; noted = 1.8f; line = t; talk = 1.8f; said = 0; }
    private void swipeAt(int slot) { st().screen(d.foe.x() + d.foe.slotX(slot), d.foe.y() + d.foe.slotY(slot), -.85f, w); float x = w[0], y = w[1]; from(); hx1 = x; hy1 = y; hand = 1; }
    private void from() { st().screen(d.you.homeX + .15f, d.you.homeY + .1f, -4.2f, w); hx0 = w[0]; hy0 = w[1]; }
    private Stage stage; public void on(Stage s) { stage = s; } private Stage st() { return stage; }

    public void step(float dt) {
        talk -= dt; said += dt; noted -= dt; if (lesson < 0) return; age += dt; wait -= dt; float hold = 1; int was = hand; hand = 0; if (noted > 0 && note.startsWith("Too early") && d.coming(d.window()) != null) noted = 0; Shot c = d.coming(3), mine = null, theirs = null; for (Shot h : d.air) if (h.part != null) { if (h.from == 1) mine = h; else theirs = h; } boolean idle = d.air.isEmpty() && d.state == Duel.REST;
        if (praise > 0) { praise -= dt; if (praise <= 0) finished = true; show.hold = 1; return; }
        if (age > 75) { gaveUp = true; say("Enough for now. We'll try again later.", 2.5f); praise = 2; return; }
        switch (lesson) {
            case SPIT: say(done == 0 ? "He's asleep. Swipe up at his face!" : done == 1 ? "Ha! Again." : "Your finger's end is where it lands.", 1); done = d.you.landed; if (d.you.pipWait <= 0) swipeAt(done == 0 ? 3 : done == 1 ? 4 : 1); break;
            case CATCH: done = d.you.caught; say(done == 0 ? "Now he spits. Tap when the ring turns yellow!" : done == 1 ? "Tasty? It stays in your cheek." : "One more bite.", 1); if (idle && wait < 0) { d.serve(done == 1 ? Food.PLUM : Food.TOMATO, 1.7f, 3); wait = 1.6f; } if (c != null) { if (c.left() < .85f) hold = done == 0 ? .42f : .7f; tapNow(c); } break;
            case BACK: done = Math.min(3, d.you.landed); if (d.you.store.isEmpty() && done < 3 && idle) d.you.store.add(new int[]{Food.TOMATO, 0}); say(done == 0 ? "What you ate hits much harder. Swipe it back!" : d.foe.lost > 0 ? "See? It flies right off." : "See how that shook him? Again!", 1); if (d.you.spitWait <= 0 && !d.you.store.isEmpty()) swipeAt(done == 0 ? 0 : done == 1 ? 4 : 5); break;
            case WEAR: done = d.you.won; if (mine != null) { say(mine.left() < d.window() + .05f ? "NOW! Tap!" : "It's coming to you! Wait for yellow…", 1); hold = mine.left() < .7f ? .45f : .8f; tapNow(mine); } else { if (d.foe.count() < 7 && idle && done == 0) { d.foe.wear(3, Part.MUSHROOM, 1); d.foe.worn[3].hp = 1; } say(d.foe.count() < 7 && d.foe.worn[3] != null && d.foe.lost > 0 && lost(d) ? "Not that. I want the nose!" : "He's whole again. I like his nose: knock it off!", 1); d.foe.worn[Part.EYE_L].hp = d.foe.worn[Part.EYE_R].hp = 9; if (d.foe.worn[3] != null) d.foe.worn[3].hp = 1; if (d.you.pipWait <= 0) swipeAt(3); } break;
            case THEIRS: { done = d.goldHits; boolean now = d.state == Duel.LOADING || d.state == Duel.VOLLEY; if (d.foe.count() < 4) for (int i = 0; i < 7; i++) if (d.foe.worn[i] == null) d.foe.wear(i, d.rival.wears[i], 3); say(now ? "NOW! Full cheeks can't catch, and it hurts twice!" : done == 0 ? "Awake, he eats what you spit. Wait for fat cheeks…" : "Wait for fat cheeks…", 1); if (now) { hold = done == 0 ? .6f : .85f; if (d.you.pipWait <= 0) swipeAt(3 + done % 2); } break; }
            case YOURS: { boolean full = d.you.full(); done = Math.max(0, d.you.caught); say(full ? "Your cheeks are full. Nothing more fits! Swipe to spit it out." : c != null ? c.left() < d.window() + .05f ? "NOW! Tap!" : "Room again. Wait for yellow…" : "Good. Here comes the next.", 1); if (full) { if (d.you.spitWait <= 0) swipeAt(4); } else if (c != null) { if (c.left() < .8f) hold = .6f; tapNow(c); } else if (idle && wait < 0) { d.serve(Food.PLUM, 1.6f, 3); wait = 1.5f; } if (full && idle && wait < 0 && age < 9) { d.serve(Food.PLUM, 1.9f, 3); wait = 4; } break; }
            case RESCUE: if (!robbed && idle && wait < 0) { if (d.you.worn[3] == null) d.you.wear(3, Part.PEAR, 3); d.foe.worn[3] = new Part(d.rival.wears[3], 3); d.foe.store.clear(); d.rob(3, 2.4f); robbed = true; wait = 1; } if (theirs != null) { say("He's got your nose! Swipe at it while it flies!", 1); hold = .55f; if (theirs.t > .25f && d.you.pipWait <= 0) { st().screen(theirs.x, theirs.y, theirs.z, w); float x = w[0], y = w[1]; from(); hx1 = x; hy1 = y; hand = 1; } } else if (mine != null) { say(mine.left() < d.window() + .05f ? "NOW! Tap!" : "Back it comes! Wait for yellow…", 1); hold = .5f; tapNow(mine); } else if (robbed && d.you.worn[3] != null) done = 1; else if (robbed && idle && wait < 0) { robbed = false; wait = .8f; say("Never mind. Once more.", 1.5f); } else if (!robbed) say(d.you.worn[3] == null ? "Never mind. Here's your nose. Once more." : "Watch your nose…", 1); break;
            default: done = clashes; say(c != null ? "Chilli burns! Don't tap. Swipe at it!" : done == 0 ? "Not everything is food." : "Shot down. One more.", 1); if (idle && wait < 0) { d.serve(Food.CHILI, 2.2f, 3); wait = 1.6f; } if (c != null && c.hot) { hold = .6f; if (c.t > .3f && d.you.pipWait <= 0) { st().screen(c.x, c.y, c.z, w); float x = w[0], y = w[1]; from(); hx1 = x; hy1 = y; hand = 1; } }
        }
        show.hold += (hold - show.hold) * Math.min(1, dt * 14); if (done >= goal) { praise = 1.3f; hand = 0; say(PRAISE[lesson], 1.6f); return; }
        // the hand moves again and again while there is something to do
        handAt += dt; if (hand != was) handAt = hand == 1 ? 0 : 9; if (hand == 1) { if (handAt > 1.5f) handAt = 0; if (handAt == 0) beat++; } else if (hand == 2 && was != 2) { handAt = 0; beat++; }
    }
    private void tapNow(Shot c) { if (c.left() < .28f) { st().screen(d.you.homeX + .72f, d.you.homeY - .30f, -4.2f, w); hx1 = w[0]; hy1 = w[1]; hand = 2; } }
    private static final String[] PRAISE = {"Good spitting.", "Three bites! Not bad.", "That woke him up.", "Suits you better.", "Remember that.", "Spit first, then eat.", "Phew. Your nose!", "Wise. Very wise."};

    // ---- drawing ------------------------------------------------------------------------------------------------------------------
    private float in;
    /** The apple with the worm, at the lower right. */
    public void body(Stage s, float dt, float clock, float y) {
        in += ((talk > 0 ? 1 : 0) - in) * Math.min(1, dt * 9); if (in < .02f) return; float[] m = M.id(); M.move(m, 1.30f, y - 1.6f * (1 - in), -3.6f); M.roll(m, -.12f + .03f * V.sin(clock * 2)); M.size(m, 1.0f); float[] a = m.clone(); s.add("cheek-apple", a); M.move(m, -.10f, .06f, -.36f); M.size(m, 1.25f); Stage.Item i = s.add("worm", m); boolean mouth = said < Math.min(1.8f, line.length() * .045f); i.sx = .05f * V.sin(clock * 2.1f); i.sy = mouth ? .07f * V.sin(clock * 23) : .02f * V.sin(clock * 3); i.sz = -.05f;
    }
    /** Its words, and the hand. */
    public void words(Print p, float bottom) {
        if (in > .05f && line.length() > 0) { float size = 46, wide = 440, h = p.lines(Print.PLAIN, line, 0, 0, size, wide, .5f, 0, 0) + 46, x = 742, y = bottom - h / 2; p.all = in; p.shade(x, y + 14, 500, h, 46, .30f); p.tail(790, y + h / 2 - 8, 856, y + h / 2 - 8, 838, y + h / 2 + 56, 0xfffaf0, 1); p.box(x, y, 500, h, 46, 0xfffaf0, 1, 0xffffff, 6, .12f, 0); p.lines(Print.PLAIN, line, x, y - h / 2 + 22, size, wide, .5f, 0x4a1420, 1); if (lesson >= 0) for (int i = 0; i < goal; i++) p.oval(x + (i - (goal - 1) / 2f) * 40, y - h / 2, 30, 30, i < done ? 0x8ad020 : 0xe8d8c8, 1, 0xffffff, 5, .5f, 0); p.all = 1; }
        if (lesson < 0 || hand == 0) return; float k = 1000f / stage.width(), t = handAt;
        if (hand == 1) { float u = V.step(.15f, .60f, t), a = V.step(0, .12f, t) * V.step(.95f, .70f, t), x = (hx0 + (hx1 - hx0) * u) * k, y = (hy0 + (hy1 - hy0) * u) * k; for (int i = 1; i < 7; i++) { float q = Math.max(0, u - i * .07f); p.oval((hx0 + (hx1 - hx0) * q) * k, (hy0 + (hy1 - hy0) * q) * k, 56 - i * 6, 56 - i * 6, 0xffffff, a * (.5f - i * .06f), 0, 0, 0, 0); } finger(p, x, y, a, 1); }
        else { float a = V.step(.7f, .4f, t); p.ring(hx1 * k, hy1 * k, 50 + 160 * t, 10, 0xffffff, a * .8f, 1); finger(p, hx1 * k, hy1 * k, 1, .86f); }
    }
    /** A cartoon hand that points with one finger; its tip is at x, y. */
    private static void finger(Print p, float x, float y, float a, float s) {
        for (int pass = 0; pass < 2; pass++) { int c = pass == 0 ? 0x6a2a18 : 0xffe2c4; float g = pass == 0 ? 16 : 0; if (pass == 0) { g = 16; }
            for (float[] q : HAND) p.box(x + q[0] * s, y + q[1] * s, q[2] * s + g, q[3] * s + g, (Math.min(q[2], q[3]) / 2) * s + g / 2, c, a, 0, 0, pass == 0 ? 0 : .25f, q[4]); }
        p.box(x - 2 * s, y + 22 * s, 30 * s, 34 * s, 14 * s, 0xffb8a0, a, 0, 0, .5f, -.10f);
    }
    private static final float[][] HAND = {{4, 86, 62, 190, -.06f}, {62, 210, 150, 150, 0}, {62, 158, 54, 96, 0}, {106, 166, 50, 88, 0}, {144, 178, 44, 80, 0}, {-20, 214, 52, 120, -.9f}};

    // ---- advice afterwards ---------------------------------------------------------------------------------------------------------------
    private static String many(int n) { return n == 1 ? "once" : n == 2 ? "twice" : n + " times"; }
    /** One thing worth knowing after a duel; never the same twice running. */
    public String advice(Duel d) {
        String[] o = new String[9]; int[] weight = new int[9]; int[] y = d.why; boolean won = d.over == 0;
        if (won) { o[0] = "You hit " + many(d.goldHits) + " while their cheeks were full. That's how it's done."; weight[0] = d.goldHits; o[1] = "You ate " + d.you.caught + " bites and gave them back. I'm almost impressed."; weight[1] = d.you.caught / 2; }
        o[2] = "Your cheeks were full " + many(y[Duel.WAS_FULL]) + " when a part flew off. Spit first, then eat."; weight[2] = y[Duel.WAS_FULL] * 3; o[3] = "You bit too early " + many(y[Duel.EARLY_TAP]) + ". Wait until the ring turns yellow."; weight[3] = y[Duel.EARLY_TAP] * 3;
        o[4] = (y[Duel.NO_TAP] == 1 ? "One bite you never tapped for" : "You let " + y[Duel.NO_TAP] + " bites through without a tap") + ". Watch the ring: yellow means bite."; weight[4] = y[Duel.NO_TAP] * 2; o[5] = "Hot or hard things aren't food. Swipe at them and they burst."; weight[5] = y[Duel.NOT_FOOD] * 3; o[6] = "Onion eyes make you cry. Leave them for last."; weight[6] = y[Duel.CRYING] * 3; o[7] = "They ate " + d.fed + " of your shots. Wait for fat cheeks, then swipe."; weight[7] = won ? d.fed / 3 : d.fed / 2; o[8] = "You were still spitting when food came, " + many(y[Duel.SPITTING]) + ". While a ring closes, keep your mouth free."; weight[8] = y[Duel.SPITTING] * 4;
        int b = -1; for (int i = 0; i < 9; i++) if (o[i] != null && weight[i] > 0 && !key(i).equals(last) && (b < 0 || weight[i] > weight[b])) b = i; if (b < 0) return won ? "Hm. Nothing to complain about." : "Watch their cheeks: when they're fat, they can't catch."; last = key(b); return o[b];
    }
    private static String key(int i) { return "k" + i; }

    /** What the worm knows about each of the sixteen, said before the duel. */
    public static final String[] ABOUT = {"Every part he loses makes him angrier. Then he spits faster, but wild.", "Strawberry noses spit pips in twos. Wait for fat cheeks.", "He keeps stopping to pose. That's when to hit.", "She has three skins. The first three hits only peel her.", "Something burning comes your way? Don't eat it, shoot it down.", "Broccoli is soft: every third hit just sinks in.", "She holds long notes. Eat a grape, spit, eat the next.", "If he catches something, you sneeze. Don't feed him.",
        "Walnuts need teeth. Keep yours, or shoot them down.", "She spits seeds without a break. Eat one, give it back, eat one.", "Slow food slips past him. Swipe fast.", "Coconuts are heavy. Two hits stop one in the air.", "When he shuts his eyes and mouth, nothing hurts him. Wait.", "He spits a grape for every one of them. Eat, spit, eat, spit.", "He wears whatever you wear. Dress for it.", "He goes for what you stole. Everything you learned, now."};
}
