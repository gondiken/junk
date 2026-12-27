package nose.sim;

import static nose.sim.Part.*;

/** Everybody one meets: sixteen fruits on the road, each of them twice, and an endless row that is made up by number. */
public final class Rivals {
    private Rivals() { }
    public static final int KINDS = 16, COUNT = 48, PLACES = 4;
    public static final String[] PLACE = {"The market", "The kitchen", "The circus", "The palace"};

    private static final float[][] WALLS = {
        {.54f, 0, .21f, .74f, .17f, .37f, .87f, .38f, .55f}, {.02f, .30f, .40f, .10f, .52f, .58f, .45f, .76f, .72f}, {.62f, .28f, .02f, .90f, .52f, .10f, .98f, .75f, .32f},
        {.16f, .12f, .46f, .32f, .28f, .68f, .55f, .52f, .86f}, {.05f, .30f, .16f, .16f, .50f, .28f, .50f, .74f, .45f}, {.50f, .06f, .05f, .78f, .24f, .16f, .94f, .50f, .34f}, {.08f, .20f, .46f, .20f, .42f, .72f, .52f, .70f, .90f}, {.36f, .05f, .36f, .58f, .20f, .56f, .80f, .46f, .74f}};

    private static Rival r(String head, String name, String joke, int wall, int trick, String plan, int hair, int eyes, int nose, int cheeks, int teeth) {
        Rival r = new Rival(); r.head = head; r.name = name; r.joke = joke; r.wall = WALLS[wall]; r.pattern = wall % 3; r.trick = trick; r.plan = plan; r.wears = new int[]{hair, eyes, eyes, nose, cheeks, cheeks, teeth}; return r;
    }
    private static Rival time(Rival r, int hp, float beat, float wind, float fly, float quick, float chews, float load, float sway, float rate, int aims) { r.hp = hp; r.beat = beat; r.wind = wind; r.fly = fly; r.quick = quick; r.chews = chews; r.load = load; r.sway = sway; r.swayRate = rate; r.aims = aims; return r; }

