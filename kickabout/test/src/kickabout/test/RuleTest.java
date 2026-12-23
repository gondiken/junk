package kickabout.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import kickabout.data.*;
import kickabout.sim.*;

/** Whole matches in every length, pace and level, plus long league and cup runs, checked for impossible states. */
public final class RuleTest {
    static void need(boolean b, String what) { if (!b) throw new RuntimeException("FAILED: " + what); }
    static int golden, shootouts, spotKicks, yellows, reds, freeKicks, corners, offs;

    public static void main(String[] a) {
        IntStream.range(0, 450).parallel().forEach(RuleTest::match);
        System.out.printf("matches ok: golden goal periods %d, shootouts %d, penalties %d, free kicks %d, corners %d, yellow %d, red %d%n", golden, shootouts, spotKicks, freeKicks, corners, yellows, reds);
        need(golden > 0 && shootouts > 0 && spotKicks > 0 && freeKicks > 0 && corners > 0 && yellows > 0 && reds > 0, "every rule came up at least once");
        leagues();
        cups();
        System.out.println("leagues and cups ok");
    }

    static void match(int i) {
        MatchConfig c = new MatchConfig();
        List<Club> cl = Clubs.clubs();
        c.home = cl.get(i % 30); c.away = cl.get((i * 7 + 1) % 30 == i % 30 ? (i + 1) % 30 : (i * 7 + 1) % 30);
        c.level = i % 5; c.length = new int[]{90, 150, 240, 360, 600}[i / 5 % 5]; c.tempo = new float[]{0.86f, 1, 1.12f}[i / 25 % 3];
        c.knockout = i % 2 == 0; c.fouls = i % 7 != 0; c.autoSwitch = i % 3 != 0; c.human = i % 4 == 0 ? -1 : 0; c.seed = i * 131 + 9;
        Match m = new Match(c);
        Bot b = c.human < 0 ? null : new Bot(m, i % 4 == 1 ? 2 : 1, i);
        int last = -1, per = 0, spot = 0, fk = 0, cor = 0;
        while (!m.over()) {
            m.step(b == null ? null : b.pad());
            m.events.clear();
            if (m.period != per) { need(m.period == per + 1, "periods in order"); per = m.period; }
            if (m.phase == Match.RESTART && last != Match.RESTART) { if (m.restart == Match.FREEKICK) fk++; if (m.restart == Match.CORNER) cor++; }
            if (m.phase == Match.PENALTY && last != Match.PENALTY && m.period < 3) spot++;
            last = m.phase;
            if (m.phase == Match.HALFTIME && m.phaseT > 0.05f) m.resume();
            need(!Float.isNaN(m.ball.x + m.ball.y + m.ball.z), "ball is somewhere, match " + i);
            need(Math.abs(m.ball.x) < 80 && Math.abs(m.ball.z) < 70 && m.ball.y > -0.5f && m.ball.y < 60, "ball near the pitch, match " + i + " phase " + m.phase + " at " + m.ball.x + "," + m.ball.y + "," + m.ball.z);
            if (m.ticks() % 120 == 0) for (Team t : m.teams) for (Player p : t.p) need(p.off || Math.abs(p.x) < 60 && Math.abs(p.z) < 45 && !Float.isNaN(p.x), "players near the pitch, match " + i);
            need(m.ticks() < 120 * (c.length * 3 + 600), "match ends, match " + i);
        }
        if (c.knockout) need(m.winner() >= 0, "knockout has a winner, match " + i);
        else need(m.period < 2, "no extra time in a league match");
        int goals = 0;
        for (Match.Goal g : m.goals) if (g != null) goals++;
        need(goals == m.teams[0].score + m.teams[1].score, "every goal listed, match " + i);
        if (!c.fouls) need(m.teams[0].fouls + m.teams[1].fouls == 0, "fouls can be turned off");
        if (m.period == 3) { need(m.teams[0].score == m.teams[1].score, "shootout only when level"); need(m.penScore(0) != m.penScore(1), "shootout decided"); }
        synchronized (RuleTest.class) {
            if (m.period >= 2) golden++;
            if (m.period == 3) shootouts++;
            spotKicks += spot; freeKicks += fk; corners += cor;
            yellows += m.teams[0].yellows + m.teams[1].yellows; reds += m.teams[0].reds + m.teams[1].reds;
        }
    }

    static Book book() { Book b = new Book(); b.own = Clubs.own(); return b; }

    static void leagues() {
        for (int k = 0; k < 40; k++) {
            Book b = book();
            int user = k % 3 == 0 ? 99 : k % 30;
            League l = League.start(user, 2, k * 7 + 1);
            for (int s = 0; s < 12; s++) {
                while (!l.finished()) {
                    if (l.round % 5 == 0) { String t = l.save(); l = League.load(t); need(l != null && l.save().equals(t), "league saves exactly"); }
                    Set<Integer> seen = new HashSet<Integer>();
                    for (int[] f : l.fixtures(l.round)) { need(seen.add(f[0]) && seen.add(f[1]), "one match each a round"); }
                    need(seen.size() == League.SIZE && seen.contains(user), "everyone plays");
                    need(l.next() != null, "there is a next match");
                    l.play((k + l.round) % 4, l.round % 3, b);
                }
                for (Row r : l.table()) need(r.played == League.ROUNDS && r.won + r.drawn + r.lost == r.played, "full season");
                int d = l.userDiv(), p = l.position();
                l.nextSeason(b);
                int want = p <= 2 && d > 0 ? d - 1 : p > 8 && d < 2 ? d + 1 : d;
                need(l.userDiv() == want, "promotion and relegation");
                Set<Integer> all = new HashSet<Integer>();
                for (int[] v : l.div) for (int id : v) need(all.add(id), "no club twice");
            }
        }
    }

    static void cups() {
        int won = 0, out = 0;
        for (int k = 0; k < 400; k++) {
            boolean n = k % 2 == 0;
            Book b = book();
            int user = n ? 200 + k / 2 % 32 : k % 5 == 0 ? 99 : k % 30;
            Cup c = Cup.start(n, user, k + 3);
            int guard = 0;
            while (!c.over()) {
                String t = c.save(); c = Cup.load(t); need(c != null && c.save().equals(t), "cup saves exactly");
                need(++guard < 9, "cup ends"); int[] f = c.next(); need(f != null && (f[0] == user || f[1] == user) && f[0] != f[1], "next cup match");
                if (k % 3 == 0) c.play(1, 1, c.inGroups() ? 0 : k % 4 == 0 ? 2 : 1, b); else c.play(k % 3 + 1, guard % 5 == 4 && k % 7 == 0 ? 6 : 0, 0, b);
            }
            need(c.won() != c.out(), "won or out"); if (c.won()) won++; else out++;
        }
        need(won > 0 && out > 0, "cups can be won and lost");
    }
}
