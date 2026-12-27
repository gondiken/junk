package nose.sim;

import nose.game.Heads;

/** Whom one plays against: what it wears and how it fights. */
public final class Rival {
    public String name = "", head = "potato", joke = ""; public int number, trick, hp = 3; public int[] wears = {Part.SPROUTS, Part.OLIVE, Part.OLIVE, Part.PEAR, Part.APPLE, Part.APPLE, Part.CORN};
    /** What it does over and over: a letter is a food, a dot a rest, (…) a loaded volley, ~ a pause in which it shows off. */
    public String plan = "t..t..(tt)..~";
    /** One beat, how long its mouth opens before it spits, how long food flies, how slow your food must be for it to be caught, how long it chews. */
    public float beat = .55f, wind = .55f, fly = 1.0f, quick = .52f, chews = .9f, load = 1.3f, sway = .15f, swayRate = 1.0f;
    /** Whom it aims at: 0 one after the other, 1 what was taken from it, 2 the loosest, 3 cheeks that are full, else the loosest. */
    public int aims;
    /** What is different about this duel, for both: see Rivals.TWIST. */
    public int twist; public boolean endless;
    /** How much tougher your parts are, in the very first duels. */
    public int mercy;
    /** Its colours: the wall's corners, ring, middle, and pattern. */
    public float[] wall = {.54f, 0, .21f, .74f, .17f, .37f, .87f, .38f, .55f}; public int pattern;
    public Heads.Head shape() { return Heads.of(head); }
}
