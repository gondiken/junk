package wax.gfx;

/** The dyes and patterns of one boat. A dye is {sea dye, gold, red}. */
public final class Livery {
    public float[] sail, sail2, hull, hull2, shirt, shirt2, hat;
    public int sailPattern, hullPattern, shirtPattern;
    /** 0 pointed straw, 1 wide brim, 2 tied cloth, 3 leaf crown. */
    public int hatShape;
    public float[] skin = {0.16f, 0.62f, 0.20f}, hair = {1.0f, 0.7f, 0.4f};

    public static final float[] RED = {0.05f, 0.10f, 1.05f}, GOLD = {0.02f, 1.0f, 0.05f}, NIGHT = {1.15f, 0.55f, 0.35f}, SEA = {0.75f, 0.1f, 0.05f},
        BROWN = {0.35f, 1.05f, 0.55f}, STRAW = {0.02f, 0.45f, 0.03f}, LEAF = {0.55f, 0.95f, 0.05f}, PLUM = {0.65f, 0.15f, 0.65f}, PALE = {0.045f, 0.075f, 0.015f}, RUST = {0.12f, 0.85f, 0.55f};

    public Livery(int sailPattern, float[] sail, float[] sail2, int hullPattern, float[] hull, float[] hull2, int shirtPattern, float[] shirt, float[] shirt2, int hatShape, float[] hat) {
        this.sailPattern = sailPattern;
        this.sail = sail;
        this.sail2 = sail2;
        this.hullPattern = hullPattern;
        this.hull = hull;
        this.hull2 = hull2;
        this.shirtPattern = shirtPattern;
        this.shirt = shirt;
        this.shirt2 = shirt2;
        this.hatShape = hatShape;
        this.hat = hat;
    }

    /** Rivals never wear red: that is the player's alone. */
    public static final Livery[] RIVALS = {
        new Livery(6, GOLD, NIGHT, 11, NIGHT, GOLD, 5, NIGHT, GOLD, 0, STRAW),
        new Livery(1, NIGHT, GOLD, 5, GOLD, NIGHT, 7, GOLD, NIGHT, 1, STRAW),
        new Livery(18, LEAF, GOLD, 9, LEAF, PALE, 8, LEAF, GOLD, 2, GOLD),
        new Livery(8, PALE, NIGHT, 13, PALE, NIGHT, 11, NIGHT, PALE, 0, STRAW),
        new Livery(12, PLUM, GOLD, 16, PLUM, GOLD, 10, PLUM, GOLD, 3, LEAF),
    };
}
