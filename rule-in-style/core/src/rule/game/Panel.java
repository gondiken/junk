package rule.game;

import static rule.sim.Rules.*;
import java.util.ArrayList;
import rule.gfx.Look;
import rule.gfx.Loom;
import rule.sim.World;

/** The buttons, labels and pages around the world while a game goes on. */
final class Panel {
    private Panel() { }
    static final int INK = Look.INK, SOFT = Look.SOFT, RED = 0xB4301E, GREEN = 0x2F6A26, EDGE = 0x8A6A4A;

    static void draw(Table t, Ui u) {
        u.begin();
        if (t.phase == Table.OVER) { After.draw(t, u); return; }
        if (t.phase == Table.LAST) return;
        if (t.lesson != null) t.lesson.header(t, u); else header(t, u);
        if (t.lesson == null || t.lesson.free()) {
            bar(t, u);
            if (t.page == Table.NONE) context(t, u);
        }
        if (t.page == Table.NONE) return;
        u.cover();
        switch (t.page) {
            case Table.BOOK: if (t.few) three(t, u); else book(t, u); break;
            case Table.GIFT: gift(t, u); break;
            case Table.WAY: way(t, u); break;
            case Table.OFFER: offer(t, u); break;
            case Table.RIVAL: rival(t, u); break;
            case Table.STARS: stars(t, u); break;
            case Table.WONDERS_PAGE: wonders(t, u); break;
            case Table.PURSE: purse(t, u); break;
            default: menu(t, u);
        }
    }

    // ---- Always there ----------------------------------------------------------------------------------------------------------------------------------

    private static void header(Table t, Ui u) {
        World w = t.w;
        int n = w.players, x = u.x0 + 3, y = u.top + 2, lead = 0;
        for (int i = 1; i < n; i++) if (w.p[i].stars > w.p[lead].stars) lead = i;
        // With many peoples the own place stays wide, for the way to the goal.
        float own = n < 4 ? 234f / n : n == 4 ? 78 : n == 5 ? 74 : 69, each = (234 - own) / (n - 1);
        for (int i = 0; i < n; i++) {
            World.Player q = w.p[i];
            float cx = i == 0 ? x : x + own + (i - 1) * each, cw = (i == 0 ? own : each) - 2;
            int[] c = Look.TEAM[q.people];
            boolean met = i == 0 || w.p[0].met[i], my = w.now == i && t.phase == Table.RIVALS;
            u.mat(cx, y, cw, 29, my ? 0xF6B828 : c[0], met && q.alive ? Look.mix(c[3], Look.PAPER, 0.45f) : 0xBFB6A8, 1);
            if (!met) { u.text("?", cx + cw / 2, y + 6, 14, SOFT, 1); continue; }
            u.hit("head" + i, cx, y - 3, cw, 34);
            float mid = cx + cw / 2;
            boolean slim = cw < 50;
            int war = i == 0 || !q.alive ? 0 : w.war(0, i) ? 1 : w.p[0].ally[i] ? 2 : w.friends(0, i) ? 3 : 0;
            String sign = war == 1 ? "sword" : war == 2 ? "deal" : "peace";
            if (slim) {
                // Little room: the number under the face, never over it.
                u.icon("head_" + Say.FOLKNAME[q.people], mid - (war > 0 ? 4 : 0), y + 8.5f, 16, c, q.alive ? 0 : 0.7f);
                if (war > 0) u.icon(sign, mid + 9, y + 9, 11, null);
                u.text(q.alive ? "" + q.stars : "out", mid, y + 14.5f, q.alive ? 10.5f : 8.5f, !q.alive ? SOFT : i == lead ? RED : INK, 1);
                continue;
            }
            float face = cw < 60 ? 21 : 25, to = cx + face + 3;
            u.icon("head_" + Say.FOLKNAME[q.people], cx + face / 2 + 2.5f, y + 14.5f, face, c, q.alive ? 0 : 0.7f);
            if (!q.alive) { u.text("out", cx + cw - 5, y + 9, 9, SOFT, 2); continue; }
            if (w.goal < 900) u.bar(to + 2, y + 23, cx + cw - 6 - to, 3.4f, Math.min(1, q.stars / (float) w.goal), 0, c[0], c[1]);
            // The person's own count also shows how far there is to go.
            String goal = i == 0 && w.goal < 900 ? "/" + w.goal : "";
            float gs = cw < 80 ? 7.5f : 8.5f, gw = goal.isEmpty() ? 0 : u.wide(goal, gs), size = 15;
            while (size > 9 && u.wide("" + q.stars, size) > cx + cw - 5 - gw - to) size -= 0.5f;
            if (gw > 0) u.text(goal, cx + cw - 5, y + 19.5f - gs, gs, SOFT, 2);
            u.text("" + q.stars, cx + cw - 5 - gw, y + 21 - size, size, i == lead ? RED : INK, 2);
            if (cw > 72) { u.icon("star", cx + cw - 11 - gw - u.wide("" + q.stars, 15), y + 14.5f, 12, null); }
            if (i > 0) { if (war > 0) u.icon(sign, to - 1, y + 23, 12, null); if (t.gain[i] > 0 && t.since < 5 && cw > 70) u.text("+" + t.gain[i], cx + cw - 19 - u.wide("" + q.stars, 15), y + 10.5f, 9.5f, GREEN, 2); }
        }
        y += 31;
        World.Player p = w.p[0];
        u.mat(x, y, 66, 21, 0xC0482C, Look.PAPER, 1);
        u.icon("thread", x + 11, y + 10.5f, 15 + 3 * t.thump, null);
        String have = "" + Math.round(t.threadsShown);
        float small = p.income > 99 ? 8 : 9.5f;
        u.fit(have, x + 21, y + 3, 39 - u.wide("+" + p.income, small), 13, INK, 0);
        u.text("+" + p.income, x + 62, y + 6, small, GREEN, 2);
        u.hit("purse", x, y - 1, 66, 26);
        boolean none = t.unread(), d = "book".equals(u.pressed);
        u.mat(x + 68, y, 100, 21, none ? 0xF6B828 : 0x2A5CA8, none ? 0xFFE9A8 : d ? 0xD8D0BC : Look.PAPER, 1);
        u.hit("book", x + 68, y - 1, 100, 26);
        if (p.study >= 0) {
            int cost = w.learnCost(0, p.study);
            u.icon(Say.LEARN_ICON[p.study], x + 79, y + 10.5f, 17, Say.learnTeam(p.study));
            u.fit(Say.LEARN[p.study], x + 90, y + 2, 56, 9.5f, INK, 0);
            u.bar(x + 92, y + 15.5f, 50, 3.4f, (p.learn[p.study] + p.loose) / (float) cost, p.ideas / (float) cost, 0x2A6FD0, 0x9CCBFF);
            u.text(w.turnsTo(0, p.study) + "t", x + 164, y + 5, 10.5f, INK, 2);
        } else { u.icon("idea", x + 79, y + 10.5f, 16, null); u.fit(none ? "Invent something!" : "All invented", x + 90, y + 5, 74, 10, INK, 0); }
        u.mat(x + 170, y, 64, 21, w.turn >= w.last() - 5 || w.stop > 0 ? 0xD93A2A : EDGE, Look.PAPER, 1);
        u.icon("hourglass", x + 180, y + 10.5f, 14, null);
        u.text(w.turn + "", x + 188, y + 3, 13, INK, 0);
        u.text("of " + w.last(), x + 231, w.last() > 99 ? y + 7 : y + 6, w.last() > 99 ? 7.5f : 9, SOFT, 2);
        int[] f = w.fair();
        boolean fair = f != null && f[1] - w.turn <= 5 && t.page == Table.NONE && t.phase == Table.PLAY && t.banners.isEmpty();
        // What the others did, until it has been looked at.
        if (t.page == Table.NONE && t.phase == Table.PLAY && t.banners.isEmpty() && t.soldier < 0 && t.tile < 0) for (int i = 0; i < Math.min(3, t.told.size()); i++) {
            Table.Told q = t.told.get(i);
            float wd = Math.min(150, u.wide(q.t, 10) + 40), ty = y + (fair ? 44 : 24) + i * 22;
            u.mat(x, ty, wd, 20, 0xB4301E, 0xFFE2D8, 1);
            u.icon(q.icon, x + 12, ty + 10, 16, q.team);
            u.fit(q.t, x + 23, ty + 4, wd - 38, 10, INK, 0);
            u.icon("go", x + wd - 9, ty + 10, 10, null);
            u.hit("told" + i, x, ty - 1, wd, 22);
        }
        if (fair) {
            boolean ahead = true;
            for (int i = 1; i < n; i++) if (w.p[i].alive && w.p[0].met[i] && w.fairScore(i, f[0]) >= w.fairScore(0, f[0])) ahead = false;
            String s = Say.FAIR[f[0]] + (f[1] == w.turn ? " today" : " in " + (f[1] - w.turn)) + ": +" + f[2];
            float wd = u.wide(s, 9.5f) + 27;
            u.mat(x + 234 - wd, y + 23, wd, 17, ahead ? 0x4E8F42 : EDGE, 0xFFF6DC, 1);
            u.icon("fair", x + 234 - wd + 10, y + 31.5f, 13, null);
            u.text(s, x + 234 - wd + 18, y + 25.5f, 9.5f, INK, 0);
            u.hit("stars", x + 234 - wd, y + 23, wd, 18);
        }
    }

