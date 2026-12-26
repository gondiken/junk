package rule.game;

import rule.gfx.Look;
import rule.sim.Mind;
import rule.sim.World;

/** One idea on a tiny carpet: the cat sets it up, the pupil tries, and only the idea works. */
public final class Lesson {
    public static final String[] NAME = {"Food and growth", "A new town", "Roads", "Two together", "Take shelter", "The mill", "Friends", "From afar", "Take a town", "Cut the road"};
    public static final String[] ICON = {"orchard", "spring", "road", "walker0", "forest1", "mill", "bale", "archer0", "elephant0", "rider0"};
    private static final String[] TASK = {
        "Weave both orchards. Food makes the town grow, and every size is a star.",
        "Walk to the spring, then weave a town there.",
        "Join your second town by road. Joined towns give a thread more every turn.",
        "Beat the Wolf without losing a heart. A friend beside him makes your blow stronger.",
        "The Wolves strike next. Stand where your spearman loses the least, then end the turn.",
        "You have threads for one mill. Weave it where it brings 3 food.",
        "The Rams are wary. A present makes them friendlier. Tap their head at the top.",
        "Beat the Wolf without losing a heart. Archers hit from two steps away, where he cannot hit back.",
        "Beat the guard with the elephant, step into the town, then end the turn to keep it.",
        "Stand on the Wolves' road, then end the turn. A cut road brings them no threads."};
    private static final String[] GOOD = {
        "The town grew! Now it feeds more soldiers and gives a star more.", "A new town: one star, one thread every turn, and new land.", "Joined! A thread more, every single turn.", "Two together: 3 hearts instead of 2.",
        "The woods took one heart off every blow.", "Three fields, three food. Leave room for fields around a mill.", "Friends do not attack, and a road to them pays both of you.", "Not a scratch. Archers like a spearman in front of them.",
        "It is yours. Stand in a town for a whole round to take it.", "Their far town pays nothing extra while you stand there."};
    private static final String[] BAD = {"The threads went somewhere else. Each orchard needs two.", "Step onto the blue star itself, then put all four threads into the town.", "The road does not reach yet. The shortest way takes two tiles.", "He hit back, or he still stands. Move the second spearman beside him first, then strike.", "That hurt more than it had to. Woods and mountains take one heart off each blow.",
        "Look for the grass that touches three fields, and put all four threads into a mill there.", "The threads went somewhere else. A present takes three.", "Too close: he hits back. Stay two steps away.", "Not yet. The town changes hands after a whole round inside it.", "Their road still runs. Step right onto it."};
    public final int number;
    public final boolean turns;
    private boolean done, failed;
    private float after;
    private int before;

    public Lesson(int n) { number = n; turns = n == 4 || n == 8 || n == 9; }

    private static World blank(int w, int h, int rival) {
        World o = new World(w, h, 2);
        o.rows = 20; o.goal = 99; o.human = true; o.turn = 5;
        o.p[1].people = rival;
        for (World.Player p : o.p) java.util.Arrays.fill(p.seen, true);
        o.p[0].met[1] = o.p[1].met[0] = true;
        o.honour = new int[]{-1, -1, -1, -1};
        return o;
    }
    private static World.Town town(World o, int who, int x, int y, int size, boolean capital) {
        World.Town t = o.towns.get(o.found(who, y * o.w + x, capital));
        t.size = size;
        if (!capital) t.wall = false;
        return t;
    }
    private static World.Unit unit(World o, int who, int kind, int x, int y, int hearts) { World.Unit u = o.add(who, kind, y * o.w + x); if (hearts > 0) u.hearts = hearts; return u; }
    private static void war(World o) { o.p[0].mood[1] = o.p[1].mood[0] = -3; }

