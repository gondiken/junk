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
            case Duel.LINE: return they + " guarded high";
            case Duel.DOWN: return they + " guarded low";
            case Duel.TARDY: return they + " parried late";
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
    /** Touches that were made by an idea. The others met somebody slow or asleep, and a better rival will not give them. */
    static boolean earned(int why) { return why != Duel.LATE && why != Duel.STOOD && why != Duel.TARDY && why != Duel.BACKED && why != Duel.BOTH; }
    static int lesson(int why) {
        switch (why) { case Duel.PARRIED: return Drill.FAKE; case Duel.MISSED: case Duel.WALKED: return Drill.MISS; case Duel.BACKED: case Duel.FOOLED: return Drill.WHEN; case Duel.LINE: return Drill.LOW; case Duel.DOWN: return Drill.PARRY; case Duel.CORNERED: case Duel.EDGE: case Duel.HOPPED: return Drill.ROOM; default: return Drill.PARRY; }
    }
}