    static int barTop(Ui u) { return u.h - u.bottom - 41; }
    private static void bar(Table t, Ui u) {
        int x = u.x0 + 3, y = barTop(u);
        boolean me = t.mine();
        u.iconButton("menu", "gear", x, y + 4, 29, 33, 4, true);
        u.iconButton("whole", "world", x + 31, y + 4, 29, 33, 4, true);
        u.iconButton("cat", "cat", x + 62, y + 4, 29, 33, 4, me);
        u.iconButton("undo", "undo", x + 93, y + 4, 29, 33, 4, me && !t.past.isEmpty());
        if (t.lesson != null) { if (t.lesson.turns) u.wordButton("end", me ? "End turn" : "...", x + 126, y, 108, 38, 0, me); return; }
        if (!me) { u.mat(x + 126, y, 108, 38, EDGE, Look.PAPER, 1); u.icon("head_" + Say.FOLKNAME[t.w.p[t.w.now].people], x + 143, y + 19, 27, Look.TEAM[t.w.p[t.w.now].people]); u.text("Tap: faster", x + 159, y + 12, 11, SOFT, 0); return; }
        World.Unit next = t.next();
        boolean unread = t.unread(), weave = next == null && !unread && t.useful();
        if (unread || next != null || weave) {
            boolean d = u.button("next", x + 126, y, 76, 38, 0, true);
            float j = d ? 1 : 0;
            if (weave) { u.icon("thread", x + 142, y + 19 + j, 22, null); u.text("Weave", x + 155, y + 11 + j, 13, INK, 0); }
            else if (next == null) { u.icon("idea", x + 142, y + 19 + j, 23, null); u.text("Invent", x + 155, y + 11 + j, 13, INK, 0); }
            else { u.icon(Say.figure(t.w, next.kind, 0, 0), x + 144, y + 19 + j, 30, Say.team(t.w, 0)); u.text("Next", x + 162, y + 11 + j, 14, INK, 0); }
            boolean e = u.button("end", x + 205, y, 29, 38, 5, true);
            u.icon("fast", x + 219.5f, y + 13 + (e ? 1 : 0), 14, null);
            u.text("End", x + 219.5f, y + 22 + (e ? 1 : 0), 9, 0xFFFFFF, 1);
        } else {
            boolean d = u.button("end", x + 126, y, 108, 38, 3, true);
            u.text(t.w.turn >= t.w.last() ? "Last turn" : "End turn", x + 171, y + 9 + (d ? 1 : 0), 16, 0xFFFFFF, 1);
            u.icon("fast", x + 220, y + 19 + (d ? 1 : 0), 16, null);
        }
    }

    // ---- What has been touched ----------------------------------------------------------------------------------------------------------------------------------

    private static void context(Table t, Ui u) {
        if (t.phase != Table.PLAY) return;
        World w = t.w;
        int x = u.x0 + 3, end = barTop(u) - 4;
        float y;
        if (t.soldier >= 0 && w.byId(t.soldier) != null) y = soldier(t, u, w.byId(t.soldier), x, end);
        else if (t.tile >= 0 && w.townAt(t.tile) >= 0) y = town(t, u, w.townAt(t.tile), x, end);
        else if (t.tile >= 0) y = land(t, u, t.tile, x, end);
        else y = soon(t, u, x, end);
        if (t.cat != null) {
            float tall = u.tall(t.cat, 176, 12), h = Math.max(38, tall + 13);
            u.over();
            y -= h + 3;
            u.mat(x, y, 234, h, 0xE0662A, 0xFFF6DC, 1);
            u.icon((int) (t.clock * 6) % 2 == 0 && t.catFor > 6.5f ? "cattalk" : "cat", x + 23, y + h / 2, 38, null);
            u.lines(t.cat, x + 46, y + (h - tall) / 2 - 1, 180, 12, INK, 0);
        }
    }

    private static float soon(Table t, Ui u, int x, int end) {
        if (t.lesson != null || t.w.turn < 2) return end;
        ArrayList<int[]> l = t.soon();
        int n = Math.min(5, l.size());
        for (int i = 0; i < n; i++) {
            int[] s = l.get(i);
            boolean grow = t.w.plan[s[0]] == 0, d = "soon".concat("" + i).equals(u.pressed);
            float bx = x + i * 47;
            u.mat(bx, end - 21, 45, 21, grow ? 0xC97F12 : 0xC0482C, d ? 0xE0D6C0 : Look.PAPER, 1);
            u.icon(grow ? "town1" : Say.icon(t.w, s[0], t.w.plan[s[0]]), bx + 12, end - 10.5f, 17, Say.team(t.w, 0));
            u.text(s[1] <= 0 ? "now" : s[1] > 99 ? "..." : s[1] + "t", bx + 41, end - 16.5f, 10.5f, INK, 2);
            u.hit("soon" + i, bx, end - 23, 46, 25);
        }
        return n > 0 ? end - 23 : end;
    }

    private static void close(Ui u, float x, float y) { u.button("drop", x + 212, y - 3, 23, 21, 5, true); u.icon("cross", x + 223.5f, y + 7.5f, 10, null); }

