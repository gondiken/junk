package rule.game;

import static rule.sim.Rules.*;
import rule.gfx.Look;
import rule.sim.Mind;
import rule.sim.World;

/** One idea in a tiny world: the cat sets it up, the pupil tries, and only the idea works. */
public final class Lesson {
    public static final String[] NAME = {"Food and growth", "A new town", "What to invent", "Two together", "Take shelter", "Roads", "The best place", "Moths", "Small folk", "Friends and dyes", "From afar", "Take a town"};
    public static final String[] ICON = {"orchard", "founder_fox", "book", "spear_fox", "forest1", "road", "mill", "moth0", "hut0", "hank1", "archer_fox", "catapult_fox"};
    private static final String[] TASK = {
        "Weave both orchards, then end the turn. Food makes the town grow, and every size is a star.",
        "Walk the founder onto the blue spring, then found a town there.",
        "Look at what lies around your town. Open the book and invent what can use it.",
        "Beat the Wolf without losing more than one figure's 3 hearts. A friend beside him makes your blow stronger.",
        "The Wolves strike next. Stand where a blow does least, then end the turn.",
        "Join your second town by road. Joined towns bring threads every turn.",
        "You have threads for one mill. Every field around it makes 1 food more. Find the best place.",
        "That moth wants to eat your orchard. Stand on the orchard, and stay there for two turns.",
        "Small folk live in the hut. Tap it, and grant their wish.",
        "You have red dye, the Rams have blue. They are cross with you: give a present first, then swap. Tap their head.",
        "Beat the Wolf without losing a heart. Archers hit from 2 tiles away, where a spear cannot hit back.",
        "Walls take 3 off every blow, but not off a catapult's. Clear the town, step in with the sword, and stay until it is yours."};
    private static final String[] GOOD = {
        "The town grew! A star more, and a gift with every size.", "Founded! A spring gives a town size 2 at once.", "Herding: three sheep, three pastures. Always look at your land before you choose.", "Both blows did 4 instead of 3.",
        "The woods took 1 off every blow. So do hills and towns.", "Joined! Threads every single turn, and everybody walks twice as far.", "Three fields, three food more. Leave room in the middle when you plan fields.", "It found nothing to eat. A soldier near your works keeps moths away.",
        "Friends! A star, and a present every turn.", "Now both of you have both dyes. Every dye is a power for all your towns.", "Not a scratch. Keep somebody steady in front of your archers.",
        "It is yours. Towns hurt whoever waits beside them: clear it first, then step in at once."};
    /** What the cat says when asked. */
    static final String[] HINT = {"Tap the fruit beside the town, then press Weave. Do it twice.", "Tap the founder with the bundle, then the dot on the spring.", "Three sheep live around your town. Which picture in the book has sheep?", "Walk the far spear next to the Wolf first. Strike after that.", "One tile here has trees. Whoever stands among them is hit 1 less.", "Tap the land right beside your first town, then press Weave.", "Tap a tile that touches three fields. The number tells what a mill brings there.",
        "Tap the spear, then the orchard. Then end the turn twice.", "Tap the hut, then press Give.", "Tap the Ram's head up here. First Present, then Swap dyes.", "Tap an archer, then a dot two tiles away from the Wolf. Then tap the Wolf.", "Tap the catapult, then the Wolf in the town. After that the sword can walk in."};
    private static final String[] BAD = {"One orchard is not enough this time. Weave both before the turn ends.", "Not there. Step onto the blue spring itself, then press Found town.", "That would not help here. There are sheep all around: look for them in the book.", "Move the second spear beside him first. Then both blows are stronger.",
        "That hurt more than it had to. Step into the woods.", "The road does not reach. It runs straight from town to town over two tiles.", "Look for the grass that touches three fields, and weave the mill there.", "The orchard is gone. Step right onto it, so that the moth cannot sit down.",
        "The folk are still waiting. Tap the hut and press Give.", "The present comes first. Then ask to swap dyes.", "Too close: he hits back. Stay 2 tiles away.", "Not this time. First the catapult, then the sword steps in and waits."};
    public final int number;
    public final boolean turns;
    private boolean done, failed;

    public Lesson(int n) { number = n; turns = n == 0 || n == 4 || n == 7 || n == 11; }

