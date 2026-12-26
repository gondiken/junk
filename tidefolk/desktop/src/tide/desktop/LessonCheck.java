package tide.desktop;

import java.util.Random;
import tide.game.*;
import tide.sim.*;

/** Whether the coach is right: in the lessons, and about what decided a battle. */
final class LessonCheck {
    private static final int[] NONE = {};

    /** Plays a step to its end; the first own card and its place are given, the rest follows by wit. */
    private static boolean wins(Lesson.Step q, int card, int slot) {
        Match m = q.match();
        if (q.mine == 0) m.board[0].swap(slot, slot + Board.COLS);
        else m.pick(0, card, slot);
        while (m.phase == Match.PICK) {
            int[] c = Mind.choose(m, m.turn, 2, m.hand[m.turn]);
            m.pick(m.turn, c[0], c[1]);
        }
        return m.battle().finishNow().winner == 0;
    }

    static boolean right(Lesson.Step q) {
        if (q.mine == 0) return wins(q, 0, q.place);
        Match m = q.match();
        for (int i = 0; i < q.hand.length; i++) if (q.hand[i] == q.hint) return wins(q, i, q.place >= 0 ? q.place : m.board[0].natural(q.hint));
        return false;
    }

    /** Every other card in its usual place has to lose, or the only card in the first place that comes to mind. */
    static boolean wrong(Lesson.Step q) {
        Match m = q.match();
        if (q.mine == 0) return m.battle().finishNow().winner == 1;
        for (int i = 0; i < q.hand.length; i++) if (q.hand[i] != q.hint || q.hand.length == 1)
            if (wins(q, i, m.board[0].natural(q.hand[i]))) return false;
        return true;
    }

    static void reason(Random r) {
        Board x = Balance.random(r, 2 + r.nextInt(7), -1), y = Balance.random(r, 2 + r.nextInt(7), -1);
        Battle b = new Battle(x, y, NONE, NONE).finishNow();
        Reason q = Reason.of(x, y, NONE, NONE, b);
        Checks.need((q == null) == (b.winner < 0), "a win without a reason");
        if (q == null) return;
        Board won = b.winner == 0 ? x : y, lost = b.winner == 0 ? y : x;
        Checks.need(q.side == b.winner && won.kind[q.heroSlot] == q.hero, "praise for somebody else");
        if (q.type == Reason.BEAT) Checks.need(lost.kind[q.victimSlot] == q.victim && b.by[q.side][q.heroSlot][q.victimSlot] >= 0.5f * b.taken[1 - q.side][q.victimSlot]
            && Duel.margin(q.hero, won.rank[q.heroSlot], q.victim, lost.rank[q.victimSlot]) >= Duel.CLEAR, "not true: " + q.words);
        if (q.type == Reason.ALL) for (float d : b.dealt[q.side]) Checks.need(d <= b.dealt[q.side][q.heroSlot], "not true: " + q.words);
    }
}