    private static float soldier(Table t, Ui u, World.Unit s, int x, int end) {
        World w = t.w;
        if (s.kind == HUT) return folk(t, u, w.folkOf(s.id), x, end);
        boolean mine = s.owner == 0;
        int train = mine && t.mine() && !s.acted ? w.trainCost(s) : -1, h = (mine ? 74 : 54) + (train > 0 ? 30 : 0);
        float y = end - h;
        int[] c = Say.team(w, s.owner);
        u.mat(x, y, 234, h, c == null ? 0x7A6A74 : c[0], Look.PAPER, 2);
        u.icon(Say.figure(w, s.kind, s.owner, s.id), x + 25, y + 25, 38, c == null ? Look.PLAIN : c);
        String n = s.kind == BEAST ? Say.BEAST_NAME[w.p[s.owner].people] : (s.braided() ? "Veteran " : "") + (s.braided() ? Say.SOLDIER[s.kind].toLowerCase() : Say.SOLDIER[s.kind]);
        u.fit(n, x + 48, y + 6, 70, 13, INK, 0);
        if (HIT[s.kind] > 0 || s.kind == FOUNDER) {
            float a = x + 128;
            u.icon("heart", a, y + 14, 12, null); u.text(s.hearts + (s.hearts < s.most() ? "/" + s.most() : ""), a + 8, y + 8, 11, INK, 0);
            if (HIT[s.kind] > 0) { u.icon("sword", a + 50, y + 14, 12, null); u.text("" + w.hit(s, s.at), a + 58, y + 8, 11, INK, 0); }
            if (mine && true) { u.icon("go", a + 70, y + 14, 0.1f, null); u.text(w.steps(s) + " steps", a + 100, y + 9, 9, SOFT, 2); }
        }
        String does = s.kind == BEAST ? "It " + Say.BEAST_DOES[w.p[s.owner].people] : Say.SOLDIER_DOES[s.kind];
        if (s.kind == BEAST && w.p[s.owner].people == PEACOCK) does = "Nobody dares to hit back";
        u.fit(does, x + 48, y + 23, 178, 10.5f, SOFT, 0);
        if (!mine) { if (c != null) u.text(t.people(s.owner) + (w.war(0, s.owner) ? ": at war with you" : ""), x + 48, y + 35, 9, w.war(0, s.owner) ? RED : SOFT, 0); else if (s.kind == NEST) u.text("Next moth in " + (w.hatch(s) + 1), x + 48, y + 35, 9, RED, 0); return y; }
        if (!t.mine()) return y;
        float by = y + 42, bx = x + 48;
        int at = s.at;
        boolean works = w.townAt(at) >= 0 && w.owner(at) == 0 || !t.choices(at).isEmpty();
        if (s.kind == FOUNDER) {
            boolean may = w.mayFound(0, at) && !s.acted;
            u.wordButton("found", may ? "Found town" : "Not here", bx, by, 80, 26, 0, may);
            if (!may) u.lines(w.owner(at) >= 0 ? "Go to one of the marked places" : w.wet(at) || w.land[at] == HILL ? "Needs open land or woods" : "Too close: go to a marked place", bx + 86, by + 1, 90, 9.5f, SOFT, 0);
            else if (w.item[at] == SPRING) u.lines("A spring: the town begins with size 2", bx + 86, by + 1, 90, 9.5f, GREEN, 0);
            return y;
        }
        if (train > 0) {
            boolean d = u.button("train", x + 48, by + 30, 180, 26, 2, p(w).threads >= train);
            u.icon(Say.figure(w, BETTER[s.kind], 0, 0), x + 64, by + 43 + (d ? 1 : 0), 22, c);
            u.fit("Train: " + Say.SOLDIER[BETTER[s.kind]], x + 80, by + 36 + (d ? 1 : 0), 96, 12, 0xFFFFFF, 0); u.text("" + train, x + 210, by + 36 + (d ? 1 : 0), 12, 0xFFFFFF, 2); u.icon("thread", x + 218, by + 43 + (d ? 1 : 0), 11, null);
        }
        u.wordButton("rest", s.duty == 1 ? "Resting" : w.townAt(at) >= 0 ? "Guard" : "Rest", bx, by, 52, 26, s.duty == 1 ? 3 : 4, true);
        u.wordButton("roam", "Look around", bx + 55, by, 74, 26, s.duty == 2 ? 3 : 4, !s.moved);
        if (works) u.wordButton("land", w.townAt(at) >= 0 ? "Town" : "Land", bx + 132, by, 48, 26, 4, true);
        else u.wordButton("wait", "Later", bx + 132, by, 48, 26, 4, t.next() != null);
        return y;
    }

    private static World.Player p(World w) { return w.p[0]; }
    private static float folk(Table t, Ui u, World.Folk f, int x, int end) {
        World w = t.w;
        if (f == null) return end;
        int h = 66;
        float y = end - h;
        u.mat(x, y, 234, h, 0x5F8C4A, Look.PAPER, 2);
        u.icon("head_folk", x + 24, y + 26, 34, null);
        u.text(Say.FOLK[f.name % Say.FOLK.length] + "'s folk", x + 48, y + 6, 13, INK, 0);
        String brings = "Friends bring 1 star and " + Say.FOLK_BRINGS[f.brings] + " a turn";
        if (f.friend >= 0) { u.text(f.friend == 0 ? "They are your friends." : "Friends of the " + Say.PEOPLE[w.p[f.friend].people], x + 48, y + 24, 11, f.friend == 0 ? GREEN : RED, 0); u.text(brings, x + 48, y + 41, 9.5f, SOFT, 0); return y; }
        boolean give = f.wish == WISH_GIFT;
        u.icon(Say.wishIcon(f), x + 57, y + 31, 17, f.wish == WISH_BOOK ? Say.learnTeam(f.arg) : null);
        u.text("They wish for:", x + 146, y + 8, 9.5f, SOFT, 0);
        u.fit(Say.wish(w, f), x + 69, y + 25, give ? 108 : 158, 11, INK, 0);
        u.text(brings, x + 48, y + 45, 9.5f, GREEN, 0);
        if (give) u.wordButton("givefolk", "Give", x + 184, y + 21, 44, 24, 0, t.mine() && w.p[0].threads >= w.folkGift(0));
        return y;
    }

    /** What a thing brings each turn, as numbers with pictures; returns how wide it is. */
    private static float gains(Ui u, int[] g, float x, float y, float size) {
        float a = x;
        for (int j = 0; j < 4; j++) if (g[j] > 0) { String s = "+" + g[j]; u.text(s, a, y, size, INK, 0); a += u.wide(s, size) + size * 0.55f; u.icon(new String[]{"food", "thread", "idea", "star"}[j], a, y + size * 0.62f, size * 1.05f, null); a += size * 0.95f; }
        return a - x;
    }

