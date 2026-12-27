package nose.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * The rules of a duel. Two faces spit food at each other. What is caught stays in the cheeks and can be spat back, but full cheeks can't catch. A part that is
 * hit often enough comes off and flies to whoever hit it, who may catch and wear it. Nothing here is left to chance.
 */
public final class Duel {
    public static final float STEP = 1 / 120f;
    // what happens, told to whoever listens: side, slot or food, place
    public static final int SPIT = 0, HIT = 1, OFF = 2, CAUGHT = 3, WORN = 4, CLACK = 5, FULL = 6, CLASH = 7, MISS = 8, SKIN = 9, LOAD = 10, SPILL = 11, BURN = 12, CRY = 13, SNEEZE = 14, POP = 15, MUSH = 16, BACK = 17, SOFT = 18, MEND = 19, CHOKE = 20, OVER = 21, WIND = 22, POSE = 23, DROPPED = 24, RAGE = 25, LAYER = 26, BAT = 27, LATE = 28, DUCK = 29, SHUT = 30, HARD = 31, TICKLE = 32, HASTE = 33;
    public interface Ear { void on(int what, int side, int i, float x, float y, float z); }

    public final Side you, foe; public final Rival rival; public final List<Shot> air = new ArrayList<Shot>(); public Ear ear;
    public float time; public int over = -1, numbers;
    /** Why each part of yours was lost, by slot: see the numbers of WHY. */
    public static final int LATE_TAP = 0, EARLY_TAP = 1, WAS_FULL = 2, NOT_FOOD = 3, NO_TAP = 4, CRYING = 5, SPITTING = 6;
    public final int[] why = new int[7]; public int lastWhy = NO_TAP; private float lastClack = -9, wished = -9; private boolean wish;
    /** A mouth that has just spat can't bite yet, on either side; a tap in that moment waits for it. */
    public static final float PURSED = .28f;
    /** The very last part of the rival, which falls into your lap; -1 before. */
    public int trophy = -1;
    /** Hits on the rival while it couldn't catch, and food of yours that it caught. */
    public int goldHits, fed, tries;
    /** For lessons: the rival does nothing by itself, or can't be hurt. */
    public boolean still, gentle, asleep, safe;

    public Duel(Rival r, String yourHead, int[] wears, int hp) {
        rival = r; you = new Side(0, nose.game.Heads.of(yourHead), -.55f, -1.98f, -3.3f, .66f); foe = new Side(1, r.shape(), 0, .62f, .35f, 1);
        for (int s = 0; s < Part.SLOTS; s++) { if (wears[s] >= 0) you.wear(s, wears[s], hp + r.mercy); if (r.wears[s] >= 0) foe.wear(s, r.wears[s], r.hp); }
        layers = r.trick == ONION_SKIN ? 3 : 0; you.small = foe.small = r.twist == PALACE; parse(r.plan);
    }
    private void say(int what, Side s, int i, float x, float y, float z) { if (ear != null) ear.on(what, s.id, i, x, y, z); }
    public Side other(Side s) { return s == you ? foe : you; }

    // ---- what is different in some duels ------------------------------------------------------------------------------------
    public static final int WIND_BLOWS = 1, PEPPER = 2, SWING = 3, PALACE = 4; private static final float GUST = 5f, SHAKE = 9f, TICKLED = 1.6f; private boolean told;
    /** How far the wind carries what flies for a second: now one way, then the other, with a lull between. */
    public float gust() { if (rival.twist != WIND_BLOWS) return 0; float u = time / GUST, f = u - (float) Math.floor(u), k = Math.min(1, Math.min(f, 1 - f) * 7); return ((int) u % 2 == 0 ? 1.5f : -1.5f) * k; }
    /** Seconds until the pepper makes both sneeze, or 99. */
    public float pepper() { return rival.twist != PEPPER ? 99 : SHAKE - time % SHAKE; }
    private void season() { float p = pepper(); if (p > SHAKE - .5f) { told = false; return; } if (p < TICKLED && !told) { told = true; say(TICKLE, you, 0, 0, 0, 0); } if (p <= STEP * 1.01f) for (int k = 0; k < 2; k++) { Side s = k == 0 ? you : foe; s.sneeze = k == 0 ? .7f : 1.2f; if (!s.store.isEmpty()) spill(s); if (s == foe) calm(); say(SNEEZE, s, 0, 0, 0, 0); } }

