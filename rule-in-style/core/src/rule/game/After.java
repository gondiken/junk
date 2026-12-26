package rule.game;

import static rule.sim.Rules.*;
import rule.gfx.Look;
import rule.sim.World;

/** When a world is finished: who won, which stars decided it, and one thing to do better. */
final class After {
    private After() { }

    /** The lesson that goes with the last advice, or -1. */
    private static int lesson;
    static final int TALL = 268;
    static int rival(World w) {
        int r = w.winner != 0 ? w.winner : -1;
        if (r < 0) for (int i = 1; i < w.players; i++) if (r < 0 || w.p[i].stars > w.p[r].stars) r = i;
        return r;
    }

    static void draw(Table t, Ui u) {
        World w = t.w;
        int n = w.players, r = rival(w), y = u.h - u.bottom - TALL - 4, x = u.x0 + 4;
        boolean won = w.winner == 0;
        u.mat(x, y, 232, TALL, Say.team(w, w.winner)[0], Look.PAPER, 3);
        u.icon("head_" + Say.FOLKNAME[w.p[w.winner].people], x + 26, y + 20, 34, Say.team(w, w.winner));
        String length = w.stop > 0 ? "after " + w.turn + " turns" : "most stars, " + w.turn + " turns";
        u.fit(won ? "You win!" : t.people(w.winner) + " win", x + 48, y + 7, 168 - u.wide(length, 9.5f), 20, won ? Panel.GREEN : Panel.RED, 0);
        u.text(length, x + 222, y + 14, 9.5f, Panel.SOFT, 2);
        int z = t.app.prize;
        String more = won && z >= 0 ? z < 6 ? "You may now play the " + Say.PEOPLE[z] + "!" : "A new loom: " + Worlds.LOOM[z - 9] : t.app.freed ? "The next world is open too" : null;
        if (more != null) {
            float wd = u.wide(more, 13) + 42, bx = u.w / 2f - wd / 2, top = u.top + 40;
            u.mat(bx, top - 30, wd, 28, 0xC97F12, 0xFFE9A8, 1);
            u.icon(z >= 0 && z < 6 && won ? "head_" + Say.FOLKNAME[z] : z >= 0 && won ? "gift" : "lock", bx + 18, top - 16, 22, z >= 0 && z < 6 ? Look.TEAM[z] : null);
            u.text(more, bx + 33, top - 24, 13, Panel.INK, 0);
        }
        // One column for each people, one line for each kind of star; what made the difference is marked.
        int[][] s = new int[n][];
        for (int i = 0; i < n; i++) s[i] = w.sources(i);
        int[] me = s[0], it = s[r];
        int far = 0;
        for (int k = 1; k < World.SOURCES; k++) if ((won ? me[k] - it[k] : it[k] - me[k]) > (won ? me[far] - it[far] : it[far] - me[far])) far = k;
        float a = y + 42, col = 126f / n;
        for (int i = 0; i < n; i++) u.icon("head_" + Say.FOLKNAME[w.p[i].people], x + 98 + col * (i + 0.5f), a + 6, Math.min(20, col - 2), Say.team(w, i), w.p[i].alive ? 0 : 0.7f);
        a += 19;
        for (int k = 0; k < World.SOURCES; k++) {
            if (k == far) u.mat(x + 7, a - 1.5f, 218, 16, 0xF6B828, 0xFFE9A8, 0);
            u.icon(Say.SOURCE_ICON[k], x + 17, a + 6.5f, 14, Say.team(w, 0));
            u.fit(Say.SOURCE[k], x + 27, a, 70, 11, Panel.INK, 0);
            for (int i = 0; i < n; i++) u.text("" + s[i][k], x + 98 + col * (i + 0.5f), a, 11, i == 0 || i == r ? Panel.INK : Panel.SOFT, 1);
            a += 15.5f;
        }
        u.line(x + 12, a + 1, x + 220, a + 1, 2, 0xC9A46A, 0xE8CF9C);
        u.text("Stars", x + 27, a + 4, 13, Panel.INK, 0);
        for (int i = 0; i < n; i++) u.text("" + w.p[i].stars, x + 98 + col * (i + 0.5f), a + 4, n > 4 ? 11 : 14, i == w.winner ? Panel.RED : Panel.INK, 1);
        a += 23;
        String why;
        int d = Math.abs(me[far] - it[far]);
        if (!w.p[0].alive || w.count(0) == 0) why = "Your last town was taken.";
        else if (w.p[0].stars == w.p[r].stars) why = "Level on stars! " + (won ? "You gathered" : "They gathered") + " more threads a turn.";
        else why = Say.SOURCE[far] + " decided it: " + d + (d == 1 ? " star" : " stars") + " more for " + (won ? "you." : "them.");
        u.fit(why, u.w / 2f, a, 212, 12, Panel.INK, 1);
        if (t.app.save.coach) {
            u.icon(won ? "cathappy" : "cat", x + 23, a + 36, 36, null);
            String say = advice(t, r, won, far);
            u.lines(say, x + 44, a + 36 - u.tall(say, 180, 10.5f) / 2, 180, 10.5f, Panel.INK, 0);
        } else lesson = -1;
        int by = y + TALL - 33;
        u.wordButton("home", "Home", x + 8, by, 50, 27, 4, true);
        u.wordButton("restart", "Again", x + 63, by, 50, 27, 4, true);
        boolean next = won && t.number >= 0 && t.number + 1 < Worlds.ALL.length;
        if (!won && lesson >= 0) { u.wordButton("first" + lesson, "Lesson", x + 118, by, 50, 27, 3, true); u.wordButton("journey", t.number >= 0 ? "Journey" : "New game", x + 173, by, 51, 27, 4, true); return; }
        u.wordButton(next ? "nextworld" : "journey", next ? "Next world" : t.number >= 0 ? "Journey" : "New game", x + 118, by, 106, 27, 0, true);
    }