    /** The things that can be woven, as pictures with their price, and the chosen one explained. Returns the upper edge. */
    private static float weave(Table t, Ui u, ArrayList<Integer> l, int at, int x, int end, float headroom, int edge) {
        World w = t.w;
        int per = 7, rows = (l.size() + per - 1) / per;
        boolean one = t.kind >= 0 && l.contains(t.kind);
        float h = headroom + rows * 37 + (one ? 56 : 6), y = end - h, a = y + headroom;
        u.mat(x, y, 234, h, edge, Look.PAPER, 2);
        for (int i = 0; i < l.size(); i++) {
            int k = l.get(i);
            float bx = x + 6 + i % per * 32, by = a + i / per * 37;
            boolean d = u.button("kind" + k, bx, by, 31, 35, k == t.kind ? 0 : 4, true);
            u.icon(Say.icon(w, at, k), bx + 15.5f, by + 13 + (d ? 1 : 0), 23, Say.team(w, 0));
            int c = w.cost(0, at, k) - (w.plan[at] == k ? w.done[at] : 0);
            boolean can = c <= w.p[0].threads;
            u.text("" + c, bx + 18, by + (c > 99 ? 24 : 23) + (d ? 1 : 0), c > 99 ? 7.5f : 9, can ? INK : 0xA04A3A, 2);
            u.icon("thread", bx + 22, by + 29 + (d ? 1 : 0), 8, null);
        }
        if (!one) return y;
        a += rows * 37 + 3;
        int k = t.kind, cost = w.cost(0, at, k), done = w.plan[at] == k ? w.done[at] : 0, have = w.p[0].threads;
        u.fit(Say.name(w, at, k), x + 9, a, 88, 12.5f, INK, 0);
        int[] g = Say.gain(w, at, k);
        boolean spots = t.spots.length > 0;
        String does = Say.does(w, at, k);
        if (k >= UNIT) { int s = k - UNIT; float q = x + 104; u.icon("heart", q, a + 8, 10, null); u.text("" + HEARTS[s], q + 7, a + 2, 10, INK, 0); if (HIT[s] > 0) { u.icon("sword", q + 27, a + 8, 10, null); u.text("" + HIT[s], q + 34, a + 2, 10, INK, 0); } }
        else if (!spots && k != ROAD) gains(u, g, x + 100, a + 1, 11);
        if (k == RICH && !spots && !w.rich[at] && g[1] > 0 && g[0] + g[2] == 0) does = "Threads every turn. It has paid for itself in " + (cost + g[1] - 1) / g[1] + " turns";
        if (k >= UNIT && k != UNIT + FOUNDER && k != UNIT + SCOUT && w.army(0) >= 3) does += ". Takes 1 thread a turn";
        if (does.length() > 0) u.lines(does, x + 9, a + 16, 146, 9.5f, SOFT, 0);
        else if (!spots) u.text(g[0] > 0 ? "Food every turn: the town grows" : g[1] > 0 ? "Threads every turn" : g[2] > 0 ? "Ideas every turn" : "", x + 9, a + 17, 9.5f, SOFT, 0);
        if (spots) { u.mat(x + 158, a + 2, 70, 32, 0xF6B828, 0xFFE9A8, 1); u.lines("Now tap a place", x + 193, a + 6, 58, 10.5f, INK, 1); return y; }
        int left = cost - done;
        boolean d = u.button("weave", x + 158, a + 1, 70, 34, 0, have > 0);
        u.text("Weave", x + 193, a + 4 + (d ? 1 : 0), 14, INK, 1);
        int turns = have >= left ? 0 : (left - have + Math.max(1, w.p[0].income) - 1) / Math.max(1, w.p[0].income);
        u.fit(have >= left ? "pay " + left : "pay " + have + " now, " + (left - have) + " later", x + 193, a + 20 + (d ? 1 : 0), 66, 9, INK, 1);
        if (turns > 0) u.text("ready in " + (turns > 99 ? "..." : turns + (turns == 1 ? " turn" : " turns")), x + 193, a + 36.5f, 8, SOFT, 1);
        return y;
    }

    private static int c0(int cost, World w) { return cost <= w.p[0].threads ? 0xF6B828 : EDGE; }
    private static float town(Table t, Ui u, int k, int x, int end) {
        World w = t.w;
        World.Town q = w.towns.get(k);
        int[] c = Say.team(w, q.owner);
        if (q.owner != 0) {
            float y = end - 42;
            u.mat(x, y, 234, 42, c[0], Look.PAPER, 2);
            u.icon("town" + Math.min(5, (q.size - 1) / 2), x + 24, y + 21, 32, c);
            u.text(t.town(k) + ", size " + q.size, x + 46, y + 7, 13, INK, 0);
            u.fit("The " + Say.PEOPLE[w.p[q.owner].people] + (q.wall || q.size > 1 ? ". Its stones hit for " + w.stone(q) : "") + ". Takes " + w.rounds(q) + " turns to win", x + 46, y + 23, 178, 10, SOFT, 0);
            close(u, x, y);
            return y;
        }
        ArrayList<Integer> l = t.choices(q.at);
        float y = weave(t, u, l, q.at, x, end, 46, c[0]);
        u.text(t.town(k), x + 9, y + 6, 13.5f, INK, 0);
        String what = (q.size >= CITY ? "city, " : "") + "size " + q.size + (q.craft == C_TRADE ? ", trade" : q.craft == C_LEARN ? ", learning" : q.craft == C_ARMS ? ", arms" : "");
        u.fit(what, x + 15 + u.wide(t.town(k), 13.5f), y + 10, 122 - u.wide(t.town(k), 13.5f), 9.5f, SOFT, 0);
        gains(u, new int[]{0, q.gThreads, q.gIdeas, 0}, x + 142, y + 7, 11);
        int need = w.need(q);
        u.icon("food", x + 15, y + 32, 13, null);
        if (q.size < MOST) { u.bar(x + 28, y + 32, 88, 5, q.food / (float) need, q.gFood / (float) need, 0xF08A2E, 0xFFC878); u.text("+" + q.gFood + ": grows in " + w.turnsTo(q) + (w.turnsTo(q) == 1 ? " turn" : " turns"), x + 124, y + 26, 10, INK, 0); }
        else u.text("As large as a town can be", x + 28, y + 26, 10, INK, 0);
        if (q.works >= q.hands()) u.text("Room for " + q.hands() + " works, all used", x + 226, y + 37, 8, SOFT, 2);
        else u.text("Room for " + (q.hands() - q.works) + (q.hands() - q.works == 1 ? " more work" : " more works"), x + 226, y + 37, 8, GREEN, 2);
        ArrayList<Integer> way = t.mine() && !q.joined && t.lesson == null ? w.way(0, k) : new ArrayList<Integer>();
        if (!way.isEmpty()) {
            int price = way.size() * WORK_COST[ROAD];
            y -= 31;
            u.mat(x, y, 234, 29, c0(price, w), Look.PAPER, 2);
            u.icon("road", x + 16, y + 14.5f, 21, null);
            u.text("Join it to your first town", x + 30, y + 3, 11, INK, 0);
            u.text("+" + (1 + (w.p[0].way[W_ROAD] ? 2 : 0) + (w.p[0].dye[YELLOW] ? 1 : 0)) + " thread a turn, and walk twice as far", x + 30, y + 16, 8.5f, SOFT, 0);
            boolean d = u.button("join", x + 180, y + 3, 50, 22, 0, w.p[0].threads >= WORK_COST[ROAD]);
            u.text("" + price, x + 200, y + 7 + (d ? 1 : 0), 11.5f, INK, 1); u.icon("thread", x + 217, y + 14 + (d ? 1 : 0), 11, null);
        }
        close(u, x, way.isEmpty() ? y : y + 31);
        return y;
    }

    private static float land(Table t, Ui u, int i, int x, int end) {
        World w = t.w;
        ArrayList<Integer> l = t.choices(i);
        int o = w.owner(i), item = w.item[i], work = w.work[i], miss = t.missing(i);
        String name = work >= WONDER ? Say.WONDER_NAME[work - WONDER] : work > 0 ? Say.name(w, i, work) : item >= DYE ? Say.DYE_NAME[item - DYE] + " dye plant" : item > 0 ? Say.ITEM[item] : Say.LAND[w.land[i]];
        String line = work >= WONDER ? Say.WONDER_DOES[work - WONDER] : work > 0 ? "" : item >= DYE ? "Dye works here: " + Say.DYE_DOES[item - DYE] : item == SPRING ? "A town founded here begins with size 2"
            : item >= BALE && item <= MAP ? "Send somebody to fetch it" : item > 0 && miss >= 0 ? "To use it, invent " + Say.LEARN[miss].toLowerCase() : w.land[i] == FOREST ? "Whoever stands here is hit 1 less" : w.land[i] == HILL ? w.p[0].knows(STONEWORK) ? "Whoever stands here is hit 1 less" : "Invent stonework to climb it" : w.land[i] == WATER ? w.p[0].knows(FISHING) ? "Your people can cross it" : "Invent fishing to cross it" : w.land[i] == DEEP ? "Only for those who know the compass" : o < 0 ? "Nobody's land. A founder could settle" : o == 0 ? "" : "Land of the " + Say.PEOPLE[w.p[o].people];
        if (o == 0 && l.isEmpty() && work == 0 && w.of[i] >= 0) { World.Town q = w.towns.get(w.of[i]); if (q.works >= q.hands() && miss < 0) line = t.town(w.of[i]) + " needs to grow for one more work"; }
        boolean pics = !l.isEmpty();
        float head = line.length() > 0 || work > 0 ? 36 : 24, y;
        if (pics) y = weave(t, u, l, i, x, end, head, o >= 0 ? Say.team(w, o)[0] : 0x7A9A62);
        else { y = end - 42; u.mat(x, y, 234, 42, o >= 0 ? Say.team(w, o)[0] : 0x7A9A62, Look.PAPER, 2); }
        u.text(name, x + 9, y + 6, 13, INK, 0);
        if (work > 0 && work < WORKS && o >= 0) { int[] b = w.brings(o, i, work); float g = gains(u, new int[]{b[0], b[1], b[2], work == GARDEN ? 2 : work == THEATRE ? 3 : work == MONUMENT ? 4 : 0}, x + 9, y + 22, 11); if (g > 0 && work != GARDEN && work != MONUMENT) u.text("a turn", x + 13 + g, y + 23, 9.5f, SOFT, 0); }
        else if (line.length() > 0) u.fit(line, x + 9, y + 22, miss >= 0 ? 150 : 214, 10.5f, SOFT, 0);
        if (miss >= 0 && !pics) u.wordButton("learnit", "Book", x + 164, y + 9, 44, 24, 2, true);
        if (w.plan[i] != 0 && w.planOwner(i) == 0 && t.mine() && pics) u.wordButton("unpick", "Undo it", x + 152, y + 4, 52, 19, 4, true);
        close(u, x, y);
        return y;
    }