    // ---- your two moves -----------------------------------------------------------------------------------------------

    /** Spits at a place on the sheet of the rival's face; time: how long it flies; bend: how far it curves to the side. */
    public boolean spit(float x, float y, float fly, float bend) {
        if (over >= 0 || you.sneeze > 0 || you.burn > 0 || you.spitWait > 0 || you.clack > .18f) return false;
        int f; int extra = 0; boolean kept = !you.store.isEmpty();
        if (kept) { int[] s = you.store.remove(you.store.size() - 1); f = s[0]; extra = 1 + s[1]; you.spitWait = .16f; }
        else if (you.pipWait > 0) return false;
        else if (you.grapes > 0 && you.has(Part.GRAPES)) { you.grapes--; f = Food.GRAPE; you.pipWait = .5f; }
        else { f = Food.PIP; you.pipWait = you.has(Part.PEAS) ? .38f : .6f; }
        x += gust() * fly * (you.has(Part.KIWI) ? .8f : 1); launch(you, f, extra, x, y, fly * (you.has(Part.KIWI) ? .8f : 1), bend, -1, kept); tries++; you.pursed = PURSED;
        if (f == Food.PIP) { int more = you.has(Part.PITS) ? 2 : you.has(Part.STRAWBERRY) ? 1 : 0; for (int i = 0; i < more; i++) launch(you, f, 0, x + (i == 0 ? .16f : -.16f), y + .08f, fly * (you.has(Part.KIWI) ? .8f : 1) + .07f * (i + 1), bend, -1, false); }
        return true;
    }
    public static final float EARLY = .30f, AFTER = .05f;
    /** The next thing that can be caught or bitten, within s seconds, or null. */
    public Shot coming(float s) { Shot b = null; for (Shot h : air) if (!h.gone && toward(h) == you && h.left() < s && (b == null || h.left() < b.left())) b = h; return b; }
    private Side toward(Shot h) { return h.from == 0 ? foe : you; }
    /** How long before it arrives a tap still counts. */
    public float window() { return EARLY * (you.cry > 0 ? .5f : 1); }

    /** Snaps the mouth shut. 2 caught, 1 bitten something bad or full, 0 nothing. */
    public int tap() {
        if (over >= 0 || you.clack > 0 || you.sneeze > 0 || you.burn > 0) return 0; if (you.pursed > 0) { wish = true; wished = time; return 0; } Shot h = coming(window());
        if (h == null) { you.clack = .34f; lastClack = time; say(CLACK, you, 0, 0, 0, 0); return 0; }
        if (take(you, h)) return 2; return 1;
    }

