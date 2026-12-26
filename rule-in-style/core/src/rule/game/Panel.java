package rule.game;

import java.util.ArrayList;
import rule.gfx.Cloth;
import rule.gfx.Look;
import rule.sim.World;

/** Everything sewn over the carpet during a game: who leads, what is chosen, and the pages of patterns, gifts and rivals. */
final class Panel {
    private Panel() { }
    static final int INK = Look.INK, SOFT = 0x5C4636, RED = 0xA8301F, GREEN = 0x4C6A2A;

    static void draw(Table t, Ui u) {
        u.begin();
        World w = t.w;
        if (t.phase == Table.LAST || t.phase == Table.OVER) { if (t.phase == Table.OVER) After.draw(t, u); return; }
        switch (t.page) {
            case Table.PATTERNS: patterns(t, u); break;
            case Table.GIFT: header(t, u); gift(t, u); break;
            case Table.RIVAL: header(t, u); rival(t, u); break;
            case Table.STARS: header(t, u); stars(t, u); break;
            case Table.MENU: header(t, u); menu(t, u); break;
            case Table.LEAVE: header(t, u); break;
            default:
                if (t.lesson == null) header(t, u); else t.lesson.header(t, u);
                int top = bar(t, u);
                if (t.phase == Table.PLAY) {
                    if (t.aim >= 0) top = forecast(t, u, top);
                    else if (t.soldier >= 0) top = soldier(t, u, top);
                    else if (t.tile >= 0) top = tile(t, u, top);
                    else if (t.lesson == null) top = soon(t, u, top);
                }
                if (t.cat != null) cat(t, u, top);
        }
        if (!t.banners.isEmpty() && t.page == Table.NONE) banner(t, u);
    }

    // ---- Who leads -----------------------------------------------------------------------------------------------------------------------------

    static int headerEnd(Ui u) { return u.top + 46; }
    private static void header(Table t, Ui u) {
        World w = t.w;
        int y = u.top + 1, n = w.players, x0 = u.x0 + 4, wide = 206, each = wide / n;
        u.label(x0 - 2, y, wide + 4, 43, Worlds.DYE[t.rug.dye][0]);
        int lead = 0;
        for (int i = 1; i < n; i++) if (w.p[i].stars > w.p[lead].stars) lead = i;
        for (int i = 0; i < n; i++) {
            int x = x0 + i * each, cx = x + each / 2 - (n == 3 ? 5 : 0);
            boolean known = i == 0 || w.p[0].met[i] || !w.p[i].alive;
            int[] team = Look.TEAM[t.rug.team(i)];
            if (w.now == i && t.phase != Table.PLAY || i == 0 && t.phase == Table.PLAY) u.c.rect(cx - 25, y + 4, 50, 23, Cloth.flat(Cloth.mix(Look.COTTON, team[0] & 0xFFFFFF, 0.28f)));
            if (known) u.icon(t.head(i), cx - 12, y + 15, null); else { u.c.diamond(cx - 12, y + 15, 9, Cloth.wool(0x8A7A68)); u.text("?", cx - 12, y + 8, 13, 0xFFF4DE, 1); }
            u.text(w.p[i].alive ? "" + w.p[i].stars : "-", cx + 14, y + (i == lead ? 4 : n > 3 ? 5.5f : 7), i == lead ? n > 3 ? 17 : 20 : 15, i == lead || i == 0 ? INK : SOFT, 1);
            if (t.gain[i] > 0 && t.phase == Table.PLAY) u.text("+" + t.gain[i], n < 4 ? cx + (i == lead ? 27 : 24) : cx + 14, y + (n < 4 ? 3 : 20), 8.5f, GREEN, n < 4 ? 0 : 1);
            u.hit("head" + i, x, y, each, 28);
        }
        // The race: one row of knots, as long as the goal.
        boolean open = w.goal >= 90;
        int bx = x0 + 6, bw = wide - 40, by = y + 32, goal = open ? Math.max(20, w.p[lead].stars + 4) : w.goal;
        u.c.rect(bx - 1, by - 1, bw + 2, 7, Cloth.wool(Look.WALNUT));
        for (int k = 0; k < bw; k++) u.c.rect(bx + k, by, 1, 5, Cloth.wool((k * goal / bw & 1) == 0 ? 0xCDBB94 : 0xBBA67E));
        for (int o = 0; o < n; o++) {
            // The leader first, so that shorter bands lie on top of longer ones.
            int best = -1;
            for (int i = 0; i < n; i++) { int rank = 0; for (int j = 0; j < n; j++) if (w.p[j].stars > w.p[i].stars || w.p[j].stars == w.p[i].stars && j < i) rank++; if (rank == o) best = i; }
            if (best < 0) continue;
            int[] team = Look.TEAM[t.rug.team(best)];
            int e = Math.min(bw, bw * w.p[best].stars / goal);
            u.c.rect(bx, by + (o == 0 ? 0 : 5 - 5 * (n - o) / n), e, 5, team[0]);
        }
        // Markers last, the person's own on top.
        for (int i = n - 1; i >= 0; i--) {
            int[] team = Look.TEAM[t.rug.team(i)];
            int e = Math.min(bw, bw * w.p[i].stars / goal);
            u.c.diamond(bx + e, by + 2, 5, Cloth.wool(Look.WALNUT)); u.c.diamond(bx + e, by + 2, 4, team[0]); u.c.diamond(bx + e, by + 2, 1, team[2]);
        }
        u.icon("star", x0 + wide - 25, by + 1, null);
        u.text(open ? "" : "" + w.goal, x0 + wide - 18, by - 4, 10, INK, 0);
        u.iconButton("menu", "gear", x0 + wide + 6, y + 3, 20, 20, 4, true);
    }