    // ---- Pages ----------------------------------------------------------------------------------------------------------------------------------------------------------

    private static float page(Ui u, String title, String icon, int[] team, float ph, int edge) {
        float y = Math.max(u.top + 4, (u.h - ph) / 2 - 6);
        u.mat(u.x0 + 3, y, 234, ph, edge, Look.PAPER, 3);
        if (icon != null) u.icon(icon, u.x0 + 25, y + 21, 25, team);
        u.text(title, u.x0 + (icon != null ? 43 : 16), y + 11, 16, INK, 0);
        return y;
    }
    private static void closeButton(Ui u, float y) { u.button("close", u.x0 + 206, y + 6, 27, 25, 5, true); u.icon("cross", u.x0 + 219.5f, y + 18.5f, 12, null); }

    /** In the first worlds: three inventions that suit the land, large and in words, before the whole book. */
    private static void three(Table t, Ui u) {
        World w = t.w;
        int[] l = t.three();
        float y = page(u, "What next?", "book", null, 82 + l.length * 62, 0x1F4F92);
        closeButton(u, y);
        for (int i = 0; i < l.length; i++) {
            int k = l[i], uses = w.uses(0, k) / 4, n = w.turnsTo(0, k);
            float by = y + 42 + i * 62;
            boolean d = u.button("take" + k, u.x0 + 11, by, 218, 57, i == 0 ? 0 : 4, true);
            float j = d ? 1 : 0;
            u.icon(Say.LEARN_ICON[k], u.x0 + 36, by + 28 + j, 38, Say.learnTeam(k));
            u.text(Say.LEARN[k], u.x0 + 61, by + 5 + j, 14, INK, 0);
            u.text(n + (n == 1 ? " turn" : " turns"), u.x0 + 222, by + 8 + j, 10, SOFT, 2);
            u.lines(Say.LEARN_DOES[k], u.x0 + 61, by + 22 + j, 162, 9.5f, SOFT, 0);
            if (uses > 0 && u.tall(Say.LEARN_DOES[k], 162, 9.5f) < 14) u.text("Good for " + uses + (uses == 1 ? " place" : " places") + " in your land", u.x0 + 61, by + 38 + j, 9.5f, GREEN, 0);
        }
        u.wordButton("all", "See all 36 inventions", u.x0 + 45, y + 45 + l.length * 62, 150, 25, 4, true);
    }

    private static void book(Table t, Ui u) {
        World w = t.w;
        World.Player p = w.p[0];
        float row = Math.min(47, (u.h - u.top - u.bottom - 158) / 6f), y = page(u, "Inventions", "book", null, 38 + 6 * row + 96, 0x1F4F92);
        closeButton(u, y);
        int next = p.age() < 3 ? AGE[p.age() + 1] - p.inventions() : 0;
        if (next > 0) u.text(next + " to a new age", u.x0 + 202, y + 7, 9.5f, SOFT, 2);
        u.text(p.lines() + " of " + w.lines(0) + " lines", u.x0 + 202, y + 20, 9.5f, p.lines() >= w.lines(0) ? RED : SOFT, 2);
        float a = y + 37;
        for (int l = 0; l < 6; l++) {
            float ry = a + l * row;
            // The cord that joins an invention with the one after it.
            for (int k = 0; k < 5; k++) { boolean on = p.knows(l * 6 + k); u.line(u.x0 + 27 + k * 36.8f, ry + row / 2 - 1, u.x0 + 27 + (k + 1) * 36.8f, ry + row / 2 - 1, 5, on ? 0x2A6FD0 : 0xC9BB9E, on ? 0x9CCBFF : 0xC9BB9E); }
        }
        u.over();
        for (int l = 0; l < 6; l++) for (int k = 0; k < 6; k++) {
            int n = l * 6 + k;
            float bx = u.x0 + 11 + k * 36.8f, by = a + l * row;
            boolean has = p.knows(n), may = w.mayLearn(0, n);
            u.mat(bx, by, 34, row - 4, n == t.pattern ? 0xF6B828 : has ? 0x37702F : may ? 0x1F4F92 : 0xA89A84, n == t.pattern ? 0xFFE9A8 : has ? 0xCDE6B4 : may ? 0xFFF7E4 : 0xDDD2BE, n == t.pattern ? 2 : 1);
            u.hit("p:" + n, bx - 1, by - 2, 37, row);
            u.icon(Say.LEARN_ICON[n], bx + 17, by + (row - 13) / 2, row - 19, Say.learnTeam(n), has || may ? 0 : 0.45f);
            u.fit(Say.LEARN[n], bx + 17, by + row - 16, 29, 7.5f, has || may ? INK : 0x85786A, 1);
            if (p.study == n) u.icon("idea", bx + 29, by + 5, 11, null);
            else if (has) u.icon("tick", bx + 29, by + 6, 0.1f, null);
        }
        a += 6 * row + 1;
        int k = t.pattern;
        if (k < 0) { u.text("Everything is invented.", u.x0 + 120, a + 20, 12, INK, 1); return; }
        u.text(Say.LEARN[k], u.x0 + 14, a, 14.5f, INK, 0);
        u.lines(Say.learnDoes(k), u.x0 + 14, a + 19, 150, 10.5f, SOFT, 0);
        int uses = w.uses(0, k);
        if (tier(k) == 3 && !p.knows(k) && !w.closed(0, k)) u.fit("Only " + w.lines(0) + " lines go on past here. This: your " + new String[]{"1st", "2nd", "3rd", "4th"}[Math.min(3, p.lines())], u.x0 + 14, a + 74, 212, 9.5f, 0x9A4A10, 0);
        if (uses > 0 && !p.knows(k)) u.text("Your land has " + uses / 4 + (uses == 4 ? " place" : " places") + " for it now", u.x0 + 14, a + 58, 9.5f, GREEN, 0);
        else for (int i = 0; i < w.wonders.length; i++) if (WONDER_NEEDS[w.wonders[i]] == k && w.wonderBy[i] < 0) { u.icon("wonder" + w.wonders[i], u.x0 + 21, a + 64, 14, null); u.fit("Opens a wonder: " + Say.WONDER_NAME[w.wonders[i]], u.x0 + 31, a + 58, 134, 9.5f, GREEN, 0); break; }
        if (w.closed(0, k)) { u.icon("cross", u.x0 + 201, a + 14, 15, null); u.lines("Your " + w.lines(0) + " lines are chosen", u.x0 + 200, a + 26, 60, 10, RED, 1); return; }
        if (p.study == k && t.mine() && p.learn[k] + p.loose < w.learnCost(0, k)) {
            int c = w.rushCost(0);
            boolean d = u.button("rush", u.x0 + 166, a + 2, 66, 36, 0, p.threads >= c);
            u.text("Finish now", u.x0 + 199, a + 6 + (d ? 1 : 0), 10.5f, INK, 1); u.text(c + "", u.x0 + 195, a + 19 + (d ? 1 : 0), 11, p.threads >= c ? INK : 0x6E6258, 1); u.icon("thread", u.x0 + 211, a + 26 + (d ? 1 : 0), 10, null);
            u.text("or in " + w.turnsTo(0, k) + (w.turnsTo(0, k) == 1 ? " turn" : " turns"), u.x0 + 199, a + 43, 10, INK, 1);
            return;
        }
        if (p.knows(k)) { u.icon("tick", u.x0 + 201, a + 14, 24, null); u.mat(u.x0 + 172, a + 30, 58, 18, 0x37702F, 0xCDE6B4, 1); u.text("Known", u.x0 + 201, a + 33, 10.5f, INK, 1); }
        else if (w.mayLearn(0, k)) {
            boolean on = p.study == k;
            u.wordButton("study", on ? "Working" : "Invent", u.x0 + 170, a + 6, 60, 30, on ? 3 : 0, t.mine() && !on);
            u.text(w.turnsTo(0, k) + (w.turnsTo(0, k) == 1 ? " turn" : " turns"), u.x0 + 200, a + 40, 11, INK, 1);
        } else u.lines("First: " + Say.LEARN[before(k)], u.x0 + 200, a + 8, 58, 10, RED, 1);
    }