    /** The first meeting. */
    private static Rival first(int k) {
        switch (k) {
            case 0: return time(r("potato", "Grumpy Spud", "Woke up in a bad mood in 1987", 2, Duel.GRUMPY, "t..t..~.(tt)..", SPROUTS, OLIVE, MUSHROOM, APPLE, CORN), 2, .50f, .70f, 1.25f, 0.95f, .35f, 1.7f, .10f, .7f, 0);
            case 1: return time(r("strawberry", "Sweet Missy", "Sweet until you look at her nose", 4, 0, "p.p.t..(pppp)..", LEAVES, OLIVE, STRAWBERRY, PEACH, CORN), 2, .50f, .60f, 1.15f, 0.70f, .35f, 1.5f, .28f, .9f, 0);
            case 2: return time(r("pineapple", "Don Piña", "Has not finished doing his hair", 0, Duel.VAIN, "t.t.~.(ttt).t.~.", CROWN, KIWI, STRAWBERRY, APPLE, CORN), 3, .48f, .58f, 1.10f, 0.50f, .35f, 1.5f, .16f, .8f, 0);
            case 3: return time(r("onion", "Weepy Olga", "Cries at weddings, funerals and adverts", 3, Duel.ONION_SKIN, "t.p.t..(tpt)..~", SPROUTS, Part.ONION, PEAR, PEACH, PEAS), 3, .46f, .56f, 1.05f, 0.42f, .35f, 1.4f, .20f, 1.0f, 0);
            case 4: return time(r("pepper", "Hot Pablo", "Says it isn't that spicy", 6, 0, "t.h.t..(tht)..", MOHAWK, OLIVE, CHILLI, TOMATO, ALMOND), 3, .46f, .56f, 1.02f, 0.36f, .30f, 1.4f, .22f, 1.0f, 3);
            case 5: return time(r("broccoli", "Coach Brock", "Five hundred push-ups before breakfast", 1, 0, "u.u.t.(uutt)..~", BROCCOLI, OLIVE, MUSHROOM, APPLE, PEAS), 3, .44f, .54f, 1.0f, 0.34f, .30f, 1.4f, .18f, 1.3f, 2);
            case 6: return time(r("eggplant", "Madame Aubergine", "Holds a note until someone faints", 7, Duel.SINGER, "o.t..(eeeee)..o.~.(eeeeeee)..", LETTUCE, EGG, PEAR, PEACH, ALMOND), 3, .46f, .54f, 1.0f, 0.32f, .30f, 1.5f, .14f, .6f, 0);
            case 7: return time(r("garlic", "Count Garlic", "A vampire with one big problem", 3, 0, "o.t.o..(oto)..~", SPROUTS, BERRY, Part.GARLIC, RADISH, ALMOND), 3, .42f, .52f, .98f, 0.30f, .30f, 1.3f, .26f, .9f, 1);
            case 8: return time(r("pumpkin", "Hollow Jack", "Nothing in his head, and proud of it", 2, Duel.HOLLOW, "n..t.n..(ntn)..~", LEAVES, EGG, CARROT, APPLE, WALNUT), 3, .44f, .54f, 1.0f, 0.30f, .26f, 1.3f, .20f, .9f, 2);
            case 9: return time(r("melon", "Rapid Melanie", "Never lets anyone finish a sentence", 4, Duel.GUNNER, "s.s.s.(ssssss)..t.(ssssssss)..", LETTUCE, KIWI, STRAWBERRY, PEACH, PITS), 3, .40f, .46f, .95f, 0.29f, .26f, 1.3f, .24f, 1.2f, 0);
            case 10: return time(r("banana", "Slippery Vito", "It was like that when he got here", 5, Duel.DODGER, "b.t.b..(btb)..~", PEEL, OLIVE, PEAR, TOMATO, ALMOND), 3, .42f, .50f, .98f, 0.29f, .26f, 1.2f, .44f, 1.0f, 1);
            case 11: return time(r("coconut", "Captain Coco", "Lost his ship. Found your nose", 1, 0, "c..t.n..(tnt).c..~", ARTICHOKE, EGG, MUSHROOM, COCONUT, WALNUT), 3, .44f, .56f, 1.05f, 0.28f, .26f, 1.3f, .16f, .7f, 2);
            case 12: return time(r("artichoke", "Sir Choke", "His armour is mostly salad", 4, Duel.KNIGHT, "#.t.o.#(oto).#.u.u.~", ARTICHOKE, BERRY, CARROT, RADISH, PEAS), 3, .42f, .50f, .95f, 0.28f, .22f, 1.2f, .18f, .8f, 3);
            case 13: return time(r("grape", "The Big Bunch", "Forty of them, and they never agree", 7, Duel.GUNNER, "g.g.t.(gggg)..g.g.~.(ggtgg)..", GRAPES, BERRY, STRAWBERRY, PEACH, PEAS), 4, .40f, .46f, .92f, 0.27f, .22f, 1.2f, .26f, 1.1f, 2);
            case 14: return time(r("lemon", "Your Twin", "Mother always liked this one more", 6, Duel.MIRROR, "t.h.t.(tth)..n.t.~.(ttt)..", LEAVES, OLIVE, PEAR, APPLE, CORN), 4, .40f, .46f, .92f, 0.27f, .22f, 1.1f, .24f, 1.0f, 1);
            default: return time(r("dragon", "King Pitaya", "Wears whatever he likes. It used to be yours", 0, Duel.KING, "t.b.h.(tntn).~.o.c.(ttttt)..n.h.(tht).~", CROWN, KIWI, Part.GARLIC, TOMATO, WALNUT), 4, .42f, .48f, .96f, 0.26f, .22f, 1.2f, .22f, .9f, 1);
        }
    }
    /** The second meeting: riper, angrier, better dressed. */
    private static final String[] AGAIN = {"t.n.t.(ttn)..t.(tt)..~", "p.p.t.(pptpp)..h.t.(pppp)..", "t.t.h.(ttt).~.t.b.(tbtb)..", "t.o.h.(tott)..~.(tpt)..", "h.t.h.(hth)..t.(tthh)..~", "u.u.n.(uutt).u.(uuuuu)..", "o.t.(eeeeeee)..n.(eeeeeeeee)..~", "o.t.h.(ooto)..~.(tot)..",
        "n.h.t.(ntt).t.~.(nht)..~", "s.s.t.(ssssssss).h.(ssssssssss)..", "b.t.b.(bbtb)..n.(bhb)..~", "c.t.n.(tnt).~.c.t.(ttc)..~", "#t.o.h.#(otot).#u.n.#(ttt)..~", "g.g.h.(gggggg)..g.n.(gtgtg)..~", "t.h.n.(tthh)..b.o.~.(ttttt)..", "t.b.h.(tntnt).c.~.o.h.(tttttt)..n.(hthth)..~"};
    private static final int[][] BETTER = {{MOHAWK, OLIVE, CARROT, RADISH, WALNUT}, {GRAPES, KIWI, STRAWBERRY, PEACH, PEAS}, {CROWN, KIWI, Part.GARLIC, TOMATO, ALMOND}, {LETTUCE, Part.ONION, STRAWBERRY, PEACH, WALNUT}, {MOHAWK, KIWI, CHILLI, TOMATO, WALNUT}, {BROCCOLI, EGG, CARROT, COCONUT, PEAS}, {CROWN, Part.ONION, MUSHROOM, PEACH, ALMOND}, {BROCCOLI, BERRY, Part.GARLIC, RADISH, WALNUT},
        {ARTICHOKE, Part.ONION, CARROT, COCONUT, WALNUT}, {BROCCOLI, KIWI, CHILLI, PEACH, PITS}, {PEEL, BERRY, CARROT, TOMATO, ALMOND}, {ARTICHOKE, Part.ONION, MUSHROOM, COCONUT, WALNUT}, {ARTICHOKE, BERRY, Part.GARLIC, COCONUT, PEAS}, {GRAPES, BERRY, CHILLI, PEACH, PITS}, {LEAVES, OLIVE, PEAR, APPLE, CORN}, {ARTICHOKE, Part.ONION, Part.GARLIC, COCONUT, WALNUT}};

