package wire.gfx;

/** What a wire figure is made of and wears. */
public final class Look {
    /** The wire itself, and the colour of its side: guard, sash, shoes and rings. */
    public int metal = 0x1d1a1c, color = 0xd8402a;
    public float polish = 0.55f, stout = 1, tall = 1, thick = 1;
    /** Shapes: nose, hair, beard, hat; each a number that Face knows. */
    public int nose, hair, beard, hat; public float jaw = 0, brow = 0;
    /** What is worn: blade, guard, mask, sash. */
    public int blade, guard, mask, sash; public int steel = 0x6f7884;
    /** How it holds itself: upright or low, how much it bobs, and how it shows joy. */
    public float low = 0, bob = 1; public int cheer;
}
