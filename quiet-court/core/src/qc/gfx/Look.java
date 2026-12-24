package qc.gfx;

/** Colours and shape of a character. */
public final class Look {
    public static final int SHORT = 0, BUN = 1, TAIL = 2, CURLY = 3, CAP = 4, BOB = 5, SHAVED = 6, BAND = 7;
    /** Shirt designs. The second colour is used by all of them except PLAIN. */
    public static final int PLAIN = 0, HOOPS = 1, PINS = 2, HALVES = 3, SASH = 4, YOKE = 5, FADE = 6, FLECKS = 7, CHECKS = 8, BAND_WIDE = 9;
    public int skin, hair, shirt, bottom, shoe, trim, racket;
    public int second = 0xF6F2E8, pattern;
    /** The upper part of the racket's frame, and its strings. */
    public int racketTip, strings = 0xF5F2E4;
    public int style;
    public boolean skirt;
    public float build = 1; // width of the body

    public Look(int skin, int hair, int style, int shirt, int bottom, int trim, boolean skirt, float build) {
        this.skin = skin; this.hair = hair; this.style = style; this.shirt = shirt; this.bottom = bottom;
        this.trim = trim; this.skirt = skirt; this.build = build;
        shoe = 0xF3EFE6;
        racket = racketTip = trim;
    }

    public boolean same(Look o) {
        return skin == o.skin && hair == o.hair && style == o.style && shirt == o.shirt && bottom == o.bottom && trim == o.trim && shoe == o.shoe
            && racket == o.racket && racketTip == o.racketTip && strings == o.strings && second == o.second && pattern == o.pattern
            && skirt == o.skirt && build == o.build;
    }

    /** Colour of the shirt at a height (metres) and an angle around the body, where the front is at -PI/2. */
    public int clothAt(float y, double t) {
        switch (pattern) {
            case HOOPS: return ((int) Math.floor((y - 0.955f) / 0.062f) & 1) == 0 ? shirt : second;
            case PINS: return ((int) Math.round(t / (2 * Math.PI) * 48) & 3) == 0 && y < 1.42f ? second : shirt;
            case HALVES: return Math.cos(t) > 0 ? shirt : second;
            case SASH: {
                double q = (y - 1.20f) - Math.cos(t) * 0.20 * (Math.sin(t) < 0 ? 1 : -1);
                return Math.abs(q) < 0.052 ? second : shirt;
            }
            case YOKE: return y > 1.325f ? second : shirt;
            case FADE: return Mesh.mix(second, shirt, Math.max(0, Math.min(1, (y - 1.0f) / 0.36f)));
            case FLECKS: {
                int a = (int) Math.floor(y / 0.026f), b = (int) Math.floor((t + Math.PI * 2) / (2 * Math.PI) * 40);
                int h = a * 73856093 ^ b * 19349663;
                return ((h ^ h >> 13) * 1274126177 >>> 16) % 9 == 0 ? second : shirt;
            }
            case CHECKS: return ((int) Math.floor(y / 0.078f) + (int) Math.floor((t + Math.PI * 2) / (2 * Math.PI) * 12) & 1) == 0 ? shirt : second;
            case BAND_WIDE: return y > 1.20f && y < 1.30f ? second : y > 1.185f && y < 1.315f ? trim : shirt;
            default: return shirt;
        }
    }
}