    private static void banner(Table t, Ui u) {
        Table.Banner b = t.banners.get(0);
        float size = 12.5f;
        int wide = Math.round(u.wide(b.t, size)) + 40, x = u.w / 2 - wide / 2, y = headerEnd(u) + 5;
        while (wide > 232) { size -= 0.5f; wide = Math.round(u.wide(b.t, size)) + 40; x = u.w / 2 - wide / 2; }
        u.label(x, y, wide, 25, b.team != null ? b.team[0] & 0xFFFFFF : 0x7A6250);
        u.icon(b.icon, x + 17, y + 12, b.team);
        u.text(b.t, x + 31, y + 12 - size * 0.62f, size, b.colour == 1 ? RED : INK, 0);
    }

    // ---- The lower edge ----------------------------------------------------------------------------------------------------------------------------

    /** Returns where the space above it begins. */
    private static int bar(Table t, Ui u) {
        World w = t.w;
        int y = u.h - u.bottom - 42, x = u.x0;
        boolean live = t.mine();
        u.label(x + 3, y, 60, 38, 0xB04E24);
        u.icon("thread", x + 17, y + 14, null);
        String n = "" + w.p[0].threads;
        u.text(n, x + 26, y + 3, n.length() > 2 ? 16 : 20, INK, 0);
        u.text("+" + w.p[0].income + " a turn", x + 33, y + 25, 9, SOFT, 1);
        if (t.lesson == null) {
            u.iconButton("patterns", "pages", x + 69, y + 1, 33, 36, 2, live);
            if (live && canLearn(w)) u.icon("star", x + 99, y + 5, null);
            u.iconButton("undo", "back", x + 109, y + 1, 26, 36, 4, live && !t.past.isEmpty());
            if (t.app.save.coach) { boolean d = u.button("cat", x + 142, y + 1, 28, 36, 4, live); u.c.clip(x + 145, y + 3 + (d ? 1 : 0), 22, 31); u.m.draw(u.c, "cat", x + 140, y + 5 + (d ? 1 : 0), null); u.c.all(); }
            else u.iconButton("cat", "eye", x + 142, y + 1, 28, 36, 4, false);
        } else {
            u.wordButton("quit", "Leave", x + 69, y + 1, 48, 36, 4, true);
            u.iconButton("undo", "back", x + 124, y + 1, 30, 36, 4, live && !t.past.isEmpty());
        }
        int ex = x + 178;
        boolean d = u.button("end", ex, y + 1, 58, 36, 0, live && (t.lesson == null || t.lesson.turns));
        if (live) { u.patch(ex + 29, y + 5 + (d ? 1 : 0), 50, t.lesson == null ? 28 : 17, 0); u.text("End turn", ex + 29, y + 6 + (d ? 1 : 0), 12.5f, INK, 1); if (t.lesson == null) u.text(w.turn >= w.last() ? "Last turn!" : w.turn + " of " + w.rows, ex + 29, y + 21 + (d ? 1 : 0), 10, w.turn >= w.last() ? RED : INK, 1); }
        else if (t.phase != Table.PLAY) { u.icon(t.head(w.now), ex + 29, y + 19, null); }
        return y - 4;
    }
    private static boolean canLearn(World w) { for (int k = 0; k < World.LEARNINGS; k++) if (w.mayLearn(0, k) && w.learnCost(0, k) - w.p[0].learn[k] <= w.p[0].threads) return true; return false; }

    /** What is nearly done: always something, so that the next turn has something in store. */
    private static int soon(Table t, Ui u, int below) {
        if (!t.mine()) return below;
        ArrayList<int[]> l = t.soon();
        if (l.isEmpty()) return below;
        int n = Math.min(3, l.size()), y = below - 38, x = u.x0 + 120 - n * 39;
        for (int i = 0; i < n; i++) {
            int[] s = l.get(i);
            int bx = x + i * 78 + 2;
            u.button("soon" + i, bx, y, 73, 35, 4, true);
            String pic = s[0] < 0 ? Say.LEARN_ICON[s[1]] : s[1] == 0 ? "town" + t.w.towns.get(t.w.townAt(s[0])).size : Rug.picture(s[1], t.w.item[s[0]]);
            u.c.clip(bx + 2, y + 2, 37, 31);
            u.m.draw(u.c, pic, bx + 2, y - 1, Look.TEAM[t.rug.team(0)]);
            u.c.all();
            boolean food = s[0] >= 0 && s[1] == 0;
            u.patch(bx + 55, y + 4, 32, 27, 4); u.text("" + s[2], bx + 50, y + 4, 14, INK, 1);
            u.icon(food ? "food" : "thread", bx + 62, y + 12, null);
            u.text("to go", bx + 56, y + 21, 9, INK, 1);
        }
        return y - 3;
    }

