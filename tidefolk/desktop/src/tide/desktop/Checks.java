package tide.desktop;

import java.util.*;
import tide.audio.Sound;
import tide.game.*;
import tide.sim.*;

/** Automatic checks of the rules, the journey, the puzzles and the sound. Stops with an error at the first failure. */
public final class Checks {
    static int done;

    static void need(boolean ok, String what) {
        done++;
        if (!ok) throw new RuntimeException("FAILED: " + what);
    }

    public static void main(String[] a) {
        Random r = new Random(77);
        int[] none = {};
        for (int g = 0; g < 3000; g++) {
            Board x = Balance.random(r, 1 + g % 12, -1), y = Balance.random(r, 1 + g % 12, -1);
            int[] c = {g % Charm.COUNT}, d = {(g / 12) % Charm.COUNT};
            Battle one = new Battle(x, y, c, d);
            while (!one.over) {
                one.step();
                need(one.time < 90, "a battle went on too long");
                for (Unit[] t : one.team) for (Unit u : t) {
                    need(Math.abs(u.x) <= Battle.WIDE && Math.abs(u.z) <= Battle.LONG, "left the field");
                    need(u.hp <= u.maxHp + 0.01f && u.hp == u.hp, "health out of range");
                }
            }
            Battle same = new Battle(x, y, c, d).finishNow(), turned = new Battle(y, x, d, c).finishNow();
            need(same.time == one.time && same.winner == one.winner && same.margin() == one.margin(), "the same battle ended differently");
            need(turned.time == one.time && turned.winner == (one.winner < 0 ? -1 : 1 - one.winner), "one side of the field is better");
        }
        // Matches: counts, order of playing, and text form.
        for (int g = 0; g < 300; g++) {
            Shore.Keeper k = Shore.ALL[g % 48];
            Match m = new Match(Shore.ALL[(g * 7 + 3) % 48].line, k.line, g % 3 == 0 ? new int[]{Charm.TABLE} : g % 3 == 1 ? new int[]{Charm.BOTTLE} : none, k.charms, k.size());
            int picks = 0;
            while (m.phase != Match.DONE) {
                int last = -1, first = m.turn;
                while (m.phase == Match.PICK) {
                    int[] was = m.hand[m.turn];
                    int[] p = Mind.choose(m, m.turn, 0, was);
                    need(m.canPlay(m.turn, p[0]) && m.board[m.turn].canPlace(p[1], was[p[0]]), "a pick that is not allowed");
                    last = m.turn;
                    m.pick(m.turn, p[0], p[1]);
                    need(m.played[last][p[0]] || m.phase == Match.PICK && m.left[0] + m.left[1] == 2 * Match.PICKS, "the card is still in the hand");
                    picks++;
                    Match c = new Match(k.line, k.line, m.charms[0], m.charms[1], 3);
                    c.read(m.write());
                    need(c.write().equals(m.write()), "text form changed a match");
                }
                need(last != first, "both have to pick equally often");
                need(m.board[0].fits(m.hand[0][0]) || m.board[0].fits(m.hand[0][1]), "no room left");
                int w = m.battle().finishNow().winner;
                boolean table = g % 3 == 0;
                m.finish(w);
                if (m.phase == Match.PICK && w >= 0) need(m.first == w || table || k.name.equals("Mirembe"), "whoever lost has to pick last");
            }
            need(m.round <= Match.MAX_ROUNDS, "too many rounds");
        }
        // Everything can be collected, once.
        Set<String> gifts = new HashSet<String>();
        for (Shore.Keeper k : Shore.ALL) {
            need(gifts.add(k.gift + ":" + k.giftId), "two keepers bring the same: " + k.name);
            need(k.line.length == 6 && k.charms.length <= 2, "crew of " + k.name);
        }
        for (int i = 0; i < Kind.COUNT; i++) {
            boolean start = false;
            for (int s : Shore.START) start |= s == i;
            need(start != gifts.contains(Shore.CREATURE + ":" + i), "creature " + i + " has to come from exactly one place");
            need(gifts.contains(Shore.COAT + ":" + i), "no look for " + Kind.ALL[i].name);
        }
        for (int i = 0; i < Charm.COUNT; i++) need(gifts.contains(Shore.CHARM + ":" + i), "nobody brings " + Charm.NAME[i]);
        // A damaged save must never lock anyone out.
        Save s = new Save();
        s.beaten[0] = s.beaten[7] = true;
        s.solved[3] = true;
        Save t = new Save();
        t.read(s.write());
        need(t.write().equals(s.write()), "save changed on the way");
        t = new Save();
        t.read("line=99,1,2\ncharm=7,7\ncoat=5\nbeaten=zz\nspeed=x\npennant=2\nopponents=40");
        need(t.line.length == 6 && t.line[0] == Shore.START[0] && t.charm[0] == -1 && t.pennant == 0 && t.opponents == 2, "damaged save");
        // In every lesson the way the coach means wins, and there is a wrong way to learn from.
        for (Lesson l : Lesson.ALL) for (Lesson.Step q : l.steps) {
            need(LessonCheck.right(q), "the hint does not win: " + q.ask);
            need(LessonCheck.wrong(q), "nothing to learn: " + q.ask);
        }
        // Whatever is said about a battle has to be so.
        for (int g = 0; g < 1200; g++) LessonCheck.reason(r);
        // Every puzzle can be solved.
        for (int i = 0; i < Puzzle.COUNT; i++) {
            Puzzle p = new Puzzle(i);
            int tries = 0;
            while (!MakePuzzles.play(r, p.foe, p.hand, null)) need(++tries < 4000, "puzzle " + (i + 1) + " has no answer");
        }
        // Sound stays inside its range, is not silent, and is quick to make.
        Sound o = new Sound();
        short[] b = new short[192 * 2];
        for (int shore = 0; shore < 8; shore++) {
            o.place = shore;
            double sum = 0;
            int peak = 0, n = Sound.RATE / 192 * 12;
            for (int i = 0; i < n; i++) {
                if (i % 40 == 0) o.play(i / 40 % Sound.COUNT, 0.8f, 0, 1);
                o.render(b, 192);
                for (short v : b) { sum += (double) v * v; peak = Math.max(peak, Math.abs(v)); }
            }
            double rms = Math.sqrt(sum / n / 384) / 32768;
            need(peak < 31500 && rms > 0.005 && rms < 0.2, "loudness at shore " + shore + ": " + rms + " peak " + peak);
        }
        System.out.println(done + " checks passed");
    }
}
