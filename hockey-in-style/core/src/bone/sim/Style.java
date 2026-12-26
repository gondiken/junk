package bone.sim;

/** How a team plays. Everything a rival is good or bad at is one of these numbers. */
public final class Style implements Cloneable {
    /** Feet: 1 is all a kind has. */
    public float feet = 0.85f;
    /** Seconds between two decisions. */
    public float think = 0.35f;
    /** How well it sees passes across that leave the keeper behind, 0..1. */
    public float eyes = 0.3f;
    /** The gap beside the keeper it wants before it shoots, metres. Low is wasteful. */
    public float greed = -0.25f;
    /** How keenly it lunges for the puck, 0..1. */
    public float press = 0.3f;
    /** How many chase the puck at once. */
    public int chase = 1;
    /** 0 stands off in front of the goal, 1 stays with its man, 2 stands in the way of passes. */
    public int guard = 0;
    /** Hits the puck off the side planks round people. */
    public boolean planks;
    /** Sends the puck deep and races after it when it cannot get through. */
    public boolean dump;
    /** Shoots the instant a pass arrives. */
    public float first = 0.3f;
    /** Seconds before it answers at a face-off. */
    public float draw = 0.42f;
    /** From how far it dares to shoot, and how far off the middle it likes to skate, metres. */
    public float range = 10.5f, lane = 2.6f;
    /** How much further out it shoots at a keeper who stands right, just to try, metres. */
    public float tries = 4.5f;
    public Style tries(float v) { tries = v; return this; }
    /** How often it just tries a shot when the way is free, 0..1. */
    public float bold = 0.3f;
    public Style bold(float v) { bold = v; return this; }
    /** The keeper. */
    public float quick = 2.6f, slow = 0.17f, out = 1.05f, glove = 0.42f, read;

    public Style feet(float v) { feet = v; return this; }
    public Style mind(float think, float eyes, float greed, float first) { this.think = think; this.eyes = eyes; this.greed = greed; this.first = first; return this; }
    public Style defend(float press, int chase, int guard) { this.press = press; this.chase = chase; this.guard = guard; return this; }
    public Style keeper(float quick, float slow, float out) { this.quick = quick; this.slow = slow; this.out = out; return this; }
    /** How much the player's own piece does by itself against this team, 0 to 1. */
    public float helps;
    public Style helps(float v) { helps = v; return this; }
    public Style planks() { planks = true; return this; }
    public Style dump() { dump = true; return this; }
    public Style read(float v) { read = v; return this; }
    public Style glove(float v) { glove = v; return this; }
    /** Slips past whoever rushes at the puck: such a team is stopped by shutting its passes. */
    public boolean slips;
    public Style slips() { slips = true; return this; }
    /** Lunges again and again. */
    public boolean wild;
    public Style wild() { wild = true; return this; }
    public Style range(float v) { range = v; return this; }
    public Style lane(float v) { lane = v; return this; }
    public Style draw(float v) { draw = v; return this; }

    /** The same team taking it easy: the way it plays stays, but its feet, its hands and its keeper are slower. */
    public Style gentle() {
        Style s;
        try { s = (Style) clone(); } catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        s.feet = feet * 0.72f;
        s.think = think + 0.45f;
        s.press = press * 0.3f;
        s.greed = greed - 0.2f;
        s.eyes = eyes * 0.6f;
        s.quick = quick * 0.70f;
        s.slow = slow + 0.09f;
        s.read = read * 0.3f;
        s.glove = glove * 0.7f;
        s.draw = draw + 0.2f;
        s.helps = Math.max(helps, 0.8f);
        return s;
    }
}
