package rule.game;

import rule.gfx.Cloth;
import rule.gfx.Look;
import rule.sim.World;

/** When a carpet is finished: who won, which stars decided it, and one thing to do better. */
final class After {
    private After() { }

    /** The lesson that goes with the last advice, or -1. */
    private static int lesson;
    static final int TALL = 226;
    static int rival(World w) {
        int r = w.winner != 0 ? w.winner : -1;
        if (r < 0) for (int i = 1; i < w.players; i++) if (r < 0 || w.p[i].stars > w.p[r].stars) r = i;
        return r;
    }

    static void draw(Table t, Ui u) {
        World w = t.w;
        int ph = 226, y = u.h - u.bottom - ph - 4, x = u.x0 + 4, r = rival(w);
        boolean won = w.winner == 0;
        u.label(x, y, 232, ph, Look.TEAM[t.rug.team(w.winner)][0] & 0xFFFFFF);
        u.text(won ? "You win!" : t.people(w.winner) + " win", u.w / 2f, y + 7, 19, won ? Panel.GREEN : Panel.RED, 1);
        int z = t.app.prize;
        if (won && z >= 0) {
            String s = z < 6 ? "You may now play the " + Say.PEOPLE[z] : "New border: " + Worlds.BORDER[z - 9];
            int wd = Math.round(u.wide(s, 12)) + 40, bx = u.w / 2 - wd / 2;
            u.label(bx, y - 25, wd, 25, 0xDEA43A);
            u.icon(z < 6 ? Say.HEAD[z] + "0" : "gift", bx + 18, y - 13, null);
            u.text(s, bx + 32, y - 20, 12, Panel.INK, 0);
        }
        if (t.app.freed) {
            String s = "The next world is open too";
            int wd = Math.round(u.wide(s, 12)) + 16, bx = u.w / 2 - wd / 2;
            u.label(bx, y - 25, wd, 25, 0xDEA43A);
            u.text(s, u.w / 2f, y - 20, 12, Panel.INK, 1);
        }
        // One column for each people, one line for each kind of star.
        String[] names = {"Town sizes", "Gardens", "Wonders", "Honours"};
        int n = w.players, col = 124 / n, a = y + 32;
        int[] me = Panel.from(w, 0), it = Panel.from(w, r);
        int far = 0;
        for (int k = 1; k < 4; k++) if ((won ? me[k] - it[k] : it[k] - me[k]) > (won ? me[far] - it[far] : it[far] - me[far])) far = k;
        // Several kinds of star may have made the same difference.
        String all = names[far];
        int same = 1;
        for (int k = far + 1; k < 4; k++) if (me[k] - it[k] == me[far] - it[far]) { all += " + " + names[k].toLowerCase(); same++; }
        for (int i = 0; i < n; i++) u.icon(Say.HEAD[w.p[i].people] + (i == w.winner ? "0" : "1"), x + 98 + i * col + col / 2, a + 8, null);
        a += 21;
        for (int k = 0; k < 4; k++) {
            if (me[k] - it[k] == me[far] - it[far]) u.c.rect(x + 8, a - 1, 216, 14, Cloth.flat(0xF2CF7E));
            u.text(names[k], x + 13, a, 11, Panel.INK, 0);
            for (int i = 0; i < n; i++) u.text("" + Panel.from(w, i)[k], x + 98 + i * col + col / 2f, a, 11, Panel.INK, 1);
            a += 15;
        }
        u.c.rect(x + 10, a, 212, 1, Cloth.wool(0xB9A27A));
        u.text("Stars", x + 13, a + 3, 13, Panel.INK, 0);
        for (int i = 0; i < n; i++) u.text("" + w.p[i].stars, x + 98 + i * col + col / 2f, a + 2, 14, i == w.winner ? Panel.RED : Panel.INK, 1);
        // What the others still won after the person's last turn.
        boolean late = false;
        for (int i = 1; i < n; i++) if (t.gain[i] > 0) { late = true; if (n > 3) u.text("+" + t.gain[i], x + 98 + i * col + col / 2f, a + 15, 8.5f, Panel.GREEN, 1); else u.text("+" + t.gain[i], x + 98 + i * col + col / 2f + (w.p[i].stars > 9 ? 11 : 7), a + 4, 9, Panel.GREEN, 0); }
        if (late) u.text("+ last turn", x + 48, a + 5, 8.5f, Panel.GREEN, 0);
        a += late && n > 3 ? 25 : 21;
        String why;
        int d = Math.abs(me[far] - it[far]);
        if (!w.p[0].alive || w.count(0) == 0) why = "Your last town was taken.";
        else if (w.p[0].stars == w.p[r].stars) why = "Level on stars! " + (won ? "You gathered" : "They gathered") + " more threads a turn.";
        else if (same > 1) why = all + ": " + d + " more each for " + (won ? "you." : "them.");
        else why = names[far] + " decided it: " + d + (d == 1 ? " star" : " stars") + " more for " + (won ? "you." : "them.");
        float size = 11;
        while (u.wide(why, size) > 206) size -= 0.25f;
        u.text(why, u.w / 2f, a, size, Panel.INK, 1);
        if (t.app.save.coach) {
            u.m.draw(u.c, won ? "cathappy" : "cat", x + 6, y + ph - 68, null);
            String say = advice(t, r, won, far); u.lines(say, x + 44, y + ph - 52 - u.tall(say, 180, 10.5f) / 2, 180, 10.5f, Panel.INK, 0);
        }
        else lesson = -1;
        int by = y + ph - 32;
        u.wordButton("home", "Home", x + 8, by, 50, 26, 4, true);
        u.wordButton("restart", "Again", x + 64, by, 50, 26, 4, true);
        boolean next = won && t.number >= 0 && t.number + 1 < Worlds.ALL.length;
        if (!won && lesson >= 0) { u.wordButton("first" + lesson, "Lesson", x + 122, by, 48, 26, 3, true); u.wordButton("journey", t.number >= 0 ? "Journey" : "New game", x + 176, by, 48, 26, 4, true); return; }
        u.wordButton(next ? "next" : "journey", next ? "Next world" : t.number >= 0 ? "Journey" : "New game", x + 122, by, 100, 26, 0, true);
    }