    private static void gift(Table t, Ui u) {
        World w = t.w;
        if (w.p[0].gifts.isEmpty()) return;
        int[] g = w.p[0].gifts.get(0);
        int[] l = w.gifts(0, g[1]);
        World.Town q = w.towns.get(g[0]);
        int n = l.length;
        float h = 40 + n * 41, y = u.h - u.bottom - h - 46;
        u.mat(u.x0 + 3, y, 234, h, 0xC97F12, Look.PAPER, 2);
        u.icon("town" + Math.min(5, (g[1] - 1) / 2), u.x0 + 24, y + 20, 27, Say.team(w, 0));
        u.text(g[1] == 1 ? "Your people set out!" : t.town(g[0]) + " grows to size " + g[1] + "!", u.x0 + 42, y + 6, 14, INK, 0);
        u.text(g[1] == 1 ? "What do they take along?" : "Choose one:", u.x0 + 42, y + 23, 9.5f, SOFT, 0);
        for (int i = 0; i < n; i++) {
            int k = l[i];
            float by = y + 37 + i * 41;
            boolean d = u.button("gift" + k, u.x0 + 11, by, 218, 38, 4, true);
            float j = d ? 1 : 0;
            String icon = k == G_SPEAR ? Say.figure(w, SPEAR, 0, 0) : k == G_GUARD ? Say.figure(w, SHIELD, 0, 0) : k == G_FOUNDER ? Say.figure(w, FOUNDER, 0, 0) : k == G_BEAST ? Say.figure(w, BEAST, 0, 0) : Say.GIFT_ICON[k];
            u.icon(icon, u.x0 + 33, by + 19 + j, 31, Say.team(w, 0));
            String name = k == G_BEAST ? Say.BEAST_NAME[w.p[0].people] : k == G_THREADS ? World.threadGift(g[1]) + " threads" : k == G_IDEAS ? 5 + 5 * g[1] + " ideas" : Say.GIFT[k];
            String does = k == G_BEAST ? "A giant on your side. " + Say.BEAST_SHORT[w.p[0].people] : k == G_THREADS ? "At once" : k == G_IDEAS ? "At once, for your next invention" : Say.GIFT_DOES[k];
            u.text(name, u.x0 + 54, by + 4 + j, 13, INK, 0);
            u.fit(does, u.x0 + 54, by + 21 + j, 168, 10, SOFT, 0);
        }
    }

    private static void way(Table t, Ui u) {
        World w = t.w;
        if (w.p[0].ages.isEmpty()) return;
        int age = w.p[0].ages.get(0);
        float y = page(u, "A new age!", "star", null, 232, 0xC97F12);
        u.fit("Your people enter " + Say.AGE[age] + ".", u.x0 + 16, y + 36, 208, 12, SOFT, 0);
        u.text("Which way do they go? It lasts for ever.", u.x0 + 16, y + 51, 11, INK, 0);
        for (int i = 0; i < 3; i++) {
            int k = (age - 1) * 3 + i;
            float by = y + 70 + i * 52;
            boolean d = u.button("way" + i, u.x0 + 11, by, 218, 48, 4, true);
            u.icon(Say.WAY_ICON[k], u.x0 + 36, by + 24 + (d ? 1 : 0), 34, Say.team(w, 0));
            u.text(Say.WAY[k], u.x0 + 60, by + 5 + (d ? 1 : 0), 14, INK, 0);
            u.lines(Say.WAY_DOES[k], u.x0 + 60, by + 21 + (d ? 1 : 0), 162, 10, SOFT, 0);
        }
    }

    private static void offer(Table t, Ui u) {
        World w = t.w;
        if (w.p[0].offers.isEmpty()) return;
        int[] o = w.p[0].offers.get(0);
        int[] c = Say.team(w, o[0]);
        String s = Say.offer(w, o);
        float y = page(u, "The " + Say.PEOPLE[w.p[o[0]].people] + " ask", null, null, 160, c[0]);
        u.icon("head_" + Say.FOLKNAME[w.p[o[0]].people], u.x0 + 46, y + 74, 62, c);
        u.lines(s, u.x0 + 88, y + 42, 138, 13, INK, 0);
        if (o[1] == O_SWAP) { u.icon("hank" + o[2], u.x0 + 110, y + 104, 24, null); u.text("to you: " + Say.DYE_DOES[o[2]], u.x0 + 16, y + 121, 0.1f, SOFT, 0); u.icon("deal", u.x0 + 142, y + 104, 20, null); u.icon("hank" + o[3], u.x0 + 174, y + 104, 24, null); }
        if (o[1] == O_SWAP) u.fit("You get: " + Say.DYE_DOES[o[2]], u.x0 + 120, y + 118, 214, 9, GREEN, 1);
        float by = y + 129;
        u.wordButton("yes", o[1] == O_DEMAND ? "Pay" : "Yes!", u.x0 + 14, by, 102, 26, 0, true);
        u.wordButton("no", "No", u.x0 + 124, by, 102, 26, 4, true);
    }

