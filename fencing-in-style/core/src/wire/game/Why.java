package wire.game;

import wire.sim.Duel;

/** Says in two or three words why a touch landed, and which lesson helps against it. */
final class Why {
    private Why() { }
    /** who scored: 0 the player, 1 the rival, 2 both. */
    static String words(int why, int who, String name) {
        boolean mine = who == 0; String they = mine ? name : "You";
        switch (why) {
            case Duel.PARRIED: return mine ? "You parried" : name + " parried";
            case Duel.MISSED: return they + " missed";
            case Duel.FOOLED: return they + " fell for it";
            case Duel.EARLY: return they + " parried early";
            case Duel.LINE: return "Wrong height";
            case Duel.LATE: return mine ? "You were first" : name + " was first";
            case Duel.CORNERED: return mine ? name + " was cornered" : "You were cornered";
            case Duel.HOPPED: return mine ? "Caught " + name + " hopping" : "Caught you hopping";
            case Duel.STOOD: return mine ? "Too quick for " + name : "You stood still";
            case Duel.WALKED: return they + " walked in";
            case Duel.BOTH: return "Both lunged";
            default: return they + " fell off";
        }
    }
    static int lesson(int why) {
        switch (why) { case Duel.PARRIED: return Drill.FAKE; case Duel.MISSED: case Duel.WALKED: return Drill.MISS; case Duel.LINE: return Drill.LOW; case Duel.CORNERED: case Duel.EDGE: case Duel.HOPPED: return Drill.ROOM; default: return Drill.PARRY; }
    }
}