    /** Tries to take something out of the air with the mouth. */
    private boolean take(Side s, Shot h) {
        if (h.part != null) { if (s.full() && s == foe) return false; h.gone = true; wear(s, h); return true; }
        boolean strong = s.worn[Part.TEETH] != null && s.worn[Part.TEETH].kind.id == Part.WALNUT;
        if (h.hot && !strong) { if (s == you) { h.gone = true; s.burn = 1.0f; say(BURN, s, h.food, h.x, h.y, h.z); lastWhy = NOT_FOOD; if (s.worn[Part.TEETH] != null) hurt(s, Part.TEETH, h, 2); } return false; }
        if (Food.hard(h.food) && s.worn[Part.TEETH] == null) { say(HARD, s, h.food, h.x, h.y, h.z); lastWhy = NOT_FOOD; return false; }
        if (s.full()) { say(FULL, s, h.food, h.x, h.y, h.z); if (s == you) { lastWhy = WAS_FULL; s.clack = .2f; } return false; }
        h.gone = true; s.store.add(new int[]{h.food, s.worn[Part.TEETH] != null && s.worn[Part.TEETH].kind.id == Part.ALMOND ? 1 : 0}); s.caught++; say(CAUGHT, s, h.food, h.x, h.y, h.z); mend(s); if (h.kept) mend(s);
        if (s.worn[Part.NOSE] != null && s.worn[Part.NOSE].kind.id == Part.GARLIC) { Side o = other(s); o.sneeze = .9f; if (!o.store.isEmpty()) spill(o); if (o == foe) calm(); say(SNEEZE, o, 0, 0, 0, 0); }
        return true;
    }
    /** Food does good: every bite mends the loosest part a little, on both sides; but what was mended never holds as well as before. */
    private void mend(Side s) { Part w = null; int at = 0; for (int i = 0; i < Part.SLOTS; i++) if (s.worn[i] != null && s.worn[i].hp < s.worn[i].max && (w == null || s.worn[i].loose() > w.loose())) { w = s.worn[i]; at = i; } if (w != null) { w.hp++; if (w.max > w.hp) w.max--; say(MEND, s, at, 0, 0, 0); } }
    private void wear(Side s, Shot h) {
        int slot = h.slot; if (Part.group(slot) == 1 || Part.group(slot) == 3) { int a = Part.group(slot) == 1 ? Part.EYE_L : Part.CHEEK_L; if (s.worn[slot] != null && s.worn[a] == null) slot = a; else if (s.worn[slot] != null && s.worn[a + 1] == null) slot = a + 1; }
        Part p = h.part; if (h.returned) { p.hp = Math.max(1, p.max / 2); } else { p.stolen = true; p.hp = p.max; s.won++; } s.worn[slot] = p; if (p.kind.id == Part.GRAPES) s.grapes = 6; say(WORN, s, slot, h.x, h.y, h.z);
    }

    // ---- for lessons ---------------------------------------------------------------------------------------------------

    /** The rival spits one thing at a part of yours. */
    public void serve(int food, float fly, int slot) { next = food; more = 0; served = fly; target = slot; state = WINDING; left = .7f; say(WIND, foe, slot, 0, 0, 0); }
    private float served;
    /** A part of yours comes off and flies to the rival. */
    public void rob(int slot, float slow) { Part p = you.worn[slot]; if (p == null) return; you.worn[slot] = null; say(OFF, you, slot, you.x() + you.slotX(slot) * you.size, you.y() + you.slotY(slot) * you.size, you.z - 1.3f * you.size); fling(you, slot, p, false); born.get(born.size() - 1).time = slow; }

    // ---- things in the air ---------------------------------------------------------------------------------------------

    private Shot launch(Side s, int food, int extra, float x, float y, float fly, float bend, int goal, boolean kept) {
        Side o = other(s); Shot h = new Shot(); h.from = s.id; h.food = food; h.number = ++numbers; h.size = Food.SIZE[food] * (extra > 0 ? 1.15f : 1); h.x0 = s.x(); h.y0 = s.y() + s.head.mouthY * s.size; h.z0 = s.z - 1.2f * s.size; h.x1 = x; h.y1 = y; h.z1 = o.z - 1.2f * o.size;
        h.time = fly; h.arc = 1.0f + fly * .9f; h.lob = s == you ? .25f + fly * .35f : .5f; h.bend = bend; h.goal = goal; h.hurt = Food.HURT[food] + extra; h.hot = Food.hot(food) || food == Food.PIP && s.has(Part.CHILLI); h.splash = kept && (s.has(Part.TOMATO)); h.volley = s == foe && loaded; h.x = h.x0; h.y = h.y0; h.z = h.z0; h.kept = extra > 0; air.add(h); s.gape = .22f; say(SPIT, s, food, h.x0, h.y0, h.z0); return h;
    }
    /** A part flies to whoever knocked it off, high and slowly enough to be seen. */
    private void fling(Side loser, int slot, Part p, boolean back) {
        Side to = back ? loser : other(loser), at = back ? other(loser) : loser; Shot h = new Shot(); h.from = 1 - to.id; h.part = p; h.slot = slot; h.returned = back; h.number = ++numbers; h.size = .4f; h.x0 = at.x() + at.slotX(slot) * at.size; h.y0 = at.y() + at.slotY(slot) * at.size; h.z0 = at.z - 1.3f * at.size; if (back) { h.x0 = lastX; h.y0 = lastY; h.z0 = lastZ; }
        h.x1 = to.x(); h.y1 = to.y() + to.head.mouthY * to.size; h.z1 = to.z - 1.2f * to.size; h.time = back ? .95f : 1.25f; h.arc = 1.7f; h.lob = to == you ? 1.5f : 1.1f; h.x = h.x0; h.y = h.y0; h.z = h.z0; born.add(h);
    }
    private final List<Shot> born = new ArrayList<Shot>(); private float lastX, lastY, lastZ;