    /** One remark, from numbers that can be checked, about whatever made the difference. */
    static String advice(Table t, int r, boolean won, int far) {
        World w = t.w;
        World.Player a = w.p[0], b = w.p[r];
        int ta = w.count(0), tb = w.count(r), ka = Integer.bitCount(a.known), kb = Integer.bitCount(b.known);
        int lost = 0;
        for (int[] d : w.deeds) if (d[0] == World.N_TAKEN && d[4] == 0) lost++;
        float idle = t.turns == 0 ? 0 : t.idle / (float) t.turns;
        lesson = -1;
        if (won) switch (far) {
            case 0:
                if (ta > tb) return "You had " + ta + " towns, they had " + tb + ". Every town gives a star and threads.";
                return "You fed your towns well. Every size is a star.";
            case 1: return "Two stars for each garden. Well planned!";
            case 2: return "You finished your wonders in time. Well timed!";
            default: return "Your honours made the difference. Hold on to them until the end.";
        }
        if (lost > 0) { lesson = 4; return "You lost " + (lost == 1 ? "a town" : lost + " towns") + ". Keep a soldier in the town next to an angry rival."; }
        if (idle > 5) return "About " + Math.round(idle) + " threads lay unused each turn. Weave with all of them, even if it stays half done.";
        switch (far) {
            case 0:
                if (tb >= ta + 1) { lesson = 1; return "They had " + tb + " towns, you had " + ta + ". Send soldiers to the springs early."; }
                if (a.joined < b.joined) { lesson = 2; return "They joined " + b.joined + " towns by road, you " + a.joined + ". Each joined town pays every turn."; }
                lesson = 5;
                return "Their towns were larger. Food makes towns grow, and every size is a star.";
            case 1: return a.knows(World.GARDENS) ? "A garden in each town is two stars. Save threads for them near the end." : "They wove gardens, two stars each. Learn Mills, then Gardens.";
            case 2: return "Begin a wonder as soon as you may. The page behind your head shows what each one needs.";
            default: return kb >= ka + 2 ? "They knew " + kb + " patterns, you knew " + ka + ". Whoever knows most holds two stars." : "They held more honours, 2 stars each. Tap your head at the top to see who leads.";
        }
    }
}
