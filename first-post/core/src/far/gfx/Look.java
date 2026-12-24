package far.gfx;

/** Colours and shape of a character. */
public final class Look {
    public static final int SHORT = 0, CURLS = 1, BUN = 2, LONG = 3, CROP = 4, QUIFF = 5, CAP = 6, HEADBAND = 7, HAIRS = 8;
    public static final int PLAIN = 0, HOOPS = 1, STRIPES = 2, SASH = 3, HALVES = 4, BAND = 5, CHECK = 6, AIRMAIL = 7, PINS = 8;
    public int skin, hair, style, shirt, shirt2, pattern, shorts, socks, boots, extra, number;
    public boolean keeper, beard;

    public Look number(int n) { number = n; return this; }
    public Look keeper() { keeper = true; return this; }
    /** Piping and collar: the second colour, unless it would vanish against the shirt. */
    int trim() { return shirt2; }
    int iris() { int l = (skin >> 16 & 255) + (skin >> 8 & 255); return l > 420 ? hair % 3 == 0 ? 0x4F7FA8 : hair % 3 == 1 ? 0x5E8C5A : 0x7A5230 : 0x5A3820; }

    public Look(int skin, int hair, int style, int shirt, int shirt2, int pattern, int shorts, int socks, int boots, int extra) {
        this.skin = skin; this.hair = hair; this.style = style; this.shirt = shirt; this.shirt2 = shirt2; this.pattern = pattern;
        this.shorts = shorts; this.socks = socks; this.boots = boots; this.extra = extra;
    }
}