    private static void cat(Table t, Ui u, int below) {
        float size = 12;
        int y = below - 36, x = u.x0 + 38;
        float tall = u.tall(t.cat, 178, size);
        int bh = Math.max(24, Math.round(tall) + 11), by = Math.max(below - 34 - 2, below - 4 - bh);
        by = below - 6 - bh;
        u.label(x, by, 194, bh, 0xC8602C);
        u.lines(t.cat, x + 10, by + (bh - tall) / 2 - 0.5f, 178, size, INK, 0);
        u.m.draw(u.c, t.catFor > 5.8f && (int) (t.catFor * 6) % 2 == 0 ? "cattalk" : t.catFor % 3 < 0.15f ? "catblink" : "cat", u.x0 + 4, below - 38, null);
    }

    // ---- What is chosen ----------------------------------------------------------------------------------------------------------------------------------

    /** The things that can be woven here, the chosen one explained, and the button that puts threads in. */
    private static int options(Table t, Ui u, int at, ArrayList<Integer> l, String title, String sub, int below) {
        World w = t.w;
        int rows = l.size() > 1 ? (l.size() + 4) / 5 : 0, x = u.x0 + 3, k = t.kind;
        boolean told = k >= 0 && l.contains(k), must = told && k == World.WORK && t.unlearned(at);
        String does = !told ? "" : (must ? "Learn " + Say.LEARN[World.pattern(w.item[at])] + " first. Then " : "") + Say.does(w, 0, at, k);
        int ph = Math.max(62, 41 + Math.round(u.tall(does, 150, 9))) + rows * 42, y = below - ph;
        u.label(x, y, 234, ph, Look.TEAM[t.rug.team(0)][0] & 0xFFFFFF);
        u.text(title, x + 9, y + 5, 12.5f, INK, 0);
        if (sub != null) u.text(sub, x + 226, y + 7, 9.5f, SOFT, 2);
        for (int i = 0; i < l.size() && rows > 0; i++) {
            int o = l.get(i), bx = x + 8 + i % 5 * 44, by = y + 21 + i / 5 * 42;
            boolean on = o == t.kind;
            u.button("kind" + o, bx, by, 40, 39, on ? 0 : 4, true);
            if (o == World.WALL) u.m.draw(u.c, "wall", bx + 2, by - 8, null); else u.m.draw(u.c, Rug.picture(o, w.item[at]), bx + 2, by + 1, Look.TEAM[t.rug.team(0)]);
            int left = w.cost(0, at, o) - (w.plan[at] == o ? w.done[at] : 0);
            u.c.rect(bx + 27, by + 27, 12, 11, Cloth.wool(Look.WALNUT));
            u.c.rect(bx + 28, by + 28, 10, 9, Cloth.flat(left <= w.p[0].threads ? 0xF6E6B8 : 0xCDBFA4));
            u.text("" + left, bx + 33, by + 27.2f, 8.5f, INK, 1);
        }
        int yy = y + 20 + rows * 42;
        if (told) {
            int all = w.cost(0, at, k), done = w.plan[at] == k ? w.done[at] : 0;
            u.text(Say.kind(w, at, k), x + 9, yy + 1, 12, INK, 0);
            u.lines(does, x + 9, yy + 15, 150, 9, SOFT, 0);
            if (must) { u.wordButton("learnit", "Learn", x + 165, yy + 7, 60, 26, 2, true); return y - 2; }
            u.pips(x + 165, yy + 2, done, all, 60);
            boolean d = u.button("weave", x + 165, yy + 11, 60, 24, 1, w.p[0].threads > 0);
            u.text("Weave", x + 191, yy + 16 + (d ? 1 : 0), 12, 0xFFF4DE, 1, w.p[0].threads > 0 ? 1 : 0.6f);
            u.icon("thread", x + 217, yy + 23 + (d ? 1 : 0), null);
            if (done > 0 && t.lesson == null) { u.hit("unpick", x + 100, yy - 2, 60, 14); u.text("Take back", x + 158, yy + 2, 9, RED, 2); }
        }
        return y - 2;
    }

