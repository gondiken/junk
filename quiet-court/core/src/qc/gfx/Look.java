package qc.gfx;

/** Colours and shape of a character. */
public final class Look {
    public static final int SHORT = 0, BUN = 1, TAIL = 2, CURLY = 3, CAP = 4, BOB = 5, SHAVED = 6, BAND = 7;
    public int skin, hair, shirt, bottom, shoe, trim, racket;
    public int style;
    public boolean skirt;
    public float build = 1; // width of the body

    public Look(int skin, int hair, int style, int shirt, int bottom, int trim, boolean skirt, float build) {
        this.skin = skin; this.hair = hair; this.style = style; this.shirt = shirt; this.bottom = bottom;
        this.trim = trim; this.skirt = skirt; this.build = build;
        shoe = 0xF3EFE6;
        racket = trim;
    }

    public Look copy() {
        Look l = new Look(skin, hair, style, shirt, bottom, trim, skirt, build);
        l.shoe = shoe;
        l.racket = racket;
        return l;
    }
}