    /** The road: eight, twelve, twelve and sixteen duels. Every place brings four new rivals, then old ones come back and follow the habit of that place. */
    private static final int[] FROM = {0, 8, 20, 32, 48}, KIND = {0, 1, 2, 3, 0, 1, 2, 3,  4, 5, 6, 7, 0, 5, 2, 4, 1, 6, 3, 7,  8, 9, 10, 11, 5, 8, 2, 10, 4, 9, 7, 11,  12, 13, 14, 15, 6, 8, 3, 9, 12, 1, 10, 13, 11, 7, 14, 15};
    public static final String[] TWIST = {"", "It's windy! Aim against the wind.", "Pepper! Swipe your cheeks empty before you both sneeze.", "On a swing! Aim where they will be.", "Palace manners: one bite fills any cheeks."}, HABIT = {"", "Windy", "Peppered", "On a swing", "Palace manners"};
    /** The last four of the road mix the habits of all places. */
    private static final int[] LAST = {1, 3, 2, 4};
    public static int place(int stop) { for (int p = 3; p > 0; p--) if (stop >= FROM[p]) return p; return 0; }
    public static int start(int place) { return FROM[place]; }
    public static int kind(int stop) { return KIND[stop]; }
    public static boolean again(int stop) { return stop - FROM[place(stop)] >= 4; }
    public static Rival road(int stop) {
        int k = kind(stop), p = place(stop); Rival r = first(k); r.number = stop; r.hp++; r.mercy = stop == 0 ? 5 : stop < 4 ? 1 : stop < 8 ? 4 : stop < 14 ? 2 : stop < 20 ? 1 : 0;
        if (again(stop)) { r.plan = AGAIN[k]; int[] b = BETTER[k]; r.wears = new int[]{b[0], b[1], b[1], b[2], b[3], b[3], b[4]}; r.hp = Math.min(7, r.hp + 1); r.beat *= .76f; r.wind *= .80f; r.fly *= .86f; r.quick = Math.min(r.quick * .86f, .32f); r.chews *= .84f; r.load *= .86f; r.sway *= 1.25f; r.swayRate *= 1.15f; if (r.aims == 0) r.aims = 2; r.pattern = 1 + k % 2; r.twist = stop >= COUNT - 4 ? LAST[stop - COUNT + 4] : p + 1; if (r.twist == Duel.SWING) { r.sway = .85f; r.swayRate = .62f + .01f * k; } }
        if (stop >= 32 && stop < 40) { r.beat *= .90f; r.wind *= .92f; } if (stop == COUNT - 1) { r.hp--; r.beat *= 1.10f; r.fly *= 1.06f; }
        // everybody is a little quicker than the one before
        float q = stop / (COUNT - 1f); r.beat *= 1 - .30f * q; r.fly *= 1 - .23f * q; r.wind *= 1 - .18f * q; r.load *= 1 - .20f * q; return r;
    }