    private static int tile(Table t, Ui u, int below) {
        World w = t.w;
        int i = t.tile, town = w.townAt(i), owner = w.owner(i), x = u.x0 + 3;
        ArrayList<Integer> l = t.choices(i);
        if (town >= 0 && owner == 0) {
            World.Town c = w.towns.get(town);
            String sub = c.size >= World.MOST ? "Full size" : "Food " + c.food + " of " + c.need() + " to grow";
            String title = t.town(town) + "  +" + w.gives(town);
            if (!l.isEmpty()) { int y = options(t, u, i, l, t.town(town), sub, below); return y; }
            return info(t, u, below, t.town(town), sub + ". Gives " + w.gives(town) + (w.gives(town) == 1 ? " thread" : " threads") + " a turn." + (w.army(0) >= w.room(0) ? " No room for more soldiers: found or grow towns." : ""), "town" + c.size, owner, null, null, 0);
        }
        if (!l.isEmpty()) return options(t, u, i, l, name(t, i), owner == 0 ? t.town(w.of[i]) : null, below);
        if (town >= 0) {
            boolean peace = (w.rule & World.PEACE) != 0, war = w.war(0, owner);
            String s = "Size " + w.towns.get(town).size + (w.towns.get(town).wall ? ", with walls" : "") + ". " + (peace ? "Nobody fights in this world." : war ? "Stand on it for a whole round to take it." : "You are at peace.");
            return info(t, u, below, t.town(town) + " of the " + Say.PEOPLE[w.p[owner].people], s, "town" + w.towns.get(town).size, owner, peace || war ? null : "war", "Go to war", 1);
        }
        int it = w.item[i], need = World.pattern(it);
        if (w.work[i] != 0) return info(t, u, below, Say.kind(w, i, w.work[i]), done(w, i), Rug.picture(w.work[i], it), owner, null, null, 0);
        if (it >= World.FRUIT && it <= World.STONE) {
            if (owner == 0 && need >= 0 && !w.p[0].knows(need)) return info(t, u, below, Say.ITEM[it], "You need to learn " + Say.LEARN[need] + " first. Then: +" + (it == World.WHEAT || it == World.STONE ? 2 : 1) + " food.", Rug.RAW[it], 0, "learnit", "Learn", 2);
            return info(t, u, below, Say.ITEM[it], owner < 0 ? "A town close by could use this." : owner == 0 ? "" : "Belongs to the " + Say.PEOPLE[w.p[owner].people] + ".", Rug.RAW[it], 0, null, null, 0);
        }
        if (it == World.SPRING) return info(t, u, below, "Spring", (w.rule & World.FEW) != 0 && w.count(0) >= 3 ? "You have as many towns as this world allows." : w.of[i] >= 0 ? "Somebody's land already." : "Walk a soldier here to found a town.", "spring", 0, null, null, 0);
        if (it >= World.BALE) return info(t, u, below, Say.ITEM[it], it == World.BALE ? "5 threads for whoever comes first." : it == World.BOOK ? "Teaches a pattern to whoever comes first." : "Joins whoever comes first, as a spearman.", Rug.RAW[it], 0, null, null, 0);
        String s = w.land[i] == World.WATER ? w.p[0].knows(World.BOATS) ? "Your soldiers can cross by boat." : "Learn Boats to cross it." : w.land[i] == World.HILL ? w.p[0].knows(World.MASONRY) ? "Shelters soldiers: they lose 1 heart less." : "Learn Stonework to climb it." : w.land[i] == World.FOREST ? "Shelters soldiers: they lose 1 heart less." : owner == 0 ? "Learn Mills, Markets or Gardens to use it." : "Open land.";
        return info(t, u, below, name(t, i), s, w.land[i] == World.FOREST ? "forest0" : w.land[i] == World.HILL ? "hill0" : null, 0, null, null, 0);
    }
    private static String done(World w, int i) {
        int k = w.work[i];
        if (k >= World.WONDER) return Say.WONDER_DOES[k - World.WONDER] + ".";
        if (k == World.BAZAAR) return "Brings +" + w.market(w.owner(i)) + " thread" + (w.market(w.owner(i)) > 1 ? "s" : "") + " every turn.";
        if (k == World.GARDEN) return "Worth 2 stars.";
        if (k == World.MILL) return "Each new field beside it gives +1 food more.";
        return "It feeds " + "the town.";
    }
    private static String name(Table t, int i) { World w = t.w; return w.townAt(i) >= 0 ? t.town(w.townAt(i)) : w.item[i] != 0 && w.item[i] <= World.FRIEND ? Say.ITEM[w.item[i]] : Say.LAND[w.land[i]]; }

    private static int info(Table t, Ui u, int below, String title, String text, String pic, int team, String button, String word, int colour) {
        int x = u.x0 + 3, tw = 180 - (button != null ? 62 : 0);
        float tall = u.tall(text, tw, 10);
        int ph = Math.max(46, Math.round(tall) + 28), y = below - ph;
        u.label(x, y, 234, ph, team > 0 ? Look.TEAM[t.rug.team(team)][0] & 0xFFFFFF : 0x7A6250);
        if (pic != null) u.m.draw(u.c, pic, x + 7, y + (ph - 36) / 2, Look.TEAM[t.rug.team(Math.max(0, team))]);
        u.text(title, x + 48, y + 6, 12.5f, INK, 0);
        u.lines(text, x + 48, y + 21, tw, 10, SOFT, 0);
        if (button != null) u.wordButton(button, word, x + 170, y + ph / 2 - 13, 56, 26, colour, true);
        return y - 2;
    }