    /** The rival's mouth is open wide enough for something to fly in. */
    public boolean gapes(Side s) { return s == foe ? lastTeeth() || state == WINDING || s.stun > 0 || s.sneeze > 0 || s.gape > 0 || posing && rival.trick == SINGER : true; }

    /** Nothing but its teeth is left: it can only grin, and they show. */
    public boolean lastTeeth() { return foe.count() == 1 && foe.worn[Part.TEETH] != null; }

    private void land(Shot h) {
        h.gone = true; Side s = toward(h); float x = h.x1, y = h.y1;
        if (h.part != null) { if (s == foe && over < 0) { boolean can = !s.full() && s.cry <= 0 && s.sneeze <= 0; if (can) { wear(s, h); return; } } say(DROPPED, s, h.slot, h.x, h.y, h.z); return; }
        if (s == foe) {
            if (shut) { say(SHUT, s, h.food, h.x, h.y, h.z); return; }
            boolean can = !asleep && (!busy() || state == WINDING && s.stun <= 0 && s.sneeze <= 0 && s.burn <= 0 && left > .12f) && !lastTeeth() && s.chew <= 0 && s.cry <= 0 && !s.full() && !h.hot && h.time >= rival.quick && !(Food.hard(h.food) && s.worn[Part.TEETH] == null); int slot = s.at(x, y, gapes(s));
            if (slot == -2) { say(MISS, s, h.food, h.x, h.y, h.z); return; }
            if (rival.trick == DODGER && !busy() && !s.full() && h.time > .40f && s.chew <= 0) { s.chew = .7f; lean = x > s.x() ? -1 : 1; say(DUCK, s, h.food, h.x, h.y, h.z); return; }
            if (can) { if (take(s, h)) { s.chew = rival.chews; fed++; return; } }
            if (slot == Part.TEETH) { choke(s); if (s.worn[slot] == null) { say(CHOKE, s, h.food, h.x, h.y, h.z); return; } }
            if (slot < 0) { say(SKIN, s, h.food, h.x, h.y, h.z); return; }
            if (tight(s)) goldHits++;
            strike(s, slot, h);
        } else {
            int slot = h.goal; if (slot < 0 || s.worn[slot] == null) { slot = nearest(s, x, y); }
            if (s.full()) lastWhy = WAS_FULL; else if (h.hot) lastWhy = NOT_FOOD; else if (s.cry > 0) lastWhy = CRYING; else if (time - wished < .5f) lastWhy = SPITTING; else if (time - lastClack < .75f) lastWhy = EARLY_TAP; else lastWhy = NO_TAP;
            if (slot < 0) { say(SKIN, s, h.food, h.x, h.y, h.z); return; } strike(s, slot, h);
        }
    }
    private int nearest(Side s, float x, float y) { int b = -1; float d = .55f * .55f; for (int i = 0; i < Part.SLOTS; i++) if (s.worn[i] != null) { float u = s.x() + s.slotX(i) * s.size - x, v = s.y() + s.slotY(i) * s.size - y; if (u * u + v * v < d) { d = u * u + v * v; b = i; } } return b; }

