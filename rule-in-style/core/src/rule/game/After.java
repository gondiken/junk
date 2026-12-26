package rule.game;

import rule.gfx.Cloth;
import rule.gfx.Look;
import rule.sim.World;

/** When a carpet is finished: who won, which stars decided it, and one thing to do better. */
final class After {
    private After() { }

    static int rival(World w) {
        int r = w.winner != 0 ? w.winner : -1;
        if (r < 0) for (int i = 1; i < w.players; i++) if (r < 0 || w.p[i].stars > w.p[r].stars) r = i;
        return r;
    }

    static void draw(Table t, Ui u) {
        World w = t.w;
        int ph = 208, y = u.h - u.bottom - ph - 4, x = u.x0 + 4, r = rival(w);
        boolean won = w.winner == 0;
        u.label(x, y, 232, ph, Look.TEAM[t.rug.team(w.winner)][0] & 0xFFFFFF);
        u.text(won ? "You win!" : t.people(w.winner) + " win", u.w / 2f, y + 7, 19, won ? Panel.GREEN : Panel.RED, 1);
        // One column for each people, one line for each kind of star.
        String[] names = {"Towns", "Gardens", "Wonders", "Honours"};
        int n = w.players, col = 124 / n, a = y + 32;
        int[] me = Panel.from(w, 0), it = Panel.from(w, r);
        int far = 0;
        for (int k = 1; k < 4; k++) if ((won ? me[k] - it[k] : it[k] - me[k]) > (won ? me[far] - it[far] : it[far] - me[far])) far = k;
        for (int i = 0; i < n; i++) u.icon(Say.HEAD[w.p[i].people] + (i == w.winner ? "0" : "1"), x + 98 + i * col + col / 2, a + 8, null);
        a += 21;
        for (int k = 0; k < 4; k++) {
            if (k == far) u.c.rect(x + 8, a - 1, 216, 14, Cloth.flat(0xF2CF7E));
            u.text(names[k], x + 13, a, 11, Panel.INK, 0);
            for (int i = 0; i < n; i++) u.text("" + Panel.from(w, i)[k], x + 98 + i * col + col / 2f, a, 11, Panel.INK, 1);
            a += 15;
        }
        u.c.rect(x + 10, a, 212, 1, Cloth.wool(0xB9A27A));
        u.text("Stars", x + 13, a + 3, 13, Panel.INK, 0);
        for (int i = 0; i < n; i++) u.text("" + w.p[i].stars, x + 98 + i * col + col / 2f, a + 2, 14, i == w.winner ? Panel.RED : Panel.INK, 1);
        a += 21;
        String why;
        int d = Math.abs(me[far] - it[far]);
        if (!w.p[0].alive || w.count(0) == 0) why = "Your last town was taken.";
        else if (w.p[0].stars == w.p[r].stars) why = "Level on stars! " + (won ? "You gathered" : "They gathered") + " more threads each turn, and that decides.";
        else why = names[far] + " decided it: " + (won ? "you had " : "they had ") + d + (d == 1 ? " star" : " stars") + " more.";
        u.lines(why, u.w / 2f, a, 214, 11, Panel.INK, 1);
        a += w.p[0].stars == w.p[r].stars ? 27 : 15;
        if (t.app.save.coach) {
            u.m.draw(u.c, won ? "cathappy" : "cat", x + 6, y + ph - 70, null);
            u.lines(advice(t, r, won), x + 42, Math.max(a + 1, y + ph - 62), 182, 10.5f, Panel.SOFT, 0);
        }
        int by = y + ph - 32;
        u.wordButton("home", "Home", x + 8, by, 50, 26, 4, true);
        u.wordButton("restart", "Again", x + 64, by, 50, 26, 4, true);
        boolean next = won && t.number >= 0 && t.number + 1 < Worlds.ALL.length;
        u.wordButton(next ? "next" : "journey", next ? "Next world" : t.number >= 0 ? "Journey" : "New game", x + 122, by, 100, 26, 0, true);
    }

    /** One remark, from numbers that can be checked. */
    static String advice(Table t, int r, boolean won) {
        World w = t.w;
        World.Player a = w.p[0], b = w.p[r];
        int ta = w.count(0), tb = w.count(r), ka = Integer.bitCount(a.known), kb = Integer.bitCount(b.known);
        int size = 0, big = 0;
        for (World.Town c : w.towns) { if (c.owner == 0) size += c.size; if (c.owner == r) big += c.size; }
        int lost = 0;
        for (int[] d : w.deeds) if (d[0] == World.N_TAKEN && d[4] == 0) lost++;
        float idle = t.turns == 0 ? 0 : t.idle / (float) t.turns;
        int honours = 0, wonders = 0;
        for (int h : w.honour) if (h == r) honours++;
        for (int i = 0; i < 3; i++) if (w.wonderBy[i] == r) wonders++;
        if (won) {
            if (ta > tb) return "You had " + ta + " towns, they had " + tb + ". More towns, more threads.";
            if (a.joined > b.joined && a.joined >= 3) return "Your road joined " + a.joined + " towns. That paid every turn.";
            if (Panel.from(w, 0)[2] > Panel.from(w, r)[2]) return "You were first with the wonders. Well timed!";
            if (size > big) return "You had few towns, but large ones. That works too.";
            return "Well woven! Every honour counted.";
        }
        if (lost > 0) return "You lost " + (lost == 1 ? "a town" : lost + " towns") + ". A soldier in the town next to an angry rival keeps it safe.";
        if (tb >= ta + 2) return "They had " + tb + " towns, you had " + ta + ". Send soldiers to the springs early.";
        if (idle > 5) return "About " + Math.round(idle) + " threads lay unused each turn. Put them into something, even half done.";
        if (a.joined * 2 < ta + 1 && b.joined >= 3) return "Your towns were not joined. A road brings a thread from every town, every turn.";
        if (honours >= 2) return "They held " + honours + " honours, 2 stars each. Tap your head at the top to see who leads.";
        if (wonders >= 2) return "They finished " + wonders + " wonders. Begin one as soon as you may.";
        if (kb >= ka + 3) return "They knew " + kb + " patterns, you knew " + ka + ". Mills and markets pay back for a long time.";
        if (big > size) return "Their towns were larger. Food makes towns grow, and every size is a star.";
        return "So close! Watch the race at the top: the last stars can come from an honour.";
    }
}
