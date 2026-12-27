package far.gfx;

/** Colours and shape of a character. */
public final class Look {
    public static final int SHORT = 0, CURLS = 1, BUN = 2, LONG = 3, CROP = 4, QUIFF = 5, CAP = 6, HEADBAND = 7, BOB = 8, HAIRS = 9;
    public static final int PLAIN = 0, HOOPS = 1, STRIPES = 2, SASH = 3, HALVES = 4, BAND = 5, CHECK = 6, AIRMAIL = 7, PINS = 8, CHEVRON = 9, QUARTERS = 10, DOTS = 11, SLANT = 12, RAYS = 13;
    public int skin, hair, style, shirt, shirt2, pattern, shorts, socks, boots, extra, number, face;
    public boolean keeper, beard, her;
    /** Height, 1 being ordinary. */
    public float tall = 1;

    public Look number(int n) { number = n; return this; }
    /** Whose face and build: see Body.mix. */
    public Look who(int face, boolean her) { this.face = face; this.her = her; tall = (her ? 0.955f : 1.0f) + (face * 7 % 5 - 2) * 0.016f; return this; }
    public Look keeper() { keeper = true; return this; }
    /** Piping and collar: the second colour, unless it would vanish against the shirt. */
    int trim() { return shirt2; }
    int iris() { int l = (skin >> 16 & 255) + (skin >> 8 & 255); return l > 420 ? hair % 3 == 0 ? 0x4F7FA8 : hair % 3 == 1 ? 0x5E8C5A : 0x7A5230 : 0x5A3820; }

    public Look(int skin, int hair, int style, int shirt, int shirt2, int pattern, int shorts, int socks, int boots, int extra) {
        this.skin = skin; this.hair = hair; this.style = style; this.shirt = shirt; this.shirt2 = shirt2; this.pattern = pattern;
        this.shorts = shorts; this.socks = socks; this.boots = boots; this.extra = extra;
    }
}
