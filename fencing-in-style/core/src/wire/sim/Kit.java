package wire.sim;

/** The numbers that make one fencer different from another: metres and seconds. */
public final class Kit {
    /** From the middle of the body to the point of the blade with the arm straight. */
    public float arm = 1.50f;
    /** How far the body travels in a lunge, and how long the arm shows it before the leap. */
    public float leap = 0.75f, wind = 0.27f;
    /** How long a parry covers, and how long the blade is out of the way after one that met nothing. */
    public float cover = 0.29f, stray = 0.33f;
    public float speed = 1.9f;
    /** Getting back on guard after a lunge. */
    public float recover = 0.56f;

    public float reach() { return arm + leap + Duel.BODY; }
    public Kit copy() { Kit k = new Kit(); k.arm = arm; k.leap = leap; k.wind = wind; k.cover = cover; k.stray = stray; k.speed = speed; k.recover = recover; return k; }
    /** The same with slower attacks, for a rival that has won too often. */
    public Kit gentle(float ease) { Kit k = copy(); k.wind += 0.16f * ease; return k; }
}