    private static World blank(int w, int h, int rival) {
        World o = new World(w, h, 2);
        o.rows = 40; o.goal = 999; o.human = true; o.turn = 6;
        o.p[1].people = rival;
        for (World.Player p : o.p) java.util.Arrays.fill(p.seen, true);
        o.p[0].met[1] = o.p[1].met[0] = true;
        o.p[0].known = 1L << HUNTING; o.p[1].known = 1L << STONEWORK;
        o.p[0].study = o.p[1].study = 35;
        return o;
    }
    private static World.Town town(World o, int who, int x, int y, int size, boolean capital) {
        World.Town t = o.towns.get(o.found(who, y * o.w + x, capital));
        t.size = size;
        t.wall = false;
        return t;
    }
    private static World.Unit unit(World o, int who, int kind, int x, int y, int hearts) { World.Unit u = o.add(who, kind, y * o.w + x); if (hearts > 0) u.hearts = hearts; return u; }
    private static void war(World o) { o.p[0].mood[1] = o.p[1].mood[0] = -3; }
    private static void put(World o, int item, int... xy) { for (int i = 0; i < xy.length; i += 2) o.item[xy[i + 1] * o.w + xy[i]] = (byte) item; }
    private static void work(World o, int item, int work, int... xy) { put(o, item, xy); for (int i = 0; i < xy.length; i += 2) o.work[xy[i + 1] * o.w + xy[i]] = (byte) work; }
    private static void lay(World o, int land, int... xy) { for (int i = 0; i < xy.length; i += 2) o.land[xy[i + 1] * o.w + xy[i]] = (byte) land; }
    /** Land two tiles around the first town. */
    private static void wide(World o) { int a = o.towns.get(0).at; for (int i = 0; i < o.of.length; i++) if (o.of[i] < 0 && o.far(i, a) <= 2) o.of[i] = 0; }

    public World world() {
        World o;
        switch (number) {
            case 0: o = blank(6, 7, RAM); World.Town t = town(o, 0, 3, 3, 1, true); put(o, FRUIT, 2, 2, 4, 3); lay(o, FOREST, 1, 5, 5, 1, 0, 1); o.p[0].threads = 10; t.food = o.need(t) - 6; break;
            case 1: o = blank(6, 7, RAM); town(o, 0, 1, 5, 3, true); put(o, SPRING, 4, 2); put(o, FRUIT, 5, 2); put(o, WHEAT, 4, 1); lay(o, FOREST, 2, 1, 0, 2); unit(o, 0, FOUNDER, 2, 3, 0); break;
            case 2: o = blank(6, 7, RAM); town(o, 0, 3, 3, 3, true); put(o, SHEEP, 2, 2, 4, 3, 3, 4); lay(o, FOREST, 0, 1, 5, 5, 1, 5); o.p[0].study = -1; break;
            case 3: o = blank(6, 6, WOLF); war(o); town(o, 0, 0, 5, 1, true); unit(o, 1, SPEAR, 3, 2, 8); unit(o, 0, SPEAR, 2, 3, 0); unit(o, 0, SPEAR, 4, 4, 0); lay(o, FOREST, 5, 0, 0, 1); break;
            case 4: o = blank(6, 7, WOLF); war(o); town(o, 0, 0, 6, 1, true); lay(o, FOREST, 3, 3); unit(o, 0, SPEAR, 2, 4, 0); unit(o, 1, SPEAR, 4, 1, 0); unit(o, 1, SPEAR, 2, 1, 0); break;
            case 5: o = blank(6, 7, RAM); town(o, 0, 1, 5, 2, true); town(o, 0, 4, 2, 1, false); lay(o, FOREST, 0, 1, 5, 6); o.p[0].known |= 1L << ROADS; o.p[0].threads = 4; break;
            case 6: o = blank(6, 7, RAM); town(o, 0, 3, 3, 6, true); wide(o); work(o, WHEAT, FIELD, 1, 1, 2, 1, 1, 3, 5, 5); lay(o, FOREST, 4, 1); lay(o, HILL, 2, 5); o.p[0].known |= 1L << FARMING | 1L << MILLS; o.count(); o.p[0].threads = o.cost(0, 2 * 6 + 2, MILL); break;
            case 7: o = blank(6, 7, RAM); town(o, 0, 1, 5, 2, true); work(o, FRUIT, ORCHARD, 2, 4); unit(o, o.wild, MOTH, 4, 1, 0); unit(o, 0, SPEAR, 2, 6, 0); lay(o, FOREST, 5, 5, 0, 1); break;
            case 8: {
                o = blank(6, 7, RAM); town(o, 0, 1, 5, 2, true); lay(o, FOREST, 5, 1, 0, 1);
                World.Unit h = unit(o, o.small, HUT, 4, 2, 0);
                World.Folk f = new World.Folk(); f.at = h.at; f.unit = h.id; f.wish = WISH_GIFT; f.name = 4; f.brings = 0;
                o.folk.add(f); o.p[0].threads = 20; break;
            }
            case 9: o = blank(6, 7, RAM); town(o, 0, 1, 5, 3, true); town(o, 1, 4, 1, 3, true); work(o, DYE + RED, DYEWORKS, 2, 5); work(o, DYE + BLUE, DYEWORKS, 5, 2); o.p[1].mood[0] = -1; o.p[1].why[0] = World.Y_TOWN; o.p[0].threads = 6; break;
            case 10: o = blank(6, 6, WOLF); war(o); town(o, 0, 0, 5, 1, true); unit(o, 1, SPEAR, 3, 1, 6); unit(o, 0, ARCHER, 1, 4, 0); unit(o, 0, ARCHER, 4, 4, 0); break;
            default: o = blank(6, 7, WOLF); o.rule = FEUD; o.turn = 9; war(o); town(o, 0, 0, 6, 1, true); town(o, 1, 5, 0, 2, true); town(o, 1, 3, 3, 3, false).wall = true; unit(o, 1, SPEAR, 3, 3, 7); unit(o, 0, CATAPULT, 2, 6, 0); unit(o, 0, SWORD, 2, 5, 0);
        }
        int keep = o.p[0].threads, foe = o.p[0].study;
        o.count();
        o.p[0].threads = keep; o.p[1].threads = 0; o.p[0].study = foe;
        o.p[1].extra = -9;
        o.deeds.clear();
        return o;
    }