    private static int mixed(int n, int salt, int m) { long h = n * 2654435761L + salt * 40503L; h ^= h >>> 13; h *= 1274126177L; h ^= h >>> 16; return (int) ((h & 0x7fffffff) % m); }
    private static final int[][] CHOICE = {{SPROUTS, LEAVES, CROWN, MOHAWK, BROCCOLI, GRAPES, LETTUCE, ARTICHOKE, PEEL}, {OLIVE, KIWI, Part.ONION, EGG, BERRY}, {PEAR, STRAWBERRY, CHILLI, Part.GARLIC, CARROT, MUSHROOM}, {APPLE, PEACH, TOMATO, COCONUT, RADISH}, {CORN, PEAS, ALMOND, WALNUT, PITS}};
    private static final String[] FOODS = {"tpt", "tuop", "thog", "tnhb", "tnhbc"};
    /** The endless row: rival number n is the same for everybody, and a little harder than the one before. */
    public static Rival bowl(int n) {
        Rival r = first(mixed(n, 1, KINDS)); r.number = n; r.endless = true; float h = Math.min(1, n / 40f), g = (1 - .42f * h) * (40f / (40 + Math.max(0, n - 40) * .35f)); r.wall = WALLS[mixed(n, 9, WALLS.length)]; r.pattern = mixed(n, 10, 3);
        int[] w = new int[7]; for (int s = 0; s < 7; s++) { int gr = Part.group(s); w[s] = CHOICE[gr][mixed(n, 20 + gr, CHOICE[gr].length)]; } r.wears = w; r.hp = 3 + Math.min(4, n / 8);
        if (r.trick == Duel.MIRROR || r.trick == Duel.KING) r.trick = 0; String f = FOODS[Math.min(4, n / 7)]; StringBuilder p = new StringBuilder(); int parts = 3 + mixed(n, 40, 3);
        for (int i = 0; i < parts; i++) { int m = 1 + mixed(n, 50 + i, 3); for (int j = 0; j < m; j++) { p.append(f.charAt(mixed(n, 60 + i * 7 + j, f.length()))); p.append('.'); } if (r.trick == Duel.KNIGHT) p.append('#'); p.append('('); int v = 2 + mixed(n, 80 + i, 2 + (int) (3 * h)); char c = f.charAt(mixed(n, 90 + i, f.length())), d = f.charAt(mixed(n, 95 + i, f.length())); for (int j = 0; j < v; j++) p.append(j % 2 == 0 ? c == 'c' ? 't' : c : d == 'c' ? 't' : d); p.append(")."); if (mixed(n, 100 + i, 3) == 0) p.append('~'); }
        r.plan = p.toString(); r.beat = .5f * g; r.wind = .60f * g + .05f; r.fly = 1.15f * g + .12f; r.quick = n < 3 ? .45f : .34f - .08f * h; r.chews = .32f * g; r.load = 1.5f * g + .2f; r.sway = .14f + .2f * h + .04f * mixed(n, 11, 3); r.swayRate = .8f + .1f * mixed(n, 12, 6); r.aims = n < 5 ? 0 : mixed(n, 13, 4); if (n > 4 && mixed(n, 14, 5) < 3) { r.twist = 1 + mixed(n, 15, 4); if (r.twist == Duel.SWING) { r.sway = .85f; r.swayRate = .62f + .02f * mixed(n, 16, 8); } } return r;
    }
    /** Which of its parts a rival is proudest of, to show before the fight. */
    public static int pride(Rival r) { int[] s = {Part.NOSE, Part.HAIR, Part.EYE_L, Part.TEETH, Part.CHEEK_L}; int[] plain = {PEAR, LEAVES, OLIVE, CORN, APPLE}; for (int i = 0; i < 5; i++) { int a = s[(i + r.number) % 5]; boolean dull = false; for (int p : plain) dull |= r.wears[a] == p; if (!dull && r.wears[a] != SPROUTS) return a; } return Part.NOSE; }
}