    public World world() {
        World o;
        switch (number) {
            case 0: o = blank(6, 6, 1); town(o, 0, 3, 3, 1, true); o.item[2 * 6 + 2] = o.item[3 * 6 + 4] = World.FRUIT; o.land[4 * 6 + 2] = World.FOREST; o.p[0].threads = 4; break;
            case 1: o = blank(6, 7, 1); town(o, 0, 1, 5, 2, true); o.item[2 * 6 + 3] = World.SPRING; o.item[2 * 6 + 4] = World.FRUIT; o.land[1 * 6 + 2] = World.FOREST; unit(o, 0, World.WALKER, 2, 3, 0); o.p[0].threads = 4; break;
            case 2: o = blank(6, 7, 1); town(o, 0, 1, 5, 2, true); town(o, 0, 4, 2, 1, false); o.p[0].known |= 1 << World.ROADS; o.p[0].threads = 2; break;
            case 3: o = blank(6, 6, 4); war(o); town(o, 0, 0, 5, 1, true); unit(o, 1, World.WALKER, 3, 2, 3); unit(o, 0, World.WALKER, 2, 3, 0); unit(o, 0, World.WALKER, 4, 4, 0); break;
            case 4: o = blank(6, 6, 4); war(o); town(o, 0, 0, 5, 1, true); o.land[3 * 6 + 3] = World.FOREST; unit(o, 0, World.WALKER, 2, 4, 3); unit(o, 1, World.WALKER, 4, 1, 0); unit(o, 1, World.WALKER, 1, 1, 0); break;
            case 5: {
                o = blank(6, 6, 1); World.Town t = town(o, 0, 3, 3, 3, true); t.food = 0;
                for (int y = 1; y < 6; y++) for (int x = 1; x < 6; x++) if (o.of[y * 6 + x] < 0) o.of[y * 6 + x] = 0;
                int[] f = {1 * 6 + 1, 1 * 6 + 2, 3 * 6 + 1, 5 * 6 + 5};
                for (int i : f) { o.item[i] = World.WHEAT; o.work[i] = World.WORK; }
                o.land[1 * 6 + 4] = World.FOREST; o.land[4 * 6 + 1] = World.HILL; o.land[2 * 6 + 1] = World.WATER;
                o.p[0].known |= 1 << World.FARMING | 1 << World.MILLS; o.p[0].threads = 4; break;
            }
            case 6: o = blank(6, 7, 1); town(o, 0, 1, 5, 2, true); town(o, 1, 4, 1, 2, true); o.p[1].mood[0] = 0; o.p[0].threads = 3; break;
            case 7: o = blank(6, 6, 4); war(o); town(o, 0, 0, 5, 1, true); unit(o, 1, World.WALKER, 3, 1, 4); unit(o, 0, World.ARCHER, 1, 4, 0); unit(o, 0, World.ARCHER, 4, 4, 0); break;
            case 8: o = blank(6, 6, 4); war(o); town(o, 0, 0, 5, 1, true); town(o, 1, 3, 2, 2, false).wall = true; town(o, 1, 5, 0, 1, true); o.towns.get(2).wall = false; unit(o, 1, World.WALKER, 3, 2, 4); unit(o, 0, World.ELEPHANT, 2, 3, 0); unit(o, 0, World.WALKER, 3, 4, 0); break;
            default: {
                o = blank(6, 7, 4); war(o); town(o, 0, 0, 6, 1, true); town(o, 1, 1, 1, 2, true); town(o, 1, 5, 1, 1, false); o.towns.get(1).wall = false;
                o.road[1 * 6 + 2] = o.road[1 * 6 + 3] = o.road[1 * 6 + 4] = true;
                unit(o, 0, World.WALKER, 3, 2, 0);
            }
        }
        // Lessons' towns must not block each other's land.
        int keep = o.p[0].threads;
        o.count();
        o.p[0].threads = keep;
        o.deeds.clear();
        return o;
    }

    public static Worlds.Plan plan(int n) {
        Worlds.Plan p = new Worlds.Plan();
        p.name = NAME[n]; p.country = n == 8 ? 2 : 0; p.seed = n; p.rows = 20; p.goal = 99; p.rivals = new int[]{4}; p.minds = new int[]{Worlds.WARRIOR}; p.skill = 1; p.prize = -1;
        return p;
    }
    public static Mind[] minds(int n) { return new Mind[]{null, new Mind(1, Worlds.mind(n == 4 ? Worlds.WARRIOR : Worlds.CALM), 1, n)}; }

    /** For checks. */
    public String state() { return NAME[number] + ": " + (done ? "GOOD" : failed ? "FAILED" : "open"); }
    boolean free() { return !done && !failed; }

