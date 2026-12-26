package wire.game;

import wire.sim.Duel;

/** Says in two or three words why a touch landed, and which lesson helps against it. */
final class Why {
    private Why() { }
    /** who scored: 0 the player, 1 the rival, 2 both. */
    static String words(int why, int who, String name) {
        boolean mine = who == 0; String they = mine ? name : "You";
        switch (why) {
            case Duel.PARRIED: return mine ? "You parried" : name + " was ready";
            case Duel.MISSED: return they + " missed";
            case Duel.FOOLED: return they + " fell for it";
            case Duel.EARLY: return they + " parried early";
            case Duel.LINE: return they + " guarded wrong";
            case Duel.LATE: return mine ? name + " was slow" : name + " was first";
            case Duel.CORNERED: return mine ? name + " was cornered" : "You were cornered";
            case Duel.HOPPED: return mine ? "Caught " + name + " hopping" : "Caught you hopping";
            case Duel.STOOD: return mine ? name + " was asleep" : "You stood still";
            case Duel.WALKED: return they + " walked in";
            case Duel.BACKED: return they + " backed off late";
            case Duel.BOTH: return "Both lunged";
            default: return they + " fell off";
        }
    }
    /** Touches that were made: the blade was away, or there was no room. The others were given. */
    static boolean earned(int why) { return why == Duel.PARRIED || why == Duel.MISSED || why == Duel.FOOLED || why == Duel.EARLY || why == Duel.CORNERED || why == Duel.HOPPED || why == Duel.EDGE; }
    static int lesson(int why) {
        switch (why) { case Duel.PARRIED: return Drill.FAKE; case Duel.MISSED: case Duel.WALKED: case Duel.BACKED: return Drill.MISS; case Duel.LINE: return Drill.LOW; case Duel.CORNERED: case Duel.EDGE: case Duel.HOPPED: return Drill.ROOM; default: return Drill.PARRY; }
    }
}
