package nail.game;

import nail.gfx.Plate;

/** One battle's own script. stage and since are kept by the battle. */
public abstract class Level {
    public final String name; public final Plate plate; public float h = 16.6f;
    protected Level(String name, Plate plate) { this.name = name; this.plate = plate; }
    private boolean second;
    /** A second half: when few nests are left, new ones break out elsewhere. True once it has happened. */
    protected boolean more(Battle b, int left, int who, String words, float[]... at) {
        if (second || b.clock < 8 || b.nests() > left) return second;
        second = true; for (float[] q : at) { b.nest(q[0], q[1], 18, 1.2f, 16); b.f.flakes(q[0], q[1], 10, 1.4f); } b.sound(Sfx.WARN); b.say(b.mine(who) != null ? who : b.any(), words); return true;
    }
    public abstract void set(Battle b);
    /** Thirty times a second while the battle runs. */
    public abstract void tick(Battle b);
    public void news(Battle b, float[] e) { }
    /** Called when it is over and won, to note what it means for the story. */
    public void after(Battle b, Story s) { }
}
