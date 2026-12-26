package gh.game;

/** The coach's lessons: positions set up on the ice, what is said about them, and what must come of the throw. The first, 0, is the four first throws. */
final class Lessons {
    static final String[] NAMES = {"How to throw", "Who scores?", "Knock it out", "Guard yours", "Go round", "Last stone", "Which one now?"};
    static final int COUNT = NAMES.length;
    static final float NONE = 99;

    static final class Round {
        /** side, x, z for each stone. */
        final float[] stones;
        final int kind, need;
        final String say, good, bad;
        /** The coach throws after you, at your stone. */
        final boolean reply;
        /** The coach shows a throw and you only watch. */
        boolean demo;
        /** A hand shows the first try. */
        boolean hand;
        Round(int kind, int need, boolean reply, String say, String good, String bad, float... stones) {
            this.kind = kind; this.need = need; this.reply = reply; this.say = say; this.good = good; this.bad = bad; this.stones = stones;
        }
        Round hand() { hand = true; return this; }
        Round demo() { demo = true; return this; }
    }

    private static final int H = Coach.HIT, G = Coach.GUARD, R = Coach.ROUND, S = Coach.SECOND, N = Coach.NEARER;

    static final Round[][] ALL = {{},
        {new Round(N, 1, false, "Nearest to the middle wins. Get nearer than my yellow stone!", "Yours is nearest!", "Mine is still nearest.", 1, 0.75f, 13.5f).hand(),
         new Round(H, 1, false, "Mine is nearest, so your two do not count. Knock mine out!", null, "Mine is still nearest, so yours do not count.", 0, -0.6f, 13.2f, 0, 0.65f, 12.7f, 1, 0.05f, 12.95f)},
        {new Round(H, 1, false, "Mine is nearest. Swipe long to throw hard. Knock it out!", "Mine is gone and yours stayed!", "Hit mine in the middle of the stone.", 1, 0, 13.1f).hand(),
         new Round(H, 1, false, "Now this one. Hit it straight, so that yours stays.", "Straight on. Yours stayed!", "Hit it straight on.", 1, 0.6f, 12.8f),
         new Round(H, 1, false, "Two of mine. Which one first?", "Yes! Always the nearest one first.", "Take the one nearest the middle.", 1, -0.15f, 13.1f, 1, 1.15f, 13.4f, 0, 0.8f, 12.4f)},
        {new Round(G, 0, true, "Yours is in the middle, but nothing guards it. Watch me!", "Gone! Can you stop me?", "", 0, 0, 13).demo(),
         new Round(G, 1, true, "Put a guard right in front, on the gold ring.", "Your guard stopped me!", "I got past. The guard goes right in front.", 0, 0, 13).hand(),
         new Round(G, 1, true, "Again! Where does the guard go now?", "Stopped again!", "I got past. The guard goes right in front.", 0, 0.35f, 13)},
        {new Round(R, 1, false, "My guard is in the way. Bend round it, into the middle.", "You went round my guard!", "Go round my guard, into the middle.", 1, 0, 10.6f, 1, 0.55f, 13.4f).hand(),
         new Round(R, 1, false, "Now round this one. A tap changes the bend.", "You went round my guard!", "Try the other bend. A tap changes it.", 1, -0.38f, 10.4f, 1, -0.6f, 13.2f)},
        {new Round(S, 2, false, "Your last stone! I cannot answer it. Put one more near the middle.", null, "Put it nearer the middle than mine.", 0, -0.5f, 12.9f, 1, 1.25f, 13.4f).hand(),
         new Round(H, 2, false, "Last stone again. How do you get the most points?", null, "Mine is nearest. Knock it out and all yours count.", 0, -0.7f, 13.1f, 0, 0.6f, 12.4f, 1, 0.08f, 13.0f)},
        {new Round(H, 1, false, "No help now. What do you do here?", "Right! Mine was nearest, so knock it out.", "Whose stone is nearest? Mine. So knock it out.", 1, 0.12f, 12.9f, 0, -0.85f, 13.3f),
         new Round(G, 1, true, "I throw after you. What now?", "Right! Guard it when I can still throw.", "Yours is nearest and I still throw. Guard it.", 0, 0.1f, 13.05f),
         new Round(R, 1, false, "And here?", "Right! Round the guard.", "Mine hides behind a guard. Go round.", 1, 0.05f, 10.6f, 1, -0.5f, 13.3f),
         new Round(S, 2, false, "Your last stone. And now?", "Right! One more, and I cannot answer.", "Yours is nearest and I cannot answer. Add one more.", 0, 0.5f, 13.2f, 1, -1.25f, 13.0f)}};

    /** What to take home. */
    static final String[] END = {"", "Only stones nearer than the other side's best count.", "Theirs is nearest? Knock it out.", "Yours is in the middle and they still throw? Guard it.",
        "A guard in the way? Go round it.", "Last stone yours? Add as many as you can.", "Now you know when to use which!"};
}