    private static void rival(Table t, Ui u) {
        World w = t.w;
        int o = t.who;
        World.Player q = w.p[o], p = w.p[0];
        int[] c = Say.team(w, o);
        float y = page(u, "The " + Say.PEOPLE[q.people], "head_" + Say.FOLKNAME[q.people], c, 282, c[0]);
        closeButton(u, y);
        boolean war = w.war(0, o);
        int m = war ? 0 : q.mood[0] + 3;
        u.text(p.ally[o] ? "Allies" : Say.MOOD[m], u.x0 + 16, y + 38, 14, m <= 1 ? RED : m >= 4 ? GREEN : INK, 0);
        if (q.why[0] > 0) u.fit(Say.WHY[q.why[0]], u.x0 + 226, y + 41, 118, 10, SOFT, 2);
        // The mood as beads on a string, from war to best friends.
        u.line(u.x0 + 18, y + 63, u.x0 + 222, y + 63, 3.5f, 0xA8906C, 0xC9BB9E);
        for (int i = 0; i < 7; i++) u.bead(u.x0 + 24 + i * 32, y + 63, i == m ? 7.5f : 3.6f, i == m ? m <= 1 ? 0xD93A2A : m >= 4 ? 0x4E9F42 : 0xF6B828 : 0xD8C8A6);
        float a = y + 76;
        u.text(w.count(o) + (w.count(o) == 1 ? " town, " : " towns, ") + q.inventions() + " inventions, " + w.army(o) + (w.army(o) == 1 ? " soldier" : " soldiers"), u.x0 + 16, a, 11, INK, 0);
        u.fit(Say.PEOPLE_DOES[q.people], u.x0 + 16, a + 15, 208, 10, SOFT, 0);
        u.text("Dyes:", u.x0 + 16, a + 31, 10.5f, INK, 0);
        for (int i = 0, n = 0; i < DYES; i++) if (q.dye[i]) { u.icon("hank" + i, u.x0 + 56 + n++ * 18, a + 37, 15, null); }
        if (q.dyes() == 0) u.text("none yet", u.x0 + 48, a + 31, 10.5f, SOFT, 0);
        a += 50;
        boolean me = t.mine();
        int n = w.present(0);
        entry(u, "give", "gift", "Present: " + n + " threads", p.gave[o] ? "Given this turn" : war && w.rules(FEUD) ? "They won't take it" : war ? "They will want peace 4 turns sooner" : "They like you better", a, me && !p.gave[o] && p.threads >= n && !(war && w.rules(FEUD)), 0);
        int[] d = t.deal(war ? O_PEACE : O_SWAP);
        if (war) entry(u, "ask" + O_PEACE, "peace", "Make peace", t.would(d) ? "They would agree" : "Not yet: a present helps", a + 34, me && t.would(d), 0);
        else entry(u, "ask" + O_SWAP, d == null ? "hank5" : "hank" + d[2], "Swap dyes", d == null ? w.lends(0, o) < 0 ? "You have no dye they lack" : "They have no dye you lack" : !t.would(d) ? "They don't want to now" : "Both get: " + Say.DYE_NAME[d[2]].toLowerCase() + " for " + Say.DYE_NAME[d[1]].toLowerCase(), a + 34, me && t.would(d), 0);
        int[] al = t.deal(O_ALLY), jo = t.deal(O_JOIN);
        if (p.ally[o] && jo != null) entry(u, "ask" + O_JOIN, "sword", "Fight the " + Say.PEOPLE[w.p[jo[1]].people] + ": " + jo[2], t.would(jo) ? "They would join you" : "They don't want to now", a + 68, me && t.would(jo) && p.threads >= jo[2], 0);
        else entry(u, "ask" + O_ALLY, "deal", p.ally[o] ? "You are allies" : "Become allies", p.ally[o] ? "You see what they see" : al == null ? "For friends only" : !w.mayAlly(0, o) ? "Invent envoys first" : t.would(al) ? "Share what you both see" : "They don't want to now", a + 68, me && t.would(al), 0);
        if (!war && !w.rules(PEACE)) entry(u, "war", "sword", "Go to war", "Their friends will be angry", a + 102, me, 1);
    }
    private static void entry(Ui u, String id, String icon, String name, String line, float y, boolean live, int colour) {
        boolean d = u.button(id, u.x0 + 11, y, 218, 31, colour == 1 ? 1 : 4, live);
        float j = d ? 1 : 0;
        u.icon(icon, u.x0 + 29, y + 15.5f + j, 22, null, live ? 0 : 0.5f);
        u.text(name, u.x0 + 46, y + 2.5f + j, 11.5f, colour == 1 && live ? 0xFFFFFF : live ? INK : 0x6E6258, 0);
        u.fit(line, u.x0 + 46, y + 16.5f + j, 178, 9.5f, colour == 1 && live ? 0xFFE0D8 : live ? GREEN : 0x7A6E64, 0);
    }

    private static void stars(Table t, Ui u) {
        World w = t.w;
        int n = w.players;
        float y = page(u, w.goal < 900 ? "First to " + w.goal + " stars" : "Most stars win", "star", null, 344, 0xC97F12);
        closeButton(u, y);
        float a = y + 38, col = 128f / n;
        for (int i = 0; i < n; i++) if (i == 0 || w.p[0].met[i]) u.icon("head_" + Say.FOLKNAME[w.p[i].people], u.x0 + 102 + col * (i + 0.5f), a + 6, Math.min(20, col - 2), Say.team(w, i)); else u.text("?", u.x0 + 102 + col * (i + 0.5f), a, 12, SOFT, 1);
        a += 19;
        int[][] s = new int[n][];
        for (int i = 0; i < n; i++) s[i] = w.sources(i);
        for (int k = 0; k < World.SOURCES; k++) {
            u.icon(Say.SOURCE_ICON[k], u.x0 + 20, a + 7, 14, Say.team(w, 0));
            u.fit(Say.SOURCE[k], u.x0 + 30, a, 70, 11, INK, 0);
            int most = 0;
            for (int i = 0; i < n; i++) if (i == 0 || w.p[0].met[i]) most = Math.max(most, s[i][k]);
            for (int i = 0; i < n; i++) if (i == 0 || w.p[0].met[i]) u.text("" + s[i][k], u.x0 + 102 + col * (i + 0.5f), a, 11, s[i][k] == most && most > 0 ? RED : INK, 1);
            a += 15.5f;
        }
        u.line(u.x0 + 14, a + 1, u.x0 + 226, a + 1, 2, 0xC9A46A, 0xE8CF9C);
        u.text("All stars", u.x0 + 14, a + 5, 12.5f, INK, 0);
        for (int i = 0; i < n; i++) u.text(i == 0 || w.p[0].met[i] ? "" + w.p[i].stars : "?", u.x0 + 102 + col * (i + 0.5f), a + 5, n > 5 ? 10 : 12.5f, INK, 1);
        a += 25;
        u.fit("Honours: 2 stars each. To take one, do better than its holder", u.x0 + 14, a, 212, 9.5f, SOFT, 0);
        a += 14;
        for (int k = 0; k < HONOURS; k++) {
            int h = w.honour[k], mine = w.honourCount(0, k);
            u.icon(Say.HONOUR_ICON[k], u.x0 + 21, a + 7, 14, null);
            u.text(Say.HONOUR[k], u.x0 + 32, a, 10.5f, INK, 0);
            u.text("you " + mine + (k == H_EYE ? "%" : ""), u.x0 + 172, a, 10, h == 0 ? GREEN : SOFT, 2);
            if (h >= 0 && (h == 0 || w.p[0].met[h])) { u.icon("head_" + Say.FOLKNAME[w.p[h].people], u.x0 + 187, a + 6, 15, Say.team(w, h)); u.text("" + w.honourCount(h, k) + (k == H_EYE ? "%" : ""), u.x0 + 226, a, 10, INK, 2); }
            else u.text(h < 0 ? "from " + w.honourLeast(k) + (k == H_EYE ? "%" : "") : "?", u.x0 + 226, a, 10, SOFT, 2);
            a += 15;
        }
        int[] f = w.fair();
        a += 4;
        if (f != null) {
            u.mat(u.x0 + 11, a, 218, 30, 0x37702F, 0xFFF6DC, 1);
            u.icon("fair", u.x0 + 26, a + 15, 20, null);
            u.fit(Say.FAIR[f[0]] + (f[1] == w.turn ? " when this turn ends: +" : " in " + (f[1] - w.turn) + (f[1] - w.turn == 1 ? " turn: +" : " turns: +")) + f[2], u.x0 + 41, a + 3, 182, 11, INK, 0);
            u.fit("For " + Say.FAIR_HOW[f[0]] + ". You: " + w.fairScore(0, f[0]), u.x0 + 41, a + 16.5f, 182, 9.5f, SOFT, 0);
        }
        a += 34;
        if (w.mayClaim(0) && t.mine()) { u.wordButton("wonders", "Wonders", u.x0 + 11, a, 74, 26, 2, true); u.wordButton("claim", "You lead: end it next turn", u.x0 + 89, a, 140, 26, 0, true); }
        else u.wordButton("wonders", "Wonders of this world", u.x0 + 40, a, 160, 26, 2, true);
    }

