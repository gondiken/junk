package nail.game;

import nail.gfx.Plate;

/** One battle's own script. stage and since are kept by the battle. */
public abstract class Level {
    public final String name; public final Plate plate; public float h = 16.6f;
    protected Level(String name, Plate plate) { this.name = name; this.plate = plate; }
    public abstract void set(Battle b);
    /** Thirty times a second while the battle runs. */
    public abstract void tick(Battle b);
    public void news(Battle b, float[] e) { }
    /** Called when it is over and won, to note what it means for the story. */
    public void after(Battle b, Story s) { }
}