    public static Worlds.Plan plan(int n) {
        Worlds.Plan p = new Worlds.Plan();
        p.name = NAME[n]; p.country = n == 10 ? 2 : n == 3 || n == 4 ? 1 : 0; p.seed = n; p.rows = 40; p.goal = 999; p.rivals = new int[]{WOLF}; p.skill = 1; p.prize = -1;
        return p;
    }
    public static Mind[] minds(int n) { return new Mind[]{null, new Mind(1, Mind.temper(n == 4 ? WOLF : TURTLE), 1, n)}; }

    /** For checks. */
    public String state() { return NAME[number] + ": " + (done ? "GOOD" : failed ? "FAILED" : "open"); }
    boolean free() { return !done && !failed; }

    void header(Table t, Ui u) {
        String text = done ? GOOD[number] : failed ? BAD[number] : TASK[number];
        float size = 12, tall = u.tall(text, 178, size), x = u.x0 + 4;
        int h = Math.max(54, Math.round(tall) + 27), y = u.top + 2;
        u.mat(x, y, 232, h, done ? 0x37702F : failed ? 0x9C2A1E : 0xE0662A, Look.PAPER, 2);
        u.icon(done ? "cathappy" : t.since < 1.5f && (int) (t.since * 6) % 2 == 0 ? "cattalk" : "cat", x + 24, y + h / 2f, 40, null);
        u.text(done ? "Good!" : failed ? "Not quite" : NAME[number], x + 48, y + 6, 14, done ? Panel.GREEN : failed ? Panel.RED : Panel.INK, 0);
        u.lines(text, x + 48, y + 22, 178, size, Panel.SOFT, 0);
        float by = y + h + 6;
        if (done || failed) {
            u.wordButton("lesson", "Once more", x + 20, by, 90, 30, failed ? 0 : 4, true);
            u.wordButton(done ? "nextlesson" : "quit", done ? t.app.pending >= 0 ? "To the world" : "Go on" : "Leave", x + 122, by, 90, 30, done ? 0 : 4, true);
            return;
        }
        if (number == 0 || number == 5 || number == 6 || number == 8 || number == 9) {
            u.mat(x, by - 3, 56, 24, 0xC0482C, Look.PAPER, 1);
            u.icon("thread", x + 13, by + 9, 17, null);
            u.text("" + t.w.p[0].threads, x + 27, by + 1.5f, 14, Panel.INK, 0);
        }
        if (number == 2) { boolean d = u.button("book", x + 150, by - 2, 82, 30, 0, true); u.icon("book", x + 166, by + 13 + (d ? 1 : 0), 22, null); u.text("Book", x + 182, by + 4 + (d ? 1 : 0), 14, Panel.INK, 0); }
        if (number == 9) {
            u.mat(x + 122, by - 2, 110, 32, Look.TEAM[RAM][0], 0xFFE9A8, 1);
            u.icon("head_ram", x + 140, by + 14, 26, Look.TEAM[RAM]);
            u.text(Say.MOOD[t.w.p[1].mood[0] + 3], x + 157, by + 6, 12, Panel.INK, 0);
            u.hit("head1", x + 122, by - 4, 110, 38);
        }
    }