    private static final String[] PURSE = {"Towns", "Works", "Joined towns", "Friends and trade", "Everything else", "Soldiers"}, PURSE_HOW = {"cities bring a quarter more", "markets, spinning houses, quarries", "roads from your first town", "folk, and roads to friendly peoples", "2 for everybody, and the World Loom", "3 are free, then 1 each, from the 9th on 2"}, PURSE_ICON = {"town1", "sawmill", "road", "peace", "thread", "sword"};
    private static void purse(Table t, Ui u) {
        World w = t.w;
        int[] s = w.purse(0);
        float y = page(u, "Threads each turn", "thread", null, 268, 0xC0482C);
        closeButton(u, y);
        for (int k = 0; k < 6; k++) {
            float a = y + 42 + k * 30;
            u.icon(PURSE_ICON[k], u.x0 + 28, a + 13, 22, Say.team(w, 0), s[k] == 0 ? 0.6f : 0);
            u.text(PURSE[k], u.x0 + 46, a, 13, INK, 0);
            u.fit(PURSE_HOW[k], u.x0 + 46, a + 15, 146 - 10 * Integer.toString(s[k]).length() / 2, 9.5f, SOFT, 0);
            u.text((s[k] > 0 ? "+" : "") + s[k], u.x0 + 222, a + 3, 15, s[k] < 0 ? RED : s[k] == 0 ? SOFT : GREEN, 2);
        }
        u.line(u.x0 + 16, y + 226, u.x0 + 224, y + 226, 2, 0xC9A46A, 0xE8CF9C);
        u.text("Every turn", u.x0 + 46, y + 233, 14, INK, 0);
        u.text("+" + w.p[0].income, u.x0 + 222, y + 232, 16, GREEN, 2);
    }

    private static void wonders(Table t, Ui u) {
        World w = t.w;
        int n = w.wonders.length;
        float row = Math.min(46, (u.h - u.top - u.bottom - 90) / (float) n), y = page(u, "Wonders", "wonder1", null, 50 + n * row, 0x1F4F92);
        closeButton(u, y);
        u.text(w.wonderStars() + " stars each, once", u.x0 + 198, y + 15, 10, SOFT, 2);
        for (int i = 0; i < n; i++) {
            int k = w.wonders[i], by = w.wonderBy[i], need = WONDER_NEEDS[k];
            float a = y + 38 + i * row;
            u.mat(u.x0 + 10, a, 220, row - 3, by >= 0 ? Say.team(w, by)[0] : w.mayWonder(0, k) ? 0xF6B828 : 0xB79C78, by >= 0 ? 0xE6DCC8 : 0xFFF7E4, 1);
            u.icon("wonder" + k, u.x0 + 30, a + (row - 3) / 2, row - 9, null, by > 0 ? 0.4f : 0);
            u.text(Say.WONDER_NAME[k], u.x0 + 51, a + 2.5f, 12, INK, 0);
            u.fit(Say.WONDER_DOES[k], u.x0 + 51, a + 16.5f, 174, 9.5f, SOFT, 0);
            boolean met = by <= 0 || w.p[0].met[by];
            u.fit(by == 0 ? "Yours" : by > 0 ? "Woven by " + (met ? "the " + Say.PEOPLE[w.p[by].people] : "somebody far away") : w.turn < w.wonderFrom(i) ? "From turn " + w.wonderFrom(i) + (w.mayWonder(0, k) ? "" : ". Needs: " + Say.LEARN[need]) : w.mayWonder(0, k) ? "You can begin: " + w.cost(0, -1, WONDER + k) + " threads" : "Needs: " + Say.LEARN[need], u.x0 + 51, a + 27.5f, 170, 9.5f, by == 0 ? GREEN : by > 0 ? RED : w.mayWonder(0, k) ? GREEN : SOFT, 0);
        }
    }

    private static void menu(Table t, Ui u) {
        float y = page(u, "Pause", "gear", null, t.lesson == null ? 246 : 160, EDGE);
        closeButton(u, y);
        float a = y + 42;
        Save s = t.app.save;
        toggle(u, "sound", "horn", "Sounds", s.sound, u.x0 + 14, a); toggle(u, "music", "note", "Music", s.music, u.x0 + 122, a);
        a += 38;
        if (t.lesson == null) { toggle(u, "coach", "cat", "Cat's tips", s.coach, u.x0 + 14, a); toggle(u, "fast", "fast", "Fast rivals", s.fast, u.x0 + 122, a); a += 42; }
        if (t.lesson != null) { u.wordButton("lesson", "Begin again", u.x0 + 14, a, 104, 30, 4, true); u.wordButton("quit", "Leave", u.x0 + 122, a, 104, 30, 4, true); return; }
        u.wordButton("close", "Go on", u.x0 + 14, a, 212, 34, 0, true);
        u.wordButton("restart", t.sure ? "Lose this one?" : "Begin again", u.x0 + 14, a + 40, 104, 28, t.sure ? 1 : 4, true);
        u.wordButton("lessons", "Lessons", u.x0 + 122, a + 40, 104, 28, 4, true);
        u.wordButton("home", "Save and leave", u.x0 + 14, a + 73, 212, 28, 4, true);
    }
    static void toggle(Ui u, String id, String icon, String name, boolean on, float x, float y) {
        boolean d = u.button(id, x, y, 104, 33, on ? 3 : 4, true);
        u.icon(icon, x + 17, y + 16.5f + (d ? 1 : 0), 20, null, on ? 0 : 0.4f);
        u.text(name, x + 32, y + 4 + (d ? 1 : 0), 11, on ? 0xFFFFFF : INK, 0);
        u.text(on ? "on" : "off", x + 32, y + 17 + (d ? 1 : 0), 10, on ? 0xE4F4D0 : RED, 0);
    }

    /** News that goes by at the top, drawn at once. */
    static void notes(Table t, Ui u, Loom loom) {
        if (t.banners.isEmpty() || t.page != Table.NONE || t.bannerAge < 0 && t.w.turn > 1) return;
        Table.Banner b = t.banners.get(0);
        float a = Math.max(0, t.bannerAge), in = Math.min(1, a * 6), out = Math.max(0, Math.min(1, (1.7f - a) * 6)), k = Math.min(in, out), size = 14;
        while (u.wide(b.t, size) > 184) size -= 0.5f;
        float wd = u.wide(b.t, size) + 46, x = u.w / 2f - wd / 2, y = u.top + 58 - 16 * (1 - k);
        loom.mat(x, y, wd, 32, b.bad ? 0xB4301E : 0xC97F12, b.bad ? 0xFFE2D8 : 0xFFF6DC, 2, k);
        loom.sign(b.icon, b.team, x + 20, y + 16, 24 * (0.8f + 0.2f * k), k, 0, 0);
        if (k > 0.5f) u.words(b.t, x + 36, y + 16 - size * 0.62f, size, INK);
        loom.flush();
    }
}
