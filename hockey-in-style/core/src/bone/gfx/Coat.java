package bone.gfx;

/** The colours of a team: stains rubbed into ivory. Four numbers each: red, green, blue and how much it shines like metal. */
public final class Coat {
    public final String name;
    final float[] colour = new float[32];
    private final int[] seen = new int[8];

    public Coat(String name, int robe, int trim, int stick) {
        this.name = name;
        set(Carving.ROBE, robe, 0);
        set(Carving.TRIM, trim, 0);
        set(Carving.STICK, stick, 0.1f);
        set(Carving.SKIN, 0xEBD6B0, 0);
        set(Carving.PLAIN, 0xE2CA9C, 0);
        set(Carving.GILT, 0xE59A3A, 1);
        set(Carving.INK, 0x2A1A12, 0);
        set(Carving.STEEL, 0xC4CDD2, 1);
    }

    Coat set(int part, int rgb, float metal) {
        seen[part] = rgb;
        for (int i = 0; i < 3; i++) {
            float v = (rgb >> (16 - 8 * i) & 255) / 255f;
            colour[part * 4 + i] = (float) Math.pow(v, 2.2);
        }
        colour[part * 4 + 3] = metal;
        return this;
    }

    /** The colour of a part, for the glass. */
    public int rgb(int part) { return seen[part]; }

    public Coat gilt(int rgb) { return set(Carving.GILT, rgb, 0.35f); }

    public Coat plain(int rgb) { return set(Carving.PLAIN, rgb, 0); }

    /** A knight's horse is stained like its rider, a little paler, so that it is never taken for one of the other side. */
    float[] horse() {
        float[] c = colour.clone();
        for (int i = 0; i < 3; i++) c[PLAIN + i] += (colour[ROBE + i] - colour[PLAIN + i]) * 0.82f;
        return c;
    }

    private static final int ROBE = Carving.ROBE * 4, PLAIN = Carving.PLAIN * 4;
}