    private void strike(Side s, int slot, Shot h) {
        Side o = other(s); Part p = s.worn[slot]; int n = h.hurt * (tight(s) ? 2 : 1); o.landed++;
        if (s.has(Part.PEEL) && h.time > .6f && s == foe || s.has(Part.PEEL) && s == you && h.food == Food.COCO) n = Math.max(1, n / 2);
        if (s == foe && layers > 0) { layers--; say(LAYER, s, layers, h.x, h.y, h.z); s.stun = Math.max(s.stun, .25f); return; }
        if (s.has(Part.BROCCOLI) && ++s.cushion % 3 == 0) { say(SOFT, s, slot, h.x, h.y, h.z); return; }
        // a hit on cheeks that hold something makes them spill it
        if ((slot == Part.CHEEK_L || slot == Part.CHEEK_R) && !s.store.isEmpty()) { spill(s); if (s == foe) calm(); }
        if (p.kind.id == Part.ONION) { o.cry = 2.6f; say(CRY, o, 0, 0, 0, 0); }
        if (p.kind.id == Part.MOHAWK && o.worn[Part.TEETH] != null && o.worn[Part.TEETH].kind.id != Part.WALNUT) { say(BURN, o, Food.CHILI, 0, 0, 0); o.burn = .5f; }
        if (p.kind.id == Part.RADISH) s.pipWait = Math.min(s.pipWait, .05f);
        if (p.kind.id == Part.CARROT && !h.returned) { Shot b = launch(s, h.food, 0, s == foe ? o.x() + o.slotX(Part.NOSE) * o.size : h.x0, s == foe ? o.y() + o.slotY(Part.NOSE) * o.size : h.y0, Math.max(.6f, h.time), 0, s == foe ? Part.NOSE : -1, false); b.x0 = h.x; b.y0 = h.y; b.z0 = h.z; b.returned = true; say(BAT, s, slot, h.x, h.y, h.z); }
        hurt(s, slot, h, n);
        if (h.splash) for (int i = 0; i < Part.SLOTS; i++) if (i != slot && i != Part.TEETH && s.worn[i] != null && Math.hypot(s.slotX(i) - s.slotX(slot), s.slotY(i) - s.slotY(slot)) < .95) hurt(s, i, h, 1);
    }

    /** Full cheeks can't catch, and a full face is tight: every hit counts twice. */
    public boolean tight(Side s) { return s.full() || s == foe && (state == LOADING || state == VOLLEY); }

    private void hurt(Side s, int slot, Shot h, int n) {
        Part p = s.worn[slot]; if (p == null || over >= 0) return; Side o = other(s); if (gentle && s == foe || safe && s == you) n = 0; p.hp -= n; say(HIT, s, slot, h.x, h.y, h.z);
        if (p.kind.id == Part.CORN && h.hot) p.hp = 0;
        if (p.hp > 0) return;
        s.worn[slot] = null; s.lost++; if (s == you) why[lastWhy]++; say(OFF, s, slot, h.x, h.y, h.z);
        if (p.kind.id == Part.CORN) { say(POP, s, slot, h.x, h.y, h.z); for (int i = 0; i < 4; i++) { Shot b = launch(s, Food.POPCORN, 0, o.x() + o.slotX(1 + i) * o.size, o.y() + o.slotY(1 + i) * o.size, .85f + .16f * i, (i - 1.5f) * .5f, 1 + i, false); b.returned = true; } }
        else if (p.stolen) say(MUSH, s, p.kind.id, h.x, h.y, h.z); else fling(s, slot, p, false);
        s.stun = Math.max(s.stun, s == foe ? .75f : .3f);
        if (s == foe) { calm(); anger++; if (rival.trick == VAIN && slot == Part.HAIR || rival.trick == GRUMPY) { rage = 5; say(RAGE, s, 0, 0, 0, 0); } }
        if (s.count() == 0) { over = o.id; if (s == foe && !p.stolen) trophy = p.kind.id; say(OVER, o, 0, 0, 0, 0); }
    }
    private void spill(Side s) { say(SPILL, s, s.store.size(), 0, 0, 0); s.store.clear(); }
    private void choke(Side s) { if (!s.store.isEmpty()) spill(s); if (s == foe) calm(); s.stun = Math.max(s.stun, .55f); }

    // ---- the rival ---------------------------------------------------------------------------------------------------------

    public static final int VAIN = 1, GRUMPY = 2, ONION_SKIN = 3, SINGER = 4, KNIGHT = 5, DODGER = 6, HOLLOW = 7, GUNNER = 8, MIRROR = 9, KING = 10;
    public static final int REST = 0, WINDING = 1, LOADING = 2, VOLLEY = 3, POSING = 4;
    public int state = REST; public float left = 1.2f, rage; public boolean posing, shut, loaded; public int anger, layers; public int target = -1; public float lean;
    private String[] plan; private int step, inVolley; private int next = -1, more; private int turn; private String volley = "";