    /** One remark, from numbers that can be checked, about whatever made the difference. */
    static String advice(Table t, int r, boolean won, int far) {
        World w = t.w;
        World.Player a = w.p[0], b = w.p[r];
        int ta = w.count(0), tb = w.count(r), ka = a.inventions(), kb = b.inventions(), lost = 0;
        for (int[] d : w.deeds) if (d[0] == World.N_TAKEN && d[4] == 0) lost++;
        float idle = t.turns == 0 ? 0 : t.idle / (float) t.turns;
        lesson = -1;
        if (won) switch (far) {
            case 0: return ta > tb ? "You had " + ta + " towns, they had " + tb + ". More towns grow at the same time." : "You fed your towns well. Every size is a star.";
            case 1: return "Gardens, theatres and grand festivals paid off. Well planned!";
            case 2: return "You finished your wonders in time. Nobody else can have them.";
            case 3: return "Honours made the difference, and inventions at the end of their lines: " + rule.sim.Rules.MASTER_STARS + " stars each.";
            case 4: return "You won the fairs when it counted. They are announced long before.";
            default: return "Friends and dyes made the difference. Small folk are worth the trouble.";
        }
        if (lost > 0) { lesson = 4; return "You lost " + (lost == 1 ? "a town" : lost + " towns") + ". Keep a soldier in towns next to an angry people, and weave walls."; }
        if (idle > 12) return "About " + Math.round(idle) + " threads lay unused each turn. Weave with all of them, even if it stays half done.";
        switch (far) {
            case 0:
                if (tb > ta) { lesson = 1; return "They had " + tb + " towns, you had " + ta + ". Send founders out early, while land is free."; }
                lesson = 0;
                return "Their towns were larger. More food makes towns grow, and from size 6 on every size is 2 stars.";
            case 1: return a.knows(GARDENS) ? "Weave a garden in each town, and a theatre later: 2 and 3 stars each." : "They wove gardens and theatres. Invent mills, watering, then gardens.";
            case 2: return "Begin a wonder as soon as you may. Tap your head at the top to see what each one needs.";
            case 3: return kb >= ka + 3 ? "They knew " + kb + " inventions, you knew " + ka + ". Schools and larger towns bring ideas." : "They held more honours, 2 stars each. Tap your head at the top to see who leads.";
            case 4: return "They won the fairs. The top of the screen tells what the next one asks for.";
            default: lesson = b.folk > a.folk ? 8 : 9; return b.folk > a.folk ? "They had more small folk as friends: a star each, and something every turn." : "They had more dyes. Swap yours with friendly peoples.";
        }
    }
}