    void header(Table t, Ui u) {
        String text = done ? GOOD[number] : failed ? BAD[number] : TASK[number];
        float size = 12, tall = u.tall(text, 182, size);
        int h = Math.max(50, Math.round(tall) + 26), y = u.top + 2;
        u.label(u.x0 + 4, y, 232, h, done ? 0x5F7440 : failed ? 0xA8342C : 0xC8602C);
        u.m.draw(u.c, done ? "cathappy" : t.since < 1.5f && (int) (t.since * 6) % 2 == 0 ? "cattalk" : "cat", u.x0 + 9, y + (h - 33) / 2, null);
        u.text(done ? "Good!" : failed ? "Not quite" : NAME[number], u.x0 + 46, y + 5, 13, Panel.INK, 0);
        u.lines(text, u.x0 + 46, y + 20, 182, size, Panel.SOFT, 0);
        if (done || failed) {
            int by = y + h + 6;
            u.wordButton("lesson", "Once more", u.x0 + 24, by, 88, 28, failed ? 0 : 4, true);
            u.wordButton(done ? "nextlesson" : "quit", done ? t.app.pending >= 0 ? "To the carpet" : "Go on" : "Leave", u.x0 + 128, by, 88, 28, done ? 0 : 4, true);
        } else if (number == 6) {
            int by = y + h + 6;
            u.label(u.x0 + 150, by, 86, 32, Look.TEAM[1][0] & 0xFFFFFF);
            u.icon(t.head(1), u.x0 + 170, by + 16, null);
            u.text(Say.MOOD[t.w.p[1].mood[0] + 3], u.x0 + 186, by + 10, 9.5f, Panel.INK, 0);
            u.hit("head1", u.x0 + 150, by, 86, 32);
        }
    }

    private void good(Table t) { done = true; t.drop(); t.page = Table.NONE; t.cat = null; t.app.sound(Sfx.LEARN, 1); t.app.save.lessons |= 1 << number; t.app.save.write(); t.dirty = true; }
    private void bad(Table t) { failed = true; t.drop(); t.app.sound(Sfx.NO, 1); t.dirty = true; }

    /** Looks after every move whether the idea has been carried out, or can no longer be. */
    void watch(Table t, float dt) {
        if (done || failed) return;
        World w = t.w;
        World.Player p = w.p[0];
        World.Unit foe = null;
        int mine = 0, lost = 0;
        for (World.Unit u : w.units) if (u.owner == 1) foe = u; else { mine++; lost += u.most() - u.hearts; }
        if ((int) (t.since * 6) != (int) ((t.since - dt) * 6) && t.since < 1.6f) t.dirty = true;
        switch (number) {
            case 0: if (w.towns.get(0).size > 1 && p.gifts.isEmpty()) good(t); else if (p.threads == 0 && p.gifts.isEmpty()) bad(t); break;
            case 1: if (w.count(0) == 2) good(t); else if (p.threads == 0) bad(t); else for (World.Unit u : w.units) if (u.moved && w.item[u.at] != World.SPRING) { bad(t); break; } break;
            case 2: if (p.joined == 2) good(t); else if (p.threads == 0) bad(t); break;
            case 3: if (foe == null && lost == 0) good(t); else if (lost > 0 || foe == null || spent(w)) bad(t); break;
            case 4: if (w.turn > 5) { int h = 0; for (World.Unit u : w.units) if (u.owner == 0) h = u.hearts; if (h > 0 && w.land[at(w)] == World.FOREST) good(t); else bad(t); } break;
            case 5: for (int i = 0; i < w.work.length; i++) if (w.work[i] == World.MILL) { if (before == 0 && w.food(i, World.MILL) == 3) good(t); else bad(t); return; } if (p.threads == 0) bad(t); break;
            case 6: if (w.p[1].mood[0] >= 1) good(t); else if (p.threads < 3) bad(t); break;
            case 7: if (foe == null && lost == 0) good(t); else if (lost > 0 || mine == 0 || spent(w)) bad(t); break;
            case 8: if (w.turn > 5) { if (w.count(0) > 1) good(t); else if (w.turn > 8 || mine == 0) bad(t); } break;
            default: if (w.turn > 5) { World.Unit u = null; for (World.Unit v : w.units) if (v.owner == 0) u = v; if (u != null && w.road[u.at]) good(t); else bad(t); }
        }
    }
    private static int at(World w) { for (World.Unit u : w.units) if (u.owner == 0) return u.at; return 0; }
    private static boolean spent(World w) { for (World.Unit u : w.units) if (u.owner == 0 && (!u.acted && !u.moved)) return false; for (World.Unit u : w.units) if (u.owner == 0 && !u.acted) for (World.Unit v : w.units) if (v.owner == 1 && w.mayHit(u, v)) return false; return true; }
    void ended(Table t) { }
    /** The tiny world came to an end of its own. */
    void finished(Table t, boolean won) { if (done || failed) return; if (won) good(t); else bad(t); }
}
