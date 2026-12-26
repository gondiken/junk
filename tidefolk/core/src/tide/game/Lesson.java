package tide.game;

import static tide.sim.Kind.*;
import tide.sim.Board;

/**
 * The coach's lessons. Each is one idea, tried out in a few small positions where only that idea wins. Checked by
 * desktop Checks; the positions have to be looked at again whenever the numbers of a creature change.
 */
public final class Lesson {
    public static final class Step {
        public final int[] hand, theirs;
        public final String me, foe, ask, done;
        /** How many cards each side plays. */
        public final int mine, other;
        /** What helps after two tries: the card to play (or the creature to move, when there are no cards), and its place or -1. */
        public final int hint, place;

        Step(int[] hand, int mine, int[] theirs, int other, String me, String foe, int hint, int place, String ask, String done) {
            this.hand = hand; this.mine = mine; this.theirs = theirs; this.other = other; this.me = me; this.foe = foe;
            this.hint = hint; this.place = place; this.ask = ask; this.done = done;
        }

        public Match match() {
            Match m = new Match(hand, theirs, new int[0], new int[0], Math.max(hand.length, theirs.length));
            m.board[0].set(board(me));
            m.board[1].set(board(foe));
            m.before = m.board[0].copy();
            m.left[0] = mine;
            m.left[1] = other;
            m.turn = m.first = 0;
            m.phase = mine == 0 ? Match.READY : Match.PICK;
            return m;
        }
    }

    public final String name;
    /** The keeper from whom on it is offered, and who stands for it in the list. */
    public final int from, face;
    public final Step[] steps;

    private Lesson(String name, int from, int face, Step... steps) { this.name = name; this.from = from; this.face = face; this.steps = steps; }

    private static int[] c(int... l) { return l; }

    /** Groups as place:kind:size. */
    static Board board(String s) {
        Board b = new Board();
        if (!s.isEmpty()) for (String g : s.split(",")) {
            int[] q = Save.ints(g.replace(':', ','));
            b.put(q[0], q[1], q[2]);
        }
        return b;
    }

    public static final Lesson[] ALL = {
        new Lesson("Who beats who?", 1, WHELK,
            new Step(c(DRIFTWOOD, CRAB, JELLY), 1, c(), 0, "", "5:2:1", CRAB, -1,
                "Look at them first. They shoot! Who can stop shots?", "Yes! Shots bounce off Crab's big claws."),
            new Step(c(CRAB, STAR, WHELK), 1, c(), 0, "", "1:1:1", WHELK, -1,
                "So many little fish! Who hits a whole group at once?", "Splash! One pebble hits them all."),
            new Step(c(SHRIMP, MINNOW, WHELK), 1, c(), 0, "", "1:0:1", MINNOW, -1,
                "One big crab. Who is too many for it?", "Everyone beats someone! In a match, a gold card beats the one in the gold ring.")),
        new Lesson("Grow or add?", 3, CRAB,
            new Step(c(STAR, CRAB), 1, c(), 0, "1:0:1", "1:4:1,5:5:1", CRAB, 1,
                "Play Crab onto your Crab. The same card makes it grow!", "Big and strong! One big Crab beats them all."),
            new Step(c(CRAB, WHELK), 1, c(), 0, "1:0:1", "1:1:2", WHELK, -1,
                "Now a big swarm. Grow Crab, or bring someone new?", "Right! Grow what beats them. If it doesn't, bring someone who does.")),
        new Lesson("Tough ones in front", 5, URCHIN,
            new Step(c(), 0, c(), 0, "1:2:1,5:0:1", "1:10:1,5:8:1", CRAB, 1,
                "Your Shrimp stand in front. Oops! Drag Crab to the front.", "Crab takes the hits, and Shrimp shoot from behind."),
            new Step(c(), 0, c(), 0, "1:5:1,5:10:1", "1:0:1,2:3:1", STAR, 1,
                "Who should stand in front here? Drag to swap them.", "Soft helpers live longer behind tough friends.")),
        new Lesson("Save your best card", 8, MINNOW,
            new Step(c(MINNOW, JELLY, WHELK), 2, c(WHELK, JELLY, URCHIN), 1, "5:2:1", "1:0:1", WHELK, -1,
                "Minnows beat Crab. But look up: Whelk is waiting for them! Play something else first.", "Clever! Now their Whelk could not spoil it.")),
        new Lesson("Reach the back", 10, FLYER,
            new Step(c(MINNOW, STAR, FLYER), 1, c(), 0, "1:3:1", "1:18:1,5:2:1", FLYER, -1,
                "Shrimp hide behind Driftwood. Who can jump over it?", "Whoosh! Right over the front row."),
            new Step(c(WHELK, ARCHER, CRAB), 1, c(), 0, "1:3:1", "1:14:1,5:5:2", ARCHER, -1,
                "Jelly keeps healing Turtle. Who can shoot that far?", "Archerfish shoots whoever is farthest away.")),
        new Lesson("Stand close together", 18, SEAHORSE,
            new Step(c(KELP), 1, c(), 0, "3:0:1,7:2:1", "1:4:1,2:0:1,5:5:1", KELP, 2,
                "Kelp heals friends right beside it. Drag it close to them.", "Close together, everyone gets well again."),
            new Step(c(TURTLE), 1, c(), 0, "3:8:1,7:4:1", "1:1:1,2:0:1,5:5:1", TURTLE, 2,
                "Turtle shelters friends beside it. Where should it go?", "Safe behind the shell!"),
            new Step(c(SEAHORSE), 1, c(), 0, "3:2:2,7:5:1", "0:10:1,1:1:1,2:0:1", SEAHORSE, 6,
                "Seahorse makes friends beside it faster. Where to?", "Helpers only help those beside them. Keep them close!")),
    };
}