    private static int soldier(Table t, Ui u, int below) {
        World w = t.w;
        World.Unit s = w.byId(t.soldier);
        if (s == null) return below;
        if (s.owner == 0 && w.may(0, s.at, World.TOWN)) { ArrayList<Integer> l = new ArrayList<Integer>(); l.add(World.TOWN); t.kind = World.TOWN; return options(t, u, s.at, l, "A spring", "The soldier stays", below); }
        int k = s.kind;
        boolean sea = w.land[s.at] == World.WATER;
        String text = s.hearts + " of " + s.most() + " hearts. Hits for " + (sea ? 1 : World.HIT[k]) + (World.REACH[k] > 1 && !sea ? " from two steps away" : "") + ", hits back for " + (sea ? 1 : World.BACK[k]) + ".";
        if (s.owner == 0) text += s.moved && s.acted ? " Done for this turn." : w.owner(s.at) == 0 && s.hearts < s.most() ? " Rests here to heal." : "";
        boolean below2 = s.owner == 0 && (!t.choices(s.at).isEmpty() || w.townAt(s.at) >= 0);
        return info(t, u, below, Say.SOLDIER[k] + (s.owner == 0 ? "" : " of the " + Say.PEOPLE[w.p[s.owner].people]), text, Rug.SOLDIER[k] + "0", s.owner, below2 ? "land" : null, w.townAt(s.at) >= 0 ? "Town" : "Tile", 4);
    }

    /** Both sides' hearts, before and after: nothing is left to chance. */
    private static int forecast(Table t, Ui u, int below) {
        World w = t.w;
        World.Unit a = w.byId(t.soldier), b = w.unit(t.aim);
        if (a == null || b == null) return below;
        int[] c = w.clash(a, b, a.at);
        int cover = w.cover(b.at, a.kind);
        boolean help = w.helped(a, b, a.at), war = w.war(0, b.owner);
        int ph = war ? 62 : 74, y = below - ph, x = u.x0 + 3;
        u.label(x, y, 234, ph, 0xA8342C);
        u.m.draw(u.c, Rug.SOLDIER[a.kind] + "0", x + 6, y + 5, Look.TEAM[t.rug.team(0)]);
        u.m.flip = true;
        u.m.draw(u.c, Rug.SOLDIER[b.kind] + "0", x + 126, y + 5, Look.TEAM[t.rug.team(b.owner)]);
        u.m.plain();
        hearts(u, x + 7, y + 45, a.hearts, c[1]);
        hearts(u, x + 125, y + 45, b.hearts, c[0]);
        u.icon("sword", x + 83, y + 13, null);
        u.text("-" + c[0], x + 104, y + 6, 15, RED, 1);
        String why = help && cover > 0 ? "friend +1, shelter -" + cover : help ? "friend beside: +1" : cover > 0 ? (w.townAt(b.at) >= 0 ? cover > 1 ? "walls -2" : "town -1" : "shelter -1") : "";
        if (why.length() > 0) u.text(why, x + 84, y + 24, 8, SOFT, 1);
        u.text(c[0] >= b.hearts ? "Beaten!" : c[1] > 0 ? "hits back " + c[1] : "cannot hit back", x + 84, y + 34, 9, c[0] >= b.hearts ? GREEN : INK, 1);
        u.wordButton("strike", "Strike", x + 172, y + 14, 54, 30, 1, true);
        if (!war) u.text("This means war with the " + Say.PEOPLE[w.p[b.owner].people] + ".", x + 117, y + 57, 10, RED, 1);
        return y - 2;
    }
    private static void hearts(Ui u, int x, int y, int have, int lose) {
        for (int i = 0; i < have; i++) { int cx = x + i * 7; boolean gone = i >= have - lose; u.c.rect(cx, y, 2, 2, Cloth.wool(gone ? 0xC4AE94 : 0xC8382C)); u.c.rect(cx + 3, y, 2, 2, Cloth.wool(gone ? 0xC4AE94 : 0xC8382C)); u.c.rect(cx, y + 1, 5, 2, Cloth.wool(gone ? 0xC4AE94 : 0xC8382C)); u.c.rect(cx + 1, y + 3, 3, 1, Cloth.wool(gone ? 0xC4AE94 : 0xC8382C)); u.c.px(cx + 2, y + 4, Cloth.wool(gone ? 0xC4AE94 : 0xC8382C)); }
    }

    // ---- Pages -----------------------------------------------------------------------------------------------------------------------------------------------------