    private void parse(String s) { List<String> o = new ArrayList<String>(); for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c == '(') { int e = s.indexOf(')', i); o.add(s.substring(i + 1, e)); i = e; } else o.add("" + c); } plan = o.toArray(new String[0]); loads = new boolean[plan.length]; for (int i = 0, k = 0; i < s.length(); i++, k++) if (s.charAt(i) == '(') { loads[k] = true; i = s.indexOf(')', i); } }
    private boolean[] loads;
    /** Too busy with its mouth to catch anything. */
    public boolean busy() { return state == WINDING || state == LOADING || state == VOLLEY || state == POSING || foe.stun > 0 || foe.sneeze > 0 || foe.burn > 0; }
    /** Whether hitting it now can't fail: its cheeks are full or its mouth is busy with a volley. */
    public boolean golden() { return !shut && (state == LOADING || state == VOLLEY || state == POSING || foe.full() || foe.cry > 0 || foe.sneeze > 0); }
    private void calm() { state = REST; left = .7f; loaded = false; posing = false; inVolley = 0; next = -1; more = 0; }
    /** Nobody spits politely for ever: from IMPATIENT on the rival grows quicker, 0 to 1. A plan is over before that. */
    public static final float IMPATIENT = 55; public float haste() { return rival.number < 4 && !rival.endless ? 0 : Math.max(0, Math.min(1, (time - IMPATIENT - (rival.number < 8 && !rival.endless ? 45 : 0)) / 35)); } private boolean hasty;
    private float pace() { return (1 - .55f * haste()) * (rage > 0 ? .72f : 1) * (1 - .035f * Math.min(4, anger)); }

    private int pick() {
        Side y = you; int b = -1; if (rival.aims == 1) for (int s = 0; s < Part.SLOTS; s++) if (y.worn[s] != null && y.worn[s].stolen) return s;
        if (rival.aims == 3 && !y.store.isEmpty()) { if (y.worn[Part.CHEEK_L] != null) return Part.CHEEK_L; if (y.worn[Part.CHEEK_R] != null) return Part.CHEEK_R; }
        if (rival.aims >= 2) { float l = 0; for (int s = 0; s < Part.SLOTS; s++) if (y.worn[s] != null && y.worn[s].loose() > l) { l = y.worn[s].loose(); b = s; } if (b >= 0) return b; }
        for (int i = 0; i < Part.SLOTS; i++) { int s = ORDER[(turn + i) % Part.SLOTS]; if (y.worn[s] != null) { turn = turn + i + 1; return s; } } return -1;
    }
    private static final int[] ORDER = {3, 4, 1, 0, 5, 2, 6};

    private void fire(int food, float fly) {
        if (target < 0 || you.worn[target] == null) target = pick(); int s = Math.max(0, target); float bend = food == Food.BANANA ? (turn % 2 == 0 ? 1.5f : -1.5f) : 0;
        launch(foe, food, more, you.x() + you.slotX(s) * you.size, you.y() + you.slotY(s) * you.size, fly * (foe.has(Part.KIWI) ? .88f : 1) * (rage > 0 ? .88f : 1), bend, s, false);
    }

    private void think(float dt) {
        Side f = foe; if (rage > 0) rage -= dt; if (f.stun > 0 || f.sneeze > 0 || f.burn > 0) return; if (you.count() == 0) return;
        if (asleep && state == REST) return; left -= dt; if (left > 0) return; float b = rival.beat * pace();
        switch (state) {
            case REST: {
                shut = false; posing = false;
                // what it caught comes back first
                if (next < 0 && !f.store.isEmpty() && !still) { int[] q = f.store.remove(f.store.size() - 1); next = q[0]; more = 1 + q[1]; state = WINDING; target = pick(); left = rival.wind * pace() * .6f; say(WIND, f, target, 0, 0, 0); return; }
                if (still) { left = .2f; return; }
                String t = plan[step]; boolean l = loads[step]; step = (step + 1) % plan.length;
                if (l) { state = LOADING; loaded = true; volley = t; inVolley = 0; left = rival.load * pace(); say(LOAD, f, t.length(), 0, 0, 0); return; }
                char c = t.charAt(0); if (c == '.') { left = b; return; } if (c == '~') { state = POSING; posing = true; left = 1.5f; say(POSE, f, 0, 0, 0, 0); return; } if (c == '#') { shut = true; left = b * 2; return; }
                next = Food.letter(c); state = WINDING; target = pick(); left = rival.wind * pace(); say(WIND, f, target, 0, 0, 0); return; }
            case WINDING: { boolean back = more > 0; fire(next, served > 0 ? served : rival.fly * pace()); served = 0; next = -1; more = 0; state = REST; left = back ? .12f : b * .6f; } target = -1; return;
            case LOADING: state = VOLLEY; left = 0; return;
            case VOLLEY: if (inVolley >= volley.length()) { calm(); left = b; return; } { char c = volley.charAt(inVolley++); if (c != '.') { target = pick(); fire(Food.letter(c), rival.fly * pace()); } left = rival.trick == SINGER ? .30f : rival.trick == GUNNER ? .24f : .42f * pace() + .04f; } return;
            default: calm(); left = b * .5f;
        }
    }

    // ---- time -----------------------------------------------------------------------------------------------------------------

    public void step() {
        float dt = STEP; time += dt; for (int k = 0; k < 2; k++) { Side s = k == 0 ? you : foe; s.pipWait -= dt; s.spitWait -= dt; s.pursed -= dt; s.clack -= dt; s.chew -= dt; s.cry -= dt; s.stun -= dt; s.sneeze -= dt; s.burn -= dt; s.gape -= dt; if (s.has(Part.LETTUCE)) { s.mend += dt; if (s.mend > 5) { s.mend = 0; mend(s); } } }
        if (over < 0) { if (rival.twist == PEPPER && !asleep) season(); if (haste() > 0 && !hasty) { hasty = true; say(HASTE, foe, 0, 0, 0, 0); } think(dt); }
        float a = rival.sway * (rage > 0 ? 1.4f : 1) * (posing ? .3f : state == LOADING ? .5f : 1); lean += -lean * 3f * dt; float tx = a * (float) Math.sin(time * rival.swayRate * 2) + lean * .55f, ty = a * .35f * (float) Math.sin(time * rival.swayRate * 3.1); foe.dx += (tx - foe.dx) * 6 * dt; foe.dy += (ty - foe.dy) * 6 * dt;
        for (int i = 0; i < air.size(); i++) { Shot h = air.get(i); if (!h.gone) h.step(dt); }
        if (wish && you.pursed <= 0) { wish = false; if (coming(window()) != null) tap(); }
        // what meets in the air
        for (int i = 0; i < air.size(); i++) { Shot p = air.get(i); if (p.gone || p.from != 0 || p.part != null) continue; for (int j = 0; j < air.size(); j++) { Shot q = air.get(j); if (q.gone || q == p || q.from == 0 && q.part == null) continue; if (q.food == Food.POPCORN && q.part == null) continue; float r = .20f + q.size + p.size * .5f, dx = p.sx() - q.sx(), dy = p.sy() - q.sy(); if (dx * dx + dy * dy < r * r && p.t > .05f && q.t > .1f) { meet(p, q); if (p.gone) break; } } }
        for (int i = 0; i < air.size(); i++) { Shot h = air.get(i); if (!h.gone && h.t >= h.time + (toward(h) == you ? AFTER : 0)) land(h); }
        for (int i = air.size() - 1; i >= 0; i--) if (air.get(i).gone) air.remove(i); air.addAll(born); born.clear();
    }
    private void meet(Shot p, Shot q) {
        if (q.part != null) { // only what flies to the rival is worth stopping: it was yours
            if (q.from != 0 || q.t < .15f) return; p.gone = true; q.gone = true; lastX = q.x; lastY = q.y; lastZ = q.z; say(BACK, you, q.slot, q.x, q.y, q.z); fling(you, q.slot, q.part, true); return; }
        p.gone = true; int a = p.hurt; q.hurt -= a; if (q.food == Food.COCO && q.hurt > 0) { say(CLASH, you, p.food, q.x, q.y, q.z); return; } q.gone = true; say(CLASH, you, q.food, q.x, q.y, q.z);
    }
}
