package slip.gfx;

/** What a skier wears: colours by part, the motif worked into it, and which hat. */
public final class Outfit {
    public static final int JACKET = 0, COLLAR = 1, TROUSERS = 2, BOOTS = 3, MITTS = 4, FACE = 5, LENS = 6, STRAP = 7, HAT = 8, POM = 9, SKI = 10, POLE = 11, SCARF = 12;
    public static final int BEANIE = 0, FLAPS = 1, HELMET = 2, TASSEL = 3, BARE = 4;
    /** Four numbers a part: colour and motif. */
    public final float[] a = new float[64], b = new float[64];
    public int hat = BEANIE;
    public boolean scarf = true;
    /** The line this skier sews. */
    public final float[] thread = {1, 0.3f, 0.2f};

    public Outfit set(int part, int main, int second, int motif) {
        float[] m = Look.rgb(main), s = Look.rgb(second);
        System.arraycopy(m, 0, a, part * 4, 3);
        System.arraycopy(s, 0, b, part * 4, 3);
        a[part * 4 + 3] = motif;
        return this;
    }

    public Outfit thread(int c) {
        System.arraycopy(Look.rgb(c), 0, thread, 0, 3);
        return this;
    }

    public Outfit() {
        set(JACKET, 0xD8452F, 0xF6E7CB, 1);
        set(COLLAR, 0xF6E7CB, 0xD8452F, 0);
        set(TROUSERS, 0x2D3E63, 0xF6E7CB, 0);
        set(BOOTS, 0x3A3440, 0xE0B04A, 0);
        set(MITTS, 0xF0B840, 0xD8452F, 0);
        set(FACE, 0xE9B996, 0xC98C70, 0);
        set(LENS, 0x35557F, 0xF4A65A, 0);
        set(STRAP, 0x2D3E63, 0xFFFFFF, 0);
        set(HAT, 0xF0B840, 0xD8452F, 6);
        set(POM, 0xF6E7CB, 0xF6E7CB, 0);
        set(SKI, 0xF0B840, 0xD8452F, 3);
        set(POLE, 0x4A4550, 0xD8452F, 0);
        set(SCARF, 0xF6E7CB, 0xD8452F, 3);
    }
}
