package qc.sim;

/** One ball struck: what was asked for, how it was met and what luck added, so that it can be judged or replayed. */
public final class Stroke {
    public int who, stroke;
    public final Shot shot = new Shot();
    public final Ball from = new Ball();
    /** 0..1, how well the ball was met. */
    public float quality;
    /** The ball that was hit was a weak one. */
    public boolean chance;
    /** The hitter was stretched, running, rushed or tired. */
    public boolean trouble;
    public boolean lob, drop;
    float g1, g2, g3, skill;
    /** Where it was going to land, and how far the other player stood from that line and from the net. */
    public float landX, landZ, run, depth;
    public float time;
    /** Position of the hitter and of the other player at that moment. */
    public float x, z, ox, oz;

    public boolean hard() {
        return shot.pace >= HARD;
    }

    /** From this pace on a stroke counts as hit hard. */
    public static final float HARD = 0.5f;
}