    /** Row of each pattern on the page. */
    private static final int[] ROW = {0, 1, 2, 3, 4, 5, 0, 1, 2, 3, 4, 5, 0, 1, 5};
    static void patterns(Table t, Ui u) {
        World w = t.w;
        World.Player p = w.p[0];
        int top = u.top + 4, x0 = u.x0 + 4, foot = 74;
        u.label(x0, top, 206, 24, Look.INDIGO);
        u.text("Patterns", x0 + 10, top + 4, 14, INK, 0);
        u.icon("thread", x0 + 165, top + 12, null);
        u.text("" + p.threads, x0 + 176, top + 4, 14, INK, 0);
        u.iconButton("close", "cross", x0 + 212, top + 1, 20, 22, 1, true);
        int a = top + 30, step = Math.min(66, (u.h - u.bottom - foot - a - 6) / 6);
        for (int k = 0; k < World.LEARNINGS; k++) {
            int col = k < 6 ? 0 : k < 12 ? 1 : 2, bx = x0 + 2 + col * 80, by = a + ROW[k] * step;
            if (World.BEFORE[k] >= 0) u.c.rect(bx - 12, by + step / 2 - 4, 12, 3, Cloth.wool(p.knows(World.BEFORE[k]) ? 0xE0A83C : 0x8A7460));
        }
        for (int k = 0; k < World.LEARNINGS; k++) {
            int col = k < 6 ? 0 : k < 12 ? 1 : 2, bx = x0 + 2 + col * 80, by = a + ROW[k] * step, bh = step - 7;
            boolean known = p.knows(k), open = w.mayLearn(0, k);
            u.button("p:" + k, bx, by, 66, bh, known ? 3 : k == t.pattern ? 0 : 4, true);
            u.c.clip(bx + 1, by + 1, 64, bh - 2);
            if (!known && !open) { u.m.wash = 0xCDBD9C; u.m.washed = 0.6f; }
            u.m.draw(u.c, Say.LEARN_ICON[k], bx + (known ? 4 : 2), by + (bh - 13 - 36) / 2 + 1, Look.TEAM[t.rug.team(0)]);
            u.m.plain();
            u.c.all();
            u.c.rect(bx + 3, by + bh - 14, 60, 11, Cloth.flat(known ? 0x7E9458 : k == t.pattern ? 0xF0C468 : 0xEADBBB));
            u.text(Say.LEARN[k], bx + 33, by + bh - 13.5f, 9.5f, known ? 0xFFF8E4 : INK, 1);
            if (known) u.icon("tick", bx + 52, by + (bh - 12) / 2, null);
            else {
                int left = w.learnCost(0, k) - p.learn[k];
                u.text("" + left, bx + 50, by + (bh - 14) / 2 - 7, 14, open ? left <= p.threads ? GREEN : INK : 0x7A6250, 1);
                if (p.learn[k] > 0) u.pips(bx + 40, by + (bh - 14) / 2 + 9, p.learn[k], w.learnCost(0, k), 22);
            }
        }
        int y = u.h - u.bottom - foot;
        u.label(x0 - 1, y, 234, foot - 4, 0x7A6250);
        int k = t.pattern;
        if (k < 0) { u.lines("Choose a pattern to learn. Each new town makes patterns one thread dearer.", x0 + 10, y + 14, 214, 11.5f, INK, 0); return; }
        u.text((t.cat != null ? "The cat would learn " : "") + Say.LEARN[k], x0 + 9, y + 6, t.cat != null ? 11.5f : 13, t.cat != null ? 0xA8481E : INK, 0);
        String more = "";
        for (int s = 0; s < 3; s++) if (World.WONDER_NEEDS[w.wonders[s]] == k && w.wonderBy[s] < 0) more = " Opens a wonder: " + Say.WONDER[w.wonders[s]] + ".";
        String does = (t.cat != null && w.turn >= w.last() ? "The last turn: spend what is left. " : "") + Say.LEARN_DOES[k] + more;
        float size = 9.5f, room = w.mayLearn(0, k) ? 150 : 214;
        while (u.tall(does, room, size) > foot - 28) size -= 0.25f;
        u.lines(does, x0 + 9, y + 21, room, size, SOFT, 0);
        if (w.mayLearn(0, k)) {
            u.pips(x0 + 165, y + 12, p.learn[k], w.learnCost(0, k), 60);
            boolean d = u.button("weave", x0 + 165, y + 24, 60, 28, 1, p.threads > 0 && t.mine());
            u.text("Weave", x0 + 191, y + 31 + (d ? 1 : 0), 12, 0xFFF4DE, 1, p.threads > 0 ? 1 : 0.6f);
            u.icon("thread", x0 + 217, y + 38 + (d ? 1 : 0), null);
        } else if (!p.knows(k)) u.text("Learn " + Say.LEARN[World.BEFORE[k]] + " first.", x0 + 226, y + 7, 10, RED, 2);
    }