    private void good(Table t) { done = true; t.drop(); t.page = Table.NONE; t.cat = null; t.app.sound(Sfx.LEARN, 1); t.app.save.lessons |= 1 << number; t.app.save.write(); t.dirty = true; t.since = 0; }
    private void bad(Table t) { failed = true; t.drop(); t.page = Table.NONE; t.app.sound(Sfx.NO, 1); t.dirty = true; }

    /** Looks after every move whether the idea has been carried out, or can no longer be. */
    void watch(Table t, float dt) {
        if (done || failed) { if (done && (int) (t.since * 6) != (int) ((t.since - dt) * 6) && t.since < 1.6f) t.dirty = true; return; }
        World w = t.w;
        World.Player p = w.p[0];
        World.Unit foe = null;
        int mine = 0, lost = 0;
        for (World.Unit u : w.units) if (u.owner == 1) foe = u; else if (u.owner == 0) { mine++; lost += u.most() - u.hearts; }
        if ((int) (t.since * 6) != (int) ((t.since - dt) * 6) && t.since < 1.6f) t.dirty = true;
        switch (number) {
            case 0: if (w.towns.get(0).size > 1 && p.gifts.isEmpty()) good(t); else if (w.turn > 6 && w.towns.get(0).size == 1) bad(t); break;
            case 1: if (w.count(0) == 2) { if (w.towns.get(1).size > 1) good(t); else bad(t); } else for (World.Unit u : w.units) if (u.moved && w.item[u.at] != SPRING) { bad(t); break; } break;
            case 2: if (p.study == HERDING) good(t); else if (p.study >= 0) bad(t); break;
            case 3: if (foe == null && lost <= 3) good(t); else if (lost > 3 || foe == null || spent(w)) bad(t); break;
            case 4: if (w.turn > 6) { World.Unit u = one(w); if (u != null && w.land[u.at] == FOREST) good(t); else bad(t); } break;
            case 5: if (p.joined == 2) good(t); else if (p.threads == 0) bad(t); break;
            case 6: for (int i = 0; i < w.work.length; i++) if (w.work[i] == MILL) { if (w.brings(0, i, MILL)[0] >= 3) good(t); else bad(t); return; } if (p.threads < WORK_COST[MILL]) bad(t); break;
            case 7: if (w.turn > 7) { if (w.work[4 * 6 + 2] == ORCHARD) good(t); else bad(t); } else if (w.work[4 * 6 + 2] != ORCHARD) bad(t); break;
            case 8: if (w.folk.get(0).friend == 0) good(t); else if (p.threads < w.folkGift(0)) bad(t); break;
            case 9: if (p.dye[BLUE]) good(t); break;
            case 10: if (foe == null && lost == 0) good(t); else if (lost > 0 || mine == 0 || spent(w)) bad(t); break;
            default: if (w.count(0) > 1) good(t); else if (w.turn > 15 || mine < 2) bad(t);
        }
    }
    private static World.Unit one(World w) { for (World.Unit u : w.units) if (u.owner == 0) return u; return null; }
    private static boolean spent(World w) { for (World.Unit u : w.units) if (u.owner == 0 && !u.acted && !u.moved) return false; for (World.Unit u : w.units) if (u.owner == 0 && !u.acted) for (World.Unit v : w.units) if (v.owner == 1 && w.mayHit(u, v)) return false; return true; }
    void ended(Table t) { }
    /** The tiny world came to an end of its own. */
    void finished(Table t, boolean won) { if (done || failed) return; if (won) good(t); else bad(t); }
}