    private static void gift(Table t, Ui u) {
        World w = t.w;
        if (w.p[0].gifts.isEmpty()) return;
        int[] g = w.p[0].gifts.get(0), two = World.gifts(g[1]);
        int y = u.h / 2 - 90, x = u.x0 + 4;
        u.label(x, y, 232, 178, Look.TEAM[t.rug.team(0)][0] & 0xFFFFFF);
        { int e = Math.round(u.wide(t.town(g[0]) + " grows!", 15)) / 2 + 12; u.icon("star", u.w / 2 - e, y + 17, null); u.icon("star", u.w / 2 + e, y + 17, null); }
        u.text(t.town(g[0]) + " grows!", u.w / 2f, y + 8, 15, INK, 1);
        u.text("It is size " + g[1] + " now. Choose a gift:", u.w / 2f, y + 27, 10.5f, SOFT, 1);
        for (int i = 0; i < 2; i++) {
            int bx = x + 9 + i * 110, by = y + 44;
            boolean d = u.button("gift" + two[i], bx, by, 104, 122, i == 0 ? 0 : 4, true);
            int o = d ? 1 : 0;
            u.m.draw(u.c, Say.GIFT_ICON[two[i]], bx + 34, by + (two[i] == World.G_WALL ? 0 : 10) + o, Look.TEAM[t.rug.team(0)]);
            u.patch(bx + 52, by + 51 + o, 94, 64, i == 0 ? 0 : 4);
            u.text(Say.GIFT[two[i]], bx + 52, by + 52 + o, 12.5f, INK, 1);
            u.lines(Say.GIFT_DOES[two[i]], bx + 52, by + 69 + o, 92, 11, INK, 1);
        }
    }

    private static void rival(Table t, Ui u) {
        World w = t.w;
        int o = t.who, y = headerEnd(u) + 8, x = u.x0 + 4;
        World.Player p = w.p[o];
        boolean met = w.p[0].met[o];
        int[] team = Look.TEAM[t.rug.team(o)];
        boolean road = w.p[0].trade[o], peace = (w.rule & World.PEACE) != 0;
        int ph = met && p.alive ? 196 : 66;
        u.label(x, y, 232, ph, team[0] & 0xFFFFFF);
        u.iconButton("close", "cross", x + 205, y + 6, 20, 20, 1, true);
        if (!met) { u.text("You have not met them yet", x + 14, y + 12, 13, INK, 0); u.text("Send soldiers out to find them.", x + 14, y + 32, 10.5f, SOFT, 0); return; }
        u.icon(t.head(o), x + 24, y + 21, null);
        u.text(t.people(o), x + 44, y + 7, 15, INK, 0);
        u.text(p.alive ? w.count(o) + (w.count(o) == 1 ? " town, " : " towns, ") + w.army(o) + " soldiers" : "Gone from the carpet", x + 44, y + (t.gain[o] > 0 ? 22 : 25), 10, SOFT, 0);
        if (p.alive && t.gain[o] > 0) { String s = "Last turn: " + t.gained(o); float size = 9; while (u.wide(s, size) > 180) size -= 0.25f; u.text(s, x + 44, y + 33, size, GREEN, 0); }
        if (!p.alive) return;
        int m = p.mood[0];
        for (int k = 0; k < 7; k++) {
            int bx = x + 12 + k * 30, col = k < 3 ? new int[]{0xA8301F, 0xC05A34, 0xD09050}[k] : k == 3 ? 0xCDBB94 : new int[]{0xA8B070, 0x7E9A50, 0x56803C}[k - 4];
            u.c.rect(bx, y + 49, 28, 9, Cloth.wool(col));
            if (k == m + 3) { u.c.frame(bx - 2, y + 47, 32, 13, 2, Cloth.wool(Look.WALNUT)); u.icon(t.head(o), bx + 14, y + 54, null); }
        }
        u.text(w.war(0, o) ? "At war" : Say.MOOD[m + 3], x + 12, y + 68, 13, m < 0 || w.war(0, o) ? RED : m > 0 ? GREEN : INK, 0);
        { String s = Say.why(p.why[0]); float size = 10.5f; while (u.wide(s, size) > 210) size -= 0.25f; u.text(s, x + 12, y + 83, size, SOFT, 0); }
        u.icon("way", x + 20, y + 107, null);
        u.lines(road ? "A road joins you: both get +2 threads a turn." : m < 0 ? "Once they calm down, a road would help both." : "Join your roads to their town: +2 threads a turn for both.", x + 34, y + 100, 190, 10, INK, 0);
        u.icon(peace ? "peace" : m >= 1 ? "peace" : "sword", x + 20, y + 132, null);
        u.lines(peace ? "Nobody fights in this world." : m >= 1 ? "Friends do not attack each other." : m <= -3 ? "They attack where they can. Presents calm them." : "They may attack if you look weak.", x + 34, y + 126, 190, 10, INK, 0);
        boolean can = t.mine() && w.p[0].threads >= World.GIFT && !w.p[0].gave[o] && m < 3;
        u.wordButton("give", w.p[0].gave[o] ? "Given this turn" : "Give 3 threads", x + 58, y + 158, 116, 28, 0, can);
    }

    /** Where every star comes from. */
    private static void stars(Table t, Ui u) {
        World w = t.w;
        int y = headerEnd(u) + 8, x = u.x0 + 4, row = 17;
        u.label(x, y, 232, 264, Look.SAFFRON);
        u.iconButton("close", "cross", x + 205, y + 6, 20, 20, 1, true);
        u.text(w.goal < 90 ? "Race to " + w.goal + " stars" : "Most stars after " + w.rows + " turns wins", x + 12, y + (w.goal < 90 ? 4 : 8), 13.5f, INK, 0);
        if (w.goal < 90) u.text(w.stop > 0 ? "This is the last turn. Most stars wins." : "Then one last turn, and most stars wins.", x + 12, y + 19, 9.5f, w.stop > 0 ? RED : SOFT, 0);
        int a = y + 32;
        String[] names = {"Town sizes", "Gardens", "Wonders", "Honours"};
        int n = w.players, col = 108 / n;
        for (int i = 0; i < n; i++) u.icon(i == 0 || w.p[0].met[i] ? Say.HEAD[w.p[i].people] + "1" : "eye", x + 118 + i * col + col / 2, a + 9, null);
        a += 22;
        for (int k = 0; k < 4; k++) {
            u.text(names[k], x + 12, a, 11, INK, 0);
            for (int i = 0; i < n; i++) u.text("" + from(w, i)[k], x + 118 + i * col + col / 2f, a, 11, INK, 1);
            a += row;
        }
        a += 3;
        u.c.rect(x + 10, a - 2, 212, 1, Cloth.wool(0xB9A27A));
        u.text("Honours: 2 stars each, for whoever leads", x + 12, a + 2, 10, SOFT, 0);
        a += 17;
        for (int k = 0; k < World.HONOURS; k++) {
            u.icon(Say.HONOUR_ICON[k], x + 17, a + 6, null);
            u.text(Say.HONOUR[k], x + 30, a, 10, INK, 0);
            int h = w.honour[k];
            if (h >= 0) { u.c.diamond(x + 158, a + 6, 5, Look.TEAM[t.rug.team(h)][0]); u.text("" + w.honourCount(h, k), x + 166, a, 10, INK, 0); }
            else u.text("from " + w.honourLeast(k), x + 150, a, 9.5f, SOFT, 0);
            u.text("you " + w.honourCount(0, k), x + 224, a, 9.5f, h == 0 ? GREEN : SOFT, 2);
            a += 15;
        }
        a += 3;
        u.c.rect(x + 10, a - 2, 212, 1, Cloth.wool(0xB9A27A));
        for (int s = 0; s < 3; s++) {
            int k = w.wonders[s];
            u.text(Say.WONDER[k], x + 12, a + 2, 10, INK, 0);
            String r = w.wonderBy[s] < 0 ? (w.mayWonder(0, k) ? "Weave it on empty grass" : "Needs " + Say.wonderNeeds(k)) : w.wonderBy[s] == 0 ? "Yours" : t.people(w.wonderBy[s]);
            u.text(r, x + 224, a + 2, 9.5f, w.wonderBy[s] == 0 || w.wonderBy[s] < 0 && w.mayWonder(0, k) ? GREEN : SOFT, 2);
            a += 14;
        }
    }
    /** Stars from towns, gardens, wonders and honours. */
    static int[] from(World w, int who) {
        int[] n = new int[4];
        for (World.Town c : w.towns) if (c.owner == who) { n[0] += c.size; n[1] += c.stars + (c.garden ? 2 : 0); }
        for (int i = 0; i < 3; i++) if (w.wonderBy[i] == who) n[2] += w.wonderStars();
        for (int h : w.honour) if (h == who) n[3] += World.HONOUR_STARS;
        return n;
    }

    private static void menu(Table t, Ui u) {
        int y = headerEnd(u) + 30, x = u.w / 2 - 75;
        Save s = t.app.save;
        u.label(x - 6, y, 162, 206, 0x7A6250);
        u.wordButton("close", "Back to the carpet", x + 8, y + 12, 134, 28, 0, true);
        u.wordButton("sound", s.sound ? "Sound is on" : "Sound is off", x + 8, y + 48, 134, 24, 4, true);
        u.wordButton("music", s.music ? "Music is on" : "Music is off", x + 8, y + 78, 134, 24, 4, true);
        u.wordButton("coach", s.coach ? "The cat helps" : "The cat sleeps", x + 8, y + 108, 134, 24, 4, true);
        u.wordButton("restart", "Start again", x + 8, y + 138, 134, 24, 4, true);
        u.wordButton("home", "Save and leave", x + 8, y + 168, 134, 26, 2, true);
    }

    /** Words that float over the carpet are drawn on their own, every frame. */
    static void notes(Table t, Ui u, rule.gfx.Loom loom) {
        for (Table.Note n : t.notes) {
            float x = t.sx(n.x), y = t.sy(n.y) - 14 * Math.min(1, n.age * 2.2f), a = n.age < 0.9f ? 1 : 1 - (n.age - 0.9f) / 0.4f;
            u.floating(n.t, n.icon, x, y, 13, n.colour, a);
        }
    }
}
